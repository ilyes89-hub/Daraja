package com.example.scholarship

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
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
 * Zero-dependency photo-to-PDF converter for the Daraja Scholarship (Eminha) Assistant.
 * Uses Android's built-in `android.graphics.pdf.PdfDocument`, preserves EXIF orientation,
 * fits photos crisply on A4 pages with balanced compression, and saves each document slot
 * as a separate PDF (NO ZIP) under `Documents/Daraja/Dossier_Bourse/`.
 */
object ScholarshipPdfConverter {
    private const val A4_WIDTH_PT = 595
    private const val A4_HEIGHT_PT = 842
    private const val PAGE_MARGIN_PT = 20f
    private const val MAX_BITMAP_DIM_PX = 1480
    private const val JPEG_QUALITY = 80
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

    /**
     * Copies a gallery URI or camera file into app-private slot storage with EXIF rotation
     * and safe downscaling so multi-page previews stay fast and survive process restarts.
     */
    suspend fun importPageImage(
        context: Context,
        slotId: String,
        sourceUri: Uri
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeNormalizedBitmap(context, sourceUri, MAX_BITMAP_DIM_PX) ?: return@runCatching null
            val destDir = ScholarshipStore.slotPagesDir(context, slotId)
            val destFile = File(destDir, "page_${System.currentTimeMillis()}_${(100..999).random()}.jpg")
            FileOutputStream(destFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
            }
            bitmap.recycle()
            destFile.absolutePath
        }.getOrNull()
    }

    suspend fun importPageFile(
        context: Context,
        slotId: String,
        sourceFile: File
    ): String? = withContext(Dispatchers.IO) {
        if (!sourceFile.exists() || sourceFile.length() == 0L) return@withContext null
        val path = importPageImage(context, slotId, Uri.fromFile(sourceFile))
        runCatching { sourceFile.delete() }
        path
    }

    /**
     * Converts all captured image pages for one document slot into a single clean A4 PDF.
     */
    suspend fun convertSlotToPdf(
        context: Context,
        slot: ScholarshipDocumentSlot,
        pageImagePaths: List<String>
    ): GeneratedScholarshipPdf? = withContext(Dispatchers.IO) {
        val existingFiles = pageImagePaths.map { File(it) }.filter { it.exists() && it.length() > 0L }
        if (existingFiles.isEmpty()) return@withContext null

        val pdfDoc = PdfDocument()
        val drawPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        var addedPages = 0

        try {
            existingFiles.forEach { imgFile ->
                val raw = decodeNormalizedBitmap(context, Uri.fromFile(imgFile), 1240) ?: return@forEach
                // Recompress slightly to keep generated Eminha PDFs crisp & compact
                val compactBytes = ByteArrayOutputStream().use { out ->
                    raw.compress(Bitmap.CompressFormat.JPEG, 78, out)
                    out.toByteArray()
                }
                raw.recycle()
                val pageBitmap = BitmapFactory.decodeByteArray(compactBytes, 0, compactBytes.size)
                    ?: return@forEach

                addedPages++
                val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, addedPages).create()
                val page = pdfDoc.startPage(pageInfo)
                val canvas: Canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val availW = A4_WIDTH_PT - PAGE_MARGIN_PT * 2
                val availH = A4_HEIGHT_PT - PAGE_MARGIN_PT * 2
                val scale = min(availW / pageBitmap.width.toFloat(), availH / pageBitmap.height.toFloat())
                val drawW = pageBitmap.width * scale
                val drawH = pageBitmap.height * scale
                val left = (A4_WIDTH_PT - drawW) / 2f
                val top = (A4_HEIGHT_PT - drawH) / 2f

                canvas.drawBitmap(pageBitmap, null, RectF(left, top, left + drawW, top + drawH), drawPaint)
                pageBitmap.recycle()
                pdfDoc.finishPage(page)
            }

            if (addedPages == 0) return@withContext null

            val internalDir = File(context.applicationContext.filesDir, INTERNAL_PDF_DIR).apply { mkdirs() }
            val internalFile = File(internalDir, slot.pdfFileName)
            FileOutputStream(internalFile).use { fos ->
                pdfDoc.writeTo(fos)
            }

            val displayPath = saveToDocumentsDossier(context, internalFile, slot.pdfFileName)

            GeneratedScholarshipPdf(
                slotId = slot.id,
                titleAr = slot.titleAr,
                slotLabelFr = slot.slotLabelFr,
                pdfFileName = slot.pdfFileName,
                pageCount = addedPages,
                fileSizeBytes = internalFile.length(),
                internalFilePath = internalFile.absolutePath,
                displayPath = displayPath,
                createdAtMs = System.currentTimeMillis()
            )
        } catch (_: Exception) {
            null
        } finally {
            runCatching { pdfDoc.close() }
        }
    }

    private fun saveToDocumentsDossier(
        context: Context,
        sourceFile: File,
        fileName: String
    ): String {
        val relativeFolder = "${Environment.DIRECTORY_DOCUMENTS}/Daraja/Dossier_Bourse"
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                // Replace any previous PDF with the same filename in the dossier folder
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
                val dest = File(extDir, fileName)
                sourceFile.copyTo(dest, overwrite = true)
                "${ScholarshipDocumentEngine.EXPORT_FOLDER_DISPLAY}/$fileName"
            }
        } catch (_: Exception) {
            "${ScholarshipDocumentEngine.EXPORT_FOLDER_DISPLAY}/$fileName"
        }
    }

    private fun decodeNormalizedBitmap(
        context: Context,
        uri: Uri,
        maxDimension: Int
    ): Bitmap? {
        return try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            val largest = max(bounds.outWidth, bounds.outHeight)
            while (largest / sampleSize > maxDimension * 1.5f) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val raw = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
                ?: return null

            val rotationDeg = readExifRotationDegrees(context, uri)
            val rotated = if (rotationDeg != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDeg) }
                val res = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
                if (res != raw) raw.recycle()
                res
            } else {
                raw
            }

            val curMax = max(rotated.width, rotated.height)
            if (curMax > maxDimension) {
                val ratio = maxDimension.toFloat() / curMax.toFloat()
                val scaledW = (rotated.width * ratio).toInt().coerceAtLeast(1)
                val scaledH = (rotated.height * ratio).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(rotated, scaledW, scaledH, true)
                if (scaled != rotated) rotated.recycle()
                scaled
            } else {
                rotated
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readExifRotationDegrees(context: Context, uri: Uri): Float {
        return runCatching {
            val orientation = context.contentResolver.openInputStream(uri)?.use { inp ->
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
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(ScholarshipDocumentEngine.EMINHA_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
