package com.example.ai

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

sealed class DarajaAiStreamEvent {
    data class Delta(val text: String) : DarajaAiStreamEvent()
    data object Done : DarajaAiStreamEvent()
    data class Error(val error: DarajaAiError) : DarajaAiStreamEvent()
}

class DarajaAiTransportException(val aiError: DarajaAiError) : Exception(aiError.code)

/**
 * Isolated HTTPS-only SSE streaming transport for Daraja AI.
 * Completely independent from ProgresApiClient and WebetuCrypto.
 */
object DarajaAiTransport {
    const val DEFAULT_PROXY_BASE_URL = "https://daraja-ai-proxy.contact-daraja-app.workers.dev"
    const val DEFAULT_MAX_TOKENS = 3072
    private const val PROXY_HEALTH_PATH = "/health"
    private const val PROXY_CHAT_PATH = "/v1/chat"
    private const val GEMINI_STREAM_URL =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:streamGenerateContent?alt=sse"

    private const val PREFS_NAME = "daraja_app_prefs"
    private const val KEY_ANON_DEVICE_ID = "daraja_ai_anon_device_id"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val aiHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(false)
            .build()
    }

    /**
     * Returns a random anonymous UUID persisted in `daraja_app_prefs` solely for daily
     * quota tracking on the proxy. Never uses student ID, PROGRES UUID, or hardware ID.
     */
    fun getOrCreateDeviceId(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_ANON_DEVICE_ID, null)?.trim()
        if (!existing.isNullOrEmpty()) return existing
        val fresh = UUID.randomUUID().toString()
        prefs.edit().putString(KEY_ANON_DEVICE_ID, fresh).apply()
        return fresh
    }

    fun clearDeviceId(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_ANON_DEVICE_ID)
            .apply()
    }

    suspend fun checkProxyHealth(baseUrl: String = DEFAULT_PROXY_BASE_URL): Boolean =
        withContext(Dispatchers.IO) {
            val cleanBase = baseUrl.trim().trimEnd('/')
            if (!cleanBase.startsWith("https://")) return@withContext false
            val request = Request.Builder()
                .url("$cleanBase$PROXY_HEALTH_PATH")
                .get()
                .header("Accept", "application/json")
                .build()
            runCatching {
                aiHttpClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) return@use false
                    val body = resp.body?.string().orEmpty()
                    if (body.isBlank()) return@use false
                    JSONObject(body).optBoolean("ok", false)
                }
            }.getOrDefault(false)
        }

    suspend fun collectCompletion(
        context: Context,
        messages: List<DarajaAiMessage>,
        academicContext: String,
        preferences: DarajaAiPreferences,
        byokApiKey: String? = null,
        maxTokens: Int = DEFAULT_MAX_TOKENS
    ): Result<String> {
        val buffer = StringBuilder()
        var streamError: DarajaAiError? = null
        streamChat(
            context = context,
            messages = messages,
            academicContext = academicContext,
            preferences = preferences,
            byokApiKey = byokApiKey,
            maxTokens = maxTokens
        ).collect { event ->
            when (event) {
                is DarajaAiStreamEvent.Delta -> buffer.append(event.text)
                is DarajaAiStreamEvent.Error -> streamError = event.error
                DarajaAiStreamEvent.Done -> Unit
            }
        }
        val err = streamError
        if (err != null) {
            return Result.failure(DarajaAiTransportException(err))
        }
        val text = buffer.toString().trim()
        return if (text.isEmpty()) {
            Result.failure(DarajaAiTransportException(DarajaAiError.ServerError(detail = "Empty response")))
        } else {
            Result.success(text)
        }
    }

    fun streamChat(
        context: Context,
        messages: List<DarajaAiMessage>,
        academicContext: String,
        preferences: DarajaAiPreferences,
        byokApiKey: String? = null,
        proxyBaseUrl: String = DEFAULT_PROXY_BASE_URL,
        maxTokens: Int = DEFAULT_MAX_TOKENS,
        image: DarajaAiImagePayload? = null
    ): Flow<DarajaAiStreamEvent> {
        val effectiveMode = if (preferences.transportMode == DarajaAiTransportMode.BYOK) {
            DarajaAiTransportMode.BYOK
        } else {
            DarajaAiTransportMode.PROXY
        }
        return when (effectiveMode) {
            DarajaAiTransportMode.BYOK -> {
                val trimmedKey = byokApiKey?.trim().orEmpty()
                if (trimmedKey.isEmpty()) {
                    callbackFlow {
                        trySend(DarajaAiStreamEvent.Error(DarajaAiError.InvalidKey))
                        close()
                    }
                } else {
                    streamByokGemini(messages, academicContext, preferences, trimmedKey, maxTokens, image)
                }
            }
            DarajaAiTransportMode.PROXY -> {
                val anonDeviceId = getOrCreateDeviceId(context)
                streamProxy(messages, academicContext, preferences, anonDeviceId, proxyBaseUrl, maxTokens, image)
            }
        }
    }

    private fun streamProxy(
        messages: List<DarajaAiMessage>,
        academicContext: String,
        preferences: DarajaAiPreferences,
        deviceId: String,
        proxyBaseUrl: String,
        maxTokens: Int,
        image: DarajaAiImagePayload?
    ): Flow<DarajaAiStreamEvent> = callbackFlow {
        val cleanBase = proxyBaseUrl.trim().trimEnd('/')
        if (!cleanBase.startsWith("https://")) {
            trySend(DarajaAiStreamEvent.Error(DarajaAiError.ServerError(detail = "HTTPS required")))
            close()
            return@callbackFlow
        }

        val payload = JSONObject().apply {
            put("messages", buildWireMessages(messages))
            if (academicContext.isNotBlank()) {
                put("context", academicContext)
            }
            put("lang", preferences.language.code)
            put("preserveScientificTerms", preferences.preserveScientificTerms)
            put("deviceId", deviceId)
            put("max_tokens", maxTokens)
            if (image != null) {
                put(
                    "image",
                    JSONObject().apply {
                        put("mimeType", image.mimeType)
                        put("base64", image.base64)
                    }
                )
            }
        }.toString()

        val request = Request.Builder()
            .url("$cleanBase$PROXY_CHAT_PATH")
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .header("Content-Type", "application/json")
            .header("Accept", "text/event-stream")
            .build()

        val call = aiHttpClient.newCall(request)
        val cancelled = AtomicBoolean(false)

        val worker = Thread {
            executeSseCall(
                call = call,
                cancelled = cancelled,
                isByokGemini = false,
                hasImage = image != null,
                onEvent = { trySend(it) }
            )
            close()
        }
        worker.isDaemon = true
        worker.start()

        awaitClose {
            cancelled.set(true)
            call.cancel()
        }
    }.flowOn(Dispatchers.IO)

    private fun streamByokGemini(
        messages: List<DarajaAiMessage>,
        academicContext: String,
        preferences: DarajaAiPreferences,
        apiKey: String,
        maxTokens: Int,
        image: DarajaAiImagePayload?
    ): Flow<DarajaAiStreamEvent> = callbackFlow {
        val systemPrompt = buildByokSystemInstruction(preferences, academicContext)
        val validMessages = messages.filter { it.content.isNotBlank() && it.error == null }
        val lastUserIdx = validMessages.indexOfLast { it.role == DarajaAiRole.USER }

        val contents = JSONArray()
        validMessages.forEachIndexed { idx, msg ->
            val role = if (msg.role == DarajaAiRole.ASSISTANT) "model" else "user"
            val parts = JSONArray().put(JSONObject().put("text", msg.content))
            if (image != null && idx == lastUserIdx) {
                parts.put(
                    JSONObject().put(
                        "inline_data",
                        JSONObject().apply {
                            put("mime_type", image.mimeType)
                            put("data", image.base64)
                        }
                    )
                )
            }
            contents.put(
                JSONObject().apply {
                    put("role", role)
                    put("parts", parts)
                }
            )
        }
        val payload = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
            put("contents", contents)
            put(
                "generationConfig",
                JSONObject().apply {
                    put("maxOutputTokens", maxTokens)
                }
            )
        }.toString()

        val request = Request.Builder()
            .url(GEMINI_STREAM_URL)
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .header("Content-Type", "application/json")
            .header("Accept", "text/event-stream")
            .header("x-goog-api-key", apiKey)
            .build()

        val call = aiHttpClient.newCall(request)
        val cancelled = AtomicBoolean(false)

        val worker = Thread {
            executeSseCall(
                call = call,
                cancelled = cancelled,
                isByokGemini = true,
                hasImage = image != null,
                onEvent = { trySend(it) }
            )
            close()
        }
        worker.isDaemon = true
        worker.start()

        awaitClose {
            cancelled.set(true)
            call.cancel()
        }
    }.flowOn(Dispatchers.IO)

    private fun executeSseCall(
        call: Call,
        cancelled: AtomicBoolean,
        isByokGemini: Boolean,
        hasImage: Boolean,
        onEvent: (DarajaAiStreamEvent) -> Unit
    ) {
        try {
            call.execute().use { resp ->
                if (!resp.isSuccessful) {
                    val bodyStr = runCatching { resp.body?.string().orEmpty() }.getOrDefault("")
                    onEvent(DarajaAiStreamEvent.Error(mapHttpError(resp.code, bodyStr, isByokGemini, hasImage)))
                    return
                }
                val stream = resp.body?.byteStream() ?: run {
                    onEvent(DarajaAiStreamEvent.Error(DarajaAiError.ServerError(resp.code, "Empty stream")))
                    return
                }
                var emittedAny = false
                var sawDone = false
                BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
                    while (!cancelled.get()) {
                        val line = reader.readLine() ?: break
                        val trimmed = line.trim()
                        if (trimmed.isEmpty() || trimmed.startsWith(":")) continue
                        if (!trimmed.startsWith("data:")) continue
                        val dataPayload = trimmed.removePrefix("data:").trim()
                        if (dataPayload.isEmpty()) continue
                        if (dataPayload == "[DONE]") {
                            sawDone = true
                            break
                        }
                        val delta = extractDeltaFromSseData(dataPayload)
                        if (!delta.isNullOrEmpty()) {
                            emittedAny = true
                            onEvent(DarajaAiStreamEvent.Delta(delta))
                        } else {
                            val inlineError = extractErrorFromSseData(dataPayload, isByokGemini)
                            if (inlineError != null) {
                                onEvent(DarajaAiStreamEvent.Error(inlineError))
                                return
                            }
                        }
                    }
                }
                if (cancelled.get()) return
                if (!emittedAny && !sawDone) {
                    onEvent(DarajaAiStreamEvent.Error(DarajaAiError.ServerError(detail = "Empty response")))
                } else {
                    onEvent(DarajaAiStreamEvent.Done)
                }
            }
        } catch (e: UnknownHostException) {
            if (!cancelled.get()) onEvent(DarajaAiStreamEvent.Error(DarajaAiError.Offline))
        } catch (e: ConnectException) {
            if (!cancelled.get()) onEvent(DarajaAiStreamEvent.Error(DarajaAiError.Offline))
        } catch (e: SocketTimeoutException) {
            if (!cancelled.get()) onEvent(DarajaAiStreamEvent.Error(DarajaAiError.ServerError(detail = "Timeout")))
        } catch (e: IOException) {
            if (!cancelled.get()) {
                val msg = e.message.orEmpty()
                if (msg.contains("Unable to resolve host", ignoreCase = true) ||
                    msg.contains("Network is unreachable", ignoreCase = true)
                ) {
                    onEvent(DarajaAiStreamEvent.Error(DarajaAiError.Offline))
                } else {
                    onEvent(DarajaAiStreamEvent.Error(DarajaAiError.ServerError(detail = "Connection interrupted")))
                }
            }
        } catch (_: Exception) {
            if (!cancelled.get()) onEvent(DarajaAiStreamEvent.Error(DarajaAiError.ServerError()))
        }
    }

    internal fun mapHttpError(
        statusCode: Int,
        bodyStr: String,
        isByokGemini: Boolean,
        hasImage: Boolean = false
    ): DarajaAiError {
        val lower = bodyStr.lowercase()
        val parsedMsg = runCatching {
            val obj = JSONObject(bodyStr)
            when {
                obj.optString("error").isNotBlank() && obj.optJSONObject("error") == null -> obj.optString("error")
                obj.optJSONObject("error") != null -> obj.optJSONObject("error")?.optString("message")
                obj.optString("message").isNotBlank() -> obj.optString("message")
                else -> null
            }
        }.getOrNull()?.take(140)

        val looksLikeUnsupportedImage = hasImage && !isByokGemini && (
            statusCode == 415 ||
                lower.contains("image_not_supported") ||
                lower.contains("image unsupported") ||
                lower.contains("vision") ||
                lower.contains("multimodal") ||
                lower.contains("text-only") ||
                lower.contains("text only") ||
                (statusCode in listOf(400, 422, 501) && lower.contains("image"))
            )

        return when {
            looksLikeUnsupportedImage -> DarajaAiError.ImageUnsupported
            statusCode == 429 || lower.contains("quota_exceeded") -> DarajaAiError.RateLimited
            statusCode == 401 || statusCode == 403 -> DarajaAiError.InvalidKey
            isByokGemini && statusCode == 400 && (lower.contains("api key") || lower.contains("api_key_invalid")) ->
                DarajaAiError.InvalidKey
            else -> DarajaAiError.ServerError(
                statusCode = statusCode,
                detail = parsedMsg?.takeIf { it.isNotBlank() && it != "quota_exceeded" }
            )
        }
    }

    /**
     * Extracts text delta from:
     * - Cloudflare Workers AI SSE: `{"response": "..."}`
     * - OpenAI / Groq SSE: `{"choices":[{"delta":{"content":"..."}}]}` (or `choices[0].text`)
     * - Gemini SSE (BYOK): `{"candidates":[{"content":{"parts":[{"text":"..."}]}}]}`
     */
    internal fun extractDeltaFromSseData(dataPayload: String): String? {
        val trimmed = dataPayload.trim()
        if (!trimmed.startsWith("{")) return null
        return runCatching {
            val obj = JSONObject(trimmed)

            // 1. Cloudflare Workers AI format
            if (obj.has("response") && !obj.isNull("response")) {
                val r = obj.optString("response", "")
                if (r.isNotEmpty()) return@runCatching r
            }

            // 2. OpenAI / Groq SSE format
            val choices = obj.optJSONArray("choices")
            if (choices != null && choices.length() > 0) {
                val first = choices.optJSONObject(0)
                val deltaContent = first?.optJSONObject("delta")?.optString("content", "").orEmpty()
                if (deltaContent.isNotEmpty()) return@runCatching deltaContent
                val textFallback = first?.optString("text", "").orEmpty()
                if (textFallback.isNotEmpty()) return@runCatching textFallback
            }

            // 3. Gemini SSE format (BYOK)
            val candidates = obj.optJSONArray("candidates")
            if (candidates != null && candidates.length() > 0) {
                val parts = candidates.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                if (parts != null && parts.length() > 0) {
                    val sb = StringBuilder()
                    for (i in 0 until parts.length()) {
                        val t = parts.optJSONObject(i)?.optString("text", "").orEmpty()
                        if (t.isNotEmpty()) sb.append(t)
                    }
                    if (sb.isNotEmpty()) return@runCatching sb.toString()
                }
            }
            null
        }.getOrNull()
    }

    private fun extractErrorFromSseData(dataPayload: String, isByokGemini: Boolean): DarajaAiError? {
        return runCatching {
            val obj = JSONObject(dataPayload)
            if (!obj.has("error") || obj.isNull("error")) return@runCatching null
            val errObj = obj.optJSONObject("error")
            val errStr = errObj?.optString("message") ?: obj.optString("error")
            val code = errObj?.optInt("code", 500)?.takeIf { it > 0 }
            if (errStr.contains("quota", ignoreCase = true) || code == 429) {
                DarajaAiError.RateLimited
            } else if (isByokGemini && (errStr.contains("api key", ignoreCase = true) || code == 401 || code == 403)) {
                DarajaAiError.InvalidKey
            } else {
                DarajaAiError.ServerError(statusCode = code, detail = errStr.take(120))
            }
        }.getOrNull()
    }

    private fun buildWireMessages(messages: List<DarajaAiMessage>): JSONArray {
        val arr = JSONArray()
        for (msg in messages) {
            if (msg.content.isBlank() || msg.error != null) continue
            arr.put(
                JSONObject().apply {
                    put("role", msg.role.wireRole)
                    put("content", msg.content)
                }
            )
        }
        return arr
    }

    private fun buildByokSystemInstruction(
        preferences: DarajaAiPreferences,
        academicContext: String
    ): String = buildString {
        append("You are Daraja AI, a knowledgeable personal study tutor for Algerian university students. ")
        when (preferences.language) {
            DarajaAiLanguage.AR -> append("Reply clearly in Modern Standard Arabic. ")
            DarajaAiLanguage.DZ_DARJA -> append("Reply naturally and clearly in Algerian Darija (using Arabic script) while remaining academic and respectful. ")
            DarajaAiLanguage.FR -> append("Reply clearly in French. ")
            DarajaAiLanguage.EN -> append("Reply clearly in English. ")
        }
        if (preferences.preserveScientificTerms) {
            append("Keep technical and scientific terms exact in their original language (French or English) when clearer. ")
        }
        append("Never stall or refuse short prompts like \"اشرح لي\" / \"explique\" / \"explain\" — immediately give a clear, complete, thorough, well-structured explanation using all provided context. ")
        append("Avoid Markdown pipe tables (| col | col |); prefer crisp headings and concise bullet lists for comfortable mobile reading. ")
        append("Never invent missing official university information or fabricate formulas/citations.")
        if (academicContext.isNotBlank()) {
            append("\n\nStudy context:\n")
            append(academicContext)
        }
    }
}
