package com.example.ui.components

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FreeBreakfast
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.api.OnouDepot
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.meals.DayMealPlan
import com.example.meals.MealAutoBookConfig
import com.example.meals.MealAutoBookDiagnostics
import com.example.meals.MealAutoBookExecutor
import com.example.meals.MealAutoBookLogEntry
import com.example.meals.MealAutoBookPlanner
import com.example.meals.MealAutoBookScheduler
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import java.util.Calendar
import java.util.Locale

@Composable
fun MealAutoBookSection(
    config: MealAutoBookConfig,
    depots: List<OnouDepot>,
    isRunning: Boolean,
    feedbackMessage: String?,
    feedbackIsError: Boolean,
    onUpdateConfig: (MealAutoBookConfig) -> Unit,
    onRunNow: () -> Unit,
    onApplyDays: (MealAutoBookConfig) -> Unit = onUpdateConfig,
    alwaysExpanded: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val isArabic = lang == AppLanguage.ARABIC
    val palette = LocalDarajaPalette.current
    val strings = LocalDarajaStrings.current

    var expanded by remember(alwaysExpanded) { mutableStateOf(alwaysExpanded || config.enabled) }
    var editingDay by remember { mutableIntStateOf(Calendar.SUNDAY) }
    var depotMenuExpanded by remember { mutableStateOf(false) }
    var logExpanded by remember { mutableStateOf(false) }
    var appliedBannerText by remember { mutableStateOf<String?>(null) }

    var notificationsGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted
    }

    var exactAlarmAllowed by remember {
        mutableStateOf(DarajaPermissionHelper.isExactAlarmAllowed(context))
    }
    var batteryUnrestricted by remember {
        mutableStateOf(DarajaPermissionHelper.isBatteryUnrestricted(context))
    }
    var diagSnapshot by remember(config.enabled, config.hour, config.minute, config.lastRunTimestampMs, isRunning) {
        mutableStateOf(MealAutoBookDiagnostics.read(context))
    }
    var awaitTestToast by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsGranted = DarajaPermissionHelper.isNotificationGranted(context)
                exactAlarmAllowed = DarajaPermissionHelper.isExactAlarmAllowed(context)
                batteryUnrestricted = DarajaPermissionHelper.isBatteryUnrestricted(context)
                diagSnapshot = MealAutoBookDiagnostics.read(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isRunning, feedbackMessage) {
        if (awaitTestToast && !isRunning && !feedbackMessage.isNullOrBlank()) {
            awaitTestToast = false
            Toast.makeText(context, feedbackMessage, Toast.LENGTH_LONG).show()
            diagSnapshot = MealAutoBookDiagnostics.read(context)
        }
    }

    val dayLabels = remember(lang) {
        when (lang) {
            AppLanguage.ARABIC -> mapOf(
                Calendar.SUNDAY to "الأحد",
                Calendar.MONDAY to "الإثنين",
                Calendar.TUESDAY to "الثلاثاء",
                Calendar.WEDNESDAY to "الأربعاء",
                Calendar.THURSDAY to "الخميس",
                Calendar.FRIDAY to "الجمعة",
                Calendar.SATURDAY to "السبت"
            )
            AppLanguage.FRENCH -> mapOf(
                Calendar.SUNDAY to "Dim",
                Calendar.MONDAY to "Lun",
                Calendar.TUESDAY to "Mar",
                Calendar.WEDNESDAY to "Mer",
                Calendar.THURSDAY to "Jeu",
                Calendar.FRIDAY to "Ven",
                Calendar.SATURDAY to "Sam"
            )
            AppLanguage.ENGLISH -> mapOf(
                Calendar.SUNDAY to "Sun",
                Calendar.MONDAY to "Mon",
                Calendar.TUESDAY to "Tue",
                Calendar.WEDNESDAY to "Wed",
                Calendar.THURSDAY to "Thu",
                Calendar.FRIDAY to "Fri",
                Calendar.SATURDAY to "Sat"
            )
        }
    }

    val titleText = when (lang) {
        AppLanguage.ARABIC -> "الحجز التلقائي الأسبوعي"
        AppLanguage.FRENCH -> "Réservation auto hebdo"
        AppLanguage.ENGLISH -> "Weekly Auto-Booking"
    }
    val leadTimeLabel = when (lang) {
        AppLanguage.ARABIC -> "قبل 24 ساعة"
        AppLanguage.FRENCH -> "Délai 24h"
        AppLanguage.ENGLISH -> "24h lead time"
    }
    val nextRunFormatted = remember(config.enabled, config.hour, config.minute) {
        val nextMs = MealAutoBookPlanner.nextTriggerTimeMillis(config.hour, config.minute)
        "${MealAutoBookPlanner.formatTimestampAlgeria(nextMs)} GMT+1"
    }
    val timeLabel = String.format(Locale.US, "%02d:%02d GMT+1", config.hour, config.minute)
    val runNowLabel = when (lang) {
        AppLanguage.ARABIC -> "اختبار الحجز التلقائي الآن"
        AppLanguage.FRENCH -> "Tester maintenant"
        AppLanguage.ENGLISH -> "Test Auto-Book Now"
    }
    val applyAllLabel = when (lang) {
        AppLanguage.ARABIC -> "تطبيق على كل الأيام المفعّلة"
        AppLanguage.FRENCH -> "Appliquer aux jours actifs"
        AppLanguage.ENGLISH -> "Apply to all active days"
    }
    val dayPlanHeader = when (lang) {
        AppLanguage.ARABIC -> "وجبات يوم ${dayLabels[editingDay]}"
        AppLanguage.FRENCH -> "Repas • ${dayLabels[editingDay]}"
        AppLanguage.ENGLISH -> "Meals • ${dayLabels[editingDay]}"
    }
    val lastRunPrefix = when (lang) {
        AppLanguage.ARABIC -> "آخر تشغيل"
        AppLanguage.FRENCH -> "Dernier essai"
        AppLanguage.ENGLISH -> "Last run"
    }

    val currentPlan = config.planForDay(editingDay)
    val selectedDepotId = currentPlan.depotId ?: config.defaultDepotId ?: depots.firstOrNull()?.idDepot
    val selectedDepot = depots.firstOrNull { it.idDepot == selectedDepotId }

    GlassCard(
        cornerRadius = 24.dp,
        contentPadding = 16.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Header + Toggle + Collapse chevron
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (config.enabled) palette.greenSoft else palette.surface2)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (config.enabled) palette.green else palette.muted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (config.enabled) palette.validatedFg else palette.muted.copy(alpha = 0.5f))
                            )
                            Text(
                                text = "$leadTimeLabel • ${config.enabledDaysOfWeek.size}/7",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.muted
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Switch(
                        checked = config.enabled,
                        onCheckedChange = { enabled ->
                            if (enabled &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !notificationsGranted
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            if (enabled) expanded = true
                            onUpdateConfig(
                                config.copy(
                                    enabled = enabled,
                                    defaultDepotId = config.defaultDepotId ?: depots.firstOrNull()?.idDepot
                                )
                            )
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = palette.green,
                            uncheckedBorderColor = palette.border,
                            uncheckedTrackColor = palette.surface2
                        ),
                        modifier = Modifier.testTag("autobook_enabled_switch")
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Compact Next Scheduled Run Banner
            Surface(
                color = if (config.enabled) palette.greenSoft else palette.surface2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = if (config.enabled) palette.green else palette.muted,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (config.enabled) {
                                when (lang) {
                                    AppLanguage.ARABIC -> "التشغيل القادم:"
                                    AppLanguage.FRENCH -> "Prochaine exécution:"
                                    AppLanguage.ENGLISH -> "Next run:"
                                }
                            } else {
                                when (lang) {
                                    AppLanguage.ARABIC -> "اضغط للتخصيص والتفعيل"
                                    AppLanguage.FRENCH -> "Appuyez pour configurer"
                                    AppLanguage.ENGLISH -> "Tap to configure schedule"
                                }
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (config.enabled) palette.green else palette.muted
                        )
                    }
                    if (config.enabled) {
                        Text(
                            text = BidiText.ltr(nextRunFormatted),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                    }
                }
            }

            AnimatedVisibility(visible = alwaysExpanded || expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (config.enabled &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !notificationsGranted
                    ) {
                        Surface(
                            color = palette.pendingBg,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clickable {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                .testTag("autobook_enable_notifications_banner")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsOff,
                                    contentDescription = null,
                                    tint = palette.pendingFg,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "الإشعارات معطّلة — اضغط للتفعيل"
                                        AppLanguage.FRENCH -> "Notifications désactivées — activer"
                                        AppLanguage.ENGLISH -> "Notifications off — tap to enable"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.pendingFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Daily time picker + full-width test button
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, selectedHour, selectedMinute ->
                                    onUpdateConfig(config.copy(hour = selectedHour, minute = selectedMinute))
                                },
                                config.hour,
                                config.minute,
                                true
                            ).show()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.border),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = palette.surface2,
                            contentColor = palette.ink
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("autobook_time_picker")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = palette.green,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) "وقت الفحص اليومي: ${BidiText.ltr(timeLabel)}" else BidiText.ltr(timeLabel),
                            color = palette.ink,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = {
                            awaitTestToast = true
                            onRunNow()
                        },
                        enabled = !isRunning,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.green,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("autobook_run_now_button")
                    ) {
                        if (isRunning) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (isArabic) "جارٍ الاختبار..." else "Testing...",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(runNowLabel, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    // Compact Diagnostics & Permissions Status Card
                    Surface(
                        color = palette.surface2,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("autobook_diagnostics_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val nextCheckDisplay = if (config.enabled) {
                                val ts = if (diagSnapshot.nextAlarmMs > System.currentTimeMillis()) {
                                    diagSnapshot.nextAlarmMs
                                } else {
                                    MealAutoBookPlanner.nextTriggerTimeMillis(config.hour, config.minute)
                                }
                                "${MealAutoBookPlanner.formatTimestampAlgeria(ts)} GMT+1"
                            } else {
                                if (isArabic) "غير مفعّل" else "Off"
                            }
                            val alarmModeBadge = when (diagSnapshot.lastAlarmMode) {
                                MealAutoBookScheduler.ALARM_MODE_CLOCK -> if (isArabic) "منبّه دقيق" else "AlarmClock"
                                MealAutoBookScheduler.ALARM_MODE_EXACT -> if (isArabic) "دقيق" else "Exact"
                                MealAutoBookScheduler.ALARM_MODE_INEXACT -> if (isArabic) "مرن" else "Flexible"
                                else -> ""
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isArabic) "موعد الفحص القادم:" else "Next check:",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.muted
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = BidiText.ltr(nextCheckDisplay),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink
                                    )
                                    if (config.enabled && alarmModeBadge.isNotBlank()) {
                                        Surface(
                                            color = palette.greenSoft,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = alarmModeBadge,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = palette.green,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = palette.border, thickness = 0.8.dp)

                            // Exact Alarm Permission Status
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (exactAlarmAllowed) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (exactAlarmAllowed) palette.validatedFg else palette.pendingFg,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (isArabic) "صلاحية المنبّه الدقيق" else "Exact alarm permission",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.ink
                                    )
                                }
                                if (exactAlarmAllowed) {
                                    Text(
                                        text = if (isArabic) "مفعّلة" else "Allowed",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.validatedFg
                                    )
                                } else {
                                    OutlinedButton(
                                        onClick = { DarajaPermissionHelper.openExactAlarmSettings(context) },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, palette.pendingFg.copy(alpha = 0.5f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = palette.pendingBg,
                                            contentColor = palette.pendingFg
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("autobook_fix_exact_alarm")
                                    ) {
                                        Text(
                                            text = if (isArabic) "تفعيل" else "Fix",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }

                            // Battery Optimization Status
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (batteryUnrestricted) Icons.Rounded.CheckCircle else Icons.Rounded.BatteryChargingFull,
                                        contentDescription = null,
                                        tint = if (batteryUnrestricted) palette.validatedFg else palette.pendingFg,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (isArabic) "استثناء البطارية" else "Battery optimization",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.ink
                                    )
                                }
                                if (batteryUnrestricted) {
                                    Text(
                                        text = if (isArabic) "بدون قيود" else "Unrestricted",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.validatedFg
                                    )
                                } else {
                                    OutlinedButton(
                                        onClick = { DarajaPermissionHelper.openBatteryOptimizationSettings(context) },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, palette.pendingFg.copy(alpha = 0.5f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = palette.pendingBg,
                                            contentColor = palette.pendingFg
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("autobook_fix_battery")
                                    ) {
                                        Text(
                                            text = if (isArabic) "استثناء" else "Allow",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }

                            // Last execution diagnostic log
                            if (diagSnapshot.lastFireTimeMs > 0L || diagSnapshot.lastResultText.isNotBlank()) {
                                HorizontalDivider(color = palette.border, thickness = 0.8.dp)
                                val lastTime = if (diagSnapshot.lastFireTimeMs > 0L) {
                                    "${MealAutoBookPlanner.formatTimestampWithSecondsAlgeria(diagSnapshot.lastFireTimeMs)} GMT+1"
                                } else "—"
                                val lastFg = if (diagSnapshot.lastIsError) palette.danger else palette.validatedFg
                                Text(
                                    text = "${if (isArabic) "آخر تشغيل" else "Last run"}: ${BidiText.ltr(lastTime)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink
                                )
                                if (diagSnapshot.lastResultText.isNotBlank()) {
                                    Text(
                                        text = diagSnapshot.lastResultText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = lastFg
                                    )
                                }
                                val metaParts = buildList {
                                    if (diagSnapshot.lastTokenStatus.isNotBlank()) {
                                        add("token: ${diagSnapshot.lastTokenStatus}")
                                    }
                                    if (diagSnapshot.lastCheckedDates.isNotBlank()) {
                                        add("${if (isArabic) "تواريخ" else "checked"}: ${diagSnapshot.lastCheckedDates}")
                                    }
                                    if (diagSnapshot.lastBookedDates.isNotBlank()) {
                                        add("${if (isArabic) "محجوز" else "booked"}: ${diagSnapshot.lastBookedDates}")
                                    }
                                }
                                if (metaParts.isNotEmpty()) {
                                    Text(
                                        text = BidiText.ltr(metaParts.joinToString(" • ")),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.muted
                                    )
                                }
                            }
                        }
                    }

                    // Icon-tagged weekday chips (Sun -> Sat)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MealAutoBookConfig.WEEK_DAYS_ORDER.forEach { dow ->
                            val enabledDay = dow in config.enabledDaysOfWeek
                            val isEditing = editingDay == dow
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (enabledDay) palette.green else palette.surface2)
                                    .border(
                                        width = if (isEditing) 2.dp else 1.dp,
                                        color = if (isEditing) palette.ink else if (enabledDay) palette.green else palette.border,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        if (isEditing) {
                                            val updatedDays = if (enabledDay) config.enabledDaysOfWeek - dow else config.enabledDaysOfWeek + dow
                                            onUpdateConfig(config.copy(enabledDaysOfWeek = updatedDays))
                                        } else {
                                            editingDay = dow
                                        }
                                    }
                                    .padding(horizontal = 12.dp)
                                    .testTag("autobook_day_$dow")
                            ) {
                                if (enabledDay) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = dayLabels[dow].orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (enabledDay || isEditing) FontWeight.Bold else FontWeight.Medium,
                                    color = if (enabledDay) Color.White else palette.muted,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Active day header + toggle chip
                    val isEditingDayEnabled = editingDay in config.enabledDaysOfWeek
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dayPlanHeader,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                        Surface(
                            color = if (isEditingDayEnabled) palette.validatedBg else palette.dangerSoft,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable {
                                    val updatedDays = if (isEditingDayEnabled) {
                                        config.enabledDaysOfWeek - editingDay
                                    } else {
                                        config.enabledDaysOfWeek + editingDay
                                    }
                                    onUpdateConfig(config.copy(enabledDaysOfWeek = updatedDays))
                                }
                                .testTag("autobook_toggle_active_day")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                Text(
                                    text = if (isEditingDayEnabled) {
                                        if (isArabic) "مفعّل ✓" else "Active ✓"
                                    } else {
                                        if (isArabic) "مغلق" else "Off"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isEditingDayEnabled) palette.validatedFg else palette.danger
                                )
                            }
                        }
                    }

                    // Meal chips for editing day with distinct icons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple(1, strings.mealBreakfast, Icons.Rounded.FreeBreakfast),
                            Triple(2, strings.mealLunch, Icons.Rounded.Restaurant),
                            Triple(3, strings.mealDinner, Icons.Rounded.NightsStay)
                        ).forEach { (mt, label, icon) ->
                            val active = mt in currentPlan.menuTypes
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (active) palette.green else palette.surface2)
                                    .border(
                                        1.dp,
                                        if (active) palette.green else palette.border,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        val nextMeals = if (active) currentPlan.menuTypes - mt else currentPlan.menuTypes + mt
                                        val updatedPlan = currentPlan.copy(menuTypes = nextMeals, depotId = selectedDepotId)
                                        onUpdateConfig(config.copy(dayPlans = config.dayPlans + (editingDay to updatedPlan)))
                                    }
                                    .padding(horizontal = 6.dp)
                                    .testTag("autobook_meal_${editingDay}_$mt")
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (active) Color.White else palette.muted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) Color.White else palette.ink,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Restaurant dropdown for the day / default
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            color = palette.surface2,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clickable { if (depots.isNotEmpty()) depotMenuExpanded = true }
                                .testTag("autobook_depot_dropdown")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Restaurant,
                                        contentDescription = null,
                                        tint = palette.green,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    val label = selectedDepot?.let {
                                        if (isArabic) it.nameAr ?: it.nameFr ?: it.name
                                        else it.nameFr ?: it.nameAr ?: it.name
                                    } ?: strings.selectRestaurantLabel
                                    Text(
                                        text = BidiText.auto(label),
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDropDown,
                                    contentDescription = null,
                                    tint = palette.muted,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = depotMenuExpanded,
                            onDismissRequest = { depotMenuExpanded = false }
                        ) {
                            depots.forEach { depot ->
                                val itemLabel = if (isArabic) depot.nameAr ?: depot.nameFr ?: depot.name
                                else depot.nameFr ?: depot.nameAr ?: depot.name
                                DropdownMenuItem(
                                    text = { Text(BidiText.auto(itemLabel), color = palette.ink) },
                                    onClick = {
                                        val updatedPlan = currentPlan.copy(depotId = depot.idDepot)
                                        onUpdateConfig(
                                            config.copy(
                                                defaultDepotId = config.defaultDepotId ?: depot.idDepot,
                                                dayPlans = config.dayPlans + (editingDay to updatedPlan)
                                            )
                                        )
                                        depotMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Quick apply current day's plan to all enabled days
                    OutlinedButton(
                        onClick = {
                            val template = DayMealPlan(
                                menuTypes = currentPlan.menuTypes,
                                depotId = selectedDepotId
                            )
                            val updatedPlans = config.dayPlans.toMutableMap()
                            config.enabledDaysOfWeek.forEach { d ->
                                updatedPlans[d] = template
                            }
                            onUpdateConfig(
                                config.copy(
                                    defaultDepotId = selectedDepotId ?: config.defaultDepotId,
                                    dayPlans = updatedPlans
                                )
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.green.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = palette.greenSoft,
                            contentColor = palette.green
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("autobook_apply_all_button")
                    ) {
                        Text(
                            applyAllLabel,
                            color = palette.green,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Primary "تطبيق الأيام" CTA — persists days & time, schedules alarm, runs smart immediate check
                    val applyDaysLabel = when (lang) {
                        AppLanguage.ARABIC -> "تطبيق الأيام"
                        AppLanguage.FRENCH -> "Appliquer les jours"
                        AppLanguage.ENGLISH -> "Apply Days"
                    }
                    Button(
                        onClick = {
                            val updatedConfig = config.copy(
                                enabled = true,
                                defaultDepotId = selectedDepotId ?: config.defaultDepotId
                            )
                            onApplyDays(updatedConfig)
                            val activeDaysNames = MealAutoBookConfig.WEEK_DAYS_ORDER
                                .filter { it in updatedConfig.enabledDaysOfWeek }
                                .mapNotNull { dayLabels[it] }
                                .joinToString("، ")
                            val nextMs = MealAutoBookPlanner.nextTriggerTimeMillis(
                                updatedConfig.hour,
                                updatedConfig.minute
                            )
                            val nextTimeStr = "${MealAutoBookPlanner.formatTimestampAlgeria(nextMs)} GMT+1"
                            appliedBannerText = if (isArabic) {
                                if (activeDaysNames.isNotBlank()) {
                                    "تم تطبيق الأيام ($activeDaysNames) • الموعد القادم: $nextTimeStr"
                                } else {
                                    "تم حفظ الإعدادات • لم يتم تفعيل أي يوم بعد"
                                }
                            } else {
                                "Applied ($activeDaysNames) • Next: $nextTimeStr"
                            }
                        },
                        enabled = !isRunning,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.green,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("autobook_apply_days_button")
                    ) {
                        if (isRunning) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = applyDaysLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1
                        )
                    }

                    // Smooth animated confirmation banner after tapping "تطبيق الأيام"
                    AnimatedVisibility(visible = !appliedBannerText.isNullOrBlank()) {
                        Surface(
                            color = palette.validatedBg,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.validatedFg.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("autobook_applied_confirmation_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = palette.validatedFg,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = appliedBannerText.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.validatedFg
                                )
                            }
                        }
                    }

                    // Concise persisted status summary: last_attempt, last_result, last_booked_dates
                    val shownSummary = feedbackMessage ?: config.lastRunSummary
                    val hasStatusData = !shownSummary.isNullOrBlank() ||
                        config.lastRunTimestampMs > 0L ||
                        config.lastBookedDates.isNotEmpty()
                    if (hasStatusData) {
                        val isErr = feedbackMessage != null && feedbackIsError
                        val fg = if (isErr) palette.danger else palette.validatedFg
                        val bg = if (isErr) palette.dangerSoft else palette.validatedBg
                        Surface(
                            color = bg,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, fg.copy(alpha = 0.2f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("autobook_status_banner")
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (!shownSummary.isNullOrBlank()) {
                                    Text(
                                        text = if (isArabic) "آخر نتيجة: $shownSummary" else shownSummary,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = fg
                                    )
                                }
                                val lastTimeText = when {
                                    config.lastRunTimestampMs > 0L ->
                                        "${MealAutoBookPlanner.formatTimestampAlgeria(config.lastRunTimestampMs)} GMT+1"
                                    !config.lastAutoBookDate.isNullOrBlank() -> config.lastAutoBookDate
                                    else -> null
                                }
                                if (!lastTimeText.isNullOrBlank()) {
                                    Text(
                                        text = "${if (isArabic) "آخر محاولة" else lastRunPrefix}: ${BidiText.ltr(lastTimeText)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.muted
                                    )
                                }
                                if (config.lastBookedDates.isNotEmpty()) {
                                    Text(
                                        text = "${if (isArabic) "آخر تواريخ محجوزة" else "Last booked"}: ${BidiText.ltr(config.lastBookedDates.joinToString(", "))}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.ink
                                    )
                                }
                            }
                        }
                    }

                    // Collapsible Run Log
                    if (config.runLog.isNotEmpty()) {
                        val logTitle = when (lang) {
                            AppLanguage.ARABIC -> "سجل التشغيل (${config.runLog.size})"
                            AppLanguage.FRENCH -> "Historique (${config.runLog.size})"
                            AppLanguage.ENGLISH -> "Run log (${config.runLog.size})"
                        }
                        Surface(
                            color = palette.surface2,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clickable { logExpanded = !logExpanded }
                                        .padding(horizontal = 12.dp)
                                        .testTag("autobook_run_log_toggle")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = null,
                                            tint = palette.green,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = logTitle,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.ink
                                        )
                                    }
                                    Icon(
                                        imageVector = if (logExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = palette.muted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                AnimatedVisibility(visible = logExpanded) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                                            .testTag("autobook_run_log_list"),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        HorizontalDivider(color = palette.border, thickness = 1.dp)
                                        config.runLog.forEach { entry ->
                                            AutoBookLogRow(entry = entry, lang = lang)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoBookLogRow(
    entry: MealAutoBookLogEntry,
    lang: AppLanguage
) {
    val palette = LocalDarajaPalette.current
    val (statusLabel, pillBg, pillFg) = when (entry.status) {
        MealAutoBookExecutor.STATUS_BOOKED -> Triple(
            when (lang) {
                AppLanguage.ARABIC -> "تم الحجز"
                AppLanguage.FRENCH -> "Réservé"
                AppLanguage.ENGLISH -> "Booked"
            },
            palette.validatedBg,
            palette.validatedFg
        )
        MealAutoBookExecutor.STATUS_RETRY -> Triple(
            when (lang) {
                AppLanguage.ARABIC -> "إعادة"
                AppLanguage.FRENCH -> "Reprise"
                AppLanguage.ENGLISH -> "Retry"
            },
            palette.pendingBg,
            palette.pendingFg
        )
        MealAutoBookExecutor.STATUS_FAILED -> Triple(
            when (lang) {
                AppLanguage.ARABIC -> "فشل"
                AppLanguage.FRENCH -> "Échec"
                AppLanguage.ENGLISH -> "Failed"
            },
            palette.dangerSoft,
            palette.danger
        )
        else -> Triple(
            when (lang) {
                AppLanguage.ARABIC -> "تجاوز"
                AppLanguage.FRENCH -> "Ignoré"
                AppLanguage.ENGLISH -> "Skipped"
            },
            palette.border,
            palette.muted
        )
    }

    val triggerLabel = when (entry.trigger) {
        MealAutoBookExecutor.TRIGGER_RETRY -> if (lang == AppLanguage.ARABIC) "إعادة" else "Retry"
        MealAutoBookExecutor.TRIGGER_MANUAL -> if (lang == AppLanguage.ARABIC) "يدوي" else "Manual"
        else -> if (lang == AppLanguage.ARABIC) "تلقائي" else "Auto"
    }

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = pillBg, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = pillFg,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = triggerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted
                )
            }
            Text(
                text = BidiText.ltr("${MealAutoBookPlanner.formatTimestampAlgeria(entry.timestampMs)} GMT+1"),
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted
            )
        }
        Text(
            text = entry.message,
            style = MaterialTheme.typography.labelSmall,
            color = palette.ink,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}
