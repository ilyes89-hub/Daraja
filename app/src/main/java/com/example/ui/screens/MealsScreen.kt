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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.api.MealReservation
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.meals.MealAutoBookConfig
import com.example.ui.components.AuroraStateIllustration
import com.example.ui.components.DarajaLoadingSkeleton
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

@Composable
fun MealsScreen(
    uiState: DarajaUiState,
    onBack: () -> Unit,
    onLoadMeals: () -> Unit,
    onReserveMeals: (List<Triple<String, Int, Int>>) -> Unit,
    onCancelMeal: (String) -> Unit,
    onClearFeedback: () -> Unit,
    onUpdateAutoBookConfig: (MealAutoBookConfig) -> Unit = {},
    onRunAutoBookNow: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val strings = LocalDarajaStrings.current
    val palette = LocalDarajaPalette.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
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
    val availableDates = remember {
        val tz = TimeZone.getTimeZone("GMT+1")
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
        val displayFmt = SimpleDateFormat("EEE dd/MM", Locale.US).apply { timeZone = tz }
        val cal = Calendar.getInstance(tz)
        List(3) { index ->
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, index + 1)
            isoFmt.format(c.time) to displayFmt.format(c.time)
        }
    }

    var mealTab by rememberSaveable { mutableIntStateOf(1) } // 0=Breakfast, 1=Lunch, 2=Dinner, 3=History
    var selectedDates by remember { mutableStateOf(setOf(availableDates.first().first)) }
    var selectedMealTypes by remember { mutableStateOf(setOf(2)) } // Lunch default
    var selectedDepotId by rememberSaveable { mutableStateOf<Int?>(null) }
    var depotMenuExpanded by remember { mutableStateOf(false) }

    var ticketReservation by remember { mutableStateOf<MealReservation?>(null) }
    var pendingCancelReservation by remember { mutableStateOf<MealReservation?>(null) }

    val selectedDepot = remember(uiState.onouDepots, selectedDepotId) {
        uiState.onouDepots.firstOrNull { it.idDepot == selectedDepotId }
            ?: uiState.onouDepots.firstOrNull()
    }

    fun mealTypeLabel(type: Int): String = when (type) {
        1 -> strings.mealBreakfast
        2 -> strings.mealLunch
        3 -> strings.mealDinner
        else -> strings.mealLunch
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
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink
                    )
                    Text(
                        text = strings.mealsSubtitle,
                        style = MaterialTheme.typography.labelSmall,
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

        // Explicit error banner (never fail silently as "no reservations")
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
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = fg,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // 4-segment tab bar: Breakfast | Lunch | Dinner | Reservations History
        val historyTabLabel = if (isArabic) "سجل الحجوزات" else "Historique"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.surface2)
                .border(1.dp, palette.border, RoundedCornerShape(18.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                0 to strings.mealBreakfast,
                1 to strings.mealLunch,
                2 to strings.mealDinner,
                3 to historyTabLabel
            ).forEach { (tabIdx, label) ->
                val active = mealTab == tabIdx
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) palette.green else Color.Transparent)
                        .clickable {
                            mealTab = tabIdx
                            if (tabIdx in 0..2) {
                                selectedMealTypes = setOf(tabIdx + 1)
                            }
                        }
                        .padding(horizontal = 4.dp)
                        .testTag("meal_tab_$tabIdx")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (active) Color.White else palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (mealTab in 0..2) {
            // Smart Weekly Auto-Booking Section (works for residents & external students with wilaya only)
            MealAutoBookSection(
                config = uiState.mealAutoBookConfig,
                depots = uiState.onouDepots,
                isRunning = uiState.isAutoBookRunning,
                feedbackMessage = uiState.autoBookFeedbackMessage,
                feedbackIsError = uiState.autoBookFeedbackIsError,
                onUpdateConfig = onUpdateAutoBookConfig,
                onRunNow = onRunAutoBookNow
            )

            if (!hasWilayaOrResidence) {
                AuroraStateIllustration(
                    title = strings.noResidenceForMeals,
                    accentColor = palette.amberFg,
                    badgeBgColor = palette.amberBg
                )
            } else {
                // Booking Card (24.dp radius)
                GlassCard(
                    cornerRadius = 24.dp,
                    contentPadding = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Date selection (strictly tomorrow to today + 3, Algeria GMT+1)
                    Text(
                        text = strings.selectDateLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableDates.forEach { (iso, display) ->
                            val active = iso in selectedDates
                            val activeMealType = mealTab + 1
                            val isAlreadyBooked = uiState.mealReservations.any {
                                it.dateReserve.startsWith(iso) && it.menuType == activeMealType
                            }
                            val statusFg = if (isAlreadyBooked) palette.skyFg else palette.emeraldFg
                            val statusBg = if (isAlreadyBooked) palette.skyBg else palette.emeraldBg
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (active) palette.green else palette.surface2)
                                    .border(
                                        1.dp,
                                        if (active) palette.green else palette.border,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        selectedDates = if (active && selectedDates.size > 1) {
                                            selectedDates - iso
                                        } else {
                                            selectedDates + iso
                                        }
                                    }
                                    .testTag("meal_date_$iso")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = BidiText.ltr(display),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) Color.White else palette.ink,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(if (active) Color.White.copy(alpha = 0.22f) else statusBg)
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = if (isAlreadyBooked) {
                                                if (isArabic) "محجوز" else "Réservé"
                                            } else {
                                                if (isArabic) "متاح" else "Dispo"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (active) Color.White else statusFg,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Meal chips (1=Breakfast, 2=Lunch, 3=Dinner)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1, 2, 3).forEach { menuType ->
                            val active = menuType in selectedMealTypes
                            Box(
                                contentAlignment = Alignment.Center,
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
                                        selectedMealTypes = if (active && selectedMealTypes.size > 1) {
                                            selectedMealTypes - menuType
                                        } else {
                                            selectedMealTypes + menuType
                                        }
                                    }
                                    .testTag("meal_type_$menuType")
                            ) {
                                Text(
                                    text = mealTypeLabel(menuType),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) Color.White else palette.ink,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Restaurant dropdown
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            color = palette.surface2,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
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
                                    Icon(
                                        imageVector = Icons.Rounded.Restaurant,
                                        contentDescription = null,
                                        tint = palette.green,
                                        modifier = Modifier.size(21.dp)
                                    )
                                    val selectedDepotLabel = selectedDepot?.let {
                                        if (isArabic) it.nameAr ?: it.nameFr ?: it.name
                                        else it.nameFr ?: it.nameAr ?: it.name
                                    } ?: strings.selectRestaurantLabel
                                    Text(
                                        text = BidiText.auto(selectedDepotLabel),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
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

                    // Reserve button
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
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.green,
                            contentColor = Color.White,
                            disabledContainerColor = palette.greenSoft,
                            disabledContentColor = palette.muted
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("reserve_meals_button")
                    ) {
                        if (uiState.isMealSubmitting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.reservingLabel)
                        } else {
                            Text(strings.reserveMealButton, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        }

        // Upcoming reservations list grouped by date
        Text(
            text = strings.upcomingReservationsTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.ink
        )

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
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items.forEach { res ->
                            val isCancelled = !res.canDelete && res.dateReserve < availableDates.first().first
                            val pillFg = when {
                                isCancelled -> palette.roseFg
                                res.canDelete -> palette.skyFg
                                else -> palette.amberFg
                            }
                            val pillBg = when {
                                isCancelled -> palette.roseBg
                                res.canDelete -> palette.skyBg
                                else -> palette.amberBg
                            }
                            val pillLabel = when {
                                isCancelled -> if (isArabic) "ملغى" else "Annulé"
                                res.canDelete -> if (isArabic) "محجوز" else "Réservé"
                                else -> if (isArabic) "غير متاح" else "Passé"
                            }
                            GlassCard(
                                cornerRadius = 24.dp,
                                contentPadding = 14.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(pillBg)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Restaurant,
                                                contentDescription = null,
                                                tint = pillFg,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = mealTypeLabel(res.menuType),
                                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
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
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.muted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(
                                            onClick = { ticketReservation = res },
                                            modifier = Modifier.testTag("meal_qr_button_${res.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.QrCode2,
                                                contentDescription = strings.showTicketQrButton,
                                                tint = palette.green,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                        if (res.canDelete) {
                                            IconButton(
                                                onClick = { pendingCancelReservation = res },
                                                modifier = Modifier.testTag("meal_cancel_button_${res.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = strings.cancelReservationButton,
                                                    tint = palette.danger,
                                                    modifier = Modifier.size(24.dp)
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
                    fontWeight = FontWeight.Bold,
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
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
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
                    fontWeight = FontWeight.Bold,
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
