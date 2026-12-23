package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AssignmentLate
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.theme.GradeEmerald
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MintAccent
import com.example.ui.theme.MintIconBg
import com.example.ui.theme.TabularGradeTextStyle
import com.example.viewmodel.DarajaSubScreen
import com.example.viewmodel.DarajaUiState

/**
 * Clean Exams & Schedule Screen:
 * - Unified screen header with discreet "Last synced" & "Stale – offline" badge
 * - Pedagogical Groups & Sections
 * - Weekly Timetable grouped by day with clean cards, loading skeletons, and empty states
 * - Zero technical clutter or unverified panels
 */
@Composable
fun ExamsScreen(
    uiState: DarajaUiState,
    onRefresh: () -> Unit,
    onTriggerUnverifiedExamSchedule: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    val isDark = LocalIsDarkTheme.current
    val accentColor = if (isDark) MintAccent else EmeraldDeep

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DarajaScreenHeader(
            title = strings.examsScreenTitle,
            lastSyncedIso = uiState.lastSyncedIso,
            isStaleOffline = uiState.isStaleOffline,
            onRefresh = onRefresh
        )

        // 1. Current Pedagogical Groups & Sections
        if (uiState.groups.isNotEmpty()) {
            Text(
                text = strings.currentGroupsAndSections,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                uiState.groups.forEach { grp ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = BidiText.auto(grp.periodeLibelleLongLt),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${strings.sectionLabel}: ${BidiText.auto(grp.nomSection)} • ${strings.groupLabel}: ${BidiText.auto(grp.nomGroupePedagogique)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = accentColor
                            )
                        }
                    }
                }
            }
        }

        // 2. Official Exam Schedule (/infos/Examens/{oofId}/niveau/{niveauId}/examens)
        Text(
            text = strings.officialExamScheduleTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (uiState.isLoading && uiState.examSchedule.isEmpty()) {
            DarajaLoadingSkeleton(cardCount = 2)
        } else if (uiState.examSchedule.isEmpty()) {
            AuroraStateIllustration(
                title = strings.noExamScheduleYet
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                uiState.examSchedule.forEach { item ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exam_schedule_item_${item.id}")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = BidiText.auto(if (isArabic) item.mcLibelleAr else item.mcLibelleFr),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (!item.sessionLabel.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isDark) MintAccent.copy(alpha = 0.16f) else MintIconBg)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = BidiText.auto(item.sessionLabel),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accentColor
                                        )
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!item.dateExamen.isNullOrBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.CalendarToday,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = BidiText.ltr(item.dateExamen.take(10)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                val timeRange = listOfNotNull(item.heureDebut, item.heureFin).joinToString(" – ")
                                if (timeRange.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.AccessTime,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = BidiText.ltr(timeRange),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (!item.lieu.isNullOrBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.LocationOn,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = BidiText.auto(item.lieu),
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

        // 3. Weekly Class Timetable
        Text(
            text = strings.weeklyClassTimetable,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (uiState.isLoading && uiState.weeklySessions.isEmpty()) {
            DarajaLoadingSkeleton(cardCount = 3)
        } else if (uiState.weeklySessions.isEmpty()) {
            AuroraStateIllustration(
                title = strings.noUpcomingExams
            )
        } else {
            val groupedByDay = uiState.weeklySessions
                .sortedWith(compareBy({ it.jourId }, { it.plageHoraireHeureDebut }))
                .groupBy { if (isArabic) it.jourLibelleAr else it.jourLibelleFr }

            groupedByDay.forEach { (dayLabel, sessions) ->
                Text(
                    text = BidiText.auto(dayLabel),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = accentColor
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sessions.forEach { session ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = BidiText.auto(if (isArabic) session.matiereAr else session.matiere),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isDark) MintAccent.copy(alpha = 0.16f) else MintIconBg)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "${BidiText.ltr(session.ap)} • ${BidiText.auto(session.groupe)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accentColor
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.AccessTime,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = BidiText.ltr("${session.plageHoraireHeureDebut} – ${session.plageHoraireHeureFin}"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (!session.refLieuDesignation.isNullOrBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Outlined.LocationOn,
                                                contentDescription = null,
                                                tint = accentColor,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = BidiText.auto(session.refLieuDesignation),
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
    }
}

/**
 * Clean Transcripts Screen:
 * - Unified screen header with discreet "Last synced" & "Stale – offline" badge
 * - Secondary buttons for Academic Debts & Academic Discharge (Quitus)
 * - Annual Decision Summary Card
 * - Semester Transcripts grouped by Teaching Unit (UE) and Module (MC)
 */
@Composable
fun TranscriptsScreen(
    uiState: DarajaUiState,
    onRefresh: () -> Unit,
    onAttemptPdfDownload: () -> Unit = {},
    onOpenSubScreen: (DarajaSubScreen) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    val isDark = LocalIsDarkTheme.current
    val accentColor = if (isDark) MintAccent else EmeraldDeep

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DarajaScreenHeader(
            title = strings.transcriptsScreenTitle,
            lastSyncedIso = uiState.lastSyncedIso,
            isStaleOffline = uiState.isStaleOffline,
            onRefresh = onRefresh
        )

        // Academic Debts & Academic Discharge Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { onOpenSubScreen(DarajaSubScreen.ACADEMIC_DEBTS) },
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("quick_tool_debts")
            ) {
                Icon(
                    imageVector = Icons.Outlined.AssignmentLate,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.academicDebtsTool,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = { onOpenSubScreen(DarajaSubScreen.ACADEMIC_DISCHARGE) },
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("quick_tool_discharge")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Verified,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.academicDischargeTool,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 1. Annual Summary & Official Jury Decision
        val summary = uiState.annualSummary
        if (summary != null) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("annual_transcript_summary_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = strings.annualDecisionSummary,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val credText = summary.creditAcquis?.rawText ?: strings.missingDash
                        Text(
                            text = "${strings.creditsAcquiredLabel}: ${BidiText.ltr(credText)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val decisionText = if (isArabic) {
                            summary.typeDecisionLibelleAr ?: summary.typeDecisionLibelleFr ?: strings.notPublishedYet
                        } else {
                            summary.typeDecisionLibelleFr ?: summary.typeDecisionLibelleAr ?: strings.notPublishedYet
                        }
                        Text(
                            text = "${strings.juryDecisionLabel}: ${BidiText.auto(decisionText)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = GradeEmerald,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))
                    VerbatimCircularAverageRing(
                        average = summary.moyenne,
                        label = strings.annualAverageLabel,
                        size = 88.dp
                    )
                }
            }
        }

        // 2. Semester Transcripts
        if (uiState.isLoading && uiState.transcripts.isEmpty()) {
            DarajaLoadingSkeleton(cardCount = 3)
        } else if (uiState.transcripts.isEmpty()) {
            AuroraStateIllustration(
                title = strings.notPublishedYet
            )
        } else {
            uiState.transcripts.forEach { transcript ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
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
                                Text(
                                    text = BidiText.auto(if (isArabic) transcript.periodeLibelleAr else transcript.periodeLibelleFr),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = BidiText.auto(if (isArabic) transcript.niveauLibelleLongAr else transcript.niveauLibelleLongLt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val credVal = transcript.creditAcquis?.rawText ?: strings.missingDash
                                Text(
                                    text = "${strings.creditsAcquiredLabel}: ${BidiText.ltr(credVal)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))
                            VerbatimCircularAverageRing(
                                average = transcript.moyenneSemestre ?: transcript.moyenne,
                                label = "",
                                size = 84.dp
                            )
                        }

                        transcript.bilanUes.forEach { ue ->
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f))
                                    .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        val ueName = if (isArabic) ue.ueLibelleAr else ue.ueLibelleFr
                                        Text(
                                            text = BidiText.auto(ueName),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        val ueCredAcq = ue.creditAcquis?.rawText ?: strings.missingDash
                                        val ueCredReq = ue.credit?.rawText ?: strings.missingDash
                                        Text(
                                            text = "${strings.creditShort}: ${BidiText.ltr("$ueCredAcq / $ueCredReq")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accentColor
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    VerbatimGradeBadge(number = ue.moyenne)
                                }

                                ue.bilanMcs.forEach { mc ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = BidiText.auto(if (isArabic) mc.mcLibelleAr else mc.mcLibelleFr),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val mcCoeff = mc.coefficient?.rawText ?: strings.missingDash
                                            val mcCred = mc.creditObtenu?.rawText ?: strings.missingDash
                                            Text(
                                                text = "${strings.coefficientShort}: ${BidiText.ltr(mcCoeff)} • ${strings.creditShort}: ${BidiText.ltr(mcCred)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        VerbatimGradeBadge(number = mc.moyenneGenerale)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
