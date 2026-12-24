package com.example.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * Safely caches the official student photo (`context.filesDir/student_photo.img` + per-uuid copy)
 * and university logo inside app-internal storage for fast offline display without broad storage permissions.
 */
object StudentMediaCache {
    private const val MEDIA_DIR = "daraja_media"
    private const val PRIMARY_PHOTO_NAME = "student_photo.img"

    private fun dir(context: Context): File =
        File(context.applicationContext.filesDir, MEDIA_DIR).apply { mkdirs() }

    private fun primaryStudentPhotoFile(context: Context): File =
        File(context.applicationContext.filesDir, PRIMARY_PHOTO_NAME)

    private fun studentPhotoFile(context: Context, uuid: String): File =
        File(dir(context), "student_photo_${sanitizeKey(uuid)}.img")

    private fun universityLogoFile(context: Context, etabId: Int): File =
        File(dir(context), "univ_logo_${etabId}.img")

    private fun sanitizeKey(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(48)

    fun saveStudentPhotoBase64(context: Context, uuid: String, rawOrBase64: String?): String? {
        if (uuid.isBlank() || rawOrBase64.isNullOrBlank()) return null
        val bytes = decodeImageBytes(rawOrBase64) ?: return null
        return saveStudentPhotoBytes(context, uuid, bytes)
    }

    fun saveStudentPhotoBytes(context: Context, uuid: String, bytes: ByteArray): String? {
        if (uuid.isBlank() || bytes.isEmpty()) return null
        if (!isDecodableImage(bytes)) return null
        return try {
            primaryStudentPhotoFile(context).writeBytes(bytes)
            studentPhotoFile(context, uuid).writeBytes(bytes)
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    fun loadStudentPhotoBase64(context: Context, uuid: String?): String? {
        if (uuid.isNullOrBlank()) return null
        return try {
            val uuidFile = studentPhotoFile(context, uuid)
            val file = when {
                uuidFile.exists() && uuidFile.length() > 0L -> uuidFile
                primaryStudentPhotoFile(context).exists() && primaryStudentPhotoFile(context).length() > 0L -> primaryStudentPhotoFile(context)
                else -> return null
            }
            val bytes = file.readBytes()
            if (!isDecodableImage(bytes)) null
            else Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    fun saveUniversityLogoBase64(context: Context, etabId: Int, rawOrBase64: String?): String? {
        if (etabId <= 0 || rawOrBase64.isNullOrBlank()) return null
        val bytes = decodeImageBytes(rawOrBase64) ?: return null
        return saveUniversityLogoBytes(context, etabId, bytes)
    }

    fun saveUniversityLogoBytes(context: Context, etabId: Int, bytes: ByteArray): String? {
        if (etabId <= 0 || bytes.isEmpty()) return null
        if (!isDecodableImage(bytes)) return null
        return try {
            universityLogoFile(context, etabId).writeBytes(bytes)
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    fun loadUniversityLogoBase64(context: Context, etabId: Int?): String? {
        if (etabId == null || etabId <= 0) return null
        return try {
            val file = universityLogoFile(context, etabId)
            if (!file.exists() || file.length() == 0L) null
            else {
                val bytes = file.readBytes()
                if (!isDecodableImage(bytes)) null
                else Base64.encodeToString(bytes, Base64.NO_WRAP)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBitmap(base64Str: String?): Bitmap? {
        if (base64Str.isNullOrBlank()) return null
        return try {
            val bytes = decodeImageBytes(base64Str) ?: return null
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun decodeBitmapOffMain(base64Str: String?): Bitmap? = withContext(Dispatchers.Default) {
        decodeBitmap(base64Str)
    }

    /**
     * Extracts Base64 image data from raw Base64, data URLs (`data:image/...;base64,...`),
     * or JSON wrappers (`{"image":"..."}`, `{"data":"..."}`, `{"base64":"..."}`, etc.).
     */
    fun decodeImageBytes(rawOrBase64: String): ByteArray? {
        var candidate = rawOrBase64.trim()
        if (candidate.startsWith("{")) {
            candidate = runCatching {
                val obj = JSONObject(candidate)
                val keys = listOf("image", "photo", "logo", "data", "base64", "content", "result", "file", "img")
                keys.firstNotNullOfOrNull { k ->
                    obj.optString(k).takeIf { it.isNotBlank() && it != "null" }
                } ?: candidate
            }.getOrDefault(candidate)
        }
        val stripped = candidate
            .trim()
            .trim('"')
            .substringAfter("base64,", candidate.trim().trim('"'))
            .replace("\\n", "")
            .replace("\\r", "")
            .replace("\\/", "/")
            .replace(Regex("\\s+"), "")
        if (stripped.length < 24) return null
        return try {
            val bytes = Base64.decode(stripped, Base64.DEFAULT)
            if (isDecodableImage(bytes)) bytes else null
        } catch (_: Exception) {
            null
        }
    }

    private fun isDecodableImage(bytes: ByteArray): Boolean {
        if (bytes.size < 16) return false
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        return opts.outWidth > 0 && opts.outHeight > 0
    }

    fun clearAll(context: Context) {
        try {
            val primary = primaryStudentPhotoFile(context)
            if (primary.exists()) primary.delete()
            val d = File(context.applicationContext.filesDir, MEDIA_DIR)
            if (d.exists()) d.deleteRecursively()
        } catch (_: Exception) {
            // Ignore
        }
    }
}
