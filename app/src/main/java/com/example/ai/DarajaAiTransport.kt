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
    const val DEFAULT_MAX_TOKENS = 4096
    const val DEFAULT_TEMPERATURE = 0.55
    const val DEFAULT_TOP_P = 0.92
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
        maxTokens: Int = DEFAULT_MAX_TOKENS,
        documentContext: String = "",
        image: DarajaAiImagePayload? = null,
        temperature: Double = DEFAULT_TEMPERATURE,
        topP: Double = DEFAULT_TOP_P
    ): Result<String> {
        val buffer = StringBuilder()
        var streamError: DarajaAiError? = null
        streamChat(
            context = context,
            messages = messages,
            academicContext = academicContext,
            preferences = preferences,
            byokApiKey = byokApiKey,
            maxTokens = maxTokens,
            image = image,
            documentContext = documentContext,
            temperature = temperature,
            topP = topP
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
        val cleaned = THINK_TAG_REGEX.replace(buffer.toString(), "").trim()
        return if (cleaned.isEmpty()) {
            Result.failure(
                DarajaAiTransportException(
                    DarajaAiError.ServerError(detail = "Empty response (no text deltas after reasoning strip)")
                )
            )
        } else {
            Result.success(cleaned)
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
        image: DarajaAiImagePayload? = null,
        documentContext: String = "",
        temperature: Double = DEFAULT_TEMPERATURE,
        topP: Double = DEFAULT_TOP_P
    ): Flow<DarajaAiStreamEvent> {
        val effectiveMode = if (preferences.transportMode == DarajaAiTransportMode.BYOK) {
            DarajaAiTransportMode.BYOK
        } else {
            DarajaAiTransportMode.PROXY
        }
        if (effectiveMode == DarajaAiTransportMode.BYOK && byokApiKey.isNullOrBlank()) {
            return callbackFlow {
                trySend(DarajaAiStreamEvent.Error(DarajaAiError.InvalidKey))
                close()
            }
        }
        val provider = DarajaAiProviderRegistry.resolve(effectiveMode)
        val request = DarajaAiProviderRequest(
            messages = messages,
            academicContext = academicContext,
            documentContext = documentContext,
            preferences = preferences,
            image = image,
            config = DarajaAiGenerationConfig(
                maxTokens = maxTokens,
                temperature = temperature,
                topP = topP
            ),
            byokApiKey = byokApiKey?.trim(),
            proxyBaseUrl = proxyBaseUrl
        )
        return provider.stream(context, request)
    }

    internal fun executeProxyStream(
        request: DarajaAiProviderRequest,
        deviceId: String
    ): Flow<DarajaAiStreamEvent> = streamProxy(
        messages = request.messages,
        academicContext = request.academicContext,
        documentContext = request.documentContext,
        preferences = request.preferences,
        deviceId = deviceId,
        proxyBaseUrl = request.proxyBaseUrl,
        maxTokens = request.config.maxTokens,
        temperature = request.config.temperature,
        topP = request.config.topP,
        image = request.image
    )

    internal fun executeByokGeminiStream(
        request: DarajaAiProviderRequest
    ): Flow<DarajaAiStreamEvent> {
        val trimmedKey = request.byokApiKey?.trim().orEmpty()
        if (trimmedKey.isEmpty()) {
            return callbackFlow {
                trySend(DarajaAiStreamEvent.Error(DarajaAiError.InvalidKey))
                close()
            }
        }
        return streamByokGemini(
            messages = request.messages,
            academicContext = request.academicContext,
            documentContext = request.documentContext,
            preferences = request.preferences,
            apiKey = trimmedKey,
            maxTokens = request.config.maxTokens,
            temperature = request.config.temperature,
            topP = request.config.topP,
            image = request.image
        )
    }

    private fun streamProxy(
        messages: List<DarajaAiMessage>,
        academicContext: String,
        documentContext: String,
        preferences: DarajaAiPreferences,
        deviceId: String,
        proxyBaseUrl: String,
        maxTokens: Int,
        temperature: Double,
        topP: Double,
        image: DarajaAiImagePayload?
    ): Flow<DarajaAiStreamEvent> = callbackFlow {
        val cleanBase = proxyBaseUrl.trim().trimEnd('/')
        if (!cleanBase.startsWith("https://")) {
            trySend(DarajaAiStreamEvent.Error(DarajaAiError.ServerError(detail = "HTTPS required")))
            close()
            return@callbackFlow
        }

        // Section order: (1) Student Study Profile & Schedule (no grades/PII) ->
        // (2) Identity & Adaptive Depth -> (3) App Guide -> (4) Attached Study Document Excerpts.
        val proxyContext = DarajaAiAppKnowledge.buildSectionedContext(
            preferences = preferences,
            academicContext = academicContext,
            documentContext = documentContext
        )

        val windowedMessages = DarajaAiConversationWindow.trim(messages)
        val payload = JSONObject().apply {
            put("messages", buildWireMessages(windowedMessages))
            put("context", proxyContext)
            put("lang", preferences.language.code)
            put("preserveScientificTerms", preferences.preserveScientificTerms)
            put("deviceId", deviceId)
            put("max_tokens", maxTokens)
            put("temperature", temperature)
            put("top_p", topP)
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
            .header("Accept", "text/event-stream, application/json")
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
        documentContext: String,
        preferences: DarajaAiPreferences,
        apiKey: String,
        maxTokens: Int,
        temperature: Double,
        topP: Double,
        image: DarajaAiImagePayload?
    ): Flow<DarajaAiStreamEvent> = callbackFlow {
        val systemPrompt = buildByokSystemInstruction(preferences, academicContext, documentContext)
        val validMessages = DarajaAiConversationWindow.trim(messages)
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
                    put("temperature", temperature)
                    put("topP", topP)
                }
            )
        }.toString()

        val request = Request.Builder()
            .url(GEMINI_STREAM_URL)
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .header("Content-Type", "application/json")
            .header("Accept", "text/event-stream, application/json")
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
                val contentTypeRaw = resp.header("Content-Type").orEmpty()
                val contentTypeShort = contentTypeRaw.substringBefore(';').trim().ifBlank { "unknown" }
                val isEventStream = contentTypeRaw.contains("text/event-stream", ignoreCase = true)

                val body = resp.body ?: run {
                    onEvent(
                        DarajaAiStreamEvent.Error(
                            DarajaAiError.ServerError(resp.code, "Empty body ($contentTypeShort)")
                        )
                    )
                    return
                }

                // Non-SSE fallback (e.g., application/json or plain text response)
                if (!isEventStream) {
                    val rawBody = runCatching { body.string() }.getOrDefault("")
                    if (cancelled.get()) return
                    val parsed = parseCompleteBodyFallback(rawBody, isByokGemini)
                    when (parsed) {
                        is FallbackBodyResult.Text -> {
                            onEvent(DarajaAiStreamEvent.Delta(parsed.value))
                            onEvent(DarajaAiStreamEvent.Done)
                        }
                        is FallbackBodyResult.Error -> {
                            onEvent(DarajaAiStreamEvent.Error(parsed.error))
                        }
                        FallbackBodyResult.Empty -> {
                            onEvent(
                                DarajaAiStreamEvent.Error(
                                    DarajaAiError.ServerError(
                                        statusCode = resp.code,
                                        detail = "Empty response (HTTP ${resp.code}, $contentTypeShort)"
                                    )
                                )
                            )
                        }
                    }
                    return
                }

                // Standard SSE stream (with non-SSE JSON buffer fallback in case Content-Type was mislabeled)
                val stream = body.byteStream()
                var emittedDeltas = 0
                var sawDone = false
                var sawDataPrefix = false
                val nonSseBuffer = StringBuilder()
                val multiLineData = StringBuilder()

                fun flushMultiLineData(): Boolean {
                    if (multiLineData.isEmpty()) return false
                    val payload = multiLineData.toString().trim()
                    multiLineData.setLength(0)
                    if (payload.isEmpty()) return false
                    if (payload == "[DONE]") {
                        sawDone = true
                        return false
                    }
                    val delta = extractDeltaFromSseData(payload)
                    if (!delta.isNullOrEmpty()) {
                        emittedDeltas++
                        onEvent(DarajaAiStreamEvent.Delta(delta))
                        return false
                    }
                    val inlineError = extractErrorFromSseData(payload, isByokGemini)
                    if (inlineError != null) {
                        onEvent(DarajaAiStreamEvent.Error(inlineError))
                        return true
                    }
                    return false
                }

                BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
                    while (!cancelled.get()) {
                        val line = reader.readLine() ?: break
                        val trimmed = line.trim()
                        if (trimmed.isEmpty()) {
                            if (flushMultiLineData()) return
                            continue
                        }
                        if (trimmed.startsWith(":")) continue
                        if (trimmed.startsWith("event:")) continue
                        if (trimmed.startsWith("data:")) {
                            sawDataPrefix = true
                            val dataPayload = trimmed.removePrefix("data:").trim()
                            if (dataPayload == "[DONE]") {
                                if (flushMultiLineData()) return
                                sawDone = true
                                break
                            }
                            if (dataPayload.startsWith("{") && multiLineData.isNotEmpty()) {
                                if (flushMultiLineData()) return
                            }
                            if (multiLineData.isNotEmpty()) multiLineData.append('\n')
                            multiLineData.append(dataPayload)
                            // Fast-path single-line JSON SSE events immediately for silky streaming
                            if (dataPayload.startsWith("{") && dataPayload.endsWith("}")) {
                                if (flushMultiLineData()) return
                            }
                        } else if (!sawDataPrefix && nonSseBuffer.length < 256_000) {
                            nonSseBuffer.append(line).append('\n')
                        }
                    }
                    if (!cancelled.get() && flushMultiLineData()) return
                }

                if (cancelled.get()) return

                // If proxy returned plain JSON despite text/event-stream Content-Type
                if (emittedDeltas == 0 && !sawDataPrefix && nonSseBuffer.isNotEmpty()) {
                    val parsed = parseCompleteBodyFallback(nonSseBuffer.toString(), isByokGemini)
                    when (parsed) {
                        is FallbackBodyResult.Text -> {
                            onEvent(DarajaAiStreamEvent.Delta(parsed.value))
                            onEvent(DarajaAiStreamEvent.Done)
                            return
                        }
                        is FallbackBodyResult.Error -> {
                            onEvent(DarajaAiStreamEvent.Error(parsed.error))
                            return
                        }
                        FallbackBodyResult.Empty -> Unit
                    }
                }

                if (emittedDeltas == 0) {
                    val detail = "Empty response (HTTP ${resp.code}, $contentTypeShort, deltas: 0)"
                    onEvent(DarajaAiStreamEvent.Error(DarajaAiError.ServerError(resp.code, detail)))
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

    private val THINK_TAG_REGEX = Regex("""<think>[\s\S]*?</think>""", RegexOption.IGNORE_CASE)

    private sealed class FallbackBodyResult {
        data class Text(val value: String) : FallbackBodyResult()
        data class Error(val error: DarajaAiError) : FallbackBodyResult()
        data object Empty : FallbackBodyResult()
    }

    private fun parseCompleteBodyFallback(rawBody: String, isByokGemini: Boolean): FallbackBodyResult {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) return FallbackBodyResult.Empty

        // If the body unexpectedly contains SSE `data:` lines despite a non-SSE Content-Type
        if (trimmed.contains("data:")) {
            val sb = StringBuilder()
            var inlineErr: DarajaAiError? = null
            trimmed.lines().forEach { line ->
                val t = line.trim()
                if (!t.startsWith("data:")) return@forEach
                val payload = t.removePrefix("data:").trim()
                if (payload.isEmpty() || payload == "[DONE]") return@forEach
                val delta = extractDeltaFromSseData(payload)
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                } else if (inlineErr == null) {
                    inlineErr = extractErrorFromSseData(payload, isByokGemini)
                }
            }
            if (sb.isNotEmpty()) return FallbackBodyResult.Text(sb.toString())
            if (inlineErr != null) return FallbackBodyResult.Error(inlineErr!!)
        }

        // Standard JSON completion body
        if (trimmed.startsWith("{")) {
            val extracted = extractDeltaFromSseData(trimmed)
            if (!extracted.isNullOrEmpty()) return FallbackBodyResult.Text(extracted)
            val inlineErr = extractErrorFromSseData(trimmed, isByokGemini)
            if (inlineErr != null) return FallbackBodyResult.Error(inlineErr)
            return FallbackBodyResult.Empty
        }

        // Plain JSON array (some strict-JSON endpoints return raw arrays directly)
        if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
            return FallbackBodyResult.Text(trimmed)
        }

        return FallbackBodyResult.Empty
    }

    /**
     * Extracts text content/delta from:
     * - Cloudflare Workers AI SSE & REST: `{"response": "..."}` or `{"result":{"response":"..."}}`
     * - OpenAI / Groq SSE & REST: `{"choices":[{"delta":{"content":"..."}}]}`,
     *   `{"choices":[{"message":{"content":"..."}}]}`, or `choices[0].text`
     * - Gemini SSE & REST (BYOK): `{"candidates":[{"content":{"parts":[{"text":"..."}]}}]}`
     *   (skipping parts with `"thought": true`)
     * - Generic `output_text`, `delta.text`, or `content` string fallbacks
     */
    internal fun extractDeltaFromSseData(dataPayload: String): String? {
        val trimmed = dataPayload.trim()
        if (!trimmed.startsWith("{")) return null
        return runCatching {
            val obj = JSONObject(trimmed)

            // 1. Cloudflare Workers AI format (direct or nested under result)
            if (obj.has("response") && !obj.isNull("response")) {
                val r = obj.optString("response", "")
                if (r.isNotEmpty()) return@runCatching r
            }
            obj.optJSONObject("result")?.let { resultObj ->
                if (resultObj.has("response") && !resultObj.isNull("response")) {
                    val r = resultObj.optString("response", "")
                    if (r.isNotEmpty()) return@runCatching r
                }
            }

            // 2. OpenAI / Groq SSE & non-streaming format (skipping reasoning / reasoning_content)
            val choices = obj.optJSONArray("choices")
            if (choices != null && choices.length() > 0) {
                val first = choices.optJSONObject(0)
                val deltaContent = first?.optJSONObject("delta")?.optString("content", "").orEmpty()
                if (deltaContent.isNotEmpty()) return@runCatching deltaContent
                val messageContent = first?.optJSONObject("message")?.optString("content", "").orEmpty()
                if (messageContent.isNotEmpty()) return@runCatching messageContent
                val textFallback = first?.optString("text", "").orEmpty()
                if (textFallback.isNotEmpty()) return@runCatching textFallback
            }

            // 3. Gemini SSE & REST format (BYOK) — skip internal thought parts
            val candidates = obj.optJSONArray("candidates")
            if (candidates != null && candidates.length() > 0) {
                val parts = candidates.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                if (parts != null && parts.length() > 0) {
                    val sb = StringBuilder()
                    for (i in 0 until parts.length()) {
                        val partObj = parts.optJSONObject(i) ?: continue
                        if (partObj.optBoolean("thought", false)) continue
                        val t = partObj.optString("text", "")
                        if (t.isNotEmpty()) sb.append(t)
                    }
                    if (sb.isNotEmpty()) return@runCatching sb.toString()
                }
            }

            // 4. Generic single-chunk fallbacks
            if (obj.has("output_text") && !obj.isNull("output_text")) {
                val ot = obj.optString("output_text", "")
                if (ot.isNotEmpty()) return@runCatching ot
            }
            val topDeltaText = obj.optJSONObject("delta")?.optString("text", "").orEmpty()
            if (topDeltaText.isNotEmpty()) return@runCatching topDeltaText
            if (obj.has("content") && !obj.isNull("content") && obj.optJSONArray("content") == null) {
                val c = obj.optString("content", "")
                if (c.isNotEmpty()) return@runCatching c
            }
            obj.optJSONArray("content")?.let { cArr ->
                val sb = StringBuilder()
                for (i in 0 until cArr.length()) {
                    val partObj = cArr.optJSONObject(i) ?: continue
                    if (partObj.optBoolean("thought", false)) continue
                    val t = partObj.optString("text", "")
                    if (t.isNotEmpty()) sb.append(t)
                }
                if (sb.isNotEmpty()) return@runCatching sb.toString()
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
        academicContext: String,
        documentContext: String = ""
    ): String = DarajaAiAppKnowledge.buildSystemInstruction(
        preferences = preferences,
        academicContext = academicContext,
        documentContext = documentContext
    )
}
