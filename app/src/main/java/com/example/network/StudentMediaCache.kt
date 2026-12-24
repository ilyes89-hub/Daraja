package com.example.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import java.io.File

/**
 * Safely caches the official student photo and university logo inside app-internal storage
 * (`context.filesDir/daraja_media/`) for fast offline display without broad storage permissions.
 */
object StudentMediaCache {
    private const val MEDIA_DIR = "daraja_media"

    private fun dir(context: Context): File =
        File(context.applicationContext.filesDir, MEDIA_DIR).apply { mkdirs() }

    private fun studentPhotoFile(context: Context, uuid: String): File =
        File(dir(context), "student_photo_${sanitizeKey(uuid)}.img")

    private fun universityLogoFile(context: Context, etabId: Int): File =
        File(dir(context), "univ_logo_${etabId}.img")

    private fun sanitizeKey(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(48)

    fun saveStudentPhotoBase64(context: Context, uuid: String, rawOrBase64: String?): String? {
        if (uuid.isBlank() || rawOrBase64.isNullOrBlank()) return null
        val bytes = decodeImageBytes(rawOrBase64) ?: return null
        return try {
            studentPhotoFile(context, uuid).writeBytes(bytes)
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    fun saveStudentPhotoBytes(context: Context, uuid: String, bytes: ByteArray): String? {
        if (uuid.isBlank() || bytes.isEmpty()) return null
        if (!isDecodableImage(bytes)) return null
        return try {
            studentPhotoFile(context, uuid).writeBytes(bytes)
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    fun loadStudentPhotoBase64(context: Context, uuid: String?): String? {
        if (uuid.isNullOrBlank()) return null
        return try {
            val file = studentPhotoFile(context, uuid)
            if (!file.exists() || file.length() == 0L) null
            else Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    fun saveUniversityLogoBase64(context: Context, etabId: Int, rawOrBase64: String?): String? {
        if (etabId <= 0 || rawOrBase64.isNullOrBlank()) return null
        val bytes = decodeImageBytes(rawOrBase64) ?: return null
        return try {
            universityLogoFile(context, etabId).writeBytes(bytes)
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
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
            else Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBitmap(base64Str: String?): Bitmap? {
        if (base64Str.isNullOrBlank()) return null
        return try {
            val clean = base64Str.substringAfter("base64,", base64Str).trim()
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun decodeImageBytes(rawOrBase64: String): ByteArray? {
        val clean = rawOrBase64.trim().trim('"').substringAfter("base64,", rawOrBase64.trim().trim('"'))
        return try {
            val bytes = Base64.decode(clean, Base64.DEFAULT)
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
            val d = File(context.applicationContext.filesDir, MEDIA_DIR)
            if (d.exists()) d.deleteRecursively()
        } catch (_: Exception) {
            // Ignore
        }
    }
}
