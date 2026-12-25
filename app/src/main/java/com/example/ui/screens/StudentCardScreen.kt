package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.api.ProgresEndpoints
import com.example.i18n.AppLanguage
import com.example.pdf.CardPdfExporter
import com.example.pdf.ExportedPdfResult
import com.example.pdf.TranscriptPdfExporter
import com.example.ui.components.DarajaLogoMark
import com.example.ui.components.OfficialSourceHeader
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import com.example.viewmodel.DarajaUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private val ExpiredQrRed = Color(0xFFDC2626)
private val ValidQrSlate = Color(0xFF0F1F18)
private val FlipEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private const val FLIP_DURATION_MS = 820
private const val PILL_DURATION_MS = 380

private val LiquidCyan = Color(0xFF06B6D4)
private val LiquidEmerald = Color(0xFF059669)

@Composable
fun StudentCardScreen(
    uiState: DarajaUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val palette = LocalDarajaPalette.current
    val appStrings = LocalDarajaStrings.current
    val defaultLang = LocalAppLanguage.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    // Local AR / FR / EN card language toggle (defaults to app language)
    var cardLangName by rememberSaveable(defaultLang) { mutableStateOf(defaultLang.name) }
    val cardLang = remember(cardLangName) {
        AppLanguage.entries.firstOrNull { it.name == cardLangName } ?: defaultLang
    }
    val cs = remember(cardLang) { cardStringsFor(cardLang) }
    val cardLayoutDir = if (cardLang == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr

    // Live PROGRES / ONOU data resolution
    val selectedEnroll = uiState.selectedEnrollment
    val currentYear = uiState.currentAcademicYear
    val isCurrentAcademicYear = remember(selectedEnroll, currentYear) {
        if (selectedEnroll == null || currentYear == null) true
        else selectedEnroll.anneeAcademiqueId == currentYear.id ||
            selectedEnroll.anneeAcademiqueCode == currentYear.code
    }
    val qrColor = if (isCurrentAcademicYear) ValidQrSlate else ExpiredQrRed

    val uuid = uiState.studentUuid.orEmpty()
    val acceptedResidence = remember(uiState.accommodations) {
        uiState.accommodations.firstOrNull { it.accepted == true }
            ?: uiState.accommodations.firstOrNull()
    }
    val activeTransport = remember(uiState.transportStatusList, uiState.detailedInfo) {
        uiState.transportStatusList.firstOrNull { it.accepted == true || it.paid == true }
            ?: if (uiState.detailedInfo?.transportPaye == true) {
                uiState.transportStatusList.firstOrNull()
            } else null
    }
    val hasTransportActive = activeTransport != null || uiState.detailedInfo?.transportPaye == true

    // Always show Student + Transport; include Residence when available from live ONOU data
    val availableTabs = remember(acceptedResidence) {
        buildList {
            add(OfficialCardTab.STUDENT)
            if (acceptedResidence != null) add(OfficialCardTab.RESIDENCE)
            add(OfficialCardTab.TRANSPORT)
        }
    }

    fun qrUrlFor(tab: OfficialCardTab): String = when {
        uuid.isBlank() -> ""
        tab == OfficialCardTab.STUDENT -> ProgresEndpoints.inscriptionQrUrl(uuid)
        tab == OfficialCardTab.RESIDENCE -> ProgresEndpoints.hebergementQrUrl(uuid)
        else -> ProgresEndpoints.transportQrUrl(uuid)
    }

    // 3D Book-page flip state supporting all 3 cards cleanly without mirrored faces
    var frontTab by remember { mutableStateOf(OfficialCardTab.STUDENT) }
    var backTab by remember(availableTabs) {
        mutableStateOf(availableTabs.getOrElse(1) { OfficialCardTab.TRANSPORT })
    }
    var activeTab by remember { mutableStateOf(OfficialCardTab.STUDENT) }
    var isBackVisible by remember { mutableStateOf(false) }

    val flipAngle = remember { Animatable(0f) }
    var dragDistancePx by remember { mutableFloatStateOf(0f) }
    var isFlipping by remember { mutableStateOf(false) }

    var qrModalPayload by remember { mutableStateOf<Pair<String, String>?>(null) }
    var isFullscreen by rememberSaveable { mutableStateOf(false) }
    var isExportingPdf by remember { mutableStateOf(false) }
    var exportedPdf by remember { mutableStateOf<ExportedPdfResult?>(null) }
    var pdfErrorText by remember { mutableStateOf<String?>(null) }

    fun nextTabAfter(tab: OfficialCardTab): OfficialCardTab {
        val idx = availableTabs.indexOf(tab)
        return if (idx == -1) OfficialCardTab.STUDENT else availableTabs[(idx + 1) % availableTabs.size]
    }

    fun flipToTab(target: OfficialCardTab) {
        if (target == activeTab && abs(flipAngle.value - (if (isBackVisible) 180f else 0f)) < 1f) return
        if (isFlipping) return

        scope.launch {
            isFlipping = true
            val goToBack = !isBackVisible
            if (goToBack) {
                backTab = target
            } else {
                frontTab = target
            }
            activeTab = target
            isBackVisible = goToBack
            val targetAngle = if (goToBack) 180f else 0f
            flipAngle.animateTo(
                targetValue = targetAngle,
                animationSpec = tween(durationMillis = FLIP_DURATION_MS, easing = FlipEasing)
            )
            isFlipping = false
        }
    }

    fun flipNext() {
        flipToTab(nextTabAfter(activeTab))
    }

    val currentAngle = flipAngle.value
    val rad = (currentAngle * PI / 180.0).toFloat()
    val sinFactor = sin(rad)
    val absSin = abs(sinFactor)

    val activeSideSubtitle = when (activeTab) {
        OfficialCardTab.STUDENT -> cs.sideStudent
        OfficialCardTab.RESIDENCE -> cs.sideResidence
        OfficialCardTab.TRANSPORT -> cs.sideTransport
    }

    val dragThresholdPx = with(density) { 48.dp.toPx() }
    val regNum = uiState.detailedInfo?.numeroInscription
        ?: uiState.selectedEnrollment?.numeroInscription
        ?: "—"

    val glassBg = if (palette.isDark) {
        Color(0xFF0F172A).copy(alpha = 0.78f)
    } else {
        Color.White.copy(alpha = 0.80f)
    }
    val glassBorder = if (palette.isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color.White.copy(alpha = 0.92f)
    }
    val chipBg = if (palette.isDark) {
        Color(0xFF1E293B).copy(alpha = 0.85f)
    } else {
        Color.White.copy(alpha = 0.78f)
    }
    val chipBorder = if (palette.isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color(0xFFE2E8F0)
    }

    Box(modifier = modifier.fillMaxWidth()) {
        // Subtle ambient aurora glow orbs behind the stage
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
                .alpha(if (palette.isDark) 0.22f else 0.36f)
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF67E8F9), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.16f),
                    radius = size.minDimension * 0.56f
                ),
                radius = size.minDimension * 0.56f,
                center = Offset(size.width * 0.88f, size.height * 0.16f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF6EE7B7), Color.Transparent),
                    center = Offset(size.width * 0.14f, size.height * 0.82f),
                    radius = size.minDimension * 0.62f
                ),
                radius = size.minDimension * 0.62f,
                center = Offset(size.width * 0.14f, size.height * 0.82f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Floating Glass Toolbar
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = glassBg,
                border = BorderStroke(1.dp, glassBorder),
                shadowElevation = if (palette.isDark) 8.dp else 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("student_card_back_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(chipBg)
                                .border(1.dp, chipBorder, RoundedCornerShape(11.dp))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = appStrings.backButtonLabel,
                                tint = palette.ink,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DarajaLogoMark(
                        size = 28.dp,
                        animated = false,
                        showHalo = false,
                        showSheen = false
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = cs.appTitle,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = activeSideSubtitle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (palette.isDark) Color(0xFF34D399) else Color(0xFF047857),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // AR / FR / EN toggle chip (48.dp touch target)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(11.dp))
                            .background(chipBg)
                            .border(1.dp, chipBorder, RoundedCornerShape(11.dp))
                            .clickable {
                                val next = when (cardLang) {
                                    AppLanguage.ARABIC -> AppLanguage.FRENCH
                                    AppLanguage.FRENCH -> AppLanguage.ENGLISH
                                    AppLanguage.ENGLISH -> AppLanguage.ARABIC
                                }
                                cardLangName = next.name
                            }
                            .padding(horizontal = 8.dp, vertical = 7.dp)
                            .testTag("card_lang_toggle_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = "Language",
                                tint = LiquidCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = cs.badge,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.ink
                            )
                        }
                    }

                    // Fullscreen toggle
                    IconButton(
                        onClick = { isFullscreen = true },
                        modifier = Modifier.testTag("card_fullscreen_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(chipBg)
                                .border(1.dp, chipBorder, RoundedCornerShape(11.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fullscreen,
                                contentDescription = cs.fullscreenLabel,
                                tint = if (palette.isDark) Color(0xFF34D399) else Color(0xFF047857),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Print / Save PDF button
                    IconButton(
                        enabled = !isExportingPdf,
                        onClick = {
                            if (isExportingPdf) return@IconButton
                            isExportingPdf = true
                            pdfErrorText = null
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    runCatching {
                                        CardPdfExporter.exportCards(
                                            context = context,
                                            uiState = uiState,
                                            lang = cardLang,
                                            acceptedResidence = acceptedResidence,
                                            activeTransport = activeTransport,
                                            hasTransportCard = true
                                        )
                                    }
                                }
                                isExportingPdf = false
                                result.onSuccess { res ->
                                    exportedPdf = res
                                }.onFailure {
                                    pdfErrorText = cs.pdfError
                                }
                            }
                        },
                        modifier = Modifier.testTag("card_export_pdf_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(chipBg)
                                .border(1.dp, chipBorder, RoundedCornerShape(11.dp))
                        ) {
                            if (isExportingPdf) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = LiquidEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Print,
                                    contentDescription = cs.printPdfLabel,
                                    tint = palette.ink,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Offline / sync badge
            if (uiState.lastSyncedIso != null || uiState.isStaleOffline) {
                OfficialSourceHeader(
                    lastSyncedIso = uiState.lastSyncedIso,
                    isStaleOffline = uiState.isStaleOffline
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 2. Silky 3D Diagonal Book-Page Flip Stage
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .padding(horizontal = 4.dp)
            ) {
                // Soft elliptical ground shadow expanding mid-flip
                Canvas(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(0.84f)
                        .height(28.dp)
                        .offset(y = 20.dp)
                        .graphicsLayer {
                            scaleX = 1f + absSin * 0.14f
                            scaleY = 1f + absSin * 0.22f
                            alpha = (0.72f - absSin * 0.18f).coerceIn(0.35f, 0.8f)
                        }
                ) {
                    val shadowColor = if (palette.isDark) {
                        Color.Black.copy(alpha = 0.58f)
                    } else {
                        Color(0xFF0F172A).copy(alpha = 0.24f)
                    }
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(shadowColor, Color.Transparent),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.width / 2f
                        ),
                        size = size
                    )
                }

                // 3D Card Container with tap-to-flip & horizontal drag scrubbing
                val cardStageModifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(availableTabs, isBackVisible, isFlipping) {
                        detectTapGestures {
                            if (!isFlipping) flipNext()
                        }
                    }
                    .pointerInput(availableTabs, isBackVisible, isFlipping) {
                        var startAngle = 0f
                        var targetNext = OfficialCardTab.TRANSPORT
                        detectHorizontalDragGestures(
                            onDragStart = {
                                if (isFlipping) return@detectHorizontalDragGestures
                                dragDistancePx = 0f
                                startAngle = flipAngle.value
                                targetNext = nextTabAfter(activeTab)
                                if (isBackVisible) {
                                    frontTab = targetNext
                                } else {
                                    backTab = targetNext
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                if (isFlipping) return@detectHorizontalDragGestures
                                change.consume()
                                dragDistancePx += dragAmount
                                val w = size.width.toFloat().coerceAtLeast(300f)
                                val deltaDeg = (dragDistancePx / w) * 180f
                                val nextAngle = (startAngle + deltaDeg).coerceIn(-180f, 360f)
                                scope.launch {
                                    flipAngle.snapTo(nextAngle)
                                }
                            },
                            onDragEnd = {
                                if (isFlipping) return@detectHorizontalDragGestures
                                scope.launch {
                                    isFlipping = true
                                    if (abs(dragDistancePx) > dragThresholdPx) {
                                        val goToBack = !isBackVisible
                                        isBackVisible = goToBack
                                        activeTab = targetNext
                                        val snapTarget = if (goToBack) 180f else 0f
                                        flipAngle.animateTo(
                                            targetValue = snapTarget,
                                            animationSpec = tween(
                                                durationMillis = (FLIP_DURATION_MS * 0.65f).roundToInt(),
                                                easing = FlipEasing
                                            )
                                        )
                                    } else {
                                        val revertTarget = if (isBackVisible) 180f else 0f
                                        flipAngle.animateTo(
                                            targetValue = revertTarget,
                                            animationSpec = tween(durationMillis = 280, easing = FlipEasing)
                                        )
                                    }
                                    dragDistancePx = 0f
                                    isFlipping = false
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    val revertTarget = if (isBackVisible) 180f else 0f
                                    flipAngle.animateTo(
                                        targetValue = revertTarget,
                                        animationSpec = tween(durationMillis = 250, easing = FlipEasing)
                                    )
                                    dragDistancePx = 0f
                                    isFlipping = false
                                }
                            }
                        )
                    }
                    .graphicsLayer {
                        rotationY = currentAngle
                        rotationX = absSin * 7f
                        rotationZ = -sinFactor * 2.2f
                        val liftScale = 1f + absSin * 0.025f
                        scaleX = liftScale
                        scaleY = liftScale
                        cameraDistance = 22f * density.density
                    }
                    .testTag("digital_student_card_flip")

                Box(modifier = cardStageModifier) {
                    val normAngle = ((currentAngle % 360f) + 360f) % 360f
                    val showingFront = normAngle <= 90f || normAngle >= 270f

                    if (showingFront) {
                        OfficialCardFace(
                            tab = frontTab,
                            uiState = uiState,
                            cardLang = cardLang,
                            absSin = absSin,
                            qrUrl = qrUrlFor(frontTab),
                            qrColor = qrColor,
                            residence = acceptedResidence,
                            transport = activeTransport,
                            hasTransportActive = hasTransportActive,
                            onOpenQr = { title, url -> qrModalPayload = title to url }
                        )
                    } else {
                        Box(modifier = Modifier.graphicsLayer { rotationY = 180f }) {
                            OfficialCardFace(
                                tab = backTab,
                                uiState = uiState,
                                cardLang = cardLang,
                                absSin = absSin,
                                qrUrl = qrUrlFor(backTab),
                                qrColor = qrColor,
                                residence = acceptedResidence,
                                transport = activeTransport,
                                hasTransportActive = hasTransportActive,
                                onOpenQr = { title, url -> qrModalPayload = title to url }
                            )
                        }
                    }
                }
            }

            // Flip hint
            Text(
                text = cs.flipHint,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = palette.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp)
            )

            // 3. Bottom Floating Glass Pill Switcher with Sliding Liquid Indicator
            CompositionLocalProvider(LocalLayoutDirection provides cardLayoutDir) {
                LiquidCardPillSwitcher(
                    tabs = availableTabs,
                    activeTab = activeTab,
                    strings = cs,
                    glassBg = glassBg,
                    glassBorder = glassBorder,
                    inactiveTextColor = if (palette.isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
                    onSelectTab = ::flipToTab
                )
            }

            // PDF Export Result Banner (Open / Share)
            AnimatedVisibility(
                visible = exportedPdf != null || pdfErrorText != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (pdfErrorText != null) palette.roseBg else palette.emeraldBg,
                    border = BorderStroke(
                        1.dp,
                        if (pdfErrorText != null) palette.roseFg.copy(alpha = 0.25f) else palette.emeraldFg.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                ) {
                    val result = exportedPdf
                    if (pdfErrorText != null) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = pdfErrorText.orEmpty(),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.roseFg,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { pdfErrorText = null }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = cs.btnClose,
                                    tint = palette.roseFg,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else if (result != null) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PictureAsPdf,
                                    contentDescription = null,
                                    tint = palette.emeraldFg,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${cs.pdfSavedPrefix} ${result.displayPath}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.emeraldFg,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(onClick = { exportedPdf = null }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = cs.btnClose,
                                        tint = palette.emeraldFg,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(
                                    onClick = { TranscriptPdfExporter.openPdfIntent(context, result.shareUri) }
                                ) {
                                    Text(cs.pdfOpenAction, color = palette.emeraldFg, fontWeight = FontWeight.Bold)
                                }
                                TextButton(
                                    onClick = { TranscriptPdfExporter.sharePdfIntent(context, result.shareUri, result.fileName) }
                                ) {
                                    Text(cs.pdfShareAction, color = palette.emeraldFg, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Quick action row (Flip / Enlarge QR) for comfortable one-handed use
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = glassBg,
                    border = BorderStroke(1.dp, glassBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { flipNext() }
                        .testTag("student_card_flip_button")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flip,
                            contentDescription = null,
                            tint = LiquidEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = appStrings.tapToFlipCard,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val currentQrUrl = qrUrlFor(activeTab)
                if (currentQrUrl.isNotBlank()) {
                    val activeTitle = when (activeTab) {
                        OfficialCardTab.STUDENT -> cs.studentCardTitle
                        OfficialCardTab.RESIDENCE -> cs.residenceCardTitle
                        OfficialCardTab.TRANSPORT -> cs.transportCardTitle
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LiquidEmerald.copy(alpha = if (palette.isDark) 0.18f else 0.10f),
                        border = BorderStroke(1.dp, LiquidEmerald.copy(alpha = 0.30f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { qrModalPayload = activeTitle to currentQrUrl }
                            .testTag("student_card_enlarge_qr_button")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = null,
                                tint = LiquidEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (cardLang) {
                                    AppLanguage.ARABIC -> "تكبير QR"
                                    AppLanguage.FRENCH -> "Agrandir QR"
                                    AppLanguage.ENGLISH -> "Zoom QR"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (palette.isDark) Color(0xFF34D399) else Color(0xFF047857),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    // Fullscreen Card Scanner Dialog
    if (isFullscreen) {
        Dialog(
            onDismissRequest = { isFullscreen = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = if (palette.isDark) {
                                listOf(Color(0xFF020617), Color(0xFF062823))
                            } else {
                                listOf(Color(0xFFECFEFF), Color(0xFFF0FDF4))
                            }
                        )
                    )
                    .padding(16.dp)
            ) {
                // Close fullscreen button
                IconButton(
                    onClick = { isFullscreen = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 24.dp)
                        .testTag("card_exit_fullscreen_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(glassBg)
                            .border(1.dp, glassBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FullscreenExit,
                            contentDescription = cs.exitFullscreenLabel,
                            tint = palette.ink,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Expanded card rotated nicely when phone is vertical, straight on wide screens
                BoxWithConstraints(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 72.dp)
                ) {
                    val isPortrait = maxHeight > maxWidth
                    if (isPortrait) {
                        val cardWidth = (maxHeight * 0.90f).coerceAtMost(maxWidth * 1.50f)
                        Box(
                            modifier = Modifier
                                .width(cardWidth)
                                .aspectRatio(OFFICIAL_CARD_ASPECT_RATIO)
                                .graphicsLayer { rotationZ = 90f }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { flipNext() }
                        ) {
                            OfficialCardFace(
                                tab = activeTab,
                                uiState = uiState,
                                cardLang = cardLang,
                                absSin = 0f,
                                qrUrl = qrUrlFor(activeTab),
                                qrColor = qrColor,
                                residence = acceptedResidence,
                                transport = activeTransport,
                                hasTransportActive = hasTransportActive,
                                onOpenQr = { title, url -> qrModalPayload = title to url }
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.86f)
                                .widthIn(max = 720.dp)
                                .aspectRatio(OFFICIAL_CARD_ASPECT_RATIO)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { flipNext() }
                        ) {
                            OfficialCardFace(
                                tab = activeTab,
                                uiState = uiState,
                                cardLang = cardLang,
                                absSin = 0f,
                                qrUrl = qrUrlFor(activeTab),
                                qrColor = qrColor,
                                residence = acceptedResidence,
                                transport = activeTransport,
                                hasTransportActive = hasTransportActive,
                                onOpenQr = { title, url -> qrModalPayload = title to url }
                            )
                        }
                    }
                }

                // Bottom pill switcher inside fullscreen
                CompositionLocalProvider(LocalLayoutDirection provides cardLayoutDir) {
                    LiquidCardPillSwitcher(
                        tabs = availableTabs,
                        activeTab = activeTab,
                        strings = cs,
                        glassBg = glassBg,
                        glassBorder = glassBorder,
                        inactiveTextColor = if (palette.isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
                        onSelectTab = ::flipToTab,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 24.dp)
                    )
                }
            }
        }
    }

    // Enlarged High-Contrast QR Code Modal
    qrModalPayload?.let { (title, url) ->
        OfficialCardQrModal(
            title = title,
            registrationNumber = regNum,
            qrUrl = url,
            qrColor = qrColor,
            strings = cs,
            onDismiss = { qrModalPayload = null }
        )
    }
}

@Composable
private fun LiquidCardPillSwitcher(
    tabs: List<OfficialCardTab>,
    activeTab: OfficialCardTab,
    strings: OfficialCardStrings,
    glassBg: Color,
    glassBorder: Color,
    inactiveTextColor: Color,
    onSelectTab: (OfficialCardTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeIndex = tabs.indexOf(activeTab).coerceAtLeast(0)
    val count = tabs.size.coerceAtLeast(1)

    Surface(
        shape = RoundedCornerShape(99.dp),
        color = glassBg,
        border = BorderStroke(1.dp, glassBorder),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 390.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .height(48.dp)
        ) {
            val slotWidth = maxWidth / count
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * activeIndex,
                animationSpec = tween(durationMillis = PILL_DURATION_MS, easing = FlipEasing),
                label = "liquid_pill_offset"
            )
            val density = LocalDensity.current

            // Sliding liquid gradient indicator (#06B6D4 -> #059669)
            Box(
                modifier = Modifier
                    .offset {
                        val px = with(density) { indicatorOffset.roundToPx() }
                        IntOffset(x = px, y = 0)
                    }
                    .width(slotWidth)
                    .fillMaxHeight()
                    .shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(99.dp),
                        ambientColor = LiquidEmerald.copy(alpha = 0.42f),
                        spotColor = LiquidEmerald.copy(alpha = 0.42f)
                    )
                    .clip(RoundedCornerShape(99.dp))
                    .background(
                        Brush.linearGradient(listOf(LiquidCyan, LiquidEmerald))
                    )
            )

            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEach { tab ->
                    val active = tab == activeTab
                    val label = when (tab) {
                        OfficialCardTab.STUDENT -> strings.tabStudent
                        OfficialCardTab.RESIDENCE -> strings.tabResidence
                        OfficialCardTab.TRANSPORT -> strings.tabTransport
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(99.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelectTab(tab) }
                            .padding(horizontal = 8.dp)
                            .testTag("card_tab_${tab.name.lowercase()}")
                    ) {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Bold,
                            color = if (active) Color.White else inactiveTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
