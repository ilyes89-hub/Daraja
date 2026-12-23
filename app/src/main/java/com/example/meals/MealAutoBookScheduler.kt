package com.example.meals

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.security.EncryptedAcademicCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Schedules daily ONOU meal auto-booking via Android AlarmManager (surviving reboot
 * via `MealAutoBookBootReceiver`). Avoids restricted exact-alarm permissions on Android 12+.
 */
object MealAutoBookScheduler {
    private const val REQUEST_CODE = 5300
    const val ACTION_AUTO_BOOK_TICK = "com.example.daraja.ACTION_MEAL_AUTO_BOOK"

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MealAutoBookReceiver::class.java).apply {
            action = ACTION_AUTO_BOOK_TICK
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun scheduleNext(context: Context, config: MealAutoBookConfig) {
        if (!config.enabled) {
            cancel(context)
            return
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAtMs = MealAutoBookPlanner.nextTriggerTimeMillis(config.hour, config.minute)
        val pendingIntent = buildPendingIntent(context)

        try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMs,
                pendingIntent
            )
        }
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(context))
    }
}

class MealAutoBookReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                MealAutoBookExecutor.execute(
                    context = appContext,
                    forceManual = false
                )
            } finally {
                val cache = EncryptedAcademicCache(appContext)
                val cfg = MealAutoBookConfig.fromJson(cache.getMealAutoBookConfigJson())
                if (cfg.enabled) {
                    MealAutoBookScheduler.scheduleNext(appContext, cfg)
                }
                pendingResult.finish()
            }
        }
    }
}

class MealAutoBookBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val appContext = context.applicationContext
        val cache = EncryptedAcademicCache(appContext)
        val cfg = MealAutoBookConfig.fromJson(cache.getMealAutoBookConfigJson())
        if (cfg.enabled) {
            MealAutoBookScheduler.scheduleNext(appContext, cfg)
        }
    }
}
