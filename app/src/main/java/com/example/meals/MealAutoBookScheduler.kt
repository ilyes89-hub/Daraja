package com.example.meals

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.PowerManager
import com.example.MainActivity
import com.example.security.EncryptedAcademicCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Timestamped non-secret diagnostic snapshot for the ONOU Weekly Auto-Booking pipeline,
 * stored in private SharedPreferences so the UI can read it instantaneously.
 */
data class MealAutoBookDiagnosticSnapshot(
    val lastFireTimeMs: Long = 0L,
    val lastTrigger: String = "",
    val lastTokenStatus: String = "",
    val lastCheckedDates: String = "",
    val lastBookedDates: String = "",
    val lastResultText: String = "",
    val lastIsError: Boolean = false,
    val nextAlarmMs: Long = 0L,
    val lastAlarmMode: String = ""
)

object MealAutoBookDiagnostics {
    private const val PREFS_NAME = "daraja_autobook_diag"
    private const val KEY_LAST_FIRE_MS = "last_fire_time_ms"
    private const val KEY_LAST_TRIGGER = "last_trigger"
    private const val KEY_LAST_TOKEN_STATUS = "last_token_status"
    private const val KEY_LAST_CHECKED_DATES = "last_checked_dates"
    private const val KEY_LAST_BOOKED_DATES = "last_booked_dates"
    private const val KEY_LAST_RESULT_TEXT = "last_result_text"
    private const val KEY_LAST_IS_ERROR = "last_is_error"
    private const val KEY_NEXT_ALARM_MS = "next_alarm_ms"
    private const val KEY_LAST_ALARM_MODE = "last_alarm_mode"
    private const val KEY_PENDING_OFFLINE_RETRY = "pending_offline_retry"
    private const val KEY_OFFLINE_RETRY_ATTEMPTS = "offline_retry_attempts"
    private const val KEY_OFFLINE_RETRY_NOTIFIED = "offline_retry_notified"

    fun saveNextAlarm(context: Context, triggerAtMs: Long, alarmMode: String) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_NEXT_ALARM_MS, triggerAtMs)
            .putString(KEY_LAST_ALARM_MODE, alarmMode)
            .apply()
    }

    fun clearNextAlarm(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_NEXT_ALARM_MS, 0L)
            .putString(KEY_LAST_ALARM_MODE, "off")
            .apply()
    }

    fun isPendingOfflineRetry(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_PENDING_OFFLINE_RETRY, false)

    fun getOfflineRetryAttempts(context: Context): Int =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_OFFLINE_RETRY_ATTEMPTS, 0)

    fun isOfflineRetryNotified(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_OFFLINE_RETRY_NOTIFIED, false)

    fun markOfflineRetryPending(context: Context, attempts: Int, notified: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PENDING_OFFLINE_RETRY, true)
            .putInt(KEY_OFFLINE_RETRY_ATTEMPTS, attempts.coerceAtLeast(0))
            .putBoolean(KEY_OFFLINE_RETRY_NOTIFIED, notified)
            .apply()
    }

    fun clearOfflineRetry(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PENDING_OFFLINE_RETRY, false)
            .putInt(KEY_OFFLINE_RETRY_ATTEMPTS, 0)
            .putBoolean(KEY_OFFLINE_RETRY_NOTIFIED, false)
            .apply()
    }

    fun saveRun(
        context: Context,
        fireTimeMs: Long,
        trigger: String,
        tokenStatus: String,
        checkedDates: List<String>,
        bookedDates: List<String>,
        resultText: String,
        isError: Boolean
    ) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_FIRE_MS, fireTimeMs)
            .putString(KEY_LAST_TRIGGER, trigger)
            .putString(KEY_LAST_TOKEN_STATUS, tokenStatus)
            .putString(KEY_LAST_CHECKED_DATES, checkedDates.joinToString(", "))
            .putString(KEY_LAST_BOOKED_DATES, bookedDates.joinToString(", "))
            .putString(KEY_LAST_RESULT_TEXT, resultText)
            .putBoolean(KEY_LAST_IS_ERROR, isError)
            .apply()
    }

    fun read(context: Context): MealAutoBookDiagnosticSnapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return MealAutoBookDiagnosticSnapshot(
            lastFireTimeMs = prefs.getLong(KEY_LAST_FIRE_MS, 0L),
            lastTrigger = prefs.getString(KEY_LAST_TRIGGER, "").orEmpty(),
            lastTokenStatus = prefs.getString(KEY_LAST_TOKEN_STATUS, "").orEmpty(),
            lastCheckedDates = prefs.getString(KEY_LAST_CHECKED_DATES, "").orEmpty(),
            lastBookedDates = prefs.getString(KEY_LAST_BOOKED_DATES, "").orEmpty(),
            lastResultText = prefs.getString(KEY_LAST_RESULT_TEXT, "").orEmpty(),
            lastIsError = prefs.getBoolean(KEY_LAST_IS_ERROR, false),
            nextAlarmMs = prefs.getLong(KEY_NEXT_ALARM_MS, 0L),
            lastAlarmMode = prefs.getString(KEY_LAST_ALARM_MODE, "").orEmpty()
        )
    }
}

/**
 * Schedules daily ONOU meal auto-booking and automatic transient-error retries
 * via Android AlarmManager using `setAlarmClock` (with `setExactAndAllowWhileIdle` and
 * `setAndAllowWhileIdle` fallbacks) so the alarm fires ON THE EXACT MINUTE and is
 * never deferred by Doze mode.
 */
object MealAutoBookScheduler {
    private const val DAILY_REQUEST_CODE = 5300
    private const val RETRY_REQUEST_CODE = 5302
    private const val SHOW_INTENT_REQUEST_CODE = 5303
    private const val RECEIVER_TIMEOUT_MS = 75_000L
    internal const val WAKE_LOCK_TIMEOUT_MS = 90_000L

    const val ACTION_AUTO_BOOK_TICK = "com.example.daraja.ACTION_MEAL_AUTO_BOOK"
    const val ACTION_AUTO_BOOK_RETRY = "com.example.daraja.ACTION_MEAL_AUTO_BOOK_RETRY"

    const val ALARM_MODE_CLOCK = "alarm_clock"
    const val ALARM_MODE_EXACT = "exact"
    const val ALARM_MODE_INEXACT = "inexact"

    internal const val TIMEOUT_MS = RECEIVER_TIMEOUT_MS
    const val OFFLINE_RETRY_MINUTES = 5L
    const val MAX_OFFLINE_RETRY_ATTEMPTS = 72 // 6 hours cap

    /**
     * Checks whether the device has active AND validated internet connectivity
     * before dispatching ONOU API requests in the background receiver.
     */
    fun hasValidatedInternet(context: Context): Boolean {
        return try {
            val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Immediately dispatches a pending offline retry when internet connectivity returns
     * while the app is active (called from `ConnectivityManager.NetworkCallback`).
     */
    fun triggerPendingOfflineRetryIfOnline(context: Context) {
        val appContext = context.applicationContext
        if (!MealAutoBookDiagnostics.isPendingOfflineRetry(appContext)) return
        val cache = EncryptedAcademicCache(appContext)
        val cfg = MealAutoBookConfig.fromJson(cache.getMealAutoBookConfigJson())
        if (!cfg.enabled) {
            MealAutoBookDiagnostics.clearOfflineRetry(appContext)
            cancelRetry(appContext)
            return
        }
        if (!hasValidatedInternet(appContext)) return
        val intent = Intent(appContext, MealAutoBookReceiver::class.java).apply {
            action = ACTION_AUTO_BOOK_RETRY
        }
        runCatching { appContext.sendBroadcast(intent) }
    }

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

    private fun buildShowAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            SHOW_INTENT_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun setDozeSafeAlarm(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMs: Long,
        pendingIntent: PendingIntent,
        preferAlarmClock: Boolean
    ): String {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        if (canExact && preferAlarmClock) {
            val clockResult = runCatching {
                val info = AlarmManager.AlarmClockInfo(triggerAtMs, buildShowAppPendingIntent(context))
                alarmManager.setAlarmClock(info, pendingIntent)
            }
            if (clockResult.isSuccess) return ALARM_MODE_CLOCK
        }
        return try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    pendingIntent
                )
                ALARM_MODE_EXACT
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    pendingIntent
                )
                ALARM_MODE_INEXACT
            }
        } catch (_: Throwable) {
            runCatching {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    pendingIntent
                )
            }.onFailure {
                runCatching {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
                }
            }
            ALARM_MODE_INEXACT
        }
    }

    /**
     * Schedules the daily auto-book alarm strictly in the future at the user's chosen `HH:mm`.
     * Always fires every day to inspect `today + 1`, `today + 2`, and `today + 3`.
     */
    fun scheduleNext(context: Context, config: MealAutoBookConfig) {
        if (!config.enabled) {
            cancel(context)
            return
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAtMs = MealAutoBookPlanner.nextTriggerTimeMillis(config.hour, config.minute)
        val pendingIntent = buildPendingIntent(context, DAILY_REQUEST_CODE, ACTION_AUTO_BOOK_TICK)
        val mode = setDozeSafeAlarm(
            context = context,
            alarmManager = alarmManager,
            triggerAtMs = triggerAtMs,
            pendingIntent = pendingIntent,
            preferAlarmClock = true
        )
        MealAutoBookDiagnostics.saveNextAlarm(context, triggerAtMs, mode)
    }

    fun scheduleRetry(
        context: Context,
        delayMinutes: Long = OFFLINE_RETRY_MINUTES
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val safeDelayMs = delayMinutes.coerceAtLeast(1L) * 60_000L
        val triggerAtMs = System.currentTimeMillis() + safeDelayMs
        val pendingIntent = buildPendingIntent(context, RETRY_REQUEST_CODE, ACTION_AUTO_BOOK_RETRY)
        setDozeSafeAlarm(
            context = context,
            alarmManager = alarmManager,
            triggerAtMs = triggerAtMs,
            pendingIntent = pendingIntent,
            preferAlarmClock = false
        )
    }

    fun cancelRetry(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(context, RETRY_REQUEST_CODE, ACTION_AUTO_BOOK_RETRY))
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(context, DAILY_REQUEST_CODE, ACTION_AUTO_BOOK_TICK))
        alarmManager.cancel(buildPendingIntent(context, RETRY_REQUEST_CODE, ACTION_AUTO_BOOK_RETRY))
        MealAutoBookDiagnostics.clearOfflineRetry(context)
        MealAutoBookDiagnostics.clearNextAlarm(context)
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

        val pendingResult = runCatching { goAsync() }.getOrNull()
        val appContext = context.applicationContext
        val wakeLock = runCatching {
            val pm = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Daraja:MealAutoBook")?.apply {
                setReferenceCounted(false)
                acquire(MealAutoBookScheduler.WAKE_LOCK_TIMEOUT_MS)
            }
        }.getOrNull()

        CoroutineScope(Dispatchers.IO).launch {
            var shouldScheduleRetry = false
            try {
                // 1. Immediately reschedule next day's alarm so a failure never breaks future days.
                runCatching {
                    val cache = EncryptedAcademicCache(appContext)
                    val cfg = MealAutoBookConfig.fromJson(cache.getMealAutoBookConfigJson())
                    if (cfg.enabled) {
                        MealAutoBookScheduler.scheduleNext(appContext, cfg)
                    } else {
                        MealAutoBookScheduler.cancel(appContext)
                    }
                }

                // 2. Check active + validated internet BEFORE calling ONOU APIs.
                if (!MealAutoBookScheduler.hasValidatedInternet(appContext)) {
                    val prevAttempts = if (trigger == MealAutoBookExecutor.TRIGGER_RETRY) {
                        MealAutoBookDiagnostics.getOfflineRetryAttempts(appContext)
                    } else 0
                    val nextAttempt = prevAttempts + 1
                    val cache = EncryptedAcademicCache(appContext)
                    val cfg = MealAutoBookConfig.fromJson(cache.getMealAutoBookConfigJson())
                    val lang = cache.getLanguage()
                    if (cfg.enabled && nextAttempt <= MealAutoBookScheduler.MAX_OFFLINE_RETRY_ATTEMPTS) {
                        val alreadyNotified = MealAutoBookDiagnostics.isOfflineRetryNotified(appContext)
                        MealAutoBookDiagnostics.markOfflineRetryPending(
                            context = appContext,
                            attempts = nextAttempt,
                            notified = true
                        )
                        shouldScheduleRetry = true
                        if (!alreadyNotified) {
                            MealAutoBookExecutor.showQuietOfflineNotification(appContext, lang)
                        }
                        MealAutoBookDiagnostics.saveRun(
                            context = appContext,
                            fireTimeMs = System.currentTimeMillis(),
                            trigger = trigger,
                            tokenStatus = "offline ($nextAttempt/${MealAutoBookScheduler.MAX_OFFLINE_RETRY_ATTEMPTS})",
                            checkedDates = emptyList(),
                            bookedDates = emptyList(),
                            resultText = "بانتظار الإنترنت لإتمام الحجز التلقائي...",
                            isError = false
                        )
                        com.example.background.DarajaBackgroundHelper.recordLastAutoBookingRun(
                            context = appContext,
                            status = "offline_retry ($nextAttempt)",
                            isError = false
                        )
                    } else {
                        MealAutoBookDiagnostics.clearOfflineRetry(appContext)
                        MealAutoBookScheduler.cancelRetry(appContext)
                    }
                    return@launch
                }

                // 3. Run the full auto-booking pipeline under a generous timeout inside WakeLock.
                val outcome = withTimeoutOrNull(MealAutoBookScheduler.TIMEOUT_MS) {
                    runBookingTask(
                        context = appContext,
                        trigger = trigger,
                        forceManual = false
                    )
                }
                when {
                    outcome == null -> {
                        val prevAttempts = MealAutoBookDiagnostics.getOfflineRetryAttempts(appContext)
                        val nextAttempt = prevAttempts + 1
                        if (nextAttempt <= MealAutoBookScheduler.MAX_OFFLINE_RETRY_ATTEMPTS) {
                            val alreadyNotified = MealAutoBookDiagnostics.isOfflineRetryNotified(appContext)
                            MealAutoBookDiagnostics.markOfflineRetryPending(appContext, nextAttempt, true)
                            shouldScheduleRetry = true
                            if (!alreadyNotified) {
                                val lang = EncryptedAcademicCache(appContext).getLanguage()
                                MealAutoBookExecutor.showQuietOfflineNotification(appContext, lang)
                            }
                        } else {
                            MealAutoBookDiagnostics.clearOfflineRetry(appContext)
                            MealAutoBookScheduler.cancelRetry(appContext)
                        }
                        com.example.background.DarajaBackgroundHelper.recordLastAutoBookingRun(
                            context = appContext,
                            status = "timeout",
                            isError = true
                        )
                    }
                    (outcome is MealAutoBookOutcome.Booked && outcome.shouldRetry) ||
                        (outcome is MealAutoBookOutcome.Failed && outcome.shouldRetry) -> {
                        val prevAttempts = MealAutoBookDiagnostics.getOfflineRetryAttempts(appContext)
                        val nextAttempt = prevAttempts + 1
                        if (nextAttempt <= MealAutoBookScheduler.MAX_OFFLINE_RETRY_ATTEMPTS) {
                            MealAutoBookDiagnostics.markOfflineRetryPending(appContext, nextAttempt, true)
                            shouldScheduleRetry = true
                        } else {
                            MealAutoBookDiagnostics.clearOfflineRetry(appContext)
                            MealAutoBookScheduler.cancelRetry(appContext)
                        }
                    }
                    outcome is MealAutoBookOutcome.Booked ||
                        outcome is MealAutoBookOutcome.NothingToBook ||
                        outcome is MealAutoBookOutcome.SkippedAlreadyRanToday -> {
                        MealAutoBookDiagnostics.clearOfflineRetry(appContext)
                        MealAutoBookScheduler.cancelRetry(appContext)
                    }
                    outcome is MealAutoBookOutcome.Failed -> {
                        MealAutoBookDiagnostics.clearOfflineRetry(appContext)
                        MealAutoBookScheduler.cancelRetry(appContext)
                    }
                }
            } catch (t: Throwable) {
                val prevAttempts = MealAutoBookDiagnostics.getOfflineRetryAttempts(appContext)
                val nextAttempt = prevAttempts + 1
                if (nextAttempt <= MealAutoBookScheduler.MAX_OFFLINE_RETRY_ATTEMPTS) {
                    val alreadyNotified = MealAutoBookDiagnostics.isOfflineRetryNotified(appContext)
                    MealAutoBookDiagnostics.markOfflineRetryPending(appContext, nextAttempt, true)
                    shouldScheduleRetry = true
                    if (!alreadyNotified) {
                        val lang = runCatching { EncryptedAcademicCache(appContext).getLanguage() }.getOrDefault("ar")
                        MealAutoBookExecutor.showQuietOfflineNotification(appContext, lang)
                    }
                } else {
                    MealAutoBookDiagnostics.clearOfflineRetry(appContext)
                    MealAutoBookScheduler.cancelRetry(appContext)
                }
                com.example.background.DarajaBackgroundHelper.recordLastAutoBookingRun(
                    context = appContext,
                    status = "error",
                    isError = true
                )
            } finally {
                if (shouldScheduleRetry) {
                    runCatching {
                        val cache = EncryptedAcademicCache(appContext)
                        val cfg = MealAutoBookConfig.fromJson(cache.getMealAutoBookConfigJson())
                        if (cfg.enabled) {
                            MealAutoBookScheduler.scheduleRetry(
                                context = appContext,
                                delayMinutes = MealAutoBookScheduler.OFFLINE_RETRY_MINUTES
                            )
                        }
                    }
                }
                runCatching {
                    if (wakeLock?.isHeld == true) {
                        wakeLock.release()
                    }
                }
                runCatching { pendingResult?.finish() }
            }
        }
    }

    companion object {
        /**
         * Single shared entry point invoked by both `MealAutoBookReceiver.onReceive()`
         * and the UI's "اختبار الحجز التلقائي الآن" button.
         */
        suspend fun runBookingTask(
            context: Context,
            trigger: String = MealAutoBookExecutor.TRIGGER_AUTO,
            forceManual: Boolean = false,
            wilayaOverride: String? = null,
            residenceOverride: String? = null
        ): MealAutoBookOutcome {
            return MealAutoBookExecutor.execute(
                context = context.applicationContext,
                wilayaOverride = wilayaOverride,
                residenceOverride = residenceOverride,
                forceManual = forceManual,
                ignoreDailyGuard = true,
                trigger = trigger
            )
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
            action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            (exactPermAction != null && action == exactPermAction)
        if (!supported) return

        val appContext = context.applicationContext
        runCatching {
            val cache = EncryptedAcademicCache(appContext)
            val cfg = MealAutoBookConfig.fromJson(cache.getMealAutoBookConfigJson())
            if (cfg.enabled) {
                MealAutoBookScheduler.scheduleNext(appContext, cfg)
                if (MealAutoBookDiagnostics.isPendingOfflineRetry(appContext)) {
                    MealAutoBookScheduler.scheduleRetry(
                        appContext,
                        delayMinutes = MealAutoBookScheduler.OFFLINE_RETRY_MINUTES
                    )
                }
            }
        }
    }
}
