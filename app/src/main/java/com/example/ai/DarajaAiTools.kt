package com.example.ai

import android.content.Context
import com.example.i18n.AppLanguage
import com.example.meals.MealAutoBookDiagnostics
import com.example.timetable.CustomTimetableEntry
import com.example.timetable.CustomTimetableStore
import com.example.viewmodel.DarajaSubScreen
import com.example.viewmodel.DarajaUiState
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class DarajaAiToolStatus(val code: String) {
    PENDING_CONFIRMATION("pending"),
    EXECUTING("executing"),
    SUCCEEDED("succeeded"),
    FAILED("failed"),
    CANCELLED("cancelled");

    companion object {
        fun fromCode(code: String?): DarajaAiToolStatus =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: PENDING_CONFIRMATION
    }
}

data class LocalGpaInput(
    val moduleName: String,
    val grade: Double,
    val coefficient: Double
)

/**
 * Callback bridge passed from [com.example.MainActivity] so Phase C actions update live
 * `DarajaViewModel` state without coupling `com.example.ai` to ViewModel internals.
 */
data class DarajaAiToolCallbacks(
    val onNavigate: (DarajaSubScreen) -> Unit = {},
    val onSaveTimetableEntry: (CustomTimetableEntry) -> Unit = {},
    val onReplaceTimetableEntries: (List<CustomTimetableEntry>) -> Unit = {},
    val onCancelReminder: (entryId: String) -> Unit = {},
    val onSetMealAutoBookEnabled: (Boolean) -> Unit = {}
)

/**
 * Strictly typed, validated tool actions supported by Daraja AI Agent (Phase C).
 *
 * Privacy & honesty invariants:
 * - Zero raw grades, transcripts, PII, teacher names, or Wallet docs are ever sent to external AI servers.
 * - Mutating actions and screen navigations ALWAYS require explicit user confirmation.
 * - Read-only local queries and user-entered GPA math execute strictly on-device (`isLocalOnly = true`).
 */
sealed class DarajaAiToolAction(
    val type: String,
    val requiresConfirmation: Boolean,
    val isLocalOnly: Boolean
) {
    data class NavigateToScreen(val screen: DarajaSubScreen) :
        DarajaAiToolAction("navigate", requiresConfirmation = true, isLocalOnly = true)

    data class ComputeLocalGpa(val modules: List<LocalGpaInput>) :
        DarajaAiToolAction("compute_local_gpa", requiresConfirmation = false, isLocalOnly = true)

    data class ListTimetableEntries(val dayFilter: Int?) :
        DarajaAiToolAction("list_timetable", requiresConfirmation = false, isLocalOnly = true)

    data class AddTimetableReminder(
        val title: String,
        val dayOfWeek: Int, // 1=Sun .. 7=Sat (matches CustomTimetableEntry.dayId)
        val startTime: String, // HH:mm
        val leadMinutes: Int = 15 // 10, 15, or 30
    ) : DarajaAiToolAction("add_reminder", requiresConfirmation = true, isLocalOnly = true)

    data class CancelTimetableReminder(
        val reminderId: String? = null,
        val title: String? = null
    ) : DarajaAiToolAction("cancel_reminder", requiresConfirmation = true, isLocalOnly = true)

    data object CheckMealAutoBookStatus :
        DarajaAiToolAction("check_meal_autobook", requiresConfirmation = false, isLocalOnly = true)

    data class SetMealAutoBookEnabled(val enabled: Boolean) :
        DarajaAiToolAction("set_meal_autobook", requiresConfirmation = true, isLocalOnly = true)

    fun title(lang: AppLanguage): String = when (this) {
        is NavigateToScreen -> when (lang) {
            AppLanguage.ARABIC -> "فتح شاشة ${screenLabel(screen, lang)}"
            AppLanguage.FRENCH -> "Ouvrir ${screenLabel(screen, lang)}"
            AppLanguage.ENGLISH -> "Open ${screenLabel(screen, lang)}"
        }
        is ComputeLocalGpa -> when (lang) {
            AppLanguage.ARABIC -> "حساب المعدل محلياً"
            AppLanguage.FRENCH -> "Calcul local de moyenne"
            AppLanguage.ENGLISH -> "Local GPA Calculation"
        }
        is ListTimetableEntries -> when (lang) {
            AppLanguage.ARABIC -> if (dayFilter != null) "حصص يوم ${dayLabel(dayFilter, lang)}" else "الجدول الأسبوعي المحلي"
            AppLanguage.FRENCH -> if (dayFilter != null) "Cours du ${dayLabel(dayFilter, lang)}" else "Emploi du temps local"
            AppLanguage.ENGLISH -> if (dayFilter != null) "${dayLabel(dayFilter, lang)} Classes" else "Local Weekly Timetable"
        }
        is AddTimetableReminder -> when (lang) {
            AppLanguage.ARABIC -> "إضافة تذكير بحصة"
            AppLanguage.FRENCH -> "Ajouter un rappel de cours"
            AppLanguage.ENGLISH -> "Add Class Reminder"
        }
        is CancelTimetableReminder -> when (lang) {
            AppLanguage.ARABIC -> "إلغاء تذكير حصة"
            AppLanguage.FRENCH -> "Annuler un rappel de cours"
            AppLanguage.ENGLISH -> "Cancel Class Reminder"
        }
        CheckMealAutoBookStatus -> when (lang) {
            AppLanguage.ARABIC -> "حالة الحجز التلقائي للوجبات"
            AppLanguage.FRENCH -> "Statut réservation automatique"
            AppLanguage.ENGLISH -> "Meal Auto-Booking Status"
        }
        is SetMealAutoBookEnabled -> when (lang) {
            AppLanguage.ARABIC -> if (enabled) "تفعيل الحجز التلقائي للوجبات" else "إيقاف الحجز التلقائي للوجبات"
            AppLanguage.FRENCH -> if (enabled) "Activer la réservation auto" else "Désactiver la réservation auto"
            AppLanguage.ENGLISH -> if (enabled) "Enable Meal Auto-Booking" else "Disable Meal Auto-Booking"
        }
    }

    fun previewSummary(lang: AppLanguage): String = when (this) {
        is NavigateToScreen -> when (lang) {
            AppLanguage.ARABIC -> "سيتم الانتقال إلى: ${screenLabel(screen, lang)}"
            AppLanguage.FRENCH -> "Navigation vers : ${screenLabel(screen, lang)}"
            AppLanguage.ENGLISH -> "Will navigate to: ${screenLabel(screen, lang)}"
        }
        is ComputeLocalGpa -> when (lang) {
            AppLanguage.ARABIC -> "${modules.size} مواد — يُحسب محلياً بالكامل على هاتفك دون إرسال أي علامة."
            AppLanguage.FRENCH -> "${modules.size} module(s) — calcul 100% local, aucune note envoyée."
            AppLanguage.ENGLISH -> "${modules.size} module(s) — computed 100% on-device, zero grades sent."
        }
        is ListTimetableEntries -> when (lang) {
            AppLanguage.ARABIC -> if (dayFilter != null) "عرض الحصص المحفوظة ليوم ${dayLabel(dayFilter, lang)}." else "عرض جميع الحصص المخصصة المحفوظة محلياً."
            AppLanguage.FRENCH -> if (dayFilter != null) "Afficher les cours locaux du ${dayLabel(dayFilter, lang)}." else "Afficher l'emploi du temps local."
            AppLanguage.ENGLISH -> if (dayFilter != null) "Read local saved classes for ${dayLabel(dayFilter, lang)}." else "Read all locally saved timetable entries."
        }
        is AddTimetableReminder -> when (lang) {
            AppLanguage.ARABIC -> "$title • ${dayLabel(dayOfWeek, lang)} الساعة $startTime • تنبيه قبل $leadMinutes دقيقة"
            AppLanguage.FRENCH -> "$title • ${dayLabel(dayOfWeek, lang)} à $startTime • rappel $leadMinutes min avant"
            AppLanguage.ENGLISH -> "$title • ${dayLabel(dayOfWeek, lang)} at $startTime • alert $leadMinutes min before"
        }
        is CancelTimetableReminder -> {
            val target = title?.takeIf { it.isNotBlank() } ?: reminderId.orEmpty()
            when (lang) {
                AppLanguage.ARABIC -> "إلغاء وحذف تذكير الحصة: $target"
                AppLanguage.FRENCH -> "Supprimer et annuler le rappel : $target"
                AppLanguage.ENGLISH -> "Cancel and remove class reminder: $target"
            }
        }
        CheckMealAutoBookStatus -> when (lang) {
            AppLanguage.ARABIC -> "قراءة حالة الحجز التلقائي وآخر عملية تشغيل من الجهاز."
            AppLanguage.FRENCH -> "Vérifier l'état et la dernière exécution locale."
            AppLanguage.ENGLISH -> "Read local auto-booking config and last run diagnostics."
        }
        is SetMealAutoBookEnabled -> when (lang) {
            AppLanguage.ARABIC -> if (enabled) "سيتم جدولة الحجز التلقائي للوجبات حسب إعداداتك الحالية." else "سيتم إيقاف الحجز التلقائي وإلغاء التنبيهات المجدولة."
            AppLanguage.FRENCH -> if (enabled) "Planifiera la réservation automatique selon vos réglages." else "Désactivera et annulera l'alarme de réservation automatique."
            AppLanguage.ENGLISH -> if (enabled) "Will schedule daily meal auto-booking with your current config." else "Will disable meal auto-booking and cancel scheduled alarms."
        }
    }

    fun toJson(): String = JSONObject().apply {
        put("tool", type)
        when (this@DarajaAiToolAction) {
            is NavigateToScreen -> put("screen", screen.name)
            is ComputeLocalGpa -> {
                val arr = JSONArray()
                modules.forEach { m ->
                    arr.put(
                        JSONObject().apply {
                            put("name", m.moduleName)
                            put("grade", m.grade)
                            put("coef", m.coefficient)
                        }
                    )
                }
                put("modules", arr)
            }
            is ListTimetableEntries -> if (dayFilter != null) put("dayOfWeek", dayFilter)
            is AddTimetableReminder -> {
                put("title", title)
                put("dayOfWeek", dayOfWeek)
                put("startTime", startTime)
                put("leadMinutes", leadMinutes)
            }
            is CancelTimetableReminder -> {
                if (!reminderId.isNullOrBlank()) put("reminderId", reminderId)
                if (!title.isNullOrBlank()) put("title", title)
            }
            CheckMealAutoBookStatus -> Unit
            is SetMealAutoBookEnabled -> put("enabled", enabled)
        }
    }.toString()

    companion object {
        val ALLOWED_SCREENS = setOf(
            DarajaSubScreen.STUDENT_CARD,
            DarajaSubScreen.MEALS,
            DarajaSubScreen.TRANSPORT,
            DarajaSubScreen.REGISTRATIONS,
            DarajaSubScreen.SCHOLARSHIP,
            DarajaSubScreen.FEEDBACK,
            DarajaSubScreen.ESTIMATED_AVERAGE,
            DarajaSubScreen.ACADEMIC_DEBTS,
            DarajaSubScreen.ACADEMIC_DISCHARGE,
            DarajaSubScreen.ABSENCES,
            DarajaSubScreen.ENROLLMENT_CERTIFICATE,
            DarajaSubScreen.OTHER_SERVICES,
            DarajaSubScreen.DOCUMENT_WALLET
        )

        fun fromJson(raw: String): DarajaAiToolAction? = runCatching {
            val obj = JSONObject(raw)
            when (obj.optString("tool", "").trim().lowercase(Locale.US)) {
                "navigate" -> {
                    val code = obj.optString("screen", "").trim().uppercase(Locale.US)
                    val screen = DarajaSubScreen.entries.firstOrNull { it.name == code } ?: return null
                    if (screen !in ALLOWED_SCREENS) return null
                    NavigateToScreen(screen)
                }
                "compute_local_gpa" -> {
                    val arr = obj.optJSONArray("modules") ?: return null
                    val list = mutableListOf<LocalGpaInput>()
                    for (i in 0 until arr.length().coerceAtMost(25)) {
                        val m = arr.optJSONObject(i) ?: continue
                        val name = m.optString("name", "").trim().ifBlank { "Module ${i + 1}" }.take(60)
                        val grade = m.optDouble("grade", Double.NaN)
                        val coef = m.optDouble("coef", Double.NaN)
                        if (grade.isNaN() || grade !in 0.0..20.0) return null
                        if (coef.isNaN() || coef <= 0.0 || coef > 20.0) return null
                        list.add(LocalGpaInput(name, grade, coef))
                    }
                    if (list.isEmpty()) return null
                    ComputeLocalGpa(list)
                }
                "list_timetable" -> {
                    val day = if (obj.has("dayOfWeek") && !obj.isNull("dayOfWeek")) {
                        obj.optInt("dayOfWeek", -1).takeIf { it in 1..7 }
                    } else null
                    ListTimetableEntries(day)
                }
                "add_reminder" -> {
                    val title = obj.optString("title", "").trim().take(60)
                    val day = obj.optInt("dayOfWeek", -1)
                    val time = obj.optString("startTime", "").trim()
                    val lead = obj.optInt("leadMinutes", 15).let {
                        if (it in CustomTimetableEntry.ALLOWED_LEAD_MINUTES) it else 15
                    }
                    if (title.length < 2 || day !in 1..7 || !isValidTimeHHmm(time)) return null
                    AddTimetableReminder(title, day, time, lead)
                }
                "cancel_reminder" -> {
                    val id = obj.optString("reminderId", "").trim().takeIf { it.isNotEmpty() }
                    val title = obj.optString("title", "").trim().takeIf { it.isNotEmpty() }
                    if (id == null && title == null) return null
                    CancelTimetableReminder(id, title)
                }
                "check_meal_autobook" -> CheckMealAutoBookStatus
                "set_meal_autobook" -> {
                    if (!obj.has("enabled") || obj.isNull("enabled")) return null
                    SetMealAutoBookEnabled(obj.optBoolean("enabled"))
                }
                else -> null
            }
        }.getOrNull()

        fun screenLabel(screen: DarajaSubScreen, lang: AppLanguage): String = when (screen) {
            DarajaSubScreen.STUDENT_CARD -> when (lang) { AppLanguage.ARABIC -> "بطاقة الطالب"; AppLanguage.FRENCH -> "Carte d'étudiant"; AppLanguage.ENGLISH -> "Student Card" }
            DarajaSubScreen.MEALS -> when (lang) { AppLanguage.ARABIC -> "إطعام ONOU"; AppLanguage.FRENCH -> "Repas ONOU"; AppLanguage.ENGLISH -> "ONOU Meals" }
            DarajaSubScreen.TRANSPORT -> when (lang) { AppLanguage.ARABIC -> "النقل الجامعي (MyBus)"; AppLanguage.FRENCH -> "Transport (MyBus)"; AppLanguage.ENGLISH -> "Transport (MyBus)" }
            DarajaSubScreen.REGISTRATIONS -> when (lang) { AppLanguage.ARABIC -> "تسجيلاتي"; AppLanguage.FRENCH -> "Mes inscriptions"; AppLanguage.ENGLISH -> "My Registrations" }
            DarajaSubScreen.SCHOLARSHIP -> when (lang) { AppLanguage.ARABIC -> "مساعد المنحة"; AppLanguage.FRENCH -> "Bourse (E-MINHA)"; AppLanguage.ENGLISH -> "Scholarship" }
            DarajaSubScreen.FEEDBACK -> when (lang) { AppLanguage.ARABIC -> "البلاغات والاقتراحات"; AppLanguage.FRENCH -> "Signalements"; AppLanguage.ENGLISH -> "Feedback" }
            DarajaSubScreen.ESTIMATED_AVERAGE -> when (lang) { AppLanguage.ARABIC -> "حاسبة المعدل"; AppLanguage.FRENCH -> "Simulateur de moyenne"; AppLanguage.ENGLISH -> "GPA Calculator" }
            DarajaSubScreen.ACADEMIC_DEBTS -> when (lang) { AppLanguage.ARABIC -> "الديون البيداغوجية"; AppLanguage.FRENCH -> "Dettes pédagogiques"; AppLanguage.ENGLISH -> "Academic Debts" }
            DarajaSubScreen.ACADEMIC_DISCHARGE -> when (lang) { AppLanguage.ARABIC -> "تبرئة الذمة"; AppLanguage.FRENCH -> "Quitus"; AppLanguage.ENGLISH -> "Clearance" }
            DarajaSubScreen.ABSENCES -> when (lang) { AppLanguage.ARABIC -> "الغيابات والإقصاءات"; AppLanguage.FRENCH -> "Absences"; AppLanguage.ENGLISH -> "Absences" }
            DarajaSubScreen.ENROLLMENT_CERTIFICATE -> when (lang) { AppLanguage.ARABIC -> "شهادة التسجيل PDF"; AppLanguage.FRENCH -> "Certificat PDF"; AppLanguage.ENGLISH -> "Enrollment Certificate" }
            DarajaSubScreen.OTHER_SERVICES -> when (lang) { AppLanguage.ARABIC -> "خدمات أخرى"; AppLanguage.FRENCH -> "Autres services"; AppLanguage.ENGLISH -> "Other Services" }
            DarajaSubScreen.DOCUMENT_WALLET -> when (lang) { AppLanguage.ARABIC -> "خزنة الوثائق"; AppLanguage.FRENCH -> "Coffre documents"; AppLanguage.ENGLISH -> "Document Wallet" }
            else -> screen.name
        }

        fun dayLabel(dayId: Int, lang: AppLanguage): String = when (dayId) {
            7 -> when (lang) { AppLanguage.ARABIC -> "السبت"; AppLanguage.FRENCH -> "Samedi"; AppLanguage.ENGLISH -> "Saturday" }
            1 -> when (lang) { AppLanguage.ARABIC -> "الأحد"; AppLanguage.FRENCH -> "Dimanche"; AppLanguage.ENGLISH -> "Sunday" }
            2 -> when (lang) { AppLanguage.ARABIC -> "الإثنين"; AppLanguage.FRENCH -> "Lundi"; AppLanguage.ENGLISH -> "Monday" }
            3 -> when (lang) { AppLanguage.ARABIC -> "الثلاثاء"; AppLanguage.FRENCH -> "Mardi"; AppLanguage.ENGLISH -> "Tuesday" }
            4 -> when (lang) { AppLanguage.ARABIC -> "الأربعاء"; AppLanguage.FRENCH -> "Mercredi"; AppLanguage.ENGLISH -> "Wednesday" }
            5 -> when (lang) { AppLanguage.ARABIC -> "الخميس"; AppLanguage.FRENCH -> "Jeudi"; AppLanguage.ENGLISH -> "Thursday" }
            6 -> when (lang) { AppLanguage.ARABIC -> "الجمعة"; AppLanguage.FRENCH -> "Vendredi"; AppLanguage.ENGLISH -> "Friday" }
            else -> "Day"
        }

        private val TIME_HHMM_REGEX = Regex("""^([01]\d|2[0-3]):([0-5]\d)$""")
        fun isValidTimeHHmm(raw: String): Boolean = TIME_HHMM_REGEX.matches(raw.trim())
    }
}

/**
 * Parses either structured ```daraja_tool JSON blocks emitted by an AI model OR deterministic
 * local AR/Darja/FR/EN intents so tool calling works reliably on Proxy and BYOK alike.
 */
object DarajaAiToolParser {
    private val TOOL_BLOCK_REGEX = Regex(
        """```daraja_tool\s*([\s\S]*?)```""",
        RegexOption.IGNORE_CASE
    )
    private val TIME_EXTRACT_REGEX = Regex("""\b([01]?\d|2[0-3]):([0-5]\d)\b""")
    private val LEAD_MIN_REGEX = Regex("""(10|15|30)\s*(?:min|minutes?|دقيقة|دقائق|د)""", RegexOption.IGNORE_CASE)
    private val GPA_PAIR_REGEX = Regex("""(?:([^\n:,;]{1,36})[:=]\s*)?(\d{1,2}(?:[.,]\d{1,2})?)\s*(?:\*|x|×|\(|coef\s*|معامل\s*)\s*(\d{1,2}(?:[.,]\d{1,2})?)\)?""", RegexOption.IGNORE_CASE)

    fun extractToolBlock(rawAssistantText: String): Pair<String, DarajaAiToolAction?> {
        val match = TOOL_BLOCK_REGEX.find(rawAssistantText) ?: return rawAssistantText to null
        val jsonPayload = match.groupValues[1].trim()
        val action = DarajaAiToolAction.fromJson(jsonPayload)
        val cleaned = TOOL_BLOCK_REGEX.replace(rawAssistantText, "").trim()
        return cleaned to action
    }

    fun detectLocalToolIntent(rawPrompt: String): DarajaAiToolAction? {
        val text = rawPrompt.trim()
        if (text.length < 3 || text.length > 360) return null
        val lower = text.lowercase(Locale.ROOT)

        // 1. Meal auto-booking status check (read-only)
        if (Regex("""(حالة\s*الحجز\s*التلقائي|auto[\s-]*book\w*\s*status|statut\s*(?:de\s*)?(?:r[ée]servation|auto)|واش\s*راه\s*الحجز\s*التلقائي|check\s*meal\s*auto)""", RegexOption.IGNORE_CASE).containsMatchIn(text)) {
            return DarajaAiToolAction.CheckMealAutoBookStatus
        }

        // 2. Enable / Disable meal auto-booking (confirmation-gated)
        if (Regex("""(فعل|فعّل|شغل|activate|enable|activer)\s*.*(حجز\s*التلقائي|auto[\s-]*book|r[ée]servation\s*auto)""", RegexOption.IGNORE_CASE).containsMatchIn(text)) {
            return DarajaAiToolAction.SetMealAutoBookEnabled(true)
        }
        if (Regex("""(أوقف|اوقف|عطل|عطّل|disable|stop|d[ée]sactiver|cancel)\s*.*(حجز\s*التلقائي|auto[\s-]*book|r[ée]servation\s*auto)""", RegexOption.IGNORE_CASE).containsMatchIn(text)) {
            return DarajaAiToolAction.SetMealAutoBookEnabled(false)
        }

        // 3. Cancel timetable reminder (confirmation-gated)
        val cancelReminderMatch = Regex("""(?:إلغاء|الغاء|احذف|امسح|cancel|delete|remove|supprimer|annuler)\s+(?:تذكير|rappel|reminder)(?:\s+(?:حصة|cours|class|of|de|ل))?\s*(.*)""", RegexOption.IGNORE_CASE).find(text)
        if (cancelReminderMatch != null) {
            val target = cancelReminderMatch.groupValues[1].trim().take(60)
            if (target.isNotEmpty()) {
                return DarajaAiToolAction.CancelTimetableReminder(title = target)
            }
        }

        // 4. Add timetable reminder (confirmation-gated)
        if (Regex("""(ذكرني|فكرني|أضف\s*تذكير|اضف\s*تذكير|remind\s+me|add\s+(?:a\s+)?reminder|rappelle[\s-]*moi|ajoute\w*\s+(?:un\s+)?rappel)""", RegexOption.IGNORE_CASE).containsMatchIn(text)) {
            val timeMatch = TIME_EXTRACT_REGEX.find(text)
            val dayId = parseDayOfWeek(text) ?: Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            if (timeMatch != null) {
                val h = timeMatch.groupValues[1].padStart(2, '0')
                val m = timeMatch.groupValues[2]
                val lead = LEAD_MIN_REGEX.find(text)?.groupValues?.getOrNull(1)?.toIntOrNull()
                    ?.let { if (it in CustomTimetableEntry.ALLOWED_LEAD_MINUTES) it else 15 } ?: 15
                val cleanTitle = extractReminderTitle(text)
                if (cleanTitle.length >= 2) {
                    return DarajaAiToolAction.AddTimetableReminder(
                        title = cleanTitle,
                        dayOfWeek = dayId,
                        startTime = "$h:$m",
                        leadMinutes = lead
                    )
                }
            }
        }

        // 5. Local GPA calculation on user-supplied grades (strictly on-device!)
        if (Regex("""(احسب|حساب|معدل|gpa|moyenne|average|calculate)""", RegexOption.IGNORE_CASE).containsMatchIn(text)) {
            val pairs = GPA_PAIR_REGEX.findAll(text).toList()
            if (pairs.isNotEmpty()) {
                val modules = mutableListOf<LocalGpaInput>()
                pairs.forEachIndexed { idx, match ->
                    val name = match.groupValues[1].trim()
                        .replace(
                            Regex(
                                """^(?:(?:احسب\s*لي|احسبلي|احسب|أحسب|حساب|المعدل|معدلي|معدل|calculate|compute|my\s+gpa|gpa|calcule(?:r)?|ma\s+moyenne|moyenne|average)\s*[:\-•،,\.]*\s*)+""",
                                RegexOption.IGNORE_CASE
                            ),
                            ""
                        )
                        .trim(' ', '-', ':', '•', '،', ',', '.')
                        .ifBlank { "Module ${idx + 1}" }
                        .take(48)
                    val g = match.groupValues[2].replace(',', '.').toDoubleOrNull()
                    val c = match.groupValues[3].replace(',', '.').toDoubleOrNull()
                    if (g == null || g !in 0.0..20.0 || c == null || c <= 0.0 || c > 20.0) {
                        return null
                    }
                    modules.add(LocalGpaInput(name, g, c))
                }
                if (modules.isNotEmpty()) return DarajaAiToolAction.ComputeLocalGpa(modules)
            }
        }

        // 6. List local timetable entries (read-only)
        if (Regex("""(حصصي|جدولي|ما هي حصص|وش عندي|واش عندي|my\s+classes|today'?s?\s+classes|mes\s+cours|emploi\s+du\s+temps|show\s+timetable|list\s+timetable)""", RegexOption.IGNORE_CASE).containsMatchIn(text)) {
            val dayFilter = when {
                Regex("""(اليوم|today|aujourd'hui)""", RegexOption.IGNORE_CASE).containsMatchIn(text) ->
                    Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
                Regex("""(غدا|غداً|غدوة|tomorrow|demain)""", RegexOption.IGNORE_CASE).containsMatchIn(text) ->
                    Calendar.getInstance().apply { add(Calendar.DAY_OF_WEEK, 1) }.get(Calendar.DAY_OF_WEEK)
                else -> parseDayOfWeek(text)
            }
            return DarajaAiToolAction.ListTimetableEntries(dayFilter)
        }

        // 7. Screen navigation (confirmation-gated)
        if (Regex("""(افتح|أفتح|اذهب\s*إلى|روح\s*ل|open|go\s+to|navigate\s+to|ouvrir|aller\s+[àa])""", RegexOption.IGNORE_CASE).containsMatchIn(lower)) {
            val screen = matchScreenFromText(lower)
            if (screen != null) return DarajaAiToolAction.NavigateToScreen(screen)
        }

        return null
    }

    private fun extractReminderTitle(raw: String): String {
        var cleaned = raw
            .replace(TIME_EXTRACT_REGEX, "")
            .replace(LEAD_MIN_REGEX, "")
            .replace(Regex("""(?:ذكرني|فكرني|أضف|اضف|تذكير|بحصة|حصة|يوم|الساعة|قبل|في|remind\s+me|to|add\s+(?:a\s+)?reminder|for|at|on|rappelle[\s-]*moi|ajoute\w*|un\s+rappel|cours|de|du|le|à)""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""(السبت|الأحد|الاحد|الإثنين|الاثنين|الثلاثاء|الأربعاء|الاربعاء|الخميس|الجمعة|saturday|sunday|monday|tuesday|wednesday|thursday|friday|samedi|dimanche|lundi|mardi|mercredi|jeudi|vendredi)""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""\s+"""), " ")
            .trim(' ', '-', ':', '،', ',', '.')
        return cleaned.take(50)
    }

    private fun parseDayOfWeek(text: String): Int? = when {
        Regex("""(السبت|saturday|samedi)""", RegexOption.IGNORE_CASE).containsMatchIn(text) -> Calendar.SATURDAY
        Regex("""(الأحد|الاحد|sunday|dimanche)""", RegexOption.IGNORE_CASE).containsMatchIn(text) -> Calendar.SUNDAY
        Regex("""(الإثنين|الاثنين|monday|lundi)""", RegexOption.IGNORE_CASE).containsMatchIn(text) -> Calendar.MONDAY
        Regex("""(الثلاثاء|tuesday|mardi)""", RegexOption.IGNORE_CASE).containsMatchIn(text) -> Calendar.TUESDAY
        Regex("""(الأربعاء|الاربعاء|wednesday|mercredi)""", RegexOption.IGNORE_CASE).containsMatchIn(text) -> Calendar.WEDNESDAY
        Regex("""(الخميس|thursday|jeudi)""", RegexOption.IGNORE_CASE).containsMatchIn(text) -> Calendar.THURSDAY
        Regex("""(الجمعة|friday|vendredi)""", RegexOption.IGNORE_CASE).containsMatchIn(text) -> Calendar.FRIDAY
        else -> null
    }

    private fun matchScreenFromText(lower: String): DarajaSubScreen? = when {
        lower.contains("خزنة") || lower.contains("wallet") || lower.contains("coffre") -> DarajaSubScreen.DOCUMENT_WALLET
        lower.contains("بطاقة") || lower.contains("student card") || lower.contains("carte") -> DarajaSubScreen.STUDENT_CARD
        lower.contains("حاسبة") || lower.contains("gpa") || lower.contains("simulateur") -> DarajaSubScreen.ESTIMATED_AVERAGE
        lower.contains("وجب") || lower.contains("مطعم") || lower.contains("meal") || lower.contains("repas") || lower.contains("onou") -> DarajaSubScreen.MEALS
        lower.contains("نقل") || lower.contains("حافل") || lower.contains("mybus") || lower.contains("transport") || lower.contains("bus") -> DarajaSubScreen.TRANSPORT
        lower.contains("غياب") || lower.contains("absence") -> DarajaSubScreen.ABSENCES
        lower.contains("منح") || lower.contains("scholarship") || lower.contains("bourse") || lower.contains("eminha") -> DarajaSubScreen.SCHOLARSHIP
        lower.contains("شهادة التسجيل") || lower.contains("certificat") || lower.contains("enrollment cert") -> DarajaSubScreen.ENROLLMENT_CERTIFICATE
        lower.contains("تسجيل") || lower.contains("registration") || lower.contains("inscription") -> DarajaSubScreen.REGISTRATIONS
        lower.contains("ديون") || lower.contains("debt") || lower.contains("dette") -> DarajaSubScreen.ACADEMIC_DEBTS
        lower.contains("تبرئة") || lower.contains("quitus") || lower.contains("clearance") -> DarajaSubScreen.ACADEMIC_DISCHARGE
        lower.contains("بلاغ") || lower.contains("اقتراح") || lower.contains("feedback") || lower.contains("signalement") -> DarajaSubScreen.FEEDBACK
        lower.contains("خدمات أخرى") || lower.contains("other services") || lower.contains("autres services") -> DarajaSubScreen.OTHER_SERVICES
        else -> null
    }
}

/**
 * Local Kotlin executor for validated [DarajaAiToolAction] instances.
 * Always reports real execution outcomes — never fabricates success.
 */
object DarajaAiToolExecutor {
    fun execute(
        context: Context,
        action: DarajaAiToolAction,
        uiState: DarajaUiState,
        lang: AppLanguage,
        callbacks: DarajaAiToolCallbacks
    ): Result<String> = runCatching {
        when (action) {
            is DarajaAiToolAction.NavigateToScreen -> {
                callbacks.onNavigate(action.screen)
                when (lang) {
                    AppLanguage.ARABIC -> "تم فتح شاشة ${DarajaAiToolAction.screenLabel(action.screen, lang)}."
                    AppLanguage.FRENCH -> "${DarajaAiToolAction.screenLabel(action.screen, lang)} ouvert."
                    AppLanguage.ENGLISH -> "Opened ${DarajaAiToolAction.screenLabel(action.screen, lang)}."
                }
            }

            is DarajaAiToolAction.ComputeLocalGpa -> {
                val totalCoef = action.modules.sumOf { it.coefficient }
                if (totalCoef <= 0.0) error("Total coefficient must be > 0")
                val weightedSum = action.modules.sumOf { it.grade * it.coefficient }
                val avg = weightedSum / totalCoef
                val avgFmt = String.format(Locale.US, "%.2f", avg)
                val status = if (avg >= 10.0) {
                    when (lang) {
                        AppLanguage.ARABIC -> "ناجح (≥ 10)"
                        AppLanguage.FRENCH -> "Validé (≥ 10)"
                        AppLanguage.ENGLISH -> "Passed (≥ 10)"
                    }
                } else {
                    when (lang) {
                        AppLanguage.ARABIC -> "أقل من المعدل (< 10)"
                        AppLanguage.FRENCH -> "Sous la moyenne (< 10)"
                        AppLanguage.ENGLISH -> "Below average (< 10)"
                    }
                }
                buildString {
                    action.modules.forEach { m ->
                        append("• ${m.moduleName}: ${String.format(Locale.US, "%.2f", m.grade)}/20 (×${String.format(Locale.US, "%.1f", m.coefficient)})\n")
                    }
                    append("────────────────\n")
                    append(
                        when (lang) {
                            AppLanguage.ARABIC -> "المعدل المحلي: $avgFmt / 20 — $status"
                            AppLanguage.FRENCH -> "Moyenne locale : $avgFmt / 20 — $status"
                            AppLanguage.ENGLISH -> "Local Average: $avgFmt / 20 — $status"
                        }
                    )
                }
            }

            is DarajaAiToolAction.ListTimetableEntries -> {
                val entries = CustomTimetableStore.loadEntries(context)
                    .filter { action.dayFilter == null || it.dayId == action.dayFilter }
                if (entries.isEmpty()) {
                    when (lang) {
                        AppLanguage.ARABIC -> "لا توجد حصص مخصصة محفوظة محلياً لهذا اليوم."
                        AppLanguage.FRENCH -> "Aucun cours personnalisé enregistré pour ce jour."
                        AppLanguage.ENGLISH -> "No custom timetable entries saved locally for this day."
                    }
                } else {
                    entries.joinToString("\n") { e ->
                        val rem = if (e.reminderEnabled) " 🔔-${e.reminderMinutesBefore}m" else ""
                        val room = e.room.takeIf { it.isNotBlank() }?.let { " @ $it" }.orEmpty()
                        "• ${DarajaAiToolAction.dayLabel(e.dayId, lang)} ${e.startTime}-${e.endTime} [${e.type}] ${e.moduleName}$room$rem"
                    }
                }
            }

            is DarajaAiToolAction.AddTimetableReminder -> {
                val parts = action.startTime.split(":")
                val startH = parts[0].toInt()
                val startM = parts[1].toInt()
                val endTotal = (startH * 60 + startM + 90).coerceAtMost(23 * 60 + 59)
                val endTime = String.format(Locale.US, "%02d:%02d", endTotal / 60, endTotal % 60)

                val entry = CustomTimetableEntry(
                    dayId = action.dayOfWeek,
                    startTime = action.startTime,
                    endTime = endTime,
                    moduleName = action.title,
                    type = CustomTimetableEntry.TYPE_COURS,
                    reminderEnabled = true,
                    reminderMinutesBefore = action.leadMinutes
                )
                callbacks.onSaveTimetableEntry(entry)
                when (lang) {
                    AppLanguage.ARABIC -> "تم حفظ التذكير وجدولته: ${entry.moduleName} (${DarajaAiToolAction.dayLabel(entry.dayId, lang)} ${entry.startTime}، قبل ${entry.reminderMinutesBefore} د)."
                    AppLanguage.FRENCH -> "Rappel enregistré et planifié : ${entry.moduleName} (${DarajaAiToolAction.dayLabel(entry.dayId, lang)} ${entry.startTime}, -${entry.reminderMinutesBefore} min)."
                    AppLanguage.ENGLISH -> "Reminder saved & scheduled: ${entry.moduleName} (${DarajaAiToolAction.dayLabel(entry.dayId, lang)} ${entry.startTime}, -${entry.reminderMinutesBefore} min)."
                }
            }

            is DarajaAiToolAction.CancelTimetableReminder -> {
                val entries = CustomTimetableStore.loadEntries(context)
                val match = entries.firstOrNull { e ->
                    (!action.reminderId.isNullOrBlank() && e.id == action.reminderId) ||
                        (!action.title.isNullOrBlank() && e.moduleName.contains(action.title, ignoreCase = true))
                } ?: error(
                    when (lang) {
                        AppLanguage.ARABIC -> "لم يتم العثور على تذكير مطابق في الجدول المحلي."
                        AppLanguage.FRENCH -> "Aucun rappel correspondant trouvé."
                        AppLanguage.ENGLISH -> "No matching reminder found in local timetable."
                    }
                )
                callbacks.onCancelReminder(match.id)
                when (lang) {
                    AppLanguage.ARABIC -> "تم إلغاء وحذف تذكير: ${match.moduleName} (${match.startTime})."
                    AppLanguage.FRENCH -> "Rappel annulé : ${match.moduleName} (${match.startTime})."
                    AppLanguage.ENGLISH -> "Cancelled reminder: ${match.moduleName} (${match.startTime})."
                }
            }

            DarajaAiToolAction.CheckMealAutoBookStatus -> {
                val cfg = uiState.mealAutoBookConfig
                val diag = MealAutoBookDiagnostics.read(context)
                val enabledLabel = if (cfg.enabled) {
                    when (lang) { AppLanguage.ARABIC -> "مفعّل"; AppLanguage.FRENCH -> "Activé"; AppLanguage.ENGLISH -> "Enabled" }
                } else {
                    when (lang) { AppLanguage.ARABIC -> "متوقف"; AppLanguage.FRENCH -> "Désactivé"; AppLanguage.ENGLISH -> "Disabled" }
                }
                val lastRun = if (diag.lastFireTimeMs > 0L) {
                    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(diag.lastFireTimeMs))
                } else {
                    when (lang) { AppLanguage.ARABIC -> "لم يعمل بعد"; AppLanguage.FRENCH -> "Pas encore exécuté"; AppLanguage.ENGLISH -> "Not run yet" }
                }
                val nextAlarm = if (diag.nextAlarmMs > System.currentTimeMillis()) {
                    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(diag.nextAlarmMs))
                } else "—"

                when (lang) {
                    AppLanguage.ARABIC -> "الحالة: $enabledLabel\nآخر تشغيل: $lastRun\nالنتيجة: ${diag.lastResultText.ifBlank { "—" }}\nالمنبّه القادم: $nextAlarm"
                    AppLanguage.FRENCH -> "Statut : $enabledLabel\nDernière exécution : $lastRun\nRésultat : ${diag.lastResultText.ifBlank { "—" }}\nProchaine alarme : $nextAlarm"
                    AppLanguage.ENGLISH -> "Status: $enabledLabel\nLast run: $lastRun\nResult: ${diag.lastResultText.ifBlank { "—" }}\nNext alarm: $nextAlarm"
                }
            }

            is DarajaAiToolAction.SetMealAutoBookEnabled -> {
                callbacks.onSetMealAutoBookEnabled(action.enabled)
                when (lang) {
                    AppLanguage.ARABIC -> if (action.enabled) "تم تفعيل وجدولة الحجز التلقائي للوجبات." else "تم إيقاف الحجز التلقائي وإلغاء التنبيه."
                    AppLanguage.FRENCH -> if (action.enabled) "Réservation automatique activée et planifiée." else "Réservation automatique désactivée."
                    AppLanguage.ENGLISH -> if (action.enabled) "Meal auto-booking enabled and scheduled." else "Meal auto-booking disabled and cancelled."
                }
            }
        }
    }
}
