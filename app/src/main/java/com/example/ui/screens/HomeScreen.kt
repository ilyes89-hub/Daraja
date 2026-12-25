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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.EventNote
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.api.Enrollment
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.ui.components.Daraja3DIconBadge
import com.example.ui.components.DarajaTab
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import com.example.viewmodel.DarajaSubScreen
import com.example.viewmodel.DarajaUiState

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
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surface)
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
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DarajaServiceCard(
                    icon = Icons.Rounded.School,
                    title = serviceGradesTitle,
                    subtitle = serviceGradesSub,
                    testTag = "home_service_grades",
                    onClick = { onNavigateTab(DarajaTab.GRADES) },
                    modifier = Modifier.weight(1f)
                )
                DarajaServiceCard(
                    icon = Icons.Rounded.EventNote,
                    title = serviceExamsTitle,
                    subtitle = serviceExamsSub,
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
                    title = serviceTimetableTitle,
                    subtitle = serviceTimetableSub,
                    testTag = "home_service_timetable",
                    onClick = { onNavigateTab(DarajaTab.TIMETABLE) },
                    modifier = Modifier.weight(1f)
                )
                DarajaServiceCard(
                    icon = Icons.Rounded.Badge,
                    title = serviceCardTitle,
                    subtitle = serviceCardSub,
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
                    title = serviceTransportTitle,
                    subtitle = serviceTransportSub,
                    testTag = "home_quick_transport",
                    onClick = { onOpenSubScreen(DarajaSubScreen.TRANSPORT) },
                    modifier = Modifier.weight(1f)
                )
                DarajaServiceCard(
                    icon = Icons.Rounded.Restaurant,
                    title = serviceMealsTitle,
                    subtitle = serviceMealsSub,
                    testTag = "home_quick_meals",
                    onClick = { onOpenSubScreen(DarajaSubScreen.MEALS) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Sleek Absences & Exclusions Entry Card with Coral/Amber Soft-3D Badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.surface)
                    .border(BorderStroke(1.25.dp, Color(0xFFF97316).copy(alpha = 0.28f)), RoundedCornerShape(22.dp))
                    .clickable { onOpenSubScreen(DarajaSubScreen.ABSENCES) }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("home_quick_absences"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Daraja3DIconBadge(
                    icon = Icons.Rounded.EventBusy,
                    topColor = Color(0xFFF97316),
                    bottomColor = Color(0xFFDC2626),
                    size = 46.dp,
                    cornerRadius = 15.dp,
                    iconSize = 23.dp,
                    elevation = 7.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "الغيابات والإقصاءات"
                            AppLanguage.FRENCH -> "Absences & Exclusions"
                            AppLanguage.ENGLISH -> "Absences & Exclusions"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp
                        ),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "متابعة الغيابات المبرّرة وغير المبرّرة وحالة الإقصاء"
                            AppLanguage.FRENCH -> "Suivi officiel des absences & exclusions"
                            AppLanguage.ENGLISH -> "Track justified, unjustified & exclusions live"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Prominent Scholarship / Eminha Assistant Entry Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.greenSoft)
                    .border(BorderStroke(1.25.dp, palette.green.copy(alpha = 0.28f)), RoundedCornerShape(22.dp))
                    .clickable { onOpenSubScreen(DarajaSubScreen.SCHOLARSHIP) }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("home_quick_scholarship"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(palette.green)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.size(23.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "مساعد المنحة"
                            AppLanguage.FRENCH -> "Assistant Bourse (Eminha)"
                            AppLanguage.ENGLISH -> "Scholarship Assistant"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp
                        ),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "تحديد الملفات المطلوبة وتحويل الصور إلى PDF لمنحتي"
                            AppLanguage.FRENCH -> "Liste personnalisée & conversion PDF Eminha"
                            AppLanguage.ENGLISH -> "Checklist & photo-to-PDF for Eminha"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Sleek My Registrations & PDF Transcript bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.surface)
                    .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(20.dp))
                    .clickable { onOpenSubScreen(DarajaSubScreen.REGISTRATIONS) }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("home_quick_registrations"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.greenSoft)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        tint = palette.green,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "تسجيلاتي وكشف النقاط PDF"
                            AppLanguage.FRENCH -> "Mes inscriptions & Relevé PDF"
                            AppLanguage.ENGLISH -> "My Registrations & PDF Transcript"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "عرض كل السنوات الجامعية وتصدير PDF رسمي"
                            AppLanguage.FRENCH -> "Historique des années & export PDF"
                            AppLanguage.ENGLISH -> "Browse all years & export A4 PDF"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // School / Enrollment Certificate PDF entry card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.surface.copy(alpha = 1f))
                    .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(20.dp))
                    .clickable { onOpenSubScreen(DarajaSubScreen.ENROLLMENT_CERTIFICATE) }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("home_quick_enrollment_certificate"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                com.example.ui.components.Daraja3DIconBadge(
                    icon = Icons.Rounded.Description,
                    topColor = androidx.compose.ui.graphics.Color(0xFFFB7185),
                    bottomColor = androidx.compose.ui.graphics.Color(0xFFBE2F4A),
                    size = 42.dp,
                    cornerRadius = 14.dp,
                    iconSize = 21.dp,
                    elevation = 5.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "شهادة التسجيل / شهادة مدرسية PDF"
                            AppLanguage.FRENCH -> "Certificat de scolarité PDF"
                            AppLanguage.ENGLISH -> "Enrollment Certificate PDF"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "معاينة وتنزيل شهادة التسجيل بصيغة A4"
                            AppLanguage.FRENCH -> "Aperçu & téléchargement PDF A4"
                            AppLanguage.ENGLISH -> "Preview & download A4 certificate PDF"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DarajaServiceCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.955f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "service_card_scale"
    )
    val accentBarAlpha by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "service_card_bar_alpha"
    )

    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(palette.surface)
            .border(BorderStroke(1.dp, palette.border), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = palette.green.copy(alpha = 0.16f)),
                onClick = onClick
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
                        colors = listOf(palette.greenLight, palette.green, palette.greenDark)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.greenSoft)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.green,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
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
