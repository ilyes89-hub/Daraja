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
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AssignmentLate
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ui.components.MintIconBadge
import com.example.ui.components.VerbatimCircularAverageRing
import com.example.ui.components.VerbatimGradeBadge
import com.example.ui.theme.BadgeAcademicBg
import com.example.ui.theme.BadgeAcademicFg
import com.example.ui.theme.BadgeExamsBg
import com.example.ui.theme.BadgeExamsFg
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MatteCardBorder
import com.example.ui.theme.MatteCardSurface
import com.example.ui.theme.MatteDarkBorder
import com.example.ui.theme.MatteDarkHero
import com.example.ui.theme.MatteDarkPrimary
import com.example.ui.theme.MatteDarkSurface
import com.example.ui.theme.MatteDarkTinted
import com.example.ui.theme.MatteHeroBadgeBg
import com.example.ui.theme.MatteHeroSubtext
import com.example.ui.theme.MatteHeroSurface
import com.example.ui.theme.MatteHeroText
import com.example.ui.theme.MattePrimary
import com.example.ui.theme.MatteTintedSurface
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
    val examFg = if (isDark) Color(0xFFB3B0E8) else BadgeExamsFg
    val examBg = if (isDark) Color(0xFF282647) else BadgeExamsBg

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
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MintIconBadge(
                                icon = Icons.Rounded.Groups,
                                containerSize = 44.dp,
                                iconSize = 24.dp,
                                cornerRadius = 14.dp,
                                tint = examFg,
                                backgroundColor = examBg
                            )
                            Text(
                                text = BidiText.auto(grp.periodeLibelleLongLt),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(examBg)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${strings.sectionLabel}: ${BidiText.auto(grp.nomSection)} • ${strings.groupLabel}: ${BidiText.auto(grp.nomGroupePedagogique)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = examFg
                                )
                            }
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
                title = strings.noExamScheduleYet,
                accentColor = examFg,
                badgeBgColor = examBg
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
                                            .background(examBg)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = BidiText.auto(item.sessionLabel),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = examFg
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
                                            imageVector = Icons.Rounded.CalendarToday,
                                            contentDescription = null,
                                            tint = examFg,
                                            modifier = Modifier.size(16.dp)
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
                                            imageVector = Icons.Rounded.AccessTime,
                                            contentDescription = null,
                                            tint = examFg,
                                            modifier = Modifier.size(16.dp)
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
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = examFg,
                                            modifier = Modifier.size(16.dp)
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
                title = strings.noUpcomingExams,
                accentColor = examFg,
                badgeBgColor = examBg
            )
        } else {
            val groupedByDay = uiState.weeklySessions
                .sortedWith(compareBy({ it.jourId }, { it.plageHoraireHeureDebut }))
                .groupBy { if (isArabic) it.jourLibelleAr else it.jourLibelleFr }

            groupedByDay.forEach { (dayLabel, sessions) ->
                Text(
                    text = BidiText.auto(dayLabel),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = examFg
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
                                            .background(examBg)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "${BidiText.ltr(session.ap)} • ${BidiText.auto(session.groupe)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = examFg
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccessTime,
                                            contentDescription = null,
                                            tint = examFg,
                                            modifier = Modifier.size(16.dp)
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
                                                imageVector = Icons.Rounded.LocationOn,
                                                contentDescription = null,
                                                tint = examFg,
                                                modifier = Modifier.size(16.dp)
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
    val accentColor = if (isDark) MatteDarkPrimary else MattePrimary
    val borderColor = if (isDark) MatteDarkBorder else MatteCardBorder
    val tintedBg = if (isDark) MatteDarkTinted else MatteTintedSurface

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
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, borderColor),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (isDark) MatteDarkSurface else MatteCardSurface,
                    contentColor = accentColor
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("quick_tool_debts")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AssignmentLate,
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
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, borderColor),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (isDark) MatteDarkSurface else MatteCardSurface,
                    contentColor = accentColor
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("quick_tool_discharge")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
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

        // 1. Solid Matte Pine Annual Summary Hero Card
        val summary = uiState.annualSummary
        if (summary != null) {
            GlassCard(
                cornerRadius = 24.dp,
                contentPadding = 18.dp,
                backgroundColorOverride = if (isDark) MatteDarkHero else MatteHeroSurface,
                borderColorOverride = MatteHeroBadgeBg,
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
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MintIconBadge(
                                icon = Icons.Rounded.School,
                                containerSize = 44.dp,
                                iconSize = 24.dp,
                                cornerRadius = 14.dp,
                                tint = Color.White,
                                backgroundColor = MatteHeroBadgeBg
                            )
                            Text(
                                text = strings.annualDecisionSummary,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MatteHeroText
                            )
                        }
                        val credText = summary.creditAcquis?.rawText ?: strings.missingDash
                        Text(
                            text = "${strings.creditsAcquiredLabel}: ${BidiText.ltr(credText)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MatteHeroSubtext
                        )
                        val decisionText = if (isArabic) {
                            summary.typeDecisionLibelleAr ?: summary.typeDecisionLibelleFr ?: strings.notPublishedYet
                        } else {
                            summary.typeDecisionLibelleFr ?: summary.typeDecisionLibelleAr ?: strings.notPublishedYet
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MatteHeroBadgeBg)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${strings.juryDecisionLabel}: ${BidiText.auto(decisionText)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MatteHeroText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))
                    VerbatimCircularAverageRing(
                        average = summary.moyenne,
                        label = strings.annualAverageLabel,
                        size = 88.dp,
                        onDarkHero = true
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
                                    .background(tintedBg)
                                    .border(1.dp, borderColor, RoundedCornerShape(16.dp))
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
