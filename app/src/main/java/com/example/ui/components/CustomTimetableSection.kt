package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Room
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.timetable.CustomTimetableEntry
import com.example.timetable.CustomTimetableStore
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.TabularGradeTextStyle
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.TimeZone

private val DAY_OPTIONS_SAT_TO_THU = listOf(7, 1, 2, 3, 4, 5)

fun dayLabelFor(dayId: Int, lang: AppLanguage): String = when (lang) {
    AppLanguage.ARABIC -> when (dayId) {
        7 -> "السبت"; 1 -> "الأحد"; 2 -> "الإثنين"; 3 -> "الثلاثاء"; 4 -> "الأربعاء"; 5 -> "الخميس"; 6 -> "الجمعة"; else -> "—"
    }
    AppLanguage.FRENCH -> when (dayId) {
        7 -> "Samedi"; 1 -> "Dimanche"; 2 -> "Lundi"; 3 -> "Mardi"; 4 -> "Mercredi"; 5 -> "Jeudi"; 6 -> "Vendredi"; else -> "—"
    }
    AppLanguage.ENGLISH -> when (dayId) {
        7 -> "Sat"; 1 -> "Sun"; 2 -> "Mon"; 3 -> "Tue"; 4 -> "Wed"; 5 -> "Thu"; 6 -> "Fri"; else -> "—"
    }
}

private data class LiveSessionClock(
    val dayOfWeek: Int, // Calendar.SUNDAY=1 .. Calendar.SATURDAY=7
    val minutesSinceMidnight: Int
)

private data class SessionHighlight(
    val entry: CustomTimetableEntry,
    val isLiveNow: Boolean,
    val minutesRemainingOrUntil: Int,
    val daysAhead: Int
)

private fun currentAlgeriaClock(): LiveSessionClock {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("Africa/Algiers"))
    return LiveSessionClock(
        dayOfWeek = cal.get(Calendar.DAY_OF_WEEK),
        minutesSinceMidnight = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    )
}

private fun parseSessionMinutes(raw: String): Int? {
    val match = Regex("(\\d{1,2}):(\\d{2})").find(raw.trim()) ?: return null
    val h = match.groupValues[1].toIntOrNull() ?: return null
    val m = match.groupValues[2].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}

private fun findSessionHighlight(
    entries: List<CustomTimetableEntry>,
    clock: LiveSessionClock
): SessionHighlight? {
    if (entries.isEmpty()) return null

    // 1. Prefer any session running right now
    entries.forEach { entry ->
        if (entry.dayId == clock.dayOfWeek) {
            val start = parseSessionMinutes(entry.startTime) ?: return@forEach
            val end = parseSessionMinutes(entry.endTime) ?: return@forEach
            if (end > start && clock.minutesSinceMidnight in start until end) {
                return SessionHighlight(
                    entry = entry,
                    isLiveNow = true,
                    minutesRemainingOrUntil = end - clock.minutesSinceMidnight,
                    daysAhead = 0
                )
            }
        }
    }

    // 2. Otherwise pick the earliest upcoming session across the week
    var best: SessionHighlight? = null
    entries.forEach { entry ->
        val start = parseSessionMinutes(entry.startTime) ?: return@forEach
        val rawDaysAhead = (entry.dayId - clock.dayOfWeek + 7) % 7
        val (effectiveDaysAhead, deltaMinutes) = if (rawDaysAhead == 0 && start > clock.minutesSinceMidnight) {
            0 to (start - clock.minutesSinceMidnight)
        } else if (rawDaysAhead == 0) {
            7 to (7 * 1440 - (clock.minutesSinceMidnight - start))
        } else {
            rawDaysAhead to (rawDaysAhead * 1440 + (start - clock.minutesSinceMidnight))
        }
        if (best == null || deltaMinutes < best!!.minutesRemainingOrUntil) {
            best = SessionHighlight(
                entry = entry,
                isLiveNow = false,
                minutesRemainingOrUntil = deltaMinutes,
                daysAhead = effectiveDaysAhead
            )
        }
    }
    return best
}

private fun formatHighlightBadge(highlight: SessionHighlight, lang: AppLanguage): String {
    val mins = highlight.minutesRemainingOrUntil.coerceAtLeast(1)
    if (highlight.isLiveNow) {
        val remText = if (mins >= 60) {
            val h = mins / 60
            val m = mins % 60
            when (lang) {
                AppLanguage.ARABIC -> if (m > 0) "تنتهي بعد $h س $m د" else "تنتهي بعد $h س"
                AppLanguage.FRENCH -> if (m > 0) "fin dans ${h}h ${m}m" else "fin dans ${h}h"
                AppLanguage.ENGLISH -> if (m > 0) "ends in ${h}h ${m}m" else "ends in ${h}h"
            }
        } else {
            when (lang) {
                AppLanguage.ARABIC -> "تنتهي بعد $mins د"
                AppLanguage.FRENCH -> "fin dans $mins min"
                AppLanguage.ENGLISH -> "ends in $mins min"
            }
        }
        val title = when (lang) {
            AppLanguage.ARABIC -> "جارية الآن"
            AppLanguage.FRENCH -> "En cours"
            AppLanguage.ENGLISH -> "Live now"
        }
        return "$title • $remText"
    }

    val title = when (lang) {
        AppLanguage.ARABIC -> "الحصة القادمة"
        AppLanguage.FRENCH -> "Prochain cours"
        AppLanguage.ENGLISH -> "Next class"
    }
    val whenText = when {
        mins < 60 -> when (lang) {
            AppLanguage.ARABIC -> "بعد $mins د"
            AppLanguage.FRENCH -> "dans $mins min"
            AppLanguage.ENGLISH -> "in $mins min"
        }
        highlight.daysAhead == 0 || mins < 14 * 60 -> {
            val h = mins / 60
            val m = mins % 60
            when (lang) {
                AppLanguage.ARABIC -> if (m > 0) "بعد $h س $m د" else "بعد $h س"
                AppLanguage.FRENCH -> if (m > 0) "dans ${h}h ${m}m" else "dans ${h}h"
                AppLanguage.ENGLISH -> if (m > 0) "in ${h}h ${m}m" else "in ${h}h"
            }
        }
        highlight.daysAhead == 1 -> when (lang) {
            AppLanguage.ARABIC -> "غداً • ${highlight.entry.startTime}"
            AppLanguage.FRENCH -> "Demain • ${highlight.entry.startTime}"
            AppLanguage.ENGLISH -> "Tomorrow • ${highlight.entry.startTime}"
        }
        else -> "${dayLabelFor(highlight.entry.dayId, lang)} • ${highlight.entry.startTime}"
    }
    return "$title • $whenText"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomTimetableSection(
    entries: List<CustomTimetableEntry>,
    viewMode: Int, // 0 = Daily, 1 = Weekly
    onSaveEntry: (CustomTimetableEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onToggleReminder: (CustomTimetableEntry, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    val isArabic = lang == AppLanguage.ARABIC
    val tactile = rememberDarajaTactileController()

    // Live Algeria clock (Africa/Algiers), refreshed every 30 seconds
    var clock by remember { mutableStateOf(currentAlgeriaClock()) }
    LaunchedEffect(Unit) {
        while (true) {
            clock = currentAlgeriaClock()
            delay(30_000L)
        }
    }

    val highlight = remember(entries, clock) {
        findSessionHighlight(entries, clock)
    }

    val busyDayIds = remember(entries) {
        entries.map { it.dayId }.toSet()
    }

    val visibleDayOptions = remember(busyDayIds) {
        if (6 in busyDayIds) DAY_OPTIONS_SAT_TO_THU + 6 else DAY_OPTIONS_SAT_TO_THU
    }

    var selectedDayId by rememberSaveable { mutableIntStateOf(clock.dayOfWeek.let { if (it in DAY_OPTIONS_SAT_TO_THU || it in busyDayIds) it else 1 }) }
    var didAutoSelectNextDay by rememberSaveable { mutableStateOf(false) }

    // Auto-select the day tab containing the current/next upcoming session once on open
    LaunchedEffect(entries.isNotEmpty(), highlight?.entry?.id) {
        if (!didAutoSelectNextDay && highlight != null) {
            selectedDayId = highlight.entry.dayId
            didAutoSelectNextDay = true
        }
    }

    var editingEntry by remember { mutableStateOf<CustomTimetableEntry?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val displayed = remember(entries, viewMode, selectedDayId) {
        val sorted = entries.sortedWith(
            compareBy(
                { CustomTimetableStore.daySortOrder(it.dayId) },
                { parseSessionMinutes(it.startTime) ?: Int.MAX_VALUE },
                { it.startTime }
            )
        )
        if (viewMode == 1) sorted else sorted.filter { it.dayId == selectedDayId }
    }

    // Subtle pulsing indicator shared by active / next session badge
    val pulseTransition = rememberInfiniteTransition(label = "session_highlight_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "session_pulse_alpha"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Add Class CTA button
        Button(
            onClick = {
                tactile.tap()
                editingEntry = null
                showAddDialog = true
            },
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.green,
                contentColor = Color.White
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("add_custom_class_button")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "إضافة حصة إلى الجدول الشخصي"
                    AppLanguage.FRENCH -> "Ajouter un cours personnel"
                    AppLanguage.ENGLISH -> "Add Personal Class"
                },
                fontWeight = FontWeight.Bold
            )
        }

        // Weekday pill strip with busy-day dots and today highlight ring (Daily mode)
        if (viewMode == 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                visibleDayOptions.forEach { dId ->
                    val active = dId == selectedDayId
                    val isBusy = dId in busyDayIds
                    val isToday = dId == clock.dayOfWeek
                    val isHighlightDay = highlight?.entry?.dayId == dId

                    val pillInteraction = remember { MutableInteractionSource() }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(48.dp)
                            .darajaTactileScale(pillInteraction)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (active) palette.green
                                else if (isHighlightDay) palette.greenSoft
                                else palette.surface
                            )
                            .border(
                                BorderStroke(
                                    width = if (active || isToday) 1.5.dp else 1.dp,
                                    color = when {
                                        active -> palette.green
                                        isToday -> palette.green.copy(alpha = 0.65f)
                                        else -> palette.border
                                    }
                                ),
                                RoundedCornerShape(16.dp)
                            )
                            .clickable(
                                interactionSource = pillInteraction,
                                indication = null
                            ) {
                                tactile.tap()
                                selectedDayId = dId
                            }
                            .padding(horizontal = 16.dp)
                            .testTag("custom_timetable_day_$dId")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = dayLabelFor(dId, lang),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (active || isToday) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = when {
                                    active -> Color.White
                                    isHighlightDay -> palette.green
                                    else -> palette.muted
                                },
                                maxLines = 1
                            )
                            // Busy-day dot indicator
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            !isBusy -> Color.Transparent
                                            active -> Color.White.copy(alpha = 0.92f)
                                            isHighlightDay -> Color(0xFF10B981)
                                            else -> palette.green.copy(alpha = 0.72f)
                                        }
                                    )
                            )
                        }
                    }
                }
            }
        }

        // Quick jump chip if viewing another day while a live/upcoming class exists
        if (viewMode == 0 && highlight != null && highlight.entry.dayId != selectedDayId) {
            Surface(
                color = palette.greenSoft,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.green.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        tactile.tap()
                        selectedDayId = highlight.entry.dayId
                    }
                    .testTag("custom_timetable_jump_next")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .alpha(pulseAlpha)
                            .clip(CircleShape)
                            .background(if (highlight.isLiveNow) Color(0xFF10B981) else palette.green)
                    )
                    Text(
                        text = BidiText.auto("${formatHighlightBadge(highlight, lang)} — ${highlight.entry.moduleName}"),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.green,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (displayed.isEmpty()) {
            AuroraStateIllustration(
                title = when (lang) {
                    AppLanguage.ARABIC -> "لا توجد حصص شخصية في هذا اليوم — اضغط إضافة لإنشاء جدولك"
                    AppLanguage.FRENCH -> "Aucun cours personnel — appuyez sur Ajouter"
                    AppLanguage.ENGLISH -> "No personal classes yet — tap Add to build your schedule"
                },
                accentColor = palette.green,
                badgeBgColor = palette.greenSoft
            )
        } else {
            displayed.forEach { entry ->
                val isHighlighted = highlight?.entry?.id == entry.id
                val isLiveNow = isHighlighted && highlight?.isLiveNow == true
                val accent = if (isLiveNow) Color(0xFF10B981) else palette.green

                val targetScale = if (isHighlighted) 1.03f else 1f
                val animatedScale by animateFloatAsState(
                    targetValue = targetScale,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "card_scale_${entry.id}"
                )

                val (typeLabel, typeFg, typeBg) = when (entry.type) {
                    CustomTimetableEntry.TYPE_TP -> Triple(if (isArabic) "أعمال تطبيقية" else "TP", palette.tpFg, palette.tpBg)
                    CustomTimetableEntry.TYPE_TD -> Triple(if (isArabic) "أعمال موجهة" else "TD", palette.tdFg, palette.tdBg)
                    else -> Triple(if (isArabic) "محاضرة" else "Cours", palette.coursFg, palette.coursBg)
                }

                val cardShape = RoundedCornerShape(20.dp)
                val highlightBg = Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = if (isLiveNow) 0.16f else 0.12f),
                        palette.surface.copy(alpha = 0.96f)
                    )
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = if (isHighlighted) 4.dp else 0.dp)
                        .graphicsLayer {
                            scaleX = animatedScale
                            scaleY = animatedScale
                        }
                        .shadow(
                            elevation = if (isHighlighted) 12.dp else 2.dp,
                            shape = cardShape,
                            ambientColor = if (isHighlighted) accent.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.08f),
                            spotColor = if (isHighlighted) accent.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.08f)
                        )
                        .clip(cardShape)
                        .then(
                            if (isHighlighted) Modifier.background(highlightBg)
                            else Modifier.background(palette.surface.copy(alpha = 0.9f))
                        )
                        .border(
                            width = if (isHighlighted) 1.8.dp else 1.dp,
                            color = if (isHighlighted) accent else palette.border,
                            shape = cardShape
                        )
                        .padding(14.dp)
                        .testTag("custom_class_card_${entry.id}")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Pulsing live / next upcoming status badge
                        if (isHighlighted && highlight != null) {
                            Surface(
                                color = accent.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.42f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .alpha(pulseAlpha)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                    Text(
                                        text = formatHighlightBadge(highlight, lang),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = accent
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Time Pill (tabular LTR)
                            Surface(
                                color = if (isHighlighted) accent.copy(alpha = 0.16f) else palette.surface2,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isHighlighted) accent.copy(alpha = 0.4f) else palette.border
                                ),
                                modifier = Modifier.width(66.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = if (isHighlighted) accent else palette.muted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = BidiText.ltr(entry.startTime),
                                        style = TabularGradeTextStyle.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isHighlighted) accent else palette.ink
                                        ),
                                        maxLines = 1
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(14.dp)
                                            .height(1.5.dp)
                                            .background(if (isHighlighted) accent.copy(alpha = 0.45f) else palette.border)
                                    )
                                    Text(
                                        text = BidiText.ltr(entry.endTime),
                                        style = TabularGradeTextStyle.copy(color = palette.muted),
                                        maxLines = 1
                                    )
                                }
                            }

                            // Details column
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(color = typeBg, shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            text = typeLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = typeFg,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    if (viewMode == 1) {
                                        Text(
                                            text = dayLabelFor(entry.dayId, lang),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.muted
                                        )
                                    }
                                }

                                Text(
                                    text = BidiText.auto(entry.moduleName),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (isHighlighted) FontWeight.ExtraBold else FontWeight.Bold
                                    ),
                                    color = palette.ink,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (entry.room.isNotBlank()) {
                                        Surface(
                                            color = palette.surface2,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, palette.border)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Room,
                                                    contentDescription = null,
                                                    tint = palette.green,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = entry.room,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.ink,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    if (entry.instructor.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = palette.muted,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = entry.instructor,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.muted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                if (entry.reminderEnabled) {
                                    Text(
                                        text = if (isArabic) "تذكير قبل ${entry.reminderMinutesBefore} دقيقة"
                                        else "Reminder ${entry.reminderMinutesBefore} min before",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.green
                                    )
                                }
                            }
                        }

                        // Action row (all 48dp minimum touch targets)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    tactile.tap()
                                    onToggleReminder(entry, !entry.reminderEnabled)
                                },
                                modifier = Modifier.testTag("custom_class_reminder_toggle_${entry.id}")
                            ) {
                                Icon(
                                    imageVector = if (entry.reminderEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                    contentDescription = "Reminder",
                                    tint = if (entry.reminderEnabled) palette.green else palette.muted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    tactile.tap()
                                    editingEntry = entry
                                    showAddDialog = true
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit",
                                    tint = palette.ink,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    tactile.tap()
                                    onDeleteEntry(entry.id)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete",
                                    tint = palette.danger,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        CustomClassEditorDialog(
            initial = editingEntry,
            defaultDayId = selectedDayId,
            onDismiss = { showAddDialog = false },
            onSave = { saved ->
                onSaveEntry(saved)
                selectedDayId = saved.dayId
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun CustomClassEditorDialog(
    initial: CustomTimetableEntry?,
    defaultDayId: Int,
    onDismiss: () -> Unit,
    onSave: (CustomTimetableEntry) -> Unit
) {
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    val isArabic = lang == AppLanguage.ARABIC

    var moduleName by remember { mutableStateOf(initial?.moduleName.orEmpty()) }
    var dayId by remember { mutableIntStateOf(initial?.dayId ?: defaultDayId) }
    var startTime by remember { mutableStateOf(initial?.startTime ?: "08:30") }
    var endTime by remember { mutableStateOf(initial?.endTime ?: "10:00") }
    var type by remember { mutableStateOf(initial?.type ?: CustomTimetableEntry.TYPE_COURS) }
    var room by remember { mutableStateOf(initial?.room.orEmpty()) }
    var instructor by remember { mutableStateOf(initial?.instructor.orEmpty()) }
    var reminderEnabled by remember { mutableStateOf(initial?.reminderEnabled ?: true) }
    var reminderLead by remember { mutableIntStateOf(initial?.reminderMinutesBefore ?: 15) }

    val tfColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.green,
        unfocusedBorderColor = palette.border,
        focusedTextColor = palette.ink,
        unfocusedTextColor = palette.ink
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (initial == null) {
                    if (isArabic) "إضافة حصة جديدة" else "Add Class"
                } else {
                    if (isArabic) "تعديل الحصة" else "Edit Class"
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.ink
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = moduleName,
                    onValueChange = { moduleName = it },
                    label = { Text(if (isArabic) "اسم المادة" else "Module Name") },
                    singleLine = true,
                    colors = tfColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Day selector chips (Sat -> Thu)
                Text(
                    if (isArabic) "اليوم" else "Day",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.muted
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DAY_OPTIONS_SAT_TO_THU.forEach { d ->
                        val active = d == dayId
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) palette.green else palette.surface2)
                                .border(1.dp, if (active) palette.green else palette.border, RoundedCornerShape(12.dp))
                                .clickable { dayId = d }
                                .padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = dayLabelFor(d, lang),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (active) Color.White else palette.ink
                            )
                        }
                    }
                }

                // Type selector (محاضرة / TD / TP)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        CustomTimetableEntry.TYPE_COURS to (if (isArabic) "محاضرة" else "Cours"),
                        CustomTimetableEntry.TYPE_TD to "TD",
                        CustomTimetableEntry.TYPE_TP to "TP"
                    ).forEach { (code, label) ->
                        val active = type == code
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) palette.green else palette.surface2)
                                .border(1.dp, if (active) palette.green else palette.border, RoundedCornerShape(12.dp))
                                .clickable { type = code }
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (active) Color.White else palette.ink
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { if (it.length <= 5) startTime = it },
                        label = { Text(if (isArabic) "البداية (HH:mm)" else "Start") },
                        singleLine = true,
                        colors = tfColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { if (it.length <= 5) endTime = it },
                        label = { Text(if (isArabic) "النهاية (HH:mm)" else "End") },
                        singleLine = true,
                        colors = tfColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text(if (isArabic) "القاعة / المدرج (اختياري)" else "Room (optional)") },
                    singleLine = true,
                    colors = tfColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = instructor,
                    onValueChange = { instructor = it },
                    label = { Text(if (isArabic) "الأستاذ (اختياري)" else "Instructor (optional)") },
                    singleLine = true,
                    colors = tfColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Per-subject reminder toggle & lead time selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "تذكير قبل الحصة" else "Class Reminder",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink
                    )
                    androidx.compose.material3.Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it },
                        colors = androidx.compose.material3.SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = palette.green,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = palette.border
                        ),
                        modifier = Modifier.testTag("dialog_class_reminder_toggle")
                    )
                }
                if (reminderEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        CustomTimetableEntry.ALLOWED_LEAD_MINUTES.forEach { mins ->
                            val active = reminderLead == mins
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) palette.green else palette.surface2)
                                    .border(1.dp, if (active) palette.green else palette.border, RoundedCornerShape(12.dp))
                                    .clickable { reminderLead = mins }
                            ) {
                                Text(
                                    text = if (isArabic) "$mins د" else "${mins}m",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) Color.White else palette.ink
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = moduleName.trim()
                    if (trimmed.isNotEmpty()) {
                        onSave(
                            CustomTimetableEntry(
                                id = initial?.id ?: java.util.UUID.randomUUID().toString(),
                                dayId = dayId,
                                startTime = startTime.trim().ifBlank { "08:30" },
                                endTime = endTime.trim().ifBlank { "10:00" },
                                moduleName = trimmed,
                                type = type,
                                room = room.trim(),
                                instructor = instructor.trim(),
                                reminderEnabled = reminderEnabled,
                                reminderMinutesBefore = reminderLead
                            )
                        )
                    }
                },
                enabled = moduleName.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.green, contentColor = Color.White)
            ) {
                Text(if (isArabic) "حفظ" else "Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel", color = palette.muted)
            }
        }
    )
}
