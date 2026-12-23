package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.ui.components.AuroraStateIllustration
import com.example.ui.components.DarajaLoadingSkeleton
import com.example.ui.components.DarajaScreenHeader
import com.example.ui.components.GlassCard
import com.example.ui.components.VerbatimCircularAverageRing
import com.example.ui.components.VerbatimGradeBadge
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GradeCoral
import com.example.ui.theme.GradeEmerald
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MintAccent
import com.example.ui.theme.MintNavActiveStart
import com.example.ui.theme.SageEnd
import com.example.ui.theme.SageLight
import com.example.viewmodel.DarajaSubScreen
import com.example.viewmodel.DarajaUiState

/**
 * Clean Grades Screen:
 * 1. Screen header with discreet "Last synced" & "Stale – offline" badge
 * 2. Semester selector as a segmented control at the top
 * 3. One summary card (semester average + decision + link to non-official estimate calculator)
 * 4. Clean list of modules grouped by teaching unit with a simple section title:
 *    module name at the start, grade at the end, coefficient and credit as small captions (12.sp).
 */
private data class PendingAppealTarget(
    val category: String, // "noteExamens" or "noteCC"
    val diaId: Int,
    val mcId: Int,
    val subjectName: String
)

@Composable
fun GradesScreen(
    uiState: DarajaUiState,
    onRefresh: () -> Unit,
    onOpenSubScreen: (DarajaSubScreen) -> Unit,
    onSubmitAppeal: (category: String, diaId: Int, mcId: Int, motif: String) -> Unit = { _, _, _, _ -> },
    onClearAppealFeedback: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    val isDark = LocalIsDarkTheme.current
    val accentColor = if (isDark) MintAccent else EmeraldDeep

    var selectedSemesterIdx by rememberSaveable { mutableIntStateOf(0) }
    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    var pendingAppeal by remember { mutableStateOf<PendingAppealTarget?>(null) }
    var appealMotif by remember { mutableStateOf("") }

    val semesterLabels = remember(uiState.transcripts, uiState.examResults, uiState.continuousAssessments, isArabic) {
        when {
            uiState.transcripts.isNotEmpty() -> uiState.transcripts.map {
                if (isArabic) it.periodeLibelleAr else it.periodeLibelleFr
            }
            uiState.continuousAssessments.isNotEmpty() -> uiState.continuousAssessments
                .map { if (isArabic) it.llPeriodeAr else it.llPeriode }
                .distinct()
            uiState.examResults.isNotEmpty() -> uiState.examResults
                .map { it.planningSessionIntitule }
                .distinct()
            else -> emptyList()
        }
    }

    val safeSemesterIndex = if (semesterLabels.isEmpty()) 0 else selectedSemesterIdx.coerceIn(0, semesterLabels.lastIndex)
    val selectedTranscript = uiState.transcripts.getOrNull(safeSemesterIndex)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DarajaScreenHeader(
            title = strings.gradesScreenTitle,
            lastSyncedIso = uiState.lastSyncedIso,
            isStaleOffline = uiState.isStaleOffline,
            onRefresh = onRefresh
        )

        // Appeal feedback banner
        val appealFeedback = uiState.appealFeedbackMessage
        if (appealFeedback != null) {
            val isErr = uiState.appealFeedbackIsError
            val tint = if (isErr) GradeCoral else GradeEmerald
            Surface(
                color = tint.copy(alpha = 0.14f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClearAppealFeedback() }
            ) {
                Text(
                    text = if (appealFeedback == "appeal_ok") strings.appealSubmittedSuccess else strings.appealSubmitFailed,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tint,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // 1. Semester Selector as a Segmented Control at the Top
        if (semesterLabels.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isDark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.68f))
                    .border(
                        1.dp,
                        if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.95f),
                        RoundedCornerShape(18.dp)
                    )
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                semesterLabels.forEachIndexed { index, label ->
                    val active = safeSemesterIndex == index
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(
                                when {
                                    active && isDark -> MintAccent.copy(alpha = 0.24f)
                                    active -> MintNavActiveStart
                                    else -> Color.Transparent
                                }
                            )
                            .clickable { selectedSemesterIdx = index }
                            .padding(horizontal = 8.dp)
                            .testTag("semester_segment_$index")
                    ) {
                        Text(
                            text = BidiText.auto(label),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2. One Summary Card (Semester Average + Decision)
        GlassCard(
            cornerRadius = 28.dp,
            contentPadding = 18.dp,
            backgroundBrush = androidx.compose.ui.graphics.Brush.linearGradient(
                colors = if (isDark) listOf(Color(0xFF173126), Color(0xFF12271F))
                else listOf(SageLight, SageEnd)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val semTitle = selectedTranscript?.let {
                            if (isArabic) it.periodeLibelleAr else it.periodeLibelleFr
                        } ?: semesterLabels.getOrNull(safeSemesterIndex) ?: strings.semesterAverageLabel

                        Text(
                            text = BidiText.auto(semTitle),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        val creditsVal = selectedTranscript?.creditAcquis?.rawText ?: strings.missingDash
                        Text(
                            text = "${strings.creditsAcquiredLabel}: ${BidiText.ltr(creditsVal)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val decisionText = uiState.annualSummary?.let { summary ->
                            if (isArabic) {
                                summary.typeDecisionLibelleAr ?: summary.typeDecisionLibelleFr
                            } else {
                                summary.typeDecisionLibelleFr ?: summary.typeDecisionLibelleAr
                            }
                        }
                        if (!decisionText.isNullOrBlank()) {
                            Text(
                                text = "${strings.juryDecisionLabel}: ${BidiText.auto(decisionText)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GradeEmerald,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))
                    VerbatimCircularAverageRing(
                        average = selectedTranscript?.moyenneSemestre ?: selectedTranscript?.moyenne,
                        label = "",
                        size = 84.dp
                    )
                }

                OutlinedButton(
                    onClick = { onOpenSubScreen(DarajaSubScreen.ESTIMATED_AVERAGE) },
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_estimate_screen_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Calculate,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.openEstimatedCalculator,
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Category Filter (0 = Modules & Exams, 1 = Continuous Assessments, 2 = Weights)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(if (isDark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.68f))
                .border(
                    1.dp,
                    if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.95f),
                    RoundedCornerShape(18.dp)
                )
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val segments = listOf(
                strings.examMarksTab,
                strings.continuousAssessmentsTab,
                strings.subjectCoefficientsTab
            )
            segments.forEachIndexed { index, title ->
                val active = selectedSubTab == index
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            when {
                                active && isDark -> MintAccent.copy(alpha = 0.24f)
                                active -> MintNavActiveStart
                                else -> Color.Transparent
                            }
                        )
                        .clickable { selectedSubTab = index }
                        .padding(horizontal = 4.dp)
                        .testTag("grades_subtab_$index")
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 3. Clean List of Modules Grouped by Teaching Unit
        when (selectedSubTab) {
            0 -> {
                if (uiState.isLoading && selectedTranscript == null && uiState.examResults.isEmpty()) {
                    DarajaLoadingSkeleton(cardCount = 3)
                } else if (selectedTranscript != null && selectedTranscript.bilanUes.isNotEmpty()) {
                    // Grouped by Teaching Unit (UE) with a simple section title
                    selectedTranscript.bilanUes.forEach { ue ->
                        val ueName = if (isArabic) ue.ueLibelleAr else ue.ueLibelleFr
                        val ueAvgStr = ue.moyenne?.rawText ?: strings.missingDash
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = BidiText.auto(ueName),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = BidiText.ltr(ueAvgStr),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = accentColor
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ue.bilanMcs.forEach { mc ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            val mcName = if (isArabic) mc.mcLibelleAr else mc.mcLibelleFr
                                            Text(
                                                text = BidiText.auto(mcName),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val coeffStr = mc.coefficient?.rawText ?: strings.missingDash
                                            val credStr = mc.creditObtenu?.rawText ?: strings.missingDash
                                            Text(
                                                text = "${strings.coefficientShort}: ${BidiText.ltr(coeffStr)} • ${strings.creditShort}: ${BidiText.ltr(credStr)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        VerbatimGradeBadge(number = mc.moyenneGenerale)
                                    }
                                }
                            }
                        }
                    }
                } else if (uiState.examResults.isEmpty()) {
                    AuroraStateIllustration(
                        title = strings.noGradesPublishedYet
                    )
                } else {
                    val groupedBySession = uiState.examResults.groupBy { it.planningSessionIntitule }
                    groupedBySession.forEach { (sessionTitle, exams) ->
                        Text(
                            text = BidiText.auto(sessionTitle),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            exams.forEach { exam ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                val name = if (isArabic) exam.mcLibelleAr else exam.mcLibelleFr
                                                Text(
                                                    text = BidiText.auto(name),
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val coeffStr = exam.rattachementMcCoefficient?.rawText ?: strings.missingDash
                                                val captionText = buildString {
                                                    append("${strings.coefficientShort}: ${BidiText.ltr(coeffStr)}")
                                                    if (exam.recoursDemande == true) {
                                                        append(" • ${strings.appealRequestedBadge}")
                                                    } else if (exam.autorisationDemandeRecours) {
                                                        append(" • ${strings.appealAllowed}")
                                                    }
                                                }
                                                Text(
                                                    text = captionText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            VerbatimGradeBadge(number = exam.noteExamen)
                                        }

                                        if (exam.autorisationDemandeRecours && exam.recoursDemande != true) {
                                            val name = if (isArabic) exam.mcLibelleAr else exam.mcLibelleFr
                                            OutlinedButton(
                                                onClick = {
                                                    appealMotif = ""
                                                    pendingAppeal = PendingAppealTarget(
                                                        category = "noteExamens",
                                                        diaId = if (exam.idDia > 0) exam.idDia else (uiState.selectedEnrollment?.id ?: 0),
                                                        mcId = if (exam.rattachementMcId > 0) exam.rattachementMcId else exam.id,
                                                        subjectName = name
                                                    )
                                                },
                                                shape = RoundedCornerShape(18.dp),
                                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("appeal_exam_${exam.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Feedback,
                                                    contentDescription = null,
                                                    tint = accentColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(strings.submitAppealButton, color = accentColor)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (uiState.isLoading && uiState.continuousAssessments.isEmpty()) {
                    DarajaLoadingSkeleton(cardCount = 3)
                } else if (uiState.continuousAssessments.isEmpty()) {
                    AuroraStateIllustration(
                        title = strings.noGradesPublishedYet
                    )
                } else {
                    val groupedByPeriod = uiState.continuousAssessments.groupBy {
                        if (isArabic) it.llPeriodeAr else it.llPeriode
                    }
                    groupedByPeriod.forEach { (periodLabel, assessments) ->
                        Text(
                            text = BidiText.auto(periodLabel),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            assessments.forEach { cc ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                val subjectName = if (isArabic) cc.rattachementMcMcLibelleAr else cc.rattachementMcMcLibelleFr
                                                Text(
                                                    text = BidiText.auto(subjectName),
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = BidiText.ltr(cc.apCode),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = accentColor
                                                    )
                                                    if (cc.absent == true) {
                                                        Text(
                                                            text = strings.absentBadge,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = GradeCoral
                                                        )
                                                    }
                                                    if (cc.recoursDemande == true) {
                                                        Text(
                                                            text = strings.appealRequestedBadge,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = GradeEmerald
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            VerbatimGradeBadge(number = cc.note)
                                        }

                                        if (cc.autorisationDemandeRecours && cc.recoursDemande != true) {
                                            val subjectName = if (isArabic) cc.rattachementMcMcLibelleAr else cc.rattachementMcMcLibelleFr
                                            OutlinedButton(
                                                onClick = {
                                                    appealMotif = ""
                                                    pendingAppeal = PendingAppealTarget(
                                                        category = "noteCC",
                                                        diaId = if (cc.idDia > 0) cc.idDia else (uiState.selectedEnrollment?.id ?: 0),
                                                        mcId = cc.id,
                                                        subjectName = subjectName
                                                    )
                                                },
                                                shape = RoundedCornerShape(18.dp),
                                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("appeal_cc_${cc.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Feedback,
                                                    contentDescription = null,
                                                    tint = accentColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(strings.submitAppealButton, color = accentColor)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                if (uiState.isLoading && uiState.courseCoefficients.isEmpty()) {
                    DarajaLoadingSkeleton(cardCount = 3)
                } else if (uiState.courseCoefficients.isEmpty()) {
                    AuroraStateIllustration(
                        title = strings.notPublishedYet
                    )
                } else {
                    val groupedByPeriod = uiState.courseCoefficients.groupBy {
                        if (isArabic) it.periodeLibelleAr else it.periodeLibelleFr
                    }
                    groupedByPeriod.forEach { (periodTitle, coeffs) ->
                        Text(
                            text = BidiText.auto(periodTitle),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            coeffs.forEach { coeff ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = BidiText.auto(if (isArabic) coeff.mcLibelleAr else coeff.mcLibelleFr),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Medium
                                        )
                                        val exW = BidiText.ltr(coeff.coefficientExamen?.rawText ?: strings.missingDash)
                                        val ccW = BidiText.ltr(coeff.coefficientControleContinu?.rawText ?: strings.missingDash)
                                        val ciW = BidiText.ltr(coeff.coefficientControleIntermediaire?.rawText ?: strings.missingDash)
                                        Text(
                                            text = "${strings.examWeightLabel}: $exW • ${strings.ccWeightLabel}: $ccW • ${strings.intermediaryWeightLabel}: $ciW",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Grade Appeal Dialog
    pendingAppeal?.let { target ->
        AlertDialog(
            onDismissRequest = { if (!uiState.isAppealSubmitting) pendingAppeal = null },
            title = { Text(strings.appealDialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = BidiText.auto(target.subjectName),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = appealMotif,
                        onValueChange = { appealMotif = it },
                        placeholder = { Text(strings.appealMotifHint) },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("appeal_motif_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitAppeal(target.category, target.diaId, target.mcId, appealMotif)
                        pendingAppeal = null
                    },
                    enabled = appealMotif.isNotBlank() && !uiState.isAppealSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldDeep,
                        contentColor = Color.White
                    )
                ) {
                    if (uiState.isAppealSubmitting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Text(strings.confirmButton)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingAppeal = null }) {
                    Text(strings.cancelLabel)
                }
            }
        )
    }
}
