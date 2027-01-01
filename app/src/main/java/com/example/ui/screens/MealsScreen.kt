package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FreeBreakfast
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.api.MealReservation
import com.example.R
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.meals.MealAutoBookConfig
import com.example.ui.components.AuroraStateIllustration
import com.example.ui.components.DarajaLoadingSkeleton
import com.example.ui.components.Daraja3DPngIcon
import com.example.ui.components.GlassCard
import com.example.ui.components.MealAutoBookSection
import com.example.ui.components.QrCodeCanvas
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import com.example.viewmodel.DarajaUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private data class BookableDay(
    val iso: String,
    val weekdayName: String,
    val shortDate: String
)

@Composable
fun MealsScreen(
    uiState: DarajaUiState,
    onBack: () -> Unit,
    onLoadMeals: () -> Unit,
    onReserveMeals: (List<Triple<String, Int, Int>>) -> Unit,
    onCancelMeal: (String) -> Unit,
    onClearFeedback: () -> Unit,
    onUpdateAutoBookConfig: (MealAutoBookConfig) -> Unit = {},
    onApplyAutoBookDays: (MealAutoBookConfig) -> Unit = onUpdateAutoBookConfig,
    onRunAutoBookNow: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val strings = LocalDarajaStrings.current
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    val isArabic = lang == AppLanguage.ARABIC

    // Supports resident AND external non-resident students (residence = null with wilaya / depots)
    val hasWilayaOrResidence = !uiState.wilayaInscription?.wilayaCode.isNullOrBlank() ||
        uiState.accommodations.any {
            !it.wilayaId.isNullOrBlank() ||
                !it.wilayaCode.isNullOrBlank() ||
                !it.idResidance.isNullOrBlank() ||
                !it.residenceCode.isNullOrBlank()
        } ||
        uiState.onouDepots.isNotEmpty()

    LaunchedEffect(Unit) {
        onLoadMeals()
    }

    // Strictly tomorrow (today + 1) through today + 3 in Algeria time (GMT+1). NEVER display today.
    val availableDates = remember(lang) {
        val tz = TimeZone.getTimeZone("GMT+1")
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
        val shortFmt = SimpleDateFormat("dd/MM", Locale.US).apply { timeZone = tz }
        val cal = Calendar.getInstance(tz)
        List(3) { index ->
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, index + 1)
            val dow = c.get(Calendar.DAY_OF_WEEK)
            val weekday = when (lang) {
                AppLanguage.ARABIC -> when (dow) {
                    Calendar.SUNDAY -> "الأحد"
                    Calendar.MONDAY -> "الإثنين"
                    Calendar.TUESDAY -> "الثلاثاء"
                    Calendar.WEDNESDAY -> "الأربعاء"
                    Calendar.THURSDAY -> "الخميس"
                    Calendar.FRIDAY -> "الجمعة"
                    Calendar.SATURDAY -> "السبت"
                    else -> ""
                }
                AppLanguage.FRENCH -> SimpleDateFormat("EEE", Locale.FRENCH).apply { timeZone = tz }.format(c.time)
                AppLanguage.ENGLISH -> SimpleDateFormat("EEE", Locale.ENGLISH).apply { timeZone = tz }.format(c.time)
            }
            BookableDay(
                iso = isoFmt.format(c.time),
                weekdayName = weekday,
                shortDate = shortFmt.format(c.time)
            )
        }
    }

    var activeSection by rememberSaveable { mutableIntStateOf(0) } // 0 = Book, 1 = Reservations
    var selectedDates by remember { mutableStateOf(setOf(availableDates.first().iso)) }
    var selectedMealTypes by remember { mutableStateOf(setOf(2)) } // Lunch default
    var selectedDepotId by rememberSaveable { mutableStateOf<Int?>(null) }
    var autoBookDisplayedDepotId by remember { mutableStateOf<Int?>(null) }
    var depotMenuExpanded by remember { mutableStateOf(false) }

    var ticketReservation by remember { mutableStateOf<MealReservation?>(null) }
    var pendingCancelReservation by remember { mutableStateOf<MealReservation?>(null) }

    val selectedDepot = remember(uiState.onouDepots, selectedDepotId, uiState.mealAutoBookConfig.defaultDepotId) {
        val preferredId = selectedDepotId ?: uiState.mealAutoBookConfig.defaultDepotId
        uiState.onouDepots.firstOrNull { it.idDepot == preferredId }
            ?: uiState.onouDepots.firstOrNull()
    }

    val summaryDepot = remember(
        activeSection,
        uiState.onouDepots,
        selectedDepot,
        autoBookDisplayedDepotId,
        uiState.mealAutoBookConfig.defaultDepotId
    ) {
        if (activeSection == 1) {
            val autoId = autoBookDisplayedDepotId ?: uiState.mealAutoBookConfig.defaultDepotId
            uiState.onouDepots.firstOrNull { it.idDepot == autoId } ?: selectedDepot
        } else {
            selectedDepot
        }
    }

    val upcomingCount = remember(uiState.mealReservations, availableDates) {
        val tomorrowIso = availableDates.first().iso
        uiState.mealReservations.count { it.dateReserve >= tomorrowIso || it.canDelete }
    }

    fun mealTypeLabel(type: Int): String = when (type) {
        1 -> strings.mealBreakfast
        2 -> strings.mealLunch
        3 -> strings.mealDinner
        else -> strings.mealLunch
    }

    fun mealVisuals(type: Int): Triple<ImageVector, Color, Color> = when (type) {
        1 -> Triple(Icons.Rounded.FreeBreakfast, palette.amberFg, palette.amberBg)
        3 -> Triple(Icons.Rounded.NightsStay, palette.skyFg, palette.skyBg)
        else -> Triple(Icons.Rounded.Restaurant, palette.green, palette.greenSoft)
    }

    val selectedDepotName = selectedDepot?.let {
        if (isArabic) it.nameAr ?: it.nameFr ?: it.name
        else it.nameFr ?: it.nameAr ?: it.name
    } ?: when (lang) {
        AppLanguage.ARABIC -> "اختر مطعماً"
        AppLanguage.FRENCH -> "Choisir"
        AppLanguage.ENGLISH -> "Select"
    }

    val summaryDepotName = summaryDepot?.let {
        if (isArabic) it.nameAr ?: it.nameFr ?: it.name
        else it.nameFr ?: it.nameAr ?: it.name
    } ?: when (lang) {
        AppLanguage.ARABIC -> "اختر مطعماً"
        AppLanguage.FRENCH -> "Choisir"
        AppLanguage.ENGLISH -> "Select"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("meals_back_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surface)
                            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.backButtonLabel,
                            tint = palette.ink,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = strings.mealsTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink
                    )
                    Text(
                        text = strings.mealsSubtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.muted
                    )
                }
            }
            IconButton(
                onClick = onLoadMeals,
                modifier = Modifier.testTag("meals_refresh_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surface)
                        .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(14.dp))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = strings.refreshData,
                        tint = palette.green,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        // Top Status Summary Card (3 compact icon tiles)
        GlassCard(
            cornerRadius = 22.dp,
            contentPadding = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("meals_status_summary_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Tile 1: Upcoming booked count
                MealsSummaryTile(
                    icon = Icons.Rounded.ConfirmationNumber,
                    iconTint = palette.green,
                    iconBg = palette.greenSoft,
                    label = when (lang) {
                        AppLanguage.ARABIC -> "القادمة"
                        AppLanguage.FRENCH -> "À venir"
                        AppLanguage.ENGLISH -> "Upcoming"
                    },
                    value = "$upcomingCount",
                    modifier = Modifier.weight(1f)
                )

                // Tile 2: Selected restaurant
                MealsSummaryTile(
                    icon = Icons.Rounded.Restaurant,
                    iconTint = palette.amberFg,
                    iconBg = palette.amberBg,
                    label = when (lang) {
                        AppLanguage.ARABIC -> "المطعم"
                        AppLanguage.FRENCH -> "Resto"
                        AppLanguage.ENGLISH -> "Depot"
                    },
                    value = BidiText.auto(summaryDepotName),
                    modifier = Modifier.weight(1.35f)
                )

                // Tile 3: Auto-book status dot
                val autoOn = uiState.mealAutoBookConfig.enabled
                MealsSummaryTile(
                    icon = Icons.Rounded.AutoAwesome,
                    iconTint = if (autoOn) palette.validatedFg else palette.muted,
                    iconBg = if (autoOn) palette.validatedBg else palette.surface2,
                    label = when (lang) {
                        AppLanguage.ARABIC -> "التلقائي"
                        AppLanguage.FRENCH -> "Auto"
                        AppLanguage.ENGLISH -> "Auto"
                    },
                    value = if (autoOn) {
                        when (lang) {
                            AppLanguage.ARABIC -> "مفعّل"
                            AppLanguage.FRENCH -> "Actif"
                            AppLanguage.ENGLISH -> "On"
                        }
                    } else {
                        when (lang) {
                            AppLanguage.ARABIC -> "متوقف"
                            AppLanguage.FRENCH -> "Off"
                            AppLanguage.ENGLISH -> "Off"
                        }
                    },
                    statusDotColor = if (autoOn) palette.validatedFg else palette.muted.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Explicit error banner
        val mealsError = uiState.mealsErrorMessage
        if (!mealsError.isNullOrBlank()) {
            Surface(
                color = palette.dangerSoft,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("meals_error_banner")
            ) {
                Text(
                    text = BidiText.ltr(mealsError),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.danger,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Feedback banner
        val feedbackKey = uiState.mealFeedbackMessage
        if (feedbackKey != null) {
            val isErr = uiState.mealFeedbackIsError
            val fg = if (isErr) palette.danger else palette.validatedFg
            val bg = if (isErr) palette.dangerSoft else palette.validatedBg
            val msg = when (feedbackKey) {
                "meal_reserved" -> strings.mealReservedSuccess
                "meal_cancelled" -> strings.mealCancelledSuccess
                else -> strings.mealActionFailed
            }
            Surface(
                color = bg,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, fg.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClearFeedback() }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isErr) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = fg
                    )
                }
            }
        }

        // Two prominent side-by-side cards: الحجز اليدوي | الحجز التلقائي
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val isManualSelected = activeSection == 0
            val isAutoSelected = activeSection == 1

            com.example.ui.components.DarajaGlassCard(
                cornerRadius = 22.dp,
                contentPadding = 0.dp,
                backgroundColorOverride = if (isManualSelected) palette.greenSoft else palette.surface,
                borderColorOverride = if (isManualSelected) palette.green else palette.border,
                onClick = { activeSection = 0 },
                modifier = Modifier
                    .weight(1f)
                    .testTag("meals_mode_manual_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Daraja3DPngIcon(
                        resId = R.drawable.ic_3d_dining,
                        size = 48.dp
                    )
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "الحجز اليدوي"
                            AppLanguage.FRENCH -> "Réservation manuelle"
                            AppLanguage.ENGLISH -> "Manual Booking"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isManualSelected) palette.green else palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "اختر الأيام والوجبات"
                            AppLanguage.FRENCH -> "J+1 à J+3"
                            AppLanguage.ENGLISH -> "Pick days & meals"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            com.example.ui.components.DarajaGlassCard(
                cornerRadius = 22.dp,
                contentPadding = 0.dp,
                backgroundColorOverride = if (isAutoSelected) palette.greenSoft else palette.surface,
                borderColorOverride = if (isAutoSelected) palette.green else palette.border,
                onClick = { activeSection = 1 },
                modifier = Modifier
                    .weight(1f)
                    .testTag("meals_mode_auto_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Daraja3DPngIcon(
                        resId = R.drawable.ic_3d_auto_booking,
                        size = 48.dp
                    )
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "الحجز التلقائي"
                            AppLanguage.FRENCH -> "Réservation auto"
                            AppLanguage.ENGLISH -> "Auto-Booking"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isAutoSelected) palette.green else palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (uiState.mealAutoBookConfig.enabled) {
                            if (isArabic) "مفعّل • ${uiState.mealAutoBookConfig.enabledDaysOfWeek.size} أيام" else "Active • ${uiState.mealAutoBookConfig.enabledDaysOfWeek.size}d"
                        } else {
                            when (lang) {
                                AppLanguage.ARABIC -> "جدولة أسبوعية تلقائية"
                                AppLanguage.FRENCH -> "Planning hebdo"
                                AppLanguage.ENGLISH -> "Weekly schedule"
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.mealAutoBookConfig.enabled) palette.validatedFg else palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Dedicated view: Auto-Booking
        if (activeSection == 1) {
            MealAutoBookSection(
                config = uiState.mealAutoBookConfig,
                depots = uiState.onouDepots,
                isRunning = uiState.isAutoBookRunning,
                feedbackMessage = uiState.autoBookFeedbackMessage,
                feedbackIsError = uiState.autoBookFeedbackIsError,
                onUpdateConfig = onUpdateAutoBookConfig,
                onApplyDays = onApplyAutoBookDays,
                onDisplayedDepotChanged = { autoBookDisplayedDepotId = it },
                onUserSelectedDepot = { selectedDepotId = it },
                onRunNow = onRunAutoBookNow,
                alwaysExpanded = true
            )
        }

        // Dedicated view: Manual Booking
        if (activeSection == 0) {
            if (!hasWilayaOrResidence) {
                AuroraStateIllustration(
                    title = strings.noResidenceForMeals,
                    accentColor = palette.amberFg,
                    badgeBgColor = palette.amberBg
                )
            } else {
                // Main Icon-Driven Booking Card
                GlassCard(
                    cornerRadius = 24.dp,
                    contentPadding = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        // 1. Day Picker (Strictly today + 1 to today + 3 in GMT+1 — never show today)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.selectDateLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(palette.surface2)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = palette.muted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.ARABIC -> "قبل 24 ساعة"
                                            AppLanguage.FRENCH -> "J+1 à J+3"
                                            AppLanguage.ENGLISH -> "+24h window"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.muted
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                availableDates.forEach { day ->
                                    val active = day.iso in selectedDates
                                    val hasBookingOnDay = uiState.mealReservations.any {
                                        it.dateReserve.startsWith(day.iso) && it.menuType in selectedMealTypes
                                    }
                                    val badgeFg = if (hasBookingOnDay) palette.skyFg else palette.validatedFg
                                    val badgeBg = if (hasBookingOnDay) palette.skyBg else palette.validatedBg

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(if (active) palette.green else palette.surface2)
                                            .border(
                                                width = if (active) 1.5.dp else 1.dp,
                                                color = if (active) palette.green else palette.border,
                                                shape = RoundedCornerShape(18.dp)
                                            )
                                            .clickable {
                                                selectedDates = if (active && selectedDates.size > 1) {
                                                    selectedDates - day.iso
                                                } else {
                                                    selectedDates + day.iso
                                                }
                                            }
                                            .padding(vertical = 10.dp, horizontal = 6.dp)
                                            .testTag("meal_date_${day.iso}")
                                    ) {
                                        Text(
                                            text = day.weekdayName,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (active) Color.White else palette.ink,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = BidiText.ltr(day.shortDate),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (active) Color.White.copy(alpha = 0.88f) else palette.muted,
                                            maxLines = 1
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(if (active) Color.White.copy(alpha = 0.22f) else badgeBg)
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = if (hasBookingOnDay) {
                                                    if (isArabic) "محجوز" else "Réservé"
                                                } else {
                                                    if (isArabic) "متاح" else "Dispo"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (active) Color.White else badgeFg,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 2. Meal Type Selector Cards (Breakfast / Lunch / Dinner with tinted icon badges & checkmarks)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "اختر الوجبات"
                                    AppLanguage.FRENCH -> "Choisir les repas"
                                    AppLanguage.ENGLISH -> "Select Meals"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(1, 2, 3).forEach { menuType ->
                                    val active = menuType in selectedMealTypes
                                    val (icon, tint, softBg) = mealVisuals(menuType)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(if (active) tint.copy(alpha = 0.12f) else palette.surface2)
                                            .border(
                                                width = if (active) 2.dp else 1.dp,
                                                color = if (active) tint else palette.border,
                                                shape = RoundedCornerShape(18.dp)
                                            )
                                            .clickable {
                                                selectedMealTypes = if (active && selectedMealTypes.size > 1) {
                                                    selectedMealTypes - menuType
                                                } else {
                                                    selectedMealTypes + menuType
                                                }
                                            }
                                            .padding(vertical = 12.dp, horizontal = 6.dp)
                                            .testTag("meal_type_$menuType")
                                    ) {
                                        if (active) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(tint)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(RoundedCornerShape(13.dp))
                                                    .background(softBg)
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = null,
                                                    tint = tint,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            Text(
                                                text = mealTypeLabel(menuType),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold
                                                ),
                                                color = palette.ink,
                                                maxLines = 1,
                                                textAlign = TextAlign.Center,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 3. Restaurant Dropdown
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = strings.selectRestaurantLabel,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    color = palette.surface2,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .clickable {
                                            if (uiState.onouDepots.isNotEmpty()) depotMenuExpanded = true
                                        }
                                        .testTag("meal_depot_dropdown")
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
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(palette.greenSoft)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Restaurant,
                                                    contentDescription = null,
                                                    tint = palette.green,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                            Text(
                                                text = BidiText.auto(selectedDepotName),
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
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
                                    uiState.onouDepots.forEach { depot ->
                                        val itemLabel = if (isArabic) depot.nameAr ?: depot.nameFr ?: depot.name
                                        else depot.nameFr ?: depot.nameAr ?: depot.name
                                        DropdownMenuItem(
                                            text = { Text(BidiText.auto(itemLabel), color = palette.ink) },
                                            onClick = {
                                                selectedDepotId = depot.idDepot
                                                depotMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // 4. Primary Reserve Button
                        val totalMeals = selectedDates.size * selectedMealTypes.size
                        Button(
                            onClick = {
                                val depotId = selectedDepot?.idDepot ?: return@Button
                                val batch = mutableListOf<Triple<String, Int, Int>>()
                                for (d in selectedDates.sorted()) {
                                    for (t in selectedMealTypes.sorted()) {
                                        batch.add(Triple(d, t, depotId))
                                    }
                                }
                                onReserveMeals(batch)
                            },
                            enabled = !uiState.isMealSubmitting && selectedDepot != null,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.green,
                                contentColor = Color.White,
                                disabledContainerColor = palette.greenSoft,
                                disabledContentColor = palette.muted
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("reserve_meals_button")
                        ) {
                            if (uiState.isMealSubmitting) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.reservingLabel, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (totalMeals > 1) "${strings.reserveMealButton} ($totalMeals)"
                                    else strings.reserveMealButton,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Ticket Cards Section (Always shown at bottom in Book tab too, full list in Tickets tab)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.upcomingReservationsTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.ink
            )
            if (uiState.mealReservations.isNotEmpty()) {
                Text(
                    text = "${uiState.mealReservations.size}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.green,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(palette.greenSoft)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }

        when {
            uiState.isMealsLoading && uiState.mealReservations.isEmpty() -> {
                DarajaLoadingSkeleton(cardCount = 2)
            }
            uiState.mealReservations.isEmpty() -> {
                AuroraStateIllustration(
                    title = strings.noMealReservations,
                    accentColor = palette.green,
                    badgeBgColor = palette.greenSoft
                )
            }
            else -> {
                val grouped = uiState.mealReservations.groupBy { it.dateReserve }
                grouped.forEach { (dateStr, items) ->
                    Text(
                        text = BidiText.ltr(dateStr),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.green
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items.forEach { res ->
                            val isCancelled = !res.canDelete && res.dateReserve < availableDates.first().iso
                            val (mealIcon, mealTint, mealBg) = mealVisuals(res.menuType)
                            val pillFg = when {
                                isCancelled -> palette.roseFg
                                res.canDelete -> palette.validatedFg
                                else -> palette.amberFg
                            }
                            val pillBg = when {
                                isCancelled -> palette.roseBg
                                res.canDelete -> palette.validatedBg
                                else -> palette.amberBg
                            }
                            val pillLabel = when {
                                isCancelled -> if (isArabic) "ملغى" else "Annulé"
                                res.canDelete -> if (isArabic) "مؤكّد" else "Confirmé"
                                else -> if (isArabic) "منتهي" else "Passé"
                            }

                            GlassCard(
                                cornerRadius = 22.dp,
                                contentPadding = 14.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(15.dp))
                                                .background(mealBg)
                                        ) {
                                            Icon(
                                                imageVector = mealIcon,
                                                contentDescription = null,
                                                tint = mealTint,
                                                modifier = Modifier.size(23.dp)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = mealTypeLabel(res.menuType),
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = palette.ink
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(99.dp))
                                                        .background(pillBg)
                                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = pillLabel,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = pillFg,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                            val displayDepot = if (isArabic) {
                                                res.depotNameAr ?: res.depotNameFr ?: res.depotName
                                            } else {
                                                res.depotNameFr ?: res.depotNameAr ?: res.depotName
                                            }
                                            if (!displayDepot.isNullOrBlank()) {
                                                Text(
                                                    text = BidiText.auto(displayDepot),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                                    color = palette.muted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = palette.border, thickness = 1.dp)

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = { ticketReservation = res },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, palette.green.copy(alpha = 0.35f)),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = palette.greenSoft,
                                                contentColor = palette.green
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("meal_qr_button_${res.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.QrCode2,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = when (lang) {
                                                    AppLanguage.ARABIC -> "تذكرة QR"
                                                    AppLanguage.FRENCH -> "Pass QR"
                                                    AppLanguage.ENGLISH -> "QR Pass"
                                                },
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }

                                        if (res.canDelete) {
                                            OutlinedButton(
                                                onClick = { pendingCancelReservation = res },
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.35f)),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    containerColor = palette.dangerSoft,
                                                    contentColor = palette.danger
                                                ),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("meal_cancel_button_${res.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = strings.cancelReservationButton,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = when (lang) {
                                                        AppLanguage.ARABIC -> "إلغاء"
                                                        AppLanguage.FRENCH -> "Annuler"
                                                        AppLanguage.ENGLISH -> "Cancel"
                                                    },
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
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

        // Extra clearance so meal cards and tickets scroll comfortably above the floating bottom nav
        Spacer(modifier = Modifier.height(36.dp))
    }

    // Ticket QR Dialog
    ticketReservation?.let { res ->
        val qrPayload = "MEAL:${res.id}:${uiState.studentUuid.orEmpty()}"
        AlertDialog(
            onDismissRequest = { ticketReservation = null },
            containerColor = palette.surface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    strings.onouTicketTitle,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.ink
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        QrCodeCanvas(
                            content = qrPayload,
                            foregroundColor = Color(0xFF0F1F18),
                            contentDescriptionText = "Meal ticket QR",
                            modifier = Modifier
                                .padding(12.dp)
                                .size(196.dp)
                        )
                    }
                    Text(
                        text = "${mealTypeLabel(res.menuType)} • ${BidiText.ltr(res.dateReserve)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink
                    )
                    if (!res.depotName.isNullOrBlank()) {
                        Text(
                            text = BidiText.auto(res.depotName),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { ticketReservation = null }) {
                    Text(strings.confirmButton, color = palette.green, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Cancel Confirmation Dialog
    pendingCancelReservation?.let { res ->
        AlertDialog(
            onDismissRequest = { pendingCancelReservation = null },
            containerColor = palette.surface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    strings.cancelMealConfirmTitle,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.ink
                )
            },
            text = {
                Text(
                    "${strings.cancelMealConfirmBody}\n${mealTypeLabel(res.menuType)} — ${BidiText.ltr(res.dateReserve)}",
                    color = palette.muted
                )
            },
            confirmButton = {
                OutlinedButton(
                    onClick = {
                        onCancelMeal(res.id)
                        pendingCancelReservation = null
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = palette.dangerSoft,
                        contentColor = palette.danger
                    )
                ) {
                    Text(strings.cancelReservationButton, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCancelReservation = null }) {
                    Text(strings.cancelLabel, color = palette.muted)
                }
            }
        )
    }
}

@Composable
private fun MealsSummaryTile(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    label: String,
    value: String,
    statusDotColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface2)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.muted,
            maxLines = 1
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (statusDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(statusDotColor)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
