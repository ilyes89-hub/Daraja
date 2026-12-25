package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.api.AccommodationInfo
import com.example.api.TransportStatus
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.network.StudentMediaCache
import com.example.ui.components.DarajaLogoMark
import com.example.ui.components.QrCodeCanvas
import com.example.viewmodel.DarajaUiState
import kotlin.math.cos
import kotlin.math.sin

const val OFFICIAL_CARD_ASPECT_RATIO = 1.586f

enum class OfficialCardTab {
    STUDENT,
    RESIDENCE,
    TRANSPORT
}

data class OfficialCardStrings(
    val badge: String,
    val appTitle: String,
    val sideStudent: String,
    val sideResidence: String,
    val sideTransport: String,
    val republic: String,
    val ministry: String,
    val douName: String,
    val studentCardTitle: String,
    val residenceCardTitle: String,
    val transportCardTitle: String,
    val academicYearPrefix: String,
    val lblLast: String,
    val lblFirst: String,
    val lblDob: String,
    val lblField: String,
    val lblBranch: String,
    val lblLevel: String,
    val lblResidence: String,
    val lblRoom: String,
    val lblWilaya: String,
    val lblStatus: String,
    val residenceActive: String,
    val residenceExternal: String,
    val transportActive: String,
    val transportInactive: String,
    val flipHint: String,
    val tabStudent: String,
    val tabResidence: String,
    val tabTransport: String,
    val qrHint: String,
    val btnClose: String,
    val pdfSavedPrefix: String,
    val pdfOpenAction: String,
    val pdfShareAction: String,
    val pdfError: String,
    val fullscreenLabel: String,
    val exitFullscreenLabel: String,
    val printPdfLabel: String
)

fun cardStringsFor(lang: AppLanguage): OfficialCardStrings = when (lang) {
    AppLanguage.ARABIC -> OfficialCardStrings(
        badge = "AR",
        appTitle = "درجة • بطاقاتي الرسمية",
        sideStudent = "بطاقة الطالب الجامعي",
        sideResidence = "بطاقة الإقامة الجامعية",
        sideTransport = "بطاقة النقل الجامعي",
        republic = "الجمهورية الجزائرية الديمقراطية الشعبية",
        ministry = "وزارة التعليم العالي والبحث العلمي",
        douName = "مديرية الخدمات الجامعية",
        studentCardTitle = "بطاقة الطالب",
        residenceCardTitle = "بطاقة الإقامة",
        transportCardTitle = "بطاقة النقل",
        academicYearPrefix = "السنة الجامعية",
        lblLast = "اللقب:",
        lblFirst = "الاسم:",
        lblDob = "تاريخ ومكان الميلاد:",
        lblField = "الميدان:",
        lblBranch = "الفرع:",
        lblLevel = "المستوى:",
        lblResidence = "الإقامة:",
        lblRoom = "الجناح / الغرفة:",
        lblWilaya = "الولاية / الخط:",
        lblStatus = "الحالة:",
        residenceActive = "إقامة نشطة",
        residenceExternal = "طالب خارجي (غير مقيم)",
        transportActive = "اشتراك نشط",
        transportInactive = "غير مسجل حالياً",
        flipHint = "اسحب أو انقر لقلب البطاقة",
        tabStudent = "الطالب",
        tabResidence = "الإقامة",
        tabTransport = "النقل",
        qrHint = "💡 ارفع سطوع الشاشة لتسريع عملية المسح الضوئي",
        btnClose = "إغلاق",
        pdfSavedPrefix = "تم حفظ البطاقات في",
        pdfOpenAction = "فتح",
        pdfShareAction = "مشاركة",
        pdfError = "تعذر تصدير البطاقات كـ PDF",
        fullscreenLabel = "ملء الشاشة",
        exitFullscreenLabel = "إنهاء ملء الشاشة",
        printPdfLabel = "حفظ / طباعة PDF"
    )
    AppLanguage.FRENCH -> OfficialCardStrings(
        badge = "FR",
        appTitle = "Daraja • Mes Cartes",
        sideStudent = "Carte d'Étudiant Universitaire",
        sideResidence = "Carte d'Hébergement Universitaire",
        sideTransport = "Carte de Transport Universitaire",
        republic = "République Algérienne Démocratique et Populaire",
        ministry = "Ministère de l'Enseignement Supérieur",
        douName = "Direction des Œuvres Universitaires",
        studentCardTitle = "Carte d'Étudiant",
        residenceCardTitle = "Carte d'Hébergement",
        transportCardTitle = "Carte de Transport",
        academicYearPrefix = "Année Univ.",
        lblLast = "Nom :",
        lblFirst = "Prénom :",
        lblDob = "Né(e) le / à :",
        lblField = "Domaine :",
        lblBranch = "Filière :",
        lblLevel = "Niveau :",
        lblResidence = "Résidence :",
        lblRoom = "Pavillon / Ch. :",
        lblWilaya = "Wilaya / Ligne :",
        lblStatus = "Statut :",
        residenceActive = "Hébergement Actif",
        residenceExternal = "Étudiant externe",
        transportActive = "Abonnement Actif",
        transportInactive = "Non abonné",
        flipHint = "Glissez ou cliquez pour retourner la carte",
        tabStudent = "Étudiant",
        tabResidence = "Résidence",
        tabTransport = "Transport",
        qrHint = "💡 Augmentez la luminosité pour faciliter le scan",
        btnClose = "Fermer",
        pdfSavedPrefix = "Cartes enregistrées dans",
        pdfOpenAction = "Ouvrir",
        pdfShareAction = "Partager",
        pdfError = "Impossible d'exporter le PDF",
        fullscreenLabel = "Plein écran",
        exitFullscreenLabel = "Quitter le plein écran",
        printPdfLabel = "Enregistrer / PDF"
    )
    AppLanguage.ENGLISH -> OfficialCardStrings(
        badge = "EN",
        appTitle = "Daraja • My Cards",
        sideStudent = "University Student ID Card",
        sideResidence = "University Residence Card",
        sideTransport = "University Transport Pass",
        republic = "People's Democratic Republic of Algeria",
        ministry = "Ministry of Higher Education",
        douName = "University Services Directorate",
        studentCardTitle = "Student Card",
        residenceCardTitle = "Residence Card",
        transportCardTitle = "Transport Card",
        academicYearPrefix = "Academic Year",
        lblLast = "Last Name:",
        lblFirst = "First Name:",
        lblDob = "DOB / Place:",
        lblField = "Field:",
        lblBranch = "Major:",
        lblLevel = "Level:",
        lblResidence = "Residence:",
        lblRoom = "Block / Room:",
        lblWilaya = "Province / Line:",
        lblStatus = "Status:",
        residenceActive = "Active Residence",
        residenceExternal = "External student",
        transportActive = "Active Pass",
        transportInactive = "Not subscribed",
        flipHint = "Swipe or tap to flip the card",
        tabStudent = "Student",
        tabResidence = "Residence",
        tabTransport = "Transport",
        qrHint = "💡 Increase screen brightness for faster scanning",
        btnClose = "Close",
        pdfSavedPrefix = "Cards saved to",
        pdfOpenAction = "Open",
        pdfShareAction = "Share",
        pdfError = "Could not export PDF",
        fullscreenLabel = "Fullscreen",
        exitFullscreenLabel = "Exit fullscreen",
        printPdfLabel = "Save / PDF"
    )
}

// Micro-guilloché paper palette constants matching official card aesthetic
private val PaperBase = Color(0xFFFBFCFD)
private val Emerald50 = Color(0xFFECFDF5)
private val Teal50 = Color(0xFFF0FDFA)
private val Emerald500 = Color(0xFF10B981)
private val Emerald600 = Color(0xFF059669)
private val Emerald700 = Color(0xFF047857)
private val Emerald800 = Color(0xFF065F46)
private val Emerald900 = Color(0xFF064E3B)
private val Emerald950 = Color(0xFF022C22)
private val Sky500 = Color(0xFF0EA5E9)
private val Cyan500 = Color(0xFF06B6D4)
private val Blue900 = Color(0xFF1E3A8A)
private val WarmAmber = Color(0xFFD97706)
private val VioletGlint = Color(0xFF8B5CF6)
private val Slate400 = Color(0xFF94A3B8)
private val Slate500 = Color(0xFF64748B)
private val Slate700 = Color(0xFF334155)
private val Slate800 = Color(0xFF1E293B)
private val Slate900 = Color(0xFF0F172A)

@Composable
fun OfficialCardFace(
    tab: OfficialCardTab,
    uiState: DarajaUiState,
    cardLang: AppLanguage,
    absSin: Float,
    qrUrl: String,
    qrColor: Color,
    residence: AccommodationInfo?,
    transport: TransportStatus?,
    hasTransportActive: Boolean,
    onOpenQr: (title: String, url: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = cardStringsFor(cardLang)
    val isArabic = cardLang == AppLanguage.ARABIC
    val layoutDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    val basic = uiState.basicInfo
    val detailed = uiState.detailedInfo
    val enroll = uiState.selectedEnrollment

    val regNum = detailed?.numeroInscription ?: enroll?.numeroInscription ?: "—"
    val academicYear = enroll?.anneeAcademiqueCode
        ?: residence?.anneeAcademiqueCode
        ?: transport?.anneeAcademiqueCode
        ?: uiState.currentAcademicYear?.code
        ?: "—"

    val photo by produceState<Bitmap?>(initialValue = null, uiState.profileImageBase64) {
        value = StudentMediaCache.decodeBitmapOffMain(uiState.profileImageBase64)
    }
    val uniLogo by produceState<Bitmap?>(initialValue = null, uiState.institutionLogoBase64) {
        value = StudentMediaCache.decodeBitmapOffMain(uiState.institutionLogoBase64)
    }

    val lastNamePrimary = when {
        isArabic -> basic?.nomArabe ?: detailed?.individuNomArabe
        else -> basic?.nomLatin ?: detailed?.individuNomLatin ?: basic?.nomArabe
    }.orEmpty().ifBlank { "—" }

    val firstNamePrimary = when {
        isArabic -> basic?.prenomArabe ?: detailed?.individuPrenomArabe
        else -> basic?.prenomLatin ?: detailed?.individuPrenomLatin ?: basic?.prenomArabe
    }.orEmpty().ifBlank { "—" }

    val latinFullName = rememberLatinFullName(
        lastName = basic?.nomLatin ?: detailed?.individuNomLatin,
        firstName = basic?.prenomLatin ?: detailed?.individuPrenomLatin
    )

    val birthPlace = if (isArabic) {
        basic?.lieuNaissanceArabe ?: basic?.lieuNaissance
    } else {
        basic?.lieuNaissance ?: basic?.lieuNaissanceArabe
    }.orEmpty()
    val dobPlace = listOf(basic?.dateNaissance.orEmpty(), birthPlace)
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .ifBlank { "—" }

    val uniName = if (isArabic) {
        enroll?.llEtablissementArabe ?: enroll?.llEtablissementLatin
    } else {
        enroll?.llEtablissementLatin ?: enroll?.llEtablissementArabe
    }.orEmpty().ifBlank { "—" }

    val fieldName = if (isArabic) {
        enroll?.ofLlDomaineArabe ?: enroll?.ofLlDomaine
    } else {
        enroll?.ofLlDomaine ?: enroll?.ofLlDomaineArabe
    }.orEmpty().ifBlank { "—" }

    val branchName = if (isArabic) {
        enroll?.ofLlFiliereArabe ?: enroll?.ofLlFiliere
    } else {
        enroll?.ofLlFiliere ?: enroll?.ofLlFiliereArabe
    }.orEmpty().ifBlank { "—" }

    val levelName = if (isArabic) {
        detailed?.niveauLibelleLongAr ?: enroll?.niveauLibelleLongAr
    } else {
        detailed?.niveauLibelleLongLt ?: enroll?.niveauLibelleLongLt
    }.orEmpty().ifBlank { "—" }

    val cardTitle = when (tab) {
        OfficialCardTab.STUDENT -> cs.studentCardTitle
        OfficialCardTab.RESIDENCE -> cs.residenceCardTitle
        OfficialCardTab.TRANSPORT -> cs.transportCardTitle
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        CardPaperShell(
            academicYearVert = "${cs.academicYearPrefix} $academicYear",
            registrationNumber = regNum,
            absSin = absSin,
            modifier = modifier
        ) { scale ->
            val microSize = (7.2f * scale).coerceIn(6.2f, 10f).sp
            val uniSize = (9.6f * scale).coerceIn(8.2f, 13.5f).sp
            val titleSize = (15.5f * scale).coerceIn(12.5f, 22f).sp
            val metaSize = (8.8f * scale).coerceIn(7.4f, 12.2f).sp
            val nameSize = (10.6f * scale).coerceIn(8.8f, 14.5f).sp
            val idSize = (7.0f * scale).coerceIn(6.0f, 9.2f).sp
            val emblemSize = (42f * scale).coerceIn(34f, 58f).dp
            val photoW = (66f * scale).coerceIn(54f, 94f).dp
            val photoH = (82f * scale).coerceIn(68f, 116f).dp
            val qrSize = (44f * scale).coerceIn(36f, 60f).dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = (12f * scale).coerceIn(9f, 20f).dp,
                        vertical = (9f * scale).coerceIn(7f, 14f).dp
                    ),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = (4f * scale).coerceIn(3f, 7f).dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = cs.republic,
                            fontSize = microSize,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate500,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = microSize * 1.25f
                        )
                        Text(
                            text = cs.ministry,
                            fontSize = microSize,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate500,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = microSize * 1.25f
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(top = 1.dp)
                        ) {
                            Text(
                                text = BidiText.auto(
                                    if (tab == OfficialCardTab.STUDENT) uniName else cs.douName
                                ),
                                fontSize = uniSize,
                                fontWeight = FontWeight.Bold,
                                color = if (tab == OfficialCardTab.STUDENT) Blue900 else Emerald900,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            // Official Daraja stepped-stairs logo + pill badge
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Cyan500.copy(alpha = 0.14f),
                                                Emerald500.copy(alpha = 0.16f)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 0.7.dp,
                                        color = Emerald600.copy(alpha = 0.24f),
                                        shape = RoundedCornerShape(99.dp)
                                    )
                                    .padding(horizontal = 4.dp, vertical = 1.5.dp)
                            ) {
                                DarajaLogoMark(
                                    size = (11f * scale).coerceIn(9f, 14f).dp,
                                    animated = false,
                                    showHalo = false,
                                    showSheen = false
                                )
                                Text(
                                    text = "Daraja",
                                    fontSize = (6.6f * scale).coerceIn(5.8f, 8.8f).sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Emerald800,
                                    maxLines = 1
                                )
                            }
                        }
                        Text(
                            text = cardTitle,
                            fontSize = titleSize,
                            fontWeight = FontWeight.ExtraBold,
                            color = Slate900,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            letterSpacing = (-0.3).sp,
                            lineHeight = titleSize * 1.1f
                        )
                    }

                    // Circular official emblem on trailing corner
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(emblemSize)
                            .shadow(2.dp, CircleShape, ambientColor = Slate900.copy(alpha = 0.12f))
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(
                                width = 1.dp,
                                color = if (tab == OfficialCardTab.STUDENT) {
                                    Blue900.copy(alpha = 0.22f)
                                } else {
                                    Color(0xFFDC2626).copy(alpha = 0.22f)
                                },
                                shape = CircleShape
                            )
                            .padding(3.dp)
                    ) {
                        if (tab == OfficialCardTab.STUDENT) {
                            val resolvedLogo = uniLogo
                            if (resolvedLogo != null) {
                                Image(
                                    bitmap = resolvedLogo.asImageBitmap(),
                                    contentDescription = uniName,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            } else {
                                FallbackUniversityEmblem(modifier = Modifier.fillMaxSize())
                            }
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.logo_onou),
                                contentDescription = cs.douName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        }
                    }
                }

                HorizontalDivider(
                    color = Emerald700.copy(alpha = 0.15f),
                    thickness = 0.8.dp
                )

                // Body: Photo + Aligned Metadata Grid
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = (4f * scale).coerceIn(3f, 8f).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((10f * scale).coerceIn(8f, 16f).dp)
                ) {
                    // Student photo frame
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(photoW)
                            .height(photoH)
                            .shadow(
                                elevation = 4.dp,
                                shape = RoundedCornerShape(12.dp),
                                ambientColor = Slate900.copy(alpha = 0.2f),
                                spotColor = Slate900.copy(alpha = 0.18f)
                            )
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFE2E8F0))
                            .border(2.dp, Color.White, RoundedCornerShape(12.dp))
                    ) {
                        val resolvedPhoto = photo
                        if (resolvedPhoto != null) {
                            Image(
                                bitmap = resolvedPhoto.asImageBitmap(),
                                contentDescription = cardTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = Slate400,
                                modifier = Modifier.size(photoW * 0.58f)
                            )
                        }
                    }

                    // Crisp collision-free label/value grid
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy((2.5f * scale).coerceIn(1.5f, 5f).dp)
                    ) {
                        // Name combined row matching HTML mockup
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = cs.lblLast,
                                fontSize = metaSize,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate500,
                                maxLines = 1
                            )
                            Text(
                                text = BidiText.auto(lastNamePrimary),
                                fontSize = nameSize,
                                fontWeight = FontWeight.ExtraBold,
                                color = Slate900,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "|",
                                fontSize = metaSize,
                                color = Slate400
                            )
                            Text(
                                text = cs.lblFirst,
                                fontSize = metaSize,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate500,
                                maxLines = 1
                            )
                            Text(
                                text = BidiText.auto(firstNamePrimary),
                                fontSize = nameSize,
                                fontWeight = FontWeight.ExtraBold,
                                color = Slate900,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }

                        CardMetaRow(
                            label = cs.lblDob,
                            value = BidiText.auto(dobPlace),
                            fontSize = metaSize,
                            valueColor = Slate800
                        )

                        when (tab) {
                            OfficialCardTab.STUDENT -> {
                                CardMetaRow(
                                    label = cs.lblField,
                                    value = BidiText.auto(fieldName),
                                    fontSize = metaSize,
                                    valueColor = Slate800
                                )
                                CardMetaRow(
                                    label = cs.lblBranch,
                                    value = BidiText.auto(branchName),
                                    fontSize = metaSize,
                                    valueColor = Emerald800
                                )
                                CardMetaRow(
                                    label = cs.lblLevel,
                                    value = BidiText.auto(levelName),
                                    fontSize = metaSize,
                                    valueColor = Slate900,
                                    valueWeight = FontWeight.ExtraBold
                                )
                            }

                            OfficialCardTab.RESIDENCE -> {
                                if (residence != null) {
                                    val resLabel = if (isArabic) {
                                        residence.residenceLabelAr ?: residence.residenceLabelFr
                                    } else {
                                        residence.residenceLabelFr ?: residence.residenceLabelAr
                                    } ?: residence.residenceCode ?: "—"
                                    val pavRoom = listOfNotNull(residence.pavillon, residence.chambre)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" / ")
                                        .ifBlank { "—" }

                                    CardMetaRow(
                                        label = cs.lblResidence,
                                        value = BidiText.auto(resLabel),
                                        fontSize = metaSize,
                                        valueColor = Emerald800
                                    )
                                    CardMetaRow(
                                        label = cs.lblRoom,
                                        value = BidiText.ltr(pavRoom),
                                        fontSize = metaSize,
                                        valueColor = Slate900,
                                        valueWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    PulsingStatusPill(
                                        text = "${cs.residenceActive} $academicYear",
                                        active = true,
                                        fontSize = (7.1f * scale).coerceIn(6.2f, 9.5f).sp
                                    )
                                } else {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    PulsingStatusPill(
                                        text = cs.residenceExternal,
                                        active = false,
                                        fontSize = (7.1f * scale).coerceIn(6.2f, 9.5f).sp
                                    )
                                }
                            }

                            OfficialCardTab.TRANSPORT -> {
                                val wilaya = if (isArabic) {
                                    transport?.wilayaLabelAr ?: transport?.wilayaLabelFr
                                } else {
                                    transport?.wilayaLabelFr ?: transport?.wilayaLabelAr
                                }
                                if (!wilaya.isNullOrBlank()) {
                                    CardMetaRow(
                                        label = cs.lblWilaya,
                                        value = BidiText.auto(wilaya),
                                        fontSize = metaSize,
                                        valueColor = Slate800
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                PulsingStatusPill(
                                    text = if (hasTransportActive) {
                                        "${cs.transportActive} $academicYear"
                                    } else {
                                        cs.transportInactive
                                    },
                                    active = hasTransportActive,
                                    fontSize = (7.1f * scale).coerceIn(6.2f, 9.5f).sp
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = Emerald700.copy(alpha = 0.15f),
                    thickness = 0.8.dp
                )

                // Footer: Latin Full Name + Monospace ID + Tappable QR Code
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = (4f * scale).coerceIn(3f, 6f).dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = BidiText.ltr(latinFullName),
                            fontSize = nameSize,
                            fontWeight = FontWeight.ExtraBold,
                            color = Slate900,
                            letterSpacing = 0.3.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = nameSize * 1.15f
                        )
                        Text(
                            text = BidiText.ltr(regNum),
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = idSize,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.5.sp
                            ),
                            color = Emerald700,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (qrUrl.isNotBlank()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(qrSize)
                                .shadow(2.dp, RoundedCornerShape(10.dp), ambientColor = Slate900.copy(alpha = 0.12f))
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                                .clickable { onOpenQr(cardTitle, qrUrl) }
                                .padding(3.5.dp)
                                .testTag("official_card_qr_${tab.name.lowercase()}")
                        ) {
                            QrCodeCanvas(
                                content = qrUrl,
                                foregroundColor = qrColor,
                                contentDescriptionText = "QR - $cardTitle",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardPaperShell(
    academicYearVert: String,
    registrationNumber: String,
    absSin: Float,
    modifier: Modifier = Modifier,
    content: @Composable (scale: Float) -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(OFFICIAL_CARD_ASPECT_RATIO)
            .shadow(
                elevation = 16.dp,
                shape = shape,
                ambientColor = Slate900.copy(alpha = 0.24f),
                spotColor = Emerald600.copy(alpha = 0.18f)
            )
            .clip(shape)
            .background(PaperBase)
            .border(1.dp, Emerald700.copy(alpha = 0.22f), shape)
    ) {
        val scale = (maxWidth.value / 348f).coerceIn(0.84f, 1.48f)
        val ribbonWidth = (40f * scale).coerceIn(34f, 52f).dp

        // 1. Official Micro-Guilloché paper surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val emeraldBloom = Brush.radialGradient(
                        colors = listOf(Emerald500.copy(alpha = 0.09f), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.18f),
                        radius = size.maxDimension * 0.50f
                    )
                    val cyanBloom = Brush.radialGradient(
                        colors = listOf(Sky500.copy(alpha = 0.08f), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.82f),
                        radius = size.maxDimension * 0.52f
                    )
                    val warmBloom = Brush.radialGradient(
                        colors = listOf(WarmAmber.copy(alpha = 0.03f), Color.Transparent),
                        center = Offset(size.width * 0.50f, size.height * 0.50f),
                        radius = size.maxDimension * 0.65f
                    )
                    val ringColor = Emerald600.copy(alpha = 0.032f)
                    val hatchColor = Emerald500.copy(alpha = 0.025f)
                    val ringStep = 9.5.dp.toPx()
                    val hatchStep = 8.dp.toPx()
                    val ringStroke = Stroke(width = 1.dp.toPx())

                    onDrawBehind {
                        drawRect(PaperBase)
                        drawRect(emeraldBloom)
                        drawRect(cyanBloom)
                        drawRect(warmBloom)

                        val center = Offset(size.width * 0.30f, size.height * 0.50f)
                        val maxRadius = size.width * 0.95f
                        var r = ringStep
                        while (r < maxRadius) {
                            drawCircle(
                                color = ringColor,
                                radius = r,
                                center = center,
                                style = ringStroke
                            )
                            r += ringStep
                        }

                        var x = -size.height
                        val maxX = size.width + size.height
                        while (x < maxX) {
                            drawLine(
                                color = hatchColor,
                                start = Offset(x, 0f),
                                end = Offset(x + size.height, size.height),
                                strokeWidth = 1.dp.toPx()
                            )
                            x += hatchStep
                        }
                    }
                }
        )

        // 2. Leading green wavy security ribbon + inner card content
        Row(modifier = Modifier.fillMaxSize()) {
            WavySecurityRibbon(
                academicYearVert = academicYearVert,
                registrationNumber = registrationNumber,
                width = ribbonWidth,
                scale = scale
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                content(scale)
            }
        }

        // 3. Synchronized holographic foil glare sweep (118°)
        HoloSheenOverlay(absSin = absSin)

        // 4. Mid-flip book-page fold shadow overlay (100°)
        PageFoldShadowOverlay(absSin = absSin)

        // 5. Crisp top inner highlight sheen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.92f), Color.Transparent)
                    ),
                    shape = shape
                )
        )
    }
}

@Composable
private fun WavySecurityRibbon(
    academicYearVert: String,
    registrationNumber: String,
    width: Dp,
    scale: Float
) {
    val layoutDir = LocalLayoutDirection.current
    val isRtl = layoutDir == LayoutDirection.Rtl
    val yearFontSize = (6.6f * scale).coerceIn(5.8f, 8.6f).sp
    val idFontSize = (6.0f * scale).coerceIn(5.2f, 7.8f).sp

    Row(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .background(
                Brush.verticalGradient(listOf(Emerald50, Teal50, Emerald50))
            )
            .drawWithCache {
                val borderX = if (isRtl) 0f else size.width
                val borderColor = Emerald700.copy(alpha = 0.22f)
                onDrawWithContent {
                    drawContent()
                    drawLine(
                        color = borderColor,
                        start = Offset(borderX, 0f),
                        end = Offset(borderX, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Vertical rotated live text (measured properly so it never clips)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            VerticalRotatedLabel(
                text = academicYearVert,
                fontSize = yearFontSize,
                fontWeight = FontWeight.Bold,
                color = Emerald950,
                fontFamily = FontFamily.Default
            )
            VerticalRotatedLabel(
                text = registrationNumber,
                fontSize = idFontSize,
                fontWeight = FontWeight.SemiBold,
                color = Slate700,
                fontFamily = FontFamily.Monospace
            )
        }

        // Repeating vertical double wavy emerald Bezier strip
        Canvas(
            modifier = Modifier
                .width((11f * scale).coerceIn(9f, 14f).dp)
                .fillMaxHeight()
        ) {
            val w = size.width
            val period = 20.dp.toPx()
            val solidPath = Path()
            val dashedPath = Path()
            val x1 = w * 0.28f
            val x2 = w * 0.72f
            val amp = w * 0.22f

            solidPath.moveTo(x1, 0f)
            dashedPath.moveTo(x2, 0f)

            var y = 0f
            while (y < size.height + period) {
                val h = period / 2f
                solidPath.cubicTo(
                    x1 - amp, y + h * 0.5f,
                    x1 + amp, y + h * 0.5f,
                    x1, y + h
                )
                solidPath.cubicTo(
                    x1 - amp, y + h + h * 0.5f,
                    x1 + amp, y + h + h * 0.5f,
                    x1, y + period
                )

                dashedPath.cubicTo(
                    x2 - amp, y + h * 0.5f,
                    x2 + amp, y + h * 0.5f,
                    x2, y + h
                )
                dashedPath.cubicTo(
                    x2 - amp, y + h + h * 0.5f,
                    x2 + amp, y + h + h * 0.5f,
                    x2, y + period
                )
                y += period
            }

            drawPath(
                path = solidPath,
                color = Emerald600,
                style = Stroke(width = 1.4.dp.toPx())
            )
            drawPath(
                path = dashedPath,
                color = Emerald700,
                style = Stroke(
                    width = 1.1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.5.dp.toPx(), 1.5.dp.toPx()))
                )
            )
        }
    }
}

@Composable
private fun VerticalRotatedLabel(
    text: String,
    fontSize: androidx.compose.ui.unit.TextUnit,
    fontWeight: FontWeight,
    color: Color,
    fontFamily: FontFamily
) {
    Layout(
        content = {
            Text(
                text = text,
                fontSize = fontSize,
                fontWeight = fontWeight,
                fontFamily = fontFamily,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
                modifier = Modifier.graphicsLayer { rotationZ = -90f }
            )
        }
    ) { measurables, constraints ->
        val maxLen = if (constraints.hasBoundedHeight) constraints.maxHeight else 320
        val placeable = measurables.first().measure(
            Constraints(
                minWidth = 0,
                maxWidth = maxLen.coerceAtLeast(1),
                minHeight = 0,
                maxHeight = if (constraints.hasBoundedWidth) constraints.maxWidth.coerceAtLeast(1) else Constraints.Infinity
            )
        )
        // Swap width & height after -90° rotation
        layout(placeable.height, placeable.width) {
            placeable.place(
                x = -(placeable.width - placeable.height) / 2,
                y = (placeable.width - placeable.height) / 2
            )
        }
    }
}

@Composable
private fun HoloSheenOverlay(absSin: Float) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val angleRad = Math.toRadians(118.0)
        val dx = cos(angleRad).toFloat()
        val dy = sin(angleRad).toFloat()
        val travel = (0.12f + absSin * 0.76f)
        val cx = w * travel
        val cy = h * 0.5f
        val span = maxOf(w, h) * 0.55f

        val brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to Color.Transparent,
                0.28f to Emerald500.copy(alpha = 0.085f),
                0.46f to Cyan500.copy(alpha = 0.11f),
                0.53f to Color.White.copy(alpha = 0.34f),
                0.64f to VioletGlint.copy(alpha = 0.065f),
                1.0f to Color.Transparent
            ),
            start = Offset(cx - dx * span, cy - dy * span),
            end = Offset(cx + dx * span, cy + dy * span)
        )
        drawRect(brush = brush)
    }
}

@Composable
private fun PageFoldShadowOverlay(absSin: Float) {
    val opacity = (absSin * 0.68f).coerceIn(0f, 0.75f)
    if (opacity <= 0.01f) return

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .alpha(opacity)
    ) {
        val w = size.width
        val h = size.height
        val angleRad = Math.toRadians(100.0)
        val dx = cos(angleRad).toFloat()
        val dy = sin(angleRad).toFloat()
        val cx = w * 0.5f
        val cy = h * 0.5f
        val span = maxOf(w, h) * 0.65f

        val brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to Slate900.copy(alpha = 0.22f),
                0.26f to Slate900.copy(alpha = 0.04f),
                0.52f to Color.White.copy(alpha = 0.28f),
                0.76f to Slate900.copy(alpha = 0.04f),
                1.0f to Slate900.copy(alpha = 0.20f)
            ),
            start = Offset(cx - dx * span, cy - dy * span),
            end = Offset(cx + dx * span, cy + dy * span)
        )
        drawRect(brush = brush)
    }
}

@Composable
private fun CardMetaRow(
    label: String,
    value: String,
    fontSize: androidx.compose.ui.unit.TextUnit,
    valueColor: Color,
    valueWeight: FontWeight = FontWeight.Bold
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            color = Slate500,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = value,
            fontSize = fontSize,
            fontWeight = valueWeight,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PulsingStatusPill(
    text: String,
    active: Boolean,
    fontSize: androidx.compose.ui.unit.TextUnit
) {
    val infinite = rememberInfiniteTransition(label = "card_status_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val dotColor = if (active) Emerald600 else Slate500
    val bgColor = if (active) Emerald600.copy(alpha = 0.12f) else Slate400.copy(alpha = 0.14f)
    val borderColor = if (active) Emerald600.copy(alpha = 0.28f) else Slate400.copy(alpha = 0.28f)
    val textColor = if (active) Emerald800 else Slate700

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(bgColor)
            .border(0.8.dp, borderColor, RoundedCornerShape(99.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .alpha(if (active) pulse else 0.7f)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = text,
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FallbackUniversityEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f
        drawCircle(
            color = Color(0xFF1D4ED8),
            radius = r * 0.90f,
            center = c,
            style = Stroke(width = r * 0.10f)
        )
        drawCircle(
            color = Emerald600,
            radius = r * 0.72f,
            center = c,
            style = Stroke(
                width = r * 0.05f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * 0.1f, r * 0.06f))
            )
        )
        drawRoundRect(
            color = Color(0xFF1D4ED8).copy(alpha = 0.15f),
            topLeft = Offset(c.x - r * 0.36f, c.y - r * 0.28f),
            size = Size(r * 0.72f, r * 0.54f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(r * 0.08f)
        )
        drawLine(
            color = Blue900,
            start = Offset(c.x - r * 0.26f, c.y - r * 0.12f),
            end = Offset(c.x + r * 0.26f, c.y - r * 0.12f),
            strokeWidth = r * 0.065f
        )
        drawLine(
            color = Blue900,
            start = Offset(c.x - r * 0.26f, c.y + r * 0.02f),
            end = Offset(c.x + r * 0.26f, c.y + r * 0.02f),
            strokeWidth = r * 0.065f
        )
        drawLine(
            color = Blue900,
            start = Offset(c.x - r * 0.26f, c.y + r * 0.16f),
            end = Offset(c.x + r * 0.08f, c.y + r * 0.16f),
            strokeWidth = r * 0.065f
        )
        drawCircle(
            color = Color(0xFF1D4ED8),
            radius = r * 0.075f,
            center = Offset(c.x, c.y - r * 0.50f)
        )
    }
}

@Composable
fun OfficialCardQrModal(
    title: String,
    registrationNumber: String,
    qrUrl: String,
    qrColor: Color,
    strings: OfficialCardStrings,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Slate900.copy(alpha = 0.72f))
                .clickable(onClick = onDismiss)
                .padding(20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.White,
                shadowElevation = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 330.dp)
                    .clickable(enabled = false) {}
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(22.dp)
                ) {
                    Text(
                        text = "QR - $title",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Slate900,
                        textAlign = TextAlign.Center
                    )
                    if (registrationNumber.isNotBlank() && registrationNumber != "—") {
                        Text(
                            text = BidiText.ltr(registrationNumber),
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp
                            ),
                            color = Emerald700,
                            textAlign = TextAlign.Center
                        )
                    }
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(2.dp, Emerald500.copy(alpha = 0.30f)),
                        shadowElevation = 2.dp
                    ) {
                        QrCodeCanvas(
                            content = qrUrl,
                            foregroundColor = qrColor,
                            contentDescriptionText = "QR - $title",
                            modifier = Modifier
                                .padding(12.dp)
                                .size(216.dp)
                        )
                    }
                    Text(
                        text = strings.qrHint,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Slate500,
                        textAlign = TextAlign.Center
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.horizontalGradient(listOf(Cyan500, Emerald600))
                            )
                            .clickable(onClick = onDismiss)
                            .testTag("qr_modal_close_button")
                    ) {
                        Text(
                            text = strings.btnClose,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

private fun rememberLatinFullName(lastName: String?, firstName: String?): String {
    return listOf(lastName.orEmpty().trim().uppercase(), firstName.orEmpty().trim())
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .ifBlank { "—" }
}
