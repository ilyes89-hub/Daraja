package com.example.updates

import android.Manifest
import android.app.AlarmManager
import android.app.DownloadManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import java.io.File

/**
 * Lightweight SharedPreferences store for update notifications and download tracking.
 */
object AppUpdatePreferences {
    private const val PREFS_NAME = "daraja_app_updates"
    private const val KEY_LAST_NOTIFIED_VERSION = "last_notified_version"
    private const val KEY_LAST_DOWNLOAD_ID = "last_apk_download_id"
    private const val KEY_LAST_DOWNLOAD_VERSION = "last_apk_download_version"

    fun getLastNotifiedVersion(context: Context): String? =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_NOTIFIED_VERSION, null)

    fun setLastNotifiedVersion(context: Context, version: String) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_NOTIFIED_VERSION, SemanticVersion.stripPrefix(version))
            .apply()
    }

    fun saveActiveDownload(context: Context, downloadId: Long, version: String) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_DOWNLOAD_ID, downloadId)
            .putString(KEY_LAST_DOWNLOAD_VERSION, SemanticVersion.stripPrefix(version))
            .apply()
    }

    fun getActiveDownloadId(context: Context): Long =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_DOWNLOAD_ID, -1L)

    fun getActiveDownloadVersion(context: Context): String? =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_DOWNLOAD_VERSION, null)
}

/**
 * Schedules a lightweight GitHub Releases update check every 12 hours via AlarmManager
 * + BroadcastReceiver (using goAsync() and rescheduled on BOOT_COMPLETED).
 */
object AppUpdateCheckScheduler {
    const val EXTRA_OPEN_UPDATES = "extra_open_updates"
    const val ACTION_CHECK_APP_UPDATE = "com.example.daraja.ACTION_CHECK_APP_UPDATE"
    const val CHECK_INTERVAL_MS: Long = 12L * 60L * 60L * 1000L // 12 hours
    internal const val RECEIVER_TIMEOUT_MS: Long = 20_000L
    private const val ALARM_REQUEST_CODE = 7200
    private const val NOTIFICATION_ID = 7201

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
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    private fun isNetworkConnected(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    internal suspend fun runBackgroundCheck(context: Context) {
        val appContext = context.applicationContext
        if (!isNetworkConnected(appContext)) return

        val currentVersion = AppVersionInfo.get(appContext).versionName
        val result = GitHubUpdateChecker.checkForUpdates(currentVersion)
        if (result is UpdateCheckResult.UpdateAvailable) {
            val remoteVersion = SemanticVersion.stripPrefix(result.release.cleanVersion)
            val lastNotified = AppUpdatePreferences.getLastNotifiedVersion(appContext)
            val shouldNotify = lastNotified.isNullOrBlank() ||
                SemanticVersion.compare(remoteVersion, lastNotified) > 0
            if (shouldNotify) {
                AppUpdatePreferences.setLastNotifiedVersion(appContext, remoteVersion)
                showUpdateNotification(appContext, remoteVersion)
            }
        }
    }

    private fun showUpdateNotification(context: Context, remoteVersion: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val channelId = NotificationSoundManager.ensureActiveChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_UPDATES, true)
        }
        val contentPi = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "تحديث جديد لتطبيق درجة: v$remoteVersion"
        val body = "اضغط لفتح التحديثات وتحميل أحدث الميزات والتحسينات مباشرة."

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_daraja)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        runCatching { manager.notify(NOTIFICATION_ID, notification) }
    }
}

class AppUpdateCheckReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != null && intent.action != AppUpdateCheckScheduler.ACTION_CHECK_APP_UPDATE) {
            return
        }
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(AppUpdateCheckScheduler.RECEIVER_TIMEOUT_MS) {
                    AppUpdateCheckScheduler.runBackgroundCheck(appContext)
                }
            } catch (_: Throwable) {
                // Never crash background receiver
            } finally {
                runCatching { AppUpdateCheckScheduler.scheduleNext(appContext) }
                runCatching { pendingResult.finish() }
            }
        }
    }
}

class AppUpdateBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val supported = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        if (!supported) return
        runCatching { AppUpdateCheckScheduler.scheduleNext(context.applicationContext) }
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

    fun enqueueDownload(
        context: Context,
        apkUrl: String,
        remoteVersion: String
    ): Long? {
        val safeUrl = apkUrl.trim()
        if (!safeUrl.startsWith("https://")) return null
        val cleanVersion = SemanticVersion.stripPrefix(remoteVersion)
        val fileName = "Daraja-v$cleanVersion.apk"
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return null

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
                    setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, "Daraja/$fileName")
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
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            ?: return ApkDownloadState.Failed("خدمة التحميل غير متوفرة على هذا الجهاز.")
        val query = DownloadManager.Query().setFilterById(downloadId)
        val cleanVersion = SemanticVersion.stripPrefix(remoteVersion)
        val fileName = "Daraja-v$cleanVersion.apk"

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
                        ApkDownloadState.Completed(
                            downloadId = downloadId,
                            version = cleanVersion,
                            fileName = fileName
                        )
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
     * Falls back cleanly to FileProvider URI, unknown-sources settings, or the browser release URL.
     */
    fun launchApkInstaller(
        context: Context,
        downloadId: Long,
        fileName: String,
        fallbackReleaseUrl: String
    ): Boolean {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        val dmUri = runCatching { dm?.getUriForDownloadedFile(downloadId) }.getOrNull()

        val apkUri: Uri? = dmUri ?: run {
            val publicFile = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                fileName
            )
            val appExtFile = File(
                context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
                "Daraja/$fileName"
            )
            val candidate = when {
                appExtFile.exists() -> appExtFile
                publicFile.exists() -> publicFile
                else -> null
            }
            candidate?.let {
                runCatching {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it)
                }.getOrNull()
            }
        }

        if (apkUri == null) {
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
