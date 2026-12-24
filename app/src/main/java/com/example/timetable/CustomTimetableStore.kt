package com.example.timetable

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class CustomTimetableEntry(
    val id: String = UUID.randomUUID().toString(),
    val dayId: Int, // 7=Sat, 1=Sun, 2=Mon, 3=Tue, 4=Wed, 5=Thu
    val startTime: String, // HH:mm
    val endTime: String,   // HH:mm
    val moduleName: String,
    val type: String = TYPE_COURS, // COURS, TD, TP
    val room: String = "",
    val instructor: String = "",
    val reminderEnabled: Boolean = false,
    val reminderMinutesBefore: Int = 15 // 10, 15, or 30
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("dayId", dayId)
        put("startTime", startTime)
        put("endTime", endTime)
        put("moduleName", moduleName)
        put("type", type)
        put("room", room)
        put("instructor", instructor)
        put("reminderEnabled", reminderEnabled)
        put("reminderMinutesBefore", reminderMinutesBefore)
    }

    companion object {
        const val TYPE_COURS = "COURS"
        const val TYPE_TD = "TD"
        const val TYPE_TP = "TP"

        val ALLOWED_LEAD_MINUTES = listOf(10, 15, 30)

        fun fromJson(obj: JSONObject): CustomTimetableEntry = CustomTimetableEntry(
            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
            dayId = obj.optInt("dayId", 1).coerceIn(1, 7),
            startTime = obj.optString("startTime", "08:30"),
            endTime = obj.optString("endTime", "10:00"),
            moduleName = obj.optString("moduleName", ""),
            type = obj.optString("type", TYPE_COURS).ifBlank { TYPE_COURS },
            room = obj.optString("room", ""),
            instructor = obj.optString("instructor", ""),
            reminderEnabled = obj.optBoolean("reminderEnabled", false),
            reminderMinutesBefore = obj.optInt("reminderMinutesBefore", 15).let {
                if (it in ALLOWED_LEAD_MINUTES) it else 15
            }
        )
    }
}

/**
 * Persists the student's personal editable weekly timetable entries as JSON inside SharedPreferences.
 */
object CustomTimetableStore {
    private const val PREFS_NAME = "daraja_custom_timetable"
    private const val KEY_ENTRIES = "custom_entries_json"
    private const val KEY_PREFER_CUSTOM = "prefer_custom_timetable"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadEntries(context: Context): List<CustomTimetableEntry> {
        val raw = prefs(context).getString(KEY_ENTRIES, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    add(CustomTimetableEntry.fromJson(item))
                }
            }.sortedWith(compareBy({ daySortOrder(it.dayId) }, { it.startTime }))
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveEntries(context: Context, entries: List<CustomTimetableEntry>) {
        val arr = JSONArray()
        entries.forEach { arr.put(it.toJson()) }
        prefs(context).edit().putString(KEY_ENTRIES, arr.toString()).apply()
    }

    fun setPreferCustom(context: Context, preferCustom: Boolean) {
        prefs(context).edit().putBoolean(KEY_PREFER_CUSTOM, preferCustom).apply()
    }

    fun isPreferCustom(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PREFER_CUSTOM, false)

    fun daySortOrder(dayId: Int): Int = when (dayId) {
        7 -> 0 // Saturday
        1 -> 1 // Sunday
        2 -> 2 // Monday
        3 -> 3 // Tuesday
        4 -> 4 // Wednesday
        5 -> 5 // Thursday
        6 -> 6 // Friday
        else -> 9
    }
}
