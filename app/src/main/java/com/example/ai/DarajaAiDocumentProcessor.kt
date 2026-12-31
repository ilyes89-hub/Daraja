package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.example.i18n.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.Charset
import java.util.UUID
import java.util.zip.Inflater

enum class DocumentImportError {
    FILE_TOO_LARGE,
    TOO_MANY_DOCS,
    UNSUPPORTED_TYPE,
    ENCRYPTED_OR_CORRUPTED,
    EMPTY_TEXT,
    IO_ERROR;

    fun localizedMessage(appLang: AppLanguage): String = when (this) {
        FILE_TOO_LARGE -> when (appLang) {
            AppLanguage.ARABIC -> "حجم الملف يتجاوز الحد الأقصى المسموح به (20 ميغابايت)."
            AppLanguage.FRENCH -> "Le fichier dépasse la taille maximale autorisée (20 Mo)."
            AppLanguage.ENGLISH -> "File exceeds the maximum allowed size (20 MB)."
        }
        TOO_MANY_DOCS -> when (appLang) {
            AppLanguage.ARABIC -> "بلغت الحد الأقصى للمستندات المحفوظة (${DarajaAiStore.MAX_SAVED_DOCS}). احذف مستنداً قديماً أولاً."
            AppLanguage.FRENCH -> "Limite atteinte (${DarajaAiStore.MAX_SAVED_DOCS} documents). Supprimez un ancien fichier d'abord."
            AppLanguage.ENGLISH -> "Maximum of ${DarajaAiStore.MAX_SAVED_DOCS} saved documents reached. Delete an older one first."
        }
        UNSUPPORTED_TYPE -> when (appLang) {
            AppLanguage.ARABIC -> "صيغة الملف غير مدعومة. اختر ملف PDF أو TXT."
            AppLanguage.FRENCH -> "Format non pris en charge. Choisissez un fichier PDF ou TXT."
            AppLanguage.ENGLISH -> "Unsupported file format. Please choose a PDF or TXT file."
        }
        ENCRYPTED_OR_CORRUPTED -> when (appLang) {
            AppLanguage.ARABIC -> "تعذر فتح ملف PDF (قد يكون محمياً بكلمة مرور أو تالفاً)."
            AppLanguage.FRENCH -> "Impossible d'ouvrir ce PDF (protégé par mot de passe ou corrompu)."
            AppLanguage.ENGLISH -> "Unable to open this PDF (it may be password-protected or corrupted)."
        }
        EMPTY_TEXT -> when (appLang) {
            AppLanguage.ARABIC -> "لا يوجد نص صالح للحفظ."
            AppLanguage.FRENCH -> "Aucun texte exploitable à enregistrer."
            AppLanguage.ENGLISH -> "No readable text to save."
        }
        IO_ERROR -> when (appLang) {
            AppLanguage.ARABIC -> "تعذر قراءة الملف أو حفظه محلياً. حاول مرة أخرى."
            AppLanguage.FRENCH -> "Impossible de lire ou sauvegarder le fichier localement."
            AppLanguage.ENGLISH -> "Failed to read or save the file locally. Please try again."
        }
    }
}

sealed class DocumentImportResult {
    data class Success(val document: DarajaAiDocument) : DocumentImportResult()
    data class Error(val error: DocumentImportError) : DocumentImportResult()
}

/**
 * Safe, zero-dependency document importer and pure-Kotlin PDF text extractor for Daraja AI Phase 2.
 * - Uses `android.graphics.pdf.PdfRenderer` for exact page count and on-demand page image previews.
 * - Parses standard text PDFs (`FlateDecode`, `/ToUnicode` CMap, `BT ... ET`, `Tj`/`TJ`/`'`/`"`)
 *   entirely off the main thread with strict decompression and cycle caps.
 * - Honestly flags scanned/image-only PDFs without inventing text.
 */
object DarajaAiDocumentProcessor {

    private const val MAX_SINGLE_STREAM_BYTES = 4 * 1024 * 1024 // 4 MB cap per decompressed stream
    private const val MAX_TOTAL_INFLATED_BYTES = 24 * 1024 * 1024 // 24 MB cap per PDF
    private const val LOGICAL_PAGE_TARGET_CHARS = 1400
    private const val MAX_FORM_DEPTH = 3

    private val WINDOWS_1252: Charset = runCatching {
        Charset.forName("windows-1252")
    }.getOrDefault(Charsets.ISO_8859_1)

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        existingCount: Int
    ): DocumentImportResult = withContext(Dispatchers.IO) {
        if (existingCount >= DarajaAiStore.MAX_SAVED_DOCS) {
            return@withContext DocumentImportResult.Error(DocumentImportError.TOO_MANY_DOCS)
        }

        val resolver = context.applicationContext.contentResolver
        var displayName: String? = null
        var reportedSize: Long = -1L

        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !c.isNull(nameIdx)) displayName = c.getString(nameIdx)
                    if (sizeIdx >= 0 && !c.isNull(sizeIdx)) reportedSize = c.getLong(sizeIdx)
                }
            }
        }

        if (reportedSize > DarajaAiStore.MAX_DOC_BYTES) {
            return@withContext DocumentImportResult.Error(DocumentImportError.FILE_TOO_LARGE)
        }

        val mime = resolver.getType(uri)?.lowercase().orEmpty()
        val rawName = displayName?.trim().orEmpty()
        val isPdf = mime.contains("pdf") || rawName.endsWith(".pdf", ignoreCase = true)
        val isTxt = mime.startsWith("text/") || rawName.endsWith(".txt", ignoreCase = true)

        if (!isPdf && !isTxt) {
            return@withContext DocumentImportResult.Error(DocumentImportError.UNSUPPORTED_TYPE)
        }

        val docId = "doc_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val ext = if (isPdf) "pdf" else "txt"
        val cleanTitle = rawName
            .substringBeforeLast('.')
            .trim()
            .take(80)
            .ifBlank { if (isPdf) "Lecture PDF" else "Study Notes" }

        val copied = try {
            DarajaAiStore.copyDocumentStream(
                context = context,
                docId = docId,
                extension = ext,
                inputStreamProvider = { resolver.openInputStream(uri) },
                maxBytes = DarajaAiStore.MAX_DOC_BYTES
            )
        } catch (e: IllegalStateException) {
            if (e.message == "FILE_TOO_LARGE") {
                return@withContext DocumentImportResult.Error(DocumentImportError.FILE_TOO_LARGE)
            }
            return@withContext DocumentImportResult.Error(DocumentImportError.IO_ERROR)
        } ?: return@withContext DocumentImportResult.Error(DocumentImportError.IO_ERROR)

        val (savedFileName, fileSizeBytes) = copied
        val savedFile = File(DarajaAiStore.docsDir(context), savedFileName)

        if (isPdf) {
            val realPageCount = readPdfPageCount(savedFile)
            if (realPageCount == null) {
                DarajaAiStore.deleteRawDocFile(context, savedFileName)
                return@withContext DocumentImportResult.Error(DocumentImportError.ENCRYPTED_OR_CORRUPTED)
            }
            val safePageCount = realPageCount.coerceAtLeast(1)
            val isTruncated = safePageCount > DarajaAiStore.MAX_PDF_PAGES
            val pagesToExtract = safePageCount.coerceAtMost(DarajaAiStore.MAX_PDF_PAGES)

            val extractedPages = runCatching {
                val bytes = savedFile.readBytes()
                PureKotlinPdfExtractor(bytes).extractPages(pagesToExtract)
            }.getOrElse {
                emptyList()
            }

            val normalizedPages = buildList {
                for (p in 1..pagesToExtract) {
                    val found = extractedPages.firstOrNull { it.pageNumber == p }
                    add(DarajaAiDocPage(pageNumber = p, text = found?.text.orEmpty()))
                }
            }

            val readableChars = normalizedPages.sumOf { countReadableChars(it.text) }
            val threshold = maxOf(20, minOf(pagesToExtract, 5) * 8)
            val isScanned = readableChars < threshold

            val doc = DarajaAiDocument(
                id = docId,
                title = cleanTitle,
                type = DarajaAiDocType.PDF,
                pageCount = safePageCount,
                fileName = savedFileName,
                fileSizeBytes = fileSizeBytes,
                isScannedOrUnreadable = isScanned,
                isPageCountTruncated = isTruncated,
                createdAtMs = System.currentTimeMillis(),
                pages = normalizedPages
            )
            if (!DarajaAiStore.saveDocument(context, doc)) {
                DarajaAiStore.deleteRawDocFile(context, savedFileName)
                return@withContext DocumentImportResult.Error(DocumentImportError.IO_ERROR)
            }
            DocumentImportResult.Success(doc)
        } else {
            val rawBytes = runCatching { savedFile.readBytes() }.getOrElse {
                DarajaAiStore.deleteRawDocFile(context, savedFileName)
                return@withContext DocumentImportResult.Error(DocumentImportError.IO_ERROR)
            }
            val decoded = decodeTextSmart(rawBytes).trim()
            if (decoded.isBlank()) {
                DarajaAiStore.deleteRawDocFile(context, savedFileName)
                return@withContext DocumentImportResult.Error(DocumentImportError.EMPTY_TEXT)
            }
            val pages = splitIntoLogicalPages(decoded)
            val doc = DarajaAiDocument(
                id = docId,
                title = cleanTitle,
                type = DarajaAiDocType.TXT,
                pageCount = pages.size,
                fileName = savedFileName,
                fileSizeBytes = fileSizeBytes,
                isScannedOrUnreadable = false,
                isPageCountTruncated = false,
                createdAtMs = System.currentTimeMillis(),
                pages = pages
            )
            if (!DarajaAiStore.saveDocument(context, doc)) {
                DarajaAiStore.deleteRawDocFile(context, savedFileName)
                return@withContext DocumentImportResult.Error(DocumentImportError.IO_ERROR)
            }
            DocumentImportResult.Success(doc)
        }
    }

    suspend fun importFromPastedText(
        context: Context,
        title: String,
        rawText: String,
        existingCount: Int
    ): DocumentImportResult = withContext(Dispatchers.IO) {
        if (existingCount >= DarajaAiStore.MAX_SAVED_DOCS) {
            return@withContext DocumentImportResult.Error(DocumentImportError.TOO_MANY_DOCS)
        }
        val cleanText = rawText.replace("\r\n", "\n").trim()
        if (cleanText.isBlank() || countReadableChars(cleanText) < 4) {
            return@withContext DocumentImportResult.Error(DocumentImportError.EMPTY_TEXT)
        }
        val docId = "doc_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val cleanTitle = title.trim().take(80).ifBlank { "Lecture Notes" }
        val pages = splitIntoLogicalPages(cleanText)
        val doc = DarajaAiDocument(
            id = docId,
            title = cleanTitle,
            type = DarajaAiDocType.PASTED,
            pageCount = pages.size,
            fileName = null,
            fileSizeBytes = cleanText.toByteArray(Charsets.UTF_8).size.toLong(),
            isScannedOrUnreadable = false,
            isPageCountTruncated = false,
            createdAtMs = System.currentTimeMillis(),
            pages = pages
        )
        if (!DarajaAiStore.saveDocument(context, doc)) {
            return@withContext DocumentImportResult.Error(DocumentImportError.IO_ERROR)
        }
        DocumentImportResult.Success(doc)
    }

    /**
     * Renders a single 1-indexed PDF page into a downscaled ARGB_8888 Bitmap on a white background.
     * Caller owns the returned Bitmap and must recycle it when disposed.
     */
    suspend fun renderPdfPageBitmap(
        pdfFile: File,
        pageNumber: Int,
        maxWidthPx: Int = 1080
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (!pdfFile.exists() || !pdfFile.isFile || pageNumber < 1) return@withContext null
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        var page: PdfRenderer.Page? = null
        try {
            pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            val index = pageNumber - 1
            if (index !in 0 until renderer.pageCount) return@withContext null
            page = renderer.openPage(index)
            val safeMaxW = maxWidthPx.coerceIn(320, 1440)
            val scale = if (page.width > 0) (safeMaxW.toFloat() / page.width.toFloat()).coerceIn(0.4f, 2.2f) else 1f
            val bmpW = (page.width * scale).toInt().coerceAtLeast(1)
            val bmpH = (page.height * scale).toInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
            Canvas(bitmap).drawColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmap
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        } finally {
            runCatching { page?.close() }
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
        }
    }

    private fun readPdfPageCount(pdfFile: File): Int? {
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        return try {
            pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            renderer.pageCount
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        } finally {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
        }
    }

    private fun decodeTextSmart(bytes: ByteArray): String {
        val utf8 = String(bytes, Charsets.UTF_8)
        val replacementCount = utf8.count { it == '\uFFFD' }
        return if (replacementCount > 2 && replacementCount * 20 > utf8.length) {
            String(bytes, WINDOWS_1252)
        } else {
            utf8.removePrefix("\uFEFF")
        }
    }

    private fun splitIntoLogicalPages(text: String): List<DarajaAiDocPage> {
        val paragraphs = text.replace("\r\n", "\n")
            .split(Regex("""\n{2,}"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (paragraphs.isEmpty()) {
            return listOf(DarajaAiDocPage(1, text.trim()))
        }

        val pages = mutableListOf<DarajaAiDocPage>()
        val current = StringBuilder()

        fun flush() {
            val content = current.toString().trim()
            if (content.isNotEmpty() && pages.size < DarajaAiStore.MAX_PDF_PAGES) {
                pages.add(DarajaAiDocPage(pages.size + 1, content))
            }
            current.setLength(0)
        }

        for (para in paragraphs) {
            if (para.length > LOGICAL_PAGE_TARGET_CHARS * 2) {
                if (current.isNotEmpty()) flush()
                var offset = 0
                while (offset < para.length && pages.size < DarajaAiStore.MAX_PDF_PAGES) {
                    val end = (offset + LOGICAL_PAGE_TARGET_CHARS).coerceAtMost(para.length)
                    val cut = if (end < para.length) {
                        val lastSpace = para.lastIndexOf(' ', startIndex = end)
                        if (lastSpace > offset + LOGICAL_PAGE_TARGET_CHARS / 2) lastSpace else end
                    } else end
                    val slice = para.substring(offset, cut).trim()
                    if (slice.isNotEmpty()) {
                        pages.add(DarajaAiDocPage(pages.size + 1, slice))
                    }
                    offset = cut
                }
                continue
            }

            if (current.isNotEmpty() && current.length + para.length + 2 > LOGICAL_PAGE_TARGET_CHARS) {
                flush()
            }
            if (pages.size >= DarajaAiStore.MAX_PDF_PAGES) break
            if (current.isNotEmpty()) current.append("\n\n")
            current.append(para)
        }
        if (current.isNotEmpty()) flush()
        return if (pages.isEmpty()) listOf(DarajaAiDocPage(1, text.trim())) else pages
    }

    private fun countReadableChars(text: String): Int {
        var count = 0
        for (ch in text) {
            if (ch.isLetterOrDigit() || ch in '\u0600'..'\u06FF') {
                count++
            }
        }
        return count
    }

    // --- Minimal Pure-Kotlin PDF Text Extractor ---

    private class PdfRawObject(
        val dictText: String,
        val streamStart: Int,
        val streamEnd: Int
    )

    private class FontInfo(
        val toUnicode: Map<Int, String> = emptyMap(),
        val maxKeyBytes: Int = 1,
        val encodingName: String? = null
    )

    private class PureKotlinPdfExtractor(private val data: ByteArray) {
        private val objects = mutableMapOf<Int, PdfRawObject>()
        private val inflatedCache = mutableMapOf<Int, ByteArray>()
        private val fontCache = mutableMapOf<Int, FontInfo>()
        private var totalInflatedBytes = 0L

        init {
            indexIndirectObjects()
            expandObjectStreams()
        }

        private fun indexIndirectObjects() {
            val len = data.size
            var i = 0
            while (i < len - 6) {
                val objNum = readObjHeader(i)
                if (objNum != null) {
                    val headerEnd = objNum.second
                    val endObjPos = findKeyword(data, headerEnd, len, END_OBJ_BYTES)
                    if (endObjPos < 0) break

                    val streamKeywordPos = findStreamKeyword(data, headerEnd, endObjPos)
                    if (streamKeywordPos >= 0) {
                        val dictText = bytesToLatin1(data, headerEnd, streamKeywordPos)
                        var streamStart = streamKeywordPos + 6 // "stream".length
                        if (streamStart < endObjPos && data[streamStart] == '\r'.code.toByte()) streamStart++
                        if (streamStart < endObjPos && data[streamStart] == '\n'.code.toByte()) streamStart++

                        val declaredLength = resolveDirectLength(dictText)
                        val streamEnd = if (declaredLength != null &&
                            declaredLength >= 0 &&
                            streamStart + declaredLength <= endObjPos
                        ) {
                            streamStart + declaredLength
                        } else {
                            val endStreamPos = findKeyword(data, streamStart, endObjPos, END_STREAM_BYTES)
                            if (endStreamPos >= streamStart) trimTrailingCrlf(data, streamStart, endStreamPos)
                            else streamStart
                        }
                        objects[objNum.first] = PdfRawObject(dictText, streamStart, streamEnd)
                    } else {
                        val dictText = bytesToLatin1(data, headerEnd, endObjPos)
                        objects[objNum.first] = PdfRawObject(dictText, -1, -1)
                    }
                    i = endObjPos + 6
                    continue
                }
                i++
            }
        }

        private fun expandObjectStreams() {
            val objStmEntries = objects.entries.filter {
                it.value.streamStart >= 0 && it.value.dictText.contains("/ObjStm")
            }
            for ((stmId, rawObj) in objStmEntries) {
                val first = Regex("""/First\s+(\d+)""").find(rawObj.dictText)?.groupValues?.get(1)?.toIntOrNull() ?: continue
                val n = Regex("""/N\s+(\d+)""").find(rawObj.dictText)?.groupValues?.get(1)?.toIntOrNull() ?: continue
                if (n <= 0 || n > 2000) continue
                val decompressed = getStreamBytes(stmId, rawObj) ?: continue
                if (first <= 0 || first >= decompressed.size) continue
                val header = bytesToLatin1(decompressed, 0, first)
                val nums = Regex("""\d+""").findAll(header).mapNotNull { it.value.toIntOrNull() }.toList()
                if (nums.size < n * 2) continue
                for (k in 0 until n) {
                    val objId = nums[k * 2]
                    val relOff = nums[k * 2 + 1]
                    val start = first + relOff
                    val end = if (k + 1 < n) (first + nums[(k + 1) * 2 + 1]) else decompressed.size
                    if (start in 0..decompressed.size && end in start..decompressed.size && !objects.containsKey(objId)) {
                        objects[objId] = PdfRawObject(bytesToLatin1(decompressed, start, end), -1, -1)
                    }
                }
            }
        }

        fun extractPages(maxPages: Int): List<DarajaAiDocPage> {
            val rootPagesRef = findRootPagesRef()
            val orderedPages = mutableListOf<Pair<Int, String>>()
            if (rootPagesRef != null) {
                collectPageNodes(rootPagesRef, inheritedResources = "", out = orderedPages, visited = mutableSetOf(), maxPages = maxPages)
            }
            // Fallback: scan objects marked /Type /Page if tree traversal failed
            if (orderedPages.isEmpty()) {
                for ((id, obj) in objects) {
                    if (orderedPages.size >= maxPages) break
                    if (PAGE_TYPE_REGEX.containsMatchIn(obj.dictText) && !PAGES_TYPE_REGEX.containsMatchIn(obj.dictText)) {
                        orderedPages.add(id to extractInlineOrRefResources(obj.dictText))
                    }
                }
            }

            return orderedPages.take(maxPages).mapIndexed { idx, (pageId, resourcesDict) ->
                val pageObj = objects[pageId] ?: return@mapIndexed DarajaAiDocPage(idx + 1, "")
                val fontMap = resolveFonts(resourcesDict)
                val xObjects = resolveXObjects(resourcesDict)
                val contentRefs = resolveContentRefs(pageObj.dictText)
                val sb = StringBuilder()
                for (refId in contentRefs) {
                    val streamObj = objects[refId] ?: continue
                    val streamBytes = getStreamBytes(refId, streamObj) ?: continue
                    extractTextFromContentStream(
                        streamBytes = streamBytes,
                        fontMap = fontMap,
                        xObjects = xObjects,
                        out = sb,
                        depth = 0,
                        visitedForms = mutableSetOf()
                    )
                    if (sb.isNotEmpty() && sb.last() != '\n') sb.append('\n')
                }
                DarajaAiDocPage(
                    pageNumber = idx + 1,
                    text = cleanupExtractedText(sb.toString())
                )
            }
        }

        private fun findRootPagesRef(): Int? {
            // Prefer /Root in trailer
            val trailerIdx = lastIndexOfKeyword(data, TRAILER_BYTES)
            if (trailerIdx >= 0) {
                val trailerText = bytesToLatin1(data, trailerIdx, data.size)
                val rootId = Regex("""/Root\s+(\d+)\s+\d+\s+R""").find(trailerText)?.groupValues?.get(1)?.toIntOrNull()
                val catalogText = rootId?.let { objects[it]?.dictText }
                val pagesId = catalogText?.let {
                    Regex("""/Pages\s+(\d+)\s+\d+\s+R""").find(it)?.groupValues?.get(1)?.toIntOrNull()
                }
                if (pagesId != null) return pagesId
            }
            // Fallback: locate /Type /Catalog object
            val catalogObj = objects.values.firstOrNull { CATALOG_TYPE_REGEX.containsMatchIn(it.dictText) }
            if (catalogObj != null) {
                Regex("""/Pages\s+(\d+)\s+\d+\s+R""").find(catalogObj.dictText)?.groupValues?.get(1)?.toIntOrNull()?.let {
                    return it
                }
            }
            // Last resort: first /Type /Pages object
            return objects.entries.firstOrNull { PAGES_TYPE_REGEX.containsMatchIn(it.value.dictText) }?.key
        }

        private fun collectPageNodes(
            nodeId: Int,
            inheritedResources: String,
            out: MutableList<Pair<Int, String>>,
            visited: MutableSet<Int>,
            maxPages: Int
        ) {
            if (out.size >= maxPages || !visited.add(nodeId)) return
            val obj = objects[nodeId] ?: return
            val dict = obj.dictText
            val ownRes = extractInlineOrRefResources(dict)
            val mergedRes = if (ownRes.isNotBlank()) ownRes else inheritedResources

            val kidsRefs = extractKidsRefs(dict)
            if (kidsRefs.isNotEmpty() || PAGES_TYPE_REGEX.containsMatchIn(dict)) {
                for (kid in kidsRefs) {
                    if (out.size >= maxPages) break
                    collectPageNodes(kid, mergedRes, out, visited, maxPages)
                }
            } else if (PAGE_TYPE_REGEX.containsMatchIn(dict)) {
                out.add(nodeId to mergedRes)
            }
        }

        private fun extractKidsRefs(dict: String): List<Int> {
            val idx = dict.indexOf("/Kids")
            if (idx < 0) return emptyList()
            val openBracket = dict.indexOf('[', idx)
            val closeBracket = if (openBracket >= 0) dict.indexOf(']', openBracket) else -1
            val slice = if (openBracket >= 0 && closeBracket > openBracket) {
                dict.substring(openBracket + 1, closeBracket)
            } else {
                val arrRef = Regex("""/Kids\s+(\d+)\s+\d+\s+R""").find(dict)?.groupValues?.get(1)?.toIntOrNull()
                arrRef?.let { objects[it]?.dictText } ?: return emptyList()
            }
            return REF_REGEX.findAll(slice).mapNotNull { it.groupValues[1].toIntOrNull() }.toList()
        }

        private fun extractInlineOrRefResources(dict: String): String {
            val refMatch = Regex("""/Resources\s+(\d+)\s+\d+\s+R""").find(dict)
            if (refMatch != null) {
                val refId = refMatch.groupValues[1].toIntOrNull()
                val resText = refId?.let { objects[it]?.dictText }
                if (!resText.isNullOrBlank()) return resText
            }
            val resIdx = dict.indexOf("/Resources")
            if (resIdx >= 0) {
                val dictStart = dict.indexOf("<<", resIdx)
                if (dictStart >= 0) {
                    return readBalancedPdfDict(dict, dictStart).orEmpty()
                }
            }
            return ""
        }

        private fun resolveFonts(resourcesDict: String): Map<String, FontInfo> {
            if (resourcesDict.isBlank()) return emptyMap()
            val fontDict = extractSubDict(resourcesDict, "/Font") ?: return emptyMap()
            val map = mutableMapOf<String, FontInfo>()
            val entryRegex = Regex("""/([A-Za-z0-9_.+\-]+)\s+(\d+)\s+\d+\s+R""")
            for (m in entryRegex.findAll(fontDict)) {
                val name = m.groupValues[1]
                val objId = m.groupValues[2].toIntOrNull() ?: continue
                map[name] = fontCache.getOrPut(objId) { parseFontInfo(objId) }
            }
            return map
        }

        private fun resolveXObjects(resourcesDict: String): Map<String, Int> {
            if (resourcesDict.isBlank()) return emptyMap()
            val xObjDict = extractSubDict(resourcesDict, "/XObject") ?: return emptyMap()
            val map = mutableMapOf<String, Int>()
            val entryRegex = Regex("""/([A-Za-z0-9_.+\-]+)\s+(\d+)\s+\d+\s+R""")
            for (m in entryRegex.findAll(xObjDict)) {
                val name = m.groupValues[1]
                val objId = m.groupValues[2].toIntOrNull() ?: continue
                map[name] = objId
            }
            return map
        }

        private fun extractSubDict(parentDict: String, key: String): String? {
            val refMatch = Regex("""$key\s+(\d+)\s+\d+\s+R""").find(parentDict)
            if (refMatch != null) {
                val refId = refMatch.groupValues[1].toIntOrNull()
                return refId?.let { objects[it]?.dictText }
            }
            val keyIdx = parentDict.indexOf(key)
            if (keyIdx < 0) return null
            val open = parentDict.indexOf("<<", keyIdx)
            if (open < 0) return null
            return readBalancedPdfDict(parentDict, open)
        }

        private fun parseFontInfo(fontObjId: Int): FontInfo {
            val obj = objects[fontObjId] ?: return FontInfo()
            val dict = obj.dictText
            val encName = Regex("""/Encoding\s*/([A-Za-z0-9_\-]+)""").find(dict)?.groupValues?.get(1)
            val toUniRef = Regex("""/ToUnicode\s+(\d+)\s+\d+\s+R""").find(dict)?.groupValues?.get(1)?.toIntOrNull()
            if (toUniRef == null) return FontInfo(encodingName = encName)
            val cmapObj = objects[toUniRef] ?: return FontInfo(encodingName = encName)
            val cmapBytes = getStreamBytes(toUniRef, cmapObj) ?: return FontInfo(encodingName = encName)
            val cmapText = bytesToLatin1(cmapBytes, 0, cmapBytes.size)
            val (cmap, maxBytes) = parseToUnicodeCMap(cmapText)
            return FontInfo(toUnicode = cmap, maxKeyBytes = maxBytes, encodingName = encName)
        }

        private fun parseToUnicodeCMap(cmapText: String): Pair<Map<Int, String>, Int> {
            val map = mutableMapOf<Int, String>()
            var maxBytes = 1

            // beginbfchar ... endbfchar
            val bfCharBlockRegex = Regex("""beginbfchar(.*?)endbfchar""", RegexOption.DOT_MATCHES_ALL)
            val hexPairRegex = Regex("""<([0-9A-Fa-f]+)>\s*<([0-9A-Fa-f]+)>""")
            for (block in bfCharBlockRegex.findAll(cmapText)) {
                for (m in hexPairRegex.findAll(block.groupValues[1])) {
                    val srcHex = m.groupValues[1]
                    val dstHex = m.groupValues[2]
                    val code = srcHex.toIntOrNull(16) ?: continue
                    val decoded = decodeHexUnicode(dstHex)
                    if (decoded.isNotEmpty()) {
                        map[code] = decoded
                        maxBytes = maxOf(maxBytes, (srcHex.length + 1) / 2)
                    }
                }
            }

            // beginbfrange ... endbfrange
            val bfRangeBlockRegex = Regex("""beginbfrange(.*?)endbfrange""", RegexOption.DOT_MATCHES_ALL)
            val rangeSimpleRegex = Regex("""<([0-9A-Fa-f]+)>\s*<([0-9A-Fa-f]+)>\s*<([0-9A-Fa-f]+)>""")
            val rangeArrayRegex = Regex("""<([0-9A-Fa-f]+)>\s*<([0-9A-Fa-f]+)>\s*\[(.*?)]""", RegexOption.DOT_MATCHES_ALL)
            for (block in bfRangeBlockRegex.findAll(cmapText)) {
                val content = block.groupValues[1]
                for (m in rangeArrayRegex.findAll(content)) {
                    val startCode = m.groupValues[1].toIntOrNull(16) ?: continue
                    val endCode = m.groupValues[2].toIntOrNull(16) ?: continue
                    if (endCode < startCode || endCode - startCode > 512) continue
                    val items = Regex("""<([0-9A-Fa-f]+)>""").findAll(m.groupValues[3]).map { it.groupValues[1] }.toList()
                    maxBytes = maxOf(maxBytes, (m.groupValues[1].length + 1) / 2)
                    items.forEachIndexed { offset, dstHex ->
                        val code = startCode + offset
                        if (code <= endCode) {
                            val decoded = decodeHexUnicode(dstHex)
                            if (decoded.isNotEmpty()) map[code] = decoded
                        }
                    }
                }
                for (m in rangeSimpleRegex.findAll(content)) {
                    val startCode = m.groupValues[1].toIntOrNull(16) ?: continue
                    val endCode = m.groupValues[2].toIntOrNull(16) ?: continue
                    val dstStart = m.groupValues[3].toLongOrNull(16) ?: continue
                    if (endCode < startCode || endCode - startCode > 512) continue
                    maxBytes = maxOf(maxBytes, (m.groupValues[1].length + 1) / 2)
                    val dstBytesLen = (m.groupValues[3].length + 1) / 2
                    for (offset in 0..(endCode - startCode)) {
                        val code = startCode + offset
                        val dstVal = dstStart + offset
                        if (dstBytesLen <= 2) {
                            val cp = dstVal.toInt()
                            if (cp in 1..0xFFFF) map[code] = cp.toChar().toString()
                        } else {
                            val hex = dstVal.toString(16).padStart(dstBytesLen * 2, '0')
                            val decoded = decodeHexUnicode(hex)
                            if (decoded.isNotEmpty()) map[code] = decoded
                        }
                    }
                }
            }
            return map to maxBytes.coerceIn(1, 2)
        }

        private fun decodeHexUnicode(hex: String): String {
            val padded = if (hex.length % 2 == 1) "${hex}0" else hex
            val bytes = ByteArray(padded.length / 2)
            for (i in bytes.indices) {
                bytes[i] = padded.substring(i * 2, i * 2 + 2).toIntOrNull(16)?.toByte() ?: 0
            }
            return when {
                bytes.size >= 2 && bytes.size % 2 == 0 -> String(bytes, Charsets.UTF_16BE)
                bytes.size == 1 -> String(bytes, WINDOWS_1252)
                else -> String(bytes, Charsets.UTF_8)
            }
        }

        private fun resolveContentRefs(pageDict: String): List<Int> {
            val single = Regex("""/Contents\s+(\d+)\s+\d+\s+R""").find(pageDict)
            if (single != null) {
                return listOfNotNull(single.groupValues[1].toIntOrNull())
            }
            val idx = pageDict.indexOf("/Contents")
            if (idx < 0) return emptyList()
            val open = pageDict.indexOf('[', idx)
            val close = if (open >= 0) pageDict.indexOf(']', open) else -1
            if (open < 0 || close <= open) return emptyList()
            return REF_REGEX.findAll(pageDict.substring(open + 1, close))
                .mapNotNull { it.groupValues[1].toIntOrNull() }
                .toList()
        }

        private fun getStreamBytes(objId: Int, rawObj: PdfRawObject): ByteArray? {
            if (rawObj.streamStart < 0 || rawObj.streamEnd <= rawObj.streamStart) return null
            inflatedCache[objId]?.let { return it }
            val rawSlice = data.copyOfRange(rawObj.streamStart, rawObj.streamEnd)
            val result = if (rawObj.dictText.contains("/FlateDecode")) {
                inflateSafely(rawSlice)
            } else {
                if (rawSlice.size > MAX_SINGLE_STREAM_BYTES) null else rawSlice
            }
            if (result != null) {
                inflatedCache[objId] = result
            }
            return result
        }

        private fun inflateSafely(compressed: ByteArray): ByteArray? {
            if (totalInflatedBytes >= MAX_TOTAL_INFLATED_BYTES) return null
            val inflater = Inflater(false)
            return try {
                inflater.setInput(compressed)
                val out = ByteArrayOutputStream(minOf(compressed.size * 3, 65536).coerceAtLeast(1024))
                val buf = ByteArray(8192)
                var produced = 0
                while (!inflater.finished()) {
                    val count = inflater.inflate(buf)
                    if (count == 0) {
                        if (inflater.needsInput() || inflater.needsDictionary()) break
                        continue
                    }
                    produced += count
                    if (produced > MAX_SINGLE_STREAM_BYTES || totalInflatedBytes + produced > MAX_TOTAL_INFLATED_BYTES) {
                        return null
                    }
                    out.write(buf, 0, count)
                }
                totalInflatedBytes += produced
                out.toByteArray()
            } catch (_: Exception) {
                null
            } finally {
                inflater.end()
            }
        }

        private fun extractTextFromContentStream(
            streamBytes: ByteArray,
            fontMap: Map<String, FontInfo>,
            xObjects: Map<String, Int>,
            out: StringBuilder,
            depth: Int,
            visitedForms: MutableSet<Int>
        ) {
            val content = bytesToLatin1(streamBytes, 0, streamBytes.size)
            val n = content.length
            var i = 0
            var inText = false
            var currentFont: FontInfo? = null
            var lastY: Float? = null
            val operands = mutableListOf<String>()
            val numOperands = mutableListOf<Float>()

            fun appendStringOperand(token: String) {
                val decoded = decodePdfStringToken(token, currentFont)
                if (decoded.isNotEmpty()) out.append(decoded)
            }

            while (i < n) {
                val ch = content[i]
                if (ch.isWhitespace()) {
                    i++
                    continue
                }
                // Comment % ... EOL
                if (ch == '%') {
                    while (i < n && content[i] != '\n' && content[i] != '\r') i++
                    continue
                }
                // Literal string (...)
                if (ch == '(') {
                    val (lit, next) = readPdfLiteralString(content, i)
                    operands.add(lit)
                    i = next
                    continue
                }
                // Hex string <...> (skip << dictionary opener)
                if (ch == '<') {
                    if (i + 1 < n && content[i + 1] == '<') {
                        i += 2
                        continue
                    }
                    val close = content.indexOf('>', i + 1)
                    if (close > i) {
                        operands.add(content.substring(i, close + 1))
                        i = close + 1
                        continue
                    }
                    break
                }
                // Array [...] (for TJ)
                if (ch == '[') {
                    val (arrToken, next) = readPdfArray(content, i)
                    operands.add(arrToken)
                    i = next
                    continue
                }
                // Name /...
                if (ch == '/') {
                    val start = i + 1
                    var end = start
                    while (end < n && !content[end].isWhitespace() && content[end] !in "()<>[]{}/%") end++
                    operands.add("/" + content.substring(start, end))
                    i = end
                    continue
                }
                // Number or operator
                val start = i
                while (i < n && !content[i].isWhitespace() && content[i] !in "()<>[]{}/%") i++
                if (i == start) {
                    i++
                    continue
                }
                val token = content.substring(start, i)
                val asFloat = token.toFloatOrNull()
                if (asFloat != null) {
                    numOperands.add(asFloat)
                    if (numOperands.size > 8) numOperands.removeAt(0)
                    continue
                }

                // Operator handling
                when (token) {
                    "BT" -> {
                        inText = true
                        operands.clear()
                        numOperands.clear()
                    }
                    "ET" -> {
                        inText = false
                        if (out.isNotEmpty() && out.last() != '\n') out.append('\n')
                        operands.clear()
                        numOperands.clear()
                    }
                    "Tf" -> {
                        val fontName = operands.lastOrNull { it.startsWith("/") }?.removePrefix("/")
                        if (fontName != null) currentFont = fontMap[fontName]
                        operands.clear()
                        numOperands.clear()
                    }
                    "Td", "TD" -> {
                        if (inText && numOperands.size >= 2) {
                            val ty = numOperands.last()
                            if (kotlin.math.abs(ty) > 2f) {
                                if (out.isNotEmpty() && out.last() != '\n') out.append('\n')
                            } else if (out.isNotEmpty() && !out.last().isWhitespace()) {
                                out.append(' ')
                            }
                        }
                        operands.clear()
                        numOperands.clear()
                    }
                    "Tm" -> {
                        if (inText && numOperands.size >= 6) {
                            val ty = numOperands.last()
                            val prev = lastY
                            if (prev != null && kotlin.math.abs(ty - prev) > 2.5f) {
                                if (out.isNotEmpty() && out.last() != '\n') out.append('\n')
                            } else if (prev != null && out.isNotEmpty() && !out.last().isWhitespace()) {
                                out.append(' ')
                            }
                            lastY = ty
                        }
                        operands.clear()
                        numOperands.clear()
                    }
                    "T*" -> {
                        if (inText && out.isNotEmpty() && out.last() != '\n') out.append('\n')
                        operands.clear()
                        numOperands.clear()
                    }
                    "Tj" -> {
                        if (inText && operands.isNotEmpty()) {
                            appendStringOperand(operands.last())
                        }
                        operands.clear()
                        numOperands.clear()
                    }
                    "'" -> {
                        if (inText) {
                            if (out.isNotEmpty() && out.last() != '\n') out.append('\n')
                            if (operands.isNotEmpty()) appendStringOperand(operands.last())
                        }
                        operands.clear()
                        numOperands.clear()
                    }
                    "\"" -> {
                        if (inText) {
                            if (out.isNotEmpty() && out.last() != '\n') out.append('\n')
                            if (operands.isNotEmpty()) appendStringOperand(operands.last())
                        }
                        operands.clear()
                        numOperands.clear()
                    }
                    "TJ" -> {
                        if (inText && operands.isNotEmpty()) {
                            val arr = operands.last()
                            if (arr.startsWith("[")) {
                                decodeTjArray(arr, currentFont, out)
                            } else {
                                appendStringOperand(arr)
                            }
                        }
                        operands.clear()
                        numOperands.clear()
                    }
                    "Do" -> {
                        if (depth < MAX_FORM_DEPTH) {
                            val xName = operands.lastOrNull { it.startsWith("/") }?.removePrefix("/")
                            val xObjId = xName?.let { xObjects[it] }
                            if (xObjId != null && visitedForms.add(xObjId)) {
                                val formObj = objects[xObjId]
                                if (formObj != null && formObj.dictText.contains("/Form")) {
                                    val formBytes = getStreamBytes(xObjId, formObj)
                                    if (formBytes != null) {
                                        val formRes = extractInlineOrRefResources(formObj.dictText)
                                        val mergedFonts = if (formRes.isNotBlank()) fontMap + resolveFonts(formRes) else fontMap
                                        val mergedXObj = if (formRes.isNotBlank()) xObjects + resolveXObjects(formRes) else xObjects
                                        extractTextFromContentStream(formBytes, mergedFonts, mergedXObj, out, depth + 1, visitedForms)
                                    }
                                }
                            }
                        }
                        operands.clear()
                        numOperands.clear()
                    }
                    else -> {
                        operands.clear()
                        numOperands.clear()
                    }
                }
            }
        }

        private fun decodeTjArray(arrToken: String, font: FontInfo?, out: StringBuilder) {
            val n = arrToken.length
            var i = 1 // skip '['
            while (i < n && arrToken[i] != ']') {
                val c = arrToken[i]
                if (c.isWhitespace()) {
                    i++
                    continue
                }
                if (c == '(') {
                    val (lit, next) = readPdfLiteralString(arrToken, i)
                    out.append(decodePdfStringToken(lit, font))
                    i = next
                    continue
                }
                if (c == '<') {
                    val close = arrToken.indexOf('>', i + 1)
                    if (close > i) {
                        out.append(decodePdfStringToken(arrToken.substring(i, close + 1), font))
                        i = close + 1
                        continue
                    }
                    break
                }
                // Kerning adjustment number
                val start = i
                while (i < n && !arrToken[i].isWhitespace() && arrToken[i] !in "()<>[]") i++
                val num = arrToken.substring(start, i).toFloatOrNull()
                if (num != null && num < -120f) {
                    if (out.isNotEmpty() && !out.last().isWhitespace()) out.append(' ')
                }
            }
        }

        private fun decodePdfStringToken(token: String, font: FontInfo?): String {
            if (token.isEmpty()) return ""
            val bytes = when {
                token.startsWith("(") && token.endsWith(")") -> unescapePdfLiteralBytes(token)
                token.startsWith("<") && token.endsWith(">") -> parseHexBytes(token.substring(1, token.length - 1))
                else -> return ""
            }
            if (bytes.isEmpty()) return ""

            if (font != null && font.toUnicode.isNotEmpty()) {
                val sb = StringBuilder()
                val step = font.maxKeyBytes.coerceIn(1, 2)
                var idx = 0
                while (idx < bytes.size) {
                    val matched = if (step == 2 && idx + 1 < bytes.size) {
                        val code2 = ((bytes[idx].toInt() and 0xFF) shl 8) or (bytes[idx + 1].toInt() and 0xFF)
                        val s2 = font.toUnicode[code2]
                        if (s2 != null) {
                            idx += 2
                            s2
                        } else null
                    } else null

                    if (matched != null) {
                        sb.append(matched)
                    } else {
                        val code1 = bytes[idx].toInt() and 0xFF
                        val s1 = font.toUnicode[code1]
                        if (s1 != null) {
                            sb.append(s1)
                        } else if (code1 >= 32) {
                            sb.append(String(byteArrayOf(bytes[idx]), WINDOWS_1252))
                        }
                        idx++
                    }
                }
                return sb.toString()
            }

            // UTF-16BE BOM fallback
            if (bytes.size >= 2 && (bytes[0].toInt() and 0xFF) == 0xFE && (bytes[1].toInt() and 0xFF) == 0xFF) {
                return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
            }
            return String(bytes, WINDOWS_1252)
        }

        private fun unescapePdfLiteralBytes(token: String): ByteArray {
            val out = ByteArrayOutputStream(token.length)
            var i = 1
            val end = token.length - 1
            while (i < end) {
                val c = token[i]
                if (c == '\\' && i + 1 < end) {
                    val next = token[i + 1]
                    when (next) {
                        'n' -> { out.write('\n'.code); i += 2 }
                        'r' -> { out.write('\r'.code); i += 2 }
                        't' -> { out.write('\t'.code); i += 2 }
                        'b' -> { out.write('\b'.code); i += 2 }
                        'f' -> { out.write('\u000C'.code); i += 2 }
                        '(', ')', '\\' -> { out.write(next.code); i += 2 }
                        '\r' -> {
                            i += if (i + 2 < end && token[i + 2] == '\n') 3 else 2
                        }
                        '\n' -> i += 2
                        in '0'..'7' -> {
                            var oct = 0
                            var digits = 0
                            while (digits < 3 && i + 1 + digits < end && token[i + 1 + digits] in '0'..'7') {
                                oct = (oct shl 3) + (token[i + 1 + digits] - '0')
                                digits++
                            }
                            out.write(oct and 0xFF)
                            i += 1 + digits
                        }
                        else -> { out.write(next.code); i += 2 }
                    }
                } else {
                    out.write(c.code and 0xFF)
                    i++
                }
            }
            return out.toByteArray()
        }

        private fun parseHexBytes(rawHex: String): ByteArray {
            val clean = rawHex.filter { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
            if (clean.isEmpty()) return ByteArray(0)
            val padded = if (clean.length % 2 == 1) "${clean}0" else clean
            val out = ByteArray(padded.length / 2)
            for (i in out.indices) {
                out[i] = padded.substring(i * 2, i * 2 + 2).toIntOrNull(16)?.toByte() ?: 0
            }
            return out
        }

        private fun readPdfLiteralString(src: String, start: Int): Pair<String, Int> {
            var depth = 0
            var i = start
            val n = src.length
            while (i < n) {
                val c = src[i]
                if (c == '\\') {
                    i += 2
                    continue
                }
                if (c == '(') depth++
                else if (c == ')') {
                    depth--
                    if (depth == 0) return src.substring(start, i + 1) to (i + 1)
                }
                i++
            }
            return src.substring(start) to n
        }

        private fun readPdfArray(src: String, start: Int): Pair<String, Int> {
            var depth = 0
            var i = start
            val n = src.length
            while (i < n) {
                val c = src[i]
                if (c == '(') {
                    val (_, next) = readPdfLiteralString(src, i)
                    i = next
                    continue
                }
                if (c == '[') depth++
                else if (c == ']') {
                    depth--
                    if (depth == 0) return src.substring(start, i + 1) to (i + 1)
                }
                i++
            }
            return src.substring(start) to n
        }

        private fun readBalancedPdfDict(src: String, start: Int): String? {
            if (start + 1 >= src.length || src[start] != '<' || src[start + 1] != '<') return null
            var depth = 0
            var i = start
            val n = src.length
            while (i + 1 < n) {
                if (src[i] == '<' && src[i + 1] == '<') {
                    depth++
                    i += 2
                    continue
                }
                if (src[i] == '>' && src[i + 1] == '>') {
                    depth--
                    i += 2
                    if (depth == 0) return src.substring(start, i)
                    continue
                }
                i++
            }
            return null
        }

        private fun readObjHeader(pos: Int): Pair<Int, Int>? {
            if (pos > 0) {
                val prev = data[pos - 1].toInt() and 0xFF
                if (prev != '\n'.code && prev != '\r'.code && prev != ' '.code && prev != '\t'.code) {
                    return null
                }
            }
            var i = pos
            val len = data.size
            if (i >= len || data[i] !in '0'.code.toByte()..'9'.code.toByte()) return null
            var objNum = 0
            while (i < len && data[i] in '0'.code.toByte()..'9'.code.toByte()) {
                objNum = objNum * 10 + (data[i] - '0'.code.toByte())
                if (objNum > 2_000_000) return null
                i++
            }
            if (i >= len || !isPdfSpace(data[i])) return null
            while (i < len && isPdfSpace(data[i])) i++
            if (i >= len || data[i] !in '0'.code.toByte()..'9'.code.toByte()) return null
            while (i < len && data[i] in '0'.code.toByte()..'9'.code.toByte()) i++
            if (i >= len || !isPdfSpace(data[i])) return null
            while (i < len && isPdfSpace(data[i])) i++
            if (i + 3 > len) return null
            if (data[i] == 'o'.code.toByte() && data[i + 1] == 'b'.code.toByte() && data[i + 2] == 'j'.code.toByte()) {
                val after = i + 3
                if (after >= len || isPdfSpace(data[after]) || data[after] == '<'.code.toByte() || data[after] == '['.code.toByte() || data[after] == '/'.code.toByte()) {
                    return objNum to after
                }
            }
            return null
        }

        private fun resolveDirectLength(dictText: String): Int? {
            // Avoid matching indirect "/Length 12 0 R"
            val m = Regex("""/Length\s+(\d+)(?!\s+\d+\s+R)""").find(dictText)
            return m?.groupValues?.get(1)?.toIntOrNull()
        }

        private fun findStreamKeyword(buf: ByteArray, start: Int, end: Int): Int {
            var pos = findKeyword(buf, start, end, STREAM_BYTES)
            while (pos >= 0) {
                val after = pos + 6
                val beforeOk = pos == start || isPdfSpace(buf[pos - 1]) || buf[pos - 1] == '>'.code.toByte()
                val afterOk = after < end && (buf[after] == '\n'.code.toByte() || buf[after] == '\r'.code.toByte())
                if (beforeOk && afterOk) return pos
                pos = findKeyword(buf, pos + 6, end, STREAM_BYTES)
            }
            return -1
        }

        private fun findKeyword(buf: ByteArray, start: Int, end: Int, needle: ByteArray): Int {
            val limit = end - needle.size
            var i = start
            while (i <= limit) {
                if (buf[i] == needle[0]) {
                    var match = true
                    for (j in 1 until needle.size) {
                        if (buf[i + j] != needle[j]) {
                            match = false
                            break
                        }
                    }
                    if (match) return i
                }
                i++
            }
            return -1
        }

        private fun lastIndexOfKeyword(buf: ByteArray, needle: ByteArray): Int {
            val startLimit = (buf.size - 8192).coerceAtLeast(0)
            for (i in (buf.size - needle.size) downTo startLimit) {
                var match = true
                for (j in needle.indices) {
                    if (buf[i + j] != needle[j]) {
                        match = false
                        break
                    }
                }
                if (match) return i
            }
            return -1
        }

        private fun trimTrailingCrlf(buf: ByteArray, start: Int, end: Int): Int {
            var e = end
            if (e > start && buf[e - 1] == '\n'.code.toByte()) e--
            if (e > start && buf[e - 1] == '\r'.code.toByte()) e--
            return e
        }

        private fun isPdfSpace(b: Byte): Boolean =
            b == ' '.code.toByte() || b == '\n'.code.toByte() || b == '\r'.code.toByte() || b == '\t'.code.toByte() || b == 0.toByte()

        private fun bytesToLatin1(buf: ByteArray, start: Int, end: Int): String =
            if (end <= start) "" else String(buf, start, end - start, Charsets.ISO_8859_1)

        private fun cleanupExtractedText(raw: String): String {
            return raw
                .replace("\u0000", "")
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .lines()
                .map { line -> line.replace(Regex("""[ \t]{2,}"""), " ").trim() }
                .joinToString("\n")
                .replace(Regex("""\n{3,}"""), "\n\n")
                .trim()
        }

        companion object {
            private val STREAM_BYTES = "stream".toByteArray(Charsets.US_ASCII)
            private val END_STREAM_BYTES = "endstream".toByteArray(Charsets.US_ASCII)
            private val END_OBJ_BYTES = "endobj".toByteArray(Charsets.US_ASCII)
            private val TRAILER_BYTES = "trailer".toByteArray(Charsets.US_ASCII)
            private val REF_REGEX = Regex("""(\d+)\s+\d+\s+R""")
            private val CATALOG_TYPE_REGEX = Regex("""/Type\s*/Catalog\b""")
            private val PAGES_TYPE_REGEX = Regex("""/Type\s*/Pages\b""")
            private val PAGE_TYPE_REGEX = Regex("""/Type\s*/Page\b""")
        }
    }
}
