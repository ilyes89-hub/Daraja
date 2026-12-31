package com.example.ai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * Atomic local JSON persistence for Daraja AI threads & messages under `context.filesDir/daraja_ai/`.
 * Non-sensitive UI preferences (language, preserveScientificTerms, transportMode) live in `daraja_app_prefs`.
 */
object DarajaAiStore {
    private const val DIR_NAME = "daraja_ai"
    private const val THREADS_FILE = "threads.json"
    private const val MAX_THREADS = 50
    private const val MAX_MESSAGES_PER_THREAD = 200

    private const val PREFS_NAME = "daraja_app_prefs"
    private const val KEY_LANG = "daraja_ai_lang"
    private const val KEY_PRESERVE_TERMS = "daraja_ai_preserve_terms"
    private const val KEY_TRANSPORT_MODE = "daraja_ai_transport_mode"

    private fun storeDir(context: Context): File =
        File(context.applicationContext.filesDir, DIR_NAME)

    private fun threadsFile(context: Context): File =
        File(storeDir(context), THREADS_FILE)

    fun loadPreferences(context: Context): DarajaAiPreferences {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return DarajaAiPreferences(
            language = DarajaAiLanguage.fromCode(prefs.getString(KEY_LANG, null)),
            preserveScientificTerms = prefs.getBoolean(KEY_PRESERVE_TERMS, true),
            transportMode = DarajaAiTransportMode.fromCode(prefs.getString(KEY_TRANSPORT_MODE, null))
        )
    }

    fun savePreferences(context: Context, preferences: DarajaAiPreferences) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANG, preferences.language.code)
            .putBoolean(KEY_PRESERVE_TERMS, preferences.preserveScientificTerms)
            .putString(KEY_TRANSPORT_MODE, preferences.transportMode.code)
            .apply()
    }

    fun loadThreads(context: Context): List<DarajaAiThread> {
        val file = threadsFile(context)
        if (!file.exists()) return emptyList()
        return runCatching {
            val raw = file.readText(Charsets.UTF_8).trim()
            if (raw.isEmpty() || !raw.startsWith("[")) return@runCatching emptyList()
            val arr = JSONArray(raw)
            val result = mutableListOf<DarajaAiThread>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val title = obj.optString("title").ifBlank { "محادثة جديدة" }
                val createdAt = obj.optLong("createdAtMs", System.currentTimeMillis())
                val updatedAt = obj.optLong("updatedAtMs", createdAt)
                val msgArr = obj.optJSONArray("messages") ?: JSONArray()
                val messages = mutableListOf<DarajaAiMessage>()
                for (j in 0 until msgArr.length()) {
                    val mObj = msgArr.optJSONObject(j) ?: continue
                    val mId = mObj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val role = DarajaAiRole.fromWire(mObj.optString("role"))
                    val content = mObj.optString("content", "")
                    val mCreatedAt = mObj.optLong("createdAtMs", createdAt)
                    val errObj = mObj.optJSONObject("error")
                    val err = errObj?.let {
                        DarajaAiError.fromCode(
                            code = it.optString("code", ""),
                            statusCode = if (it.has("statusCode") && !it.isNull("statusCode")) it.optInt("statusCode") else null,
                            detail = it.optString("detail", "").takeIf { d -> d.isNotBlank() }
                        )
                    }
                    val citArr = mObj.optJSONArray("citations") ?: JSONArray()
                    val citations = mutableListOf<DarajaAiCitation>()
                    for (k in 0 until citArr.length()) {
                        val cObj = citArr.optJSONObject(k) ?: continue
                        citations.add(
                            DarajaAiCitation(
                                sourceName = cObj.optString("sourceName", "").takeIf { it.isNotBlank() },
                                pageNumber = if (cObj.has("pageNumber") && !cObj.isNull("pageNumber")) cObj.optInt("pageNumber") else null
                            )
                        )
                    }
                    messages.add(
                        DarajaAiMessage(
                            id = mId,
                            role = role,
                            content = content,
                            createdAtMs = mCreatedAt,
                            citations = citations,
                            isStreaming = false,
                            error = err
                        )
                    )
                }
                result.add(
                    DarajaAiThread(
                        id = id,
                        title = title,
                        createdAtMs = createdAt,
                        updatedAtMs = updatedAt,
                        messages = messages
                    )
                )
            }
            result.sortedByDescending { it.updatedAtMs }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun saveThreads(context: Context, threads: List<DarajaAiThread>) {
        val dir = storeDir(context)
        if (!dir.exists() && !dir.mkdirs()) return

        val bounded = threads
            .sortedByDescending { it.updatedAtMs }
            .take(MAX_THREADS)

        val arr = JSONArray()
        for (thread in bounded) {
            val msgArr = JSONArray()
            for (msg in thread.messages.takeLast(MAX_MESSAGES_PER_THREAD)) {
                val mObj = JSONObject().apply {
                    put("id", msg.id)
                    put("role", msg.role.wireRole)
                    put("content", msg.content)
                    put("createdAtMs", msg.createdAtMs)
                    if (msg.citations.isNotEmpty()) {
                        val cArr = JSONArray()
                        for (c in msg.citations) {
                            cArr.put(
                                JSONObject().apply {
                                    if (c.sourceName != null) put("sourceName", c.sourceName)
                                    if (c.pageNumber != null) put("pageNumber", c.pageNumber)
                                }
                            )
                        }
                        put("citations", cArr)
                    }
                    msg.error?.let { e ->
                        put(
                            "error",
                            JSONObject().apply {
                                put("code", e.code)
                                if (e is DarajaAiError.ServerError) {
                                    if (e.statusCode != null) put("statusCode", e.statusCode)
                                    if (e.detail != null) put("detail", e.detail)
                                }
                            }
                        )
                    }
                }
                msgArr.put(mObj)
            }
            arr.put(
                JSONObject().apply {
                    put("id", thread.id)
                    put("title", thread.title)
                    put("createdAtMs", thread.createdAtMs)
                    put("updatedAtMs", thread.updatedAtMs)
                    put("messages", msgArr)
                }
            )
        }

        val target = threadsFile(context)
        val temp = File(dir, "$THREADS_FILE.tmp")
        runCatching {
            val bytes = arr.toString().toByteArray(Charsets.UTF_8)
            FileOutputStream(temp).use { fos ->
                fos.write(bytes)
                fos.fd.sync()
            }
            if (!temp.renameTo(target)) {
                target.writeBytes(bytes)
                temp.delete()
            }
        }.onFailure {
            runCatching { temp.delete() }
        }
    }

    fun deleteThread(context: Context, threadId: String): List<DarajaAiThread> {
        val remaining = loadThreads(context).filterNot { it.id == threadId }
        saveThreads(context, remaining)
        return remaining
    }

    /**
     * Clears all persisted Daraja AI conversations and the anonymous quota deviceId on logout.
     * Note: optional encrypted BYOK key in EncryptedAcademicCache is cleared automatically by
     * `EncryptedAcademicCache.wipeAllSessionAndAcademicData()`.
     */
    @Synchronized
    fun clearAllOnLogout(context: Context) {
        runCatching {
            val dir = storeDir(context)
            if (dir.exists()) {
                dir.deleteRecursively()
            }
        }
        DarajaAiTransport.clearDeviceId(context)
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_TRANSPORT_MODE)
            .apply()
    }
}
