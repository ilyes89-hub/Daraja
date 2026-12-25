package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentResolver
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import com.example.R
import com.example.security.EncryptedAcademicCache

enum class DarajaNotificationSound(
    val key: String,
    val labelAr: String,
    val labelFr: String,
    val labelEn: String,
    val rawResId: Int?
) {
    ASCENDING(
        key = "daraja_ascending",
        labelAr = "درجة الصاعدة",
        labelFr = "Daraja Ascendante",
        labelEn = "Daraja Ascending",
        rawResId = R.raw.daraja_ascending
    ),
    PULSE(
        key = "daraja_pulse",
        labelAr = "نبضة هادئة",
        labelFr = "Impulsion douce",
        labelEn = "Gentle Pulse",
        rawResId = R.raw.daraja_pulse
    ),
    CRYSTAL(
        key = "daraja_crystal",
        labelAr = "رنين بلوري",
        labelFr = "Carillon cristal",
        labelEn = "Crystal Ping",
        rawResId = R.raw.daraja_crystal
    ),
    SYSTEM(
        key = "system_default",
        labelAr = "نغمة النظام الافتراضية",
        labelFr = "Son système par défaut",
        labelEn = "System Default",
        rawResId = null
    );

    companion object {
        fun fromKey(key: String?): DarajaNotificationSound =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: ASCENDING
    }
}

/**
 * Manages selectable custom Daraja notification sounds & distinct Android 8+ NotificationChannels.
 * Because Android NotificationChannel sounds are immutable after creation, each sound maps to its
 * own channel ID (`daraja_notify_<soundKey>`). Selecting a new sound cleans up obsolete channels.
 */
object NotificationSoundManager {
    const val CHANNEL_MEALS = "daraja_meals"
    const val CHANNEL_GRADES = "daraja_grades"
    const val CHANNEL_EXAMS = "daraja_exams"
    const val CHANNEL_UPDATES = "daraja_updates"

    private const val CHANNEL_PREFIX = "daraja_notify_"

    private val legacyChannelIds = listOf(
        "daraja_progres_grades_channel",
        "daraja_onou_autobook_channel"
    )

    @Volatile
    private var previewPlayer: MediaPlayer? = null

    fun channelIdFor(sound: DarajaNotificationSound): String = "$CHANNEL_PREFIX${sound.key}"

    fun getSelectedSound(context: Context, cache: EncryptedAcademicCache = EncryptedAcademicCache(context)): DarajaNotificationSound {
        return DarajaNotificationSound.fromKey(cache.getNotificationSoundKey())
    }

    fun soundUriFor(context: Context, sound: DarajaNotificationSound): Uri {
        val rawId = sound.rawResId ?: return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        return Uri.Builder()
            .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
            .authority(context.packageName)
            .appendPath(rawId.toString())
            .build()
    }

    /**
     * Ensures a dedicated HIGH-importance category channel exists (e.g. `daraja_meals`,
     * `daraja_grades`, `daraja_exams`, `daraja_updates`).
     */
    fun ensureChannel(
        context: Context,
        channelId: String,
        nameAr: String,
        descriptionAr: String,
        sound: DarajaNotificationSound = getSelectedSound(context)
    ): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return channelId
            if (manager.getNotificationChannel(channelId) == null) {
                val attrs = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .build()
                val channel = NotificationChannel(
                    channelId,
                    nameAr,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = descriptionAr
                    enableVibration(true)
                    setSound(soundUriFor(context, sound), attrs)
                }
                manager.createNotificationChannel(channel)
            }
        }
        return channelId
    }

    /**
     * Creates all four core Daraja HIGH-importance notification channels proactively.
     */
    fun ensureAllChannels(context: Context) {
        val sound = getSelectedSound(context)
        ensureChannel(
            context = context,
            channelId = CHANNEL_MEALS,
            nameAr = "حجز الوجبات التلقائي (ONOU)",
            descriptionAr = "نتائج وتنبيهات الحجز التلقائي للوجبات الجامعية",
            sound = sound
        )
        ensureChannel(
            context = context,
            channelId = CHANNEL_GRADES,
            nameAr = "النقاط والدرجات الجديدة",
            descriptionAr = "إشعارات نشر أو تحديث نقاط المواد من PROGRES",
            sound = sound
        )
        ensureChannel(
            context = context,
            channelId = CHANNEL_EXAMS,
            nameAr = "الامتحانات وجدول الاختبارات",
            descriptionAr = "تنبيهات نشر أو تحديث جدول الامتحانات",
            sound = sound
        )
        ensureChannel(
            context = context,
            channelId = CHANNEL_UPDATES,
            nameAr = "تحديثات تطبيق درجة",
            descriptionAr = "إشعارات توفر إصدارات وتحديثات جديدة لتطبيق درجة",
            sound = sound
        )
    }

    /**
     * Ensures the NotificationChannel for the currently selected sound exists and returns its ID.
     * Deletes obsolete Daraja notification channels so only the active sound channel remains.
     */
    fun ensureActiveChannel(
        context: Context,
        sound: DarajaNotificationSound = getSelectedSound(context),
        cleanupObsolete: Boolean = false
    ): String {
        val channelId = channelIdFor(sound)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return channelId

            if (cleanupObsolete) {
                DarajaNotificationSound.entries
                    .map { channelIdFor(it) }
                    .filter { it != channelId }
                    .forEach { oldId ->
                        runCatching { manager.deleteNotificationChannel(oldId) }
                    }
                legacyChannelIds.forEach { oldId ->
                    runCatching { manager.deleteNotificationChannel(oldId) }
                }
            }

            if (manager.getNotificationChannel(channelId) == null) {
                val attrs = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .build()
                val channel = NotificationChannel(
                    channelId,
                    "Daraja • ${sound.labelAr}",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Daraja grades, auto-booking meals, and class reminders (${sound.labelEn})"
                    enableVibration(true)
                    setSound(soundUriFor(context, sound), attrs)
                }
                manager.createNotificationChannel(channel)
            }
        }
        return channelId
    }

    /**
     * Plays a short preview of the chosen sound inside Settings.
     */
    fun playPreview(context: Context, sound: DarajaNotificationSound) {
        stopPreview()
        try {
            val rawId = sound.rawResId
            if (rawId == null) {
                val defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val ringtone = RingtoneManager.getRingtone(context.applicationContext, defaultUri)
                ringtone?.play()
                return
            }
            val player = MediaPlayer.create(context.applicationContext, rawId) ?: return
            previewPlayer = player
            player.setOnCompletionListener { mp ->
                runCatching { mp.release() }
                if (previewPlayer === mp) previewPlayer = null
            }
            player.setOnErrorListener { mp, _, _ ->
                runCatching { mp.release() }
                if (previewPlayer === mp) previewPlayer = null
                true
            }
            player.start()
        } catch (_: Exception) {
            stopPreview()
        }
    }

    fun stopPreview() {
        val current = previewPlayer
        previewPlayer = null
        if (current != null) {
            runCatching {
                if (current.isPlaying) current.stop()
                current.release()
            }
        }
    }
}
