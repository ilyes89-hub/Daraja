package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.api.ExamScheduleItem
import com.example.api.ProgresEndpoints
import com.example.api.ProgresSchemaValidator
import com.example.network.ProgresApiClient
import com.example.network.ProgresResult
import com.example.security.EncryptedAcademicCache
import com.example.updates.AppUpdateCheckScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Unified hourly background sync scheduler powered by `AlarmManager.setAndAllowWhileIdle`
 * + `goAsync()` + `BOOT_COMPLETED` / `MY_PACKAGE_REPLACED`.
 *
 * On each hourly tick (only when online and safely guarding logged-out state):
 * 1. Checks for new grades/marks (`daraja_grades`) via encrypted cache diffing (non-duplicated).
 * 2. Checks for new or updated exam schedule entries (`daraja_exams`, non-duplicated).
 * 3. Checks GitHub Releases for newer app versions (`daraja_updates`, deduplicated by tag).
 */
object HourlySyncScheduler {
    private const val REQUEST_CODE = 8100
    const val ACTION_HOURLY_SYNC = "com.example.daraja.ACTION_HOURLY_SYNC"
    const val INTERVAL_MS: Long = 60L * 60L * 1000L // ~60 minutes
    internal const val RECEIVER_TIMEOUT_MS: Long = 24_000L

    private const val PREFS_NAME = "daraja_hourly_sync_state"
    private const val KEY_SEEN_EXAMS = "seen_exam_signatures"
    private const val KEY_SEEN_GRADES = "seen_grade_signatures"
    private const val KEY_LAST_RUN_MS = "last_hourly_sync_ms"

    private const val EXAM_NOTIFICATION_ID = 8201

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context.applicationContext, HourlySyncReceiver::class.java).apply {
            action = ACTION_HOURLY_SYNC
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
        intervalMs: Long = INTERVAL_MS
    ) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = System.currentTimeMillis() + intervalMs.coerceAtLeast(30L * 60L * 1000L)
        val pi = pendingIntent(appContext)
        try {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } catch (_: SecurityException) {
            runCatching { alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pi) }
        } catch (_: Exception) {
            runCatching { alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pi) }
        }
    }

    fun cancel(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching { alarmManager.cancel(pendingIntent(appContext)) }
    }

    /**
     * OEM-friendly connectivity check: intentionally does NOT require `NET_CAPABILITY_VALIDATED`,
     * which often falsely returns `false` on Algerian university Wi-Fi and aggressive Doze modes.
     */
    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    internal suspend fun runHourlySync(context: Context) {
        val appContext = context.applicationContext
        NotificationSoundManager.ensureAllChannels(appContext)
        if (!isNetworkAvailable(appContext)) return

        prefs(appContext).edit().putLong(KEY_LAST_RUN_MS, System.currentTimeMillis()).apply()

        // 1. Always check GitHub Releases for app updates (even when logged out)
        runCatching {
            AppUpdateCheckScheduler.runBackgroundCheck(appContext, notifyIfNew = true)
        }

        // 2. Skip academic PROGRES checks if logged out or user disabled notifications
        val cache = EncryptedAcademicCache(appContext)
        if (!cache.isLoggedIn() || !cache.isNotificationsEnabled()) return

        val uuid = cache.getUuid() ?: return
        val api = ProgresApiClient(appContext, cache)
        val lang = cache.getLanguage()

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

        // --- A. Grades diff check (`daraja_grades`) ---
        runCatching {
            val examPath = ProgresEndpoints.examResults(cardId)
            val ccPath = ProgresEndpoints.continuousAssessments(cardId)
            val trPath = ProgresEndpoints.academicTranscripts(uuid, cardId)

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
                val seenGrades = prefs(appContext).getStringSet(KEY_SEEN_GRADES, emptySet())?.toMutableSet()
                    ?: mutableSetOf()
                val freshDiffs = allDiffs.filter { diff ->
                    val sig = "${diff.subjectLabelFr}|${diff.subjectLabelAr}|${diff.newRawValue}"
                    sig !in seenGrades
                }
                if (freshDiffs.isNotEmpty()) {
                    PeriodicGradeNotificationDispatcher(appContext).dispatchNotifications(freshDiffs, lang)
                    freshDiffs.forEach { diff ->
                        seenGrades.add("${diff.subjectLabelFr}|${diff.subjectLabelAr}|${diff.newRawValue}")
                    }
                    prefs(appContext).edit()
                        .putStringSet(KEY_SEEN_GRADES, seenGrades.take(200).toSet())
                        .apply()
                }
            }
        }

        // --- B. Exam schedule diff check (`daraja_exams`) ---
        runCatching {
            val oofId = activeEnrollment.ouvertureOffreFormationId
            val niveauId = activeEnrollment.niveauId
            if (oofId > 0 && niveauId > 0) {
                val schedulePath = ProgresEndpoints.examSchedule(oofId, niveauId)
                val hadSnapshot = cache.getCachedResponse(schedulePath)?.rawJson?.isNotBlank() == true
                val prevSchedule = cache.getCachedResponse(schedulePath)?.rawJson?.let {
                    runCatching { ProgresSchemaValidator.parseExamSchedule(it) }.getOrNull()
                }.orEmpty()
                val prevSigs = prevSchedule.map(::examSignature).toSet()

                val freshRes = api.getExamSchedule(oofId, niveauId)
                if (freshRes is ProgresResult.Success && !freshRes.isStaleOffline && freshRes.data.isNotEmpty()) {
                    val freshSigs = freshRes.data.map(::examSignature).toSet()
                    val seenExams = prefs(appContext).getStringSet(KEY_SEEN_EXAMS, emptySet())?.toMutableSet()
                        ?: mutableSetOf()

                    if (!hadSnapshot && seenExams.isEmpty()) {
                        // Seed initial snapshot silently without spamming existing schedules
                        prefs(appContext).edit().putStringSet(KEY_SEEN_EXAMS, freshSigs).apply()
                    } else {
                        val addedOrUpdated = freshRes.data.filter { item ->
                            val sig = examSignature(item)
                            sig !in prevSigs && sig !in seenExams
                        }
                        if (addedOrUpdated.isNotEmpty()) {
                            dispatchExamScheduleNotification(appContext, addedOrUpdated, lang)
                            seenExams.addAll(addedOrUpdated.map(::examSignature))
                            prefs(appContext).edit()
                                .putStringSet(KEY_SEEN_EXAMS, seenExams.take(200).toSet())
                                .apply()
                        }
                    }
                }
            }
        }
    }

    private fun examSignature(item: ExamScheduleItem): String =
        listOf(
            item.id,
            item.mcLibelleFr.trim(),
            item.dateExamen.orEmpty().trim(),
            item.heureDebut.orEmpty().trim(),
            item.lieu.orEmpty().trim()
        ).joinToString("|")

    private fun hasNotificationPermission(context: Context): Boolean =
        com.example.background.DarajaBackgroundHelper.isNotificationsEnabled(context)

    private fun dispatchExamScheduleNotification(
        context: Context,
        changedItems: List<ExamScheduleItem>,
        langCode: String
    ) {
        if (!hasNotificationPermission(context)) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val sound = NotificationSoundManager.getSelectedSound(context)
        val channelId = NotificationSoundManager.ensureChannel(
            context = context,
            channelId = NotificationSoundManager.CHANNEL_EXAMS,
            nameAr = "الامتحانات وجدول الاختبارات",
            descriptionAr = "تنبيهات نشر أو تحديث جدول الامتحانات",
            sound = sound
        )

        val first = changedItems.first()
        val firstName = if (langCode == "ar") {
            first.mcLibelleAr.ifBlank { first.mcLibelleFr }
        } else {
            first.mcLibelleFr.ifBlank { first.mcLibelleAr }
        }
        val title = when (langCode) {
            "ar" -> "تحديث في جدول الامتحانات"
            "fr" -> "Mise à jour du planning d'examens"
            else -> "Exam schedule updated"
        }
        val body = if (changedItems.size == 1) {
            val timePart = listOfNotNull(
                first.dateExamen?.takeIf { it.isNotBlank() },
                first.heureDebut?.takeIf { it.isNotBlank() },
                first.lieu?.takeIf { it.isNotBlank() }
            ).joinToString(" • ")
            if (timePart.isNotBlank()) "$firstName ($timePart)" else firstName
        } else {
            when (langCode) {
                "ar" -> "تم نشر أو تحديث ${changedItems.size} مواعيد امتحانات (${firstName} وغيرها)"
                "fr" -> "${changedItems.size} examen(s) ajouté(s) ou modifié(s)"
                else -> "${changedItems.size} exam(s) added or updated"
            }
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            EXAM_NOTIFICATION_ID,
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
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        runCatching { manager.notify(EXAM_NOTIFICATION_ID, notification) }
    }
}

class HourlySyncReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != null && intent.action != HourlySyncScheduler.ACTION_HOURLY_SYNC) {
            return
        }
        val pendingResult = runCatching { goAsync() }.getOrNull()
        val appContext = context.applicationContext
        val wakeLock = runCatching {
            val pm = appContext.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
            pm?.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "Daraja:HourlySync")?.apply {
                setReferenceCounted(false)
                acquire(30_000L)
            }
        }.getOrNull()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(HourlySyncScheduler.RECEIVER_TIMEOUT_MS) {
                    HourlySyncScheduler.runHourlySync(appContext)
                }
                com.example.background.DarajaBackgroundHelper.recordLastBackgroundRun(
                    context = appContext,
                    source = "hourly_sync",
                    status = "ok",
                    isError = false
                )
            } catch (_: Throwable) {
                com.example.background.DarajaBackgroundHelper.recordLastBackgroundRun(
                    context = appContext,
                    source = "hourly_sync",
                    status = "error",
                    isError = true
                )
            } finally {
                runCatching { HourlySyncScheduler.scheduleNext(appContext) }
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

class HourlySyncBootReceiver : BroadcastReceiver() {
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
        runCatching { NotificationSoundManager.ensureAllChannels(appContext) }
        runCatching { HourlySyncScheduler.scheduleNext(appContext) }
    }
}
