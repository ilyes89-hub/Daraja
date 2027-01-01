package com.example.wallet

import android.content.Context
import android.database.Cursor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.UUID

/**
 * Offline, encrypted local storage repository for the Student Document Wallet.
 *
 * - All encrypted blobs and metadata index live under `filesDir/student_wallet/`
 *   (already excluded from cloud backup & device transfer by `backup_rules.xml` and
 *   `data_extraction_rules.xml`).
 * - Writes are strictly atomic (`tmp` + `fd.sync()` + rename).
 * - Decrypted viewer/share temp files live strictly under `cacheDir/exports/`
 *   (covered by `file_paths.xml`) and are wiped via [cleanupTempFiles].
 * - Zero network calls, zero uploads, zero connection to Daraja AI.
 */
object StudentWalletStore {
    private const val WALLET_DIR_NAME = "student_wallet"
    private const val INDEX_FILE_NAME = "index.enc"
    private const val PREFS_NAME = "daraja_student_wallet_prefs"
    private const val KEY_LOCK_REQUIRED = "wallet_lock_required"
    private const val SHARE_SUBDIR = "exports/wallet_share"
    private const val VIEW_SUBDIR = "exports/wallet_view"
    private const val TMP_SUBDIR = "exports/wallet_tmp"

    private val SAFE_ENC_FILENAME = Regex("""^[a-zA-Z0-9_-]+\.enc$""")

    private fun walletDir(context: Context): File =
        File(context.applicationContext.filesDir, WALLET_DIR_NAME).apply { mkdirs() }

    private fun indexFile(context: Context): File = File(walletDir(context), INDEX_FILE_NAME)

    private fun shareDir(context: Context): File =
        File(context.applicationContext.cacheDir, SHARE_SUBDIR).apply { mkdirs() }

    private fun viewDir(context: Context): File =
        File(context.applicationContext.cacheDir, VIEW_SUBDIR).apply { mkdirs() }

    private fun tmpDir(context: Context): File =
        File(context.applicationContext.cacheDir, TMP_SUBDIR).apply { mkdirs() }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // --- Lock Preference ---

    /**
     * Defaults ON when the user already has Biometric or 4-digit PIN configured, unless
     * they explicitly toggled it inside the Wallet.
     */
    fun isLockRequired(context: Context, hasSystemLockConfigured: Boolean): Boolean {
        val sp = prefs(context)
        return if (sp.contains(KEY_LOCK_REQUIRED)) {
            sp.getBoolean(KEY_LOCK_REQUIRED, true)
        } else {
            hasSystemLockConfigured
        }
    }

    fun setLockRequired(context: Context, required: Boolean) {
        prefs(context).edit().putBoolean(KEY_LOCK_REQUIRED, required).apply()
    }

    // --- Load / Inspect ---

    suspend fun loadDocuments(context: Context): List<WalletDocument> = withContext(Dispatchers.IO) {
        readIndexInternal(context)
    }

    suspend fun inspectPendingImport(context: Context, uri: Uri): WalletResult<WalletPendingImport> =
        withContext(Dispatchers.IO) {
            val cr = context.applicationContext.contentResolver
            val rawMime = cr.getType(uri)?.trim()?.lowercase(Locale.US).orEmpty()
            val (displayName, reportedSize) = queryDisplayNameAndSize(cr, uri)

            val resolvedMime = when {
                rawMime == "application/pdf" || displayName.endsWith(".pdf", ignoreCase = true) ->
                    "application/pdf"
                rawMime.startsWith("image/") -> rawMime
                displayName.endsWith(".png", ignoreCase = true) -> "image/png"
                displayName.endsWith(".webp", ignoreCase = true) -> "image/webp"
                displayName.endsWith(".jpg", ignoreCase = true) ||
                    displayName.endsWith(".jpeg", ignoreCase = true) -> "image/jpeg"
                else -> ""
            }
            if (resolvedMime.isEmpty()) {
                return@withContext WalletResult.Failure(WalletError.UnsupportedType)
            }
            if (reportedSize > StudentWalletLimits.MAX_FILE_SIZE_BYTES) {
                return@withContext WalletResult.Failure(WalletError.TooLarge)
            }

            val baseTitle = displayName
                .substringBeforeLast('.')
                .replace('_', ' ')
                .replace('-', ' ')
                .trim()
                .take(StudentWalletLimits.MAX_TITLE_LENGTH)

            val pageCount = if (resolvedMime == "application/pdf") {
                countPdfPagesSafely(context, uri)
            } else {
                1
            }

            WalletResult.Success(
                WalletPendingImport(
                    uri = uri,
                    suggestedTitle = baseTitle,
                    mimeType = resolvedMime,
                    estimatedSizeBytes = reportedSize.coerceAtLeast(0L),
                    pageCount = pageCount.coerceAtLeast(1)
                )
            )
        }

    // --- Import / Update / Delete ---

    suspend fun importDocument(
        context: Context,
        pending: WalletPendingImport,
        title: String,
        category: WalletDocumentCategory,
        academicYear: String,
        notes: String,
        isPinned: Boolean,
        expiryDateIso: String
    ): WalletResult<WalletDocument> = withContext(Dispatchers.IO) {
        val currentList = readIndexInternal(context).toMutableList()
        if (currentList.size >= StudentWalletLimits.MAX_DOCUMENTS) {
            return@withContext WalletResult.Failure(WalletError.LimitReached)
        }

        val plainBytes = when (val readRes = readCappedBytes(context, pending.uri, StudentWalletLimits.MAX_FILE_SIZE_BYTES)) {
            is ReadBytesResult.Ok -> readRes.bytes
            ReadBytesResult.TooLarge -> return@withContext WalletResult.Failure(WalletError.TooLarge)
            ReadBytesResult.Failed -> return@withContext WalletResult.Failure(WalletError.ReadFailed)
        }
        if (plainBytes.isEmpty()) {
            return@withContext WalletResult.Failure(WalletError.ReadFailed)
        }

        val docId = UUID.randomUUID().toString()
        val encFileName = "$docId.enc"
        val pageCount = if (pending.mimeType == "application/pdf") {
            countPdfPagesFromBytes(context, plainBytes)
        } else {
            1
        }

        val encryptedBytes = try {
            StudentWalletCrypto.encryptBytes(plainBytes)
        } catch (_: Exception) {
            return@withContext WalletResult.Failure(WalletError.CryptoError)
        } finally {
            plainBytes.fill(0)
        }

        val targetFile = safeDocumentFile(context, encFileName)
            ?: return@withContext WalletResult.Failure(WalletError.CryptoError)

        val wroteFile = writeBytesAtomically(targetFile, encryptedBytes)
        if (!wroteFile) {
            return@withContext WalletResult.Failure(WalletError.CryptoError)
        }

        val newDoc = WalletDocument(
            id = docId,
            title = title.trim().ifEmpty { pending.suggestedTitle.ifEmpty { category.labelEn } }
                .take(StudentWalletLimits.MAX_TITLE_LENGTH),
            category = category,
            academicYear = academicYear.trim().take(StudentWalletLimits.MAX_YEAR_LENGTH),
            mimeType = pending.mimeType,
            sizeBytes = encryptedBytes.size.toLong(),
            pageCount = pageCount.coerceAtLeast(1),
            notes = notes.trim().take(StudentWalletLimits.MAX_NOTE_LENGTH),
            isPinned = isPinned,
            addedAtMillis = System.currentTimeMillis(),
            expiryDateIso = expiryDateIso.trim().take(10),
            encryptedFileName = encFileName
        )

        currentList.add(0, newDoc)
        val wroteIndex = writeIndexInternal(context, currentList)
        if (!wroteIndex) {
            runCatching { targetFile.delete() }
            return@withContext WalletResult.Failure(WalletError.CryptoError)
        }
        WalletResult.Success(newDoc)
    }

    suspend fun updateDocumentMetadata(
        context: Context,
        updated: WalletDocument
    ): WalletResult<List<WalletDocument>> = withContext(Dispatchers.IO) {
        val currentList = readIndexInternal(context).toMutableList()
        val idx = currentList.indexOfFirst { it.id == updated.id }
        if (idx < 0) return@withContext WalletResult.Failure(WalletError.NotFound)

        val sanitized = currentList[idx].copy(
            title = updated.title.trim().take(StudentWalletLimits.MAX_TITLE_LENGTH)
                .ifEmpty { currentList[idx].title },
            category = updated.category,
            academicYear = updated.academicYear.trim().take(StudentWalletLimits.MAX_YEAR_LENGTH),
            notes = updated.notes.trim().take(StudentWalletLimits.MAX_NOTE_LENGTH),
            isPinned = updated.isPinned,
            expiryDateIso = updated.expiryDateIso.trim().take(10)
        )
        currentList[idx] = sanitized
        return@withContext if (writeIndexInternal(context, currentList)) {
            WalletResult.Success(sortDocuments(currentList))
        } else {
            WalletResult.Failure(WalletError.CryptoError)
        }
    }

    suspend fun deleteDocument(
        context: Context,
        docId: String
    ): WalletResult<List<WalletDocument>> = withContext(Dispatchers.IO) {
        val currentList = readIndexInternal(context).toMutableList()
        val target = currentList.firstOrNull { it.id == docId }
            ?: return@withContext WalletResult.Failure(WalletError.NotFound)

        safeDocumentFile(context, target.encryptedFileName)?.let { file ->
            runCatching { file.delete() }
        }
        currentList.removeAll { it.id == docId }
        return@withContext if (writeIndexInternal(context, currentList)) {
            WalletResult.Success(sortDocuments(currentList))
        } else {
            WalletResult.Failure(WalletError.CryptoError)
        }
    }

    // --- Decrypt for In-App Preview / Scoped Share ---

    suspend fun decryptToBytes(context: Context, doc: WalletDocument): WalletResult<ByteArray> =
        withContext(Dispatchers.IO) {
            val file = safeDocumentFile(context, doc.encryptedFileName)
                ?: return@withContext WalletResult.Failure(WalletError.NotFound)
            if (!file.exists()) return@withContext WalletResult.Failure(WalletError.NotFound)
            try {
                val enc = file.readBytes()
                WalletResult.Success(StudentWalletCrypto.decryptBytes(enc))
            } catch (_: Exception) {
                WalletResult.Failure(WalletError.CryptoError)
            }
        }

    suspend fun decryptToTempPdfForViewer(context: Context, doc: WalletDocument): WalletResult<File> =
        withContext(Dispatchers.IO) {
            val decryptedResult = decryptToBytes(context, doc)
            if (decryptedResult is WalletResult.Failure) return@withContext decryptedResult
            val plain = (decryptedResult as WalletResult.Success).data
            try {
                val dir = viewDir(context)
                dir.listFiles()?.forEach { runCatching { it.delete() } }
                val outFile = File(dir, "${doc.id.take(12)}_${System.currentTimeMillis()}.pdf")
                val ok = writeBytesAtomically(outFile, plain)
                if (ok) WalletResult.Success(outFile) else WalletResult.Failure(WalletError.CryptoError)
            } finally {
                plain.fill(0)
            }
        }

    suspend fun prepareShareUri(context: Context, doc: WalletDocument): WalletResult<Pair<Uri, String>> =
        withContext(Dispatchers.IO) {
            val decryptedResult = decryptToBytes(context, doc)
            if (decryptedResult is WalletResult.Failure) return@withContext decryptedResult
            val plain = (decryptedResult as WalletResult.Success).data
            try {
                val dir = shareDir(context)
                dir.listFiles()?.forEach { runCatching { it.delete() } }
                val safeStem = doc.title
                    .replace(Regex("""[^\p{L}\p{N}_\- ]"""), "")
                    .trim()
                    .replace(Regex("""\s+"""), "_")
                    .take(40)
                    .ifEmpty { "document" }
                val outFile = File(dir, "${safeStem}.${doc.fileExtension}")
                val ok = writeBytesAtomically(outFile, plain)
                if (!ok) return@withContext WalletResult.Failure(WalletError.CryptoError)

                val uri = FileProvider.getUriForFile(
                    context.applicationContext,
                    "${context.applicationContext.packageName}.fileprovider",
                    outFile
                )
                WalletResult.Success(uri to doc.mimeType)
            } catch (_: Exception) {
                WalletResult.Failure(WalletError.CryptoError)
            } finally {
                plain.fill(0)
            }
        }

    fun cleanupTempFiles(context: Context) {
        val cache = context.applicationContext.cacheDir
        listOf(SHARE_SUBDIR, VIEW_SUBDIR, TMP_SUBDIR).forEach { sub ->
            val dir = File(cache, sub)
            if (dir.exists()) {
                dir.listFiles()?.forEach { runCatching { it.delete() } }
            }
        }
    }

    /**
     * Wipes all encrypted documents, metadata index, temp decrypted files, and wallet prefs
     * on logout so sensitive files can never leak across student accounts.
     */
    fun clearAllOnLogout(context: Context) {
        runCatching {
            val dir = File(context.applicationContext.filesDir, WALLET_DIR_NAME)
            if (dir.exists()) {
                dir.listFiles()?.forEach { runCatching { it.delete() } }
                dir.delete()
            }
        }
        runCatching { cleanupTempFiles(context) }
        runCatching { prefs(context).edit().clear().apply() }
    }

    // --- Internals ---

    private fun safeDocumentFile(context: Context, encryptedFileName: String): File? {
        if (!SAFE_ENC_FILENAME.matches(encryptedFileName)) return null
        val dir = walletDir(context)
        val candidate = File(dir, encryptedFileName)
        return try {
            val canonicalDir = dir.canonicalPath + File.separator
            if (candidate.canonicalPath.startsWith(canonicalDir)) candidate else null
        } catch (_: Exception) {
            null
        }
    }

    private fun readIndexInternal(context: Context): List<WalletDocument> {
        val file = indexFile(context)
        if (!file.exists()) return emptyList()
        return try {
            val enc = file.readBytes()
            val plain = StudentWalletCrypto.decryptBytes(enc)
            val jsonStr = String(plain, StandardCharsets.UTF_8)
            plain.fill(0)
            val arr = JSONArray(jsonStr)
            val list = mutableListOf<WalletDocument>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                WalletDocument.fromJson(obj)?.let { list.add(it) }
            }
            sortDocuments(list)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeIndexInternal(context: Context, docs: List<WalletDocument>): Boolean {
        return try {
            val arr = JSONArray()
            docs.forEach { arr.put(it.toJson()) }
            val plain = arr.toString().toByteArray(StandardCharsets.UTF_8)
            val enc = StudentWalletCrypto.encryptBytes(plain)
            plain.fill(0)
            writeBytesAtomically(indexFile(context), enc)
        } catch (_: Exception) {
            false
        }
    }

    private fun sortDocuments(list: List<WalletDocument>): List<WalletDocument> =
        list.sortedWith(
            compareByDescending<WalletDocument> { it.isPinned }
                .thenByDescending { it.addedAtMillis }
        )

    private fun writeBytesAtomically(target: File, bytes: ByteArray): Boolean {
        target.parentFile?.mkdirs()
        val tmpFile = File(target.parentFile, "${target.name}.${UUID.randomUUID().toString().take(8)}.tmp")
        return try {
            FileOutputStream(tmpFile).use { fos ->
                fos.write(bytes)
                fos.flush()
                fos.fd.sync()
            }
            if (tmpFile.renameTo(target)) {
                true
            } else {
                // Fallback if destination exists on filesystems that reject overwrite rename
                if (target.exists()) target.delete()
                tmpFile.renameTo(target)
            }
        } catch (_: Exception) {
            runCatching { tmpFile.delete() }
            false
        }
    }

    private sealed class ReadBytesResult {
        data class Ok(val bytes: ByteArray) : ReadBytesResult()
        data object TooLarge : ReadBytesResult()
        data object Failed : ReadBytesResult()
    }

    private fun readCappedBytes(context: Context, uri: Uri, maxBytes: Long): ReadBytesResult {
        return try {
            context.applicationContext.contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) {
                        return ReadBytesResult.TooLarge
                    }
                    out.write(buf, 0, read)
                }
                ReadBytesResult.Ok(out.toByteArray())
            } ?: ReadBytesResult.Failed
        } catch (_: Exception) {
            ReadBytesResult.Failed
        }
    }

    private fun queryDisplayNameAndSize(
        cr: android.content.ContentResolver,
        uri: Uri
    ): Pair<String, Long> {
        var name = ""
        var size = -1L
        runCatching {
            var cursor: Cursor? = null
            try {
                cursor = cr.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null
                )
                if (cursor != null && cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        name = cursor.getString(nameIdx).orEmpty()
                    }
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        size = cursor.getLong(sizeIdx)
                    }
                }
            } finally {
                cursor?.close()
            }
        }
        return name to size
    }

    private fun countPdfPagesSafely(context: Context, uri: Uri): Int {
        val temp = File(tmpDir(context), "inspect_${UUID.randomUUID().toString().take(8)}.pdf")
        return try {
            val copied = context.applicationContext.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(temp).use { out ->
                    val buf = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val r = input.read(buf)
                        if (r <= 0) break
                        total += r
                        if (total > StudentWalletLimits.MAX_FILE_SIZE_BYTES) return 1
                        out.write(buf, 0, r)
                    }
                }
                true
            } ?: false
            if (!copied) return 1
            countPdfPagesFromFile(temp)
        } catch (_: Exception) {
            1
        } finally {
            runCatching { temp.delete() }
        }
    }

    private fun countPdfPagesFromBytes(context: Context, bytes: ByteArray): Int {
        val temp = File(tmpDir(context), "count_${UUID.randomUUID().toString().take(8)}.pdf")
        return try {
            if (!writeBytesAtomically(temp, bytes)) return 1
            countPdfPagesFromFile(temp)
        } catch (_: Exception) {
            1
        } finally {
            runCatching { temp.delete() }
        }
    }

    private fun countPdfPagesFromFile(file: File): Int {
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        return try {
            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            renderer.pageCount.coerceAtLeast(1)
        } catch (_: Exception) {
            1
        } finally {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
        }
    }
}
