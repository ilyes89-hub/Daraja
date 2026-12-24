package com.example.ui.components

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Room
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.timetable.CustomTimetableEntry
import com.example.timetable.CustomTimetableStore
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.TabularGradeTextStyle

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

    var selectedDayId by remember { mutableIntStateOf(1) } // Default Sunday
    var editingEntry by remember { mutableStateOf<CustomTimetableEntry?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val displayed = remember(entries, viewMode, selectedDayId) {
        val sorted = entries.sortedWith(compareBy({ CustomTimetableStore.daySortOrder(it.dayId) }, { it.startTime }))
        if (viewMode == 1) sorted else sorted.filter { it.dayId == selectedDayId }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Add Class CTA button
        Button(
            onClick = {
                editingEntry = null
                showAddDialog = true
            },
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.green,
                contentColor = Color.White
            ),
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

        // Day selector strip (Sat - Thu) in Daily mode
        if (viewMode == 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DAY_OPTIONS_SAT_TO_THU.forEach { dId ->
                    val active = dId == selectedDayId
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
                            .clickable { selectedDayId = dId }
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = dayLabelFor(dId, lang),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (active) Color.White else palette.muted,
                            maxLines = 1
                        )
                    }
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
                val (typeLabel, typeFg, typeBg) = when (entry.type) {
                    CustomTimetableEntry.TYPE_TP -> Triple(if (isArabic) "أعمال تطبيقية" else "TP", palette.tpFg, palette.tpBg)
                    CustomTimetableEntry.TYPE_TD -> Triple(if (isArabic) "أعمال موجهة" else "TD", palette.tdFg, palette.tdBg)
                    else -> Triple(if (isArabic) "محاضرة" else "Cours", palette.coursFg, palette.coursBg)
                }

                GlassCard(
                    cornerRadius = 18.dp,
                    contentPadding = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_class_card_${entry.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Time column (LTR)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.width(52.dp)
                        ) {
                            Text(
                                text = BidiText.ltr(entry.startTime),
                                style = TabularGradeTextStyle.copy(fontWeight = FontWeight.Bold, color = palette.ink),
                                maxLines = 1
                            )
                            Box(modifier = Modifier.width(2.dp).height(10.dp).background(palette.border))
                            Text(
                                text = BidiText.ltr(entry.endTime),
                                style = TabularGradeTextStyle.copy(color = palette.muted),
                                maxLines = 1
                            )
                        }

                        // Details column
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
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
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (entry.room.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Icon(Icons.Rounded.Room, contentDescription = null, tint = palette.muted, modifier = Modifier.size(14.dp))
                                        Text(entry.room, style = MaterialTheme.typography.labelSmall, color = palette.muted)
                                    }
                                }
                                if (entry.instructor.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Icon(Icons.Rounded.Person, contentDescription = null, tint = palette.muted, modifier = Modifier.size(14.dp))
                                        Text(entry.instructor, style = MaterialTheme.typography.labelSmall, color = palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            if (entry.reminderEnabled) {
                                Text(
                                    text = if (isArabic) "تذكير قبل ${entry.reminderMinutesBefore} دقيقة" else "Reminder ${entry.reminderMinutesBefore} min before",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.green
                                )
                            }
                        }

                        // Action icons (48dp touch targets)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = { onToggleReminder(entry, !entry.reminderEnabled) },
                                modifier = Modifier.testTag("custom_class_reminder_toggle_${entry.id}")
                            ) {
                                Icon(
                                    imageVector = if (entry.reminderEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                    contentDescription = "Reminder",
                                    tint = if (entry.reminderEnabled) palette.green else palette.muted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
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
                                    onClick = { onDeleteEntry(entry.id) }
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
                Text(if (isArabic) "اليوم" else "Day", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.muted)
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
                            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (active) Color.White else palette.ink)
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
