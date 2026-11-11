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

    private fun createChannelIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Daraja Official Grade Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifies when a newly published or updated grade is verified on PROGRES"
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun dispatchNotifications(
        diffs: List<GradeDiffNotification>,
        langCode: String
    ) {
        if (diffs.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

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

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build()

            manager.notify(BASE_NOTIFICATION_ID + index, notification)
        }
    }

    companion object {
        private const val CHANNEL_ID = "daraja_progres_grades_channel"
        private const val BASE_NOTIFICATION_ID = 4200
    }
}
