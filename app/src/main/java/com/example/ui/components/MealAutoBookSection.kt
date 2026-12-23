package com.example.ui.components

import android.app.TimePickerDialog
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.api.OnouDepot
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.meals.DayMealPlan
import com.example.meals.MealAutoBookConfig
import com.example.ui.theme.BadgeMealsBg
import com.example.ui.theme.BadgeMealsFg
import com.example.ui.theme.BadgeSettingsBg
import com.example.ui.theme.BadgeSettingsFg
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MatteCardBorder
import com.example.ui.theme.MatteDarkBorder
import com.example.ui.theme.MatteDarkPrimary
import com.example.ui.theme.MatteDarkTinted
import com.example.ui.theme.MatteHeroSurface
import com.example.ui.theme.MattePrimary
import com.example.ui.theme.MatteSecondary
import com.example.ui.theme.MatteTintedSurface
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val isArabic = lang == AppLanguage.ARABIC
    val isDark = LocalIsDarkTheme.current
    val strings = LocalDarajaStrings.current

    var editingDay by remember { mutableIntStateOf(Calendar.SUNDAY) }
    var depotMenuExpanded by remember { mutableStateOf(false) }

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
        AppLanguage.ARABIC -> "حجز تلقائي أسبوعي"
        AppLanguage.FRENCH -> "Réservation automatique hebdomadaire"
        AppLanguage.ENGLISH -> "Smart Weekly Auto-Booking"
    }
    val subtitleText = when (lang) {
        AppLanguage.ARABIC -> "نافذة 3 أيام قادمة • قبل 24 ساعة على الأقل (GMT+1)"
        AppLanguage.FRENCH -> "Fenêtre 3 jours • délai min 24h (GMT+1)"
        AppLanguage.ENGLISH -> "Rolling 3-day window • ≥24h lead time (GMT+1)"
    }
    val timeLabel = String.format(Locale.US, "%02d:%02d GMT+1", config.hour, config.minute)
    val runNowLabel = when (lang) {
        AppLanguage.ARABIC -> "تنفيذ الآن"
        AppLanguage.FRENCH -> "Exécuter maintenant"
        AppLanguage.ENGLISH -> "Run Auto-Book Now"
    }
    val applyAllLabel = when (lang) {
        AppLanguage.ARABIC -> "تطبيق على كل الأيام المحددة"
        AppLanguage.FRENCH -> "Appliquer à tous les jours actifs"
        AppLanguage.ENGLISH -> "Apply to all selected days"
    }
    val dayPlanHeader = when (lang) {
        AppLanguage.ARABIC -> "وجبات يوم ${dayLabels[editingDay]}"
        AppLanguage.FRENCH -> "Repas pour ${dayLabels[editingDay]}"
        AppLanguage.ENGLISH -> "Meals for ${dayLabels[editingDay]}"
    }
    val lastRunPrefix = when (lang) {
        AppLanguage.ARABIC -> "آخر تشغيل"
        AppLanguage.FRENCH -> "Dernier essai"
        AppLanguage.ENGLISH -> "Last run"
    }

    val currentPlan = config.planForDay(editingDay)
    val selectedDepotId = currentPlan.depotId ?: config.defaultDepotId ?: depots.firstOrNull()?.idDepot
    val selectedDepot = depots.firstOrNull { it.idDepot == selectedDepotId }

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Header + Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    MintIconBadge(
                        icon = Icons.Rounded.AutoAwesome,
                        containerSize = 44.dp,
                        iconSize = 24.dp,
                        cornerRadius = 14.dp,
                        tint = if (isDark) MatteDarkPrimary else BadgeSettingsFg,
                        backgroundColor = if (isDark) MatteDarkTinted else BadgeSettingsBg
                    )
                    Column {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = config.enabled,
                    onCheckedChange = { enabled ->
                        onUpdateConfig(
                            config.copy(
                                enabled = enabled,
                                defaultDepotId = config.defaultDepotId ?: depots.firstOrNull()?.idDepot
                            )
                        )
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = MatteHeroSurface
                    ),
                    modifier = Modifier.testTag("autobook_enabled_switch")
                )
            }

            // Daily schedule time picker + Run Now
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                    border = BorderStroke(1.dp, if (isDark) MatteDarkBorder else MatteCardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("autobook_time_picker")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = if (isDark) MatteDarkPrimary else MattePrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = BidiText.ltr(timeLabel),
                        color = if (isDark) MatteDarkPrimary else MattePrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onRunNow,
                    enabled = !isRunning,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MatteHeroSurface,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("autobook_run_now_button")
                ) {
                    if (isRunning) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(runNowLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Day-of-week selector (Sun -> Sat)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MealAutoBookConfig.WEEK_DAYS_ORDER.forEach { dow ->
                    val enabledDay = dow in config.enabledDaysOfWeek
                    val isEditing = editingDay == dow
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    enabledDay -> MatteSecondary
                                    isDark -> MatteDarkTinted
                                    else -> MatteTintedSurface
                                }
                            )
                            .border(
                                width = if (isEditing) 2.dp else 1.dp,
                                color = when {
                                    isEditing -> MatteHeroSurface
                                    enabledDay -> MatteSecondary
                                    isDark -> MatteDarkBorder
                                    else -> MatteCardBorder
                                },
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
                        Text(
                            text = dayLabels[dow].orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (enabledDay || isEditing) FontWeight.Bold else FontWeight.Medium,
                            color = if (enabledDay) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            // Toggle enabled state for the currently selected day + quick hint
            val isEditingDayEnabled = editingDay in config.enabledDaysOfWeek
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dayPlanHeader,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    color = if (isEditingDayEnabled) {
                        if (isDark) Color(0xFF19382A) else StatusSuccessBg
                    } else {
                        if (isDark) Color(0xFF3C1A1E) else StatusErrorBg
                    },
                    shape = RoundedCornerShape(14.dp),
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
                                when (lang) {
                                    AppLanguage.ARABIC -> "مفعّل ✓"
                                    AppLanguage.FRENCH -> "Actif ✓"
                                    AppLanguage.ENGLISH -> "Active ✓"
                                }
                            } else {
                                when (lang) {
                                    AppLanguage.ARABIC -> "مغلق"
                                    AppLanguage.FRENCH -> "Désactivé"
                                    AppLanguage.ENGLISH -> "Off"
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isEditingDayEnabled) {
                                if (isDark) Color(0xFF6CD3A4) else StatusSuccessFg
                            } else {
                                if (isDark) Color(0xFFE58288) else StatusErrorFg
                            }
                        )
                    }
                }
            }

            // Meal selection for currently editing day (1=Breakfast, 2=Lunch, 3=Dinner)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    1 to strings.mealBreakfast,
                    2 to strings.mealLunch,
                    3 to strings.mealDinner
                ).forEach { (mt, label) ->
                    val active = mt in currentPlan.menuTypes
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    active -> MatteHeroSurface
                                    isDark -> MatteDarkTinted
                                    else -> MatteTintedSurface
                                }
                            )
                            .border(
                                1.dp,
                                when {
                                    active -> MatteHeroSurface
                                    isDark -> MatteDarkBorder
                                    else -> MatteCardBorder
                                },
                                RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                val nextMeals = if (active) currentPlan.menuTypes - mt else currentPlan.menuTypes + mt
                                val updatedPlan = currentPlan.copy(menuTypes = nextMeals, depotId = selectedDepotId)
                                onUpdateConfig(config.copy(dayPlans = config.dayPlans + (editingDay to updatedPlan)))
                            }
                            .testTag("autobook_meal_${editingDay}_$mt")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Restaurant dropdown for the day / default
            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = if (isDark) MatteDarkTinted else MatteTintedSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (isDark) MatteDarkBorder else MatteCardBorder),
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
                                tint = if (isDark) Color(0xFFE8A472) else BadgeMealsFg,
                                modifier = Modifier.size(20.dp)
                            )
                            val label = selectedDepot?.let {
                                if (isArabic) it.nameAr ?: it.nameFr ?: it.name
                                else it.nameFr ?: it.nameAr ?: it.name
                            } ?: strings.selectRestaurantLabel
                            Text(
                                text = BidiText.auto(label),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            text = { Text(BidiText.auto(itemLabel)) },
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

            // Quick apply current day's meal+restaurant plan to all enabled days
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
                border = BorderStroke(1.dp, if (isDark) MatteDarkBorder else MatteCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("autobook_apply_all_button")
            ) {
                Text(
                    applyAllLabel,
                    color = if (isDark) MatteDarkPrimary else MattePrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Status / Feedback
            val shownSummary = feedbackMessage ?: config.lastRunSummary
            if (!shownSummary.isNullOrBlank()) {
                val isErr = feedbackMessage != null && feedbackIsError
                val fg = if (isErr) {
                    if (isDark) Color(0xFFE58288) else StatusErrorFg
                } else {
                    if (isDark) Color(0xFF6CD3A4) else StatusSuccessFg
                }
                val bg = if (isErr) {
                    if (isDark) Color(0xFF3C1A1E) else StatusErrorBg
                } else {
                    if (isDark) Color(0xFF19382A) else StatusSuccessBg
                }
                Surface(
                    color = bg,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("autobook_status_banner")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = shownSummary,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = fg
                        )
                        if (!config.lastAutoBookDate.isNullOrBlank()) {
                            Text(
                                text = "$lastRunPrefix: ${BidiText.ltr(config.lastAutoBookDate)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
