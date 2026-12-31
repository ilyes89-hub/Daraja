package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.core.app.ActivityCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.background.DarajaBackgroundHelper
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.R
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.updates.ApkDownloadState
import com.example.updates.AppUpdateCheckScheduler
import com.example.updates.AppUpdatePreferences
import com.example.updates.AppVersionInfo
import com.example.updates.DarajaApkDownloader
import com.example.updates.GitHubReleaseInfo
import com.example.updates.GitHubUpdateChecker
import com.example.updates.SemanticVersion
import com.example.updates.UpdateCheckResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Strictly sequential steps in Daraja's Permission Wizard.
 * Biometric opt-in is always presented separately and STRICTLY LAST after this wizard finishes.
 */
enum class DarajaPermissionStep {
    NOTIFICATIONS,
    BATTERY,
    EXACT_ALARMS,
    OEM_AUTOSTART
}

object DarajaPermissionHelper {
    private const val PREFS = "daraja_permission_onboarding"
    private const val KEY_DISMISSED = "bg_notif_prompt_dismissed_v1"
    private const val KEY_NOTIF_ASKED_ONCE = "notif_runtime_asked_once_v1"
    private const val KEY_OEM_AUTOSTART_CONFIRMED = "oem_autostart_confirmed_v1"

    fun hasNotificationBeenAskedOnce(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_NOTIF_ASKED_ONCE, false)

    fun markNotificationAskedOnce(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_NOTIF_ASKED_ONCE, true)
            .apply()
    }

    /**
     * True on Android 13+ when `POST_NOTIFICATIONS` is denied, has already been requested once,
     * and Android will no longer display the runtime rationale dialog (permanently denied).
     */
    fun isNotificationPermanentlyDenied(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        if (isNotificationGranted(context)) return false
        if (!hasNotificationBeenAskedOnce(context)) return false
        val activity = context as? Activity ?: return false
        return !ActivityCompat.shouldShowRequestPermissionRationale(
            activity,
            Manifest.permission.POST_NOTIFICATIONS
        )
    }

    fun isOemAutostartConfirmed(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_OEM_AUTOSTART_CONFIRMED, false)

    fun setOemAutostartConfirmed(context: Context, confirmed: Boolean = true) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_OEM_AUTOSTART_CONFIRMED, confirmed)
            .apply()
    }

    fun buildPendingSteps(
        context: Context,
        notificationsGranted: Boolean = isNotificationGranted(context),
        batteryUnrestricted: Boolean = isBatteryUnrestricted(context),
        exactAlarmAllowed: Boolean = isExactAlarmAllowed(context),
        oemAutostartAvailable: Boolean = DarajaBackgroundHelper.hasResolvableOemAutostartScreen(context),
        oemAutostartConfirmed: Boolean = isOemAutostartConfirmed(context)
    ): List<DarajaPermissionStep> = buildList {
        // 1. Notifications (Android 13+ only; auto-skipped on Android 12 and below)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
            add(DarajaPermissionStep.NOTIFICATIONS)
        }
        // 2. Battery Optimization Exemption (for Auto-Booking & reminders)
        if (!batteryUnrestricted) {
            add(DarajaPermissionStep.BATTERY)
        }
        // 3. Exact Alarms (Android 12+ only)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !exactAlarmAllowed) {
            add(DarajaPermissionStep.EXACT_ALARMS)
        }
        // 4. OEM Autostart (only on applicable brands with a resolvable activity)
        if (oemAutostartAvailable && !oemAutostartConfirmed) {
            add(DarajaPermissionStep.OEM_AUTOSTART)
        }
    }

    fun getAppVersionName(context: Context): String =
        AppVersionInfo.get(context).versionName

    fun isNotificationGranted(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isBatteryUnrestricted(context: Context): Boolean {
        return runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
        }.getOrDefault(true)
    }

    fun isExactAlarmAllowed(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val am = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager
                am?.canScheduleExactAlarms() ?: true
            }.getOrDefault(true)
        } else {
            true
        }
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }.onFailure {
                openAppDetailsSettings(context)
            }
        }
    }

    fun openNotificationSettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            openAppDetailsSettings(context)
        }
    }

    fun isOnboardingDismissed(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_DISMISSED, false)

    fun setOnboardingDismissed(context: Context, dismissed: Boolean = true) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DISMISSED, dismissed)
            .apply()
    }

    fun openBatteryOptimizationSettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }.onFailure {
                openAppDetailsSettings(context)
            }
        }
    }

    fun openNotificationOrBatterySettings(context: Context) {
        when {
            !isNotificationGranted(context) -> openNotificationSettings(context)
            !isExactAlarmAllowed(context) -> openExactAlarmSettings(context)
            else -> openBatteryOptimizationSettings(context)
        }
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(true)
        } else {
            true
        }
    }

    fun openUnknownAppSourcesSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    ).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }.onFailure {
                openAppDetailsSettings(context)
            }
        }
    }

    fun shouldShowPeriodicReminder(
        context: Context,
        key: String,
        cooldownMs: Long = 6L * 3600_000L
    ): Boolean {
        val last = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong("reminder_ts_$key", 0L)
        return (System.currentTimeMillis() - last) >= cooldownMs
    }

    fun markPeriodicReminderShown(context: Context, key: String) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong("reminder_ts_$key", System.currentTimeMillis())
            .apply()
    }

    fun openAppDetailsSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }
}

/**
 * Reusable frosted-glass contextual permission rationale dialog (Arabic/French/English).
 */
@Composable
fun ContextualPermissionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String,
    icon: ImageVector = Icons.Rounded.NotificationsActive,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.glassCardStrong,
            border = BorderStroke(1.dp, palette.border),
            shadowElevation = 18.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Daraja3DPngIcon(
                    resId = when (icon) {
                        Icons.Rounded.NotificationsActive -> R.drawable.ic_3d_notifications
                        Icons.Rounded.SystemUpdate -> R.drawable.ic_3d_updates
                        else -> R.drawable.ic_3d_battery
                    },
                    size = 54.dp
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onConfirm,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.green,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("contextual_permission_confirm")
                    ) {
                        Text(
                            text = confirmLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("contextual_permission_dismiss")
                    ) {
                        Text(
                            text = dismissLabel,
                            color = palette.muted
                        )
                    }
                }
            }
        }
    }
}

/**
 * Unified Soft-3D Matte Clay + Frosted Glass icon palette variants (Emerald & Brushed Silver system).
 */
enum class DarajaClayStyle {
    EMERALD_CLAY,
    SILVER_CLAY,
    MINT_TEAL_CLAY,
    TELEGRAM_BLUE_CLAY,
    CUSTOM
}

/**
 * Reusable Soft-3D Matte Clay + Frosted Glass squircle icon badge built purely with Compose layers:
 * - Matte multi-stop vertical gradient body (Emerald Clay / Silver Clay / Mint-Teal Clay / Telegram Blue-Silver)
 * - Soft ambient emerald-tinted drop shadow
 * - Bright top-left frosted bevel rim (`1.dp` stroke)
 * - Subtle bottom clay cushion lip (`#062A1C @ 14%`) for pillowy 3D depth
 * - Crisp frosted glyph inside
 */
@Composable
fun Daraja3DIconBadge(
    icon: ImageVector,
    topColor: Color = Color(0xFF24B47E),
    bottomColor: Color = Color(0xFF09442D),
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    cornerRadius: androidx.compose.ui.unit.Dp = 16.dp,
    iconSize: androidx.compose.ui.unit.Dp = 25.dp,
    elevation: androidx.compose.ui.unit.Dp = 8.dp,
    style: DarajaClayStyle = DarajaClayStyle.CUSTOM,
    iconTintOverride: Color? = null
) {
    val palette = LocalDarajaPalette.current
    val isDark = palette.isDark
    val shape = RoundedCornerShape(cornerRadius)

    val fillColors = when (style) {
        DarajaClayStyle.EMERALD_CLAY -> if (isDark) {
            listOf(Color(0xFF1D6F52), Color(0xFF14533D), Color(0xFF0F3B2B))
        } else {
            listOf(Color(0xFF24B47E), Color(0xFF0F6A4A), Color(0xFF09442D))
        }
        DarajaClayStyle.SILVER_CLAY -> if (isDark) {
            listOf(Color(0xFF1B332A), Color(0xFF162B23), Color(0xFF12231D))
        } else {
            listOf(Color(0xFFFFFFFF), Color(0xFFE8F0EC), Color(0xFFCFDCD6))
        }
        DarajaClayStyle.MINT_TEAL_CLAY -> if (isDark) {
            listOf(Color(0xFF1C5E59), Color(0xFF124340), Color(0xFF0D302E))
        } else {
            listOf(Color(0xFF2BBF9E), Color(0xFF0F766E), Color(0xFF0A4F4A))
        }
        DarajaClayStyle.TELEGRAM_BLUE_CLAY -> if (isDark) {
            listOf(Color(0xFF2B8EC0), Color(0xFF1D6F9A), Color(0xFF145273))
        } else {
            listOf(Color(0xFF42B7EA), Color(0xFF229ED9), Color(0xFF1577A8))
        }
        DarajaClayStyle.CUSTOM -> listOf(topColor, bottomColor)
    }

    val glyphTint = iconTintOverride ?: when (style) {
        DarajaClayStyle.EMERALD_CLAY -> if (isDark) Color(0xFFECFDF5) else Color(0xFFF4FBF8)
        DarajaClayStyle.SILVER_CLAY -> if (isDark) Color(0xFF34D399) else Color(0xFF0D5C3D)
        DarajaClayStyle.MINT_TEAL_CLAY -> if (isDark) Color(0xFF99F6E4) else Color(0xFFF2FDFA)
        DarajaClayStyle.TELEGRAM_BLUE_CLAY -> if (isDark) Color(0xFFE0F2FE) else Color.White
        DarajaClayStyle.CUSTOM -> Color.White
    }

    val shadowTint = when (style) {
        DarajaClayStyle.TELEGRAM_BLUE_CLAY -> Color(0xFF1577A8)
        DarajaClayStyle.SILVER_CLAY -> if (isDark) Color(0xFF050F0B) else Color(0xFF0D5C3D)
        DarajaClayStyle.EMERALD_CLAY -> Color(0xFF0D5C3D)
        DarajaClayStyle.MINT_TEAL_CLAY -> Color(0xFF0F766E)
        DarajaClayStyle.CUSTOM -> bottomColor
    }
    val shadowAlpha = when (style) {
        DarajaClayStyle.SILVER_CLAY -> if (isDark) 0.40f else 0.14f
        DarajaClayStyle.TELEGRAM_BLUE_CLAY -> if (isDark) 0.36f else 0.24f
        else -> if (isDark) 0.38f else 0.20f
    }

    val rimBrush = when (style) {
        DarajaClayStyle.SILVER_CLAY -> if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF6EE7B7).copy(alpha = 0.30f),
                    Color.White.copy(alpha = 0.08f),
                    Color.Transparent
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.94f),
                    Color.White.copy(alpha = 0.42f),
                    Color(0xFF062A1C).copy(alpha = 0.06f)
                )
            )
        }
        DarajaClayStyle.TELEGRAM_BLUE_CLAY -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.36f else 0.72f),
                Color.White.copy(alpha = 0.14f),
                Color.Transparent
            )
        )
        else -> Brush.linearGradient(
            colors = listOf(
                if (isDark) Color(0xFF34D399).copy(alpha = 0.42f) else Color.White.copy(alpha = 0.78f),
                Color.White.copy(alpha = if (isDark) 0.10f else 0.18f),
                Color.Transparent
            )
        )
    }

    val topSheenAlpha = when (style) {
        DarajaClayStyle.SILVER_CLAY -> if (isDark) 0.08f else 0.56f
        else -> if (isDark) 0.14f else 0.22f
    }
    val bottomLipAlpha = if (isDark) 0.28f else 0.14f

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = if (style == DarajaClayStyle.SILVER_CLAY && !isDark) (elevation * 0.75f).coerceAtLeast(3.dp) else elevation,
                shape = shape,
                ambientColor = shadowTint.copy(alpha = shadowAlpha),
                spotColor = shadowTint.copy(alpha = (shadowAlpha * 1.2f).coerceAtMost(0.50f))
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(colors = fillColors)
            )
            .border(
                border = BorderStroke(width = 1.dp, brush = rimBrush),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        // Top-edge frosted clay specular sheen
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(size * 0.46f)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = topSheenAlpha),
                            Color.Transparent
                        )
                    )
                )
        )
        // Subtle bottom clay cushion lip for pillowy 3D depth
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(size * 0.20f)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF062A1C).copy(alpha = bottomLipAlpha)
                        )
                    )
                )
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = glyphTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Compatibility alias delegating to [Daraja3DIconBadge].
 */
@Composable
fun Soft3DIconBadge(
    icon: ImageVector,
    topColor: Color,
    bottomColor: Color,
    modifier: Modifier = Modifier
) {
    Daraja3DIconBadge(
        icon = icon,
        topColor = topColor,
        bottomColor = bottomColor,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionOnboardingBottomSheet(
    step: DarajaPermissionStep,
    stepIndex: Int,
    totalSteps: Int,
    stepGranted: Boolean = false,
    onEnableStep: () -> Unit,
    onConfirmOemAndNext: () -> Unit = {},
    onSkipStep: () -> Unit,
    onDismissAll: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val oemBrand = remember { DarajaBackgroundHelper.detectOemBrand() }
    val safeTotal = totalSteps.coerceAtLeast(1)
    val safeIndex = stepIndex.coerceIn(0, safeTotal - 1)
    val progress by animateFloatAsState(
        targetValue = (safeIndex + 1).toFloat() / safeTotal.toFloat(),
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "perm_wizard_progress"
    )

    ModalBottomSheet(
        onDismissRequest = onDismissAll,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface.copy(alpha = 1f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar: step counter pill (1 / N) + close (dismiss all)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.greenSoft,
                    border = BorderStroke(0.8.dp, palette.green.copy(alpha = 0.28f))
                ) {
                    Text(
                        text = BidiText.ltr("${safeIndex + 1} / $safeTotal"),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.green,
                        modifier = Modifier
                            .padding(horizontal = 11.dp, vertical = 4.dp)
                            .testTag("perm_wizard_step_counter")
                    )
                }

                // Step dots
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(safeTotal) { idx ->
                        val active = idx == safeIndex
                        val done = idx < safeIndex
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (active) 20.dp else 6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    when {
                                        active || done -> palette.green
                                        else -> palette.border
                                    }
                                )
                        )
                    }
                }

                IconButton(
                    onClick = onDismissAll,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("perm_wizard_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = when (lang) {
                            AppLanguage.ARABIC -> "إغلاق"
                            AppLanguage.FRENCH -> "Fermer"
                            AppLanguage.ENGLISH -> "Close"
                        },
                        tint = palette.muted,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Smooth progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.surface2)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(palette.green, Color(0xFF34D399))
                            )
                        )
                )
            }

            AnimatedContent(
                targetState = step to stepGranted,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 6 })
                        .togetherWith(fadeOut(tween(140)))
                },
                label = "perm_wizard_step_content"
            ) { (activeStep, isGranted) ->
                val iconRes = when (activeStep) {
                    DarajaPermissionStep.NOTIFICATIONS -> R.drawable.ic_3d_notifications
                    DarajaPermissionStep.BATTERY -> R.drawable.ic_3d_battery
                    DarajaPermissionStep.EXACT_ALARMS -> R.drawable.ic_3d_auto_booking
                    DarajaPermissionStep.OEM_AUTOSTART -> R.drawable.ic_3d_settings
                }
                val title = when (activeStep) {
                    DarajaPermissionStep.NOTIFICATIONS -> when (lang) {
                        AppLanguage.ARABIC -> "تفعيل الإشعارات"
                        AppLanguage.FRENCH -> "Activer les notifications"
                        AppLanguage.ENGLISH -> "Enable Notifications"
                    }
                    DarajaPermissionStep.BATTERY -> when (lang) {
                        AppLanguage.ARABIC -> "استثناء من تحسين البطارية"
                        AppLanguage.FRENCH -> "Exemption batterie"
                        AppLanguage.ENGLISH -> "Battery Exemption"
                    }
                    DarajaPermissionStep.EXACT_ALARMS -> when (lang) {
                        AppLanguage.ARABIC -> "المنبّهات والتوقيت الدقيق"
                        AppLanguage.FRENCH -> "Alarmes exactes"
                        AppLanguage.ENGLISH -> "Exact Alarms"
                    }
                    DarajaPermissionStep.OEM_AUTOSTART -> when (lang) {
                        AppLanguage.ARABIC -> "التشغيل التلقائي (${oemBrand.label(lang)})"
                        AppLanguage.FRENCH -> "Démarrage auto (${oemBrand.label(lang)})"
                        AppLanguage.ENGLISH -> "Autostart (${oemBrand.label(lang)})"
                    }
                }
                val reason = when (activeStep) {
                    DarajaPermissionStep.NOTIFICATIONS -> when (lang) {
                        AppLanguage.ARABIC -> "لتصلك النقاط الجديدة وتأكيد الحجز التلقائي وتنبيهات الحصص فوراً."
                        AppLanguage.FRENCH -> "Pour recevoir vos notes, réservations et rappels de cours instantanément."
                        AppLanguage.ENGLISH -> "Get instant alerts for new grades, auto-booked meals, and classes."
                    }
                    DarajaPermissionStep.BATTERY -> when (lang) {
                        AppLanguage.ARABIC -> "لمنع النظام من إيقاف الحجز التلقائي ومراقبة النقاط في الخلفية."
                        AppLanguage.FRENCH -> "Évite que le système arrête la réservation auto et la synchro."
                        AppLanguage.ENGLISH -> "Stops Android from pausing auto-booking and background checks."
                    }
                    DarajaPermissionStep.EXACT_ALARMS -> when (lang) {
                        AppLanguage.ARABIC -> "لضمان تنفيذ حجز الوجبات وتذكير الحصص في الدقيقة المحددة تماماً."
                        AppLanguage.FRENCH -> "Garantit vos réservations et rappels à la minute exacte."
                        AppLanguage.ENGLISH -> "Fires meal auto-booking and class reminders on the exact minute."
                    }
                    DarajaPermissionStep.OEM_AUTOSTART -> DarajaBackgroundHelper.oemAutostartShortHint(oemBrand, lang)
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Daraja3DPngIcon(
                            resId = iconRes,
                            size = 64.dp
                        )
                        if (isGranted) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(palette.validatedFg)
                                    .border(2.dp, palette.surface, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = if (isGranted) {
                            when (lang) {
                                AppLanguage.ARABIC -> "$title ✓"
                                AppLanguage.FRENCH -> "$title ✓"
                                AppLanguage.ENGLISH -> "$title ✓"
                            }
                        } else {
                            title
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isGranted) palette.validatedFg else palette.ink
                    )

                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = palette.muted,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )

                    if (activeStep == DarajaPermissionStep.NOTIFICATIONS &&
                        !isGranted &&
                        DarajaPermissionHelper.isNotificationPermanentlyDenied(context)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.pendingBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "سيتم فتح صفحة إشعارات «درجة» مباشرة لتفعيله يدوياً."
                                    AppLanguage.FRENCH -> "Les paramètres de notifications de Daraja vont s'ouvrir."
                                    AppLanguage.ENGLISH -> "Opening Daraja's notification screen so you can toggle it on."
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.pendingFg,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Primary Enable Now button with single-handler Daraja tactile physics
            val primaryAction = if (stepGranted) onSkipStep else onEnableStep
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (stepGranted) palette.validatedFg else palette.green)
                    .darajaTactile(onClick = primaryAction)
                    .testTag("onboarding_grant_permissions")
            ) {
                Text(
                    text = if (stepGranted) {
                        when (lang) {
                            AppLanguage.ARABIC -> "تم التفعيل ✓ متابعة"
                            AppLanguage.FRENCH -> "Activé ✓ Suivant"
                            AppLanguage.ENGLISH -> "Enabled ✓ Next"
                        }
                    } else {
                        when (lang) {
                            AppLanguage.ARABIC -> "تفعيل الآن"
                            AppLanguage.FRENCH -> "Activer maintenant"
                            AppLanguage.ENGLISH -> "Enable Now"
                        }
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (palette.isDark && !stepGranted) Color(0xFF061610) else Color.White
                )
            }

            // On OEM Autostart step, provide explicit "I enabled it / Next" button since Android cannot read OEM state
            if (step == DarajaPermissionStep.OEM_AUTOSTART && !stepGranted) {
                OutlinedButton(
                    onClick = onConfirmOemAndNext,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.green.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("perm_wizard_oem_done")
                ) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "فعّلته / التالي"
                            AppLanguage.FRENCH -> "Je l'ai activé / Suivant"
                            AppLanguage.ENGLISH -> "I enabled it / Next"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.green
                    )
                }
            }

            // Subtle Later button (skips only the current step so the wizard stays clean & non-pushy)
            if (!stepGranted) {
                TextButton(
                    onClick = onSkipStep,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("onboarding_permissions_later")
                ) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "لاحقاً"
                            AppLanguage.FRENCH -> "Plus tard"
                            AppLanguage.ENGLISH -> "Later"
                        },
                        color = palette.muted,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusCheckRow(
    label: String,
    subtitle: String? = null,
    granted: Boolean,
    onClick: (() -> Unit)? = null,
    testTag: String? = null
) {
    val palette = LocalDarajaPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (granted) palette.validatedFg else palette.pendingFg,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.ink
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (granted) palette.validatedBg else palette.pendingBg
        ) {
            Text(
                text = if (granted) "مفعّل" else "تفعيل",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (granted) palette.validatedFg else palette.pendingFg,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

private data class WhatsNewHighlight(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val topColor: Color,
    val bottomColor: Color
)

private val DARAJA_HIGHLIGHTS = listOf(
    WhatsNewHighlight(
        title = "مساعد المنحة الجامعية PDF",
        description = "تجهيز كل ملفات المنحة حسب حالتك وتحويلها إلى PDF جاهز + بوابة منحتي المدمجة.",
        icon = Icons.Rounded.School,
        topColor = Color(0xFF34C77B),
        bottomColor = Color(0xFF157A4B)
    ),
    WhatsNewHighlight(
        title = "الحجز التلقائي للإطعام",
        description = "حجز تلقائي قبل 24 ساعة بأيام أسبوعية تختارها ودعم كامل للطلبة غير المقيمين.",
        icon = Icons.Rounded.Restaurant,
        topColor = Color(0xFFFFA94D),
        bottomColor = Color(0xFFD96B16)
    ),
    WhatsNewHighlight(
        title = "النقاط وكشف PDF الرسمي",
        description = "عرض جميع سنوات التسجيل وتصدير كشف نقاط A4 منظم.",
        icon = Icons.Rounded.Description,
        topColor = Color(0xFF3FA9F5),
        bottomColor = Color(0xFF1865B5)
    ),
    WhatsNewHighlight(
        title = "الجدول المخصص والتذكيرات",
        description = "بناء توقيتك الأسبوعي وتذكيرات الحصص بنغمات درجة المميزة.",
        icon = Icons.Rounded.CalendarMonth,
        topColor = Color(0xFFA77BFF),
        bottomColor = Color(0xFF6B3FD1)
    ),
    WhatsNewHighlight(
        title = "الأمان بالبصمة والوجه",
        description = "حماية التطبيق عبر BiometricPrompt عند كل فتح.",
        icon = Icons.Rounded.Fingerprint,
        topColor = Color(0xFF2DD4BF),
        bottomColor = Color(0xFF0F766E)
    ),
    WhatsNewHighlight(
        title = "تصميم عصري بـ 8 ألوان",
        description = "وضع داكن وفاتح + ألوان رئيسية متعددة وشريط تنقل زجاجي سائل.",
        icon = Icons.Rounded.Palette,
        topColor = Color(0xFFFB7185),
        bottomColor = Color(0xFFBE2F4A)
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsNewBottomSheet(
    versionName: String? = null,
    versionCode: Long? = null,
    initialUpdateState: UpdateCheckResult = UpdateCheckResult.Idle,
    autoCheckOnOpen: Boolean = false,
    onDismiss: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val liveVersion = remember(context) { AppVersionInfo.current(context) }
    val resolvedVersionName = versionName?.takeIf { it.isNotBlank() }?.let {
        com.example.updates.SemanticVersion.stripPrefix(it)
    } ?: liveVersion.normalizedName
    val resolvedVersionCode = versionCode?.takeIf { it > 0L } ?: liveVersion.versionCode

    var updateState by remember(initialUpdateState) { mutableStateOf(initialUpdateState) }
    var releaseNotesInfo by remember(resolvedVersionName) {
        mutableStateOf(AppUpdatePreferences.getCachedReleaseNotes(context, resolvedVersionName))
    }
    var isLoadingNotes by remember(resolvedVersionName) { mutableStateOf(false) }
    var testNotifFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val testNotifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val sent = AppUpdateCheckScheduler.showTestUpdateNotification(context)
            testNotifFeedback = if (sent) {
                true to "تم إرسال إشعار اختبار التحديث بنجاح!"
            } else {
                false to "تعذر إرسال الإشعار. تحقق من إعدادات الإشعارات."
            }
        } else {
            testNotifFeedback = false to "صلاحية الإشعارات مرفوضة. فعّلها من إعدادات النظام."
        }
    }

    val refreshAll: () -> Unit = {
        if (updateState !is UpdateCheckResult.Checking) {
            updateState = UpdateCheckResult.Checking
            isLoadingNotes = true
            coroutineScope.launch {
                val checkJob = launch {
                    updateState = GitHubUpdateChecker.checkForUpdates(resolvedVersionName)
                    AppUpdatePreferences.setLastCheckTimestampMs(context)
                }
                val notesJob = launch {
                    val fetched = GitHubUpdateChecker.fetchReleaseNotesForVersion(context, resolvedVersionName)
                    if (fetched != null) {
                        releaseNotesInfo = fetched
                    }
                }
                checkJob.join()
                notesJob.join()
                isLoadingNotes = false
            }
        }
    }

    LaunchedEffect(resolvedVersionName, autoCheckOnOpen) {
        // Always refresh cached release notes in background on sheet open
        launch {
            isLoadingNotes = true
            val fetched = GitHubUpdateChecker.fetchReleaseNotesForVersion(context, resolvedVersionName)
            if (fetched != null) {
                releaseNotesInfo = fetched
            }
            isLoadingNotes = false
        }
        if (autoCheckOnOpen && updateState is UpdateCheckResult.Idle) {
            updateState = UpdateCheckResult.Checking
            updateState = GitHubUpdateChecker.checkForUpdates(resolvedVersionName)
            AppUpdatePreferences.setLastCheckTimestampMs(context)
        }
    }

    val parsedSections = remember(releaseNotesInfo?.notes) {
        parseReleaseNotesMarkdown(releaseNotesInfo?.notes.orEmpty())
    }
    val publishedDate = remember(releaseNotesInfo?.publishedAt) {
        GitHubUpdateChecker.formatPublishedDate(releaseNotesInfo?.publishedAt)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface.copy(alpha = 1f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header with Daraja stepped-stairs logo badge + refresh + live semantic version & build pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(palette.greenLight, palette.greenDark)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    DarajaLogoMark(size = 34.dp, animated = false)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "أبرز التحسينات",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink
                    )
                    Text(
                        text = "سجل التحديثات ومميزات تطبيق درجة",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = refreshAll,
                    modifier = Modifier.testTag("whats_new_refresh_button")
                ) {
                    if (isLoadingNotes || updateState is UpdateCheckResult.Checking) {
                        CircularProgressIndicator(
                            color = palette.green,
                            strokeWidth = 2.2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "تحديث",
                            tint = palette.green,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Dynamic version & published release tag strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.greenSoft,
                    border = BorderStroke(1.dp, palette.green.copy(alpha = 0.28f))
                ) {
                    Text(
                        text = BidiText.ltr("v$resolvedVersionName • #$resolvedVersionCode"),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.green,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        maxLines = 1
                    )
                }
                if (publishedDate != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.surface2,
                        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = BidiText.ltr(publishedDate),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.muted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            maxLines = 1
                        )
                    }
                }
                if (releaseNotesInfo != null &&
                    !releaseNotesInfo!!.tagName.equals("v$resolvedVersionName", ignoreCase = true)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.surface2,
                        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = BidiText.ltr(releaseNotesInfo!!.tagName),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            // Live GitHub Updates Checker Card (ilyes89-hub/Daraja)
            GitHubUpdateStatusCard(
                versionName = resolvedVersionName,
                versionCode = resolvedVersionCode,
                state = updateState,
                onCheckNow = refreshAll,
                onOpenUrl = { url -> GitHubUpdateChecker.openExternalUrl(context, url) }
            )

            // Instant Test Update Notification Button
            OutlinedButton(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !DarajaPermissionHelper.isNotificationGranted(context)
                    ) {
                        testNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        val sent = AppUpdateCheckScheduler.showTestUpdateNotification(context)
                        testNotifFeedback = if (sent) {
                            true to "تم إرسال إشعار اختبار التحديث بنجاح! تفقد شريط الإشعارات."
                        } else {
                            false to "تعذر إرسال الإشعار. تأكد من تفعيل الإشعارات للتطبيق."
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("test_update_notification_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.green.copy(alpha = 0.35f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = palette.surface2,
                    contentColor = palette.green
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = palette.green,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "اختبار إشعار التحديث",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.green
                )
            }

            testNotifFeedback?.let { (ok, msg) ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (ok) palette.validatedBg else palette.pendingBg,
                    border = BorderStroke(
                        1.dp,
                        (if (ok) palette.validatedFg else palette.pendingFg).copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (ok) palette.validatedFg else palette.pendingFg,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }

            // Dynamic Release Notes Title (when fetched from GitHub)
            releaseNotesInfo?.title?.takeIf {
                it.isNotBlank() && !it.equals("v${releaseNotesInfo?.cleanVersion}", ignoreCase = true)
            }?.let { releaseTitle ->
                Text(
                    text = BidiText.auto(releaseTitle),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Dynamic Markdown release notes cards (auto-updates with every GitHub Release!)
            if (parsedSections.isNotEmpty()) {
                parsedSections.forEachIndexed { idx, section ->
                    ReleaseNoteSectionCard(section = section, index = idx)
                }
            } else {
                // Curated fallback highlights when offline with no cached GitHub release yet
                DARAJA_HIGHLIGHTS.forEach { item ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = palette.surface2,
                        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Daraja3DIconBadge(
                                icon = item.icon,
                                topColor = item.topColor,
                                bottomColor = item.bottomColor
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.ink
                                )
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = palette.muted
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("whats_new_close_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.green,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "رائع، متابعة",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
        }
    }
}

@Composable
private fun GitHubUpdateStatusCard(
    versionName: String,
    versionCode: Long,
    state: UpdateCheckResult,
    onCheckNow: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val palette = LocalDarajaPalette.current

    when (state) {
        UpdateCheckResult.Idle -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_update_card_idle"),
                shape = RoundedCornerShape(20.dp),
                color = palette.surface2,
                border = BorderStroke(1.dp, palette.green.copy(alpha = 0.28f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Daraja3DPngIcon(
                            resId = R.drawable.ic_3d_updates,
                            size = 44.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "الإصدار الحالي: ${BidiText.ltr("v$versionName")}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.ink
                            )
                            Text(
                                text = "البناء #${BidiText.ltr(versionCode.toString())} · تحديثات GitHub الرسمية",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.muted
                            )
                        }
                    }
                    Button(
                        onClick = onCheckNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("check_updates_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.green,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "البحث عن تحديثات",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        UpdateCheckResult.Checking -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_update_card_checking"),
                shape = RoundedCornerShape(20.dp),
                color = palette.greenSoft,
                border = BorderStroke(1.dp, palette.green.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = palette.green,
                        strokeWidth = 2.6.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "جارٍ البحث عن تحديثات...",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                        Text(
                            text = BidiText.ltr("ilyes89-hub/Daraja"),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.muted
                        )
                    }
                }
            }
        }

        is UpdateCheckResult.UpdateAvailable -> {
            val context = LocalContext.current
            val rel = state.release
            val isActuallyNewer = SemanticVersion.isNewerVersion(rel.cleanVersion, versionName)
            if (!isActuallyNewer) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("github_update_card_uptodate"),
                    shape = RoundedCornerShape(20.dp),
                    color = palette.validatedBg,
                    border = BorderStroke(1.dp, palette.validatedFg.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Daraja3DIconBadge(
                            icon = Icons.Rounded.VerifiedUser,
                            style = DarajaClayStyle.EMERALD_CLAY,
                            size = 42.dp,
                            cornerRadius = 14.dp,
                            iconSize = 21.dp,
                            elevation = 5.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "أنت تستخدم أحدث إصدار ✓",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.validatedFg
                            )
                            Text(
                                text = "الإصدار الحالي: ${BidiText.ltr("v$versionName")}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.muted
                            )
                        }
                    }
                }
                return
            }

            LaunchedEffect(rel.cleanVersion) {
                DarajaApkDownloader.cleanupStaleApks(context, keepVersionTag = rel.cleanVersion)
            }

            val sizeLabel = GitHubUpdateChecker.formatFileSize(rel.apkSizeBytes)
            val hasDirectApk = !rel.apkDownloadUrl.isNullOrBlank()
            var showInstallPermissionDialog by remember { mutableStateOf(false) }
            val updateNotifLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { }

            if (showInstallPermissionDialog) {
                ContextualPermissionDialog(
                    title = "إذن تثبيت التحديثات",
                    message = "للسماح بتثبيت تحديث درجة مباشرة بعد التحميل، يرجى تفعيل خيار \"تثبيت التطبيقات غير المعروفة\" في إعدادات النظام.",
                    confirmLabel = "فتح الإعدادات",
                    dismissLabel = "ليس الآن",
                    icon = Icons.Rounded.SystemUpdate,
                    onConfirm = {
                        showInstallPermissionDialog = false
                        DarajaPermissionHelper.openUnknownAppSourcesSettings(context)
                    },
                    onDismiss = { showInstallPermissionDialog = false }
                )
            }

            var downloadState by remember(rel.cleanVersion) {
                val prevId = AppUpdatePreferences.getActiveDownloadId(context)
                val prevVer = AppUpdatePreferences.getActiveDownloadVersion(context)
                val initial = if (prevId > 0L && prevVer == rel.cleanVersion) {
                    val queried = DarajaApkDownloader.queryState(context, prevId, rel.cleanVersion)
                    if (queried is ApkDownloadState.Failed) ApkDownloadState.Idle else queried
                } else {
                    ApkDownloadState.Idle
                }
                mutableStateOf(initial)
            }
            var autoOpenedInstallerForId by remember(rel.cleanVersion) { mutableStateOf(-1L) }

            LaunchedEffect(downloadState) {
                val active = downloadState as? ApkDownloadState.Downloading ?: return@LaunchedEffect
                while (true) {
                    delay(350L)
                    val next = DarajaApkDownloader.queryState(
                        context = context,
                        downloadId = active.downloadId,
                        remoteVersion = rel.cleanVersion,
                        expectedSizeBytes = rel.apkSizeBytes
                    )
                    downloadState = next
                    if (next is ApkDownloadState.Completed) {
                        if (autoOpenedInstallerForId != next.downloadId) {
                            autoOpenedInstallerForId = next.downloadId
                            val launched = DarajaApkDownloader.launchApkInstaller(
                                context = context,
                                downloadId = next.downloadId,
                                fileName = next.fileName,
                                fallbackReleaseUrl = rel.htmlUrl,
                                expectedSizeBytes = rel.apkSizeBytes
                            )
                            if (!launched && DarajaPermissionHelper.canRequestPackageInstalls(context)) {
                                downloadState = ApkDownloadState.Failed(
                                    "تعذر التحقق من سلامة ملف التحديث أو توقيعه. يرجى إعادة التحميل."
                                )
                            }
                        }
                        break
                    }
                    if (next !is ApkDownloadState.Downloading) break
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_update_card_available"),
                shape = RoundedCornerShape(20.dp),
                color = palette.greenSoft,
                border = BorderStroke(1.5.dp, palette.green)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Daraja3DIconBadge(
                            icon = Icons.Rounded.Download,
                            style = DarajaClayStyle.EMERALD_CLAY,
                            size = 44.dp,
                            cornerRadius = 14.dp,
                            iconSize = 22.dp,
                            elevation = 6.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "تحديث جديد متوفر: ${BidiText.ltr("v${rel.cleanVersion}")}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.ink
                            )
                            val metaLine = buildString {
                                if (rel.title.isNotBlank() && !rel.title.equals("v${rel.cleanVersion}", ignoreCase = true)) {
                                    append(rel.title)
                                } else {
                                    append("الإصدار الحالي v${state.localVersion}")
                                }
                                if (sizeLabel != null) append(" · $sizeLabel")
                            }
                            Text(
                                text = BidiText.auto(metaLine),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.green,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (rel.notes.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surface.copy(alpha = 1f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = parseInlineBoldMarkdown(rel.notes, palette.ink),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.ink,
                                maxLines = 8,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    when (val dl = downloadState) {
                        is ApkDownloadState.Downloading -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.surface.copy(alpha = 0.9f))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "جارٍ تحميل التحديث...",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink
                                    )
                                    Text(
                                        text = BidiText.ltr("${dl.progressPercent}%"),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = palette.green
                                    )
                                }
                                if (dl.totalBytes > 0L) {
                                    LinearProgressIndicator(
                                        progress = { dl.progressPercent / 100f },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                        color = palette.green,
                                        trackColor = palette.greenSoft
                                    )
                                    val dlLabel = GitHubUpdateChecker.formatFileSize(dl.downloadedBytes).orEmpty()
                                    val totLabel = GitHubUpdateChecker.formatFileSize(dl.totalBytes).orEmpty()
                                    Text(
                                        text = BidiText.ltr("$dlLabel / $totLabel"),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = palette.muted
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                        color = palette.green,
                                        trackColor = palette.greenSoft
                                    )
                                }
                            }
                        }

                        is ApkDownloadState.Completed -> {
                            Button(
                                onClick = {
                                    if (!DarajaPermissionHelper.canRequestPackageInstalls(context)) {
                                        showInstallPermissionDialog = true
                                    } else {
                                        val launched = DarajaApkDownloader.launchApkInstaller(
                                            context = context,
                                            downloadId = dl.downloadId,
                                            fileName = dl.fileName,
                                            fallbackReleaseUrl = rel.htmlUrl,
                                            expectedSizeBytes = rel.apkSizeBytes
                                        )
                                        if (!launched) {
                                            downloadState = ApkDownloadState.Failed(
                                                "تعذر التحقق من سلامة ملف التحديث أو توقيعه. يرجى إعادة التحميل."
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("install_update_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.green,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "تثبيت التحديث الآن",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                                )
                            }
                        }

                        is ApkDownloadState.Failed -> {
                            Text(
                                text = dl.messageAr,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.pendingFg
                            )
                            Button(
                                onClick = {
                                    if (hasDirectApk) {
                                        val enqueuedId = DarajaApkDownloader.enqueueDownload(
                                            context = context,
                                            apkUrl = rel.apkDownloadUrl!!,
                                            remoteVersion = rel.cleanVersion,
                                            expectedSizeBytes = rel.apkSizeBytes
                                        )
                                        downloadState = if (enqueuedId != null) {
                                            ApkDownloadState.Downloading(enqueuedId, 0, 0L, rel.apkSizeBytes ?: -1L)
                                        } else {
                                            onOpenUrl(rel.htmlUrl)
                                            ApkDownloadState.Failed("تم فتح صفحة التحميل في المتصفح.")
                                        }
                                    } else {
                                        onOpenUrl(rel.htmlUrl)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("download_update_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.green,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "إعادة التحميل",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                                )
                            }
                        }

                        ApkDownloadState.Idle -> {
                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !DarajaPermissionHelper.isNotificationGranted(context)
                                    ) {
                                        updateNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    if (hasDirectApk) {
                                        val enqueuedId = DarajaApkDownloader.enqueueDownload(
                                            context = context,
                                            apkUrl = rel.apkDownloadUrl!!,
                                            remoteVersion = rel.cleanVersion,
                                            expectedSizeBytes = rel.apkSizeBytes
                                        )
                                        if (enqueuedId != null) {
                                            downloadState = ApkDownloadState.Downloading(
                                                downloadId = enqueuedId,
                                                progressPercent = 0,
                                                downloadedBytes = 0L,
                                                totalBytes = rel.apkSizeBytes ?: -1L
                                            )
                                        } else {
                                            onOpenUrl(rel.htmlUrl)
                                        }
                                    } else {
                                        onOpenUrl(rel.htmlUrl)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("download_update_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.green,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (sizeLabel != null) "تحميل التحديث الآن ($sizeLabel)" else "تحميل التحديث الآن",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                                )
                            }
                        }
                    }

                    if (hasDirectApk) {
                        TextButton(
                            onClick = { onOpenUrl(rel.htmlUrl) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = palette.green,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "عرض صفحة الإصدار على GitHub",
                                color = palette.green,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }

        is UpdateCheckResult.UpToDate -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_update_card_uptodate"),
                shape = RoundedCornerShape(20.dp),
                color = palette.validatedBg,
                border = BorderStroke(1.dp, palette.validatedFg.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Daraja3DIconBadge(
                        icon = Icons.Rounded.VerifiedUser,
                        style = DarajaClayStyle.EMERALD_CLAY,
                        size = 42.dp,
                        cornerRadius = 14.dp,
                        iconSize = 21.dp,
                        elevation = 5.dp
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "أنت تستخدم أحدث إصدار ✓",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.validatedFg
                        )
                        Text(
                            text = "الإصدار الحالي: ${BidiText.ltr("v${state.localVersion}")}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.muted
                        )
                    }
                    OutlinedButton(
                        onClick = onCheckNow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.validatedFg.copy(alpha = 0.35f)),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "تحديث",
                            color = palette.validatedFg,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        is UpdateCheckResult.NoReleasePublished -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_update_card_no_release"),
                shape = RoundedCornerShape(20.dp),
                color = palette.surface2,
                border = BorderStroke(1.dp, palette.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = palette.green,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "لا توجد إصدارات منشورة بعد على GitHub",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                    }
                    TextButton(
                        onClick = { onOpenUrl(state.releasesUrl) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = palette.green,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "فتح صفحة الإصدارات (${BidiText.ltr("ilyes89-hub/Daraja")})",
                            color = palette.green,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        is UpdateCheckResult.Error -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_update_card_error"),
                shape = RoundedCornerShape(20.dp),
                color = palette.pendingBg,
                border = BorderStroke(1.dp, palette.pendingFg.copy(alpha = 0.28f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = palette.pendingFg,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = state.messageAr,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.ink,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = onCheckNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("retry_updates_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.pendingFg,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "إعادة المحاولة",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Animated mini Daraja stepped-stairs logo (3 gently pulsing/rising bars inside a 40.dp gradient badge).
 */
@Composable
fun DarajaMiniAnimatedLogoBadge(modifier: Modifier = Modifier) {
    val palette = LocalDarajaPalette.current
    val infinite = rememberInfiniteTransition(label = "mini_daraja_update_logo")
    val bar1 by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mini_b1"
    )
    val bar2 by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, delayMillis = 150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mini_b2"
    )
    val bar3 by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, delayMillis = 300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mini_b3"
    )

    val shape = RoundedCornerShape(13.dp)
    Box(
        modifier = modifier
            .size(40.dp)
            .shadow(
                elevation = 6.dp,
                shape = shape,
                ambientColor = palette.greenDark.copy(alpha = 0.36f),
                spotColor = palette.greenDark.copy(alpha = 0.44f)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.greenLight, palette.greenDark)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.62f), Color.Transparent)
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.height(22.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height((9f * bar1).coerceAtLeast(5f).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.85f))
            )
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height((14f * bar2).coerceAtLeast(7f).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.92f))
            )
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height((20f * bar3).coerceAtLeast(10f).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White)
            )
        }
    }
}

/**
 * Sleek floating in-app update banner sliding smoothly down from the top
 * when a newer GitHub release is detected during the current session.
 */
@Composable
fun AnimatedInAppUpdateBanner(
    visible: Boolean,
    remoteVersion: String,
    onUpdateClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val shape = RoundedCornerShape(22.dp)

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { -it - 40 },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
        exit = slideOutVertically(
            targetOffsetY = { -it - 40 },
            animationSpec = tween(durationMillis = 220)
        ) + fadeOut(animationSpec = tween(durationMillis = 180)),
        modifier = modifier
    ) {
        Surface(
            shape = shape,
            color = palette.surface.copy(alpha = if (palette.isDark) 0.96f else 0.98f),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.4.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(palette.greenLight, palette.green, palette.greenDark)
                    ),
                    shape = shape
                )
                .clickable(onClick = onUpdateClick)
                .testTag("in_app_update_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DarajaMiniAnimatedLogoBadge()

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "تحديث جديد متوفر • ${BidiText.ltr("v$remoteVersion")}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "اضغط للتعرف على التحسينات والتحديث الآن",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onUpdateClick,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.green,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("banner_update_action_button")
                ) {
                    Text(
                        text = "تحديث",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("banner_update_dismiss_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss",
                        tint = palette.muted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}


