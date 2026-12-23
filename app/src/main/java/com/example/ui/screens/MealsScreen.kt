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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restaurant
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
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.GradeCoral
import com.example.ui.theme.GradeEmerald
import com.example.ui.theme.LocalAppLanguage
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

    // Next 3 dates in Algeria time (UTC+1)
    val availableDates = remember {
        val tz = TimeZone.getTimeZone("GMT+1")
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
        val displayFmt = SimpleDateFormat("EEE dd/MM", Locale.US).apply { timeZone = tz }
        val cal = Calendar.getInstance(tz)
        List(3) { offset ->
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, offset)
            isoFmt.format(c.time) to displayFmt.format(c.time)
        }
    }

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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("meals_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = strings.backButtonLabel,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column {
                    Text(
                        text = strings.mealsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = strings.mealsSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = onLoadMeals,
                modifier = Modifier.testTag("meals_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = strings.refreshData,
                    tint = AuroraCyan
                )
            }
        }

        // Explicit error banner (never fail silently as "no reservations")
        val mealsError = uiState.mealsErrorMessage
        if (!mealsError.isNullOrBlank()) {
            Surface(
                color = GradeCoral.copy(alpha = 0.14f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, GradeCoral.copy(alpha = 0.50f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("meals_error_banner")
            ) {
                Text(
                    text = BidiText.ltr(mealsError),
                    style = MaterialTheme.typography.labelSmall,
                    color = GradeCoral,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Feedback banner
        val feedbackKey = uiState.mealFeedbackMessage
        if (feedbackKey != null) {
            val isErr = uiState.mealFeedbackIsError
            val tint = if (isErr) GradeCoral else GradeEmerald
            val msg = when (feedbackKey) {
                "meal_reserved" -> strings.mealReservedSuccess
                "meal_cancelled" -> strings.mealCancelledSuccess
                else -> strings.mealActionFailed
            }
            Surface(
                color = tint.copy(alpha = 0.14f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClearFeedback() }
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tint,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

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
                accentColor = AuroraViolet
            )
        } else {
            // Booking Card
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Date selection (next 3 days Algeria UTC+1)
                    Text(
                        text = strings.selectDateLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableDates.forEach { (iso, display) ->
                            val active = iso in selectedDates
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (active) AuroraViolet.copy(alpha = 0.28f)
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                                    )
                                    .border(
                                        1.dp,
                                        if (active) AuroraCyan else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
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
                                Text(
                                    text = BidiText.ltr(display),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) AuroraCyan else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1
                                )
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
                                    .background(
                                        if (active) AuroraCyan.copy(alpha = 0.22f)
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                                    )
                                    .border(
                                        1.dp,
                                        if (active) AuroraCyan else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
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
                                    color = if (active) AuroraCyan else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Restaurant dropdown
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Restaurant,
                                        contentDescription = null,
                                        tint = AuroraCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    val selectedDepotLabel = selectedDepot?.let {
                                        if (isArabic) it.nameAr ?: it.nameFr ?: it.name
                                        else it.nameFr ?: it.nameAr ?: it.name
                                    } ?: strings.selectRestaurantLabel
                                    Text(
                                        text = BidiText.auto(selectedDepotLabel),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.ArrowDropDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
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
                                    text = { Text(BidiText.auto(itemLabel)) },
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
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AuroraViolet,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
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
                            Text(strings.reserveMealButton)
                        }
                    }
                }
            }
        }

        // Upcoming reservations list grouped by date
        Text(
            text = strings.upcomingReservationsTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        when {
            uiState.isMealsLoading && uiState.mealReservations.isEmpty() -> {
                DarajaLoadingSkeleton(cardCount = 2)
            }
            uiState.mealReservations.isEmpty() -> {
                AuroraStateIllustration(title = strings.noMealReservations)
            }
            else -> {
                val grouped = uiState.mealReservations.groupBy { it.dateReserve }
                grouped.forEach { (dateStr, items) ->
                    Text(
                        text = BidiText.ltr(dateStr),
                        style = MaterialTheme.typography.labelLarge,
                        color = AuroraCyan
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items.forEach { res ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = mealTypeLabel(res.menuType),
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val displayDepot = if (isArabic) {
                                            res.depotNameAr ?: res.depotNameFr ?: res.depotName
                                        } else {
                                            res.depotNameFr ?: res.depotNameAr ?: res.depotName
                                        }
                                        if (!displayDepot.isNullOrBlank()) {
                                            Text(
                                                text = BidiText.auto(displayDepot),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(
                                            onClick = { ticketReservation = res },
                                            modifier = Modifier.testTag("meal_qr_button_${res.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.QrCode2,
                                                contentDescription = strings.showTicketQrButton,
                                                tint = AuroraCyan
                                            )
                                        }
                                        if (res.canDelete) {
                                            IconButton(
                                                onClick = { pendingCancelReservation = res },
                                                modifier = Modifier.testTag("meal_cancel_button_${res.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = strings.cancelReservationButton,
                                                    tint = GradeCoral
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
            title = { Text(strings.onouTicketTitle) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QrCodeCanvas(
                        content = qrPayload,
                        foregroundColor = Color.Black,
                        contentDescriptionText = "Meal ticket QR",
                        modifier = Modifier.size(196.dp)
                    )
                    Text(
                        text = "${mealTypeLabel(res.menuType)} • ${BidiText.ltr(res.dateReserve)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!res.depotName.isNullOrBlank()) {
                        Text(
                            text = BidiText.auto(res.depotName),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { ticketReservation = null }) {
                    Text(strings.confirmButton)
                }
            }
        )
    }

    // Cancel Confirmation Dialog
    pendingCancelReservation?.let { res ->
        AlertDialog(
            onDismissRequest = { pendingCancelReservation = null },
            title = { Text(strings.cancelMealConfirmTitle) },
            text = {
                Text("${strings.cancelMealConfirmBody}\n${mealTypeLabel(res.menuType)} — ${BidiText.ltr(res.dateReserve)}")
            },
            confirmButton = {
                OutlinedButton(
                    onClick = {
                        onCancelMeal(res.id)
                        pendingCancelReservation = null
                    },
                    border = BorderStroke(1.dp, GradeCoral.copy(alpha = 0.6f))
                ) {
                    Text(strings.cancelReservationButton, color = GradeCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCancelReservation = null }) {
                    Text(strings.cancelLabel)
                }
            }
        )
    }
}
