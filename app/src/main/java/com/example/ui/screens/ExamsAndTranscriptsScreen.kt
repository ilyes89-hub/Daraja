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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PictureAsPdf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppLanguage
import com.example.ui.components.AuroraStateIllustration
import com.example.ui.components.GlassCard
import com.example.ui.components.OfficialSourceHeader
import com.example.ui.components.VerbatimCircularAverageRing
import com.example.ui.components.VerbatimGradeBadge
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraMagenta
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.GradeAmber
import com.example.ui.theme.GradeEmerald
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.TabularGradeTextStyle
import com.example.viewmodel.DarajaUiState

@Composable
fun ExamsScreen(
    uiState: DarajaUiState,
    onRefresh: () -> Unit,
    onTriggerUnverifiedExamSchedule: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OfficialSourceHeader(
            lastSyncedIso = uiState.lastSyncedIso,
            isStaleOffline = uiState.isStaleOffline,
            onRefresh = onRefresh
        )

        Text(
            text = strings.examsScreenTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        // 1. Transparent Unverified Endpoint Card (NotConfiguredError for Exam Room/Date Schedule)
        GlassCard(
            glowColor = GradeAmber,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("unverified_exam_schedule_card")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = GradeAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.unverifiedExamScheduleTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = GradeAmber
                    )
                }
                Text(
                    text = strings.unverifiedExamScheduleBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onTriggerUnverifiedExamSchedule,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GradeAmber.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("trigger_exam_schedule_not_configured_btn")
                ) {
                    Text(
                        text = "NotConfiguredError: examScheduleTimetable",
                        style = TabularGradeTextStyle.copy(fontSize = 12.sp),
                        color = GradeAmber
                    )
                }
            }
        }

        // 2. Weekly Class Timetable (/infos/seanceEmploi/inscription/{enrollmentId})
        Text(
            text = strings.weeklyClassTimetable,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (uiState.weeklySessions.isEmpty()) {
            AuroraStateIllustration(
                title = strings.notPublishedYet,
                subtitle = "/infos/seanceEmploi/inscription/{enrollmentId}",
                accentColor = AuroraCyan
            )
        } else {
            val groupedByDay = uiState.weeklySessions
                .sortedWith(compareBy({ it.jourId }, { it.plageHoraireHeureDebut }))
                .groupBy { if (isArabic) it.jourLibelleAr else it.jourLibelleFr }

            groupedByDay.forEach { (dayLabel, sessions) ->
                Text(
                    text = dayLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = AuroraCyan
                )
                sessions.forEach { session ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isArabic) session.matiereAr else session.matiere,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(AuroraViolet.copy(alpha = 0.24f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "${session.ap} • ${session.groupe}",
                                        style = TabularGradeTextStyle.copy(fontSize = 12.sp),
                                        color = AuroraCyan
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AccessTime,
                                        contentDescription = null,
                                        tint = AuroraCyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${session.plageHoraireHeureDebut} – ${session.plageHoraireHeureFin}",
                                        style = TabularGradeTextStyle.copy(fontSize = 12.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!session.refLieuDesignation.isNullOrBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = AuroraMagenta,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = session.refLieuDesignation,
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

@Composable
fun TranscriptsScreen(
    uiState: DarajaUiState,
    onRefresh: () -> Unit,
    onAttemptPdfDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC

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
                text = strings.transcriptsScreenTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }

        // PDF Download Button -> Throws & Surfaces NotConfiguredError per Server Contract
        OutlinedButton(
            onClick = onAttemptPdfDownload,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, GradeAmber.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("download_transcript_pdf_button")
        ) {
            Icon(
                imageVector = Icons.Default.PictureAsPdf,
                contentDescription = null,
                tint = GradeAmber,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${strings.downloadPdfButton} (${strings.unverifiedPdfNoticeTitle})",
                style = MaterialTheme.typography.labelLarge,
                color = GradeAmber
            )
        }

        // 1. Annual Summary & Official Jury Decision (/infos/bac/{uuid}/dia/{enrollmentId}/annuel/bilan)
        val summary = uiState.annualSummary
        if (summary != null) {
            GlassCard(
                glowColor = GradeEmerald,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("annual_transcript_summary_card")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = GradeEmerald,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.annualDecisionSummary,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    VerbatimCircularAverageRing(
                        average = summary.moyenne,
                        label = strings.annualAverageLabel
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = strings.creditsAcquiredLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = summary.creditAcquis?.rawText ?: strings.missingDash,
                                style = TabularGradeTextStyle.copy(fontSize = 20.sp),
                                color = AuroraCyan
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = strings.juryDecisionLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val decisionText = if (isArabic) {
                                summary.typeDecisionLibelleAr ?: summary.typeDecisionLibelleFr ?: strings.notPublishedYet
                            } else {
                                summary.typeDecisionLibelleFr ?: summary.typeDecisionLibelleAr ?: strings.notPublishedYet
                            }
                            Text(
                                text = decisionText,
                                style = MaterialTheme.typography.titleMedium,
                                color = GradeEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 2. Semester Transcripts -> Teaching Units (bilanUes) -> Modules (bilanMcs)
        if (uiState.transcripts.isEmpty()) {
            AuroraStateIllustration(
                title = strings.notPublishedYet,
                subtitle = "/infos/bac/{uuid}/dias/{enrollmentId}/periode/bilans",
                accentColor = AuroraViolet
            )
        } else {
            uiState.transcripts.forEach { transcript ->
                GlassCard(
                    glowColor = AuroraViolet,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Semester Header + Circular Ring
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) transcript.periodeLibelleAr else transcript.periodeLibelleFr,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = AuroraCyan
                                )
                                Text(
                                    text = if (isArabic) transcript.niveauLibelleLongAr else transcript.niveauLibelleLongLt,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${strings.creditsAcquiredLabel}: ${transcript.creditAcquis?.rawText ?: strings.missingDash}",
                                    style = TabularGradeTextStyle.copy(fontSize = 14.sp),
                                    color = GradeEmerald
                                )
                                if (transcript.moyenneSn != null) {
                                    Text(
                                        text = "${strings.normalSessionAverageLabel}: ${transcript.moyenneSn.rawText}",
                                        style = TabularGradeTextStyle.copy(fontSize = 13.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            VerbatimCircularAverageRing(
                                average = transcript.moyenneSemestre ?: transcript.moyenne,
                                label = strings.semesterAverageLabel,
                                size = 96.dp
                            )
                        }

                        // Teaching Units (bilanUes)
                        transcript.bilanUes.forEach { ue ->
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.04f))
                                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        val ueName = if (isArabic) ue.ueLibelleAr else ue.ueLibelleFr
                                        val ueNature = if (isArabic) ue.ueNatureLcAr else ue.ueNatureLcFr
                                        Text(
                                            text = "$ueName ($ueNature)",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val ueCredAcq = ue.creditAcquis?.rawText ?: strings.missingDash
                                        val ueCredReq = ue.credit?.rawText ?: strings.missingDash
                                        Text(
                                            text = "${strings.creditShort}: $ueCredAcq / $ueCredReq",
                                            style = TabularGradeTextStyle.copy(fontSize = 12.sp),
                                            color = AuroraCyan
                                        )
                                    }
                                    VerbatimGradeBadge(number = ue.moyenne)
                                }

                                // Modules inside UE (bilanMcs)
                                ue.bilanMcs.forEach { mc ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White.copy(alpha = 0.03f))
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isArabic) mc.mcLibelleAr else mc.mcLibelleFr,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            val mcCoeff = mc.coefficient?.rawText ?: strings.missingDash
                                            val mcCred = mc.creditObtenu?.rawText ?: strings.missingDash
                                            Text(
                                                text = "${strings.coefficientShort}: $mcCoeff • ${strings.creditShort}: $mcCred",
                                                style = TabularGradeTextStyle.copy(fontSize = 12.sp),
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
