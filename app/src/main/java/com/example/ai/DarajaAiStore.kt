package com.example.ai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

/**
 * Atomic local JSON & document persistence for Daraja AI under `context.filesDir/daraja_ai/`.
 * Study documents (PDF/TXT copies and extracted pages) live inside `filesDir/daraja_ai/docs/`.
 * Non-sensitive UI preferences (language, preserveScientificTerms, transportMode) live in `daraja_app_prefs`.
 */
object DarajaAiStore {
    private const val DIR_NAME = "daraja_ai"
    private const val DOCS_DIR_NAME = "docs"
    private const val IMAGES_DIR_NAME = "images"
    private const val THREADS_FILE = "threads.json"
    private const val DOCS_INDEX_FILE = "docs_index.json"
    private const val MAX_THREADS = 50
    private const val MAX_MESSAGES_PER_THREAD = 200

    const val MAX_SAVED_DOCS = 10
    const val MAX_DOC_BYTES = 20L * 1024L * 1024L // 20 MB
    const val MAX_PDF_PAGES = 80

    private const val PREFS_NAME = "daraja_app_prefs"
    private const val KEY_LANG = "daraja_ai_lang"
    private const val KEY_PRESERVE_TERMS = "daraja_ai_preserve_terms"
    private const val KEY_TRANSPORT_MODE = "daraja_ai_transport_mode"
    private const val KEY_BETA_NOTICE_SEEN = "daraja_ai_beta_notice_seen_v1"

    internal fun storeDir(context: Context): File =
        File(context.applicationContext.filesDir, DIR_NAME)

    internal fun docsDir(context: Context): File =
        File(storeDir(context), DOCS_DIR_NAME)

    internal fun imagesDir(context: Context): File =
        File(storeDir(context), IMAGES_DIR_NAME)

    private fun threadsFile(context: Context): File =
        File(storeDir(context), THREADS_FILE)

    private fun docsIndexFile(context: Context): File =
        File(storeDir(context), DOCS_INDEX_FILE)

    private fun docJsonFile(context: Context, docId: String): File =
        File(docsDir(context), "$docId.json")

    internal fun resolveImageFile(context: Context, fileName: String?): File? {
        if (fileName == null || !isSafeFileName(fileName)) return null
        val file = File(imagesDir(context), fileName)
        return if (file.exists() && file.isFile) file else null
    }

    internal fun deleteImageFile(context: Context, fileName: String?) {
        if (fileName == null || !isSafeFileName(fileName)) return
        runCatching { File(imagesDir(context), fileName).delete() }
    }

    private fun isSafeFileName(name: String): Boolean =
        name.isNotBlank() &&
            !name.contains('/') &&
            !name.contains('\\') &&
            !name.contains("..")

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

    fun hasSeenBetaNotice(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_BETA_NOTICE_SEEN, false)

    fun markBetaNoticeSeen(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_BETA_NOTICE_SEEN, true)
            .apply()
    }

    internal fun writeAtomicBytes(target: File, bytes: ByteArray): Boolean {
        val parent = target.parentFile ?: return false
        if (!parent.exists() && !parent.mkdirs()) return false
        val temp = File(parent, "${target.name}.tmp")
        return runCatching {
            FileOutputStream(temp).use { fos ->
                fos.write(bytes)
                fos.fd.sync()
            }
            if (!temp.renameTo(target)) {
                target.writeBytes(bytes)
                temp.delete()
            }
            true
        }.getOrElse {
            runCatching { temp.delete() }
            false
        }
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
                val attachedDocId = obj.optString("attachedDocId", "").takeIf { it.isNotBlank() }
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
                            error = err,
                            quizSessionId = mObj.optString("quizSessionId", "").takeIf { it.isNotBlank() },
                            quizMode = mObj.optString("quizMode", "").takeIf { it.isNotBlank() },
                            quizDifficulty = mObj.optString("quizDifficulty", "").takeIf { it.isNotBlank() },
                            toolActionJson = mObj.optString("toolActionJson", "").takeIf { it.isNotBlank() },
                            toolStatus = mObj.optString("toolStatus", "").takeIf { it.isNotBlank() },
                            toolResultText = mObj.optString("toolResultText", "").takeIf { it.isNotBlank() }
                        )
                    )
                }
                result.add(
                    DarajaAiThread(
                        id = id,
                        title = title,
                        createdAtMs = createdAt,
                        updatedAtMs = updatedAt,
                        messages = messages,
                        attachedDocId = attachedDocId
                    )
                )
            }
            result.sortedByDescending { it.updatedAtMs }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun saveThreads(context: Context, threads: List<DarajaAiThread>) {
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
                    if (!msg.quizSessionId.isNullOrBlank()) put("quizSessionId", msg.quizSessionId)
                    if (!msg.quizMode.isNullOrBlank()) put("quizMode", msg.quizMode)
                    if (!msg.quizDifficulty.isNullOrBlank()) put("quizDifficulty", msg.quizDifficulty)
                    if (!msg.toolActionJson.isNullOrBlank()) put("toolActionJson", msg.toolActionJson)
                    if (!msg.toolStatus.isNullOrBlank()) put("toolStatus", msg.toolStatus)
                    if (!msg.toolResultText.isNullOrBlank()) put("toolResultText", msg.toolResultText)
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
                    if (!thread.attachedDocId.isNullOrBlank()) {
                        put("attachedDocId", thread.attachedDocId)
                    }
                    put("messages", msgArr)
                }
            )
        }

        writeAtomicBytes(threadsFile(context), arr.toString().toByteArray(Charsets.UTF_8))
    }

    fun deleteThread(context: Context, threadId: String): List<DarajaAiThread> {
        val remaining = loadThreads(context).filterNot { it.id == threadId }
        saveThreads(context, remaining)
        return remaining
    }

    // --- Study Documents Persistence (filesDir/daraja_ai/docs/) ---

    fun copyDocumentStream(
        context: Context,
        docId: String,
        extension: String,
        inputStreamProvider: () -> InputStream?,
        maxBytes: Long = MAX_DOC_BYTES
    ): Pair<String, Long>? {
        if (!isSafeFileName(docId)) return null
        val safeExt = extension.trim().lowercase().filter { it.isLetterOrDigit() }.ifBlank { "bin" }
        val fileName = "$docId.$safeExt"
        val dir = docsDir(context)
        if (!dir.exists() && !dir.mkdirs()) return null
        val target = File(dir, fileName)
        val temp = File(dir, "$fileName.tmp")
        return try {
            val stream = inputStreamProvider() ?: return null
            var total = 0L
            stream.use { input ->
                FileOutputStream(temp).use { fos ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > maxBytes) {
                            throw IllegalStateException("FILE_TOO_LARGE")
                        }
                        fos.write(buf, 0, read)
                    }
                    fos.fd.sync()
                }
            }
            if (total <= 0L) {
                temp.delete()
                return null
            }
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            fileName to total
        } catch (e: IllegalStateException) {
            runCatching { temp.delete() }
            if (e.message == "FILE_TOO_LARGE") throw e
            null
        } catch (_: Exception) {
            runCatching { temp.delete() }
            null
        }
    }

    fun resolveDocumentFile(context: Context, doc: DarajaAiDocument): File? {
        val name = doc.fileName ?: return null
        if (!isSafeFileName(name)) return null
        val file = File(docsDir(context), name)
        return if (file.exists() && file.isFile) file else null
    }

    fun loadDocuments(context: Context): List<DarajaAiDocument> {
        val index = docsIndexFile(context)
        if (!index.exists()) return emptyList()
        return runCatching {
            val raw = index.readText(Charsets.UTF_8).trim()
            if (raw.isEmpty() || !raw.startsWith("[")) return@runCatching emptyList()
            val arr = JSONArray(raw)
            val docs = mutableListOf<DarajaAiDocument>()
            for (i in 0 until arr.length()) {
                val id = arr.optString(i, "").trim()
                if (!isSafeFileName(id)) continue
                loadDocumentById(context, id)?.let { docs.add(it) }
            }
            docs.sortedByDescending { it.createdAtMs }
        }.getOrDefault(emptyList())
    }

    fun loadDocumentById(context: Context, docId: String): DarajaAiDocument? {
        if (!isSafeFileName(docId)) return null
        val file = docJsonFile(context, docId)
        if (!file.exists()) return null
        return runCatching {
            val obj = JSONObject(file.readText(Charsets.UTF_8))
            val id = obj.optString("id", "").takeIf { isSafeFileName(it) } ?: return@runCatching null
            val pagesArr = obj.optJSONArray("pages") ?: JSONArray()
            val pages = mutableListOf<DarajaAiDocPage>()
            for (i in 0 until pagesArr.length()) {
                val pObj = pagesArr.optJSONObject(i) ?: continue
                val num = pObj.optInt("pageNumber", i + 1).coerceAtLeast(1)
                val text = pObj.optString("text", "")
                pages.add(DarajaAiDocPage(pageNumber = num, text = text))
            }
            DarajaAiDocument(
                id = id,
                title = obj.optString("title", "Document").ifBlank { "Document" },
                type = DarajaAiDocType.fromCode(obj.optString("type", "")),
                pageCount = obj.optInt("pageCount", pages.size.coerceAtLeast(1)).coerceAtLeast(1),
                fileName = obj.optString("fileName", "").takeIf { isSafeFileName(it) },
                fileSizeBytes = obj.optLong("fileSizeBytes", 0L).coerceAtLeast(0L),
                isScannedOrUnreadable = obj.optBoolean("isScannedOrUnreadable", false),
                isPageCountTruncated = obj.optBoolean("isPageCountTruncated", false),
                createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                pages = pages
            )
        }.getOrNull()
    }

    @Synchronized
    fun saveDocument(context: Context, doc: DarajaAiDocument): Boolean {
        if (!isSafeFileName(doc.id)) return false
        val pagesArr = JSONArray()
        for (p in doc.pages) {
            pagesArr.put(
                JSONObject().apply {
                    put("pageNumber", p.pageNumber)
                    put("text", p.text)
                }
            )
        }
        val obj = JSONObject().apply {
            put("id", doc.id)
            put("title", doc.title)
            put("type", doc.type.code)
            put("pageCount", doc.pageCount)
            if (doc.fileName != null) put("fileName", doc.fileName)
            put("fileSizeBytes", doc.fileSizeBytes)
            put("isScannedOrUnreadable", doc.isScannedOrUnreadable)
            put("isPageCountTruncated", doc.isPageCountTruncated)
            put("createdAtMs", doc.createdAtMs)
            put("pages", pagesArr)
        }
        if (!writeAtomicBytes(docJsonFile(context, doc.id), obj.toString().toByteArray(Charsets.UTF_8))) {
            return false
        }

        val ids = loadDocIndexIds(context).toMutableList()
        ids.remove(doc.id)
        ids.add(0, doc.id)
        saveDocIndexIds(context, ids.take(MAX_SAVED_DOCS))
        return true
    }

    @Synchronized
    fun deleteDocument(context: Context, docId: String): List<DarajaAiDocument> {
        if (isSafeFileName(docId)) {
            val existing = loadDocumentById(context, docId)
            existing?.fileName?.takeIf { isSafeFileName(it) }?.let { rawName ->
                runCatching { File(docsDir(context), rawName).delete() }
            }
            runCatching { docJsonFile(context, docId).delete() }
            val updatedIds = loadDocIndexIds(context).filterNot { it == docId }
            saveDocIndexIds(context, updatedIds)
        }
        return loadDocuments(context)
    }

    fun deleteRawDocFile(context: Context, fileName: String?) {
        if (fileName == null || !isSafeFileName(fileName)) return
        runCatching { File(docsDir(context), fileName).delete() }
    }

    private fun loadDocIndexIds(context: Context): List<String> {
        val index = docsIndexFile(context)
        if (!index.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(index.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i, "").trim()
                    if (isSafeFileName(id)) add(id)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveDocIndexIds(context: Context, ids: List<String>) {
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        writeAtomicBytes(docsIndexFile(context), arr.toString().toByteArray(Charsets.UTF_8))
    }

    /**
     * Clears all persisted Daraja AI conversations, saved study docs (PDF/TXT copies & extracted pages),
     * and the anonymous quota deviceId on logout.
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
