package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R

/**
 * Dispatches local Android notifications when `GradeDiffEngine` detects that a published
 * grade or semester average differs from the last verified encrypted cache.
 * No remote push servers or third-party analytics are ever used.
 */
class PeriodicGradeNotificationDispatcher(private val context: Context) {

    init {
        createChannelIfNeeded()
    }

    private fun createChannelIfNeeded(): String {
        val sound = NotificationSoundManager.getSelectedSound(context)
        return NotificationSoundManager.ensureChannel(
            context = context,
            channelId = NotificationSoundManager.CHANNEL_GRADES,
            nameAr = "النقاط والدرجات الجديدة",
            descriptionAr = "إشعارات نشر أو تحديث نقاط المواد من PROGRES",
            sound = sound
        )
    }

    fun dispatchNotifications(
        diffs: List<GradeDiffNotification>,
        langCode: String
    ) {
        if (diffs.isEmpty()) return
        if (!com.example.background.DarajaBackgroundHelper.isNotificationsEnabled(context)) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val activeSound = NotificationSoundManager.getSelectedSound(context)
        val gradesChannelId = NotificationSoundManager.ensureChannel(
            context = context,
            channelId = NotificationSoundManager.CHANNEL_GRADES,
            nameAr = "النقاط والدرجات الجديدة",
            descriptionAr = "إشعارات نشر أو تحديث نقاط المواد من PROGRES",
            sound = activeSound
        )

        val openIntent = android.content.Intent(context, com.example.MainActivity::class.java).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP or
                android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        diffs.forEachIndexed { index, diff ->
            val subject = if (langCode == "ar") diff.subjectLabelAr else diff.subjectLabelFr
            val title = when (langCode) {
                "ar" -> "درجة جديدة منشورة على PROGRES"
                "fr" -> "Nouvelle note publiée sur PROGRES"
                else -> "New grade published on PROGRES"
            }
            val body = if (diff.previousRawValue == null) {
                "$subject: ${diff.newRawValue} / 20"
            } else {
                "$subject: ${diff.previousRawValue} → ${diff.newRawValue} / 20"
            }
            val notifId = BASE_NOTIFICATION_ID + index
            val contentPi = android.app.PendingIntent.getActivity(
                context,
                notifId,
                openIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, gradesChannelId)
                .setSmallIcon(R.drawable.ic_stat_daraja)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setSound(NotificationSoundManager.soundUriFor(context, activeSound))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(contentPi)
                .setAutoCancel(true)
                .build()

            runCatching { manager.notify(notifId, notification) }
        }
    }

    companion object {
        private const val BASE_NOTIFICATION_ID = 4200
    }
}
