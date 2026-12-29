package com.example.timetable

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import com.example.api.CourseSession
import com.example.i18n.AppLanguage
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.UUID
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

sealed class TimetableDecodeResult {
    data class Success(val entries: List<CustomTimetableEntry>) : TimetableDecodeResult()
    data class Failure(val reason: String) : TimetableDecodeResult()
}

/**
 * Serverless, compact, safe encoder/decoder for sharing & cloning Daraja weekly timetables
 * via `daraja://timetable?d=<payload>` deep links or raw Base64URL codes.
 *
 * - Compresses compact JSON arrays with GZIP + URL-safe unpadded Base64.
 * - Strictly enforces size, session count, day/time bounds, and text sanitization.
 * - Never crashes on malformed or tampered links.
 */
object DarajaTimetableShareCodec {
    const val DEEP_LINK_SCHEME = "daraja"
    const val DEEP_LINK_HOST = "timetable"
    const val DEEP_LINK_QUERY_KEY = "d"

    private const val PAYLOAD_VERSION = 1
    private const val MAX_RAW_INPUT_CHARS = 16_384
    private const val MAX_DECOMPRESSED_BYTES = 32_768
    private const val MAX_SESSIONS = 80
    private const val MAX_MODULE_LEN = 120
    private const val MAX_TYPE_LEN = 16
    private const val MAX_ROOM_LEN = 60
    private const val MAX_TEACHER_LEN = 80

    private val TIME_REGEX = Regex("(\\d{1,2})\\s*[:hH.]\\s*(\\d{2})")
    private val LINK_REGEX = Regex("daraja://timetable\\?[^\\s<>\"']+", RegexOption.IGNORE_CASE)

    /**
     * Picks the student's active timetable to share:
     * prefers custom entries when selected (or when official sessions are empty),
     * otherwise converts official PROGRES sessions into portable entries.
     */
    fun buildShareEntries(
        customEntries: List<CustomTimetableEntry>,
        officialSessions: List<CourseSession>,
        preferCustom: Boolean,
        language: AppLanguage
    ): List<CustomTimetableEntry> {
        val useCustom = (preferCustom && customEntries.isNotEmpty()) ||
            (officialSessions.isEmpty() && customEntries.isNotEmpty())
        val raw = if (useCustom) {
            customEntries
        } else {
            officialSessions.map { s ->
                val moduleName = when (language) {
                    AppLanguage.ARABIC -> s.matiereAr.ifBlank { s.matiere }
                    AppLanguage.FRENCH, AppLanguage.ENGLISH -> s.matiere.ifBlank { s.matiereAr }
                }.trim()
                val teacher = when (language) {
                    AppLanguage.ARABIC -> listOfNotNull(s.prenomEnseignantArabe, s.nomEnseignantArabe)
                        .joinToString(" ").trim()
                        .ifBlank {
                            listOfNotNull(s.prenomEnseignantLatin, s.nomEnseignantLatin)
                                .joinToString(" ").trim()
                        }
                    AppLanguage.FRENCH, AppLanguage.ENGLISH -> listOfNotNull(s.prenomEnseignantLatin, s.nomEnseignantLatin)
                        .joinToString(" ").trim()
                        .ifBlank {
                            listOfNotNull(s.prenomEnseignantArabe, s.nomEnseignantArabe)
                                .joinToString(" ").trim()
                        }
                }
                CustomTimetableEntry(
                    id = UUID.randomUUID().toString(),
                    dayId = s.jourId.coerceIn(1, 7),
                    startTime = normalizeTime(s.plageHoraireHeureDebut) ?: "08:30",
                    endTime = normalizeTime(s.plageHoraireHeureFin) ?: "10:00",
                    moduleName = sanitizeText(moduleName, MAX_MODULE_LEN).ifBlank { "—" },
                    type = normalizeType(s.ap),
                    room = sanitizeText(s.refLieuDesignation.orEmpty(), MAX_ROOM_LEN),
                    instructor = sanitizeText(teacher, MAX_TEACHER_LEN),
                    reminderEnabled = false,
                    reminderMinutesBefore = 15
                )
            }
        }
        return raw
            .take(MAX_SESSIONS)
            .sortedWith(compareBy({ CustomTimetableStore.daySortOrder(it.dayId) }, { it.startTime }))
    }

    /** Encodes timetable entries into a compact URL-safe GZIP+Base64URL share code. */
    fun encode(entries: List<CustomTimetableEntry>): String? = try {
        val capped = entries.take(MAX_SESSIONS)
        if (capped.isEmpty()) {
            null
        } else {
            val sessionsArr = JSONArray()
            capped.forEach { entry ->
                val item = JSONArray().apply {
                    put(entry.dayId.coerceIn(1, 7))
                    put(normalizeTime(entry.startTime) ?: "08:30")
                    put(normalizeTime(entry.endTime) ?: "10:00")
                    put(sanitizeText(entry.moduleName, MAX_MODULE_LEN))
                    put(normalizeType(entry.type))
                    put(sanitizeText(entry.room, MAX_ROOM_LEN))
                    put(sanitizeText(entry.instructor, MAX_TEACHER_LEN))
                }
                sessionsArr.put(item)
            }
            val root = JSONObject().apply {
                put("v", PAYLOAD_VERSION)
                put("s", sessionsArr)
            }
            val jsonBytes = root.toString().toByteArray(Charsets.UTF_8)
            val baos = ByteArrayOutputStream()
            GZIPOutputStream(baos).use { gzip -> gzip.write(jsonBytes) }
            Base64.encodeToString(
                baos.toByteArray(),
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )
        }
    } catch (_: Exception) {
        null
    }

    fun buildDeepLink(entries: List<CustomTimetableEntry>): String? {
        val code = encode(entries) ?: return null
        return "$DEEP_LINK_SCHEME://$DEEP_LINK_HOST?$DEEP_LINK_QUERY_KEY=$code"
    }

    /**
     * Safely extracts and decodes a shared timetable from:
     * - a full `daraja://timetable?d=<code>` URI,
     * - a pasted chat message containing a `daraja://timetable?d=<code>` link, or
     * - a raw Base64URL share code.
     */
    fun decode(rawInput: String): TimetableDecodeResult {
        return try {
            val trimmed = rawInput.trim()
            if (trimmed.isEmpty()) {
                return TimetableDecodeResult.Failure("empty")
            }
            if (trimmed.length > MAX_RAW_INPUT_CHARS) {
                return TimetableDecodeResult.Failure("too_large")
            }

            val payload = extractPayloadCode(trimmed)
                ?: return TimetableDecodeResult.Failure("missing_payload")

            if (payload.isEmpty() || payload.length > MAX_RAW_INPUT_CHARS) {
                return TimetableDecodeResult.Failure("invalid_payload")
            }

            val compressed = Base64.decode(
                payload,
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )
            if (compressed.isEmpty() || compressed.size > MAX_RAW_INPUT_CHARS) {
                return TimetableDecodeResult.Failure("invalid_base64")
            }

            val jsonText = decompressBounded(compressed, MAX_DECOMPRESSED_BYTES)
                ?: return TimetableDecodeResult.Failure("decompress_failed")

            val root = JSONObject(jsonText)
            val version = root.optInt("v", -1)
            if (version != PAYLOAD_VERSION) {
                return TimetableDecodeResult.Failure("unsupported_version")
            }
            val sessionsArr = root.optJSONArray("s")
                ?: return TimetableDecodeResult.Failure("missing_sessions")

            val count = sessionsArr.length()
            if (count <= 0) {
                return TimetableDecodeResult.Failure("empty_sessions")
            }
            if (count > MAX_SESSIONS) {
                return TimetableDecodeResult.Failure("too_many_sessions")
            }

            val parsed = mutableListOf<CustomTimetableEntry>()
            for (i in 0 until count) {
                val item = sessionsArr.optJSONArray(i) ?: continue
                if (item.length() < 4) continue
                val dayId = item.optInt(0, -1)
                if (dayId !in 1..7) continue
                val startTime = normalizeTime(item.optString(1)) ?: continue
                val endTime = normalizeTime(item.optString(2)) ?: continue
                val moduleName = sanitizeText(item.optString(3), MAX_MODULE_LEN)
                if (moduleName.isBlank()) continue
                val type = normalizeType(item.optString(4))
                val room = sanitizeText(item.optString(5), MAX_ROOM_LEN)
                val instructor = sanitizeText(item.optString(6), MAX_TEACHER_LEN)

                parsed.add(
                    CustomTimetableEntry(
                        id = UUID.randomUUID().toString(),
                        dayId = dayId,
                        startTime = startTime,
                        endTime = endTime,
                        moduleName = moduleName,
                        type = type,
                        room = room,
                        instructor = instructor,
                        reminderEnabled = false,
                        reminderMinutesBefore = 15
                    )
                )
            }

            if (parsed.isEmpty()) {
                TimetableDecodeResult.Failure("no_valid_sessions")
            } else {
                TimetableDecodeResult.Success(
                    parsed.sortedWith(compareBy({ CustomTimetableStore.daySortOrder(it.dayId) }, { it.startTime }))
                )
            }
        } catch (_: Exception) {
            TimetableDecodeResult.Failure("malformed")
        }
    }

    private fun extractPayloadCode(input: String): String? {
        val linkMatch = LINK_REGEX.find(input)?.value
        val candidate = linkMatch ?: input
        return if (candidate.startsWith("$DEEP_LINK_SCHEME://", ignoreCase = true)) {
            val uri = Uri.parse(candidate)
            if (!uri.host.equals(DEEP_LINK_HOST, ignoreCase = true)) return null
            uri.getQueryParameter(DEEP_LINK_QUERY_KEY)?.trim()
        } else {
            candidate.replace(Regex("\\s+"), "")
        }
    }

    private fun decompressBounded(compressed: ByteArray, maxBytes: Int): String? {
        return try {
            GZIPInputStream(ByteArrayInputStream(compressed)).use { gzip ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(1024)
                var total = 0
                while (true) {
                    val read = gzip.read(buf)
                    if (read == -1) break
                    total += read
                    if (total > maxBytes) return null
                    out.write(buf, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun normalizeTime(raw: String): String? {
        val match = TIME_REGEX.find(raw.trim()) ?: return null
        val h = match.groupValues[1].toIntOrNull() ?: return null
        val m = match.groupValues[2].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    private fun normalizeType(raw: String): String {
        val upper = sanitizeText(raw, MAX_TYPE_LEN).uppercase(Locale.US)
        return when {
            upper.contains("TP") -> CustomTimetableEntry.TYPE_TP
            upper.contains("TD") -> CustomTimetableEntry.TYPE_TD
            upper.contains("COURS") || upper.contains("CM") -> CustomTimetableEntry.TYPE_COURS
            upper.isBlank() -> CustomTimetableEntry.TYPE_COURS
            else -> upper
        }
    }

    private fun sanitizeText(raw: String, maxLen: Int): String {
        val cleaned = buildString(raw.length.coerceAtMost(maxLen)) {
            for (ch in raw) {
                if (ch.code >= 32 || ch == ' ') {
                    append(ch)
                }
                if (length >= maxLen) break
            }
        }
        return cleaned.trim()
    }

    /**
     * Launches the native Android share sheet with a friendly localized message containing
     * the `daraja://timetable?d=...` deep link (plus the raw code for apps that strip custom URIs).
     */
    fun shareViaSheet(context: Context, lang: AppLanguage, entries: List<CustomTimetableEntry>): Boolean {
        val code = encode(entries) ?: return false
        val link = "$DEEP_LINK_SCHEME://$DEEP_LINK_HOST?$DEEP_LINK_QUERY_KEY=$code"
        val chooserTitle = when (lang) {
            AppLanguage.ARABIC -> "مشاركة الجدول الأسبوعي"
            AppLanguage.FRENCH -> "Partager l'emploi du temps"
            AppLanguage.ENGLISH -> "Share Weekly Timetable"
        }
        val body = when (lang) {
            AppLanguage.ARABIC -> buildString {
                append("هذا هو جدولي الأسبوعي على تطبيق درجة (Daraja) — ${entries.size} حصة.\n")
                append("اضغط على الرابط لاستيراده مباشرة في التطبيق:\n")
                append(link)
                append("\n\nأو انسخ هذا الكود واستورده من داخل قسم جدول التوقيت:\n")
                append(code)
            }
            AppLanguage.FRENCH -> buildString {
                append("Voici mon emploi du temps sur Daraja (${entries.size} séances).\n")
                append("Appuyez sur ce lien pour l'importer en un clic :\n")
                append(link)
                append("\n\nOu copiez ce code dans Emploi du temps > Importer :\n")
                append(code)
            }
            AppLanguage.ENGLISH -> buildString {
                append("Here's my weekly timetable on Daraja (${entries.size} classes).\n")
                append("Tap this link to import it in one click:\n")
                append(link)
                append("\n\nOr copy this code into Timetable > Import:\n")
                append(code)
            }
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        return try {
            context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }
}
