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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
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
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.components.OfficialSourceHeader
import com.example.ui.components.QrCodeCanvas
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GradeCoral
import com.example.ui.theme.GradeEmerald
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MintAccent
import com.example.ui.theme.SageEnd
import com.example.ui.theme.SageLight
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("student_card_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = strings.backButtonLabel,
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.digitalCardTitle,
                    style = MaterialTheme.typography.headlineMedium,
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
        Surface(
            color = (if (isCurrentAcademicYear) GradeEmerald else GradeCoral).copy(alpha = 0.14f),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(
                1.dp,
                (if (isCurrentAcademicYear) GradeEmerald else GradeCoral).copy(alpha = 0.38f)
            ),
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
                    color = if (isCurrentAcademicYear) GradeEmerald else GradeCoral
                )
                Text(
                    text = BidiText.ltr(selectedEnroll?.anneeAcademiqueCode ?: strings.missingDash),
                    style = TabularGradeTextStyle,
                    color = if (isCurrentAcademicYear) GradeEmerald else GradeCoral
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
            cornerRadius = 20.dp,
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
                Icon(
                    imageVector = Icons.Outlined.Flip,
                    contentDescription = strings.tapToFlipCard,
                    tint = if (isDark) MintAccent else EmeraldDeep,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${strings.tapToFlipCard} • ${if (isFlipped) strings.frontSideLabel else strings.backSideLabel}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isDark) MintAccent else EmeraldDeep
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

    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF153B2B),
                        Color(0xFF1B4B36),
                        Color(0xFF112F23)
                    )
                )
            )
            .border(
                BorderStroke(
                    1.2.dp,
                    Brush.linearGradient(listOf(MintAccent.copy(alpha = 0.65f), SageLight.copy(alpha = 0.55f)))
                ),
                shape = shape
            )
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
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.12f))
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
                                imageVector = Icons.Outlined.School,
                                contentDescription = null,
                                tint = SageLight,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = strings.studentIdentityCard,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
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
                            color = Color(0xFFCBD5E1),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Outlined.Badge,
                    contentDescription = null,
                    tint = MintAccent.copy(alpha = 0.9f),
                    modifier = Modifier.size(22.dp)
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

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
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, MintAccent.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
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
                            imageVector = Icons.Outlined.Person,
                            contentDescription = null,
                            tint = SageLight,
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
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = BidiText.ltr(nameLt),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFE2E8F0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val birthPlace = if (isArabic) basic?.lieuNaissanceArabe else basic?.lieuNaissance
                    val birthStr = "${BidiText.ltr(basic?.dateNaissance ?: strings.missingDash)} • ${BidiText.auto(birthPlace ?: strings.missingDash)}"
                    Text(
                        text = birthStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8),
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
    val shape = RoundedCornerShape(28.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF112F23),
                        Color(0xFF184432),
                        Color(0xFF1E503A)
                    )
                )
            )
            .border(
                BorderStroke(
                    1.2.dp,
                    Brush.linearGradient(listOf(SageEnd.copy(alpha = 0.55f), MintAccent.copy(alpha = 0.65f)))
                ),
                shape = shape
            )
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
                                .size(40.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(MintAccent.copy(alpha = 0.22f))
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.HomeWork,
                                contentDescription = null,
                                tint = SageLight,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = strings.residenceCardTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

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
                                .size(40.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(MintAccent.copy(alpha = 0.22f))
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DirectionsBus,
                                contentDescription = null,
                                tint = SageLight,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = strings.transportCardTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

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
                        imageVector = Icons.Outlined.Badge,
                        contentDescription = null,
                        tint = SageLight.copy(alpha = 0.85f),
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = strings.noActiveBackCard,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1),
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
            color = Color(0xFF94A3B8),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = BidiText.auto(value),
            style = if (isTabular) TabularGradeTextStyle.copy(color = Color.White)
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
