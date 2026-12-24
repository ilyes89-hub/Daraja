package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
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
import com.example.ui.components.AuroraStateIllustration
import com.example.ui.components.DarajaBrandMarkRow
import com.example.ui.components.DarajaLoadingSkeleton
import com.example.ui.components.DarajaTab
import com.example.ui.components.GlassCard
import com.example.ui.components.OfficialSourceHeader
import com.example.ui.components.VerbatimCircularAverageRing
import com.example.ui.components.VerbatimGradeBadge
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.TabularGradeTextStyle
import com.example.viewmodel.DarajaSubScreen
import com.example.viewmodel.DarajaUiState

/**
 * Daraja (دارجة) Home Dashboard:
 * 1. Top brand mark row (pulsing green dot + دارجة) + year pill + refresh button
 * 2. Bold greeting (مرحباً بك) + real student name & program subtitle
 * 3. Optional academic year switcher when multiple enrollments exist
 * 4. 2-column grid of 6 tactile service cards with soft green icon badges & press scale
 * 5. Real academic snapshot hero card (GPA / credits / meals) + latest published grades
 */
@Composable
fun HomeScreen(
    uiState: DarajaUiState,
    onSelectEnrollment: (Enrollment) -> Unit,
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
    val selectedEnroll = uiState.selectedEnrollment
    val currentTranscript = uiState.transcripts.lastOrNull()

    val greetingTitle = when (lang) {
        AppLanguage.ARABIC -> "مرحباً بك في درجة"
        AppLanguage.FRENCH -> "Bienvenue sur Daraja"
        AppLanguage.ENGLISH -> "Welcome to Daraja"
    }

    val fullName = remember(basic, detailed, isArabic) {
        when {
            basic != null -> if (isArabic) "${basic.prenomArabe} ${basic.nomArabe}" else "${basic.prenomLatin} ${basic.nomLatin}"
            detailed != null -> if (isArabic) "${detailed.individuPrenomArabe} ${detailed.individuNomArabe}" else "${detailed.individuPrenomLatin} ${detailed.individuNomLatin}"
            else -> ""
        }.trim()
    }

    val levelMajorLine = remember(detailed, selectedEnroll, isArabic) {
        val lvl = when {
            detailed != null -> if (isArabic) detailed.niveauLibelleLongAr else detailed.niveauLibelleLongLt
            selectedEnroll != null -> if (isArabic) selectedEnroll.niveauLibelleLongAr ?: selectedEnroll.niveauLibelleLongLt else selectedEnroll.niveauLibelleLongLt ?: selectedEnroll.niveauLibelleLongAr
            else -> null
        }
        val fil = if (isArabic) selectedEnroll?.ofLlFiliereArabe ?: selectedEnroll?.ofLlFiliere else selectedEnroll?.ofLlFiliere ?: selectedEnroll?.ofLlFiliereArabe
        listOfNotNull(lvl?.takeIf { it.isNotBlank() }, fil?.takeIf { it.isNotBlank() }).joinToString(" • ")
    }

    val yearLabel = selectedEnroll?.anneeAcademiqueCode ?: uiState.currentAcademicYear?.code ?: "—"

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Greeting + year pill + refresh button (brand header lives in MainActivity top bar)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = greetingTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 24.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = palette.ink
                )
            if (fullName.isNotBlank()) {
                Text(
                    text = BidiText.auto(fullName),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (levelMajorLine.isNotBlank()) {
                Text(
                    text = BidiText.auto(levelMajorLine),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (uiState.lastSyncedIso != null || uiState.isStaleOffline) {
                Spacer(modifier = Modifier.height(2.dp))
                OfficialSourceHeader(
                    lastSyncedIso = uiState.lastSyncedIso,
                    isStaleOffline = uiState.isStaleOffline,
                    onRefresh = null
                )
            }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.greenSoft)
                        .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = BidiText.ltr(yearLabel),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.green
                    )
                }

                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_progres_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surface)
                            .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(14.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = strings.refreshData,
                            tint = palette.green,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Academic Year Switcher (if multiple enrollments)
        if (uiState.enrollments.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.enrollments.forEach { enrollment ->
                    val isSelected = uiState.selectedEnrollment?.id == enrollment.id
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) palette.green else palette.surface)
                            .border(
                                1.dp,
                                if (isSelected) palette.green else palette.border,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectEnrollment(enrollment) }
                            .padding(horizontal = 14.dp)
                            .testTag("enrollment_chip_${enrollment.anneeAcademiqueCode}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = BidiText.ltr(enrollment.anneeAcademiqueCode),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) Color.White else palette.ink
                        )
                    }
                }
            }
        }

        // 3. 2-column grid of 6 service cards (20.dp radius, tactile press scale + accent flash)
        val serviceGradesTitle = when (lang) {
            AppLanguage.ARABIC -> "الدراسة والنتائج"
            AppLanguage.FRENCH -> "Études & Notes"
            AppLanguage.ENGLISH -> "Grades & Study"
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
            AppLanguage.ENGLISH -> "Meals & Booking"
        }

        val serviceGradesSub = when (lang) {
            AppLanguage.ARABIC -> "كشوف النقاط والمعدل"
            AppLanguage.FRENCH -> "Relevés & moyennes"
            AppLanguage.ENGLISH -> "Results & GPA"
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
            AppLanguage.ARABIC -> "خطوط الحافلات"
            AppLanguage.FRENCH -> "Lignes de bus"
            AppLanguage.ENGLISH -> "Bus lines & map"
        }
        val serviceMealsSub = when (lang) {
            AppLanguage.ARABIC -> "الحجز والحجز التلقائي"
            AppLanguage.FRENCH -> "Réservation ONOU"
            AppLanguage.ENGLISH -> "ONOU booking"
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                horizontalArrangement = Arrangement.spacedBy(12.dp)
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

            // 7th full-width card spanning 2 columns: الخدمات الجامعية
            GlassCard(
                cornerRadius = 24.dp,
                contentPadding = 16.dp,
                onClick = { onNavigateTab(DarajaTab.SETTINGS) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_service_university_hub")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.emeraldBg)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = palette.emeraldFg,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "الخدمات الجامعية"
                                AppLanguage.FRENCH -> "Services universitaires"
                                AppLanguage.ENGLISH -> "University Services"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            ),
                            color = palette.ink
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "الحساب، المظهر، اللغة، الأمان والإشعارات"
                                AppLanguage.FRENCH -> "Compte, thème, langue, sécurité & alertes"
                                AppLanguage.ENGLISH -> "Account, theme, language, security & alerts"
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

        // 4. Real Academic Snapshot Card (Signature Emerald Gradient)
        val creditsText = currentTranscript?.creditAcquis?.rawText
            ?: uiState.annualSummary?.creditAcquis?.rawText
            ?: strings.missingDash
        val generalAvgText = uiState.annualSummary?.moyenne?.rawText
            ?: currentTranscript?.moyenneSemestre?.rawText
            ?: currentTranscript?.moyenne?.rawText
            ?: strings.missingDash
        val mealsCount = uiState.mealReservations.size
        val semLabel = if (currentTranscript != null) {
            if (isArabic) currentTranscript.periodeLibelleAr else currentTranscript.periodeLibelleFr
        } else {
            strings.semesterAverageLabel
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(palette.cardHeroBrush)
                .clickable { onNavigateTab(DarajaTab.GRADES) }
                .padding(18.dp)
                .testTag("student_identity_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val regNum = detailed?.numeroInscription ?: selectedEnroll?.numeroInscription
                    if (!regNum.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = BidiText.ltr(regNum),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }

                    Text(
                        text = BidiText.auto(semLabel),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroMiniStat(
                            icon = Icons.Rounded.TrendingUp,
                            value = BidiText.ltr(generalAvgText),
                            label = if (isArabic) "المعدل" else "Moy."
                        )
                        HeroMiniStat(
                            icon = Icons.Rounded.WorkspacePremium,
                            value = BidiText.ltr(creditsText),
                            label = if (isArabic) "الرصيد" else "Cr."
                        )
                        HeroMiniStat(
                            icon = Icons.Rounded.Restaurant,
                            value = BidiText.ltr(mealsCount.toString()),
                            label = if (isArabic) "وجبات" else "Repas"
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                VerbatimCircularAverageRing(
                    average = currentTranscript?.moyenneSemestre ?: currentTranscript?.moyenne,
                    label = "",
                    size = 86.dp,
                    strokeWidthDp = 8.dp,
                    onDarkHero = true
                )
            }
        }

        // 5. Latest Published Grades Panel (22.dp rounded surface card, hairline dividers)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.latestPublishedGrades,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.ink
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onNavigateTab(DarajaTab.GRADES) }
                    .padding(horizontal = 10.dp)
            ) {
                Text(
                    text = strings.viewAllGrades,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.green
                )
            }
        }

        val publishedExams = remember(uiState.examResults) {
            uiState.examResults.filter { it.noteExamen != null }
        }
        val latestList = if (publishedExams.isNotEmpty()) publishedExams.take(5) else uiState.examResults.take(5)

        if (uiState.isLoading && latestList.isEmpty()) {
            DarajaLoadingSkeleton(cardCount = 2)
        } else if (latestList.isEmpty()) {
            AuroraStateIllustration(
                title = strings.noGradesPublishedYet,
                accentColor = palette.green,
                badgeBgColor = palette.greenSoft
            )
        } else {
            GlassCard(
                cornerRadius = 22.dp,
                contentPadding = 14.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    latestList.forEachIndexed { index, exam ->
                        val moduleName = if (isArabic) exam.mcLibelleAr else exam.mcLibelleFr
                        val coeffStr = exam.rattachementMcCoefficient?.rawText ?: strings.missingDash

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.greenSoft)
                            ) {
                                Icon(
                                    imageVector = if (index % 2 == 0) Icons.Rounded.Book else Icons.Rounded.School,
                                    contentDescription = null,
                                    tint = palette.green,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = BidiText.auto(moduleName),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${strings.coefficientShort}: ${BidiText.ltr(coeffStr)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.muted
                                )
                            }
                            VerbatimGradeBadge(number = exam.noteExamen)
                        }

                        if (index < latestList.lastIndex) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = palette.border
                            )
                        }
                    }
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
        // Subtle top emerald accent bar flash on press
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
                .padding(horizontal = 14.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.greenSoft)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.green,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp
                    ),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HeroMiniStat(
    icon: ImageVector,
    value: String,
    label: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.86f),
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = value,
                style = TabularGradeTextStyle.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = Color.White.copy(alpha = 0.78f)
        )
    }
}
