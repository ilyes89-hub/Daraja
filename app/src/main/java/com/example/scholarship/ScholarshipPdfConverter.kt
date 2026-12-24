package com.example.scholarship

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Built-in `android.graphics.pdf.PdfDocument` A4 (`595×842 pt`, margin `24 pt`) converter
 * implementing the exact progressive quality ladder for `1 MB` (max 0.95 MB) and
 * `2 MB` (max 1.92 MB) presets, plus 90° rotation and scan enhancement (contrast 1.18, brightness 1.05).
 */
object ScholarshipPdfConverter {
    private const val A4_WIDTH_PT = 595
    private const val A4_HEIGHT_PT = 842
    private const val PAGE_MARGIN_PT = 24f
    private const val IMPORT_MAX_DIM_PX = 1600
    private const val INTERNAL_PDF_DIR = "pdfs/dossier_bourse"
    private const val CAMERA_CACHE_DIR = "scholarship_cam"

    fun createCameraOutputUri(context: Context): Pair<Uri, File> {
        val camDir = File(context.applicationContext.cacheDir, CAMERA_CACHE_DIR).apply { mkdirs() }
        val file = File(camDir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context.applicationContext,
            "${context.packageName}.fileprovider",
            file
        )
        return uri to file
    }

    suspend fun importPageImage(
        context: Context,
        itemId: String,
        sourceUri: Uri
    ): CapturedPage? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeNormalizedBitmap(context, sourceUri, IMPORT_MAX_DIM_PX) ?: return@runCatching null
            val destDir = ScholarshipStore.itemPagesDir(context, itemId)
            val destFile = File(destDir, "page_${System.currentTimeMillis()}_${(100..999).random()}.jpg")
            FileOutputStream(destFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 86, fos)
            }
            bitmap.recycle()
            CapturedPage(path = destFile.absolutePath, enhanced = false)
        }.getOrNull()
    }

    suspend fun importPageFile(
        context: Context,
        itemId: String,
        sourceFile: File
    ): CapturedPage? = withContext(Dispatchers.IO) {
        if (!sourceFile.exists() || sourceFile.length() == 0L) return@withContext null
        val page = importPageImage(context, itemId, Uri.fromFile(sourceFile))
        runCatching { sourceFile.delete() }
        page
    }

    suspend fun rotatePage90Degrees(pagePath: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(pagePath)
            if (!file.exists()) return@runCatching false
            val src = BitmapFactory.decodeFile(file.absolutePath) ?: return@runCatching false
            val matrix = Matrix().apply { postRotate(90f) }
            val rotated = Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
            if (rotated != src) src.recycle()
            FileOutputStream(file).use { fos ->
                rotated.compress(Bitmap.CompressFormat.JPEG, 86, fos)
            }
            rotated.recycle()
            true
        }.getOrDefault(false)
    }

    /**
     * Generates a single separate PDF for one `DocPdfBundle` (merging all captured pages
     * of its child items in order) using the exact progressive resize/JPEG quality ladder.
     */
    suspend fun convertBundleToPdf(
        context: Context,
        bundle: DocPdfBundle,
        pagesByItem: Map<String, List<CapturedPage>>,
        preset: PdfSizePreset,
        forceEnhance: Boolean = false
    ): GeneratedScholarshipPdf? = withContext(Dispatchers.IO) {
        val orderedPages = bundle.items.flatMap { item ->
            pagesByItem[item.id].orEmpty().filter { File(it.path).exists() }
        }
        if (orderedPages.isEmpty()) return@withContext null

        var bestBytes: ByteArray? = null
        var bestPageCount = 0

        for ((maxDim, jpegQuality) in preset.ladder) {
            val bytes = renderPdfBytes(orderedPages, maxDim, jpegQuality, forceEnhance) ?: continue
            bestBytes = bytes
            bestPageCount = orderedPages.size
            if (bytes.size.toLong() <= preset.maxBytes) break
        }

        val finalBytes = bestBytes ?: return@withContext null
        val exceededTarget = finalBytes.size.toLong() > preset.maxBytes

        val internalDir = File(context.applicationContext.filesDir, INTERNAL_PDF_DIR).apply { mkdirs() }
        val internalFile = File(internalDir, bundle.pdfFileName)
        FileOutputStream(internalFile).use { it.write(finalBytes) }

        val displayPath = saveToDocumentsDossier(context, internalFile, bundle.pdfFileName)

        GeneratedScholarshipPdf(
            bundleId = bundle.id,
            titleAr = bundle.titleAr,
            slotLabelFr = bundle.portalSlotLabel,
            pdfFileName = bundle.pdfFileName,
            pageCount = bestPageCount,
            fileSizeBytes = internalFile.length(),
            internalFilePath = internalFile.absolutePath,
            displayPath = displayPath,
            createdAtMs = System.currentTimeMillis(),
            exceededTarget = exceededTarget
        )
    }

    private fun renderPdfBytes(
        pages: List<CapturedPage>,
        maxDim: Int,
        jpegQuality: Int,
        forceEnhance: Boolean
    ): ByteArray? {
        val pdfDoc = PdfDocument()
        val drawPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        var pageNum = 0

        return try {
            pages.forEach { captured ->
                val raw = decodeFileScaled(captured.path, maxDim) ?: return@forEach
                val processed = if (forceEnhance || captured.enhanced) applyScanEnhancement(raw) else raw
                if (processed != raw) raw.recycle()

                val jpegBytes = ByteArrayOutputStream().use { out ->
                    processed.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out)
                    out.toByteArray()
                }
                processed.recycle()
                val pageBmp = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size) ?: return@forEach

                pageNum++
                val page = pdfDoc.startPage(
                    PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageNum).create()
                )
                val canvas: Canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val availW = A4_WIDTH_PT - PAGE_MARGIN_PT * 2f
                val availH = A4_HEIGHT_PT - PAGE_MARGIN_PT * 2f
                val scale = min(availW / pageBmp.width.toFloat(), availH / pageBmp.height.toFloat())
                val drawW = pageBmp.width * scale
                val drawH = pageBmp.height * scale
                val left = (A4_WIDTH_PT - drawW) / 2f
                val top = (A4_HEIGHT_PT - drawH) / 2f

                canvas.drawBitmap(pageBmp, null, RectF(left, top, left + drawW, top + drawH), drawPaint)
                pageBmp.recycle()
                pdfDoc.finishPage(page)
            }
            if (pageNum == 0) return null
            ByteArrayOutputStream().use { out ->
                pdfDoc.writeTo(out)
                out.toByteArray()
            }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { pdfDoc.close() }
        }
    }

    /**
     * Exact scan enhancement filter: contrast 1.18, brightness 1.05.
     */
    private fun applyScanEnhancement(src: Bitmap): Bitmap {
        val contrast = 1.18f
        val brightness = 1.05f
        val scale = contrast * brightness
        val translate = (-0.5f * contrast + 0.5f) * 255f
        val cm = ColorMatrix(
            floatArrayOf(
                scale, 0f, 0f, 0f, translate,
                0f, scale, 0f, 0f, translate,
                0f, 0f, scale, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    private fun decodeFileScaled(path: String, maxDimension: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sampleSize = 1
            val largest = max(bounds.outWidth, bounds.outHeight)
            while (largest / sampleSize > maxDimension * 1.5f) sampleSize *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val raw = BitmapFactory.decodeFile(path, opts) ?: return null
            val curMax = max(raw.width, raw.height)
            if (curMax > maxDimension) {
                val ratio = maxDimension.toFloat() / curMax.toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * ratio).toInt().coerceAtLeast(1),
                    (raw.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
                if (scaled != raw) raw.recycle()
                scaled
            } else raw
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeNormalizedBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        return try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            val largest = max(bounds.outWidth, bounds.outHeight)
            while (largest / sampleSize > maxDimension * 1.5f) sampleSize *= 2
            val raw = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(
                    it,
                    null,
                    BitmapFactory.Options().apply {
                        inSampleSize = sampleSize
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                )
            } ?: return null

            val rotationDeg = runCatching {
                val orientation = resolver.openInputStream(uri)?.use { inp ->
                    ExifInterface(inp).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
                when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }.getOrDefault(0f)

            val rotated = if (rotationDeg != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDeg) }
                val res = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
                if (res != raw) raw.recycle()
                res
            } else raw

            val curMax = max(rotated.width, rotated.height)
            if (curMax > maxDimension) {
                val ratio = maxDimension.toFloat() / curMax.toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    rotated,
                    (rotated.width * ratio).toInt().coerceAtLeast(1),
                    (rotated.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
                if (scaled != rotated) rotated.recycle()
                scaled
            } else rotated
        } catch (_: Exception) {
            null
        }
    }

    private fun saveToDocumentsDossier(context: Context, sourceFile: File, fileName: String): String {
        val relativeFolder = "${Environment.DIRECTORY_DOCUMENTS}/Daraja/Dossier_Bourse"
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val collection = MediaStore.Files.getContentUri("external")
                runCatching {
                    val sel = "${MediaStore.MediaColumns.DISPLAY_NAME}=? AND ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
                    resolver.delete(collection, sel, arrayOf(fileName, "%Daraja/Dossier_Bourse%"))
                }
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relativeFolder)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = resolver.insert(collection, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        sourceFile.inputStream().use { inp -> inp.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                "${ScholarshipDocumentEngine.EXPORT_FOLDER_DISPLAY}/$fileName"
            } else {
                val extDir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),
                    "Daraja/Dossier_Bourse"
                ).apply { mkdirs() }
                sourceFile.copyTo(File(extDir, fileName), overwrite = true)
                "${ScholarshipDocumentEngine.EXPORT_FOLDER_DISPLAY}/$fileName"
            }
        } catch (_: Exception) {
            "${ScholarshipDocumentEngine.EXPORT_FOLDER_DISPLAY}/$fileName"
        }
    }

    fun shareUriFor(context: Context, pdf: GeneratedScholarshipPdf): Uri? {
        val file = File(pdf.internalFilePath)
        if (!file.exists()) return null
        return runCatching {
            FileProvider.getUriForFile(
                context.applicationContext,
                "${context.packageName}.fileprovider",
                file
            )
        }.getOrNull()
    }

    fun previewPdf(context: Context, pdf: GeneratedScholarshipPdf) {
        val uri = shareUriFor(context, pdf) ?: return
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "معاينة ${pdf.pdfFileName}")) }
    }

    fun shareSinglePdf(context: Context, pdf: GeneratedScholarshipPdf) {
        val uri = shareUriFor(context, pdf) ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, pdf.pdfFileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "مشاركة ${pdf.pdfFileName}")) }
    }

    fun shareAllPdfs(context: Context, pdfs: List<GeneratedScholarshipPdf>) {
        val uris = ArrayList(pdfs.mapNotNull { shareUriFor(context, it) })
        if (uris.isEmpty()) return
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "application/pdf"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            putExtra(Intent.EXTRA_SUBJECT, "ملفات المنحة الجامعية (Dossier Bourse)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "مشاركة كل ملفات PDF")) }
    }

    fun openEminhaPortal(context: Context) {
        ScholarshipContentData.openAllowlistedUrl(context, ScholarshipContentData.URL_EMINHA)
    }
}
