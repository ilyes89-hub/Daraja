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
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Schedules daily ONOU meal auto-booking and automatic transient-error retries
 * via Android AlarmManager (surviving reboot, clock/timezone changes, and app updates
 * via `MealAutoBookBootReceiver`). Avoids restricted exact-alarm permissions on Android 12+.
 */
object MealAutoBookScheduler {
    private const val DAILY_REQUEST_CODE = 5300
    private const val RETRY_REQUEST_CODE = 5302
    private const val RECEIVER_TIMEOUT_MS = 22_000L

    const val ACTION_AUTO_BOOK_TICK = "com.example.daraja.ACTION_MEAL_AUTO_BOOK"
    const val ACTION_AUTO_BOOK_RETRY = "com.example.daraja.ACTION_MEAL_AUTO_BOOK_RETRY"

    internal const val TIMEOUT_MS = RECEIVER_TIMEOUT_MS

    private fun buildPendingIntent(
        context: Context,
        requestCode: Int,
        action: String
    ): PendingIntent {
        val intent = Intent(context, MealAutoBookReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun setDozeSafeAlarm(
        alarmManager: AlarmManager,
        triggerAtMs: Long,
        pendingIntent: PendingIntent
    ) {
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

    fun scheduleNext(context: Context, config: MealAutoBookConfig) {
        if (!config.enabled) {
            cancel(context)
            return
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAtMs = MealAutoBookPlanner.nextTriggerTimeMillis(config.hour, config.minute)
        val pendingIntent = buildPendingIntent(context, DAILY_REQUEST_CODE, ACTION_AUTO_BOOK_TICK)
        setDozeSafeAlarm(alarmManager, triggerAtMs, pendingIntent)
    }

    fun scheduleRetry(
        context: Context,
        delayMinutes: Long = MealAutoBookConfig.RETRY_DELAY_MINUTES
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val safeDelayMs = delayMinutes.coerceAtLeast(1L) * 60_000L
        val triggerAtMs = System.currentTimeMillis() + safeDelayMs
        val pendingIntent = buildPendingIntent(context, RETRY_REQUEST_CODE, ACTION_AUTO_BOOK_RETRY)
        setDozeSafeAlarm(alarmManager, triggerAtMs, pendingIntent)
    }

    fun cancelRetry(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(context, RETRY_REQUEST_CODE, ACTION_AUTO_BOOK_RETRY))
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(context, DAILY_REQUEST_CODE, ACTION_AUTO_BOOK_TICK))
        alarmManager.cancel(buildPendingIntent(context, RETRY_REQUEST_CODE, ACTION_AUTO_BOOK_RETRY))
    }
}

class MealAutoBookReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        if (action != null &&
            action != MealAutoBookScheduler.ACTION_AUTO_BOOK_TICK &&
            action != MealAutoBookScheduler.ACTION_AUTO_BOOK_RETRY
        ) {
            return
        }

        val trigger = if (action == MealAutoBookScheduler.ACTION_AUTO_BOOK_RETRY) {
            MealAutoBookExecutor.TRIGGER_RETRY
        } else {
            MealAutoBookExecutor.TRIGGER_AUTO
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            var shouldScheduleRetry = false
            try {
                val outcome = withTimeoutOrNull(MealAutoBookScheduler.TIMEOUT_MS) {
                    MealAutoBookExecutor.execute(
                        context = appContext,
                        forceManual = false,
                        trigger = trigger
                    )
                }
                if (outcome == null) {
                    shouldScheduleRetry = runCatching {
                        MealAutoBookExecutor.recordReceiverTimeout(appContext, trigger)
                    }.getOrDefault(false)
                } else if (outcome is MealAutoBookOutcome.Failed && outcome.shouldRetry) {
                    shouldScheduleRetry = true
                }
            } catch (_: Throwable) {
                shouldScheduleRetry = runCatching {
                    MealAutoBookExecutor.recordReceiverTimeout(appContext, trigger)
                }.getOrDefault(false)
            } finally {
                runCatching {
                    val cache = EncryptedAcademicCache(appContext)
                    val cfg = MealAutoBookConfig.fromJson(cache.getMealAutoBookConfigJson())
                    if (cfg.enabled) {
                        MealAutoBookScheduler.scheduleNext(appContext, cfg)
                        if (shouldScheduleRetry) {
                            MealAutoBookScheduler.scheduleRetry(appContext)
                        }
                    } else {
                        MealAutoBookScheduler.cancel(appContext)
                    }
                }
                runCatching { pendingResult.finish() }
            }
        }
    }
}

class MealAutoBookBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val exactPermAction = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        } else {
            null
        }
        val supported = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            (exactPermAction != null && action == exactPermAction)
        if (!supported) return

        val appContext = context.applicationContext
        val cache = EncryptedAcademicCache(appContext)
        val cfg = MealAutoBookConfig.fromJson(cache.getMealAutoBookConfigJson())
        if (cfg.enabled) {
            MealAutoBookScheduler.scheduleNext(appContext, cfg)
        }
    }
}
