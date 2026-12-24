package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AssignmentLate
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Feedback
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.TabularGradeTextStyle
import com.example.viewmodel.DarajaSubScreen
import com.example.viewmodel.DarajaUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Daraja Exams Screen (الامتحانات):
 * - Grouped exam cards (16.dp radius) with FlowRow of date, time, and room
 * - Past exams dimmed (0.7f alpha) based on Algeria GMT+1 date (yyyy-MM-dd)
 * - Pedagogical Groups & Sections + quick button to Results/Appeals
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExamsScreen(
    uiState: DarajaUiState,
    onRefresh: () -> Unit,
    onTriggerUnverifiedExamSchedule: () -> Unit = {},
    onOpenAppeals: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    val isArabic = lang == AppLanguage.ARABIC

    val todayDz = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("GMT+1")
        }.format(Date())
    }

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

        // Quick link to Appeals & Published Results
        OutlinedButton(
            onClick = onOpenAppeals,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, palette.green.copy(alpha = 0.25f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = palette.greenSoft,
                contentColor = palette.green
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("exams_open_appeals_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Feedback,
                contentDescription = null,
                tint = palette.green,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "النتائج والطعون"
                    AppLanguage.FRENCH -> "Résultats & Recours"
                    AppLanguage.ENGLISH -> "Results & Appeals"
                },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.green
            )
        }

        // Pedagogical Groups & Sections
        if (uiState.groups.isNotEmpty()) {
            Text(
                text = strings.currentGroupsAndSections,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.ink
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                uiState.groups.forEach { grp ->
                    GlassCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(palette.greenSoft)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = palette.green,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Text(
                                text = BidiText.auto(grp.periodeLibelleLongLt),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.ink,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.greenSoft)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "${strings.sectionLabel}: ${BidiText.auto(grp.nomSection)} • ${strings.groupLabel}: ${BidiText.auto(grp.nomGroupePedagogique)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.green
                                )
                            }
                        }
                    }
                }
            }
        }

        // Official Exam Schedule grouped by session
        Text(
            text = strings.officialExamScheduleTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.ink
        )

        if (uiState.isLoading && uiState.examSchedule.isEmpty()) {
            DarajaLoadingSkeleton(cardCount = 3)
        } else if (uiState.examSchedule.isEmpty()) {
            AuroraStateIllustration(
                title = strings.noExamScheduleYet,
                accentColor = palette.green,
                badgeBgColor = palette.greenSoft
            )
        } else {
            val groupedExams = remember(uiState.examSchedule) {
                uiState.examSchedule.groupBy {
                    it.sessionLabel?.takeIf { s -> s.isNotBlank() } ?: ""
                }
            }
            groupedExams.forEach { (sessionLabel, exams) ->
                if (sessionLabel.isNotBlank()) {
                    Text(
                        text = BidiText.auto(sessionLabel),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.green
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    exams.forEach { item ->
                        val dateKey = item.dateExamen?.take(10).orEmpty()
                        val isPast = dateKey.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) && dateKey < todayDz

                        GlassCard(
                            cornerRadius = 16.dp,
                            contentPadding = 14.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (isPast) 0.7f else 1f)
                                .testTag("exam_schedule_item_${item.id}")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = BidiText.auto(if (isArabic) item.mcLibelleAr else item.mcLibelleFr),
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isPast) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(palette.unknownBg)
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = if (isArabic) "منتهي" else "Passé",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.unknownFg
                                            )
                                        }
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (dateKey.isNotBlank()) {
                                        ExamMetaChip(
                                            icon = Icons.Rounded.CalendarToday,
                                            text = BidiText.ltr(dateKey)
                                        )
                                    }
                                    val timeRange = listOfNotNull(item.heureDebut, item.heureFin)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" – ")
                                    if (timeRange.isNotBlank()) {
                                        ExamMetaChip(
                                            icon = Icons.Rounded.AccessTime,
                                            text = BidiText.ltr(timeRange)
                                        )
                                    }
                                    if (!item.lieu.isNullOrBlank()) {
                                        ExamMetaChip(
                                            icon = Icons.Rounded.LocationOn,
                                            text = BidiText.auto(item.lieu)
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
private fun ExamMetaChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    val palette = LocalDarajaPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.green,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = palette.muted
        )
    }
}

/**
 * Daraja Timetable Screen (جدول التوقيت) — dedicated bottom-nav tab:
 * - Scrollable horizontal day-tabs pill strip (الأحد–الخميس + Fri/Sat only if sessions exist)
 * - Active tab solid emerald with white text
 * - session-card items (16.dp radius) with 52.dp LTR time column, colored type chip
 *   (محاضرة → coursFg/Bg, أعمال موجهة → tdFg/Bg, أعمال تطبيقية → tpFg/Bg), module name, room & group
 */
@Composable
fun TimetableScreen(
    uiState: DarajaUiState,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    val isArabic = lang == AppLanguage.ARABIC

    val title = when (lang) {
        AppLanguage.ARABIC -> "جدول التوقيت"
        AppLanguage.FRENCH -> "Emploi du temps"
        AppLanguage.ENGLISH -> "Timetable"
    }

    val sortedSessions = remember(uiState.weeklySessions) {
        uiState.weeklySessions.sortedWith(compareBy({ it.jourId }, { it.plageHoraireHeureDebut }))
    }

    // Build day tabs: Sun(1)..Thu(5) always if available or default, plus Fri(6)/Sat(7) only if sessions exist
    data class DayTab(val key: String, val label: String)

    val dayTabs = remember(sortedSessions, lang) {
        val arabicDays = mapOf(
            1 to "الأحد",
            2 to "الإثنين",
            3 to "الثلاثاء",
            4 to "الأربعاء",
            5 to "الخميس",
            6 to "الجمعة",
            7 to "السبت"
        )
        val frenchDays = mapOf(
            1 to "Dimanche",
            2 to "Lundi",
            3 to "Mardi",
            4 to "Mercredi",
            5 to "Jeudi",
            6 to "Vendredi",
            7 to "Samedi"
        )
        val englishDays = mapOf(
            1 to "Sun",
            2 to "Mon",
            3 to "Tue",
            4 to "Wed",
            5 to "Thu",
            6 to "Fri",
            7 to "Sat"
        )
        val dayLabelsMap = when (lang) {
            AppLanguage.ARABIC -> arabicDays
            AppLanguage.FRENCH -> frenchDays
            AppLanguage.ENGLISH -> englishDays
        }

        val sessionJourIds = sortedSessions.map { it.jourId }.toSet()
        val orderedIds = mutableListOf(1, 2, 3, 4, 5)
        if (6 in sessionJourIds) orderedIds.add(6)
        if (7 in sessionJourIds) orderedIds.add(7)
        // Add any unexpected jourIds from backend
        sessionJourIds.filter { it !in orderedIds }.sorted().forEach { orderedIds.add(it) }

        orderedIds.map { id ->
            val fallbackFromData = sortedSessions.firstOrNull { it.jourId == id }?.let {
                if (isArabic) it.jourLibelleAr else it.jourLibelleFr
            }
            DayTab(
                key = id.toString(),
                label = dayLabelsMap[id] ?: fallbackFromData ?: id.toString()
            )
        }
    }

    var selectedDayIndex by rememberSaveable { mutableIntStateOf(0) }
    val safeDayIdx = if (dayTabs.isEmpty()) 0 else selectedDayIndex.coerceIn(0, dayTabs.lastIndex)
    val selectedDayId = dayTabs.getOrNull(safeDayIdx)?.key?.toIntOrNull()
    val daySessions = remember(sortedSessions, selectedDayId) {
        if (selectedDayId == null) emptyList()
        else sortedSessions.filter { it.jourId == selectedDayId }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DarajaScreenHeader(
            title = title,
            lastSyncedIso = uiState.lastSyncedIso,
            isStaleOffline = uiState.isStaleOffline,
            onRefresh = onRefresh
        )

        // Horizontal day-tabs pill strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            dayTabs.forEachIndexed { idx, tab ->
                val active = idx == safeDayIdx
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) palette.green else palette.surface)
                        .border(
                            BorderStroke(1.dp, if (active) palette.green else palette.border),
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { selectedDayIndex = idx }
                        .padding(horizontal = 16.dp)
                        .testTag("timetable_day_tab_$idx")
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (active) Color.White else palette.muted,
                        maxLines = 1
                    )
                }
            }
        }

        when {
            uiState.isLoading && sortedSessions.isEmpty() -> {
                DarajaLoadingSkeleton(cardCount = 3)
            }
            sortedSessions.isEmpty() -> {
                AuroraStateIllustration(
                    title = strings.noUpcomingExams,
                    accentColor = palette.green,
                    badgeBgColor = palette.greenSoft
                )
            }
            daySessions.isEmpty() -> {
                AuroraStateIllustration(
                    title = when (lang) {
                        AppLanguage.ARABIC -> "لا توجد حصص مبرمجة في هذا اليوم"
                        AppLanguage.FRENCH -> "Aucune séance prévue ce jour"
                        AppLanguage.ENGLISH -> "No classes scheduled for this day"
                    },
                    accentColor = palette.green,
                    badgeBgColor = palette.greenSoft
                )
            }
            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    daySessions.forEach { session ->
                        val apUpper = session.ap.trim().uppercase(Locale.US)
                        val (typeLabel, typeFg, typeBg) = when {
                            apUpper.contains("CM") || apUpper.contains("COURS") || apUpper == "C" -> Triple(
                                if (isArabic) "محاضرة" else "Cours",
                                palette.coursFg,
                                palette.coursBg
                            )
                            apUpper.contains("TP") -> Triple(
                                if (isArabic) "أعمال تطبيقية" else "TP",
                                palette.tpFg,
                                palette.tpBg
                            )
                            apUpper.contains("TD") -> Triple(
                                if (isArabic) "أعمال موجهة" else "TD",
                                palette.tdFg,
                                palette.tdBg
                            )
                            else -> Triple(
                                session.ap.ifBlank { "—" },
                                palette.green,
                                palette.greenSoft
                            )
                        }

                        GlassCard(
                            cornerRadius = 16.dp,
                            contentPadding = 14.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // 52.dp LTR time column
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.width(52.dp)
                                ) {
                                    Text(
                                        text = BidiText.ltr(session.plageHoraireHeureDebut.take(5)),
                                        style = TabularGradeTextStyle.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = palette.ink
                                        ),
                                        maxLines = 1
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .height(10.dp)
                                            .background(palette.border)
                                    )
                                    Text(
                                        text = BidiText.ltr(session.plageHoraireHeureFin.take(5)),
                                        style = TabularGradeTextStyle.copy(
                                            color = palette.muted
                                        ),
                                        maxLines = 1
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(typeFg.copy(alpha = 0.7f))
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(typeBg)
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = typeLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = typeFg
                                            )
                                        }
                                        if (session.groupe.isNotBlank()) {
                                            Text(
                                                text = BidiText.auto(session.groupe),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.muted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Text(
                                        text = BidiText.auto(if (isArabic) session.matiereAr else session.matiere),
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    if (!session.refLieuDesignation.isNullOrBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocationOn,
                                                contentDescription = null,
                                                tint = palette.green,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = BidiText.auto(session.refLieuDesignation),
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
                    }
                }
            }
        }
    }
}

/**
 * TranscriptsScreen retained & restyled to LocalDarajaPalette.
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
    val palette = LocalDarajaPalette.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC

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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { onOpenSubScreen(DarajaSubScreen.ACADEMIC_DEBTS) },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.border),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = palette.surface,
                    contentColor = palette.green
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("quick_tool_debts")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AssignmentLate,
                    contentDescription = null,
                    tint = palette.green,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.academicDebtsTool,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = { onOpenSubScreen(DarajaSubScreen.ACADEMIC_DISCHARGE) },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.border),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = palette.surface,
                    contentColor = palette.green
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("quick_tool_discharge")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = palette.green,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.academicDischargeTool,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val summary = uiState.annualSummary
        if (summary != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(palette.cardHeroBrush)
                    .padding(18.dp)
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
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = strings.annualDecisionSummary,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        val credText = summary.creditAcquis?.rawText ?: strings.missingDash
                        Text(
                            text = "${strings.creditsAcquiredLabel}: ${BidiText.ltr(credText)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        val decisionText = if (isArabic) {
                            summary.typeDecisionLibelleAr ?: summary.typeDecisionLibelleFr ?: strings.notPublishedYet
                        } else {
                            summary.typeDecisionLibelleFr ?: summary.typeDecisionLibelleAr ?: strings.notPublishedYet
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.18f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${strings.juryDecisionLabel}: ${BidiText.auto(decisionText)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))
                    VerbatimCircularAverageRing(
                        average = summary.moyenne,
                        label = strings.annualAverageLabel,
                        size = 86.dp,
                        onDarkHero = true
                    )
                }
            }
        }

        if (uiState.isLoading && uiState.transcripts.isEmpty()) {
            DarajaLoadingSkeleton(cardCount = 3)
        } else if (uiState.transcripts.isEmpty()) {
            AuroraStateIllustration(
                title = strings.notPublishedYet,
                accentColor = palette.green,
                badgeBgColor = palette.greenSoft
            )
        } else {
            uiState.transcripts.forEach { transcript ->
                GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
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
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink
                                )
                                Text(
                                    text = BidiText.auto(if (isArabic) transcript.niveauLibelleLongAr else transcript.niveauLibelleLongLt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.muted
                                )
                                val credVal = transcript.creditAcquis?.rawText ?: strings.missingDash
                                Text(
                                    text = "${strings.creditsAcquiredLabel}: ${BidiText.ltr(credVal)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.green
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            VerbatimCircularAverageRing(
                                average = transcript.moyenneSemestre ?: transcript.moyenne,
                                label = "",
                                size = 72.dp
                            )
                        }

                        transcript.bilanUes.forEach { ue ->
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(palette.surface2)
                                    .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = BidiText.auto(if (isArabic) ue.ueLibelleAr else ue.ueLibelleFr),
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.ink
                                        )
                                        val ueCredAcq = ue.creditAcquis?.rawText ?: strings.missingDash
                                        val ueCredReq = ue.credit?.rawText ?: strings.missingDash
                                        Text(
                                            text = "${strings.creditShort}: ${BidiText.ltr("$ueCredAcq / $ueCredReq")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.green
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    VerbatimGradeBadge(number = ue.moyenne)
                                }

                                ue.bilanMcs.forEach { mc ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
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
                                                color = palette.ink,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val mcCoeff = mc.coefficient?.rawText ?: strings.missingDash
                                            val mcCred = mc.creditObtenu?.rawText ?: strings.missingDash
                                            Text(
                                                text = "${strings.coefficientShort}: ${BidiText.ltr(mcCoeff)} • ${strings.creditShort}: ${BidiText.ltr(mcCred)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.muted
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
