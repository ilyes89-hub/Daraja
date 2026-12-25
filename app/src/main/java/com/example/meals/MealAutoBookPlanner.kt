package com.example.meals

import com.example.api.MealReservation
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Per-day meal preferences for the weekly auto-booking planner.
 * `menuTypes`: 1 = Breakfast, 2 = Lunch, 3 = Dinner.
 */
data class DayMealPlan(
    val menuTypes: Set<Int> = setOf(2),
    val depotId: Int? = null
)

/**
 * One timestamped record of a background, retry, or manual auto-booking run.
 */
data class MealAutoBookLogEntry(
    val timestampMs: Long,
    val trigger: String, // "auto", "retry", "manual"
    val status: String,  // "booked", "skipped", "retry", "failed"
    val message: String
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("ts", timestampMs)
        put("trigger", trigger)
        put("status", status)
        put("msg", message)
    }

    companion object {
        fun fromJson(obj: JSONObject?): MealAutoBookLogEntry? {
            if (obj == null) return null
            val ts = obj.optLong("ts", 0L)
            val msg = obj.optString("msg", "").trim()
            if (ts <= 0L || msg.isBlank()) return null
            return MealAutoBookLogEntry(
                timestampMs = ts,
                trigger = obj.optString("trigger", "auto").ifBlank { "auto" },
                status = obj.optString("status", "skipped").ifBlank { "skipped" },
                message = msg
            )
        }
    }
}

/**
 * Persisted configuration for Smart Weekly Meal Auto-Booking (ONOU).
 */
data class MealAutoBookConfig(
    val enabled: Boolean = false,
    val hour: Int = DEFAULT_HOUR,
    val minute: Int = DEFAULT_MINUTE,
    val enabledDaysOfWeek: Set<Int> = DEFAULT_ENABLED_DAYS,
    val dayPlans: Map<Int, DayMealPlan> = DEFAULT_DAY_PLANS,
    val defaultDepotId: Int? = null,
    val lastAutoBookDate: String? = null,
    val lastRunSummary: String? = null,
    val lastRunTimestampMs: Long = 0L,
    val lastBookedDates: List<String> = emptyList(),
    val retryDateIso: String? = null,
    val retryCountToday: Int = 0,
    val runLog: List<MealAutoBookLogEntry> = emptyList()
) {
    fun planForDay(dayOfWeek: Int): DayMealPlan = dayPlans[dayOfWeek] ?: DayMealPlan(
        menuTypes = setOf(2),
        depotId = defaultDepotId
    )

    fun withLogEntry(
        entry: MealAutoBookLogEntry,
        maxEntries: Int = MAX_LOG_ENTRIES
    ): MealAutoBookConfig = copy(
        runLog = (listOf(entry) + runLog).take(maxEntries)
    )

    fun retriesUsedForDate(dateIso: String): Int =
        if (retryDateIso == dateIso) retryCountToday.coerceAtLeast(0) else 0

    fun toJson(): String {
        val daysArr = JSONArray()
        enabledDaysOfWeek.sorted().forEach { daysArr.put(it) }

        val plansObj = JSONObject()
        dayPlans.forEach { (dow, plan) ->
            val mtArr = JSONArray()
            plan.menuTypes.filter { it in 1..3 }.sorted().forEach { mtArr.put(it) }
            val pObj = JSONObject().apply {
                put("menuTypes", mtArr)
                if (plan.depotId != null) put("depotId", plan.depotId)
            }
            plansObj.put(dow.toString(), pObj)
        }

        val logArr = JSONArray()
        runLog.take(MAX_LOG_ENTRIES).forEach { entry ->
            logArr.put(entry.toJson())
        }

        val bookedDatesArr = JSONArray()
        lastBookedDates.distinct().sorted().forEach { bookedDatesArr.put(it) }

        return JSONObject().apply {
            put("enabled", enabled)
            put("hour", hour.coerceIn(0, 23))
            put("minute", minute.coerceIn(0, 59))
            put("enabledDays", daysArr)
            put("dayPlans", plansObj)
            if (defaultDepotId != null) put("defaultDepotId", defaultDepotId)
            if (!lastAutoBookDate.isNullOrBlank()) put("lastAutoBookDate", lastAutoBookDate)
            if (!lastRunSummary.isNullOrBlank()) put("lastRunSummary", lastRunSummary)
            put("lastRunTimestampMs", lastRunTimestampMs)
            put("lastBookedDates", bookedDatesArr)
            if (!retryDateIso.isNullOrBlank()) put("retryDateIso", retryDateIso)
            put("retryCountToday", retryCountToday.coerceAtLeast(0))
            put("runLog", logArr)
        }.toString()
    }

    companion object {
        const val DEFAULT_HOUR = 10
        const val DEFAULT_MINUTE = 0
        const val MAX_RETRIES_PER_DAY = 72 // 6 hours * 12 retries/hour
        const val RETRY_DELAY_MINUTES = 5L
        const val MAX_LOG_ENTRIES = 12

        // Sun–Thu enabled by default; Fri–Sat disabled (Algerian university week)
        val DEFAULT_ENABLED_DAYS: Set<Int> = setOf(
            Calendar.SUNDAY,
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY
        )

        val WEEK_DAYS_ORDER: List<Int> = listOf(
            Calendar.SUNDAY,
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY,
            Calendar.SATURDAY
        )

        val DEFAULT_DAY_PLANS: Map<Int, DayMealPlan> = WEEK_DAYS_ORDER.associateWith {
            DayMealPlan(menuTypes = setOf(2), depotId = null)
        }

        fun fromJson(raw: String?): MealAutoBookConfig {
            if (raw.isNullOrBlank()) return MealAutoBookConfig()
            return try {
                val obj = JSONObject(raw)
                val enabledDays = mutableSetOf<Int>()
                val dArr = obj.optJSONArray("enabledDays")
                if (dArr != null) {
                    for (i in 0 until dArr.length()) {
                        val d = dArr.optInt(i, -1)
                        if (d in Calendar.SUNDAY..Calendar.SATURDAY) enabledDays.add(d)
                    }
                } else {
                    enabledDays.addAll(DEFAULT_ENABLED_DAYS)
                }

                val defaultDepot = if (obj.has("defaultDepotId") && !obj.isNull("defaultDepotId")) {
                    obj.optInt("defaultDepotId")
                } else null

                val plansMap = mutableMapOf<Int, DayMealPlan>()
                val pObj = obj.optJSONObject("dayPlans")
                if (pObj != null) {
                    for (dow in WEEK_DAYS_ORDER) {
                        val entry = pObj.optJSONObject(dow.toString()) ?: continue
                        val mtSet = mutableSetOf<Int>()
                        val mtArr = entry.optJSONArray("menuTypes")
                        if (mtArr != null) {
                            for (j in 0 until mtArr.length()) {
                                val mt = mtArr.optInt(j, -1)
                                if (mt in 1..3) mtSet.add(mt)
                            }
                        }
                        val depotId = if (entry.has("depotId") && !entry.isNull("depotId")) {
                            entry.optInt("depotId")
                        } else null
                        plansMap[dow] = DayMealPlan(
                            menuTypes = mtSet,
                            depotId = depotId
                        )
                    }
                }
                for (dow in WEEK_DAYS_ORDER) {
                    plansMap.putIfAbsent(dow, DayMealPlan(menuTypes = setOf(2), depotId = defaultDepot))
                }

                val logEntries = mutableListOf<MealAutoBookLogEntry>()
                val logArr = obj.optJSONArray("runLog")
                if (logArr != null) {
                    for (i in 0 until logArr.length()) {
                        val entry = MealAutoBookLogEntry.fromJson(logArr.optJSONObject(i))
                        if (entry != null) logEntries.add(entry)
                    }
                }

                val bookedDatesList = mutableListOf<String>()
                val bdArr = obj.optJSONArray("lastBookedDates")
                if (bdArr != null) {
                    for (i in 0 until bdArr.length()) {
                        val d = bdArr.optString(i, "").trim()
                        if (d.isNotBlank()) bookedDatesList.add(d)
                    }
                }

                MealAutoBookConfig(
                    enabled = obj.optBoolean("enabled", false),
                    hour = obj.optInt("hour", DEFAULT_HOUR).coerceIn(0, 23),
                    minute = obj.optInt("minute", DEFAULT_MINUTE).coerceIn(0, 59),
                    enabledDaysOfWeek = enabledDays,
                    dayPlans = plansMap,
                    defaultDepotId = defaultDepot,
                    lastAutoBookDate = obj.optString("lastAutoBookDate").takeIf { it.isNotBlank() },
                    lastRunSummary = obj.optString("lastRunSummary").takeIf { it.isNotBlank() },
                    lastRunTimestampMs = obj.optLong("lastRunTimestampMs", 0L),
                    lastBookedDates = bookedDatesList.distinct().sorted(),
                    retryDateIso = obj.optString("retryDateIso").takeIf { it.isNotBlank() },
                    retryCountToday = obj.optInt("retryCountToday", 0).coerceAtLeast(0),
                    runLog = logEntries.take(MAX_LOG_ENTRIES)
                )
            } catch (_: Exception) {
                MealAutoBookConfig()
            }
        }
    }
}

/**
 * One ONOU `/reservemeal` batch grouped by (menuType, depotId) with max 3 dates.
 */
data class MealAutoBookBatch(
    val menuType: Int,
    val depotId: Int,
    val dates: List<String>
) {
    fun toApiMeals(): List<Triple<String, Int, Int>> =
        dates.map { dateIso -> Triple(dateIso, menuType, depotId) }
}

/**
 * Output of the deterministic rolling 3-day planner.
 */
data class MealAutoBookPlan(
    val todayIso: String,
    val checkedDates: List<String> = emptyList(),
    val existingKeys: Set<String>,
    val batches: List<MealAutoBookBatch>,
    val totalPlannedMeals: Int,
    val skippedDisabledDays: Int,
    val skippedLeadTimeCount: Int,
    val skippedExistingCount: Int,
    val skippedMissingDepotCount: Int
)

/**
 * Pure, deterministic planner for the Rolling 3-Day Window (`today + 1` to `today + 3`).
 * `Calendar.DAY_OF_WEEK` mapping: Sunday = 1, Monday = 2, ..., Saturday = 7.
 * All date/time computations use Algeria time (`Africa/Algiers`, UTC+1 year-round).
 */
object MealAutoBookPlanner {
    val ALGERIA_TIME_ZONE: TimeZone = TimeZone.getTimeZone("Africa/Algiers")
    const val LEAD_TIME_MS: Long = 24L * 60L * 60L * 1000L

    fun formatIsoDateAlgeria(timeMillis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = ALGERIA_TIME_ZONE
        return sdf.format(Date(timeMillis))
    }

    fun formatTimestampAlgeria(timeMillis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        sdf.timeZone = ALGERIA_TIME_ZONE
        return sdf.format(Date(timeMillis))
    }

    fun formatTimestampWithSecondsAlgeria(timeMillis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        sdf.timeZone = ALGERIA_TIME_ZONE
        return sdf.format(Date(timeMillis))
    }

    /**
     * Approximate meal start hour in Algeria time (`Africa/Algiers`) for optional 24h lead time checks:
     * - Breakfast (1): 07:00
     * - Lunch (2): 12:00
     * - Dinner (3): 19:00
     */
    fun mealHourForType(menuType: Int): Int = when (menuType) {
        1 -> 7
        2 -> 12
        3 -> 19
        else -> 12
    }

    fun buildExistingKeys(reservations: List<MealReservation>): Set<String> =
        reservations.mapNotNull { r ->
            val d = r.dateReserve.trim().take(10)
            if (d.length == 10) "${d}_${r.menuType}" else null
        }.toSet()

    fun planUpcomingMeals(
        config: MealAutoBookConfig,
        existingReservations: List<MealReservation>,
        nowMillis: Long,
        fallbackDepotId: Int? = null,
        enforce24hLeadTime: Boolean = true
    ): MealAutoBookPlan {
        val todayIso = formatIsoDateAlgeria(nowMillis)
        val existingKeys = buildExistingKeys(existingReservations)

        val baseCal = Calendar.getInstance(ALGERIA_TIME_ZONE).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val grouped = linkedMapOf<Pair<Int, Int>, MutableList<String>>()
        val checkedDates = mutableListOf<String>()
        var skippedDisabledDays = 0
        var skippedLeadTime = 0
        var skippedExisting = 0
        var skippedMissingDepot = 0

        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = ALGERIA_TIME_ZONE
        }

        // ONOU forbids booking `today`; inspect strictly `today + 1`, `today + 2`, `today + 3`.
        for (offset in 1..3) {
            val targetCal = (baseCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val dayOfWeek = targetCal.get(Calendar.DAY_OF_WEEK) // Sun=1 .. Sat=7
            val dateIso = isoFmt.format(targetCal.time)
            checkedDates.add(dateIso)

            if (dayOfWeek !in config.enabledDaysOfWeek) {
                skippedDisabledDays += 1
                continue
            }

            val dayPlan = config.planForDay(dayOfWeek)
            val selectedMeals = dayPlan.menuTypes.filter { it in 1..3 }.sorted()
            for (menuType in selectedMeals) {
                if (enforce24hLeadTime) {
                    val mealCal = (targetCal.clone() as Calendar).apply {
                        set(Calendar.HOUR_OF_DAY, mealHourForType(menuType))
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    if (mealCal.timeInMillis - nowMillis < LEAD_TIME_MS) {
                        skippedLeadTime += 1
                        continue
                    }
                }

                val key = "${dateIso}_$menuType"
                if (key in existingKeys) {
                    skippedExisting += 1
                    continue
                }

                val depotId = dayPlan.depotId ?: config.defaultDepotId ?: fallbackDepotId
                if (depotId == null || depotId <= 0) {
                    skippedMissingDepot += 1
                    continue
                }

                grouped.getOrPut(menuType to depotId) { mutableListOf() }.add(dateIso)
            }
        }

        val batches = mutableListOf<MealAutoBookBatch>()
        var totalMeals = 0
        grouped.forEach { (key, dates) ->
            val uniqueSortedDates = dates.distinct().sorted()
            uniqueSortedDates.chunked(3).forEach { chunk ->
                batches.add(
                    MealAutoBookBatch(
                        menuType = key.first,
                        depotId = key.second,
                        dates = chunk
                    )
                )
                totalMeals += chunk.size
            }
        }

        return MealAutoBookPlan(
            todayIso = todayIso,
            checkedDates = checkedDates,
            existingKeys = existingKeys,
            batches = batches,
            totalPlannedMeals = totalMeals,
            skippedDisabledDays = skippedDisabledDays,
            skippedLeadTimeCount = skippedLeadTime,
            skippedExistingCount = skippedExisting,
            skippedMissingDepotCount = skippedMissingDepot
        )
    }

    /**
     * Computes the next daily alarm trigger timestamp strictly in the future
     * using Algeria time (`Africa/Algiers`, UTC+1 year-round).
     */
    fun nextTriggerTimeMillis(hour: Int, minute: Int, nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance(ALGERIA_TIME_ZONE).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis + 5_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }
}
