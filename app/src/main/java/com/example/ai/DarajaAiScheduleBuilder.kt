package com.example.ai

import com.example.i18n.AppLanguage
import com.example.timetable.CustomTimetableEntry
import com.example.timetable.CustomTimetableStore
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import java.util.UUID

/**
 * Editable draft row produced by Phase D schedule extraction before the student
 * explicitly reviews, edits, and confirms saving into [CustomTimetableStore].
 */
data class DraftScheduleEntry(
    val id: String = UUID.randomUUID().toString(),
    val moduleName: String,
    val dayOfWeek: Int, // Calendar.SUNDAY (1) .. Calendar.SATURDAY (7)
    val startTime: String, // HH:mm
    val endTime: String, // HH:mm
    val type: String = CustomTimetableEntry.TYPE_COURS, // COURS, TD, TP
    val room: String = "",
    val reminderEnabled: Boolean = false,
    val leadMinutes: Int = 15, // 10, 15, or 30
    val needsReview: Boolean = false,
    val reviewNote: String = ""
) {
    fun toCustomEntry(): CustomTimetableEntry = CustomTimetableEntry(
        id = id.ifBlank { UUID.randomUUID().toString() },
        dayId = dayOfWeek.coerceIn(1, 7),
        startTime = startTime.trim(),
        endTime = endTime.trim(),
        moduleName = moduleName.trim(),
        type = type.uppercase(Locale.US).let {
            if (it in setOf(
                    CustomTimetableEntry.TYPE_COURS,
                    CustomTimetableEntry.TYPE_TD,
                    CustomTimetableEntry.TYPE_TP
                )
            ) it else CustomTimetableEntry.TYPE_COURS
        },
        room = room.trim(),
        instructor = "",
        reminderEnabled = reminderEnabled,
        reminderMinutesBefore = leadMinutes.let {
            if (it in CustomTimetableEntry.ALLOWED_LEAD_MINUTES) it else 15
        }
    )
}

enum class ScheduleSaveMode {
    APPEND,
    REPLACE
}

/**
 * Pure-Kotlin prompt builder, intent detector, tolerant JSON parser, and validator
 * for Phase D Smart Schedule Builder (Vision Image & OCR Text fallback).
 *
 * Strict honesty & privacy invariants:
 * - Never writes to [CustomTimetableStore] or schedules alarms directly.
 * - Never fabricates missing rooms/times silently — uncertain or auto-suggested
 *   end times (+90 min) are flagged `needsReview = true` for explicit user editing.
 * - Rejects malformed days, invalid `HH:mm` times, and non-positive durations.
 */
object DarajaAiScheduleBuilder {
    const val MAX_ENTRIES = 40
    const val DEFAULT_DURATION_MINUTES = 90
    const val EXTRACTION_MAX_TOKENS = 4096

    private val THINK_BLOCK_REGEX = Regex("""<think>[\s\S]*?(?:</think>|$)""", RegexOption.IGNORE_CASE)
    private val FENCE_REGEX = Regex("""```(?:json)?\s*([\s\S]*?)```""", RegexOption.IGNORE_CASE)
    private val TIME_HHMM_REGEX = Regex("""^(\d{1,2})\s*[:hH]\s*(\d{2})$""")

    private val SCHEDULE_EXTRACT_VERB_REGEX = Regex(
        """(استخرج|حو[ّ]?ل|ابني|أنشئ|انشئ|اقرأ|اقرا|أدخل|ادخل|عم[ّ]?ر|ديرلي|extract|build|convert|import|parse|create|scan|read|extrait|extraire|convertis|convertir|construis|construire|cr[eé]e|importe|lire|scanne)""",
        RegexOption.IGNORE_CASE
    )
    private val SCHEDULE_NOUN_REGEX = Regex(
        """(الجدول|جدول\s*الحصص|جدول\s*التوقيت|جدول\s*زمني|جدولي|التوقيت|استعمال\s*الزمن|البرنامج\s*الأسبوعي|حصصي|timetable|schedule|emploi\s*du\s*temps|edt|planning)""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Detects when the user asks to extract/build a weekly timetable from an image.
     * - When [hasImage] is true, any schedule/timetable noun or extract-timetable request triggers it.
     * - When [hasImage] is false, requires explicit extraction wording + timetable noun so normal
     *   read-only "show my timetable" queries continue routing to Phase C `ListTimetableEntries`.
     */
    fun detectScheduleBuildIntent(prompt: String, hasImage: Boolean): Boolean {
        val text = prompt.trim()
        if (text.isEmpty()) return false
        val hasNoun = SCHEDULE_NOUN_REGEX.containsMatchIn(text)
        val hasVerb = SCHEDULE_EXTRACT_VERB_REGEX.containsMatchIn(text)
        return if (hasImage) {
            hasNoun
        } else {
            hasVerb && hasNoun && Regex(
                """(صورة|photo|image|capture|screenshot|pdf|نص|ocr|استخرج|حو[ّ]?ل|extract|convert|import|parse|extrait|extraire|convertis|importe)""",
                RegexOption.IGNORE_CASE
            ).containsMatchIn(text)
        }
    }

    /**
     * Builds the strict JSON extraction prompt used for BOTH multimodal Vision (BYOK Gemini
     * or Vision-capable Proxy) and OCR/pasted-text fallback mode.
     */
    fun buildScheduleExtractionPrompt(
        language: DarajaAiLanguage,
        ocrTextOrNull: String? = null
    ): String {
        val intro = if (ocrTextOrNull.isNullOrBlank()) {
            when (language) {
                DarajaAiLanguage.AR, DarajaAiLanguage.DZ_DARJA ->
                    "اقرأ صورة جدول التوقيت الأسبوعي بدقة واستخرج جميع الحصص الظاهرة فقط."
                DarajaAiLanguage.FR ->
                    "Lis attentivement cette image d'emploi du temps et extrais uniquement les séances réellement visibles."
                DarajaAiLanguage.EN ->
                    "Carefully read this weekly timetable image and extract only the classes actually visible."
            }
        } else {
            when (language) {
                DarajaAiLanguage.AR, DarajaAiLanguage.DZ_DARJA ->
                    "استخرج جميع الحصص من نص جدول التوقيت التالي كما هو بدون اختراع أي معلومة."
                DarajaAiLanguage.FR ->
                    "Extrais toutes les séances à partir du texte d'emploi du temps suivant sans rien inventer."
                DarajaAiLanguage.EN ->
                    "Extract all class sessions from the following timetable text without inventing any detail."
            }
        }

        val textSection = if (!ocrTextOrNull.isNullOrBlank()) {
            "\n\n=== TIMETABLE TEXT ===\n${ocrTextOrNull.trim().take(18_000)}\n=== END TEXT ==="
        } else {
            ""
        }

        return buildString {
            append(intro)
            append(
                """

OUTPUT RULES (STRICT):
1. Return ONLY a valid JSON array — no prose, no markdown explanation outside the JSON.
2. Each item MUST use this exact schema:
   {
     "moduleName": "string (exact visible module/subject name)",
     "dayOfWeek": 1..7 (1=Sunday/الأحد/Dimanche, 2=Monday/الإثنين/Lundi, 3=Tuesday/الثلاثاء/Mardi, 4=Wednesday/الأربعاء/Mercredi, 5=Thursday/الخميس/Jeudi, 6=Friday/الجمعة/Vendredi, 7=Saturday/السبت/Samedi),
     "startTime": "HH:mm" (24-hour format, e.g. "08:30"),
     "endTime": "HH:mm" (24-hour format, or "" if not visible — NEVER guess silently),
     "type": "COURS" | "TD" | "TP",
     "room": "string (room/amphi/lab if visible, otherwise \"\")",
     "uncertain": true | false (true if any field is blurry, partial, or ambiguous)
   }
3. NEVER invent missing modules, rooms, days, or times. If a session spans an illegible area, set "uncertain": true.
4. If the image/text contains NO readable timetable sessions, return [].
5. Maximum $MAX_ENTRIES entries.""".trimEnd()
            )
            append(textSection)
        }
    }

    /**
     * Tolerantly parses a model response (raw JSON, fenced JSON, `<think>`-wrapped reasoning,
     * or array embedded in prose) into validated, deduplicated [DraftScheduleEntry] rows.
     */
    fun parseDraftScheduleEntries(raw: String): List<DraftScheduleEntry> {
        val withoutThink = THINK_BLOCK_REGEX.replace(raw, "").trim()
        if (withoutThink.isEmpty()) return emptyList()

        val candidateTexts = buildList {
            FENCE_REGEX.findAll(withoutThink).forEach { m ->
                add(m.groupValues[1].trim())
            }
            add(withoutThink)
            val firstBracket = withoutThink.indexOf('[')
            val lastBracket = withoutThink.lastIndexOf(']')
            if (firstBracket >= 0 && lastBracket > firstBracket) {
                add(withoutThink.substring(firstBracket, lastBracket + 1).trim())
            }
            val firstBrace = withoutThink.indexOf('{')
            val lastBrace = withoutThink.lastIndexOf('}')
            if (firstBrace >= 0 && lastBrace > firstBrace) {
                add("[${withoutThink.substring(firstBrace, lastBrace + 1).trim()}]")
            }
        }.distinct()

        var array: JSONArray? = null
        for (candidate in candidateTexts) {
            val parsed = runCatching { JSONArray(candidate) }.getOrNull()
                ?: runCatching {
                    val obj = JSONObject(candidate)
                    obj.optJSONArray("entries")
                        ?: obj.optJSONArray("sessions")
                        ?: obj.optJSONArray("schedule")
                        ?: JSONArray().put(obj)
                }.getOrNull()
            if (parsed != null) {
                array = parsed
                break
            }
        }
        val jsonArray = array ?: return emptyList()

        val seenKeys = linkedSetOf<String>()
        val results = mutableListOf<DraftScheduleEntry>()

        for (i in 0 until jsonArray.length()) {
            if (results.size >= MAX_ENTRIES) break
            val obj = jsonArray.optJSONObject(i) ?: continue

            val moduleName = firstNonBlank(
                obj.optString("moduleName", ""),
                obj.optString("module", ""),
                obj.optString("subject", ""),
                obj.optString("name", ""),
                obj.optString("title", "")
            ).take(80)
            if (moduleName.isBlank()) continue

            val rawDay: Any? = when {
                obj.has("dayOfWeek") && !obj.isNull("dayOfWeek") -> obj.opt("dayOfWeek")
                obj.has("dayId") && !obj.isNull("dayId") -> obj.opt("dayId")
                obj.has("day") && !obj.isNull("day") -> obj.opt("day")
                else -> null
            }
            val dayOfWeek = normalizeDay(rawDay) ?: continue

            val rawStart = firstNonBlank(
                obj.optString("startTime", ""),
                obj.optString("start", ""),
                obj.optString("from", "")
            )
            val startTime = normalizeTimeHHmm(rawStart) ?: continue
            val startMin = timeToMinutes(startTime) ?: continue

            val rawEnd = firstNonBlank(
                obj.optString("endTime", ""),
                obj.optString("end", ""),
                obj.optString("to", "")
            )
            val parsedEnd = normalizeTimeHHmm(rawEnd)
            val parsedEndMin = parsedEnd?.let(::timeToMinutes)

            val reviewReasons = mutableListOf<String>()
            val endTime: String
            if (parsedEnd != null && parsedEndMin != null && parsedEndMin > startMin) {
                endTime = parsedEnd
            } else {
                // Missing or invalid endTime: suggest +90 min clearly flagged for user review.
                endTime = addMinutesHHmm(startTime, DEFAULT_DURATION_MINUTES)
                if (endTime == startTime || (timeToMinutes(endTime) ?: 0) <= startMin) {
                    continue
                }
                reviewReasons.add(if (rawEnd.isBlank()) "end_missing" else "end_invalid")
            }

            val rawType = firstNonBlank(
                obj.optString("type", ""),
                obj.optString("sessionType", ""),
                obj.optString("kind", "")
            ).uppercase(Locale.US)
            val type = when {
                rawType.contains("TP") || rawType.contains("LAB") -> CustomTimetableEntry.TYPE_TP
                rawType.contains("TD") -> CustomTimetableEntry.TYPE_TD
                rawType.contains("COURS") || rawType.contains("CM") || rawType.contains("LECT") ->
                    CustomTimetableEntry.TYPE_COURS
                else -> {
                    if (rawType.isNotBlank()) reviewReasons.add("type_uncertain")
                    CustomTimetableEntry.TYPE_COURS
                }
            }

            val room = firstNonBlank(
                obj.optString("room", ""),
                obj.optString("salle", ""),
                obj.optString("location", ""),
                obj.optString("amphi", "")
            ).take(40)
            if (room.isBlank()) {
                reviewReasons.add("room_missing")
            }

            val explicitlyUncertain = obj.optBoolean("uncertain", false) ||
                obj.optBoolean("needsReview", false)
            if (explicitlyUncertain) {
                reviewReasons.add("ocr_uncertain")
            }

            val dedupKey = "${dayOfWeek}|${startTime}|${endTime}|${moduleName.lowercase(Locale.US)}|${type}"
            if (!seenKeys.add(dedupKey)) continue

            results.add(
                DraftScheduleEntry(
                    moduleName = moduleName,
                    dayOfWeek = dayOfWeek,
                    startTime = startTime,
                    endTime = endTime,
                    type = type,
                    room = room,
                    reminderEnabled = false,
                    leadMinutes = 15,
                    needsReview = reviewReasons.isNotEmpty(),
                    reviewNote = reviewReasons.distinct().joinToString(",")
                )
            )
        }

        return results.sortedWith(
            compareBy({ CustomTimetableStore.daySortOrder(it.dayOfWeek) }, { it.startTime })
        )
    }

    fun normalizeDay(raw: Any?): Int? {
        if (raw == null) return null
        if (raw is Number) {
            val v = raw.toInt()
            return if (v in 1..7) v else null
        }
        val s = raw.toString().trim()
        if (s.isEmpty()) return null
        s.toIntOrNull()?.let { return if (it in 1..7) it else null }
        val lower = s.lowercase(Locale.US)
        return when {
            lower.contains("الأحد") || lower.contains("الاحد") || lower.contains("sun") || lower.contains("dim") -> Calendar.SUNDAY
            lower.contains("الإثنين") || lower.contains("الاثنين") || lower.contains("اثنين") || lower.contains("mon") || lower.contains("lun") -> Calendar.MONDAY
            lower.contains("الثلاثاء") || lower.contains("ثلاثاء") || lower.contains("tue") || lower.contains("mar") -> Calendar.TUESDAY
            lower.contains("الأربعاء") || lower.contains("الاربعاء") || lower.contains("اربعاء") || lower.contains("wed") || lower.contains("mer") -> Calendar.WEDNESDAY
            lower.contains("الخميس") || lower.contains("خميس") || lower.contains("thu") || lower.contains("jeu") -> Calendar.THURSDAY
            lower.contains("الجمعة") || lower.contains("جمعة") || lower.contains("fri") || lower.contains("ven") -> Calendar.FRIDAY
            lower.contains("السبت") || lower.contains("سبت") || lower.contains("sat") || lower.contains("sam") -> Calendar.SATURDAY
            else -> null
        }
    }

    fun normalizeTimeHHmm(raw: String): String? {
        val clean = raw.trim()
        if (clean.isEmpty()) return null
        val m = TIME_HHMM_REGEX.matchEntire(clean) ?: return null
        val h = m.groupValues[1].toIntOrNull() ?: return null
        val min = m.groupValues[2].toIntOrNull() ?: return null
        if (h !in 0..23 || min !in 0..59) return null
        return String.format(Locale.US, "%02d:%02d", h, min)
    }

    fun isValidTimeHHmm(value: String): Boolean = normalizeTimeHHmm(value) != null

    fun timeToMinutes(hhmm: String): Int? {
        val norm = normalizeTimeHHmm(hhmm) ?: return null
        val parts = norm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return null
        return h * 60 + m
    }

    fun addMinutesHHmm(startHHmm: String, minutes: Int): String {
        val start = timeToMinutes(startHHmm) ?: return "10:00"
        val end = (start + minutes).coerceIn(0, 23 * 60 + 59)
        return String.format(Locale.US, "%02d:%02d", end / 60, end % 60)
    }

    fun validateDraftEntry(entry: DraftScheduleEntry, lang: AppLanguage): String? {
        if (entry.moduleName.trim().length < 2) {
            return when (lang) {
                AppLanguage.ARABIC -> "اسم المادة مطلوب"
                AppLanguage.FRENCH -> "Nom du module requis"
                AppLanguage.ENGLISH -> "Module name required"
            }
        }
        if (entry.dayOfWeek !in 1..7) {
            return when (lang) {
                AppLanguage.ARABIC -> "يوم غير صالح"
                AppLanguage.FRENCH -> "Jour invalide"
                AppLanguage.ENGLISH -> "Invalid day"
            }
        }
        val startMin = timeToMinutes(entry.startTime)
        val endMin = timeToMinutes(entry.endTime)
        if (startMin == null || endMin == null) {
            return when (lang) {
                AppLanguage.ARABIC -> "صيغة الوقت يجب أن تكون HH:mm"
                AppLanguage.FRENCH -> "Format d'heure requis : HH:mm"
                AppLanguage.ENGLISH -> "Time must use HH:mm format"
            }
        }
        if (endMin <= startMin) {
            return when (lang) {
                AppLanguage.ARABIC -> "وقت الانتهاء يجب أن يكون بعد البدء"
                AppLanguage.FRENCH -> "L'heure de fin doit suivre le début"
                AppLanguage.ENGLISH -> "End time must be after start time"
            }
        }
        return null
    }

    fun reviewReasonLabel(reviewNote: String, lang: AppLanguage): String {
        if (reviewNote.isBlank()) return ""
        val labels = reviewNote.split(",").mapNotNull { code ->
            when (code.trim()) {
                "end_missing" -> when (lang) {
                    AppLanguage.ARABIC -> "اقتراح نهاية +90د"
                    AppLanguage.FRENCH -> "Fin suggérée +90 min"
                    AppLanguage.ENGLISH -> "Suggested +90m end"
                }
                "end_invalid" -> when (lang) {
                    AppLanguage.ARABIC -> "راجع وقت النهاية"
                    AppLanguage.FRENCH -> "Vérifier l'heure de fin"
                    AppLanguage.ENGLISH -> "Check end time"
                }
                "room_missing" -> when (lang) {
                    AppLanguage.ARABIC -> "القاعة غير ظاهرة"
                    AppLanguage.FRENCH -> "Salle absente"
                    AppLanguage.ENGLISH -> "Room missing"
                }
                "type_uncertain" -> when (lang) {
                    AppLanguage.ARABIC -> "تحقق من النوع"
                    AppLanguage.FRENCH -> "Vérifier le type"
                    AppLanguage.ENGLISH -> "Check type"
                }
                "ocr_uncertain" -> when (lang) {
                    AppLanguage.ARABIC -> "قراءة غير مؤكدة"
                    AppLanguage.FRENCH -> "Lecture incertaine"
                    AppLanguage.ENGLISH -> "Uncertain read"
                }
                else -> null
            }
        }
        return labels.distinct().joinToString(" • ")
    }

    private fun firstNonBlank(vararg values: String): String {
        for (v in values) {
            val trimmed = v.trim()
            if (trimmed.isNotEmpty() && !trimmed.equals("null", ignoreCase = true)) {
                return trimmed
            }
        }
        return ""
    }
}
