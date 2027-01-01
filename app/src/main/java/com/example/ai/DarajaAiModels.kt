package com.example.ai

import com.example.i18n.AppLanguage
import java.util.UUID

enum class DarajaAiLanguage(val code: String, val pillLabel: String) {
    AR("AR", "العربية"),
    DZ_DARJA("DZ_DARJA", "دارجة"),
    FR("FR", "FR"),
    EN("EN", "EN");

    companion object {
        fun fromCode(code: String?): DarajaAiLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: AR
    }
}

enum class DarajaAiTransportMode(val code: String) {
    PROXY("proxy"),
    BYOK("byok");

    companion object {
        fun fromCode(code: String?): DarajaAiTransportMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: PROXY
    }
}

enum class DarajaAiRole(val wireRole: String) {
    USER("user"),
    ASSISTANT("assistant");

    companion object {
        fun fromWire(value: String?): DarajaAiRole =
            if (value.equals("assistant", ignoreCase = true)) ASSISTANT else USER
    }
}

data class DarajaAiCitation(
    val sourceName: String? = null,
    val pageNumber: Int? = null
)

sealed class DarajaAiError(val code: String) {
    data object Offline : DarajaAiError("offline")
    data object RateLimited : DarajaAiError("rate_limited")
    data object InvalidKey : DarajaAiError("invalid_key")
    data object ImageUnsupported : DarajaAiError("image_unsupported")
    data class ServerError(
        val statusCode: Int? = null,
        val detail: String? = null
    ) : DarajaAiError("server_error")

    fun localizedMessage(appLang: AppLanguage): String = when (this) {
        Offline -> when (appLang) {
            AppLanguage.ARABIC -> "لا يوجد اتصال بالإنترنت. تحقق من الشبكة ثم أعد المحاولة."
            AppLanguage.FRENCH -> "Pas de connexion Internet. Vérifiez votre réseau et réessayez."
            AppLanguage.ENGLISH -> "No internet connection. Check your network and try again."
        }
        RateLimited -> when (appLang) {
            AppLanguage.ARABIC -> "تم بلوغ الحد اليومي للطلبات. حاول لاحقاً أو استخدم مفتاح Gemini الخاص بك."
            AppLanguage.FRENCH -> "Quota quotidien atteint. Réessayez plus tard ou utilisez votre propre clé Gemini."
            AppLanguage.ENGLISH -> "Daily quota reached. Try again later or add your own Gemini API key."
        }
        InvalidKey -> when (appLang) {
            AppLanguage.ARABIC -> "مفتاح API غير صالح أو غير مفعّل. تحقق منه في إعدادات المساعد."
            AppLanguage.FRENCH -> "Clé API invalide ou refusée. Vérifiez-la dans les paramètres."
            AppLanguage.ENGLISH -> "API key is invalid or unauthorized. Check it in AI settings."
        }
        ImageUnsupported -> when (appLang) {
            AppLanguage.ARABIC -> "خادم المساعد الحالي لا يدعم قراءة الصور بعد (نص فقط). يمكنك استخدام مفتاح Gemini الخاص في الإعدادات لقراءة الصور واستخراج النص."
            AppLanguage.FRENCH -> "Le proxy actuel ne prend pas encore en charge les images (texte uniquement). Ajoutez votre propre clé Gemini dans les paramètres pour analyser des images."
            AppLanguage.ENGLISH -> "The current proxy does not support images yet (text-only). Add your own Gemini API key in settings to analyze images and extract text."
        }
        is ServerError -> {
            val codePart = statusCode?.let { " (HTTP $it)" }.orEmpty()
            val detailPart = detail?.takeIf { it.isNotBlank() }?.let { " — $it" }.orEmpty()
            when (appLang) {
                AppLanguage.ARABIC -> "تعذر الحصول على رد من الخادم$codePart$detailPart"
                AppLanguage.FRENCH -> "Impossible d'obtenir une réponse du serveur$codePart$detailPart"
                AppLanguage.ENGLISH -> "Could not get a response from the server$codePart$detailPart"
            }
        }
    }

    companion object {
        fun fromCode(code: String?, statusCode: Int? = null, detail: String? = null): DarajaAiError =
            when (code) {
                "offline" -> Offline
                "rate_limited" -> RateLimited
                "invalid_key" -> InvalidKey
                "image_unsupported" -> ImageUnsupported
                else -> ServerError(statusCode = statusCode, detail = detail)
            }
    }
}

data class DarajaAiMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: DarajaAiRole,
    val content: String,
    val createdAtMs: Long = System.currentTimeMillis(),
    val citations: List<DarajaAiCitation> = emptyList(),
    val isStreaming: Boolean = false,
    val error: DarajaAiError? = null,
    val quizSessionId: String? = null,
    val quizMode: String? = null,
    val quizDifficulty: String? = null,
    val toolActionJson: String? = null,
    val toolStatus: String? = null,
    val toolResultText: String? = null
)

enum class DarajaAiDocType(val code: String) {
    PDF("pdf"),
    TXT("txt"),
    PASTED("pasted");

    companion object {
        fun fromCode(code: String?): DarajaAiDocType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: PDF
    }
}

data class DarajaAiDocPage(
    val pageNumber: Int, // 1-indexed
    val text: String
)

data class DarajaAiDocument(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val type: DarajaAiDocType,
    val pageCount: Int,
    val fileName: String? = null, // Relative filename under filesDir/daraja_ai/docs/
    val fileSizeBytes: Long = 0L,
    val isScannedOrUnreadable: Boolean = false,
    val isPageCountTruncated: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val pages: List<DarajaAiDocPage> = emptyList()
)

data class DarajaAiDocChunk(
    val docId: String,
    val docTitle: String,
    val pageNumber: Int,
    val text: String
)

data class DarajaAiImageAttachment(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String, // Relative filename under filesDir/daraja_ai/images/
    val mimeType: String = "image/jpeg",
    val sizeBytes: Long = 0L,
    val widthPx: Int = 0,
    val heightPx: Int = 0
)

data class DarajaAiImagePayload(
    val mimeType: String,
    val base64: String
)

data class DarajaAiThread(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val messages: List<DarajaAiMessage> = emptyList(),
    val attachedDocId: String? = null
)

data class DarajaAiPreferences(
    val language: DarajaAiLanguage = DarajaAiLanguage.AR,
    val preserveScientificTerms: Boolean = true,
    val transportMode: DarajaAiTransportMode = DarajaAiTransportMode.PROXY
)
