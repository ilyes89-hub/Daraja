package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.math.max

/**
 * Zero-dependency image loader, EXIF orienter, downscaler, and JPEG compressor for Daraja AI.
 * - Downscales off the main thread (`Dispatchers.IO`) to `maxDimension = 1280px`.
 * - Compresses to JPEG at `quality = 75` (stepping down only if needed to stay strictly `< 1.5 MB`).
 * - Stores local preview under `filesDir/daraja_ai/images/` (automatically wiped on logout).
 */
object DarajaAiImageProcessor {

    private const val MAX_DIMENSION_PX = 1280
    private const val INITIAL_JPEG_QUALITY = 75
    private const val MAX_JPEG_BYTES = 1_450_000 // Strictly < 1.5 MB
    private const val MAX_RAW_BYTES = 20L * 1024L * 1024L

    suspend fun importAndCompressImage(
        context: Context,
        uri: Uri
    ): DarajaAiImageAttachment? = withContext(Dispatchers.IO) {
        val resolver = context.applicationContext.contentResolver
        var decoded: Bitmap? = null
        var transformed: Bitmap? = null
        try {
            // 1. Read bounds only to compute safe inSampleSize (prevents OOM on high-MP photos)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sampleSize = 1
            val longest = max(bounds.outWidth, bounds.outHeight)
            while (longest / sampleSize > MAX_DIMENSION_PX * 2) {
                sampleSize *= 2
            }

            // 2. Read EXIF orientation if available
            val orientation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                runCatching {
                    resolver.openInputStream(uri)?.use { stream ->
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                    } ?: ExifInterface.ORIENTATION_NORMAL
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            } else {
                ExifInterface.ORIENTATION_NORMAL
            }

            // 3. Decode downsampled bitmap
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            // 4. Apply EXIF rotation + exact scale to MAX_DIMENSION_PX
            val matrix = buildTransformMatrix(decoded.width, decoded.height, orientation)
            transformed = Bitmap.createBitmap(
                decoded, 0, 0, decoded.width, decoded.height, matrix, true
            )
            val finalBmp = transformed

            // 5. Compress to JPEG staying strictly under 1.5 MB
            val qualities = intArrayOf(INITIAL_JPEG_QUALITY, 65, 55, 45)
            var jpegBytes: ByteArray? = null
            for (q in qualities) {
                val baos = ByteArrayOutputStream()
                finalBmp.compress(Bitmap.CompressFormat.JPEG, q, baos)
                val candidate = baos.toByteArray()
                jpegBytes = candidate
                if (candidate.size <= MAX_JPEG_BYTES) break
            }
            val finalBytes = jpegBytes ?: return@withContext null
            if (finalBytes.isEmpty() || finalBytes.size > MAX_RAW_BYTES) return@withContext null

            // 6. Save atomically under filesDir/daraja_ai/images/
            val id = "img_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val fileName = "$id.jpg"
            val target = File(DarajaAiStore.imagesDir(context), fileName)
            if (!DarajaAiStore.writeAtomicBytes(target, finalBytes)) {
                return@withContext null
            }

            DarajaAiImageAttachment(
                id = id,
                fileName = fileName,
                mimeType = "image/jpeg",
                sizeBytes = finalBytes.size.toLong(),
                widthPx = finalBmp.width,
                heightPx = finalBmp.height
            )
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        } finally {
            if (transformed != null && transformed !== decoded && !transformed.isRecycled) {
                transformed.recycle()
            }
            if (decoded != null && !decoded.isRecycled) {
                decoded.recycle()
            }
        }
    }

    suspend fun loadImagePayload(
        context: Context,
        attachment: DarajaAiImageAttachment
    ): DarajaAiImagePayload? = withContext(Dispatchers.IO) {
        val file = DarajaAiStore.resolveImageFile(context, attachment.fileName) ?: return@withContext null
        runCatching {
            val bytes = file.readBytes()
            if (bytes.isEmpty() || bytes.size > 2_000_000) return@runCatching null
            DarajaAiImagePayload(
                mimeType = attachment.mimeType.ifBlank { "image/jpeg" },
                base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            )
        }.getOrNull()
    }

    suspend fun loadThumbnailBitmap(
        context: Context,
        attachment: DarajaAiImageAttachment,
        maxPx: Int = 240
    ): Bitmap? = withContext(Dispatchers.IO) {
        val file = DarajaAiStore.resolveImageFile(context, attachment.fileName) ?: return@withContext null
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            val longest = max(bounds.outWidth, bounds.outHeight)
            while (longest / sample > maxPx * 2) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    fun buildExtractTextPrompt(language: DarajaAiLanguage): String = when (language) {
        DarajaAiLanguage.AR ->
            "استخرج كل النص الظاهر في هذه الصورة بدقة تامة كما هو (مع الحفاظ على الصيغ الرياضية واللغة الأصلية)، ثم قدّم شرحاً موجزاً ومنظماً له."
        DarajaAiLanguage.DZ_DARJA ->
            "خرّجلي كامل النص اللي راه في هاذ الصورة بدقة كما هو (مع الحفاظ على المعادلات والمصطلحات العلمية)، ومن بعد اشرحلي واش فيها بوضوح."
        DarajaAiLanguage.FR ->
            "Extrais fidèlement tout le texte visible dans cette image (en conservant les formules et termes scientifiques), puis donne une explication claire et structurée."
        DarajaAiLanguage.EN ->
            "Accurately extract all visible text from this image (preserving equations and exact scientific terms), then provide a clear, structured explanation."
    }

    private fun buildTransformMatrix(width: Int, height: Int, orientation: Int): Matrix {
        val matrix = Matrix()
        var outW = width
        var outH = height
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> {
                matrix.postRotate(90f)
                outW = height; outH = width
            }
            ExifInterface.ORIENTATION_ROTATE_180 -> {
                matrix.postRotate(180f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> {
                matrix.postRotate(270f)
                outW = height; outH = width
            }
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> {
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.postScale(1f, -1f)
            }
        }
        val maxSide = max(outW, outH)
        if (maxSide > MAX_DIMENSION_PX) {
            val scale = MAX_DIMENSION_PX.toFloat() / maxSide.toFloat()
            matrix.postScale(scale, scale)
        }
        return matrix
    }
}
