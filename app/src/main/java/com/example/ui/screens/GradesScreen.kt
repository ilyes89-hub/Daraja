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
import androidx.compose.material.icons.rounded.AssignmentLate
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.ui.components.AuroraStateIllustration
import com.example.ui.components.DarajaLoadingSkeleton
import com.example.ui.components.DarajaScreenHeader
import com.example.ui.components.GlassCard
import com.example.ui.components.VerbatimCircularAverageRing
import com.example.ui.components.VerbatimGradeBadge
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.TabularGradeTextStyle
import com.example.viewmodel.DarajaSubScreen
import com.example.viewmodel.DarajaUiState

private data class PendingAppealTarget(
    val category: String, // "noteExamens" or "noteCC"
    val diaId: Int,
    val mcId: Int,
    val subjectName: String
)

/**
 * Daraja Results Screen (النتائج):
 * - Header with sync status & refresh
 * - Compact quick links for Debts, Discharge (Quitus), and Estimated Average Calculator
 * - Vertical list of semester-card items (22.dp radius) with colored status chips
 *   (مصادق / قيد الانتظار / غير متوفر), GPA, module count, and full-width emerald-soft "عرض التفاصيل" button
 * - Detailed module/UE/exam/CC/coefficient view for the selected semester + Grade Appeal submission
 */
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
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    val isArabic = lang == AppLanguage.ARABIC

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
    val academicYearCode = uiState.selectedEnrollment?.anneeAcademiqueCode ?: uiState.currentAcademicYear?.code ?: strings.missingDash

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DarajaScreenHeader(
            title = strings.gradesScreenTitle,
            leadingIconResId = R.drawable.ic_3d_library,
            lastSyncedIso = uiState.lastSyncedIso,
            isStaleOffline = uiState.isStaleOffline,
            onRefresh = onRefresh
        )

        // Appeal feedback banner
        val appealFeedback = uiState.appealFeedbackMessage
        if (appealFeedback != null) {
            val isErr = uiState.appealFeedbackIsError
            val fg = if (isErr) palette.danger else palette.validatedFg
            val bg = if (isErr) palette.dangerSoft else palette.validatedBg
            Surface(
                color = bg,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClearAppealFeedback() }
            ) {
                Text(
                    text = if (appealFeedback == "appeal_ok") strings.appealSubmittedSuccess else strings.appealSubmitFailed,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = fg,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Quick academic tools row (Debts, Discharge, Estimated Average)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactToolPill(
                icon = Icons.Rounded.AssignmentLate,
                label = if (isArabic) "الديون" else strings.academicDebtsTool,
                testTag = "quick_tool_debts",
                onClick = { onOpenSubScreen(DarajaSubScreen.ACADEMIC_DEBTS) },
                modifier = Modifier.weight(1f)
            )
            CompactToolPill(
                icon = Icons.Rounded.Verified,
                label = if (isArabic) "تبرئة الذمة" else strings.academicDischargeTool,
                testTag = "quick_tool_discharge",
                onClick = { onOpenSubScreen(DarajaSubScreen.ACADEMIC_DISCHARGE) },
                modifier = Modifier.weight(1f)
            )
            CompactToolPill(
                icon = Icons.Rounded.Calculate,
                label = when (lang) {
                    AppLanguage.ARABIC -> "حاسبة المعدل"
                    AppLanguage.FRENCH -> "Simulateur"
                    AppLanguage.ENGLISH -> "GPA Calc"
                },
                testTag = "open_estimate_screen_button",
                onClick = { onOpenSubScreen(DarajaSubScreen.ESTIMATED_AVERAGE) },
                modifier = Modifier.weight(1f)
            )
        }
        CompactToolPill(
            icon = Icons.Rounded.School,
            label = when (lang) {
                AppLanguage.ARABIC -> "تسجيلاتي وكشف النقاط PDF"
                AppLanguage.FRENCH -> "Mes inscriptions & Export PDF"
                AppLanguage.ENGLISH -> "My Registrations & PDF Export"
            },
            testTag = "quick_tool_registrations",
            onClick = { onOpenSubScreen(DarajaSubScreen.REGISTRATIONS) },
            modifier = Modifier.fillMaxWidth()
        )
        CompactToolPill(
            icon = Icons.Rounded.EventBusy,
            label = when (lang) {
                AppLanguage.ARABIC -> "الغيابات والإقصاءات"
                AppLanguage.FRENCH -> "Absences & Exclusions"
                AppLanguage.ENGLISH -> "Absences & Exclusions"
            },
            testTag = "quick_tool_absences",
            onClick = { onOpenSubScreen(DarajaSubScreen.ABSENCES) },
            modifier = Modifier.fillMaxWidth()
        )

        // 1. Vertical list of semester-cards (22.dp radius) with status chips & "عرض التفاصيل"
        if (uiState.transcripts.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                uiState.transcripts.forEachIndexed { index, transcript ->
                    val isSelected = safeSemesterIndex == index
                    val avg = transcript.moyenneSemestre ?: transcript.moyenne
                    val avgVal = avg?.numericValue
                    val (statusText, statusFg, statusBg) = when {
                        avgVal == null -> Triple(
                            if (isArabic) "غير متوفر" else if (lang == AppLanguage.FRENCH) "Indisponible" else "N/A",
                            palette.unknownFg,
                            palette.unknownBg
                        )
                        avgVal >= 10.0 -> Triple(
                            if (isArabic) "مصادق" else if (lang == AppLanguage.FRENCH) "Validé" else "Validated",
                            palette.validatedFg,
                            palette.validatedBg
                        )
                        else -> Triple(
                            if (isArabic) "قيد الانتظار" else if (lang == AppLanguage.FRENCH) "En attente" else "Pending",
                            palette.pendingFg,
                            palette.pendingBg
                        )
                    }
                    val semTitle = if (isArabic) transcript.periodeLibelleAr else transcript.periodeLibelleFr
                    val moduleCount = transcript.bilanUes.sumOf { it.bilanMcs.size }

                    GlassCard(
                        cornerRadius = 24.dp,
                        contentPadding = 16.dp,
                        borderColorOverride = if (isSelected) palette.green.copy(alpha = 0.45f) else palette.border,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("semester_segment_$index")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = BidiText.auto(semTitle),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${BidiText.ltr(academicYearCode)} • $moduleCount ${if (isArabic) "مادة" else "mod."}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.muted
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(statusBg)
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = statusFg
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = if (isArabic) "المعدل" else "Moyenne",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.muted
                                        )
                                        Text(
                                            text = BidiText.ltr(avg?.rawText ?: strings.missingDash),
                                            style = TabularGradeTextStyle.copy(
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = palette.ink
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = strings.creditsAcquiredLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.muted
                                        )
                                        Text(
                                            text = BidiText.ltr(transcript.creditAcquis?.rawText ?: strings.missingDash),
                                            style = TabularGradeTextStyle.copy(
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = palette.ink
                                        )
                                    }
                                }

                                VerbatimCircularAverageRing(
                                    average = avg,
                                    label = "",
                                    size = 56.dp,
                                    strokeWidthDp = 6.dp
                                )
                            }

                            // Full-width palette.greenSoft button ("عرض التفاصيل", 16.dp radius)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isSelected) palette.green else palette.greenSoft)
                                    .clickable { selectedSemesterIdx = index }
                                    .testTag("semester_details_btn_$index")
                            ) {
                                Text(
                                    text = if (isArabic) {
                                        if (isSelected) "يتم عرض التفاصيل أدناه" else "عرض التفاصيل"
                                    } else if (lang == AppLanguage.FRENCH) {
                                        if (isSelected) "Détails affichés ci-dessous" else "Voir les détails"
                                    } else {
                                        if (isSelected) "Showing details below" else "View details"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) Color.White else palette.green
                                )
                            }
                        }
                    }
                }
            }
        } else if (semesterLabels.isNotEmpty()) {
            // Fallback semester selector when transcripts are unavailable yet
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surface2)
                    .border(1.dp, palette.border, RoundedCornerShape(16.dp))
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) palette.green else Color.Transparent)
                            .clickable { selectedSemesterIdx = index }
                            .padding(horizontal = 8.dp)
                            .testTag("semester_segment_$index")
                    ) {
                        Text(
                            text = BidiText.auto(label),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) Color.White else palette.muted,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Annual Decision Summary badge when available
        val decisionText = uiState.annualSummary?.let { summary ->
            if (isArabic) summary.typeDecisionLibelleAr ?: summary.typeDecisionLibelleFr
            else summary.typeDecisionLibelleFr ?: summary.typeDecisionLibelleAr
        }
        if (!decisionText.isNullOrBlank()) {
            Surface(
                color = palette.greenSoft,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, palette.green.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        tint = palette.green,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "${strings.juryDecisionLabel}: ${BidiText.auto(decisionText)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.greenDark,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Category Filter (0 = Modules & Exams, 1 = Continuous Assessments, 2 = Weights)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surface2)
                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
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
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) palette.green else Color.Transparent)
                        .clickable { selectedSubTab = index }
                        .padding(horizontal = 4.dp)
                        .testTag("grades_subtab_$index")
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) Color.White else palette.muted,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Detailed List of Modules / Exams / CC / Coefficients
        when (selectedSubTab) {
            0 -> {
                if (uiState.isLoading && selectedTranscript == null && uiState.examResults.isEmpty()) {
                    DarajaLoadingSkeleton(cardCount = 3)
                } else if (selectedTranscript != null && selectedTranscript.bilanUes.isNotEmpty()) {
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
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = BidiText.ltr(ueAvgStr),
                                style = TabularGradeTextStyle.copy(fontWeight = FontWeight.Bold),
                                color = palette.green
                            )
                        }

                        // Structured Module Table: المقياس | المعامل | TD/TP | الامتحان | المعدل
                        GlassCard(
                            cornerRadius = 24.dp,
                            contentPadding = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                // Table header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.surface2)
                                        .padding(horizontal = 8.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.ARABIC -> "المقياس"
                                            AppLanguage.FRENCH -> "Module"
                                            AppLanguage.ENGLISH -> "Module"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.muted,
                                        modifier = Modifier.weight(2.2f)
                                    )
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.ARABIC -> "المعامل"
                                            AppLanguage.FRENCH -> "Coef"
                                            AppLanguage.ENGLISH -> "Coef"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.muted,
                                        modifier = Modifier.weight(0.8f)
                                    )
                                    Text(
                                        text = "TD/TP",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.muted,
                                        modifier = Modifier.weight(0.95f)
                                    )
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.ARABIC -> "الامتحان"
                                            AppLanguage.FRENCH -> "Exam"
                                            AppLanguage.ENGLISH -> "Exam"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.muted,
                                        modifier = Modifier.weight(0.95f)
                                    )
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.ARABIC -> "المعدل"
                                            AppLanguage.FRENCH -> "Moy."
                                            AppLanguage.ENGLISH -> "Avg"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.muted,
                                        modifier = Modifier.weight(0.95f)
                                    )
                                }

                                ue.bilanMcs.forEachIndexed { rowIdx, mc ->
                                    val mcName = if (isArabic) mc.mcLibelleAr else mc.mcLibelleFr
                                    val normFr = mc.mcLibelleFr.trim().lowercase()
                                    val normAr = mc.mcLibelleAr.trim().lowercase()
                                    val ccMatch = uiState.continuousAssessments.firstOrNull { cc ->
                                        val cFr = cc.rattachementMcMcLibelleFr.trim().lowercase()
                                        val cAr = cc.rattachementMcMcLibelleAr.trim().lowercase()
                                        (normFr.isNotEmpty() && cFr == normFr) || (normAr.isNotEmpty() && cAr == normAr)
                                    }?.note?.rawText ?: strings.missingDash
                                    val examMatch = uiState.examResults.firstOrNull { ex ->
                                        val eFr = ex.mcLibelleFr.trim().lowercase()
                                        val eAr = ex.mcLibelleAr.trim().lowercase()
                                        (normFr.isNotEmpty() && eFr == normFr) || (normAr.isNotEmpty() && eAr == normAr)
                                    }?.noteExamen?.rawText ?: strings.missingDash
                                    val avgNum = mc.moyenneGenerale
                                    val avgColor = when {
                                        avgNum == null -> palette.muted
                                        avgNum.numericValue >= 10.0 -> palette.emeraldFg
                                        else -> palette.amberFg
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = BidiText.auto(mcName),
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.ink,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(2.2f).padding(end = 4.dp)
                                        )
                                        Text(
                                            text = BidiText.ltr(mc.coefficient?.rawText ?: strings.missingDash),
                                            style = TabularGradeTextStyle.copy(fontSize = 12.sp),
                                            color = palette.muted,
                                            modifier = Modifier.weight(0.8f)
                                        )
                                        Text(
                                            text = BidiText.ltr(ccMatch),
                                            style = TabularGradeTextStyle.copy(fontSize = 12.sp),
                                            color = palette.skyFg,
                                            modifier = Modifier.weight(0.95f)
                                        )
                                        Text(
                                            text = BidiText.ltr(examMatch),
                                            style = TabularGradeTextStyle.copy(fontSize = 12.sp),
                                            color = palette.ink,
                                            modifier = Modifier.weight(0.95f)
                                        )
                                        Text(
                                            text = BidiText.ltr(avgNum?.rawText ?: strings.missingDash),
                                            style = TabularGradeTextStyle.copy(
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = avgColor,
                                            modifier = Modifier.weight(0.95f)
                                        )
                                    }
                                    if (rowIdx < ue.bilanMcs.lastIndex) {
                                        androidx.compose.material3.HorizontalDivider(
                                            thickness = 1.dp,
                                            color = palette.border
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Show published exam appeals below transcript if any allow appeals
                    val appealableExams = remember(uiState.examResults) {
                        uiState.examResults.filter { it.autorisationDemandeRecours && it.recoursDemande != true }
                    }
                    if (appealableExams.isNotEmpty()) {
                        Text(
                            text = if (isArabic) "طعون الامتحانات المتاحة" else strings.submitAppealButton,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                        appealableExams.forEach { exam ->
                            val name = if (isArabic) exam.mcLibelleAr else exam.mcLibelleFr
                            GlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = BidiText.auto(name),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = strings.appealAllowed,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.pendingFg
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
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
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, palette.pendingFg.copy(alpha = 0.5f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = palette.pendingBg,
                                            contentColor = palette.pendingFg
                                        ),
                                        modifier = Modifier.height(48.dp).testTag("appeal_exam_${exam.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Feedback,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.submitAppealButton, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                } else if (uiState.examResults.isEmpty()) {
                    AuroraStateIllustration(
                        title = strings.noGradesPublishedYet,
                        accentColor = palette.green,
                        badgeBgColor = palette.greenSoft
                    )
                } else {
                    val groupedBySession = uiState.examResults.groupBy { it.planningSessionIntitule }
                    groupedBySession.forEach { (sessionTitle, exams) ->
                        Text(
                            text = BidiText.auto(sessionTitle),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            exams.forEach { exam ->
                                GlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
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
                                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.ink,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val coeffStr = exam.rattachementMcCoefficient?.rawText ?: strings.missingDash
                                                val captionText = buildString {
                                                    append("${strings.coefficientShort}: ${BidiText.ltr(coeffStr)}")
                                                    if (exam.recoursDemande == true) append(" • ${strings.appealRequestedBadge}")
                                                    else if (exam.autorisationDemandeRecours) append(" • ${strings.appealAllowed}")
                                                }
                                                Text(
                                                    text = captionText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.muted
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
                                                shape = RoundedCornerShape(14.dp),
                                                border = BorderStroke(1.dp, palette.pendingFg.copy(alpha = 0.5f)),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    containerColor = palette.pendingBg,
                                                    contentColor = palette.pendingFg
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("appeal_exam_${exam.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Feedback,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(strings.submitAppealButton, fontWeight = FontWeight.Bold)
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
                        title = strings.noGradesPublishedYet,
                        accentColor = palette.green,
                        badgeBgColor = palette.greenSoft
                    )
                } else {
                    val groupedByPeriod = uiState.continuousAssessments.groupBy {
                        if (isArabic) it.llPeriodeAr else it.llPeriode
                    }
                    groupedByPeriod.forEach { (periodLabel, assessments) ->
                        Text(
                            text = BidiText.auto(periodLabel),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            assessments.forEach { cc ->
                                GlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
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
                                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.ink,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = BidiText.ltr(cc.apCode),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = palette.green
                                                    )
                                                    if (cc.absent == true) {
                                                        Text(
                                                            text = strings.absentBadge,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = palette.danger
                                                        )
                                                    }
                                                    if (cc.recoursDemande == true) {
                                                        Text(
                                                            text = strings.appealRequestedBadge,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = palette.validatedFg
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
                                                shape = RoundedCornerShape(14.dp),
                                                border = BorderStroke(1.dp, palette.pendingFg.copy(alpha = 0.5f)),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    containerColor = palette.pendingBg,
                                                    contentColor = palette.pendingFg
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("appeal_cc_${cc.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Feedback,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(strings.submitAppealButton, fontWeight = FontWeight.Bold)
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
                        title = strings.notPublishedYet,
                        accentColor = palette.green,
                        badgeBgColor = palette.greenSoft
                    )
                } else {
                    val groupedByPeriod = uiState.courseCoefficients.groupBy {
                        if (isArabic) it.periodeLibelleAr else it.periodeLibelleFr
                    }
                    groupedByPeriod.forEach { (periodTitle, coeffs) ->
                        Text(
                            text = BidiText.auto(periodTitle),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            coeffs.forEach { coeff ->
                                GlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = BidiText.auto(if (isArabic) coeff.mcLibelleAr else coeff.mcLibelleFr),
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.ink
                                        )
                                        val exW = BidiText.ltr(coeff.coefficientExamen?.rawText ?: strings.missingDash)
                                        val ccW = BidiText.ltr(coeff.coefficientControleContinu?.rawText ?: strings.missingDash)
                                        val ciW = BidiText.ltr(coeff.coefficientControleIntermediaire?.rawText ?: strings.missingDash)
                                        Text(
                                            text = "${strings.examWeightLabel}: $exW • ${strings.ccWeightLabel}: $ccW • ${strings.intermediaryWeightLabel}: $ciW",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.muted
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
            containerColor = palette.surface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    strings.appealDialogTitle,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = BidiText.auto(target.subjectName),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.ink
                    )
                    OutlinedTextField(
                        value = appealMotif,
                        onValueChange = { appealMotif = it },
                        placeholder = { Text(strings.appealMotifHint, color = palette.muted) },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.green,
                            unfocusedBorderColor = palette.border,
                            focusedContainerColor = palette.surface2,
                            unfocusedContainerColor = palette.surface2,
                            focusedTextColor = palette.ink,
                            unfocusedTextColor = palette.ink
                        ),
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
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.green,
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
                        Text(strings.confirmButton, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingAppeal = null }) {
                    Text(strings.cancelLabel, color = palette.muted)
                }
            }
        )
    }
}

@Composable
private fun CompactToolPill(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface)
            .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.green,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
