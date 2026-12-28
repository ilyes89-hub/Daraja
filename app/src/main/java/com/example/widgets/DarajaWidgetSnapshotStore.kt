package com.example.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.example.MainActivity
import com.example.api.CourseSession
import com.example.api.ExamResult
import com.example.api.ExamScheduleItem
import com.example.api.MealReservation
import com.example.i18n.AppLanguage
import com.example.timetable.CustomTimetableEntry
import com.example.timetable.CustomTimetableStore
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.ceil

data class WidgetExamItem(
    val titleAr: String,
    val titleFr: String,
    val dateIso: String,
    val startTime: String,
    val endTime: String,
    val room: String,
    val sessionLabel: String
) {
    fun localizedTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> titleAr.ifBlank { titleFr }
        AppLanguage.FRENCH, AppLanguage.ENGLISH -> titleFr.ifBlank { titleAr }
    }.ifBlank { "—" }

    fun toJson(): JSONObject = JSONObject().apply {
        put("titleAr", titleAr)
        put("titleFr", titleFr)
        put("dateIso", dateIso)
        put("startTime", startTime)
        put("endTime", endTime)
        put("room", room)
        put("sessionLabel", sessionLabel)
    }

    companion object {
        fun fromJson(obj: JSONObject): WidgetExamItem = WidgetExamItem(
            titleAr = obj.optString("titleAr"),
            titleFr = obj.optString("titleFr"),
            dateIso = obj.optString("dateIso"),
            startTime = obj.optString("startTime"),
            endTime = obj.optString("endTime"),
            room = obj.optString("room"),
            sessionLabel = obj.optString("sessionLabel")
        )
    }
}

data class WidgetTimetableItem(
    val dayId: Int, // 7=Sat, 1=Sun, 2=Mon, 3=Tue, 4=Wed, 5=Thu, 6=Fri
    val startTime: String, // HH:mm
    val endTime: String,   // HH:mm
    val moduleNameAr: String,
    val moduleNameFr: String,
    val type: String,
    val room: String
) {
    fun localizedTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> moduleNameAr.ifBlank { moduleNameFr }
        AppLanguage.FRENCH, AppLanguage.ENGLISH -> moduleNameFr.ifBlank { moduleNameAr }
    }.ifBlank { "—" }

    fun toJson(): JSONObject = JSONObject().apply {
        put("dayId", dayId)
        put("startTime", startTime)
        put("endTime", endTime)
        put("moduleNameAr", moduleNameAr)
        put("moduleNameFr", moduleNameFr)
        put("type", type)
        put("room", room)
    }

    companion object {
        fun fromJson(obj: JSONObject): WidgetTimetableItem = WidgetTimetableItem(
            dayId = obj.optInt("dayId", 1),
            startTime = obj.optString("startTime"),
            endTime = obj.optString("endTime"),
            moduleNameAr = obj.optString("moduleNameAr"),
            moduleNameFr = obj.optString("moduleNameFr"),
            type = obj.optString("type"),
            room = obj.optString("room")
        )
    }
}

data class WidgetMealItem(
    val dateIso: String, // yyyy-MM-dd
    val menuType: Int,   // 1=Breakfast, 2=Lunch, 3=Dinner
    val depotName: String,
    val canDelete: Boolean
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("dateIso", dateIso)
        put("menuType", menuType)
        put("depotName", depotName)
        put("canDelete", canDelete)
    }

    companion object {
        fun fromJson(obj: JSONObject): WidgetMealItem = WidgetMealItem(
            dateIso = obj.optString("dateIso"),
            menuType = obj.optInt("menuType", 2),
            depotName = obj.optString("depotName"),
            canDelete = obj.optBoolean("canDelete", false)
        )
    }
}

data class WidgetLatestGrade(
    val moduleAr: String,
    val moduleFr: String,
    val scoreRaw: String,
    val scoreNumeric: Double,
    val sessionLabel: String,
    val coefRaw: String
) {
    fun localizedTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> moduleAr.ifBlank { moduleFr }
        AppLanguage.FRENCH, AppLanguage.ENGLISH -> moduleFr.ifBlank { moduleAr }
    }.ifBlank { "—" }

    fun toJson(): JSONObject = JSONObject().apply {
        put("moduleAr", moduleAr)
        put("moduleFr", moduleFr)
        put("scoreRaw", scoreRaw)
        put("scoreNumeric", scoreNumeric)
        put("sessionLabel", sessionLabel)
        put("coefRaw", coefRaw)
    }

    companion object {
        fun fromJson(obj: JSONObject): WidgetLatestGrade = WidgetLatestGrade(
            moduleAr = obj.optString("moduleAr"),
            moduleFr = obj.optString("moduleFr"),
            scoreRaw = obj.optString("scoreRaw"),
            scoreNumeric = obj.optDouble("scoreNumeric", -1.0),
            sessionLabel = obj.optString("sessionLabel"),
            coefRaw = obj.optString("coefRaw")
        )
    }
}

enum class WidgetMealState {
    LOGGED_OUT,
    UNAVAILABLE,
    NOT_BOOKED,
    BOOKED
}

data class ResolvedMealStatus(
    val state: WidgetMealState,
    val todayIso: String,
    val bookedItems: List<WidgetMealItem>
)

data class ResolvedNextExam(
    val exam: WidgetExamItem,
    val daysRemaining: Long,
    val hoursRemaining: Long,
    val isLessThan24h: Boolean
)

data class ResolvedTimetableSchedule(
    val isToday: Boolean,
    val targetDayId: Int,
    val primaryClass: WidgetTimetableItem?,
    val secondaryClasses: List<WidgetTimetableItem>
)

enum class WidgetTheme(
    val code: String,
    val labelAr: String,
    val labelFr: String,
    val labelEn: String
) {
    FOLLOW_APP("follow_app", "تلقائي", "Auto", "Follow App"),
    EMERALD("emerald", "زمردي", "Émeraude", "Emerald"),
    OBSIDIAN("obsidian", "داكن أوبسيديان", "Obsidienne", "Obsidian"),
    PEARL("pearl", "لؤلؤي فاتح", "Perle claire", "Pearl"),
    OCEAN("ocean", "محيطي", "Océan", "Ocean"),
    VIOLET("violet", "بنفسجي", "Violet", "Violet"),
    AMBER("amber", "كهرماني", "Ambre", "Amber");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.FRENCH -> labelFr
        AppLanguage.ENGLISH -> labelEn
    }

    companion object {
        fun fromCode(code: String?): WidgetTheme =
            entries.firstOrNull { it.code == code } ?: FOLLOW_APP
    }
}

enum class WidgetShape(
    val code: String,
    val cornerRadiusDp: Float,
    val labelAr: String,
    val labelFr: String,
    val labelEn: String
) {
    SQUARE("square", 8f, "مربع", "Carré", "Square"),
    ROUNDED("rounded", 22f, "دائري ناعم", "Arrondi", "Rounded"),
    PILL("pill", 36f, "دائري بارز", "Pilule", "Pill");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.FRENCH -> labelFr
        AppLanguage.ENGLISH -> labelEn
    }

    companion object {
        fun fromCode(code: String?): WidgetShape =
            entries.firstOrNull { it.code == code } ?: ROUNDED
    }
}

enum class WidgetOpacity(
    val code: String,
    val alphaFactor: Float,
    val labelAr: String,
    val labelFr: String,
    val labelEn: String
) {
    SOLID("solid", 1.0f, "معتم", "Opaque", "Solid"),
    SOFT("soft", 0.88f, "ناعم", "Doux", "Soft"),
    GLASS("glass", 0.72f, "شفاف زجاجي", "Verre", "Glass");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.FRENCH -> labelFr
        AppLanguage.ENGLISH -> labelEn
    }

    companion object {
        fun fromCode(code: String?): WidgetOpacity =
            entries.firstOrNull { it.code == code } ?: SOLID
    }
}

data class WidgetAppearance(
    val theme: WidgetTheme = WidgetTheme.FOLLOW_APP,
    val shape: WidgetShape = WidgetShape.ROUNDED,
    val opacity: WidgetOpacity = WidgetOpacity.SOLID
)

/**
 * Lightweight, offline-first cache for Daraja Android home-screen widgets.
 * Stores strictly non-sensitive display fields ONLY — never passwords, PINs,
 * cookies, student registration numbers, UUIDs, or auth tokens.
 */
object DarajaWidgetSnapshotStore {
    const val PREFS_NAME = "daraja_widget_cache"
    const val EXTRA_WIDGET_DESTINATION = "com.example.daraja.EXTRA_WIDGET_DESTINATION"

    const val DEST_EXAMS = "exams"
    const val DEST_TIMETABLE = "timetable"
    const val DEST_MEALS = "meals"
    const val DEST_GRADES = "grades"

    private const val KEY_LOGGED_IN = "is_logged_in"
    private const val KEY_LANG = "language_code"
    private const val KEY_LAST_UPDATED_MS = "last_updated_ms"
    private const val KEY_EXAMS_JSON = "upcoming_exams_json"
    private const val KEY_TIMETABLE_JSON = "timetable_json"
    private const val KEY_MEALS_JSON = "meals_json"
    private const val KEY_MEALS_LOADED = "meals_loaded"
    private const val KEY_LATEST_GRADE_JSON = "latest_grade_json"
    private const val KEY_WIDGET_THEME = "widget_theme"
    private const val KEY_WIDGET_SHAPE = "widget_shape"
    private const val KEY_WIDGET_OPACITY = "widget_opacity"

    private val ALGIERS_TZ: TimeZone = TimeZone.getTimeZone("Africa/Algiers")

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isLoggedIn(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LOGGED_IN, false)

    fun getLanguage(context: Context): AppLanguage =
        AppLanguage.fromCode(prefs(context).getString(KEY_LANG, AppLanguage.ARABIC.code) ?: AppLanguage.ARABIC.code)

    fun getLastUpdatedMs(context: Context): Long =
        prefs(context).getLong(KEY_LAST_UPDATED_MS, 0L)

    fun getWidgetAppearance(context: Context): WidgetAppearance {
        val store = prefs(context)
        return WidgetAppearance(
            theme = WidgetTheme.fromCode(store.getString(KEY_WIDGET_THEME, WidgetTheme.FOLLOW_APP.code)),
            shape = WidgetShape.fromCode(store.getString(KEY_WIDGET_SHAPE, WidgetShape.ROUNDED.code)),
            opacity = WidgetOpacity.fromCode(store.getString(KEY_WIDGET_OPACITY, WidgetOpacity.SOLID.code))
        )
    }

    fun updateWidgetAppearance(
        context: Context,
        theme: WidgetTheme,
        shape: WidgetShape,
        opacity: WidgetOpacity
    ) {
        prefs(context).edit()
            .putString(KEY_WIDGET_THEME, theme.code)
            .putString(KEY_WIDGET_SHAPE, shape.code)
            .putString(KEY_WIDGET_OPACITY, opacity.code)
            .apply()
        broadcastRefreshAll(context)
    }

    fun updateLanguage(context: Context, language: AppLanguage) {
        prefs(context).edit()
            .putString(KEY_LANG, language.code)
            .apply()
        broadcastRefreshAll(context)
    }

    fun clearOnLogout(context: Context) {
        val store = prefs(context)
        val currentLang = store.getString(KEY_LANG, AppLanguage.ARABIC.code)
        val currentTheme = store.getString(KEY_WIDGET_THEME, WidgetTheme.FOLLOW_APP.code)
        val currentShape = store.getString(KEY_WIDGET_SHAPE, WidgetShape.ROUNDED.code)
        val currentOpacity = store.getString(KEY_WIDGET_OPACITY, WidgetOpacity.SOLID.code)
        store.edit()
            .clear()
            .putString(KEY_LANG, currentLang ?: AppLanguage.ARABIC.code)
            .putString(KEY_WIDGET_THEME, currentTheme ?: WidgetTheme.FOLLOW_APP.code)
            .putString(KEY_WIDGET_SHAPE, currentShape ?: WidgetShape.ROUNDED.code)
            .putString(KEY_WIDGET_OPACITY, currentOpacity ?: WidgetOpacity.SOLID.code)
            .putBoolean(KEY_LOGGED_IN, false)
            .apply()
        broadcastRefreshAll(context)
    }

    fun saveSnapshot(
        context: Context,
        isLoggedIn: Boolean,
        language: AppLanguage,
        examSchedule: List<ExamScheduleItem>,
        weeklySessions: List<CourseSession>,
        customTimetableEntries: List<CustomTimetableEntry>,
        preferCustomTimetable: Boolean,
        mealReservations: List<MealReservation>,
        mealsLoaded: Boolean? = null,
        examResults: List<ExamResult>
    ) {
        val appCtx = context.applicationContext
        val store = prefs(appCtx)

        val examsArr = JSONArray()
        examSchedule
            .mapNotNull { item ->
                val dateIso = item.dateExamen?.trim()?.take(10).orEmpty()
                if (dateIso.length != 10) return@mapNotNull null
                WidgetExamItem(
                    titleAr = item.mcLibelleAr.trim(),
                    titleFr = item.mcLibelleFr.trim(),
                    dateIso = dateIso,
                    startTime = item.heureDebut?.trim().orEmpty(),
                    endTime = item.heureFin?.trim().orEmpty(),
                    room = item.lieu?.trim().orEmpty(),
                    sessionLabel = item.sessionLabel?.trim().orEmpty()
                )
            }
            .sortedWith(compareBy({ it.dateIso }, { it.startTime }))
            .take(30)
            .forEach { examsArr.put(it.toJson()) }

        val timetableItems = buildTimetableItems(
            weeklySessions = weeklySessions,
            customTimetableEntries = customTimetableEntries,
            preferCustomTimetable = preferCustomTimetable
        )
        val timetableArr = serializeTimetableItems(timetableItems)

        val effectiveMealsLoaded = mealsLoaded ?: store.getBoolean(KEY_MEALS_LOADED, false)
        val mealsArr = JSONArray()
        if (effectiveMealsLoaded || mealReservations.isNotEmpty()) {
            mealReservations
                .mapNotNull { r ->
                    val d = r.dateReserve.trim().take(10)
                    if (d.length != 10) return@mapNotNull null
                    val depot = when (language) {
                        AppLanguage.ARABIC -> r.depotNameAr?.takeIf { it.isNotBlank() } ?: r.depotName.orEmpty()
                        AppLanguage.FRENCH, AppLanguage.ENGLISH -> r.depotNameFr?.takeIf { it.isNotBlank() } ?: r.depotName.orEmpty()
                    }.trim()
                    WidgetMealItem(
                        dateIso = d,
                        menuType = r.menuType,
                        depotName = depot,
                        canDelete = r.canDelete
                    )
                }
                .sortedWith(compareBy({ it.dateIso }, { it.menuType }))
                .take(40)
                .forEach { mealsArr.put(it.toJson()) }
        }

        val latestGrade = pickLatestPublishedGrade(examResults)

        val editor = store.edit()
            .putBoolean(KEY_LOGGED_IN, isLoggedIn)
            .putString(KEY_LANG, language.code)
            .putLong(KEY_LAST_UPDATED_MS, System.currentTimeMillis())
            .putString(KEY_EXAMS_JSON, examsArr.toString())
            .putString(KEY_TIMETABLE_JSON, timetableArr.toString())

        if (mealsLoaded != null || mealReservations.isNotEmpty()) {
            editor.putBoolean(KEY_MEALS_LOADED, effectiveMealsLoaded || mealReservations.isNotEmpty())
            editor.putString(KEY_MEALS_JSON, mealsArr.toString())
        }

        if (latestGrade != null) {
            editor.putString(KEY_LATEST_GRADE_JSON, latestGrade.toJson().toString())
        } else {
            editor.remove(KEY_LATEST_GRADE_JSON)
        }

        editor.apply()
        broadcastRefreshAll(appCtx)
    }

    /**
     * Saves only the timetable snapshot and refreshes ONLY [DarajaTimetableWidgetProvider]
     * (used on startup custom-timetable load, custom edits, and live `/seanceEmploi` updates).
     */
    fun saveTimetableSnapshot(
        context: Context,
        language: AppLanguage,
        weeklySessions: List<CourseSession>,
        customTimetableEntries: List<CustomTimetableEntry>,
        preferCustomTimetable: Boolean
    ) {
        val appCtx = context.applicationContext
        val timetableItems = buildTimetableItems(
            weeklySessions = weeklySessions,
            customTimetableEntries = customTimetableEntries,
            preferCustomTimetable = preferCustomTimetable
        )
        val timetableArr = serializeTimetableItems(timetableItems)
        prefs(appCtx).edit()
            .putString(KEY_LANG, language.code)
            .putString(KEY_TIMETABLE_JSON, timetableArr.toString())
            .apply()
        broadcastRefreshTimetable(appCtx)
    }

    private fun buildTimetableItems(
        weeklySessions: List<CourseSession>,
        customTimetableEntries: List<CustomTimetableEntry>,
        preferCustomTimetable: Boolean
    ): List<WidgetTimetableItem> {
        val useCustom = (preferCustomTimetable && customTimetableEntries.isNotEmpty()) ||
            (weeklySessions.isEmpty() && customTimetableEntries.isNotEmpty())
        return if (useCustom) {
            customTimetableEntries.map { entry ->
                WidgetTimetableItem(
                    dayId = entry.dayId,
                    startTime = normalizeTimeDisplay(entry.startTime),
                    endTime = normalizeTimeDisplay(entry.endTime),
                    moduleNameAr = entry.moduleName.trim(),
                    moduleNameFr = entry.moduleName.trim(),
                    type = entry.type.trim(),
                    room = entry.room.trim()
                )
            }
        } else {
            weeklySessions.map { s ->
                WidgetTimetableItem(
                    dayId = s.jourId,
                    startTime = normalizeTimeDisplay(s.plageHoraireHeureDebut),
                    endTime = normalizeTimeDisplay(s.plageHoraireHeureFin),
                    moduleNameAr = s.matiereAr.trim(),
                    moduleNameFr = s.matiere.trim(),
                    type = s.ap.trim(),
                    room = s.refLieuDesignation?.trim().orEmpty()
                )
            }
        }
    }

    private fun serializeTimetableItems(items: List<WidgetTimetableItem>): JSONArray {
        val arr = JSONArray()
        items
            .sortedWith(compareBy({ CustomTimetableStore.daySortOrder(it.dayId) }, { parseTimeMinutes(it.startTime) ?: Int.MAX_VALUE }))
            .take(60)
            .forEach { arr.put(it.toJson()) }
        return arr
    }

    private fun normalizeTimeDisplay(raw: String): String {
        val mins = parseTimeMinutes(raw) ?: return raw.trim()
        val h = mins / 60
        val m = mins % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    private fun pickLatestPublishedGrade(examResults: List<ExamResult>): WidgetLatestGrade? {
        val published = examResults.filter { it.noteExamen != null }
        if (published.isEmpty()) return null
        val chosen = published
            .sortedWith(compareByDescending<ExamResult> { it.planningSessionId }.thenByDescending { it.id })
            .first()
        val note = chosen.noteExamen ?: return null
        return WidgetLatestGrade(
            moduleAr = chosen.mcLibelleAr.trim(),
            moduleFr = chosen.mcLibelleFr.trim(),
            scoreRaw = note.rawText.trim(),
            scoreNumeric = note.numericValue,
            sessionLabel = chosen.planningSessionIntitule.trim(),
            coefRaw = chosen.rattachementMcCoefficient?.rawText?.trim().orEmpty()
        )
    }

    fun resolveNextExam(context: Context, nowMs: Long = System.currentTimeMillis()): ResolvedNextExam? {
        if (!isLoggedIn(context)) return null
        val raw = prefs(context).getString(KEY_EXAMS_JSON, null) ?: return null
        val items = runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(WidgetExamItem.fromJson(it)) }
                }
            }
        }.getOrDefault(emptyList())
        if (items.isEmpty()) return null

        val upcoming = items.mapNotNull { item ->
            val startMs = parseExamStartMs(item.dateIso, item.startTime) ?: return@mapNotNull null
            val endMs = if (item.endTime.isNotBlank()) {
                parseExamStartMs(item.dateIso, item.endTime) ?: (startMs + 90L * 60L * 1000L)
            } else {
                startMs + 90L * 60L * 1000L
            }
            if (endMs < nowMs) return@mapNotNull null
            item to startMs
        }.minByOrNull { it.second } ?: return null

        val diffMs = (upcoming.second - nowMs).coerceAtLeast(0L)
        val isLessThan24h = diffMs < 24L * 60L * 60L * 1000L
        val hoursRemaining = if (diffMs == 0L) 0L else ceil(diffMs.toDouble() / (60.0 * 60.0 * 1000.0)).toLong()
        val daysRemaining = if (diffMs == 0L) 0L else diffMs / (24L * 60L * 60L * 1000L)
        return ResolvedNextExam(
            exam = upcoming.first,
            daysRemaining = daysRemaining,
            hoursRemaining = hoursRemaining,
            isLessThan24h = isLessThan24h
        )
    }

    fun resolveTodayTimetable(context: Context, nowMs: Long = System.currentTimeMillis()): ResolvedTimetableSchedule? {
        val raw = if (isLoggedIn(context)) prefs(context).getString(KEY_TIMETABLE_JSON, null) else null
        var items = if (!raw.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let { add(WidgetTimetableItem.fromJson(it)) }
                    }
                }
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        // Fall back to the student's local custom timetable if official timetable is empty or unavailable
        if (items.isEmpty()) {
            items = CustomTimetableStore.loadEntries(context).map { entry ->
                WidgetTimetableItem(
                    dayId = entry.dayId,
                    startTime = normalizeTimeDisplay(entry.startTime),
                    endTime = normalizeTimeDisplay(entry.endTime),
                    moduleNameAr = entry.moduleName.trim(),
                    moduleNameFr = entry.moduleName.trim(),
                    type = entry.type.trim(),
                    room = entry.room.trim()
                )
            }
        }
        if (items.isEmpty()) return null

        val cal = Calendar.getInstance(ALGIERS_TZ).apply { timeInMillis = nowMs }
        val todayDayId = calendarDowToProgresDayId(cal.get(Calendar.DAY_OF_WEEK))
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        val todayClasses = items
            .filter { it.dayId == todayDayId }
            .sortedBy { parseTimeMinutes(it.startTime) ?: 0 }

        val upcomingToday = todayClasses.filter { item ->
            val endMin = parseTimeMinutes(item.endTime) ?: ((parseTimeMinutes(item.startTime) ?: 0) + 90)
            endMin > nowMinutes
        }

        if (upcomingToday.isNotEmpty()) {
            return ResolvedTimetableSchedule(
                isToday = true,
                targetDayId = todayDayId,
                primaryClass = upcomingToday.first(),
                secondaryClasses = upcomingToday.drop(1).take(2)
            )
        }

        // Look ahead to the next scheduled day in the week (up to 7 days)
        val dayCycle = listOf(7, 1, 2, 3, 4, 5, 6)
        val startIdx = dayCycle.indexOf(todayDayId).takeIf { it >= 0 } ?: 0
        for (offset in 1..6) {
            val nextDayId = dayCycle[(startIdx + offset) % dayCycle.size]
            val classes = items
                .filter { it.dayId == nextDayId }
                .sortedBy { parseTimeMinutes(it.startTime) ?: 0 }
            if (classes.isNotEmpty()) {
                return ResolvedTimetableSchedule(
                    isToday = false,
                    targetDayId = nextDayId,
                    primaryClass = classes.first(),
                    secondaryClasses = classes.drop(1).take(2)
                )
            }
        }
        return null
    }

    fun resolveTodayMealStatus(context: Context, nowMs: Long = System.currentTimeMillis()): ResolvedMealStatus {
        val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = ALGIERS_TZ
        }.format(Date(nowMs))

        if (!isLoggedIn(context)) {
            return ResolvedMealStatus(WidgetMealState.LOGGED_OUT, todayIso, emptyList())
        }
        val store = prefs(context)
        if (!store.getBoolean(KEY_MEALS_LOADED, false)) {
            return ResolvedMealStatus(WidgetMealState.UNAVAILABLE, todayIso, emptyList())
        }
        val raw = store.getString(KEY_MEALS_JSON, null) ?: return ResolvedMealStatus(
            WidgetMealState.NOT_BOOKED, todayIso, emptyList()
        )
        val items = runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(WidgetMealItem.fromJson(it)) }
                }
            }
        }.getOrDefault(emptyList())

        val todayItems = items
            .filter { it.dateIso == todayIso }
            .sortedBy { it.menuType }

        return if (todayItems.isNotEmpty()) {
            ResolvedMealStatus(WidgetMealState.BOOKED, todayIso, todayItems)
        } else {
            ResolvedMealStatus(WidgetMealState.NOT_BOOKED, todayIso, emptyList())
        }
    }

    fun resolveLatestGrade(context: Context): WidgetLatestGrade? {
        if (!isLoggedIn(context)) return null
        val raw = prefs(context).getString(KEY_LATEST_GRADE_JSON, null) ?: return null
        return runCatching { WidgetLatestGrade.fromJson(JSONObject(raw)) }.getOrNull()
    }

    fun buildOpenAppPendingIntent(
        context: Context,
        destination: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_WIDGET_DESTINATION, destination)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun broadcastRefreshAll(context: Context) {
        val appCtx = context.applicationContext
        val mgr = AppWidgetManager.getInstance(appCtx) ?: return
        val providers = listOf(
            DarajaNextExamWidgetProvider::class.java,
            DarajaTimetableWidgetProvider::class.java,
            DarajaMealWidgetProvider::class.java,
            DarajaCountdownWidgetProvider::class.java,
            DarajaLatestGradeWidgetProvider::class.java
        )
        providers.forEach { cls ->
            runCatching {
                val ids = mgr.getAppWidgetIds(ComponentName(appCtx, cls))
                if (ids.isNotEmpty()) {
                    val intent = Intent(appCtx, cls).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    }
                    appCtx.sendBroadcast(intent)
                }
            }
        }
    }

    fun broadcastRefreshTimetable(context: Context) {
        val appCtx = context.applicationContext
        val mgr = AppWidgetManager.getInstance(appCtx) ?: return
        runCatching {
            val ids = mgr.getAppWidgetIds(ComponentName(appCtx, DarajaTimetableWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                val intent = Intent(appCtx, DarajaTimetableWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                appCtx.sendBroadcast(intent)
            }
        }
    }

    private fun parseExamStartMs(dateIso: String, timeRaw: String): Long? {
        val normalizedTime = timeRaw.trim().take(5).takeIf { it.matches(Regex("\\d{1,2}:\\d{2}")) } ?: "08:30"
        val paddedTime = if (normalizedTime.length == 4) "0$normalizedTime" else normalizedTime
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
                timeZone = ALGIERS_TZ
                isLenient = false
            }
            fmt.parse("$dateIso $paddedTime")?.time
        }.getOrNull()
    }

    private val TIME_MINUTES_REGEX = Regex("(\\d{1,2})\\s*[:hH.]\\s*(\\d{2})")

    private fun parseTimeMinutes(timeRaw: String): Int? {
        val match = TIME_MINUTES_REGEX.find(timeRaw.trim()) ?: return null
        val h = match.groupValues[1].toIntOrNull() ?: return null
        val m = match.groupValues[2].toIntOrNull() ?: return null
        return if (h in 0..23 && m in 0..59) h * 60 + m else null
    }

    private fun calendarDowToProgresDayId(dow: Int): Int = when (dow) {
        Calendar.SUNDAY -> 1
        Calendar.MONDAY -> 2
        Calendar.TUESDAY -> 3
        Calendar.WEDNESDAY -> 4
        Calendar.THURSDAY -> 5
        Calendar.FRIDAY -> 6
        Calendar.SATURDAY -> 7
        else -> 1
    }
}
