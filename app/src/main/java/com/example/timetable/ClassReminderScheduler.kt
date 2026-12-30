package com.example.timetable

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.notifications.NotificationSoundManager
import com.example.security.EncryptedAcademicCache
import java.util.Calendar
import java.util.TimeZone

object ClassReminderScheduler {
    private const val ACTION_CLASS_REMINDER = "com.example.daraja.ACTION_CLASS_REMINDER"
    private const val EXTRA_ENTRY_ID = "extra_entry_id"

    private fun requestCodeFor(entryId: String): Int = 70000 + (entryId.hashCode() and 0x7FFF)

    fun scheduleAll(context: Context, entries: List<CustomTimetableEntry> = CustomTimetableStore.loadEntries(context)) {
        entries.forEach { entry ->
            if (entry.reminderEnabled) {
                schedule(context, entry)
            } else {
                cancel(context, entry.id)
            }
        }
    }

    fun schedule(context: Context, entry: CustomTimetableEntry) {
        if (!entry.reminderEnabled) {
            cancel(context, entry.id)
            return
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = computeNextTriggerMillis(entry)
        val pending = pendingIntentFor(context, entry.id) ?: return
        com.example.background.DarajaBackgroundHelper.scheduleExactOrFallback(
            alarmManager = alarmManager,
            triggerAtMs = triggerAt,
            pendingIntent = pending
        )
    }

    fun cancel(context: Context, entryId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pending = pendingIntentFor(context, entryId) ?: return
        runCatching { alarmManager.cancel(pending) }
    }

    private fun pendingIntentFor(context: Context, entryId: String): PendingIntent? {
        val intent = Intent(context.applicationContext, ClassReminderReceiver::class.java).apply {
            action = ACTION_CLASS_REMINDER
            putExtra(EXTRA_ENTRY_ID, entryId)
        }
        return PendingIntent.getBroadcast(
            context.applicationContext,
            requestCodeFor(entryId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * Maps Daraja dayId (1=Sun..7=Sat) to `Calendar.DAY_OF_WEEK` (1=Sun..7=Sat)
     * and computes the next weekly occurrence minus `reminderMinutesBefore`.
     */
    fun computeNextTriggerMillis(
        entry: CustomTimetableEntry,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val parts = entry.startTime.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8
        val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 30
        val calDay = entry.dayId.coerceIn(1, 7)

        val cal = Calendar.getInstance(TimeZone.getDefault()).apply {
            timeInMillis = nowMillis
            set(Calendar.DAY_OF_WEEK, calDay)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, -entry.reminderMinutesBefore)
        }

        if (cal.timeInMillis <= nowMillis + 60_000L) {
            cal.add(Calendar.WEEK_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    internal fun showReminderNotification(context: Context, entry: CustomTimetableEntry) {
        try {
            if (!com.example.background.DarajaBackgroundHelper.isNotificationsEnabled(context)) return
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val sound = NotificationSoundManager.getSelectedSound(context)
            val channelId = NotificationSoundManager.ensureActiveChannel(context, sound)
            val lang = EncryptedAcademicCache(context).getLanguage()

            val typeLabel = when (entry.type) {
                CustomTimetableEntry.TYPE_TD -> "TD"
                CustomTimetableEntry.TYPE_TP -> "TP"
                else -> when (lang) {
                    "ar" -> "محاضرة"
                    "fr" -> "Cours"
                    else -> "Lecture"
                }
            }
            val title = when (lang) {
                "ar" -> "تذكير بحصة بعد ${entry.reminderMinutesBefore} دقيقة"
                "fr" -> "Rappel de cours dans ${entry.reminderMinutesBefore} min"
                else -> "Class reminder in ${entry.reminderMinutesBefore} min"
            }
            val roomPart = if (entry.room.isNotBlank()) " • ${entry.room}" else ""
            val body = "${entry.moduleName} ($typeLabel) • ${entry.startTime}$roomPart"
            val notifId = requestCodeFor(entry.id)
            val openIntent = Intent(context, com.example.MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPi = PendingIntent.getActivity(
                context,
                notifId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_stat_daraja)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setSound(NotificationSoundManager.soundUriFor(context, sound))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(contentPi)
                .setAutoCancel(true)
                .build()

            manager.notify(notifId, notification)
        } catch (_: Exception) {
            // Safe guard
        }
    }
}

class ClassReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val entryId = intent?.getStringExtra("extra_entry_id") ?: return
        val appContext = context.applicationContext
        runCatching {
            val entry = CustomTimetableStore.loadEntries(appContext).firstOrNull { it.id == entryId } ?: return@runCatching
            if (!entry.reminderEnabled) return@runCatching
            ClassReminderScheduler.showReminderNotification(appContext, entry)
            // Reschedule for next week
            ClassReminderScheduler.schedule(appContext, entry)
            com.example.background.DarajaBackgroundHelper.recordLastBackgroundRun(
                context = appContext,
                source = "class_reminder",
                status = "ok",
                isError = false
            )
        }
    }
}

class ClassReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val exactPermAction = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        } else {
            null
        }
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            exactPermAction -> {
                runCatching { ClassReminderScheduler.scheduleAll(context.applicationContext) }
            }
        }
    }
}
