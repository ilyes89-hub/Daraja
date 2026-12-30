package com.example.updates

import android.Manifest
import android.app.AlarmManager
import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.MainActivity
import com.example.R
import com.example.notifications.NotificationSoundManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.File

/**
 * SharedPreferences store for update checks, notification deduplication,
 * post-update celebration tracking, release notes caching, and APK downloads.
 */
object AppUpdatePreferences {
    private const val PREFS_NAME = "daraja_app_updates"
    private const val KEY_LAST_NOTIFIED_TAG = "last_notified_tag"
    private const val KEY_LAST_CHECK_MS = "last_update_check_ms"
    private const val KEY_LAST_DOWNLOAD_ID = "last_apk_download_id"
    private const val KEY_LAST_DOWNLOAD_VERSION = "last_apk_download_version"
    private const val KEY_LAST_SEEN_VERSION_CODE = "last_seen_version_code"
    private const val KEY_LAST_SEEN_VERSION_NAME = "last_seen_version_name"
    private const val KEY_RELEASE_NOTES_PREFIX = "release_notes_cache_"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLastNotifiedTag(context: Context): String? =
        prefs(context).getString(KEY_LAST_NOTIFIED_TAG, null)
            ?.takeIf { it.isNotBlank() }
            ?.let { SemanticVersion.stripPrefix(it) }

    fun setLastNotifiedTag(context: Context, tag: String) {
        prefs(context).edit()
            .putString(KEY_LAST_NOTIFIED_TAG, SemanticVersion.stripPrefix(tag))
            .apply()
    }

    fun getLastCheckTimestampMs(context: Context): Long =
        prefs(context).getLong(KEY_LAST_CHECK_MS, 0L)

    fun setLastCheckTimestampMs(context: Context, timestampMs: Long = System.currentTimeMillis()) {
        prefs(context).edit()
            .putLong(KEY_LAST_CHECK_MS, timestampMs)
            .apply()
    }

    fun saveActiveDownload(context: Context, downloadId: Long, version: String) {
        prefs(context).edit()
            .putLong(KEY_LAST_DOWNLOAD_ID, downloadId)
            .putString(KEY_LAST_DOWNLOAD_VERSION, SemanticVersion.stripPrefix(version))
            .apply()
    }

    fun getActiveDownloadId(context: Context): Long =
        prefs(context).getLong(KEY_LAST_DOWNLOAD_ID, -1L)

    fun getActiveDownloadVersion(context: Context): String? =
        prefs(context).getString(KEY_LAST_DOWNLOAD_VERSION, null)

    fun getLastSeenVersionCode(context: Context): Long =
        prefs(context).getLong(KEY_LAST_SEEN_VERSION_CODE, -1L)

    fun getLastSeenVersionName(context: Context): String? =
        prefs(context).getString(KEY_LAST_SEEN_VERSION_NAME, null)?.takeIf { it.isNotBlank() }

    fun markVersionAsSeen(context: Context, details: AppVersionInfo.Details) {
        prefs(context).edit()
            .putLong(KEY_LAST_SEEN_VERSION_CODE, details.versionCode)
            .putString(KEY_LAST_SEEN_VERSION_NAME, details.normalizedName)
            .apply()
    }

    /**
     * Checks whether the user just upgraded from a previously saved version.
     * On first-ever fresh install (no saved version), silently records the current version and returns false.
     */
    fun shouldShowPostUpdateCelebration(context: Context, current: AppVersionInfo.Details): Boolean {
        val savedCode = getLastSeenVersionCode(context)
        val savedName = getLastSeenVersionName(context)
        if (savedCode <= 0L && savedName.isNullOrBlank()) {
            markVersionAsSeen(context, current)
            return false
        }
        val codeUpgraded = savedCode > 0L && current.versionCode > savedCode
        val nameUpgraded = !savedName.isNullOrBlank() &&
            SemanticVersion.compare(current.normalizedName, savedName) > 0
        return codeUpgraded || nameUpgraded
    }

    fun cacheReleaseNotes(context: Context, versionKey: String, release: GitHubReleaseInfo) {
        val normalizedKey = SemanticVersion.stripPrefix(versionKey)
        if (normalizedKey.isBlank()) return
        val json = JSONObject().apply {
            put("tag_name", release.tagName)
            put("clean_version", release.cleanVersion)
            put("title", release.title)
            put("notes", release.notes)
            put("published_at", release.publishedAt ?: "")
            put("html_url", release.htmlUrl)
        }.toString()
        prefs(context).edit()
            .putString("$KEY_RELEASE_NOTES_PREFIX$normalizedKey", json)
            .apply()
    }

    fun getCachedReleaseNotes(context: Context, versionKey: String): GitHubReleaseInfo? {
        val normalizedKey = SemanticVersion.stripPrefix(versionKey)
        if (normalizedKey.isBlank()) return null
        val raw = prefs(context).getString("$KEY_RELEASE_NOTES_PREFIX$normalizedKey", null)
            ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val clean = obj.optString("clean_version", normalizedKey)
                .ifBlank { normalizedKey }
            val tag = obj.optString("tag_name", "v$clean").ifBlank { "v$clean" }
            GitHubReleaseInfo(
                tagName = tag,
                cleanVersion = clean,
                title = obj.optString("title", "v$clean").ifBlank { "v$clean" },
                notes = obj.optString("notes", ""),
                publishedAt = obj.optString("published_at", "").takeIf { it.isNotBlank() },
                htmlUrl = obj.optString("html_url", GitHubUpdateChecker.RELEASES_PAGE_URL)
                    .takeIf { it.startsWith("https://") }
                    ?: GitHubUpdateChecker.RELEASES_PAGE_URL,
                apkDownloadUrl = null,
                apkSizeBytes = null,
                apkName = null
            )
        }.getOrNull()
    }
}

/**
 * Reliable background GitHub Releases update scheduler & notification dispatcher.
 * - Uses dedicated HIGH importance channel `daraja_updates`.
 * - Runs every 6 hours via AlarmManager.setAndAllowWhileIdle().
 * - Reschedules on BOOT_COMPLETED, MY_PACKAGE_REPLACED, TIME_SET, TIMEZONE_CHANGED.
 * - Deduplicates notifications strictly by normalized tag (`lastNotifiedTag == latestNormalizedTag`).
 */
object AppUpdateCheckScheduler {
    const val EXTRA_OPEN_UPDATES = "extra_open_updates"
    const val ACTION_CHECK_APP_UPDATE = "com.example.daraja.ACTION_CHECK_APP_UPDATE"
    const val UPDATES_CHANNEL_ID = "daraja_updates"
    const val CHECK_INTERVAL_MS: Long = 6L * 60L * 60L * 1000L // 6 hours
    const val FOREGROUND_THROTTLE_MS: Long = 15L * 60L * 1000L // 15 minutes
    internal const val RECEIVER_TIMEOUT_MS: Long = 20_000L
    private const val ALARM_REQUEST_CODE = 7200
    private const val NOTIFICATION_ID = 7201
    private const val TEST_NOTIFICATION_ID = 7202

    private fun alarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context.applicationContext, AppUpdateCheckReceiver::class.java).apply {
            action = ACTION_CHECK_APP_UPDATE
        }
        return PendingIntent.getBroadcast(
            context.applicationContext,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun scheduleNext(context: Context, intervalMs: Long = CHECK_INTERVAL_MS) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = System.currentTimeMillis() + intervalMs.coerceAtLeast(15L * 60L * 1000L)
        val pi = alarmPendingIntent(appContext)
        try {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } catch (_: SecurityException) {
            runCatching { alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pi) }
        } catch (_: Exception) {
            runCatching { alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pi) }
        }
    }

    fun shouldRunForegroundCheck(context: Context): Boolean {
        val last = AppUpdatePreferences.getLastCheckTimestampMs(context)
        return System.currentTimeMillis() - last >= FOREGROUND_THROTTLE_MS
    }

    fun ensureUpdatesChannel(context: Context): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return UPDATES_CHANNEL_ID
            val existing = manager.getNotificationChannel(UPDATES_CHANNEL_ID)
            if (existing == null) {
                val selectedSound = runCatching { NotificationSoundManager.getSelectedSound(context) }.getOrNull()
                val soundUri = selectedSound?.let {
                    runCatching { NotificationSoundManager.soundUriFor(context, it) }.getOrNull()
                }
                val attrs = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .build()
                val channel = NotificationChannel(
                    UPDATES_CHANNEL_ID,
                    "تحديثات تطبيق درجة",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "إشعارات توفر إصدارات وتحديثات جديدة لتطبيق درجة"
                    enableVibration(true)
                    if (soundUri != null) {
                        setSound(soundUri, attrs)
                    }
                }
                manager.createNotificationChannel(channel)
            }
        }
        return UPDATES_CHANNEL_ID
    }

    private fun hasNotificationPermission(context: Context): Boolean =
        com.example.background.DarajaBackgroundHelper.isNotificationsEnabled(context)

    private fun isNetworkConnected(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    internal suspend fun runBackgroundCheck(context: Context, notifyIfNew: Boolean = true): UpdateCheckResult? {
        val appContext = context.applicationContext
        if (!isNetworkConnected(appContext)) return null

        val currentVersion = AppVersionInfo.current(appContext).normalizedName
        val result = GitHubUpdateChecker.checkForUpdates(currentVersion)
        AppUpdatePreferences.setLastCheckTimestampMs(appContext)

        if (notifyIfNew && result is UpdateCheckResult.UpdateAvailable) {
            val latestNormalizedTag = SemanticVersion.stripPrefix(result.release.cleanVersion)
            val lastNotifiedTag = AppUpdatePreferences.getLastNotifiedTag(appContext)
            // Only skip if we already notified for this exact normalized tag.
            if (lastNotifiedTag != latestNormalizedTag) {
                val posted = showUpdateNotification(appContext, latestNormalizedTag, isTest = false)
                if (posted) {
                    AppUpdatePreferences.setLastNotifiedTag(appContext, latestNormalizedTag)
                }
            }
        }
        return result
    }

    /**
     * Posts an immediate test notification on the `daraja_updates` channel so users can verify delivery.
     * Returns true if the notification was dispatched successfully.
     */
    fun showTestUpdateNotification(context: Context): Boolean {
        val current = AppVersionInfo.current(context)
        return showUpdateNotification(context.applicationContext, current.normalizedName, isTest = true)
    }

    private fun showUpdateNotification(
        context: Context,
        remoteVersion: String,
        isTest: Boolean
    ): Boolean {
        val channelId = ensureUpdatesChannel(context)
        if (!hasNotificationPermission(context)) return false

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_UPDATES, true)
        }
        val notifId = if (isTest) TEST_NOTIFICATION_ID else NOTIFICATION_ID
        val contentPi = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isTest) {
            "اختبار إشعار التحديثات • v$remoteVersion"
        } else {
            "تحديث جديد لتطبيق درجة: v$remoteVersion"
        }
        val body = if (isTest) {
            "إشعارات التحديثات تعمل بنجاح! اضغط لفتح صفحة الإصدار وأبرز التحسينات."
        } else {
            "اضغط لفتح التحديثات وتحميل أحدث الميزات والتحسينات مباشرة."
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_daraja)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        return runCatching {
            manager.notify(notifId, notification)
            true
        }.getOrDefault(false)
    }
}

class AppUpdateCheckReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != null && intent.action != AppUpdateCheckScheduler.ACTION_CHECK_APP_UPDATE) {
            return
        }
        val pendingResult = runCatching { goAsync() }.getOrNull()
        val appContext = context.applicationContext
        val wakeLock = runCatching {
            val pm = appContext.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
            pm?.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "Daraja:UpdateCheck")?.apply {
                setReferenceCounted(false)
                acquire(25_000L)
            }
        }.getOrNull()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(AppUpdateCheckScheduler.RECEIVER_TIMEOUT_MS) {
                    AppUpdateCheckScheduler.runBackgroundCheck(appContext, notifyIfNew = true)
                }
            } catch (_: Throwable) {
                // Never crash background receiver
            } finally {
                runCatching { AppUpdateCheckScheduler.scheduleNext(appContext) }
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

class AppUpdateBootReceiver : BroadcastReceiver() {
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
        runCatching { AppUpdateCheckScheduler.ensureUpdatesChannel(appContext) }
        runCatching { AppUpdateCheckScheduler.scheduleNext(appContext) }
    }
}

/**
 * State model for in-app APK downloading via Android's built-in DownloadManager.
 */
sealed class ApkDownloadState {
    data object Idle : ApkDownloadState()
    data class Downloading(
        val downloadId: Long,
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : ApkDownloadState()
    data class Completed(
        val downloadId: Long,
        val version: String,
        val fileName: String
    ) : ApkDownloadState()
    data class Failed(
        val messageAr: String
    ) : ApkDownloadState()
}

object DarajaApkDownloader {
    private const val APK_MIME = "application/vnd.android.package-archive"
    private const val APP_DOWNLOAD_SUBDIR = "Daraja"

    fun apkFileNameFor(tag: String): String {
        val normalized = SemanticVersion.stripPrefix(tag)
        return "Daraja-$normalized.apk"
    }

    /**
     * Deletes any older `Daraja-*.apk` files that do not match [keepVersionTag]
     * (and optionally deletes the matching target file too when starting a fresh download).
     */
    fun cleanupStaleApks(
        context: Context,
        keepVersionTag: String?,
        deleteMatchingTarget: Boolean = false
    ) {
        val keepFileName = keepVersionTag?.takeIf { it.isNotBlank() }?.let { apkFileNameFor(it) }
        val dirs = buildList {
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.let {
                add(File(it, APP_DOWNLOAD_SUBDIR))
            }
            runCatching {
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            }.getOrNull()?.let { add(it) }
        }
        dirs.forEach { dir ->
            runCatching {
                if (!dir.exists() || !dir.isDirectory) return@runCatching
                dir.listFiles()?.forEach { file ->
                    if (!file.isFile) return@forEach
                    val name = file.name
                    val isDarajaApk = name.startsWith("Daraja-", ignoreCase = true) &&
                        name.endsWith(".apk", ignoreCase = true)
                    val isLegacyUpdateApk = name.equals("update.apk", ignoreCase = true)
                    if (!isDarajaApk && !isLegacyUpdateApk) return@forEach

                    val isTarget = keepFileName != null && name.equals(keepFileName, ignoreCase = true)
                    if (!isTarget || deleteMatchingTarget) {
                        file.delete()
                    }
                }
            }
        }
    }

    private fun resolveExistingVersionFile(context: Context, fileName: String): File? {
        val appExtFile = File(
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
            "$APP_DOWNLOAD_SUBDIR/$fileName"
        )
        if (appExtFile.exists() && appExtFile.length() > 0L) return appExtFile
        val publicFile = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            fileName
        )
        if (publicFile.exists() && publicFile.length() > 0L) return publicFile
        return null
    }

    fun hasValidDownloadedFile(context: Context, downloadId: Long, versionTag: String): Boolean {
        val fileName = apkFileNameFor(versionTag)
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        val dmUri = runCatching { dm?.getUriForDownloadedFile(downloadId) }.getOrNull()
        val dmLocalFileMatches = runCatching {
            val query = DownloadManager.Query().setFilterById(downloadId)
            dm?.query(query)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use false
                val uriIdx = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                val localUri = if (uriIdx >= 0) cursor.getString(uriIdx).orEmpty() else ""
                localUri.isBlank() || localUri.contains(fileName, ignoreCase = true)
            } ?: false
        }.getOrDefault(false)
        if (dmUri != null && dmLocalFileMatches) {
            return resolveExistingVersionFile(context, fileName) != null || dmLocalFileMatches
        }
        return resolveExistingVersionFile(context, fileName) != null
    }

    fun enqueueDownload(
        context: Context,
        apkUrl: String,
        remoteVersion: String
    ): Long? {
        val safeUrl = apkUrl.trim()
        if (!safeUrl.startsWith("https://")) return null
        val cleanVersion = SemanticVersion.stripPrefix(remoteVersion)
        val fileName = apkFileNameFor(cleanVersion)
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return null

        // Remove any older Daraja-*.apk (and any stale copy of this version) before enqueuing
        cleanupStaleApks(context, keepVersionTag = cleanVersion, deleteMatchingTarget = true)

        return runCatching {
            val request = DownloadManager.Request(Uri.parse(safeUrl)).apply {
                setTitle("درجة | Daraja v$cleanVersion")
                setDescription("جارٍ تحميل التحديث...")
                setMimeType(APK_MIME)
                setAllowedOverMetered(true)
                setAllowedOverRoaming(true)
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                try {
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                } catch (_: Exception) {
                    setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, "$APP_DOWNLOAD_SUBDIR/$fileName")
                }
            }
            val id = dm.enqueue(request)
            AppUpdatePreferences.saveActiveDownload(context, id, cleanVersion)
            id
        }.getOrNull()
    }

    fun queryState(
        context: Context,
        downloadId: Long,
        remoteVersion: String
    ): ApkDownloadState {
        if (downloadId <= 0L) return ApkDownloadState.Idle
        val cleanVersion = SemanticVersion.stripPrefix(remoteVersion)
        val savedVersion = AppUpdatePreferences.getActiveDownloadVersion(context)
        if (!savedVersion.isNullOrBlank() && savedVersion != cleanVersion) {
            return ApkDownloadState.Idle
        }
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            ?: return ApkDownloadState.Failed("خدمة التحميل غير متوفرة على هذا الجهاز.")
        val query = DownloadManager.Query().setFilterById(downloadId)
        val fileName = apkFileNameFor(cleanVersion)

        return runCatching {
            dm.query(query)?.use { cursor ->
                if (!cursor.moveToFirst()) {
                    return@runCatching ApkDownloadState.Failed("لم يتم العثور على مهمة التحميل.")
                }
                val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                val soFarIdx = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                val totalIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                val status = if (statusIdx >= 0) cursor.getInt(statusIdx) else DownloadManager.STATUS_PENDING
                val soFar = if (soFarIdx >= 0) cursor.getLong(soFarIdx).coerceAtLeast(0L) else 0L
                val total = if (totalIdx >= 0) cursor.getLong(totalIdx) else -1L
                val percent = if (total > 0L) ((soFar * 100L) / total).toInt().coerceIn(0, 100) else 0

                when (status) {
                    DownloadManager.STATUS_SUCCESSFUL -> {
                        if (hasValidDownloadedFile(context, downloadId, cleanVersion)) {
                            ApkDownloadState.Completed(
                                downloadId = downloadId,
                                version = cleanVersion,
                                fileName = fileName
                            )
                        } else {
                            ApkDownloadState.Failed("الملف الذي تم تحميله غير متاح أو قديم. يرجى إعادة التحميل.")
                        }
                    }
                    DownloadManager.STATUS_FAILED -> {
                        ApkDownloadState.Failed("فشل تحميل التحديث. يمكنك تحميله من صفحة GitHub.")
                    }
                    else -> {
                        ApkDownloadState.Downloading(
                            downloadId = downloadId,
                            progressPercent = percent,
                            downloadedBytes = soFar,
                            totalBytes = total
                        )
                    }
                }
            } ?: ApkDownloadState.Failed("تعذر قراءة حالة التحميل.")
        }.getOrElse {
            ApkDownloadState.Failed("تعذر قراءة حالة التحميل.")
        }
    }

    /**
     * Launches the standard Android APK installer for a completed download.
     * Strictly verifies the file matches [fileName] (version-tagged) so a stale APK is never reused.
     * Falls back cleanly to FileProvider URI, unknown-sources settings, or the browser release URL.
     */
    fun launchApkInstaller(
        context: Context,
        downloadId: Long,
        fileName: String,
        fallbackReleaseUrl: String
    ): Boolean {
        val versionFromFile = fileName.removePrefix("Daraja-").removeSuffix(".apk")
        val verifiedFile = resolveExistingVersionFile(context, fileName)
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        val dmUriMatches = runCatching {
            val query = DownloadManager.Query().setFilterById(downloadId)
            val matches = dm?.query(query)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use false
                val uriIdx = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                val localUri = if (uriIdx >= 0) cursor.getString(uriIdx).orEmpty() else ""
                localUri.isBlank() || localUri.contains(fileName, ignoreCase = true)
            } ?: false
            if (matches) dm?.getUriForDownloadedFile(downloadId) else null
        }.getOrNull()

        val apkUri: Uri? = when {
            verifiedFile != null -> runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", verifiedFile)
            }.getOrNull() ?: dmUriMatches
            dmUriMatches != null -> dmUriMatches
            else -> null
        }

        if (apkUri == null) {
            cleanupStaleApks(context, keepVersionTag = versionFromFile, deleteMatchingTarget = true)
            GitHubUpdateChecker.openExternalUrl(context, fallbackReleaseUrl)
            return false
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            runCatching {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(permIntent)
            }.onFailure {
                GitHubUpdateChecker.openExternalUrl(context, fallbackReleaseUrl)
            }
            return false
        }

        return runCatching {
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, APK_MIME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
            true
        }.getOrElse {
            GitHubUpdateChecker.openExternalUrl(context, fallbackReleaseUrl)
            false
        }
    }
}
