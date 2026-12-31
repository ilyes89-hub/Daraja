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
import android.content.pm.PackageInfo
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
import java.io.FileOutputStream
import java.security.MessageDigest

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
    private const val KEY_LAST_DOWNLOAD_EXPECTED_SIZE = "last_apk_download_expected_size"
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

    fun saveActiveDownload(
        context: Context,
        downloadId: Long,
        version: String,
        expectedSizeBytes: Long? = null
    ) {
        prefs(context).edit()
            .putLong(KEY_LAST_DOWNLOAD_ID, downloadId)
            .putString(KEY_LAST_DOWNLOAD_VERSION, SemanticVersion.stripPrefix(version))
            .putLong(KEY_LAST_DOWNLOAD_EXPECTED_SIZE, expectedSizeBytes?.takeIf { it > 0L } ?: -1L)
            .apply()
    }

    fun getActiveDownloadId(context: Context): Long =
        prefs(context).getLong(KEY_LAST_DOWNLOAD_ID, -1L)

    fun getActiveDownloadVersion(context: Context): String? =
        prefs(context).getString(KEY_LAST_DOWNLOAD_VERSION, null)

    fun getActiveDownloadExpectedSize(context: Context): Long =
        prefs(context).getLong(KEY_LAST_DOWNLOAD_EXPECTED_SIZE, -1L)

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

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }

    @Suppress("DEPRECATION")
    private fun extractSigningCertDigests(pkgInfo: PackageInfo): Set<String> {
        val rawSigs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pkgInfo.signingInfo
            when {
                info == null -> pkgInfo.signatures
                info.hasMultipleSigners() -> info.apkContentsSigners
                else -> info.signingCertificateHistory
            }
        } else {
            pkgInfo.signatures
        } ?: return emptySet()
        return rawSigs.mapNotNull { sig ->
            runCatching { sha256Hex(sig.toByteArray()) }.getOrNull()
        }.toSet()
    }

    @Suppress("DEPRECATION")
    private fun getInstalledPackageInfoWithSigners(context: Context): PackageInfo? = runCatching {
        val pm = context.packageManager
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> pm.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> pm.getPackageInfo(
                context.packageName,
                PackageManager.GET_SIGNING_CERTIFICATES
            )
            else -> pm.getPackageInfo(
                context.packageName,
                PackageManager.GET_SIGNATURES
            )
        }
    }.getOrNull()

    @Suppress("DEPRECATION")
    private fun getArchivePackageInfoWithSigners(context: Context, apkPath: String): PackageInfo? = runCatching {
        val pm = context.packageManager
        val info = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> pm.getPackageArchiveInfo(
                apkPath,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> pm.getPackageArchiveInfo(
                apkPath,
                PackageManager.GET_SIGNING_CERTIFICATES
            )
            else -> pm.getPackageArchiveInfo(
                apkPath,
                PackageManager.GET_SIGNATURES
            )
        }
        info?.applicationInfo?.sourceDir = apkPath
        info?.applicationInfo?.publicSourceDir = apkPath
        info
    }.getOrNull()

    @Suppress("DEPRECATION")
    private fun extractVersionCode(pkgInfo: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkgInfo.longVersionCode
        else pkgInfo.versionCode.toLong()

    /**
     * Verifies a downloaded APK file before launching the Android package installer:
     * 1. Non-empty file matching [expectedSizeBytes] when known (> 0).
     * 2. Archive packageName equals this app's packageName.
     * 3. Archive longVersionCode >= installed versionCode.
     * 4. Archive signing certificate SHA-256 matches installed app's signing certificate.
     */
    internal fun verifyDownloadedApk(
        context: Context,
        apkFile: File,
        expectedSizeBytes: Long?
    ): Boolean {
        if (!apkFile.exists() || apkFile.length() <= 0L) return false
        if (expectedSizeBytes != null && expectedSizeBytes > 0L && apkFile.length() != expectedSizeBytes) {
            return false
        }
        val installedInfo = getInstalledPackageInfoWithSigners(context) ?: return false
        val archiveInfo = getArchivePackageInfoWithSigners(context, apkFile.absolutePath) ?: return false
        if (archiveInfo.packageName != context.packageName) return false
        if (extractVersionCode(archiveInfo) < extractVersionCode(installedInfo)) return false
        val installedCerts = extractSigningCertDigests(installedInfo)
        val archiveCerts = extractSigningCertDigests(archiveInfo)
        return installedCerts.isNotEmpty() && archiveCerts.isNotEmpty() && archiveCerts == installedCerts
    }

    private fun copyUriToTempVerifyFile(context: Context, uri: Uri, fileName: String): File? = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val target = File(dir, fileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output ->
                input.copyTo(output)
            }
        } ?: return null
        if (target.exists() && target.length() > 0L) target else null
    }.getOrNull()

    fun hasValidDownloadedFile(
        context: Context,
        downloadId: Long,
        versionTag: String,
        expectedSizeBytes: Long? = null
    ): Boolean {
        val fileName = apkFileNameFor(versionTag)
        val resolvedExpected = expectedSizeBytes?.takeIf { it > 0L }
            ?: AppUpdatePreferences.getActiveDownloadExpectedSize(context).takeIf { it > 0L }
        val existingFile = resolveExistingVersionFile(context, fileName)
        if (existingFile != null) {
            return resolvedExpected == null || existingFile.length() == resolvedExpected
        }
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        val dmUri = runCatching { dm?.getUriForDownloadedFile(downloadId) }.getOrNull() ?: return false
        val dmMatches = runCatching {
            val query = DownloadManager.Query().setFilterById(downloadId)
            dm?.query(query)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use false
                val uriIdx = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                val totalIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                val localUri = if (uriIdx >= 0) cursor.getString(uriIdx).orEmpty() else ""
                val totalBytes = if (totalIdx >= 0) cursor.getLong(totalIdx) else -1L
                val nameOk = localUri.isBlank() || localUri.contains(fileName, ignoreCase = true)
                val sizeOk = resolvedExpected == null || totalBytes <= 0L || totalBytes == resolvedExpected
                nameOk && sizeOk
            } ?: false
        }.getOrDefault(false)
        return dmMatches && dmUri != Uri.EMPTY
    }

    fun enqueueDownload(
        context: Context,
        apkUrl: String,
        remoteVersion: String,
        expectedSizeBytes: Long? = null
    ): Long? {
        val safeUrl = apkUrl.trim()
        if (!GitHubUpdateChecker.isTrustedApkDownloadUrl(safeUrl)) return null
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
            AppUpdatePreferences.saveActiveDownload(context, id, cleanVersion, expectedSizeBytes)
            id
        }.getOrNull()
    }

    fun queryState(
        context: Context,
        downloadId: Long,
        remoteVersion: String,
        expectedSizeBytes: Long? = null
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
                        if (hasValidDownloadedFile(context, downloadId, cleanVersion, expectedSizeBytes)) {
                            ApkDownloadState.Completed(
                                downloadId = downloadId,
                                version = cleanVersion,
                                fileName = fileName
                            )
                        } else {
                            ApkDownloadState.Failed("الملف الذي تم تحميله غير صالح أو غير مكتمل. يرجى إعادة التحميل.")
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
     * Verifies file size (when known), packageName, versionCode, and signing certificate
     * before launching the installer.
     */
    fun launchApkInstaller(
        context: Context,
        downloadId: Long,
        fileName: String,
        fallbackReleaseUrl: String,
        expectedSizeBytes: Long? = null
    ): Boolean {
        val versionFromFile = fileName.removePrefix("Daraja-").removeSuffix(".apk")
        val resolvedExpected = expectedSizeBytes?.takeIf { it > 0L }
            ?: AppUpdatePreferences.getActiveDownloadExpectedSize(context).takeIf { it > 0L }
        val existingFile = resolveExistingVersionFile(context, fileName)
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

        var tempCopiedFile: File? = null
        val fileToVerify = existingFile ?: dmUriMatches?.let { uri ->
            copyUriToTempVerifyFile(context, uri, fileName)?.also { tempCopiedFile = it }
        }

        if (fileToVerify == null || !verifyDownloadedApk(context, fileToVerify, resolvedExpected)) {
            runCatching { tempCopiedFile?.delete() }
            cleanupStaleApks(context, keepVersionTag = versionFromFile, deleteMatchingTarget = true)
            return false
        }

        val apkUri: Uri? = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", fileToVerify)
        }.getOrNull()

        if (apkUri == null) {
            runCatching { tempCopiedFile?.delete() }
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
