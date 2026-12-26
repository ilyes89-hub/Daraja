package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import com.example.api.Enrollment
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.ui.components.Daraja3DIconBadge
import com.example.ui.components.DarajaSpatialEasing
import com.example.ui.components.DarajaTab
import com.example.ui.components.darajaTactileScale
import com.example.ui.components.rememberDarajaTactileController
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import com.example.viewmodel.DarajaSubScreen
import com.example.viewmodel.DarajaUiState
import kotlinx.coroutines.delay

/**
 * Streamlined Minimal Home Dashboard:
 * Displays ONLY:
 * - Short welcome greeting ("مرحباً بك في درجة") with student's short name if available + refresh button
 *   (compact top header "درجة | Daraja" + connection badge sits right above in MainActivity)
 * - Clean 2-column grid of the 6 essential service shortcuts (Results, Exams, Timetable,
 *   Student Card, Transport, Meals/Catering). All detailed metrics/lists stay inside their screens.
 */
@Composable
fun HomeScreen(
    uiState: DarajaUiState,
    @Suppress("UNUSED_PARAMETER") onSelectEnrollment: (Enrollment) -> Unit,
    onRefresh: () -> Unit,
    onOpenSubScreen: (DarajaSubScreen) -> Unit = {},
    onNavigateTab: (DarajaTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    val isArabic = lang == AppLanguage.ARABIC

    val basic = uiState.basicInfo
    val detailed = uiState.detailedInfo

    val greetingTitle = when (lang) {
        AppLanguage.ARABIC -> "مرحباً بك في درجة"
        AppLanguage.FRENCH -> "Bienvenue sur Daraja"
        AppLanguage.ENGLISH -> "Welcome to Daraja"
    }

    val shortStudentName = remember(basic, detailed, isArabic) {
        when {
            basic != null -> if (isArabic) basic.prenomArabe else basic.prenomLatin
            detailed != null -> if (isArabic) detailed.individuPrenomArabe else detailed.individuPrenomLatin
            else -> ""
        }.trim()
    }

    val serviceGradesTitle = when (lang) {
        AppLanguage.ARABIC -> "الدراسة والنتائج"
        AppLanguage.FRENCH -> "Études & Notes"
        AppLanguage.ENGLISH -> "Grades & Results"
    }
    val serviceExamsTitle = when (lang) {
        AppLanguage.ARABIC -> "الامتحانات"
        AppLanguage.FRENCH -> "Examens"
        AppLanguage.ENGLISH -> "Exams"
    }
    val serviceTimetableTitle = when (lang) {
        AppLanguage.ARABIC -> "جدول التوقيت"
        AppLanguage.FRENCH -> "Emploi du temps"
        AppLanguage.ENGLISH -> "Timetable"
    }
    val serviceCardTitle = when (lang) {
        AppLanguage.ARABIC -> "بطاقة الطالب"
        AppLanguage.FRENCH -> "Carte étudiant"
        AppLanguage.ENGLISH -> "Student Card"
    }
    val serviceTransportTitle = when (lang) {
        AppLanguage.ARABIC -> "النقل الجامعي"
        AppLanguage.FRENCH -> "Transport"
        AppLanguage.ENGLISH -> "Transport"
    }
    val serviceMealsTitle = when (lang) {
        AppLanguage.ARABIC -> "الإطعام والحجز"
        AppLanguage.FRENCH -> "Restauration"
        AppLanguage.ENGLISH -> "Meals & Catering"
    }

    val serviceGradesSub = when (lang) {
        AppLanguage.ARABIC -> "كشوف النقاط والمعدل"
        AppLanguage.FRENCH -> "Relevés & moyennes"
        AppLanguage.ENGLISH -> "Transcripts & GPA"
    }
    val serviceExamsSub = when (lang) {
        AppLanguage.ARABIC -> "المواعيد والقاعات"
        AppLanguage.FRENCH -> "Dates & salles"
        AppLanguage.ENGLISH -> "Dates & rooms"
    }
    val serviceTimetableSub = when (lang) {
        AppLanguage.ARABIC -> "الحصص الأسبوعية"
        AppLanguage.FRENCH -> "Séances de la semaine"
        AppLanguage.ENGLISH -> "Weekly classes"
    }
    val serviceCardSub = when (lang) {
        AppLanguage.ARABIC -> "البطاقة الرقمية و QR"
        AppLanguage.FRENCH -> "Carte digitale & QR"
        AppLanguage.ENGLISH -> "Digital ID & QR"
    }
    val serviceTransportSub = when (lang) {
        AppLanguage.ARABIC -> "خطوط الحافلات والخريطة"
        AppLanguage.FRENCH -> "Lignes de bus & carte"
        AppLanguage.ENGLISH -> "Bus lines & map"
    }
    val serviceMealsSub = when (lang) {
        AppLanguage.ARABIC -> "حجز الوجبات والتلقائي"
        AppLanguage.FRENCH -> "Réservation ONOU"
        AppLanguage.ENGLISH -> "ONOU booking"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Minimal Greeting Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = greetingTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 26.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = palette.ink
                )
                if (shortStudentName.isNotBlank()) {
                    Text(
                        text = BidiText.auto(shortStudentName),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("refresh_progres_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(
                            elevation = if (palette.isDark) 8.dp else 4.dp,
                            shape = RoundedCornerShape(16.dp),
                            ambientColor = palette.greenGlow.copy(alpha = 0.14f)
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surface2)
                        .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(16.dp))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = strings.refreshData,
                        tint = palette.green,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Clean 2-column grid of the 6 essential university service shortcuts
        // with uniform 54×54.dp (18.dp radius) soft-3D neumorphic icon tiles
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DarajaServiceCard(
                    icon = Icons.Rounded.School,
                    badgeTopColor = Color(0xFF34D399),
                    badgeBottomColor = Color(0xFF047857),
                    title = serviceGradesTitle,
                    subtitle = serviceGradesSub,
                    staggerIndex = 0,
                    testTag = "home_service_grades",
                    onClick = { onNavigateTab(DarajaTab.GRADES) },
                    modifier = Modifier.weight(1f)
                )
                DarajaServiceCard(
                    icon = Icons.Rounded.EventNote,
                    badgeTopColor = Color(0xFFA78BFA),
                    badgeBottomColor = Color(0xFF6D28D9),
                    title = serviceExamsTitle,
                    subtitle = serviceExamsSub,
                    staggerIndex = 1,
                    testTag = "home_service_exams",
                    onClick = { onNavigateTab(DarajaTab.EXAMS) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DarajaServiceCard(
                    icon = Icons.Rounded.CalendarMonth,
                    badgeTopColor = Color(0xFF38BDF8),
                    badgeBottomColor = Color(0xFF0369A1),
                    title = serviceTimetableTitle,
                    subtitle = serviceTimetableSub,
                    staggerIndex = 2,
                    testTag = "home_service_timetable",
                    onClick = { onNavigateTab(DarajaTab.TIMETABLE) },
                    modifier = Modifier.weight(1f)
                )
                DarajaServiceCard(
                    icon = Icons.Rounded.Badge,
                    badgeTopColor = palette.greenLight,
                    badgeBottomColor = palette.greenDark,
                    title = serviceCardTitle,
                    subtitle = serviceCardSub,
                    staggerIndex = 3,
                    testTag = "home_quick_student_card",
                    onClick = { onOpenSubScreen(DarajaSubScreen.STUDENT_CARD) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DarajaServiceCard(
                    icon = Icons.Rounded.DirectionsBus,
                    badgeTopColor = Color(0xFF2DD4BF),
                    badgeBottomColor = Color(0xFF0F766E),
                    title = serviceTransportTitle,
                    subtitle = serviceTransportSub,
                    staggerIndex = 4,
                    testTag = "home_quick_transport",
                    onClick = { onOpenSubScreen(DarajaSubScreen.TRANSPORT) },
                    modifier = Modifier.weight(1f)
                )
                DarajaServiceCard(
                    icon = Icons.Rounded.Restaurant,
                    badgeTopColor = Color(0xFFFBBF24),
                    badgeBottomColor = Color(0xFFB45309),
                    title = serviceMealsTitle,
                    subtitle = serviceMealsSub,
                    staggerIndex = 5,
                    testTag = "home_quick_meals",
                    onClick = { onOpenSubScreen(DarajaSubScreen.MEALS) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Single "Other Services" entry card replacing the 4 stacked cards
            OtherServicesEntryCard(
                title = when (lang) {
                    AppLanguage.ARABIC -> "خدمات أخرى"
                    AppLanguage.FRENCH -> "Autres services"
                    AppLanguage.ENGLISH -> "Other Services"
                },
                subtitle = when (lang) {
                    AppLanguage.ARABIC -> "الغيابات، مساعد المنحة، تسجيلاتي، وشهادة التسجيل"
                    AppLanguage.FRENCH -> "Absences, bourse, inscriptions & certificat"
                    AppLanguage.ENGLISH -> "Absences, scholarship, registrations & certificate"
                },
                staggerIndex = 6,
                onClick = { onOpenSubScreen(DarajaSubScreen.OTHER_SERVICES) }
            )
        }
    }
}

@Composable
private fun OtherServicesEntryCard(
    title: String,
    subtitle: String,
    staggerIndex: Int = 6,
    onClick: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val tactile = rememberDarajaTactileController()
    val interactionSource = remember { MutableInteractionSource() }
    val bloom = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(staggerIndex * 40L)
        bloom.animateTo(1f, tween(durationMillis = 420, easing = DarajaSpatialEasing))
    }

    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = bloom.value
                translationY = (1f - bloom.value) * 24f
            }
            .darajaTactileScale(interactionSource, pressedScale = 0.965f, pressedOffsetY = 2.dp)
            .shadow(
                elevation = if (palette.isDark) 10.dp else 6.dp,
                shape = shape,
                ambientColor = palette.greenGlow.copy(alpha = 0.14f),
                spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.34f else 0.08f)
            )
            .clip(shape)
            .background(palette.surface)
            .border(BorderStroke(1.2.dp, palette.green.copy(alpha = 0.24f)), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = palette.green.copy(alpha = 0.14f)),
                onClick = {
                    tactile.tap()
                    onClick()
                }
            )
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .testTag("home_quick_other_services"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Daraja3DIconBadge(
            icon = Icons.Rounded.GridView,
            topColor = palette.greenLight,
            bottomColor = palette.greenDark,
            size = 54.dp,
            cornerRadius = 18.dp,
            iconSize = 26.dp,
            elevation = 8.dp
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp
                ),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = palette.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.muted,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun DarajaServiceCard(
    icon: ImageVector,
    badgeTopColor: Color,
    badgeBottomColor: Color,
    title: String,
    subtitle: String,
    staggerIndex: Int,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val tactile = rememberDarajaTactileController()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val bloom = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(staggerIndex * 40L)
        bloom.animateTo(1f, tween(durationMillis = 420, easing = DarajaSpatialEasing))
    }

    val accentBarAlpha by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "service_card_bar_alpha"
    )

    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = bloom.value
                translationY = (1f - bloom.value) * 24f
            }
            .darajaTactileScale(interactionSource, pressedScale = 0.965f, pressedOffsetY = 2.dp)
            .shadow(
                elevation = if (palette.isDark) 10.dp else 6.dp,
                shape = shape,
                ambientColor = palette.greenGlow.copy(alpha = 0.14f),
                spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.34f else 0.08f)
            )
            .clip(shape)
            .background(palette.surface)
            .border(BorderStroke(1.dp, palette.border), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = palette.green.copy(alpha = 0.16f)),
                onClick = {
                    tactile.tap()
                    onClick()
                }
            )
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .alpha(accentBarAlpha)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(badgeTopColor, badgeBottomColor)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Daraja3DIconBadge(
                icon = icon,
                topColor = badgeTopColor,
                bottomColor = badgeBottomColor,
                size = 54.dp,
                cornerRadius = 18.dp,
                iconSize = 26.dp,
                elevation = 8.dp
            )

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp
                    ),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
