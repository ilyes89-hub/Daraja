package com.example.wallet

import android.net.Uri
import androidx.annotation.DrawableRes
import com.example.R
import com.example.i18n.AppLanguage
import org.json.JSONObject
import java.util.Locale

enum class WalletDocumentCategory(
    val code: String,
    val labelAr: String,
    val labelFr: String,
    val labelEn: String,
    @param:DrawableRes val iconResId: Int
) {
    ENROLLMENT(
        code = "ENROLLMENT",
        labelAr = "شهادة التسجيل",
        labelFr = "Certificat de scolarité",
        labelEn = "Enrollment Certificate",
        iconResId = R.drawable.ic_3d_certificate
    ),
    TRANSCRIPT(
        code = "TRANSCRIPT",
        labelAr = "كشف النقاط",
        labelFr = "Relevé de notes",
        labelEn = "Transcript",
        iconResId = R.drawable.ic_3d_pdf_export
    ),
    SUCCESS_CERT(
        code = "SUCCESS_CERT",
        labelAr = "شهادة النجاح",
        labelFr = "Attestation de réussite",
        labelEn = "Success Certificate",
        iconResId = R.drawable.ic_3d_academic_progress
    ),
    STUDENT_CARD(
        code = "STUDENT_CARD",
        labelAr = "بطاقة الطالب",
        labelFr = "Carte d'étudiant",
        labelEn = "Student Card",
        iconResId = R.drawable.ic_3d_student_card
    ),
    SCHOLARSHIP(
        code = "SCHOLARSHIP",
        labelAr = "المنحة",
        labelFr = "Bourse",
        labelEn = "Scholarship",
        iconResId = R.drawable.ic_3d_scholarship
    ),
    RESIDENCE(
        code = "RESIDENCE",
        labelAr = "الإقامة",
        labelFr = "Hébergement",
        labelEn = "Residence",
        iconResId = R.drawable.ic_3d_residence
    ),
    OTHER(
        code = "OTHER",
        labelAr = "أخرى",
        labelFr = "Autres",
        labelEn = "Other",
        iconResId = R.drawable.ic_3d_library
    );

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.FRENCH -> labelFr
        AppLanguage.ENGLISH -> labelEn
    }

    companion object {
        fun fromCode(code: String?): WalletDocumentCategory =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: OTHER
    }
}

data class WalletDocument(
    val id: String,
    val title: String,
    val category: WalletDocumentCategory,
    val academicYear: String = "",
    val mimeType: String,
    val sizeBytes: Long,
    val pageCount: Int = 1,
    val notes: String = "",
    val isPinned: Boolean = false,
    val addedAtMillis: Long = System.currentTimeMillis(),
    val expiryDateIso: String = "",
    val encryptedFileName: String
) {
    val isPdf: Boolean
        get() = mimeType.equals("application/pdf", ignoreCase = true)

    val isImage: Boolean
        get() = mimeType.startsWith("image/", ignoreCase = true)

    val fileExtension: String
        get() = when {
            isPdf -> "pdf"
            mimeType.contains("png", ignoreCase = true) -> "png"
            mimeType.contains("webp", ignoreCase = true) -> "webp"
            isImage -> "jpg"
            else -> "bin"
        }

    fun formattedSize(): String = when {
        sizeBytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", sizeBytes / (1024.0 * 1024.0))
        sizeBytes >= 1024L -> String.format(Locale.US, "%.0f KB", sizeBytes / 1024.0)
        else -> "$sizeBytes B"
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("category", category.code)
        put("academicYear", academicYear)
        put("mimeType", mimeType)
        put("sizeBytes", sizeBytes)
        put("pageCount", pageCount)
        put("notes", notes)
        put("isPinned", isPinned)
        put("addedAtMillis", addedAtMillis)
        put("expiryDateIso", expiryDateIso)
        put("encryptedFileName", encryptedFileName)
    }

    companion object {
        fun fromJson(obj: JSONObject): WalletDocument? {
            val id = obj.optString("id").trim()
            val title = obj.optString("title").trim()
            val encryptedFileName = obj.optString("encryptedFileName").trim()
            val mimeType = obj.optString("mimeType").trim()
            if (id.isEmpty() || title.isEmpty() || encryptedFileName.isEmpty() || mimeType.isEmpty()) {
                return null
            }
            return WalletDocument(
                id = id,
                title = title,
                category = WalletDocumentCategory.fromCode(obj.optString("category")),
                academicYear = obj.optString("academicYear").trim(),
                mimeType = mimeType,
                sizeBytes = obj.optLong("sizeBytes", 0L).coerceAtLeast(0L),
                pageCount = obj.optInt("pageCount", 1).coerceAtLeast(1),
                notes = obj.optString("notes").trim(),
                isPinned = obj.optBoolean("isPinned", false),
                addedAtMillis = obj.optLong("addedAtMillis", System.currentTimeMillis()),
                expiryDateIso = obj.optString("expiryDateIso").trim(),
                encryptedFileName = encryptedFileName
            )
        }
    }
}

data class WalletPendingImport(
    val uri: Uri,
    val suggestedTitle: String,
    val mimeType: String,
    val estimatedSizeBytes: Long,
    val pageCount: Int
)

sealed class WalletError {
    data object TooLarge : WalletError()
    data object LimitReached : WalletError()
    data object UnsupportedType : WalletError()
    data object ReadFailed : WalletError()
    data object CryptoError : WalletError()
    data object NotFound : WalletError()

    fun message(lang: AppLanguage): String = when (this) {
        TooLarge -> when (lang) {
            AppLanguage.ARABIC -> "الملف أكبر من الحد المسموح (15 ميغابايت)"
            AppLanguage.FRENCH -> "Le fichier dépasse la limite de 15 Mo"
            AppLanguage.ENGLISH -> "File exceeds the 15 MB limit"
        }
        LimitReached -> when (lang) {
            AppLanguage.ARABIC -> "تم بلوغ الحد الأقصى للخزنة (40 وثيقة)"
            AppLanguage.FRENCH -> "Limite du coffre atteinte (40 documents)"
            AppLanguage.ENGLISH -> "Wallet limit reached (40 documents)"
        }
        UnsupportedType -> when (lang) {
            AppLanguage.ARABIC -> "نوع الملف غير مدعوم — اختر PDF أو صورة"
            AppLanguage.FRENCH -> "Format non pris en charge — PDF ou image uniquement"
            AppLanguage.ENGLISH -> "Unsupported format — PDF or image only"
        }
        ReadFailed -> when (lang) {
            AppLanguage.ARABIC -> "تعذر قراءة الملف المختار"
            AppLanguage.FRENCH -> "Impossible de lire le fichier sélectionné"
            AppLanguage.ENGLISH -> "Could not read the selected file"
        }
        CryptoError -> when (lang) {
            AppLanguage.ARABIC -> "تعذر تشفير أو فك تشفير الوثيقة"
            AppLanguage.FRENCH -> "Erreur de chiffrement ou déchiffrement"
            AppLanguage.ENGLISH -> "Encryption or decryption failed"
        }
        NotFound -> when (lang) {
            AppLanguage.ARABIC -> "لم يتم العثور على الوثيقة"
            AppLanguage.FRENCH -> "Document introuvable"
            AppLanguage.ENGLISH -> "Document not found"
        }
    }
}

sealed class WalletResult<out T> {
    data class Success<T>(val data: T) : WalletResult<T>()
    data class Failure(val error: WalletError) : WalletResult<Nothing>()
}

object StudentWalletLimits {
    const val MAX_FILE_SIZE_BYTES: Long = 15L * 1024L * 1024L // 15 MB
    const val MAX_DOCUMENTS: Int = 40
    const val MAX_TITLE_LENGTH: Int = 80
    const val MAX_NOTE_LENGTH: Int = 240
    const val MAX_YEAR_LENGTH: Int = 20
}
