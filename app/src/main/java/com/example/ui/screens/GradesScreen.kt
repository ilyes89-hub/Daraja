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
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.ui.components.AuroraStateIllustration
import com.example.ui.components.GlassCard
import com.example.ui.components.OfficialSourceHeader
import com.example.ui.components.VerbatimGradeBadge
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.GradeAmber
import com.example.ui.theme.GradeCoral
import com.example.ui.theme.GradeEmerald
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.TabularGradeTextStyle
import com.example.viewmodel.DarajaSubScreen
import com.example.viewmodel.DarajaUiState

@Composable
fun GradesScreen(
    uiState: DarajaUiState,
    onRefresh: () -> Unit,
    onOpenSubScreen: (DarajaSubScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OfficialSourceHeader(
            lastSyncedIso = uiState.lastSyncedIso,
            isStaleOffline = uiState.isStaleOffline,
            onRefresh = onRefresh
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.gradesScreenTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // Link to separate "Estimate - not official" calculator screen
        OutlinedButton(
            onClick = { onOpenSubScreen(DarajaSubScreen.ESTIMATED_AVERAGE) },
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, AuroraCyan.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("open_estimate_screen_button")
        ) {
            Icon(
                imageVector = Icons.Default.Calculate,
                contentDescription = null,
                tint = AuroraCyan,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = strings.openEstimatedCalculator,
                style = MaterialTheme.typography.labelLarge,
                color = AuroraCyan
            )
        }

        // Segmented Filter: 0 = Exam Marks, 1 = Continuous Assessments (TD/TP/PRJ), 2 = Subject Coefficients
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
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
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (active) AuroraViolet.copy(alpha = 0.32f)
                            else Color.Transparent
                        )
                        .clickable { selectedSubTab = index }
                        .padding(vertical = 10.dp, horizontal = 6.dp)
                        .testTag("grades_subtab_$index")
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) AuroraCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        when (selectedSubTab) {
            0 -> {
                if (uiState.examResults.isEmpty()) {
                    AuroraStateIllustration(
                        title = strings.noGradesPublishedYet,
                        subtitle = "${strings.notPublishedYet} • /infos/planningSession/dia/{cardId}/noteExamens",
                        accentColor = AuroraCyan
                    )
                } else {
                    val groupedBySession = uiState.examResults.groupBy { it.planningSessionIntitule }
                    groupedBySession.forEach { (sessionTitle, exams) ->
                        Text(
                            text = sessionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = AuroraCyan
                        )
                        exams.forEach { exam ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isArabic) exam.mcLibelleAr else exam.mcLibelleFr,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            val coeffStr = exam.rattachementMcCoefficient?.rawText ?: strings.missingDash
                                            Text(
                                                text = "${strings.coefficientShort}: $coeffStr",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        VerbatimGradeBadge(number = exam.noteExamen)
                                    }

                                    if (exam.autorisationDemandeRecours || exam.dateDebutDepotRecours != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    (if (exam.autorisationDemandeRecours) GradeEmerald else GradeAmber)
                                                        .copy(alpha = 0.14f)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Gavel,
                                                contentDescription = null,
                                                tint = if (exam.autorisationDemandeRecours) GradeEmerald else GradeAmber,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            val windowStr = buildString {
                                                if (exam.autorisationDemandeRecours) {
                                                    append(strings.appealAllowed)
                                                }
                                                if (!exam.dateDebutDepotRecours.isNullOrBlank() || !exam.dateLimiteDepotRecours.isNullOrBlank()) {
                                                    if (isNotEmpty()) append(" • ")
                                                    append("${exam.dateDebutDepotRecours ?: strings.missingDash} → ${exam.dateLimiteDepotRecours ?: strings.missingDash}")
                                                }
                                            }
                                            Text(
                                                text = windowStr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (uiState.continuousAssessments.isEmpty()) {
                    AuroraStateIllustration(
                        title = strings.noGradesPublishedYet,
                        subtitle = "${strings.notPublishedYet} • /infos/controleContinue/dia/{cardId}/notesCC",
                        accentColor = AuroraViolet
                    )
                } else {
                    val groupedByPeriod = uiState.continuousAssessments.groupBy {
                        if (isArabic) it.llPeriodeAr else it.llPeriode
                    }
                    groupedByPeriod.forEach { (periodLabel, assessments) ->
                        Text(
                            text = periodLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = AuroraCyan
                        )
                        assessments.forEach { cc ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isArabic) cc.rattachementMcMcLibelleAr else cc.rattachementMcMcLibelleFr,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(AuroraViolet.copy(alpha = 0.22f))
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = cc.apCode,
                                                    style = TabularGradeTextStyle,
                                                    color = AuroraCyan
                                                )
                                            }
                                            if (cc.absent == true) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(GradeCoral.copy(alpha = 0.22f))
                                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = strings.absentBadge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = GradeCoral
                                                    )
                                                }
                                            }
                                        }
                                        if (!cc.observation.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = cc.observation,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    VerbatimGradeBadge(number = cc.note)
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                if (uiState.courseCoefficients.isEmpty()) {
                    AuroraStateIllustration(
                        title = strings.notPublishedYet,
                        subtitle = "/infos/offreFormation/{ofId}/niveau/{niveauId}/Coefficients",
                        accentColor = AuroraCyan
                    )
                } else {
                    uiState.courseCoefficients.forEach { coeff ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (isArabic) coeff.mcLibelleAr else coeff.mcLibelleFr,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isArabic) coeff.periodeLibelleAr else coeff.periodeLibelleFr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AuroraCyan
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    WeightPill(
                                        label = strings.examWeightLabel,
                                        value = coeff.coefficientExamen?.rawText ?: strings.missingDash
                                    )
                                    WeightPill(
                                        label = strings.ccWeightLabel,
                                        value = coeff.coefficientControleContinu?.rawText ?: strings.missingDash
                                    )
                                    WeightPill(
                                        label = strings.intermediaryWeightLabel,
                                        value = coeff.coefficientControleIntermediaire?.rawText ?: strings.missingDash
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

@Composable
private fun WeightPill(label: String, value: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = TabularGradeTextStyle,
            color = AuroraCyan
        )
    }
}
