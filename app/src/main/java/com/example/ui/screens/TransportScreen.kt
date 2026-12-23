package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.LocationSearching
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.api.BusLine
import com.example.api.BusStartTime
import com.example.i18n.AlgeriaWilayas
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.transport.LocationAndGeocodingHelper
import com.example.ui.components.AuroraStateIllustration
import com.example.ui.components.BusMapView
import com.example.ui.components.DarajaLoadingSkeleton
import com.example.ui.components.GlassCard
import com.example.ui.components.MintIconBadge
import com.example.ui.theme.BadgeTransportBg
import com.example.ui.theme.BadgeTransportFg
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MatteCardBorder
import com.example.ui.theme.MatteCardSurface
import com.example.ui.theme.MatteDarkBorder
import com.example.ui.theme.MatteDarkSurface
import com.example.ui.theme.MatteDarkTinted
import com.example.ui.theme.MatteHeroSurface
import com.example.ui.theme.MatteSecondary
import com.example.ui.theme.MatteTintedSurface
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.ui.theme.TabularGradeTextStyle
import com.example.viewmodel.DarajaUiState
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransportScreen(
    uiState: DarajaUiState,
    onBack: () -> Unit,
    onSearchLines: (String) -> Unit,
    onAutoSuggestWilaya: () -> Unit,
    onLocateAndLoadAll: () -> Unit = {},
    onLocationPermissionDenied: () -> Unit = {},
    onSelectLine: (BusLine) -> Unit,
    onToggleFavorite: (BusLine) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val strings = LocalDarajaStrings.current
    val language = LocalAppLanguage.current
    val isArabic = language == AppLanguage.ARABIC
    val isDark = LocalIsDarkTheme.current
    val transportFg = if (isDark) Color(0xFF7EC5DB) else BadgeTransportFg
    val transportBg = if (isDark) Color(0xFF173540) else BadgeTransportBg
    val borderColor = if (isDark) MatteDarkBorder else MatteCardBorder
    val tintedBg = if (isDark) MatteDarkTinted else MatteTintedSurface
    val successFg = if (isDark) Color(0xFF6CD3A4) else StatusSuccessFg
    val successBg = if (isDark) Color(0xFF19382A) else StatusSuccessBg
    val warningFg = if (isDark) Color(0xFFE8A472) else StatusWarningFg
    val warningBg = if (isDark) Color(0xFF3A281A) else StatusWarningBg
    val errorFg = if (isDark) Color(0xFFE58288) else StatusErrorFg
    val errorBg = if (isDark) Color(0xFF3C1A1E) else StatusErrorBg
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterFavoritesOnly by rememberSaveable { mutableStateOf(false) }
    var showMap by rememberSaveable { mutableStateOf(true) }
    var mapExpanded by rememberSaveable { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onLocateAndLoadAll()
        } else {
            onLocationPermissionDenied()
        }
    }

    val gpsButtonLabel = when (language) {
        AppLanguage.ARABIC -> "موقعي الحالي وجلب جميع الخطوط"
        AppLanguage.FRENCH -> "Ma position & toutes les lignes"
        AppLanguage.ENGLISH -> "Use My Location & Load All Lines"
    }
    val showMapLabel = when (language) {
        AppLanguage.ARABIC -> if (showMap) "إخفاء الخريطة" else "عرض الخريطة"
        AppLanguage.FRENCH -> if (showMap) "Masquer la carte" else "Afficher la carte"
        AppLanguage.ENGLISH -> if (showMap) "Hide Map" else "Show Map"
    }
    val userMarkerLabel = when (language) {
        AppLanguage.ARABIC -> "موقعي الحالي"
        AppLanguage.FRENCH -> "Ma position"
        AppLanguage.ENGLISH -> "My Location"
    }
    val offlineBannerText = when (language) {
        AppLanguage.ARABIC -> "لا يوجد اتصال بالإنترنت. يتم عرض البيانات المحفوظة مؤقتاً."
        AppLanguage.FRENCH -> "Mode hors ligne. Affichage des données en cache."
        AppLanguage.ENGLISH -> "Device offline. Showing cached data where available."
    }

    val wilayaDisplay = remember(uiState.wilayaInscription, uiState.accommodations, isArabic) {
        val code = uiState.wilayaInscription?.wilayaCode
            ?: uiState.accommodations.firstOrNull()?.wilayaCode
        AlgeriaWilayas.resolveName(code, isArabic)
            ?: uiState.wilayaInscription?.let { if (isArabic) it.wilayaLabelAr else it.wilayaLabelFr }
    }

    val favoriteIds = remember(uiState.favoriteBusLines) {
        uiState.favoriteBusLines.map { it.id }.toSet()
    }

    // Live Algeria time (UTC+1) in minutes since midnight, refreshed every 30s
    var nowMinutes by remember {
        mutableIntStateOf(currentAlgeriaMinutesSinceMidnight())
    }
    LaunchedEffect(Unit) {
        while (true) {
            nowMinutes = currentAlgeriaMinutesSinceMidnight()
            delay(30_000L)
        }
    }

    val nextDeparture = remember(uiState.busStartTimes, nowMinutes) {
        uiState.busStartTimes
            .mapNotNull { start ->
                val mins = parseTimeToMinutes(start.time) ?: return@mapNotNull null
                val diff = mins - nowMinutes
                if (diff >= 0) start to diff else null
            }
            .minByOrNull { it.second }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("transport_back_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isDark) MatteDarkSurface else MatteCardSurface)
                        .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.backButtonLabel,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            MintIconBadge(
                icon = Icons.Rounded.DirectionsBus,
                containerSize = 44.dp,
                iconSize = 24.dp,
                cornerRadius = 14.dp,
                tint = transportFg,
                backgroundColor = transportBg
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.transportTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = strings.transportSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Search + Auto-suggest card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchBusPlaceholder) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = transportFg
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BadgeTransportFg,
                        unfocusedBorderColor = borderColor,
                        focusedContainerColor = tintedBg,
                        unfocusedContainerColor = tintedBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bus_search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onSearchLines(searchQuery) },
                        enabled = searchQuery.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BadgeTransportFg,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("bus_search_button")
                    ) {
                        Text(strings.searchButton, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = onAutoSuggestWilaya,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, borderColor),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = tintedBg,
                            contentColor = transportFg
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("bus_autosuggest_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationSearching,
                            contentDescription = null,
                            tint = transportFg,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = wilayaDisplay ?: strings.autoSuggestWilayaButton,
                            color = transportFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Primary GPS Location + Load ALL Lines button
                Button(
                    onClick = {
                        if (LocationAndGeocodingHelper.hasLocationPermission(context)) {
                            onLocateAndLoadAll()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    enabled = !uiState.isLocatingUser,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = transportBg,
                        contentColor = transportFg
                    ),
                    border = BorderStroke(1.dp, borderColor),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("bus_locate_all_button")
                ) {
                    if (uiState.isLocatingUser) {
                        CircularProgressIndicator(
                            color = transportFg,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = gpsButtonLabel,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Detected GPS Commune/Wilaya badge & hydration progress
                val loc = uiState.userLocation
                if (loc != null) {
                    val commune = if (isArabic) loc.communeAr ?: loc.communeFr else loc.communeFr ?: loc.communeAr
                    val wilaya = if (isArabic) loc.wilayaAr ?: loc.wilayaFr else loc.wilayaFr ?: loc.wilayaAr
                    val placeText = listOfNotNull(commune, wilaya).joinToString(" • ")
                    val coords = String.format(Locale.US, "%.4f, %.4f", loc.latitude, loc.longitude)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(successBg)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = BidiText.auto(if (placeText.isNotBlank()) "$placeText ($coords)" else coords),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = successFg
                        )
                    }
                }
                if (uiState.totalLinesToHydrate > 0 && uiState.hydratedLinesCount < uiState.totalLinesToHydrate) {
                    Text(
                        text = BidiText.ltr("${uiState.hydratedLinesCount} / ${uiState.totalLinesToHydrate} lines"),
                        style = MaterialTheme.typography.labelSmall,
                        color = transportFg
                    )
                }
            }
        }

        // Offline / Permission-denied fallback banners
        if (uiState.isTransportOffline) {
            Surface(
                color = warningBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transport_offline_banner")
            ) {
                Text(
                    text = offlineBannerText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = warningFg,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        val locError = uiState.locationErrorMessage
        if (!locError.isNullOrBlank()) {
            Surface(
                color = errorBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transport_location_error_banner")
            ) {
                Text(
                    text = locError,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = errorFg,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Interactive Leaflet.js + OpenStreetMap Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clickable { showMap = !showMap }
                            .padding(vertical = 4.dp)
                            .testTag("transport_map_toggle")
                    ) {
                        MintIconBadge(
                            icon = Icons.Rounded.Map,
                            containerSize = 36.dp,
                            iconSize = 20.dp,
                            cornerRadius = 10.dp,
                            tint = transportFg,
                            backgroundColor = transportBg
                        )
                        Text(
                            text = showMapLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = transportFg
                        )
                    }
                    if (showMap) {
                        IconButton(
                            onClick = { mapExpanded = !mapExpanded },
                            modifier = Modifier.testTag("transport_map_expand")
                        ) {
                            Icon(
                                imageVector = if (mapExpanded) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                                contentDescription = if (mapExpanded) "Collapse map" else "Expand map",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (showMap) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (mapExpanded) 420.dp else 240.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                            .testTag("transport_leaflet_map")
                    ) {
                        BusMapView(
                            userLocation = uiState.userLocation,
                            lines = uiState.busSearchResults,
                            busStartsByLine = uiState.busStartsByLine,
                            selectedLineId = uiState.selectedBusLine?.id,
                            nowMinutes = nowMinutes,
                            isArabic = isArabic,
                            minutesUnit = strings.minutesUnit,
                            userMarkerLabel = userMarkerLabel
                        )
                    }
                }
            }
        }

        // All / Favorites Segmented Filter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(tintedBg)
                .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                false to strings.transportFilterAll,
                true to "${strings.transportFilterFavorites} (${uiState.favoriteBusLines.size})"
            ).forEach { (isFavTab, label) ->
                val active = filterFavoritesOnly == isFavTab
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) BadgeTransportFg else Color.Transparent)
                        .clickable { filterFavoritesOnly = isFavTab }
                        .testTag(if (isFavTab) "transport_filter_favorites" else "transport_filter_all")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Favorite lines (shown in Favorites tab or above results in All tab)
        if (uiState.favoriteBusLines.isNotEmpty() && (filterFavoritesOnly || uiState.busSearchResults.isEmpty())) {
            Text(
                text = strings.favoriteLinesTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                uiState.favoriteBusLines.forEach { fav ->
                    val asBusLine = BusLine(fav.id, fav.name, fav.startStation, fav.endStation, null)
                    BusLineCard(
                        line = asBusLine,
                        isSelected = uiState.selectedBusLine?.id == fav.id,
                        isFavorite = true,
                        isArabic = isArabic,
                        starts = uiState.busStartsByLine[fav.id].orEmpty(),
                        nowMinutes = nowMinutes,
                        onSelect = { onSelectLine(asBusLine) },
                        onToggleFavorite = { onToggleFavorite(asBusLine) }
                    )
                }
            }
        }

        // Departure Times for Selected Line
        val selectedLine = uiState.selectedBusLine
        if (selectedLine != null) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.busDeparturesTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = BidiText.auto(selectedLine.name),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (nextDeparture != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(successBg)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${strings.nextBusLabel}: ${BidiText.ltr("${nextDeparture.first.time} (${nextDeparture.second} ${strings.minutesUnit})")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = successFg,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    when {
                        uiState.isBusLoading && uiState.busStartTimes.isEmpty() -> {
                            DarajaLoadingSkeleton(cardCount = 1)
                        }
                        uiState.busStartTimes.isEmpty() -> {
                            Text(
                                text = strings.noBusDepartures,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        else -> {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                uiState.busStartTimes.forEach { start ->
                                    val isNext = nextDeparture?.first == start
                                    val chipFg = if (isNext) successFg else transportFg
                                    val chipBg = if (isNext) successBg else transportBg
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(chipBg)
                                            .border(
                                                1.dp,
                                                if (isNext) successFg else borderColor,
                                                RoundedCornerShape(12.dp)
                                            )
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Schedule,
                                                contentDescription = null,
                                                tint = chipFg,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = BidiText.ltr(start.time),
                                                style = TabularGradeTextStyle.copy(
                                                    color = chipFg,
                                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium
                                                )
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

        // Search Results (hidden when filtering Favorites only)
        if (!filterFavoritesOnly) {
            when {
                uiState.isBusLoading && uiState.busSearchResults.isEmpty() && selectedLine == null -> {
                    DarajaLoadingSkeleton(cardCount = 2)
                }
                uiState.busSearchResults.isNotEmpty() -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.busSearchResults.forEach { line ->
                            BusLineCard(
                                line = line,
                                isSelected = uiState.selectedBusLine?.id == line.id,
                                isFavorite = line.id in favoriteIds,
                                isArabic = isArabic,
                                starts = uiState.busStartsByLine[line.id].orEmpty(),
                                nowMinutes = nowMinutes,
                                onSelect = { onSelectLine(line) },
                                onToggleFavorite = { onToggleFavorite(line) }
                            )
                        }
                    }
                }
                uiState.favoriteBusLines.isEmpty() -> {
                    AuroraStateIllustration(
                        title = strings.noBusLinesFound,
                        accentColor = transportFg,
                        badgeBgColor = transportBg
                    )
                }
            }
        } else if (uiState.favoriteBusLines.isEmpty()) {
            AuroraStateIllustration(
                title = strings.noBusLinesFound,
                accentColor = transportFg,
                badgeBgColor = transportBg
            )
        }
    }
}

@Composable
private fun BusLineCard(
    line: BusLine,
    isSelected: Boolean,
    isFavorite: Boolean,
    isArabic: Boolean,
    starts: List<BusStartTime>,
    nowMinutes: Int,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val strings = LocalDarajaStrings.current
    val nextBus = remember(starts, nowMinutes) {
        starts.mapNotNull { s ->
            val m = parseTimeToMinutes(s.time) ?: return@mapNotNull null
            val diff = m - nowMinutes
            if (diff >= 0) s to diff else null
        }.minByOrNull { it.second }
    }
    val displayName = if (isArabic) {
        line.nameAr ?: line.nameFr ?: line.name
    } else {
        line.nameFr ?: line.nameAr ?: line.name
    }
    val displayCode = line.code?.takeIf { it.isNotBlank() } ?: "L${line.id}"

    val isDark = LocalIsDarkTheme.current
    val transportFg = if (isDark) Color(0xFF7EC5DB) else BadgeTransportFg
    val transportBg = if (isDark) Color(0xFF173540) else BadgeTransportBg
    val successFg = if (isDark) Color(0xFF6CD3A4) else StatusSuccessFg
    val starColor = if (isDark) Color(0xFFE8A472) else MatteSecondary
    GlassCard(
        borderColorOverride = if (isSelected) BadgeTransportFg else null,
        cornerRadius = 20.dp,
        contentPadding = 14.dp,
        onClick = onSelect,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bus_line_${line.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) BadgeTransportFg else transportBg)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = BidiText.ltr(displayCode),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else transportFg
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = BidiText.auto(displayName),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val route = listOfNotNull(line.startStation, line.endStation).joinToString(" → ")
                        if (route.isNotBlank()) {
                            Text(
                                text = BidiText.auto(route),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("bus_fav_${line.id}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = if (isFavorite) strings.removeFavoriteLabel else strings.saveFavoriteLabel,
                        tint = if (isFavorite) starColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (line.stops.isNotEmpty() || nextBus != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (line.stops.isNotEmpty()) {
                        Text(
                            text = BidiText.auto(line.stops.take(4).joinToString(" • ")),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    if (nextBus != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = BidiText.ltr("${nextBus.first.time} (${nextBus.second} ${strings.minutesUnit})"),
                            style = MaterialTheme.typography.labelSmall,
                            color = successFg,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

private fun currentAlgeriaMinutesSinceMidnight(): Int {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("GMT+1"))
    return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}

private fun parseTimeToMinutes(raw: String): Int? {
    val match = Regex("(\\d{1,2}):(\\d{2})").find(raw) ?: return null
    val h = match.groupValues[1].toIntOrNull() ?: return null
    val m = match.groupValues[2].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}
