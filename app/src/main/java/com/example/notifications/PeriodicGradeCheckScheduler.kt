package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.example.api.ProgresSchemaValidator
import com.example.network.ProgresApiClient
import com.example.network.ProgresResult
import com.example.security.EncryptedAcademicCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Reliable closed-app periodic grade checker backed by Android `AlarmManager` + `goAsync()`
 * + `RECEIVE_BOOT_COMPLETED`. Compares freshly fetched exams, continuous assessments, and
 * transcripts against the previous encrypted cache snapshot and dispatches notifications
 * with `ic_stat_daraja` and the user's selected custom chime.
 */
object PeriodicGradeCheckScheduler {
    private const val REQUEST_CODE = 6100
    const val ACTION_PERIODIC_GRADE_CHECK = "com.example.daraja.ACTION_PERIODIC_GRADE_CHECK"
    const val DEFAULT_INTERVAL_MS: Long = 4L * 60L * 60L * 1000L // 4 hours
    internal const val RECEIVER_TIMEOUT_MS: Long = 22_000L

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context.applicationContext, PeriodicGradeCheckReceiver::class.java).apply {
            action = ACTION_PERIODIC_GRADE_CHECK
        }
        return PendingIntent.getBroadcast(
            context.applicationContext,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun scheduleNext(
        context: Context,
        intervalMs: Long = DEFAULT_INTERVAL_MS
    ) {
        val appContext = context.applicationContext
        val cache = EncryptedAcademicCache(appContext)
        if (!cache.isLoggedIn() || !cache.isNotificationsEnabled()) {
            cancel(appContext)
            return
        }
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = System.currentTimeMillis() + intervalMs.coerceAtLeast(30L * 60L * 1000L)
        val pi = pendingIntent(appContext)

        com.example.background.DarajaBackgroundHelper.scheduleExactOrFallback(
            alarmManager = alarmManager,
            triggerAtMs = triggerAt,
            pendingIntent = pi
        )
    }

    fun cancel(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching { alarmManager.cancel(pendingIntent(appContext)) }
    }

    private fun isNetworkConnected(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    internal suspend fun runBackgroundCheck(context: Context) {
        val appContext = context.applicationContext
        val cache = EncryptedAcademicCache(appContext)
        if (!cache.isLoggedIn() || !cache.isNotificationsEnabled()) return
        if (!isNetworkConnected(appContext)) return

        val uuid = cache.getUuid() ?: return
        val api = ProgresApiClient(appContext, cache)
        val lang = cache.getLanguage()
        val dispatcher = PeriodicGradeNotificationDispatcher(appContext)

        // Resolve the active enrollment cardId (saved year preferred, fallback to latest enrollment)
        val enrollRes = api.getStudentEnrollments(uuid)
        val enrollments = (enrollRes as? ProgresResult.Success)?.data ?: return
        if (enrollments.isEmpty()) return
        val savedYearId = cache.getSelectedYearId()
        val activeEnrollment = enrollments
            .sortedByDescending { it.anneeAcademiqueId }
            .firstOrNull { it.anneeAcademiqueId == savedYearId }
            ?: enrollments.maxByOrNull { it.anneeAcademiqueId }
            ?: return
        val cardId = activeEnrollment.id

        // Snapshot previous cached JSON BEFORE fetching fresh responses
        val examPath = com.example.api.ProgresEndpoints.examResults(cardId)
        val ccPath = com.example.api.ProgresEndpoints.continuousAssessments(cardId)
        val trPath = com.example.api.ProgresEndpoints.academicTranscripts(uuid, cardId)

        val prevExams = cache.getCachedResponse(examPath)?.rawJson?.let {
            runCatching { ProgresSchemaValidator.parseExamResults(it) }.getOrNull()
        }.orEmpty()
        val prevCc = cache.getCachedResponse(ccPath)?.rawJson?.let {
            runCatching { ProgresSchemaValidator.parseContinuousAssessments(it) }.getOrNull()
        }.orEmpty()
        val prevTranscripts = cache.getCachedResponse(trPath)?.rawJson?.let {
            runCatching { ProgresSchemaValidator.parseAcademicTranscripts(it) }.getOrNull()
        }.orEmpty()

        val allDiffs = mutableListOf<GradeDiffNotification>()

        val examRes = api.getExamResults(cardId)
        if (examRes is ProgresResult.Success && !examRes.isStaleOffline && prevExams.isNotEmpty()) {
            allDiffs += GradeDiffEngine.diffExamResults(prevExams, examRes.data)
        }

        val ccRes = api.getContinuousAssessments(cardId)
        if (ccRes is ProgresResult.Success && !ccRes.isStaleOffline && prevCc.isNotEmpty()) {
            allDiffs += GradeDiffEngine.diffContinuousAssessments(prevCc, ccRes.data)
        }

        val trRes = api.getAcademicTranscripts(uuid, cardId)
        if (trRes is ProgresResult.Success && !trRes.isStaleOffline && prevTranscripts.isNotEmpty()) {
            allDiffs += GradeDiffEngine.diffTranscripts(prevTranscripts, trRes.data)
        }

        if (allDiffs.isNotEmpty()) {
            dispatcher.dispatchNotifications(allDiffs, lang)
        }
        com.example.background.DarajaBackgroundHelper.recordLastBackgroundRun(
            context = appContext,
            source = "grade_check",
            status = if (allDiffs.isNotEmpty()) "new_grades_${allDiffs.size}" else "ok",
            isError = false
        )
    }
}

class PeriodicGradeCheckReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != null && intent.action != PeriodicGradeCheckScheduler.ACTION_PERIODIC_GRADE_CHECK) {
            return
        }
        val pendingResult = runCatching { goAsync() }.getOrNull()
        val appContext = context.applicationContext
        val wakeLock = runCatching {
            val pm = appContext.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
            pm?.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "Daraja:GradeCheck")?.apply {
                setReferenceCounted(false)
                acquire(30_000L)
            }
        }.getOrNull()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(PeriodicGradeCheckScheduler.RECEIVER_TIMEOUT_MS) {
                    PeriodicGradeCheckScheduler.runBackgroundCheck(appContext)
                }
            } catch (_: Throwable) {
                com.example.background.DarajaBackgroundHelper.recordLastBackgroundRun(
                    context = appContext,
                    source = "grade_check",
                    status = "error",
                    isError = true
                )
            } finally {
                runCatching { PeriodicGradeCheckScheduler.scheduleNext(appContext) }
                runCatching {
                    if (wakeLock?.isHeld == true) {
                        wakeLock.release()
                    }
                }
                runCatching { pendingResult?.finish() }
            }
        }
    }
}

class PeriodicGradeCheckBootReceiver : BroadcastReceiver() {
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

        // Reschedule ALL active background alarms, pending retries, channels, and widgets safely
        com.example.background.DarajaBackgroundHelper.rescheduleAllActiveBackgroundWork(context.applicationContext)
    }
}
