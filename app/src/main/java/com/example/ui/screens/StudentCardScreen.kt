package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.api.ProgresEndpoints
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.ui.components.GlassCard
import com.example.ui.components.MintIconBadge
import com.example.ui.components.OfficialSourceHeader
import com.example.ui.components.QrCodeCanvas
import com.example.ui.theme.BadgeCardBg
import com.example.ui.theme.BadgeCardFg
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MatteCardBorder
import com.example.ui.theme.MatteCardSurface
import com.example.ui.theme.MatteDarkBorder
import com.example.ui.theme.MatteDarkPrimary
import com.example.ui.theme.MatteDarkSurface
import com.example.ui.theme.MatteDarkTinted
import com.example.ui.theme.MatteHeroBadgeBg
import com.example.ui.theme.MatteHeroSubtext
import com.example.ui.theme.MatteHeroSurface
import com.example.ui.theme.MatteHeroText
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.TabularGradeTextStyle
import com.example.viewmodel.DarajaUiState

private val ExpiredQrRed = Color(0xFFF24C4C)

@Composable
fun StudentCardScreen(
    uiState: DarajaUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val strings = LocalDarajaStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    val isDark = LocalIsDarkTheme.current
    var isFlipped by rememberSaveable { mutableStateOf(false) }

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
    val qrColor = if (isCurrentAcademicYear) Color.Black else ExpiredQrRed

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

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header row
        val borderColor = if (isDark) MatteDarkBorder else MatteCardBorder
        val cardFg = if (isDark) MatteDarkPrimary else BadgeCardFg
        val cardBg = if (isDark) MatteDarkTinted else BadgeCardBg
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("student_card_back_button")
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
                icon = Icons.Rounded.Badge,
                containerSize = 44.dp,
                iconSize = 24.dp,
                cornerRadius = 14.dp,
                tint = cardFg,
                backgroundColor = cardBg
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.digitalCardTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = strings.digitalCardSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (uiState.lastSyncedIso != null || uiState.isStaleOffline) {
            OfficialSourceHeader(
                lastSyncedIso = uiState.lastSyncedIso,
                isStaleOffline = uiState.isStaleOffline
            )
        }

        // Validity badge
        val validFg = if (isCurrentAcademicYear) {
            if (isDark) Color(0xFF6CD3A4) else StatusSuccessFg
        } else {
            if (isDark) Color(0xFFE58288) else StatusErrorFg
        }
        val validBg = if (isCurrentAcademicYear) {
            if (isDark) Color(0xFF19382A) else StatusSuccessBg
        } else {
            if (isDark) Color(0xFF3C1A1E) else StatusErrorBg
        }
        Surface(
            color = validBg,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = if (isCurrentAcademicYear) strings.cardValidCurrentYear else strings.cardExpiredOldYear,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = validFg
                )
                Text(
                    text = BidiText.ltr(selectedEnroll?.anneeAcademiqueCode ?: strings.missingDash),
                    style = TabularGradeTextStyle.copy(fontWeight = FontWeight.Bold),
                    color = validFg
                )
            }
        }

        // 3D Flippable Card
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
                    qrUrl = if (uuid.isNotBlank()) ProgresEndpoints.inscriptionQrUrl(uuid) else "",
                    qrColor = qrColor
                )
            } else {
                Box(
                    modifier = Modifier.graphicsLayer { rotationY = 180f }
                ) {
                    StudentCardBack(
                        uiState = uiState,
                        isArabic = isArabic,
                        uuid = uuid,
                        qrColor = qrColor,
                        residence = acceptedResidence,
                        hasTransport = hasTransportBack,
                        transport = activeTransport
                    )
                }
            }
        }

        // Flip hint button
        GlassCard(
            cornerRadius = 16.dp,
            contentPadding = 14.dp,
            onClick = { isFlipped = !isFlipped },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_card_flip_button")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MintIconBadge(
                    icon = Icons.Rounded.Flip,
                    contentDescription = strings.tapToFlipCard,
                    containerSize = 36.dp,
                    iconSize = 20.dp,
                    cornerRadius = 10.dp,
                    tint = cardFg,
                    backgroundColor = cardBg
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${strings.tapToFlipCard} • ${if (isFlipped) strings.frontSideLabel else strings.backSideLabel}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = cardFg
                )
            }
        }
    }
}

@Composable
private fun StudentCardFront(
    uiState: DarajaUiState,
    isArabic: Boolean,
    qrUrl: String,
    qrColor: Color
) {
    val strings = LocalDarajaStrings.current
    val basic = uiState.basicInfo
    val detailed = uiState.detailedInfo
    val enroll = uiState.selectedEnrollment

    val photo = remember(uiState.profileImageBase64) {
        decodeCardBase64Bitmap(uiState.profileImageBase64)
    }
    val logo = remember(uiState.institutionLogoBase64) {
        decodeCardBase64Bitmap(uiState.institutionLogoBase64)
    }

    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MatteHeroSurface)
            .border(BorderStroke(1.dp, MatteHeroBadgeBg), shape = shape)
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Top institutional bar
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
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MatteHeroBadgeBg)
                    ) {
                        if (logo != null) {
                            Image(
                                bitmap = logo.asImageBitmap(),
                                contentDescription = "University Logo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().padding(3.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = strings.studentIdentityCard,
                            style = MaterialTheme.typography.titleMedium,
                            color = MatteHeroText,
                            fontWeight = FontWeight.Bold
                        )
                        val uniName = if (isArabic) {
                            enroll?.llEtablissementArabe ?: enroll?.llEtablissementLatin
                        } else {
                            enroll?.llEtablissementLatin ?: enroll?.llEtablissementArabe
                        } ?: strings.missingDash
                        Text(
                            text = BidiText.auto(uniName),
                            style = MaterialTheme.typography.labelSmall,
                            color = MatteHeroSubtext,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.Badge,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            HorizontalDivider(color = MatteHeroBadgeBg)

            // Photo + names + birth
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(78.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MatteHeroBadgeBg)
                        .border(1.dp, MatteHeroSubtext, RoundedCornerShape(16.dp))
                ) {
                    if (photo != null) {
                        Image(
                            bitmap = photo.asImageBitmap(),
                            contentDescription = strings.studentIdentityCard,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val nameAr = when {
                        basic != null -> "${basic.prenomArabe} ${basic.nomArabe}"
                        detailed != null -> "${detailed.individuPrenomArabe} ${detailed.individuNomArabe}"
                        else -> strings.missingDash
                    }
                    val nameLt = when {
                        basic != null -> "${basic.prenomLatin} ${basic.nomLatin}"
                        detailed != null -> "${detailed.individuPrenomLatin} ${detailed.individuNomLatin}"
                        else -> strings.missingDash
                    }
                    Text(
                        text = BidiText.auto(nameAr),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MatteHeroText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = BidiText.ltr(nameLt),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MatteHeroText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val birthPlace = if (isArabic) basic?.lieuNaissanceArabe else basic?.lieuNaissance
                    val birthStr = "${BidiText.ltr(basic?.dateNaissance ?: strings.missingDash)} • ${BidiText.auto(birthPlace ?: strings.missingDash)}"
                    Text(
                        text = birthStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MatteHeroSubtext,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Academic info + QR code row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val domain = if (isArabic) enroll?.ofLlDomaineArabe ?: enroll?.ofLlDomaine else enroll?.ofLlDomaine ?: enroll?.ofLlDomaineArabe
                    val filiere = if (isArabic) enroll?.ofLlFiliereArabe ?: enroll?.ofLlFiliere else enroll?.ofLlFiliere ?: enroll?.ofLlFiliereArabe
                    val level = if (isArabic) detailed?.niveauLibelleLongAr ?: enroll?.niveauLibelleLongAr else detailed?.niveauLibelleLongLt ?: enroll?.niveauLibelleLongLt
                    val matricule = detailed?.numeroInscription ?: enroll?.numeroInscription ?: strings.missingDash
                    val yearCode = enroll?.anneeAcademiqueCode ?: strings.missingDash

                    CardInfoLine(strings.domainAndFiliereLabel, listOfNotNull(domain, filiere).joinToString(" • ").ifBlank { strings.missingDash })
                    CardInfoLine(strings.cycleAndLevel, level ?: strings.missingDash)
                    CardInfoLine(strings.registrationNumShort, BidiText.ltr(matricule), isTabular = true)
                    CardInfoLine(strings.academicYearLabel, BidiText.ltr(yearCode), isTabular = true)
                }

                if (qrUrl.isNotBlank()) {
                    QrCodeCanvas(
                        content = qrUrl,
                        foregroundColor = qrColor,
                        contentDescriptionText = "Student verification QR",
                        modifier = Modifier.size(104.dp)
                    )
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
    residence: com.example.api.AccommodationInfo?,
    hasTransport: Boolean,
    transport: com.example.api.TransportStatus?
) {
    val strings = LocalDarajaStrings.current
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MatteHeroSurface)
            .border(BorderStroke(1.dp, MatteHeroBadgeBg), shape = shape)
            .padding(18.dp)
    ) {
        when {
            residence != null -> {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MatteHeroBadgeBg)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HomeWork,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = strings.residenceCardTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MatteHeroText,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    HorizontalDivider(color = MatteHeroBadgeBg)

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
                        if (uuid.isNotBlank()) {
                            QrCodeCanvas(
                                content = ProgresEndpoints.hebergementQrUrl(uuid),
                                foregroundColor = qrColor,
                                contentDescriptionText = "Residence verification QR",
                                modifier = Modifier.size(108.dp)
                            )
                        }
                    }
                }
            }

            hasTransport -> {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MatteHeroBadgeBg)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsBus,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = strings.transportCardTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MatteHeroText,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    HorizontalDivider(color = MatteHeroBadgeBg)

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
                            CardInfoLine(strings.transportCardTitle, if (uiState.detailedInfo?.transportPaye == true || transport?.paid == true) strings.transportPaid else label ?: strings.clearedBadge)
                            if (!wilaya.isNullOrBlank()) {
                                CardInfoLine(strings.residenceLabel, wilaya)
                            }
                            CardInfoLine(strings.academicYearLabel, BidiText.ltr(transport?.anneeAcademiqueCode ?: uiState.selectedEnrollment?.anneeAcademiqueCode ?: strings.missingDash), isTabular = true)
                        }
                        if (uuid.isNotBlank()) {
                            QrCodeCanvas(
                                content = ProgresEndpoints.transportQrUrl(uuid),
                                foregroundColor = qrColor,
                                contentDescriptionText = "Transport verification QR",
                                modifier = Modifier.size(108.dp)
                            )
                        }
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Badge,
                        contentDescription = null,
                        tint = MatteHeroSubtext,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = strings.noActiveBackCard,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MatteHeroSubtext,
                        textAlign = TextAlign.Center
                    )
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
            color = MatteHeroSubtext,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = BidiText.auto(value),
            style = if (isTabular) TabularGradeTextStyle.copy(color = MatteHeroText)
            else MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MatteHeroText,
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
