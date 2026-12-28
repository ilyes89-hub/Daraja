package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.core.app.ActivityCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Layers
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.example.R
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.transport.LocationAndGeocodingHelper
import com.example.ui.components.AuroraStateIllustration
import com.example.ui.components.BusMapView
import com.example.ui.components.DarajaLoadingSkeleton
import com.example.ui.components.GlassCard
import com.example.ui.components.darajaTactileScale
import com.example.ui.components.rememberDarajaTactileController
import com.example.ui.components.routeColorForIndex
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.components.Daraja3DPngIcon
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.TabularGradeTextStyle
import com.example.viewmodel.DarajaUiState
import kotlinx.coroutines.delay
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
    onRefreshLiveBuses: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val strings = LocalDarajaStrings.current
    val palette = LocalDarajaPalette.current
    val language = LocalAppLanguage.current
    val isArabic = language == AppLanguage.ARABIC
    val tactile = rememberDarajaTactileController()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterFavoritesOnly by rememberSaveable { mutableStateOf(false) }
    var showMap by rememberSaveable { mutableStateOf(true) }
    var mapExpanded by rememberSaveable { mutableStateOf(false) }
    var isSatellite by rememberSaveable { mutableStateOf(false) }
    var recenterTrigger by remember { mutableIntStateOf(0) }
    var focusLineTrigger by remember { mutableIntStateOf(0) }

    var showLocationRationaleDialog by remember { mutableStateOf(false) }
    var locationPermanentlyDenied by remember { mutableStateOf(false) }

    val hostActivity = remember(context) {
        var ctx: Context? = context
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return@remember ctx
            ctx = ctx.baseContext
        }
        null
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            locationPermanentlyDenied = false
            onLocateAndLoadAll()
        } else {
            val canAskAgain = hostActivity?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.ACCESS_FINE_LOCATION) ||
                    ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.ACCESS_COARSE_LOCATION)
            } ?: false
            locationPermanentlyDenied = !canAskAgain
            onLocationPermissionDenied()
        }
    }

    LaunchedEffect(showMap) {
        if (showMap && !LocationAndGeocodingHelper.hasLocationPermission(context)) {
            if (com.example.ui.components.DarajaPermissionHelper.shouldShowPeriodicReminder(
                    context,
                    "mybus_location",
                    15L * 60_000L
                )
            ) {
                com.example.ui.components.DarajaPermissionHelper.markPeriodicReminderShown(context, "mybus_location")
                val canAskAgain = hostActivity?.let {
                    ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.ACCESS_FINE_LOCATION) ||
                        ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.ACCESS_COARSE_LOCATION)
                } ?: true
                locationPermanentlyDenied = !canAskAgain
                showLocationRationaleDialog = true
            }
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
        AppLanguage.ARABIC -> "موقعي"
        AppLanguage.FRENCH -> "Ma position"
        AppLanguage.ENGLISH -> "My location"
    }
    val mapStyleLabel = when (language) {
        AppLanguage.ARABIC -> if (isSatellite) "قمر صناعي" else "خريطة"
        AppLanguage.FRENCH -> if (isSatellite) "Satellite" else "Carte"
        AppLanguage.ENGLISH -> if (isSatellite) "Satellite" else "Street"
    }
    val liveStatusText = if (uiState.liveBuses.isEmpty()) {
        when (language) {
            AppLanguage.ARABIC -> "لا توجد حافلات نشطة حالياً"
            AppLanguage.FRENCH -> "Aucun bus actif actuellement"
            AppLanguage.ENGLISH -> "No active buses right now"
        }
    } else {
        when (language) {
            AppLanguage.ARABIC -> "${uiState.liveBuses.size} حافلة نشطة"
            AppLanguage.FRENCH -> "${uiState.liveBuses.size} bus actifs"
            AppLanguage.ENGLISH -> "${uiState.liveBuses.size} active buses"
        }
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

    // Live Algeria time (Africa/Algiers) in minutes since midnight, refreshed every 30s
    var nowMinutes by remember {
        mutableIntStateOf(currentAlgeriaMinutesSinceMidnight())
    }
    LaunchedEffect(Unit) {
        while (true) {
            nowMinutes = currentAlgeriaMinutesSinceMidnight()
            delay(30_000L)
        }
    }

    // Refresh real live bus positions every 12 seconds while the map is visible.
    // Automatically cancelled when the map is hidden or screen is disposed.
    LaunchedEffect(showMap, uiState.selectedBusLine?.id, uiState.busSearchResults.size) {
        if (!showMap) return@LaunchedEffect
        while (true) {
            onRefreshLiveBuses()
            delay(12_000L)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "live_bus_dot")
    val liveDotAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot_alpha"
    )

    val nextDeparture = remember(uiState.busStartTimes, nowMinutes) {
        uiState.busStartTimes
            .mapNotNull { start ->
                val mins = parseTimeToMinutes(start.time) ?: return@mapNotNull null
                val diff = mins - nowMinutes
                if (diff >= 0) start to diff else null
            }
            .minByOrNull { it.second }
    }

    val routeColorById = remember(uiState.busSearchResults) {
        uiState.busSearchResults.mapIndexed { idx, line -> line.id to routeColorForIndex(idx) }.toMap()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = {
                    tactile.tap()
                    onBack()
                },
                modifier = Modifier.testTag("transport_back_button")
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
            Daraja3DPngIcon(
                resId = R.drawable.ic_3d_transport,
                size = 42.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.transportTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink
                )
                Text(
                    text = strings.transportSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted
                )
            }
        }

        // Search + Auto-suggest card (24.dp radius)
        GlassCard(cornerRadius = 24.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchBusPlaceholder, color = palette.muted) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = palette.green
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.green,
                        unfocusedBorderColor = palette.border,
                        focusedContainerColor = palette.surface2,
                        unfocusedContainerColor = palette.surface2,
                        focusedTextColor = palette.ink,
                        unfocusedTextColor = palette.ink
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
                        onClick = {
                            tactile.tap()
                            onSearchLines(searchQuery)
                        },
                        enabled = searchQuery.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.green,
                            contentColor = Color.White,
                            disabledContainerColor = palette.greenSoft,
                            disabledContentColor = palette.muted
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("bus_search_button")
                    ) {
                        Text(strings.searchButton, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            tactile.tap()
                            onAutoSuggestWilaya()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.border),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = palette.surface2,
                            contentColor = palette.green
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("bus_autosuggest_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationSearching,
                            contentDescription = null,
                            tint = palette.green,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = wilayaDisplay ?: strings.autoSuggestWilayaButton,
                            color = palette.green,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Primary GPS Location + Load ALL Lines button
                Button(
                    onClick = {
                        tactile.tap()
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
                        containerColor = palette.greenSoft,
                        contentColor = palette.green
                    ),
                    border = BorderStroke(1.dp, palette.green.copy(alpha = 0.22f)),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("bus_locate_all_button")
                ) {
                    if (uiState.isLocatingUser) {
                        CircularProgressIndicator(
                            color = palette.green,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = gpsButtonLabel,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val loc = uiState.userLocation
                if (loc != null) {
                    val commune = if (isArabic) loc.communeAr ?: loc.communeFr else loc.communeFr ?: loc.communeAr
                    val wilaya = if (isArabic) loc.wilayaAr ?: loc.wilayaFr else loc.wilayaFr ?: loc.wilayaAr
                    val placeText = listOfNotNull(commune, wilaya).joinToString(" • ")
                    val coords = String.format(Locale.US, "%.4f, %.4f", loc.latitude, loc.longitude)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.validatedBg)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = BidiText.auto(if (placeText.isNotBlank()) "$placeText ($coords)" else coords),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.validatedFg
                        )
                    }
                }
                if (uiState.totalLinesToHydrate > 0 && uiState.hydratedLinesCount < uiState.totalLinesToHydrate) {
                    Text(
                        text = BidiText.ltr("${uiState.hydratedLinesCount} / ${uiState.totalLinesToHydrate} lines"),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.green
                    )
                }
            }
        }

        if (uiState.isTransportOffline) {
            Surface(
                color = palette.pendingBg,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, palette.pendingFg.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transport_offline_banner")
            ) {
                Text(
                    text = offlineBannerText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.pendingFg,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        val locError = uiState.locationErrorMessage
        if (!locError.isNullOrBlank()) {
            Surface(
                color = palette.dangerSoft,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transport_location_error_banner")
            ) {
                Text(
                    text = locError,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.danger,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Interactive Leaflet.js Map Card with Street/Satellite toggle, live bus pill & colored route legend
        GlassCard(cornerRadius = 24.dp, contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                tactile.tap()
                                showMap = !showMap
                            }
                            .padding(horizontal = 4.dp)
                            .testTag("transport_map_toggle")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.greenSoft)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Map,
                                contentDescription = null,
                                tint = palette.green,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = showMapLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.green
                        )
                    }
                    if (showMap) {
                        IconButton(
                            onClick = {
                                tactile.tap()
                                mapExpanded = !mapExpanded
                            },
                            modifier = Modifier.testTag("transport_map_expand")
                        ) {
                            Icon(
                                imageVector = if (mapExpanded) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                                contentDescription = if (mapExpanded) "Collapse map" else "Expand map",
                                tint = palette.muted
                            )
                        }
                    }
                }

                if (showMap) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (mapExpanded) 440.dp else 310.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, palette.border, RoundedCornerShape(18.dp))
                            .testTag("transport_leaflet_map")
                    ) {
                        BusMapView(
                            userLocation = uiState.userLocation,
                            lines = uiState.busSearchResults,
                            busStartsByLine = uiState.busStartsByLine,
                            selectedLineId = uiState.selectedBusLine?.id,
                            liveBuses = uiState.liveBuses,
                            isSatellite = isSatellite,
                            recenterTrigger = recenterTrigger,
                            focusLineTrigger = focusLineTrigger,
                            nowMinutes = nowMinutes,
                            isArabic = isArabic,
                            minutesUnit = strings.minutesUnit,
                            userMarkerLabel = userMarkerLabel,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Top-end live status pill inside map
                        Surface(
                            color = palette.surface.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(
                                1.dp,
                                if (uiState.liveBuses.isNotEmpty()) Color(0xFF10B981).copy(alpha = 0.45f)
                                else palette.border
                            ),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .testTag("transport_live_status_pill")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .alpha(if (uiState.liveBuses.isNotEmpty()) liveDotAlpha else 0.7f)
                                        .clip(CircleShape)
                                        .background(
                                            if (uiState.liveBuses.isNotEmpty()) Color(0xFF10B981)
                                            else palette.muted
                                        )
                                )
                                Text(
                                    text = liveStatusText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (uiState.liveBuses.isNotEmpty()) Color(0xFF047857) else palette.ink,
                                    maxLines = 1
                                )
                            }
                        }

                        // Bottom-end map floating controls: Street/Satellite toggle + Recenter GPS
                        val styleInteraction = remember { MutableInteractionSource() }
                        val recenterInteraction = remember { MutableInteractionSource() }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                        ) {
                            Surface(
                                color = palette.surface.copy(alpha = 0.94f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.border),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .darajaTactileScale(styleInteraction)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(
                                        interactionSource = styleInteraction,
                                        indication = null
                                    ) {
                                        tactile.tap()
                                        isSatellite = !isSatellite
                                    }
                                    .testTag("transport_map_style_toggle")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .padding(horizontal = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Layers,
                                        contentDescription = mapStyleLabel,
                                        tint = if (isSatellite) Color(0xFF2563EB) else palette.green,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = mapStyleLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink,
                                        maxLines = 1
                                    )
                                }
                            }

                            Surface(
                                color = palette.surface.copy(alpha = 0.94f),
                                shape = CircleShape,
                                border = BorderStroke(
                                    1.dp,
                                    if (uiState.userLocation != null) Color(0xFF2563EB).copy(alpha = 0.45f)
                                    else palette.border
                                ),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .size(48.dp)
                                    .darajaTactileScale(recenterInteraction)
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = recenterInteraction,
                                        indication = null
                                    ) {
                                        tactile.tap()
                                        if (uiState.userLocation != null) {
                                            recenterTrigger += 1
                                        } else if (LocationAndGeocodingHelper.hasLocationPermission(context)) {
                                            onLocateAndLoadAll()
                                        } else {
                                            locationPermissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        }
                                    }
                                    .testTag("transport_map_recenter_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.MyLocation,
                                        contentDescription = userMarkerLabel,
                                        tint = if (uiState.userLocation != null) Color(0xFF2563EB) else palette.green,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Scrollable route color legend strip (tap any route to zoom smoothly)
                    if (uiState.busSearchResults.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .testTag("transport_route_legend_strip"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.busSearchResults.forEachIndexed { idx, line ->
                                val lineColor = routeColorForIndex(idx)
                                val isSel = uiState.selectedBusLine?.id == line.id
                                val code = line.code?.takeIf { it.isNotBlank() } ?: "L${line.id}"
                                val routeLabel = buildString {
                                    append(code)
                                    val endpoints = listOfNotNull(
                                        line.startStation?.takeIf { it.isNotBlank() },
                                        line.endStation?.takeIf { it.isNotBlank() }
                                    ).joinToString(" → ")
                                    if (endpoints.isNotBlank()) {
                                        append(" • ")
                                        append(endpoints)
                                    }
                                }
                                Surface(
                                    color = if (isSel) lineColor.copy(alpha = 0.14f) else palette.surface2,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        width = if (isSel) 1.5.dp else 1.dp,
                                        color = if (isSel) lineColor else palette.border
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            tactile.tap()
                                            onSelectLine(line)
                                            focusLineTrigger += 1
                                        }
                                        .testTag("transport_legend_chip_${line.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(11.dp)
                                                .clip(CircleShape)
                                                .background(lineColor)
                                        )
                                        Text(
                                            text = BidiText.auto(routeLabel),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold
                                            ),
                                            color = if (isSel) lineColor else palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // All / Favorites Segmented Filter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surface2)
                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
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
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) palette.green else Color.Transparent)
                        .clickable {
                            tactile.tap()
                            filterFavoritesOnly = isFavTab
                        }
                        .testTag(if (isFavTab) "transport_filter_favorites" else "transport_filter_all")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) Color.White else palette.muted,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (uiState.favoriteBusLines.isNotEmpty() && (filterFavoritesOnly || uiState.busSearchResults.isEmpty())) {
            Text(
                text = strings.favoriteLinesTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.ink
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                uiState.favoriteBusLines.forEachIndexed { idx, fav ->
                    val asBusLine = BusLine(fav.id, fav.name, fav.startStation, fav.endStation, null)
                    BusLineCard(
                        line = asBusLine,
                        routeColor = routeColorById[fav.id] ?: routeColorForIndex(idx),
                        isSelected = uiState.selectedBusLine?.id == fav.id,
                        isFavorite = true,
                        isArabic = isArabic,
                        starts = uiState.busStartsByLine[fav.id].orEmpty(),
                        nowMinutes = nowMinutes,
                        onSelect = {
                            onSelectLine(asBusLine)
                            focusLineTrigger += 1
                        },
                        onToggleFavorite = { onToggleFavorite(asBusLine) }
                    )
                }
            }
        }

        // Departure Times for Selected Line
        val selectedLine = uiState.selectedBusLine
        if (selectedLine != null) {
            GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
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
                                color = palette.muted
                            )
                            Text(
                                text = BidiText.auto(selectedLine.name),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (nextDeparture != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.validatedBg)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${strings.nextBusLabel}: ${BidiText.ltr("${nextDeparture.first.time} (${nextDeparture.second} ${strings.minutesUnit})")}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.validatedFg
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
                                color = palette.muted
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
                                    val chipFg = if (isNext) palette.validatedFg else palette.green
                                    val chipBg = if (isNext) palette.validatedBg else palette.greenSoft
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(chipBg)
                                            .border(
                                                1.dp,
                                                if (isNext) palette.validatedFg.copy(alpha = 0.5f) else palette.border,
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

        if (!filterFavoritesOnly) {
            when {
                uiState.isBusLoading && uiState.busSearchResults.isEmpty() && selectedLine == null -> {
                    DarajaLoadingSkeleton(cardCount = 2)
                }
                uiState.busSearchResults.isNotEmpty() -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.busSearchResults.forEachIndexed { idx, line ->
                            BusLineCard(
                                line = line,
                                routeColor = routeColorForIndex(idx),
                                isSelected = uiState.selectedBusLine?.id == line.id,
                                isFavorite = line.id in favoriteIds,
                                isArabic = isArabic,
                                starts = uiState.busStartsByLine[line.id].orEmpty(),
                                nowMinutes = nowMinutes,
                                onSelect = {
                                    onSelectLine(line)
                                    focusLineTrigger += 1
                                },
                                onToggleFavorite = { onToggleFavorite(line) }
                            )
                        }
                    }
                }
                uiState.favoriteBusLines.isEmpty() -> {
                    AuroraStateIllustration(
                        title = strings.noBusLinesFound,
                        accentColor = palette.green,
                        badgeBgColor = palette.greenSoft
                    )
                }
            }
        } else if (uiState.favoriteBusLines.isEmpty()) {
            AuroraStateIllustration(
                title = strings.noBusLinesFound,
                accentColor = palette.green,
                badgeBgColor = palette.greenSoft
            )
        }
    }

    if (showLocationRationaleDialog) {
        val title = when (language) {
            AppLanguage.ARABIC -> "تحديد موقعك على خريطة الحافلات"
            AppLanguage.FRENCH -> "Position sur la carte MyBus"
            AppLanguage.ENGLISH -> "Location for MyBus Map"
        }
        val body = when (language) {
            AppLanguage.ARABIC -> if (locationPermanentlyDenied) {
                "تم رفض إذن الموقع مسبقاً. افتح إعدادات التطبيق لتفعيله وعرض موقعك وأقرب خطوط الحافلات إليك."
            } else {
                "يسمح إذن الموقع بعرض موقعك الحالي على خريطة النقل وجلب خطوط الحافلات القريبة منك."
            }
            AppLanguage.FRENCH -> if (locationPermanentlyDenied) {
                "L'accès à la localisation est bloqué. Ouvrez les paramètres pour l'activer et afficher les lignes proches."
            } else {
                "La localisation permet d'afficher votre position sur la carte et de trouver les bus à proximité."
            }
            AppLanguage.ENGLISH -> if (locationPermanentlyDenied) {
                "Location permission was denied. Open app settings to enable it and see nearby bus lines."
            } else {
                "Location helps show your position on the map and load nearby university bus lines."
            }
        }
        val confirmText = if (locationPermanentlyDenied) {
            when (language) {
                AppLanguage.ARABIC -> "فتح الإعدادات"
                AppLanguage.FRENCH -> "Ouvrir les paramètres"
                AppLanguage.ENGLISH -> "Open Settings"
            }
        } else {
            when (language) {
                AppLanguage.ARABIC -> "السماح بالموقع"
                AppLanguage.FRENCH -> "Autoriser"
                AppLanguage.ENGLISH -> "Allow Location"
            }
        }
        com.example.ui.components.ContextualPermissionDialog(
            title = title,
            message = body,
            confirmLabel = confirmText,
            dismissLabel = when (language) {
                AppLanguage.ARABIC -> "ليس الآن"
                AppLanguage.FRENCH -> "Plus tard"
                AppLanguage.ENGLISH -> "Not now"
            },
            icon = Icons.Rounded.MyLocation,
            onConfirm = {
                showLocationRationaleDialog = false
                if (locationPermanentlyDenied) {
                    com.example.ui.components.DarajaPermissionHelper.openAppDetailsSettings(context)
                } else {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            },
            onDismiss = { showLocationRationaleDialog = false }
        )
    }
}

@Composable
private fun BusLineCard(
    line: BusLine,
    routeColor: Color,
    isSelected: Boolean,
    isFavorite: Boolean,
    isArabic: Boolean,
    starts: List<BusStartTime>,
    nowMinutes: Int,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val strings = LocalDarajaStrings.current
    val palette = LocalDarajaPalette.current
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

    GlassCard(
        borderColorOverride = if (isSelected) routeColor else palette.border,
        cornerRadius = 24.dp,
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
                            .background(if (isSelected) routeColor else routeColor.copy(alpha = 0.14f))
                            .border(1.dp, routeColor.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = BidiText.ltr(displayCode),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) Color.White else routeColor
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = BidiText.auto(displayName),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val route = listOfNotNull(line.startStation, line.endStation).joinToString(" → ")
                        if (route.isNotBlank()) {
                            Text(
                                text = BidiText.auto(route),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted,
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
                        tint = if (isFavorite) palette.pendingFg else palette.muted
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
                            color = palette.muted,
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
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.validatedFg
                        )
                    }
                }
            }
        }
    }
}

private fun currentAlgeriaMinutesSinceMidnight(): Int {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("Africa/Algiers"))
    return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}

private fun parseTimeToMinutes(raw: String): Int? {
    val match = Regex("(\\d{1,2}):(\\d{2})").find(raw) ?: return null
    val h = match.groupValues[1].toIntOrNull() ?: return null
    val m = match.groupValues[2].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}
