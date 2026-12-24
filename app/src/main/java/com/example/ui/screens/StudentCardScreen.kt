package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.produceState
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.network.StudentMediaCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.api.AccommodationInfo
import com.example.api.ProgresEndpoints
import com.example.api.TransportStatus
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.ui.components.DarajaLogoMark
import com.example.ui.components.GlassCard
import com.example.ui.components.OfficialSourceHeader
import com.example.ui.components.QrCodeCanvas
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.TabularGradeTextStyle
import com.example.viewmodel.DarajaUiState

private val ExpiredQrRed = Color(0xFFDC2626)

@Composable
fun StudentCardScreen(
    uiState: DarajaUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val strings = LocalDarajaStrings.current
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    val isArabic = lang == AppLanguage.ARABIC

    var isFlipped by rememberSaveable { mutableStateOf(false) }
    var fullScreenQrPayload by remember { mutableStateOf<Pair<String, String>?>(null) }

    val flipRotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "card_flip_rotation"
    )
    val density = LocalDensity.current.density

    val selectedEnroll = uiState.selectedEnrollment
    val currentYear = uiState.currentAcademicYear
    val isCurrentAcademicYear = remember(selectedEnroll, currentYear) {
        if (selectedEnroll == null || currentYear == null) true
        else selectedEnroll.anneeAcademiqueId == currentYear.id ||
            selectedEnroll.anneeAcademiqueCode == currentYear.code
    }
    val qrColor = if (isCurrentAcademicYear) Color(0xFF0F1F18) else ExpiredQrRed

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
    val hasTransportBack = activeTransport != null || uiState.detailedInfo?.transportPaye == true

    val inscriptionQrUrl = if (uuid.isNotBlank()) ProgresEndpoints.inscriptionQrUrl(uuid) else ""
    val residenceQrUrl = if (uuid.isNotBlank()) ProgresEndpoints.hebergementQrUrl(uuid) else ""
    val transportQrUrl = if (uuid.isNotBlank()) ProgresEndpoints.transportQrUrl(uuid) else ""

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("student_card_back_button")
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.digitalCardTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink
                )
                Text(
                    text = strings.digitalCardSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted
                )
            }
        }

        if (uiState.lastSyncedIso != null || uiState.isStaleOffline) {
            OfficialSourceHeader(
                lastSyncedIso = uiState.lastSyncedIso,
                isStaleOffline = uiState.isStaleOffline
            )
        }

        // Front / Back segmented switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surface2)
                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val frontLabel = strings.frontSideLabel
            val backLabel = when {
                acceptedResidence != null -> strings.residenceCardTitle
                hasTransportBack -> strings.transportCardTitle
                else -> strings.backSideLabel
            }
            listOf(frontLabel to false, backLabel to true).forEach { (label, targetFlip) ->
                val active = isFlipped == targetFlip
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) palette.green else Color.Transparent)
                        .clickable { isFlipped = targetFlip }
                        .padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (active) Color.White else palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 3D Flippable Signature Emerald Hero Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    rotationY = flipRotation
                    cameraDistance = 12f * density
                }
                .clickable { isFlipped = !isFlipped }
                .testTag("digital_student_card_flip")
        ) {
            if (flipRotation <= 90f) {
                StudentCardFront(
                    uiState = uiState,
                    isArabic = isArabic,
                    qrUrl = inscriptionQrUrl,
                    qrColor = qrColor,
                    onOpenQr = {
                        if (inscriptionQrUrl.isNotBlank()) {
                            fullScreenQrPayload = strings.studentIdentityCard to inscriptionQrUrl
                        }
                    }
                )
            } else {
                Box(modifier = Modifier.graphicsLayer { rotationY = 180f }) {
                    StudentCardBack(
                        uiState = uiState,
                        isArabic = isArabic,
                        uuid = uuid,
                        qrColor = qrColor,
                        residence = acceptedResidence,
                        hasTransport = hasTransportBack,
                        transport = activeTransport,
                        onOpenQr = { title, url ->
                            if (url.isNotBlank()) fullScreenQrPayload = title to url
                        }
                    )
                }
            }
        }

        // Quick action row (Flip card + Enlarge QR)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassCard(
                cornerRadius = 16.dp,
                contentPadding = 12.dp,
                onClick = { isFlipped = !isFlipped },
                modifier = Modifier
                    .weight(1f)
                    .testTag("student_card_flip_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(32.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flip,
                        contentDescription = null,
                        tint = palette.green,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.tapToFlipCard,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.green,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val currentQrUrl = when {
                !isFlipped -> inscriptionQrUrl
                acceptedResidence != null -> residenceQrUrl
                hasTransportBack -> transportQrUrl
                else -> inscriptionQrUrl
            }
            val currentQrTitle = when {
                !isFlipped -> strings.studentIdentityCard
                acceptedResidence != null -> strings.residenceCardTitle
                hasTransportBack -> strings.transportCardTitle
                else -> strings.studentIdentityCard
            }
            if (currentQrUrl.isNotBlank()) {
                GlassCard(
                    cornerRadius = 16.dp,
                    contentPadding = 12.dp,
                    backgroundColorOverride = palette.greenSoft,
                    borderColorOverride = palette.green.copy(alpha = 0.22f),
                    onClick = { fullScreenQrPayload = currentQrTitle to currentQrUrl },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("student_card_enlarge_qr_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(32.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = null,
                            tint = palette.green,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) "تكبير QR" else "Agrandir QR",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.green,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Grouped info-list card (22.dp radius, hairline dividers)
        val basic = uiState.basicInfo
        val enroll = uiState.selectedEnrollment
        val birthPlace = if (isArabic) basic?.lieuNaissanceArabe ?: basic?.lieuNaissance else basic?.lieuNaissance ?: basic?.lieuNaissanceArabe
        val universityName = if (isArabic) enroll?.llEtablissementArabe ?: enroll?.llEtablissementLatin else enroll?.llEtablissementLatin ?: enroll?.llEtablissementArabe
        val statusText = if (isCurrentAcademicYear) {
            when (lang) {
                AppLanguage.ARABIC -> "مسجل"
                AppLanguage.FRENCH -> "Inscrit"
                AppLanguage.ENGLISH -> "Enrolled"
            }
        } else {
            when (lang) {
                AppLanguage.ARABIC -> "سنة سابقة"
                AppLanguage.FRENCH -> "Année précédente"
                AppLanguage.ENGLISH -> "Previous year"
            }
        }
        val validityText = if (isCurrentAcademicYear) strings.cardValidCurrentYear else strings.cardExpiredOldYear

        val rows = listOf(
            Triple(
                if (isArabic) "تاريخ الميلاد" else if (lang == AppLanguage.FRENCH) "Date de naissance" else "Birth Date",
                BidiText.ltr(basic?.dateNaissance ?: strings.missingDash),
                true
            ),
            Triple(
                if (isArabic) "مكان الميلاد" else if (lang == AppLanguage.FRENCH) "Lieu de naissance" else "Birth Place",
                BidiText.auto(birthPlace ?: strings.missingDash),
                false
            ),
            Triple(
                if (isArabic) "السنة الجامعية" else if (lang == AppLanguage.FRENCH) "Année universitaire" else "Academic Year",
                BidiText.ltr(enroll?.anneeAcademiqueCode ?: strings.missingDash),
                true
            ),
            Triple(
                if (isArabic) "الكلية / المؤسسة" else if (lang == AppLanguage.FRENCH) "Établissement" else "Institution",
                BidiText.auto(universityName ?: strings.missingDash),
                false
            ),
            Triple(
                if (isArabic) "الحالة" else if (lang == AppLanguage.FRENCH) "Statut" else "Status",
                statusText,
                false
            ),
            Triple(
                if (isArabic) "صلاحية البطاقة" else if (lang == AppLanguage.FRENCH) "Validité de la carte" else "Card Validity",
                validityText,
                false
            )
        )

        // 2-column frosted field tiles inside 24.dp GlassCard
        GlassCard(
            cornerRadius = 24.dp,
            contentPadding = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rows.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { (label, value, isTabular) ->
                            val isValidityTile = label == rows.last().first
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(palette.surface2)
                                    .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 12.dp, vertical = 11.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isValidityTile) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(if (isCurrentAcademicYear) palette.emeraldBg else palette.roseBg)
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = value,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isCurrentAcademicYear) palette.emeraldFg else palette.roseFg,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = value,
                                            style = if (isTabular) TabularGradeTextStyle.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = palette.ink
                                            ) else MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = palette.ink,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    // Full-screen QR Dialog
    fullScreenQrPayload?.let { (title, url) ->
        AlertDialog(
            onDismissRequest = { fullScreenQrPayload = null },
            containerColor = palette.surface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { fullScreenQrPayload = null }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.cancelLabel,
                            tint = palette.muted
                        )
                    }
                }
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        QrCodeCanvas(
                            content = url,
                            foregroundColor = qrColor,
                            contentDescriptionText = title,
                            modifier = Modifier
                                .padding(14.dp)
                                .size(220.dp)
                        )
                    }
                    val matricule = uiState.detailedInfo?.numeroInscription
                        ?: uiState.selectedEnrollment?.numeroInscription
                    if (!matricule.isNullOrBlank()) {
                        Text(
                            text = BidiText.ltr(matricule),
                            style = TabularGradeTextStyle.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.green
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { fullScreenQrPayload = null }) {
                    Text(
                        text = if (isArabic) "إغلاق" else "Fermer",
                        color = palette.green,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}

@Composable
private fun StudentCardFront(
    uiState: DarajaUiState,
    isArabic: Boolean,
    qrUrl: String,
    qrColor: Color,
    onOpenQr: () -> Unit
) {
    val strings = LocalDarajaStrings.current
    val palette = LocalDarajaPalette.current
    val basic = uiState.basicInfo
    val detailed = uiState.detailedInfo
    val enroll = uiState.selectedEnrollment

    val photo by produceState<Bitmap?>(initialValue = null, uiState.profileImageBase64) {
        value = StudentMediaCache.decodeBitmapOffMain(uiState.profileImageBase64)
    }
    val logo by produceState<Bitmap?>(initialValue = null, uiState.institutionLogoBase64) {
        value = StudentMediaCache.decodeBitmapOffMain(uiState.institutionLogoBase64)
    }

    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.cardHeroBrush)
    ) {
        // Subtle circular decorative overlays matching the signature emerald card
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.minDimension * 0.62f,
                center = Offset(size.width * 0.92f, size.height * 0.06f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = size.minDimension * 0.48f,
                center = Offset(size.width * 0.08f, size.height * 0.96f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card top bar: دارجة + mini د badge (or university logo)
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
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.18f))
                    ) {
                        val resolvedLogo = logo
                        if (resolvedLogo != null) {
                            Image(
                                bitmap = resolvedLogo.asImageBitmap(),
                                contentDescription = "University Logo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().padding(3.dp)
                            )
                        } else {
                            DarajaLogoMark(
                                size = 34.dp,
                                animated = false,
                                showHalo = false,
                                showSheen = false
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (isArabic) "درجة" else "Daraja",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = strings.studentIdentityCard,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.80f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Icon(
                    imageVector = Icons.Rounded.Badge,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(22.dp)
                )
            }

            // 68.dp rounded-square avatar + student name / program / university
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.18f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                ) {
                    val resolvedPhoto = photo
                    if (resolvedPhoto != null) {
                        Image(
                            bitmap = resolvedPhoto.asImageBitmap(),
                            contentDescription = strings.studentIdentityCard,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val namePrimary = when {
                        basic != null -> if (isArabic) "${basic.prenomArabe} ${basic.nomArabe}" else "${basic.prenomLatin} ${basic.nomLatin}"
                        detailed != null -> if (isArabic) "${detailed.individuPrenomArabe} ${detailed.individuNomArabe}" else "${detailed.individuPrenomLatin} ${detailed.individuNomLatin}"
                        else -> strings.missingDash
                    }
                    val level = if (isArabic) detailed?.niveauLibelleLongAr ?: enroll?.niveauLibelleLongAr else detailed?.niveauLibelleLongLt ?: enroll?.niveauLibelleLongLt
                    val filiere = if (isArabic) enroll?.ofLlFiliereArabe ?: enroll?.ofLlFiliere else enroll?.ofLlFiliere ?: enroll?.ofLlFiliereArabe
                    val uniName = if (isArabic) enroll?.llEtablissementArabe ?: enroll?.llEtablissementLatin else enroll?.llEtablissementLatin ?: enroll?.llEtablissementArabe

                    Text(
                        text = BidiText.auto(namePrimary),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val progLine = listOfNotNull(level, filiere).joinToString(" • ").ifBlank { strings.missingDash }
                    Text(
                        text = BidiText.auto(progLine),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!uniName.isNullOrBlank()) {
                        Text(
                            text = BidiText.auto(uniName),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.18f), thickness = 1.dp)

            // LTR registration number + tappable white rounded QR container
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val matricule = detailed?.numeroInscription ?: enroll?.numeroInscription ?: strings.missingDash
                    Text(
                        text = strings.registrationNumShort,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.74f)
                    )
                    Text(
                        text = BidiText.ltr(matricule),
                        style = TabularGradeTextStyle.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (qrUrl.isNotBlank()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .clickable(onClick = onOpenQr)
                            .padding(4.dp)
                            .testTag("student_card_qr_thumb")
                    ) {
                        QrCodeCanvas(
                            content = qrUrl,
                            foregroundColor = qrColor,
                            contentDescriptionText = "Student verification QR",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentCardBack(
    uiState: DarajaUiState,
    isArabic: Boolean,
    uuid: String,
    qrColor: Color,
    residence: AccommodationInfo?,
    hasTransport: Boolean,
    transport: TransportStatus?,
    onOpenQr: (String, String) -> Unit
) {
    val strings = LocalDarajaStrings.current
    val palette = LocalDarajaPalette.current
    val shape = RoundedCornerShape(28.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.cardHeroBrush)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.minDimension * 0.58f,
                center = Offset(size.width * 0.1f, size.height * 0.12f)
            )
        }

        Box(modifier = Modifier.padding(20.dp)) {
            when {
                residence != null -> {
                    val qrUrl = if (uuid.isNotBlank()) ProgresEndpoints.hebergementQrUrl(uuid) else ""
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .padding(4.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.logo_onou),
                                    contentDescription = "ONOU",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column {
                                Text(
                                    text = strings.residenceCardTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = if (isArabic) "الديوان الوطني للخدمات الجامعية • ONOU" else "ONOU • Résidence Universitaire",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.18f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val dou = if (isArabic) residence.douLabelAr ?: residence.douLabelFr else residence.douLabelFr ?: residence.douLabelAr
                                val res = if (isArabic) residence.residenceLabelAr ?: residence.residenceLabelFr else residence.residenceLabelFr ?: residence.residenceLabelAr
                                val pavRoom = listOfNotNull(residence.pavillon, residence.chambre).joinToString(" / ").ifBlank { strings.missingDash }

                                CardInfoLine(strings.douLabel, dou ?: strings.missingDash)
                                CardInfoLine(strings.residenceLabel, res ?: residence.residenceCode ?: strings.missingDash)
                                CardInfoLine(strings.pavilionRoomLabel, BidiText.ltr(pavRoom), isTabular = true)
                                CardInfoLine(strings.academicYearLabel, BidiText.ltr(residence.anneeAcademiqueCode ?: uiState.selectedEnrollment?.anneeAcademiqueCode ?: strings.missingDash), isTabular = true)
                            }
                            if (qrUrl.isNotBlank()) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(92.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White)
                                        .clickable { onOpenQr(strings.residenceCardTitle, qrUrl) }
                                        .padding(6.dp)
                                ) {
                                    QrCodeCanvas(
                                        content = qrUrl,
                                        foregroundColor = qrColor,
                                        contentDescriptionText = "Residence verification QR",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }

                hasTransport -> {
                    val qrUrl = if (uuid.isNotBlank()) ProgresEndpoints.transportQrUrl(uuid) else ""
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .padding(4.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.logo_onou),
                                    contentDescription = "ONOU",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column {
                                Text(
                                    text = strings.transportCardTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = if (isArabic) "الديوان الوطني للخدمات الجامعية • ONOU" else "ONOU • Transport Universitaire",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.18f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val label = if (isArabic) transport?.refLibelleAr ?: transport?.refLibelleFr else transport?.refLibelleFr ?: transport?.refLibelleAr
                                val wilaya = if (isArabic) transport?.wilayaLabelAr ?: transport?.wilayaLabelFr else transport?.wilayaLabelFr ?: transport?.wilayaLabelAr
                                CardInfoLine(
                                    strings.transportCardTitle,
                                    if (uiState.detailedInfo?.transportPaye == true || transport?.paid == true) strings.transportPaid else label ?: strings.clearedBadge
                                )
                                if (!wilaya.isNullOrBlank()) {
                                    CardInfoLine(strings.residenceLabel, wilaya)
                                }
                                CardInfoLine(strings.academicYearLabel, BidiText.ltr(transport?.anneeAcademiqueCode ?: uiState.selectedEnrollment?.anneeAcademiqueCode ?: strings.missingDash), isTabular = true)
                            }
                            if (qrUrl.isNotBlank()) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(92.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White)
                                        .clickable { onOpenQr(strings.transportCardTitle, qrUrl) }
                                        .padding(6.dp)
                                ) {
                                    QrCodeCanvas(
                                        content = qrUrl,
                                        foregroundColor = qrColor,
                                        contentDescriptionText = "Transport verification QR",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = strings.noActiveBackCard,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CardInfoLine(
    label: String,
    value: String,
    isTabular: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = BidiText.auto(value),
            style = if (isTabular) TabularGradeTextStyle.copy(color = Color.White, fontWeight = FontWeight.Bold)
            else MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun decodeCardBase64Bitmap(base64Str: String?): Bitmap? {
    if (base64Str.isNullOrBlank()) return null
    return try {
        val clean = base64Str.substringAfter("base64,", base64Str)
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}
