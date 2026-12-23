package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.components.DarajaLoadingSkeleton
import com.example.ui.components.DarajaTab
import com.example.ui.components.GlassCard
import com.example.ui.components.MintIconBadge
import com.example.ui.components.OfficialSourceHeader
import com.example.ui.components.VerbatimCircularAverageRing
import com.example.ui.components.VerbatimGradeBadge
import com.example.ui.theme.BadgeAcademicBg
import com.example.ui.theme.BadgeAcademicFg
import com.example.ui.theme.BadgeCardBg
import com.example.ui.theme.BadgeCardFg
import com.example.ui.theme.BadgeExamsBg
import com.example.ui.theme.BadgeExamsFg
import com.example.ui.theme.BadgeMealsBg
import com.example.ui.theme.BadgeMealsFg
import com.example.ui.theme.BadgeSettingsBg
import com.example.ui.theme.BadgeSettingsFg
import com.example.ui.theme.BadgeTransportBg
import com.example.ui.theme.BadgeTransportFg
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MatteCardBorder
import com.example.ui.theme.MatteDarkBorder
import com.example.ui.theme.MatteDarkHero
import com.example.ui.theme.MatteDarkPrimary
import com.example.ui.theme.MatteDarkTinted
import com.example.ui.theme.MatteHeroBadgeBg
import com.example.ui.theme.MatteHeroSubtext
import com.example.ui.theme.MatteHeroSurface
import com.example.ui.theme.MatteHeroText
import com.example.ui.theme.MattePrimary
import com.example.ui.theme.MatteTextMuted
import com.example.ui.theme.MatteTextPrimary
import com.example.ui.theme.MatteTintedSurface
import com.example.ui.theme.TabularGradeTextStyle
import com.example.viewmodel.DarajaSubScreen
import com.example.viewmodel.DarajaUiState

/**
 * Matte Design Home Dashboard:
 * 1. Compact greeting + matte sage-mist year pill + bold 44.dp refresh icon badge
 * 2. Solid deep matte pine #1B4D3E hero card (24.dp radius) with #F4F7F4 text & average ring
 * 3. 2×2 Stats Grid with solid 44.dp category icon badges (zero transparency)
 * 4. 2×2 Quick Access Grid (16.dp radius tiles) with distinct category colors
 * 5. Latest Grades card (20.dp radius, 1.dp #DCE1DA hairline dividers, matte status pills)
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
    val lang = LocalAppLanguage.current
    val isArabic = lang == AppLanguage.ARABIC
    val isDark = LocalIsDarkTheme.current

    val basic = uiState.basicInfo
    val detailed = uiState.detailedInfo
    val selectedEnroll = uiState.selectedEnrollment
    val currentTranscript = uiState.transcripts.lastOrNull()

    val greetingText = when (lang) {
        AppLanguage.ARABIC -> "مرحباً"
        AppLanguage.FRENCH -> "Bonjour"
        AppLanguage.ENGLISH -> "Welcome"
    }

    val firstName = remember(basic, detailed, isArabic) {
        when {
            basic != null -> if (isArabic) basic.prenomArabe else basic.prenomLatin
            detailed != null -> if (isArabic) detailed.individuPrenomArabe else detailed.individuPrenomLatin
            else -> ""
        }.trim()
    }

    val fullName = remember(basic, detailed, isArabic, strings.missingDash) {
        when {
            basic != null -> if (isArabic) "${basic.prenomArabe} ${basic.nomArabe}" else "${basic.prenomLatin} ${basic.nomLatin}"
            detailed != null -> if (isArabic) "${detailed.individuPrenomArabe} ${detailed.individuNomArabe}" else "${detailed.individuPrenomLatin} ${detailed.individuNomLatin}"
            else -> strings.missingDash
        }.trim()
    }

    val levelMajorLine = remember(detailed, selectedEnroll, isArabic, strings.missingDash) {
        when {
            detailed != null -> {
                val lvl = if (isArabic) detailed.niveauLibelleLongAr else detailed.niveauLibelleLongLt
                val fil = if (isArabic) selectedEnroll?.ofLlFiliereArabe ?: selectedEnroll?.ofLlFiliere else selectedEnroll?.ofLlFiliere ?: selectedEnroll?.ofLlFiliereArabe
                listOfNotNull(lvl.takeIf { it.isNotBlank() }, fil?.takeIf { it.isNotBlank() })
                    .joinToString(" • ")
                    .ifBlank { strings.missingDash }
            }
            selectedEnroll != null -> {
                val lvl = if (isArabic) selectedEnroll.niveauLibelleLongAr ?: selectedEnroll.niveauLibelleLongLt else selectedEnroll.niveauLibelleLongLt ?: selectedEnroll.niveauLibelleLongAr
                val fil = if (isArabic) selectedEnroll.ofLlFiliereArabe ?: selectedEnroll.ofLlFiliere else selectedEnroll.ofLlFiliere ?: selectedEnroll.ofLlFiliereArabe
                listOfNotNull(lvl?.takeIf { it.isNotBlank() }, fil?.takeIf { it.isNotBlank() })
                    .joinToString(" • ")
                    .ifBlank { strings.missingDash }
            }
            else -> strings.missingDash
        }
    }

    val yearLabel = selectedEnroll?.anneeAcademiqueCode ?: uiState.currentAcademicYear?.code ?: "—"

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Compact Greeting + Year Pill + Solid Matte Refresh Button
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (firstName.isNotBlank()) "$greetingText، ${BidiText.auto(firstName)}" else greetingText,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) MaterialTheme.colorScheme.onSurface else MatteTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isDark) MatteDarkTinted else MatteTintedSurface)
                            .border(
                                BorderStroke(1.dp, if (isDark) MatteDarkBorder else MatteCardBorder),
                                RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = BidiText.ltr(yearLabel),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isDark) MaterialTheme.colorScheme.onSurface else MatteTextPrimary
                        )
                    }

                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("refresh_progres_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isDark) MatteDarkTinted else BadgeSettingsBg)
                                .border(
                                    BorderStroke(1.dp, if (isDark) MatteDarkBorder else MatteCardBorder),
                                    RoundedCornerShape(14.dp)
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = strings.refreshData,
                                tint = if (isDark) MatteDarkPrimary else BadgeSettingsFg,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            if (uiState.lastSyncedIso != null || uiState.isStaleOffline) {
                OfficialSourceHeader(
                    lastSyncedIso = uiState.lastSyncedIso,
                    isStaleOffline = uiState.isStaleOffline,
                    onRefresh = null
                )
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
                            .background(
                                when {
                                    isSelected -> MatteHeroSurface
                                    isDark -> MatteDarkTinted
                                    else -> MatteTintedSurface
                                }
                            )
                            .border(
                                1.dp,
                                when {
                                    isSelected -> MatteHeroSurface
                                    isDark -> MatteDarkBorder
                                    else -> MatteCardBorder
                                },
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
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 2. Deep Matte Pine Hero Card (#1B4D3E, 24.dp radius, solid matte)
        GlassCard(
            cornerRadius = 24.dp,
            contentPadding = 18.dp,
            backgroundColorOverride = if (isDark) MatteDarkHero else MatteHeroSurface,
            borderColorOverride = MatteHeroSurface,
            onClick = { onOpenSubScreen(DarajaSubScreen.STUDENT_CARD) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_identity_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val regNum = detailed?.numeroInscription ?: selectedEnroll?.numeroInscription
                    if (!regNum.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MatteHeroBadgeBg)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = BidiText.ltr(regNum),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MatteHeroText
                            )
                        }
                    }

                    Text(
                        text = BidiText.auto(fullName),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MatteHeroText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = BidiText.auto(levelMajorLine),
                        style = MaterialTheme.typography.bodySmall,
                        color = MatteHeroSubtext,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    val semLabel = if (currentTranscript != null) {
                        if (isArabic) currentTranscript.periodeLibelleAr else currentTranscript.periodeLibelleFr
                    } else {
                        strings.semesterAverageLabel
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MatteHeroBadgeBg)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = BidiText.auto(semLabel),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MatteHeroText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                VerbatimCircularAverageRing(
                    average = currentTranscript?.moyenneSemestre ?: currentTranscript?.moyenne,
                    label = "",
                    size = 90.dp,
                    strokeWidthDp = 9.dp,
                    onDarkHero = true
                )
            }
        }

        // 3. 2×2 Stats Grid (solid 44.dp rounded category icon badges)
        val generalAvgText = uiState.annualSummary?.moyenne?.rawText
            ?: currentTranscript?.moyenneSemestre?.rawText
            ?: currentTranscript?.moyenne?.rawText
            ?: strings.missingDash
        val creditsText = currentTranscript?.creditAcquis?.rawText
            ?: uiState.annualSummary?.creditAcquis?.rawText
            ?: strings.missingDash
        val enrolledModulesCount = remember(uiState.courseCoefficients, uiState.examResults, currentTranscript) {
            when {
                currentTranscript != null && currentTranscript.bilanUes.isNotEmpty() ->
                    currentTranscript.bilanUes.sumOf { it.bilanMcs.size }
                uiState.examResults.isNotEmpty() -> uiState.examResults.map { it.mcLibelleFr }.distinct().size
                uiState.courseCoefficients.isNotEmpty() -> uiState.courseCoefficients.size
                else -> 0
            }
        }
        val mealsCount = uiState.mealReservations.size

        val statAvgLabel = when (lang) {
            AppLanguage.ARABIC -> "المعدل العام"
            AppLanguage.FRENCH -> "Moyenne générale"
            AppLanguage.ENGLISH -> "General Avg"
        }
        val statCreditsLabel = when (lang) {
            AppLanguage.ARABIC -> "الرصيد المكتسب"
            AppLanguage.FRENCH -> "Crédits acquis"
            AppLanguage.ENGLISH -> "Credits Earned"
        }
        val statModulesLabel = when (lang) {
            AppLanguage.ARABIC -> "المواد المسجلة"
            AppLanguage.FRENCH -> "Modules inscrits"
            AppLanguage.ENGLISH -> "Modules"
        }
        val statMealsLabel = when (lang) {
            AppLanguage.ARABIC -> "وجبات محجوزة"
            AppLanguage.FRENCH -> "Repas réservés"
            AppLanguage.ENGLISH -> "Upcoming Meals"
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HomeStatTile(
                    icon = Icons.Rounded.TrendingUp,
                    label = statAvgLabel,
                    value = BidiText.ltr(generalAvgText),
                    iconFg = if (isDark) MatteDarkPrimary else BadgeAcademicFg,
                    iconBg = if (isDark) MatteDarkTinted else BadgeAcademicBg,
                    modifier = Modifier.weight(1f)
                )
                HomeStatTile(
                    icon = Icons.Rounded.WorkspacePremium,
                    label = statCreditsLabel,
                    value = BidiText.ltr(creditsText),
                    iconFg = if (isDark) MatteDarkPrimary else BadgeAcademicFg,
                    iconBg = if (isDark) MatteDarkTinted else BadgeAcademicBg,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HomeStatTile(
                    icon = Icons.Rounded.MenuBook,
                    label = statModulesLabel,
                    value = if (enrolledModulesCount > 0) BidiText.ltr(enrolledModulesCount.toString()) else strings.missingDash,
                    iconFg = if (isDark) Color(0xFFB3AFEC) else BadgeExamsFg,
                    iconBg = if (isDark) Color(0xFF282644) else BadgeExamsBg,
                    modifier = Modifier.weight(1f)
                )
                HomeStatTile(
                    icon = Icons.Rounded.Restaurant,
                    label = statMealsLabel,
                    value = BidiText.ltr(mealsCount.toString()),
                    iconFg = if (isDark) Color(0xFFE8A472) else BadgeMealsFg,
                    iconBg = if (isDark) Color(0xFF3A281A) else BadgeMealsBg,
                    onClick = { onOpenSubScreen(DarajaSubScreen.MEALS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. 2×2 Quick Access Grid (16.dp tiles, distinctive 44.dp category icon badges)
        val quickTitle = when (lang) {
            AppLanguage.ARABIC -> "الوصول السريع"
            AppLanguage.FRENCH -> "Accès rapide"
            AppLanguage.ENGLISH -> "Quick Access"
        }
        val cardLabel = when (lang) {
            AppLanguage.ARABIC -> "بطاقة الطالب"
            AppLanguage.FRENCH -> "Carte étudiant"
            AppLanguage.ENGLISH -> "Student Card"
        }
        val timetableLabel = when (lang) {
            AppLanguage.ARABIC -> "جدول التوقيت"
            AppLanguage.FRENCH -> "Emploi du temps"
            AppLanguage.ENGLISH -> "Timetable"
        }
        val transportLabel = when (lang) {
            AppLanguage.ARABIC -> "النقل الجامعي"
            AppLanguage.FRENCH -> "Transport"
            AppLanguage.ENGLISH -> "Transport"
        }
        val mealsLabel = when (lang) {
            AppLanguage.ARABIC -> "الإطعام"
            AppLanguage.FRENCH -> "Restauration"
            AppLanguage.ENGLISH -> "Meals"
        }

        Text(
            text = quickTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HomeQuickTile(
                    icon = Icons.Rounded.Badge,
                    title = cardLabel,
                    iconFg = if (isDark) MatteDarkPrimary else BadgeCardFg,
                    iconBg = if (isDark) MatteDarkTinted else BadgeCardBg,
                    testTag = "home_quick_student_card",
                    onClick = { onOpenSubScreen(DarajaSubScreen.STUDENT_CARD) },
                    modifier = Modifier.weight(1f)
                )
                HomeQuickTile(
                    icon = Icons.Rounded.CalendarMonth,
                    title = timetableLabel,
                    iconFg = if (isDark) Color(0xFFB3AFEC) else BadgeExamsFg,
                    iconBg = if (isDark) Color(0xFF282644) else BadgeExamsBg,
                    testTag = "home_quick_timetable",
                    onClick = { onNavigateTab(DarajaTab.EXAMS) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HomeQuickTile(
                    icon = Icons.Rounded.DirectionsBus,
                    title = transportLabel,
                    iconFg = if (isDark) Color(0xFF7BC1D6) else BadgeTransportFg,
                    iconBg = if (isDark) Color(0xFF17323C) else BadgeTransportBg,
                    testTag = "home_quick_transport",
                    onClick = { onOpenSubScreen(DarajaSubScreen.TRANSPORT) },
                    modifier = Modifier.weight(1f)
                )
                HomeQuickTile(
                    icon = Icons.Rounded.Restaurant,
                    title = mealsLabel,
                    iconFg = if (isDark) Color(0xFFE8A472) else BadgeMealsFg,
                    iconBg = if (isDark) Color(0xFF3A281A) else BadgeMealsBg,
                    testTag = "home_quick_meals",
                    onClick = { onOpenSubScreen(DarajaSubScreen.MEALS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 5. Latest Grades Panel (20.dp matte card, crisp 1.dp #DCE1DA dividers)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.latestPublishedGrades,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = strings.viewAllGrades,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (isDark) MatteDarkPrimary else MattePrimary,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onNavigateTab(DarajaTab.GRADES) }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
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
                accentColor = BadgeAcademicFg,
                badgeBgColor = BadgeAcademicBg
            )
        } else {
            GlassCard(
                cornerRadius = 20.dp,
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
                            MintIconBadge(
                                icon = if (index % 2 == 0) Icons.Rounded.Book else Icons.Rounded.School,
                                containerSize = 44.dp,
                                iconSize = 24.dp,
                                cornerRadius = 14.dp,
                                tint = if (isDark) MatteDarkPrimary else BadgeAcademicFg,
                                backgroundColor = if (isDark) MatteDarkTinted else BadgeAcademicBg
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = BidiText.auto(moduleName),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${strings.coefficientShort}: ${BidiText.ltr(coeffStr)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else MatteTextMuted
                                )
                            }
                            VerbatimGradeBadge(number = exam.noteExamen)
                        }

                        if (index < latestList.lastIndex) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = if (isDark) MatteDarkBorder else MatteCardBorder
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    iconFg: Color,
    iconBg: Color,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    GlassCard(
        cornerRadius = 20.dp,
        contentPadding = 14.dp,
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MintIconBadge(
                icon = icon,
                containerSize = 44.dp,
                iconSize = 24.dp,
                cornerRadius = 14.dp,
                tint = iconFg,
                backgroundColor = iconBg
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = value,
                    style = TabularGradeTextStyle.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isDark) MaterialTheme.colorScheme.onSurface else MatteTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else MatteTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomeQuickTile(
    icon: ImageVector,
    title: String,
    iconFg: Color,
    iconBg: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        cornerRadius = 16.dp,
        contentPadding = 12.dp,
        onClick = onClick,
        modifier = modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MintIconBadge(
                icon = icon,
                containerSize = 44.dp,
                iconSize = 24.dp,
                cornerRadius = 14.dp,
                backgroundColor = iconBg,
                tint = iconFg
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
