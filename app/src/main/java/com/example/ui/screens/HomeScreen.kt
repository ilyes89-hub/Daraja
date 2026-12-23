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
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WorkspacePremium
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
import com.example.ui.components.DarajaLoadingSkeleton
import com.example.ui.components.DarajaTab
import com.example.ui.components.GlassCard
import com.example.ui.components.MintIconBadge
import com.example.ui.components.OfficialSourceHeader
import com.example.ui.components.VerbatimCircularAverageRing
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GradeUnpublished
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MintAccent
import com.example.ui.theme.MintDivider
import com.example.ui.theme.MintGradeGood
import com.example.ui.theme.MintIconBg
import com.example.ui.theme.MintIconFg
import com.example.ui.theme.MintTextMuted
import com.example.ui.theme.MintTextPrimary
import com.example.ui.theme.MintTextStrong
import com.example.ui.theme.MintWarningAmber
import com.example.ui.theme.SageEnd
import com.example.ui.theme.SageLight
import com.example.ui.theme.TabularGradeTextStyle
import com.example.ui.theme.gradeColorFor
import com.example.viewmodel.DarajaSubScreen
import com.example.viewmodel.DarajaUiState

/**
 * Simplified Light Glass / Mint Edition Home Screen:
 * 1. Compact Greeting + Academic Year pill + discreet refresh icon button
 * 2. Soft Mint Hero Banner (#D9F5E4 -> #C7ECD7, 28.dp) with student name, level/major, semester average ring
 * 3. 2×2 Stats Grid (المعدل العام, الرصيد المكتسب, المواد المسجلة, الإطعام / الحضور)
 * 4. 2×2 Quick Access Grid (بطاقة الطالب, جدول التوقيت, النقل الجامعي, الإطعام)
 * 5. Latest Grades panel (23.dp card, #E7F1E9 dividers, 15.dp subject icon badges, tabular grades)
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

    val heroBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(Color(0xFF173126), Color(0xFF12271F))
            )
        } else {
            Brush.linearGradient(
                colors = listOf(SageLight, SageEnd)
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Compact Greeting + Academic Year Pill + Discreet Sync/Refresh Button
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (firstName.isNotBlank()) "$greetingText، ${BidiText.auto(firstName)}" else greetingText,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) MaterialTheme.colorScheme.onSurface else MintTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (isDark) MintAccent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.80f))
                            .border(
                                BorderStroke(1.dp, if (isDark) MintAccent.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.95f)),
                                RoundedCornerShape(18.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = BidiText.ltr(yearLabel),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isDark) MintAccent else MintTextStrong
                        )
                    }

                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("refresh_progres_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(if (isDark) MintAccent.copy(alpha = 0.14f) else MintIconBg)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = strings.refreshData,
                                tint = if (isDark) MintAccent else EmeraldDeep,
                                modifier = Modifier.size(19.dp)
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

        // Academic Year Switcher (only if multiple enrollments exist)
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
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                when {
                                    isSelected && isDark -> MintAccent.copy(alpha = 0.24f)
                                    isSelected -> EmeraldDeep
                                    isDark -> Color.White.copy(alpha = 0.06f)
                                    else -> Color.White.copy(alpha = 0.65f)
                                }
                            )
                            .border(
                                1.dp,
                                when {
                                    isSelected -> if (isDark) MintAccent else EmeraldDeep
                                    isDark -> Color.White.copy(alpha = 0.12f)
                                    else -> Color.White.copy(alpha = 0.92f)
                                },
                                RoundedCornerShape(18.dp)
                            )
                            .clickable { onSelectEnrollment(enrollment) }
                            .padding(horizontal = 14.dp)
                            .testTag("enrollment_chip_${enrollment.anneeAcademiqueCode}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = BidiText.ltr(enrollment.anneeAcademiqueCode),
                            style = MaterialTheme.typography.labelLarge,
                            color = when {
                                isSelected && !isDark -> Color.White
                                isSelected -> MintAccent
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }

        // 2. Soft Mint Hero Banner (28.dp radius)
        GlassCard(
            cornerRadius = 28.dp,
            contentPadding = 18.dp,
            backgroundBrush = heroBrush,
            borderColorOverride = if (isDark) MintAccent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.90f),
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
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.70f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = BidiText.ltr(regNum),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isDark) MintAccent else MintTextStrong
                            )
                        }
                    }

                    Text(
                        text = BidiText.auto(fullName),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) MaterialTheme.colorScheme.onSurface else MintTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = BidiText.auto(levelMajorLine),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else MintTextStrong.copy(alpha = 0.78f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    val semLabel = if (currentTranscript != null) {
                        if (isArabic) currentTranscript.periodeLibelleAr else currentTranscript.periodeLibelleFr
                    } else {
                        strings.semesterAverageLabel
                    }
                    Text(
                        text = BidiText.auto(semLabel),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isDark) MintAccent else EmeraldDeep,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                VerbatimCircularAverageRing(
                    average = currentTranscript?.moyenneSemestre ?: currentTranscript?.moyenne,
                    label = "",
                    size = 90.dp,
                    strokeWidthDp = 9.dp
                )
            }
        }

        // 3. 2×2 Stats Grid (20.dp tiles, 15.dp icon badges)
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
            AppLanguage.ARABIC -> "المطاعم والحجز"
            AppLanguage.FRENCH -> "Repas réservés"
            AppLanguage.ENGLISH -> "Upcoming Meals"
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HomeStatTile(
                    icon = Icons.Outlined.TrendingUp,
                    label = statAvgLabel,
                    value = BidiText.ltr(generalAvgText),
                    modifier = Modifier.weight(1f)
                )
                HomeStatTile(
                    icon = Icons.Outlined.WorkspacePremium,
                    label = statCreditsLabel,
                    value = BidiText.ltr(creditsText),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HomeStatTile(
                    icon = Icons.Outlined.MenuBook,
                    label = statModulesLabel,
                    value = if (enrolledModulesCount > 0) BidiText.ltr(enrolledModulesCount.toString()) else strings.missingDash,
                    modifier = Modifier.weight(1f)
                )
                HomeStatTile(
                    icon = Icons.Outlined.Restaurant,
                    label = statMealsLabel,
                    value = BidiText.ltr(mealsCount.toString()),
                    onClick = { onOpenSubScreen(DarajaSubScreen.MEALS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. 2×2 Quick Access Grid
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
                    icon = Icons.Outlined.Badge,
                    title = cardLabel,
                    testTag = "home_quick_student_card",
                    onClick = { onOpenSubScreen(DarajaSubScreen.STUDENT_CARD) },
                    modifier = Modifier.weight(1f)
                )
                HomeQuickTile(
                    icon = Icons.Outlined.CalendarMonth,
                    title = timetableLabel,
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
                    icon = Icons.Outlined.DirectionsBus,
                    title = transportLabel,
                    testTag = "home_quick_transport",
                    onClick = { onOpenSubScreen(DarajaSubScreen.TRANSPORT) },
                    modifier = Modifier.weight(1f)
                )
                HomeQuickTile(
                    icon = Icons.Outlined.Restaurant,
                    title = mealsLabel,
                    testTag = "home_quick_meals",
                    onClick = { onOpenSubScreen(DarajaSubScreen.MEALS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 5. Latest Grades Panel (23.dp card, #E7F1E9 dividers, 15.dp subject icon badge, right-aligned tabular grade)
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
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (isDark) MintAccent else EmeraldDeep,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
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
            AuroraStateIllustration(title = strings.noGradesPublishedYet)
        } else {
            GlassCard(
                cornerRadius = 23.dp,
                contentPadding = 14.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    latestList.forEachIndexed { index, exam ->
                        val moduleName = if (isArabic) exam.mcLibelleAr else exam.mcLibelleFr
                        val coeffStr = exam.rattachementMcCoefficient?.rawText ?: strings.missingDash
                        val gradeVal = exam.noteExamen
                        val gradeColor = when {
                            gradeVal == null -> GradeUnpublished
                            isDark -> gradeColorFor(gradeVal.numericValue, isDark = true)
                            gradeVal.numericValue >= 10.0 -> MintGradeGood
                            else -> MintWarningAmber
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MintIconBadge(
                                icon = if (index % 2 == 0) Icons.Outlined.Book else Icons.Outlined.School,
                                containerSize = 40.dp,
                                iconSize = 19.dp,
                                cornerRadius = 15.dp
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
                                    color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else MintTextMuted
                                )
                            }
                            Text(
                                text = gradeVal?.let { BidiText.ltr(it.rawText) } ?: strings.missingDash,
                                style = TabularGradeTextStyle.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = gradeColor
                            )
                        }

                        if (index < latestList.lastIndex) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = if (isDark) Color.White.copy(alpha = 0.08f) else MintDivider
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MintIconBadge(
                icon = icon,
                containerSize = 38.dp,
                iconSize = 19.dp,
                cornerRadius = 15.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = value,
                    style = TabularGradeTextStyle.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isDark) MaterialTheme.colorScheme.onSurface else MintTextStrong,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else MintTextMuted,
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
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    GlassCard(
        cornerRadius = 20.dp,
        contentPadding = 14.dp,
        onClick = onClick,
        modifier = modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MintIconBadge(
                icon = icon,
                containerSize = 40.dp,
                iconSize = 20.dp,
                cornerRadius = 15.dp,
                backgroundColor = if (isDark) MintAccent.copy(alpha = 0.16f) else MintIconBg,
                tint = if (isDark) MintAccent else MintIconFg
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
