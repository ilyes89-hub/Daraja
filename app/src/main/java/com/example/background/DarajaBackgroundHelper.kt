package com.example.background

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.i18n.AppLanguage
import com.example.meals.MealAutoBookConfig
import com.example.meals.MealAutoBookDiagnostics
import com.example.meals.MealAutoBookScheduler
import com.example.notifications.HourlySyncScheduler
import com.example.notifications.NotificationSoundManager
import com.example.notifications.PeriodicGradeCheckScheduler
import com.example.security.EncryptedAcademicCache
import com.example.timetable.ClassReminderScheduler
import com.example.updates.AppUpdateCheckScheduler
import com.example.widgets.DarajaWidgetSnapshotStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class DarajaOemBrand(
    val labelAr: String,
    val labelFr: String,
    val labelEn: String
) {
    XIAOMI("Xiaomi / Redmi / POCO", "Xiaomi / Redmi / POCO", "Xiaomi / Redmi / POCO"),
    SAMSUNG("Samsung One UI", "Samsung One UI", "Samsung One UI"),
    OPPO_REALME("OPPO / Realme", "OPPO / Realme", "OPPO / Realme"),
    HUAWEI_HONOR("Huawei / Honor", "Huawei / Honor", "Huawei / Honor"),
    VIVO("Vivo", "Vivo", "Vivo"),
    TECNO_INFINIX("Tecno / Infinix", "Tecno / Infinix", "Tecno / Infinix"),
    GENERIC("Android", "Android", "Android");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.FRENCH -> labelFr
        AppLanguage.ENGLISH -> labelEn
    }
}

data class BackgroundRunSnapshot(
    val timestampMs: Long = 0L,
    val source: String = "",
    val status: String = "",
    val isError: Boolean = false
)

/**
 * Cross-OEM background reliability helper for Android 8–16+.
 * - Detects manufacturer (`XIAOMI`, `SAMSUNG`, `OPPO_REALME`, `HUAWEI_HONOR`, `VIVO`, `TECNO_INFINIX`, `GENERIC`).
 * - Provides safe `try/catch`-wrapped launchers for Battery Optimization, OEM Autostart, Exact Alarms,
 *   Notifications, and App Details settings (never crashes on restricted ROMs).
 * - Persists ONLY non-sensitive last background/auto-booking run timestamp + status in `daraja_app_prefs`.
 * - Provides a real 5-second `AlarmManager` test alert for end-to-end delivery verification.
 */
object DarajaBackgroundHelper {
    const val PREFS_NAME = "daraja_app_prefs"
    private const val KEY_LAST_BG_RUN_MS = "last_bg_run_ms"
    private const val KEY_LAST_BG_RUN_SOURCE = "last_bg_run_source"
    private const val KEY_LAST_BG_RUN_STATUS = "last_bg_run_status"
    private const val KEY_LAST_BG_RUN_IS_ERROR = "last_bg_run_is_error"

    private const val KEY_LAST_AUTOBOOK_MS = "last_autobook_run_ms"
    private const val KEY_LAST_AUTOBOOK_STATUS = "last_autobook_run_status"
    private const val KEY_LAST_AUTOBOOK_IS_ERROR = "last_autobook_run_is_error"

    const val ACTION_TEST_BACKGROUND_ALERT = "com.example.daraja.ACTION_TEST_BACKGROUND_ALERT"
    private const val TEST_ALERT_REQUEST_CODE = 9401
    private const val TEST_ALERT_NOTIFICATION_ID = 9402
    const val TEST_ALERT_DELAY_MS = 5_000L

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun detectOemBrand(): DarajaOemBrand {
        val raw = "${Build.MANUFACTURER.orEmpty()} ${Build.BRAND.orEmpty()}".lowercase(Locale.US)
        return when {
            raw.contains("xiaomi") || raw.contains("redmi") || raw.contains("poco") || raw.contains("blackshark") ->
                DarajaOemBrand.XIAOMI
            raw.contains("samsung") ->
                DarajaOemBrand.SAMSUNG
            raw.contains("oppo") || raw.contains("realme") || raw.contains("oneplus") ->
                DarajaOemBrand.OPPO_REALME
            raw.contains("huawei") || raw.contains("honor") ->
                DarajaOemBrand.HUAWEI_HONOR
            raw.contains("vivo") || raw.contains("iqoo") ->
                DarajaOemBrand.VIVO
            raw.contains("tecno") || raw.contains("infinix") || raw.contains("itel") ->
                DarajaOemBrand.TECNO_INFINIX
            else -> DarajaOemBrand.GENERIC
        }
    }

    /**
     * Checks both runtime `POST_NOTIFICATIONS` (Android 13+) and OS-level notification toggle (Android 8–16+).
     */
    fun isNotificationsEnabled(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val osEnabled = runCatching {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }.getOrDefault(true)
        return runtimeGranted && osEnabled
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                am?.canScheduleExactAlarms() ?: true
            }.getOrDefault(true)
        } else {
            true
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        return runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
        }.getOrDefault(true)
    }

    /** Safe Doze-friendly alarm helper with fallback when exact alarms are denied or OEM limits are hit. */
    fun scheduleExactOrFallback(
        alarmManager: AlarmManager,
        triggerAtMs: Long,
        pendingIntent: PendingIntent
    ): String {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
        } else {
            true
        }
        if (canExact) {
            val exactResult = runCatching {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
            }
            if (exactResult.isSuccess) return "exact"
        }
        val allowWhileIdle = runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
        }
        if (allowWhileIdle.isSuccess) return "inexact_idle"
        runCatching { alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent) }
        return "fallback_set"
    }

    fun openIgnoreBatteryOptimizations(context: Context): Boolean {
        val pkg = context.packageName
        val direct = runCatching {
            context.startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:$pkg")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        }.getOrDefault(false)
        if (direct) return true

        val listIntent = runCatching {
            context.startActivity(
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        }.getOrDefault(false)
        if (listIntent) return true

        return openAppDetailsSettings(context)
    }

    fun openExactAlarmSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val opened = runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
                true
            }.getOrDefault(false)
            if (opened) return true
        }
        return openAppDetailsSettings(context)
    }

    fun openNotificationSettings(context: Context): Boolean {
        val opened = runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        }.getOrDefault(false)
        if (opened) return true
        return openAppDetailsSettings(context)
    }

    fun openAppDetailsSettings(context: Context): Boolean {
        return runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        }.getOrDefault(false)
    }

    /**
     * Launches OEM-specific Autostart / Background Activity Management screens safely,
     * falling back automatically to Android App Info when the ROM blocks or lacks the activity.
     */
    fun openOemAutostartSettings(context: Context): Boolean {
        val brand = detectOemBrand()
        val candidates = oemAutostartIntents(brand)
        for (component in candidates) {
            val launched = runCatching {
                val intent = Intent().apply {
                    this.component = component
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    putExtra("package_name", context.packageName)
                    putExtra("packageName", context.packageName)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return openAppDetailsSettings(context)
    }

    /**
     * True ONLY on OEMs with a dedicated Autostart/Background-Launch screen
     * (`XIAOMI`, `OPPO_REALME`, `HUAWEI_HONOR`, `VIVO`, `TECNO_INFINIX`) when at least
     * one candidate activity resolves via `PackageManager`.
     */
    fun hasResolvableOemAutostartScreen(context: Context): Boolean {
        val brand = detectOemBrand()
        if (brand == DarajaOemBrand.GENERIC || brand == DarajaOemBrand.SAMSUNG) {
            return false
        }
        val pm = context.packageManager ?: return false
        return oemAutostartIntents(brand).any { component ->
            runCatching {
                val intent = Intent().apply { this.component = component }
                pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) != null
            }.getOrDefault(false)
        }
    }

    /**
     * Launches the exact OEM Autostart activity directly (without falling back to generic App Info).
     * Returns true if an OEM activity was opened.
     */
    fun openOemAutostartDirect(context: Context): Boolean {
        val brand = detectOemBrand()
        if (brand == DarajaOemBrand.GENERIC || brand == DarajaOemBrand.SAMSUNG) {
            return false
        }
        for (component in oemAutostartIntents(brand)) {
            val launched = runCatching {
                val intent = Intent().apply {
                    this.component = component
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    putExtra("package_name", context.packageName)
                    putExtra("packageName", context.packageName)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return false
    }

    /** Concise 1-line localized hint naming the exact switch to enable on the detected OEM screen. */
    fun oemAutostartShortHint(brand: DarajaOemBrand, lang: AppLanguage): String = when (brand) {
        DarajaOemBrand.XIAOMI -> when (lang) {
            AppLanguage.ARABIC -> "فعّل مفتاح «التشغيل التلقائي / Autostart» بجانب تطبيق درجة."
            AppLanguage.FRENCH -> "Activez l'interrupteur « Démarrage automatique » pour Daraja."
            AppLanguage.ENGLISH -> "Turn on the \"Autostart\" switch next to Daraja."
        }
        DarajaOemBrand.OPPO_REALME -> when (lang) {
            AppLanguage.ARABIC -> "فعّل مفتاح «التشغيل التلقائي / Auto-launch» لتطبيق درجة."
            AppLanguage.FRENCH -> "Activez « Lancement automatique » pour Daraja."
            AppLanguage.ENGLISH -> "Turn on \"Auto-launch\" next to Daraja."
        }
        DarajaOemBrand.HUAWEI_HONOR -> when (lang) {
            AppLanguage.ARABIC -> "بدّل إلى «إدارة يدوياً» وفعّل «التشغيل التلقائي» والعمل بالخلفية."
            AppLanguage.FRENCH -> "Passez en « Gestion manuelle » et activez le lancement automatique."
            AppLanguage.ENGLISH -> "Switch to \"Manage manually\" and enable Auto-launch."
        }
        DarajaOemBrand.VIVO -> when (lang) {
            AppLanguage.ARABIC -> "فعّل مفتاح «التشغيل التلقائي / Autostart» لتطبيق درجة."
            AppLanguage.FRENCH -> "Activez l'interrupteur « Démarrage auto » pour Daraja."
            AppLanguage.ENGLISH -> "Turn on the \"Autostart\" switch for Daraja."
        }
        DarajaOemBrand.TECNO_INFINIX -> when (lang) {
            AppLanguage.ARABIC -> "فعّل «التشغيل التلقائي / Auto-start» لتطبيق درجة في Phone Master."
            AppLanguage.FRENCH -> "Activez « Auto-start » pour Daraja dans Phone Master."
            AppLanguage.ENGLISH -> "Turn on \"Auto-start\" for Daraja in Phone Master."
        }
        DarajaOemBrand.SAMSUNG, DarajaOemBrand.GENERIC -> when (lang) {
            AppLanguage.ARABIC -> "اسمح للتطبيق بالعمل في الخلفية من صفحة التطبيق."
            AppLanguage.FRENCH -> "Autorisez l'exécution en arrière-plan pour Daraja."
            AppLanguage.ENGLISH -> "Allow background running for Daraja."
        }
    }

    private fun oemAutostartIntents(brand: DarajaOemBrand): List<ComponentName> = when (brand) {
        DarajaOemBrand.XIAOMI -> listOf(
            ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
            ComponentName("com.miui.securitycenter", "com.miui.powercenter.PowerSettings")
        )
        DarajaOemBrand.SAMSUNG -> listOf(
            ComponentName("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity"),
            ComponentName("com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity"),
            ComponentName("com.samsung.android.sm", "com.samsung.android.sm.ui.battery.BatteryActivity")
        )
        DarajaOemBrand.OPPO_REALME -> listOf(
            ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
            ComponentName("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
            ComponentName("com.oplus.battery", "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity"),
            ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity")
        )
        DarajaOemBrand.HUAWEI_HONOR -> listOf(
            ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"),
            ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity")
        )
        DarajaOemBrand.VIVO -> listOf(
            ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
            ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"),
            ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager")
        )
        DarajaOemBrand.TECNO_INFINIX -> listOf(
            ComponentName("com.transsion.phonemanager", "com.itel.autobootmanager.activity.AutoBootMgrActivity"),
            ComponentName("com.transsion.phonemaster", "com.transsion.phonemaster.main.activity.AutoStartActivity"),
            ComponentName("com.transsion.powermanager", "com.transsion.powermanager.view.activity.AutoStartActivity")
        )
        DarajaOemBrand.GENERIC -> emptyList()
    }

    /** Concise 2-line localized tip tailored to the detected device manufacturer. */
    fun oemBackgroundTip(brand: DarajaOemBrand, lang: AppLanguage): String = when (brand) {
        DarajaOemBrand.XIAOMI -> when (lang) {
            AppLanguage.ARABIC -> "على هواتف Xiaomi/Redmi/POCO: فعّل «التشغيل التلقائي» (Autostart).\nواختر «لا قيود» (No restrictions) من إعدادات البطارية."
            AppLanguage.FRENCH -> "Sur Xiaomi/Redmi/POCO : activez « Démarrage automatique ».\nPuis réglez la batterie sur « Aucune restriction »."
            AppLanguage.ENGLISH -> "On Xiaomi/Redmi/POCO: enable Autostart in Security.\nSet Battery Saver to \"No restrictions\" for Daraja."
        }
        DarajaOemBrand.SAMSUNG -> when (lang) {
            AppLanguage.ARABIC -> "على هواتف Samsung: اختر «غير مقيد» (Unrestricted) للبطارية.\nوأضف «درجة» إلى قائمة التطبيقات غير النائمة أبداً."
            AppLanguage.FRENCH -> "Sur Samsung : réglez la batterie sur « Non restreinte ».\nAjoutez Daraja aux applications jamais mises en veille."
            AppLanguage.ENGLISH -> "On Samsung: set Battery to \"Unrestricted\".\nAdd Daraja to \"Never sleeping apps\" in Device Care."
        }
        DarajaOemBrand.OPPO_REALME -> when (lang) {
            AppLanguage.ARABIC -> "على OPPO/Realme: فعّل «السماح بالنشاط في الخلفية» والتشغيل التلقائي.\nلتفادي إيقاف التنبيهات والحجز التلقائي ليلاً."
            AppLanguage.FRENCH -> "Sur OPPO/Realme : autorisez le démarrage auto et l'arrière-plan.\nCela évite l'arrêt des alertes et réservations automatiques."
            AppLanguage.ENGLISH -> "On OPPO/Realme: allow Auto-launch and background activity.\nPrevents ColorOS from killing alerts and auto-booking."
        }
        DarajaOemBrand.HUAWEI_HONOR -> when (lang) {
            AppLanguage.ARABIC -> "على Huawei/Honor: بدّل إدارة التشغيل إلى «يدوي».\nوفعّل التشغيل التلقائي والعمل في الخلفية."
            AppLanguage.FRENCH -> "Sur Huawei/Honor : passez le lancement d'appli en mode « Manuel ».\nActivez le lancement auto et l'exécution en arrière-plan."
            AppLanguage.ENGLISH -> "On Huawei/Honor: switch App launch to \"Manage manually\".\nEnable Auto-launch and Run in background."
        }
        DarajaOemBrand.VIVO -> when (lang) {
            AppLanguage.ARABIC -> "على Vivo: فعّل «التشغيل التلقائي» واستخدام البطارية المرتفع في الخلفية.\nلضمان وصول الإشعارات وتنفيذ الحجز في وقته."
            AppLanguage.FRENCH -> "Sur Vivo : activez le démarrage auto et l'arrière-plan haute conso.\nPour recevoir les alertes et réservations à l'heure."
            AppLanguage.ENGLISH -> "On Vivo: allow Autostart and high background battery usage.\nEnsures alerts and auto-booking fire on schedule."
        }
        DarajaOemBrand.TECNO_INFINIX -> when (lang) {
            AppLanguage.ARABIC -> "على Tecno/Infinix: فعّل «إدارة التشغيل التلقائي» للتطبيق.\nوأوقف توفير الطاقة المفرط في Phone Master."
            AppLanguage.FRENCH -> "Sur Tecno/Infinix : activez le démarrage auto pour Daraja.\nDésactivez l'optimisation agressive dans Phone Master."
            AppLanguage.ENGLISH -> "On Tecno/Infinix: enable Auto-start for Daraja.\nDisable aggressive battery killing in Phone Master."
        }
        DarajaOemBrand.GENERIC -> when (lang) {
            AppLanguage.ARABIC -> "لضمان وصول الإشعارات والحجز في موعده، اسمح بالتنبيهات الدقيقة.\nواستثنِ التطبيق من تحسينات البطارية عند إغلاقه."
            AppLanguage.FRENCH -> "Autorisez les alarmes exactes pour des rappels ponctuels.\nExcluez Daraja de l'optimisation batterie en arrière-plan."
            AppLanguage.ENGLISH -> "Allow exact alarms for on-time reminders and auto-booking.\nKeep Daraja unrestricted from background battery limits."
        }
    }

    /** Records a non-sensitive background run snapshot in `daraja_app_prefs`. */
    fun recordLastBackgroundRun(
        context: Context,
        source: String,
        status: String,
        isError: Boolean = false,
        timestampMs: Long = System.currentTimeMillis()
    ) {
        runCatching {
            prefs(context).edit()
                .putLong(KEY_LAST_BG_RUN_MS, timestampMs)
                .putString(KEY_LAST_BG_RUN_SOURCE, source.take(40))
                .putString(KEY_LAST_BG_RUN_STATUS, status.take(80))
                .putBoolean(KEY_LAST_BG_RUN_IS_ERROR, isError)
                .apply()
        }
    }

    /** Records a non-sensitive auto-booking run snapshot in `daraja_app_prefs`. */
    fun recordLastAutoBookingRun(
        context: Context,
        status: String,
        isError: Boolean = false,
        timestampMs: Long = System.currentTimeMillis()
    ) {
        runCatching {
            prefs(context).edit()
                .putLong(KEY_LAST_AUTOBOOK_MS, timestampMs)
                .putString(KEY_LAST_AUTOBOOK_STATUS, status.take(80))
                .putBoolean(KEY_LAST_AUTOBOOK_IS_ERROR, isError)
                .apply()
        }
        recordLastBackgroundRun(context, source = "autobook", status = status, isError = isError, timestampMs = timestampMs)
    }

    fun getLastBackgroundRun(context: Context): BackgroundRunSnapshot = runCatching {
        val p = prefs(context)
        BackgroundRunSnapshot(
            timestampMs = p.getLong(KEY_LAST_BG_RUN_MS, 0L),
            source = p.getString(KEY_LAST_BG_RUN_SOURCE, "").orEmpty(),
            status = p.getString(KEY_LAST_BG_RUN_STATUS, "").orEmpty(),
            isError = p.getBoolean(KEY_LAST_BG_RUN_IS_ERROR, false)
        )
    }.getOrDefault(BackgroundRunSnapshot())

    fun getLastAutoBookingRun(context: Context): BackgroundRunSnapshot = runCatching {
        val p = prefs(context)
        val ms = p.getLong(KEY_LAST_AUTOBOOK_MS, 0L)
        if (ms > 0L) {
            return@runCatching BackgroundRunSnapshot(
                timestampMs = ms,
                source = "autobook",
                status = p.getString(KEY_LAST_AUTOBOOK_STATUS, "").orEmpty(),
                isError = p.getBoolean(KEY_LAST_AUTOBOOK_IS_ERROR, false)
            )
        }
        // Fallback to existing non-secret diagnostics store if auto-book ran before upgrade
        val diag = MealAutoBookDiagnostics.read(context)
        if (diag.lastFireTimeMs > 0L) {
            BackgroundRunSnapshot(
                timestampMs = diag.lastFireTimeMs,
                source = "autobook",
                status = diag.lastTokenStatus.ifBlank { diag.lastResultText }.take(80),
                isError = diag.lastIsError
            )
        } else {
            BackgroundRunSnapshot()
        }
    }.getOrDefault(BackgroundRunSnapshot())

    /** Clears non-sensitive run timestamps/statuses on explicit manual logout. */
    fun clearOnLogout(context: Context) {
        runCatching {
            prefs(context).edit()
                .remove(KEY_LAST_BG_RUN_MS)
                .remove(KEY_LAST_BG_RUN_SOURCE)
                .remove(KEY_LAST_BG_RUN_STATUS)
                .remove(KEY_LAST_BG_RUN_IS_ERROR)
                .remove(KEY_LAST_AUTOBOOK_MS)
                .remove(KEY_LAST_AUTOBOOK_STATUS)
                .remove(KEY_LAST_AUTOBOOK_IS_ERROR)
                .apply()
        }
    }

    fun formatRunTime(timestampMs: Long, lang: AppLanguage): String {
        if (timestampMs <= 0L) {
            return when (lang) {
                AppLanguage.ARABIC -> "لم يعمل بعد"
                AppLanguage.FRENCH -> "Pas encore"
                AppLanguage.ENGLISH -> "Not yet"
            }
        }
        val diffMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
        val mins = diffMs / 60_000L
        return when {
            mins < 1L -> when (lang) {
                AppLanguage.ARABIC -> "الآن"
                AppLanguage.FRENCH -> "À l'instant"
                AppLanguage.ENGLISH -> "Just now"
            }
            mins < 60L -> when (lang) {
                AppLanguage.ARABIC -> "منذ $mins د"
                AppLanguage.FRENCH -> "il y a $mins min"
                AppLanguage.ENGLISH -> "${mins}m ago"
            }
            mins < 24L * 60L -> {
                val hrs = mins / 60L
                when (lang) {
                    AppLanguage.ARABIC -> "منذ $hrs س"
                    AppLanguage.FRENCH -> "il y a $hrs h"
                    AppLanguage.ENGLISH -> "${hrs}h ago"
                }
            }
            else -> {
                runCatching {
                    SimpleDateFormat("dd/MM HH:mm", Locale.US).format(Date(timestampMs))
                }.getOrDefault("—")
            }
        }
    }

    /**
     * Schedules a real 5-second background notification via `AlarmManager`
     * (using exact alarm when allowed, otherwise safe `setAndAllowWhileIdle`).
     * Returns the scheduling mode (`"exact"`, `"inexact_idle"`, or `"fallback_set"`), or null on failure.
     */
    fun scheduleTestBackgroundAlert(context: Context): String? {
        val appContext = context.applicationContext
        NotificationSoundManager.ensureAllChannels(appContext)
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null
        val intent = Intent(appContext, TestBackgroundAlertReceiver::class.java).apply {
            action = ACTION_TEST_BACKGROUND_ALERT
        }
        val pi = PendingIntent.getBroadcast(
            appContext,
            TEST_ALERT_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = System.currentTimeMillis() + TEST_ALERT_DELAY_MS
        return runCatching {
            scheduleExactOrFallback(alarmManager, triggerAt, pi)
        }.getOrNull()
    }

    /**
     * Safely re-schedules ALL active Daraja background alarms, pending retries,
     * notification channels, and home-screen widget updates after boot, update,
     * time/date/timezone change, or exact-alarm permission change.
     */
    fun rescheduleAllActiveBackgroundWork(context: Context) {
        val appContext = context.applicationContext
        runCatching { NotificationSoundManager.ensureAllChannels(appContext) }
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
        runCatching { ClassReminderScheduler.scheduleAll(appContext) }
        runCatching { PeriodicGradeCheckScheduler.scheduleNext(appContext) }
        runCatching { HourlySyncScheduler.scheduleNext(appContext) }
        runCatching { AppUpdateCheckScheduler.scheduleNext(appContext) }
        runCatching { DarajaWidgetSnapshotStore.broadcastRefreshAll(appContext) }
    }

    internal fun showTestBackgroundNotification(context: Context): Boolean {
        val appContext = context.applicationContext
        if (!isNotificationsEnabled(appContext)) {
            recordLastBackgroundRun(appContext, source = "test_alert", status = "blocked_perm", isError = true)
            return false
        }
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        val sound = runCatching { NotificationSoundManager.getSelectedSound(appContext) }.getOrNull()
        val channelId = if (sound != null) {
            NotificationSoundManager.ensureActiveChannel(appContext, sound)
        } else {
            NotificationSoundManager.CHANNEL_UPDATES
        }
        val lang = runCatching { EncryptedAcademicCache(appContext).getLanguage() }.getOrDefault("ar")
        val title = when (lang) {
            "fr" -> "Alerte d'arrière-plan active ✓"
            "en" -> "Background alert works ✓"
            else -> "التنبيه في الخلفية يعمل بنجاح ✓"
        }
        val body = when (lang) {
            "fr" -> "Ce test AlarmManager (5 s) confirme que Daraja peut vous avertir même fermé."
            "en" -> "This 5s AlarmManager test confirms Daraja can notify you even when closed."
            else -> "اختبار AlarmManager (5 ثوانٍ) يؤكد أن درجة يمكنه تنبيهك حتى عند إغلاق التطبيق."
        }
        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            appContext,
            TEST_ALERT_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(appContext, channelId)
            .setSmallIcon(R.drawable.ic_stat_daraja)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
        if (sound != null) {
            builder.setSound(NotificationSoundManager.soundUriFor(appContext, sound))
        }
        val posted = runCatching {
            manager.notify(TEST_ALERT_NOTIFICATION_ID, builder.build())
            true
        }.getOrDefault(false)
        recordLastBackgroundRun(
            context = appContext,
            source = "test_alert",
            status = if (posted) "ok" else "notify_failed",
            isError = !posted
        )
        return posted
    }
}

class TestBackgroundAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != null && intent.action != DarajaBackgroundHelper.ACTION_TEST_BACKGROUND_ALERT) {
            return
        }
        val appContext = context.applicationContext
        val wakeLock = runCatching {
            val pm = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Daraja:TestBgAlert")?.apply {
                setReferenceCounted(false)
                acquire(10_000L)
            }
        }.getOrNull()
        try {
            DarajaBackgroundHelper.showTestBackgroundNotification(appContext)
        } catch (_: Throwable) {
            DarajaBackgroundHelper.recordLastBackgroundRun(appContext, "test_alert", "error", isError = true)
        } finally {
            runCatching {
                if (wakeLock?.isHeld == true) {
                    wakeLock.release()
                }
            }
        }
    }
}
