package com.example.ui.components

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FreeBreakfast
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.api.OnouDepot
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.meals.MealAutoBookConfig
import com.example.meals.MealAutoBookPlanner
import com.example.security.EncryptedAcademicCache
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

private sealed class AutoBookModalState {
    data class Activated(
        val timeText: String,
        val activeDaysCount: Int,
        val isUpdate: Boolean
    ) : AutoBookModalState()

    data class Error(
        val reason: String,
        val fixLabel: String? = null,
        val onFix: (() -> Unit)? = null
    ) : AutoBookModalState()

    data object Disabled : AutoBookModalState()
}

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
    onDisplayedDepotChanged: (Int?) -> Unit = {},
    onUserSelectedDepot: (Int) -> Unit = {},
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
    var modalState by remember { mutableStateOf<AutoBookModalState?>(null) }
    var modalAnimKey by remember { mutableIntStateOf(0) }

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

    var showAutoBookPermDialog by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsGranted = DarajaPermissionHelper.isNotificationGranted(context)
                exactAlarmAllowed = DarajaPermissionHelper.isExactAlarmAllowed(context)
                batteryUnrestricted = DarajaPermissionHelper.isBatteryUnrestricted(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        val missingAny = !notificationsGranted || !exactAlarmAllowed || !batteryUnrestricted
        if (missingAny && DarajaPermissionHelper.shouldShowPeriodicReminder(context, "autobook_perms", 6L * 3600_000L)) {
            DarajaPermissionHelper.markPeriodicReminderShown(context, "autobook_perms")
            showAutoBookPermDialog = true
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

    val currentPlan = config.planForDay(editingDay)
    val selectedDepotId = currentPlan.depotId ?: config.defaultDepotId ?: depots.firstOrNull()?.idDepot
    val selectedDepot = depots.firstOrNull { it.idDepot == selectedDepotId }
    LaunchedEffect(selectedDepotId) {
        onDisplayedDepotChanged(selectedDepotId)
    }
    val timeLabel = String.format(Locale.US, "%02d:%02d", config.hour, config.minute)
    val nextRunFormatted = remember(config.enabled, config.hour, config.minute) {
        val nextMs = MealAutoBookPlanner.nextTriggerTimeMillis(config.hour, config.minute)
        MealAutoBookPlanner.formatTimestampAlgeria(nextMs)
    }

    val primaryButtonLabel = when {
        config.enabled && isArabic -> "حفظ التعديلات"
        isArabic -> "تأكيد وتفعيل الحجز التلقائي"
        config.enabled && lang == AppLanguage.FRENCH -> "Enregistrer"
        lang == AppLanguage.FRENCH -> "Activer la réservation auto"
        config.enabled -> "Save Changes"
        else -> "Confirm & Activate"
    }

    val missingAlarmPerm = !exactAlarmAllowed
    val missingBatteryPerm = !batteryUnrestricted

    GlassCard(
        cornerRadius = 24.dp,
        contentPadding = 16.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // 1. Compact Header + Master Auto-Booking ON/OFF Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !alwaysExpanded) { expanded = !expanded },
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
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (config.enabled) palette.greenSoft else palette.surface2)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (config.enabled) palette.green else palette.muted,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "الحجز التلقائي"
                            AppLanguage.FRENCH -> "Réservation auto"
                            AppLanguage.ENGLISH -> "Auto-Booking"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Switch(
                        checked = config.enabled,
                        onCheckedChange = { turnOn ->
                            if (turnOn) {
                                val missingNotif = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted
                                val missingAlarm = !DarajaPermissionHelper.isExactAlarmAllowed(context)
                                val missingBattery = !DarajaPermissionHelper.isBatteryUnrestricted(context)
                                if (missingNotif || missingAlarm || missingBattery) {
                                    showAutoBookPermDialog = true
                                }
                                expanded = true
                                val hasToken = runCatching {
                                    !EncryptedAcademicCache(context).getToken().isNullOrBlank()
                                }.getOrDefault(false)
                                when {
                                    !hasToken -> {
                                        modalAnimKey++
                                        modalState = AutoBookModalState.Error(
                                            reason = if (isArabic) "يرجى تسجيل الدخول إلى حسابك أولاً." else "Please sign in first."
                                        )
                                    }
                                    config.enabledDaysOfWeek.isEmpty() -> {
                                        modalAnimKey++
                                        modalState = AutoBookModalState.Error(
                                            reason = if (isArabic) "اختر يوماً واحداً على الأقل قبل التفعيل." else "Select at least one day first."
                                        )
                                    }
                                    !DarajaPermissionHelper.isExactAlarmAllowed(context) -> {
                                        modalAnimKey++
                                        modalState = AutoBookModalState.Error(
                                            reason = if (isArabic) "فعّل صلاحية المنبّه الدقيق ليعمل الحجز في وقته." else "Enable exact alarm permission to run on time.",
                                            fixLabel = if (isArabic) "فتح الإعدادات" else "Open Settings",
                                            onFix = { DarajaPermissionHelper.openExactAlarmSettings(context) }
                                        )
                                    }
                                    else -> {
                                        val updated = config.copy(
                                            enabled = true,
                                            defaultDepotId = config.defaultDepotId ?: depots.firstOrNull()?.idDepot
                                        )
                                        onUpdateConfig(updated)
                                        modalAnimKey++
                                        modalState = AutoBookModalState.Activated(
                                            timeText = timeLabel,
                                            activeDaysCount = updated.enabledDaysOfWeek.size,
                                            isUpdate = false
                                        )
                                    }
                                }
                            } else {
                                onUpdateConfig(config.copy(enabled = false))
                                modalAnimKey++
                                modalState = AutoBookModalState.Disabled
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = palette.green,
                            uncheckedBorderColor = palette.border,
                            uncheckedTrackColor = palette.surface2
                        ),
                        modifier = Modifier.testTag("autobook_enabled_switch")
                    )
                    if (!alwaysExpanded) {
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = palette.muted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = alwaysExpanded || expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // 2. Weekday Selector Chips (الأحد – السبت)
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
                                            val updatedDays = if (enabledDay) {
                                                config.enabledDaysOfWeek - dow
                                            } else {
                                                config.enabledDaysOfWeek + dow
                                            }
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

                    // 3. Scheduled Booking Time Selector (HH:mm)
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
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isArabic) "وقت الحجز اليومي: ${BidiText.ltr(timeLabel)}" else BidiText.ltr(timeLabel),
                            color = palette.ink,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }

                    // 4. Meal & Restaurant Selection (for current booking flow)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "وجبات ${dayLabels[editingDay]}"
                                    AppLanguage.FRENCH -> "Repas • ${dayLabels[editingDay]}"
                                    AppLanguage.ENGLISH -> "Meals • ${dayLabels[editingDay]}"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            val isEditingDayEnabled = editingDay in config.enabledDaysOfWeek
                            Surface(
                                color = if (isEditingDayEnabled) palette.validatedBg else palette.surface2,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isEditingDayEnabled) palette.validatedFg.copy(alpha = 0.25f) else palette.border
                                ),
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
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = if (isEditingDayEnabled) {
                                            if (isArabic) "مفعّل" else "On"
                                        } else {
                                            if (isArabic) "متوقف" else "Off"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isEditingDayEnabled) palette.validatedFg else palette.muted
                                    )
                                }
                            }
                        }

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
                                            val nextMeals = if (active) {
                                                currentPlan.menuTypes - mt
                                            } else {
                                                currentPlan.menuTypes + mt
                                            }
                                            val updatedPlan = currentPlan.copy(
                                                menuTypes = nextMeals,
                                                depotId = selectedDepotId
                                            )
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

                        if (depots.isNotEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    color = palette.surface2,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clickable { depotMenuExpanded = true }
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
                                                modifier = Modifier.size(18.dp)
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
                                            modifier = Modifier.size(22.dp)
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
                                                onUserSelectedDepot(depot.idDepot)
                                                depotMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 5. Concise Single-Line Status Indicator (+ tiny inline warning pill ONLY if permission missing)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (config.enabled) palette.greenSoft else palette.surface2)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (config.enabled) palette.validatedFg else palette.muted.copy(alpha = 0.45f))
                            )
                            Text(
                                text = if (config.enabled) {
                                    if (isArabic) "الفحص القادم: ${BidiText.ltr(nextRunFormatted)}"
                                    else "Next: ${BidiText.ltr(nextRunFormatted)}"
                                } else {
                                    if (isArabic) "غير مفعّل" else "Inactive"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (config.enabled) palette.ink else palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (missingAlarmPerm || missingBatteryPerm) {
                            Surface(
                                color = palette.pendingBg,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, palette.pendingFg.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .clickable {
                                        if (missingAlarmPerm) {
                                            DarajaPermissionHelper.openExactAlarmSettings(context)
                                        } else {
                                            DarajaPermissionHelper.openBatteryOptimizationSettings(context)
                                        }
                                    }
                                    .testTag("autobook_permission_warning_pill")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = palette.pendingFg,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = when {
                                            missingAlarmPerm && isArabic -> "إذن المنبّه"
                                            missingAlarmPerm -> "Alarm"
                                            isArabic -> "البطارية"
                                            else -> "Battery"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.pendingFg,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // 6. Primary Action Button: "تأكيد وتفعيل الحجز التلقائي" / "حفظ التعديلات"
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            val hasToken = runCatching {
                                !EncryptedAcademicCache(context).getToken().isNullOrBlank()
                            }.getOrDefault(false)
                            val wasEnabled = config.enabled
                            when {
                                !hasToken -> {
                                    modalAnimKey++
                                    modalState = AutoBookModalState.Error(
                                        reason = if (isArabic) "يرجى تسجيل الدخول إلى حساب PROGRES أولاً." else "Please sign in to PROGRES first."
                                    )
                                }
                                config.enabledDaysOfWeek.isEmpty() -> {
                                    modalAnimKey++
                                    modalState = AutoBookModalState.Error(
                                        reason = if (isArabic) "اختر يوماً واحداً على الأقل لتفعيل الحجز." else "Select at least one weekday first."
                                    )
                                }
                                !DarajaPermissionHelper.isExactAlarmAllowed(context) -> {
                                    modalAnimKey++
                                    modalState = AutoBookModalState.Error(
                                        reason = if (isArabic) "صلاحية المنبّه الدقيق غير مفعّلة لضمان الحجز في وقته." else "Exact alarm permission is required.",
                                        fixLabel = if (isArabic) "تفعيل الإذن" else "Enable Permission",
                                        onFix = { DarajaPermissionHelper.openExactAlarmSettings(context) }
                                    )
                                }
                                else -> {
                                    val updated = config.copy(
                                        enabled = true,
                                        defaultDepotId = selectedDepotId ?: config.defaultDepotId
                                    )
                                    onApplyDays(updated)
                                    modalAnimKey++
                                    modalState = AutoBookModalState.Activated(
                                        timeText = String.format(Locale.US, "%02d:%02d", updated.hour, updated.minute),
                                        activeDaysCount = updated.enabledDaysOfWeek.size,
                                        isUpdate = wasEnabled
                                    )
                                }
                            }
                        },
                        enabled = !isRunning,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.green,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("autobook_confirm_activate_button")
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
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = primaryButtonLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    val activeModal = modalState
    if (activeModal != null) {
        AutoBookConfirmationModal(
            state = activeModal,
            animationKey = modalAnimKey,
            isArabic = isArabic,
            onDismiss = { modalState = null }
        )
    }

    if (showAutoBookPermDialog) {
        val missingNotif = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted
        val missingAlarm = !exactAlarmAllowed
        val missingBattery = !batteryUnrestricted
        if (missingNotif || missingAlarm || missingBattery) {
            val missingLabels = buildList {
                if (missingNotif) add(if (isArabic) "الإشعارات" else "Notifications")
                if (missingAlarm) add(if (isArabic) "المنبّهات الدقيقة" else "Exact Alarms")
                if (missingBattery) add(if (isArabic) "إلغاء قيود البطارية" else "Unrestricted Battery")
            }
            val title = when (lang) {
                AppLanguage.ARABIC -> "صلاحيات الحجز التلقائي"
                AppLanguage.FRENCH -> "Permissions de réservation auto"
                AppLanguage.ENGLISH -> "Auto-Booking Permissions"
            }
            val body = when (lang) {
                AppLanguage.ARABIC -> "لضمان عمل الحجز التلقائي في وقته المحدد حتى عند إغلاق التطبيق، يرجى تفعيل: ${missingLabels.joinToString("، ")}."
                AppLanguage.FRENCH -> "Pour garantir la réservation à l'heure même application fermée, activez : ${missingLabels.joinToString(", ")}."
                AppLanguage.ENGLISH -> "To ensure Auto-Booking runs on time even when closed, please enable: ${missingLabels.joinToString(", ")}."
            }
            val confirmLabel = when {
                missingNotif -> if (isArabic) "السماح بالإشعارات" else "Allow Notifications"
                missingAlarm -> if (isArabic) "تفعيل المنبّه الدقيق" else "Enable Exact Alarm"
                else -> if (isArabic) "إلغاء قيود البطارية" else "Disable Battery Restriction"
            }
            ContextualPermissionDialog(
                title = title,
                message = body,
                confirmLabel = confirmLabel,
                dismissLabel = if (isArabic) "لاحقاً" else "Later",
                icon = Icons.Rounded.WarningAmber,
                onConfirm = {
                    showAutoBookPermDialog = false
                    when {
                        missingNotif -> notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        missingAlarm -> DarajaPermissionHelper.openExactAlarmSettings(context)
                        else -> DarajaPermissionHelper.openBatteryOptimizationSettings(context)
                    }
                },
                onDismiss = { showAutoBookPermDialog = false }
            )
        } else {
            showAutoBookPermDialog = false
        }
    }
}

@Composable
private fun AutoBookConfirmationModal(
    state: AutoBookModalState,
    animationKey: Int,
    isArabic: Boolean,
    onDismiss: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val scaleAnim = remember(animationKey) { Animatable(0.84f) }
    val alphaAnim = remember(animationKey) { Animatable(0f) }

    LaunchedEffect(animationKey, state) {
        scaleAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.65f,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }
    LaunchedEffect(animationKey, state) {
        alphaAnim.animateTo(1f)
    }

    // Auto-dismiss for activated and disabled confirmations
    LaunchedEffect(animationKey, state) {
        when (state) {
            is AutoBookModalState.Activated -> {
                delay(3500L)
                onDismiss()
            }
            is AutoBookModalState.Disabled -> {
                delay(2400L)
                onDismiss()
            }
            is AutoBookModalState.Error -> Unit
        }
    }

    val accentColor = when (state) {
        is AutoBookModalState.Activated -> palette.validatedFg
        is AutoBookModalState.Error -> palette.pendingFg
        is AutoBookModalState.Disabled -> palette.muted
    }
    val softBg = when (state) {
        is AutoBookModalState.Activated -> palette.validatedBg
        is AutoBookModalState.Error -> palette.pendingBg
        is AutoBookModalState.Disabled -> palette.surface2
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = palette.surface.copy(alpha = 1f),
            border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.35f)),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .scale(scaleAnim.value)
                .alpha(alphaAnim.value)
                .testTag("autobook_confirmation_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Animated Daraja stepped-stairs logo with subtle status badge
                Box(contentAlignment = Alignment.Center) {
                    DarajaLogoMark(
                        size = 86.dp,
                        animated = true,
                        showHalo = state is AutoBookModalState.Activated,
                        showSheen = state is AutoBookModalState.Activated,
                        animationKey = animationKey
                    )
                    val badgeIcon = when (state) {
                        is AutoBookModalState.Activated -> Icons.Rounded.CheckCircle
                        is AutoBookModalState.Error -> Icons.Rounded.ErrorOutline
                        is AutoBookModalState.Disabled -> Icons.Rounded.PauseCircle
                    }
                    Surface(
                        shape = CircleShape,
                        color = palette.surface.copy(alpha = 1f),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 6.dp, y = 4.dp)
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier
                                .padding(3.dp)
                                .size(22.dp)
                        )
                    }
                }

                when (state) {
                    is AutoBookModalState.Activated -> {
                        Text(
                            text = if (isArabic) "تم تفعيل الحجز التلقائي بنجاح" else "Auto-Booking Activated",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink,
                            textAlign = TextAlign.Center
                        )
                        Surface(
                            color = softBg,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = if (isArabic) {
                                    "الساعة ${BidiText.ltr(state.timeText)} • ${state.activeDaysCount} أيام"
                                } else {
                                    "${BidiText.ltr(state.timeText)} • ${state.activeDaysCount} days"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.green,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("autobook_modal_ok_button")
                        ) {
                            Text(
                                text = if (isArabic) "تم" else "Done",
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    is AutoBookModalState.Error -> {
                        Text(
                            text = if (isArabic) "تعذّر تفعيل الحجز التلقائي" else "Could Not Activate",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = state.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted,
                            textAlign = TextAlign.Center
                        )
                        if (state.fixLabel != null && state.onFix != null) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    state.onFix.invoke()
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentColor,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("autobook_modal_fix_button")
                            ) {
                                Text(text = state.fixLabel, fontWeight = FontWeight.ExtraBold)
                            }
                        } else {
                            Button(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentColor,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("autobook_modal_ok_button")
                            ) {
                                Text(
                                    text = if (isArabic) "حسناً" else "OK",
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    is AutoBookModalState.Disabled -> {
                        Text(
                            text = if (isArabic) "تم إيقاف الحجز التلقائي" else "Auto-Booking Disabled",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
