package com.example.ai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.i18n.AppLanguage
import com.example.timetable.CustomTimetableEntry
import com.example.timetable.CustomTimetableStore
import com.example.ui.theme.LocalDarajaPalette
import java.util.Calendar

/**
 * Solid-opaque editable preview dialog for Phase D Vision & OCR Smart Schedule Builder.
 * Nothing is written to [CustomTimetableStore] or scheduled with AlarmManager until the
 * student explicitly reviews every row and taps Confirm & Save.
 */
@Composable
internal fun DarajaAiSchedulePreviewDialog(
    appLang: AppLanguage,
    entries: List<DraftScheduleEntry>,
    existingCustomCount: Int,
    isExtracting: Boolean,
    isByokVision: Boolean,
    errorNotice: String?,
    needsTextFallback: Boolean,
    initialOcrText: String,
    onEntriesChange: (List<DraftScheduleEntry>) -> Unit,
    onExtractFromText: (String) -> Unit,
    onRetryFromImage: (() -> Unit)?,
    onConfirmSave: (List<DraftScheduleEntry>, ScheduleSaveMode) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val layoutDir = if (appLang == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
    var saveMode by remember { mutableStateOf(ScheduleSaveMode.APPEND) }
    var globalLeadMinutes by remember { mutableIntStateOf(15) }
    var ocrTextDraft by remember(initialOcrText) { mutableStateOf(initialOcrText) }
    var showTextPasteBox by remember(needsTextFallback) { mutableStateOf(needsTextFallback) }

    val orderedDays = remember {
        listOf(
            Calendar.SATURDAY,
            Calendar.SUNDAY,
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY
        )
    }

    val invalidMap = remember(entries, appLang) {
        entries.associate { it.id to DarajaAiScheduleBuilder.validateDraftEntry(it, appLang) }
    }
    val hasInvalidEntry = invalidMap.values.any { it != null }
    val reviewCount = entries.count { it.needsReview }
    val remindersCount = entries.count { it.reminderEnabled }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = palette.surface.copy(alpha = 1f),
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, palette.border),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp)
                    .widthIn(max = 520.dp)
                    .heightIn(max = 720.dp)
                    .testTag("ai_schedule_preview_dialog")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.greenSoft)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = palette.green,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (appLang) {
                                    AppLanguage.ARABIC -> "مراجعة جدول التوقيت"
                                    AppLanguage.FRENCH -> "Vérifier l'emploi du temps"
                                    AppLanguage.ENGLISH -> "Review Extracted Schedule"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    isExtracting -> if (isByokVision) {
                                        when (appLang) {
                                            AppLanguage.ARABIC -> "تحليل الصورة عبر Gemini Vision..."
                                            AppLanguage.FRENCH -> "Analyse visuelle via Gemini Vision..."
                                            AppLanguage.ENGLISH -> "Analyzing image via Gemini Vision..."
                                        }
                                    } else {
                                        when (appLang) {
                                            AppLanguage.ARABIC -> "استخراج الحصص ومراجعتها قبل الحفظ..."
                                            AppLanguage.FRENCH -> "Extraction des séances avant validation..."
                                            AppLanguage.ENGLISH -> "Extracting sessions for your review..."
                                        }
                                    }
                                    entries.isNotEmpty() -> when (appLang) {
                                        AppLanguage.ARABIC -> "${entries.size} حصة • ${if (reviewCount > 0) "$reviewCount تحتاج مراجعة" else "جاهزة للحفظ"}"
                                        AppLanguage.FRENCH -> "${entries.size} séance(s) • ${if (reviewCount > 0) "$reviewCount à vérifier" else "Prêtes"}"
                                        AppLanguage.ENGLISH -> "${entries.size} session(s) • ${if (reviewCount > 0) "$reviewCount need review" else "Ready"}"
                                    }
                                    else -> when (appLang) {
                                        AppLanguage.ARABIC -> "لن يُحفظ أي شيء قبل الضغط على تأكيد"
                                        AppLanguage.FRENCH -> "Rien n'est enregistré sans votre confirmation"
                                        AppLanguage.ENGLISH -> "Nothing is saved until you confirm"
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (reviewCount > 0 && !isExtracting) Color(0xFFD97706) else palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.muted)
                        }
                    }

                    HorizontalDivider(color = palette.border)

                    // Scrollable Body
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isExtracting) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp)
                            ) {
                                CircularProgressIndicator(color = palette.green, strokeWidth = 3.dp)
                                Text(
                                    text = when (appLang) {
                                        AppLanguage.ARABIC -> "جاري قراءة الجدول واستخراج المواد والأوقات والقاعات..."
                                        AppLanguage.FRENCH -> "Lecture des modules, horaires et salles en cours..."
                                        AppLanguage.ENGLISH -> "Reading modules, times, and rooms..."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.ink
                                )
                            }
                        } else {
                            if (!errorNotice.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFFD97706).copy(alpha = 0.12f))
                                        .border(1.dp, Color(0xFFD97706).copy(alpha = 0.38f), RoundedCornerShape(14.dp))
                                        .padding(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = Color(0xFFD97706),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = errorNotice,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.ink,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // OCR / Text paste fallback box
                            if (showTextPasteBox || entries.isEmpty()) {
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
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EditNote,
                                            contentDescription = null,
                                            tint = palette.green,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = when (appLang) {
                                                AppLanguage.ARABIC -> "استخراج من نص الجدول (بديل OCR)"
                                                AppLanguage.FRENCH -> "Extraire depuis le texte (fallback OCR)"
                                                AppLanguage.ENGLISH -> "Extract from Timetable Text (OCR fallback)"
                                            },
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = palette.ink
                                        )
                                    }
                                    Text(
                                        text = when (appLang) {
                                            AppLanguage.ARABIC -> "الصق النص المستخرج من الصورة (مثلاً عبر عدسة Google أو النسخ من الصورة) وسنحوّله لنفس جدول المراجعة."
                                            AppLanguage.FRENCH -> "Collez le texte copié depuis la photo (ex. Google Lens) pour générer le même tableau modifiable."
                                            AppLanguage.ENGLISH -> "Paste text copied from your timetable image (e.g. via Google Lens) to parse it into the same editable preview."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.muted
                                    )
                                    OutlinedTextField(
                                        value = ocrTextDraft,
                                        onValueChange = { ocrTextDraft = it },
                                        placeholder = {
                                            Text(
                                                text = when (appLang) {
                                                    AppLanguage.ARABIC -> "الأحد 08:30-10:00 Analyse (Amphi A)..."
                                                    AppLanguage.FRENCH -> "Dimanche 08:30-10:00 Analyse (Amphi A)..."
                                                    AppLanguage.ENGLISH -> "Sunday 08:30-10:00 Calculus (Room A1)..."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.muted
                                            )
                                        },
                                        minLines = 3,
                                        maxLines = 6,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = palette.green,
                                            unfocusedBorderColor = palette.border,
                                            focusedTextColor = palette.ink,
                                            unfocusedTextColor = palette.ink,
                                            focusedContainerColor = palette.surface.copy(alpha = 1f),
                                            unfocusedContainerColor = palette.surface.copy(alpha = 1f)
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { onExtractFromText(ocrTextDraft.trim()) },
                                            enabled = ocrTextDraft.trim().length >= 5,
                                            colors = ButtonDefaults.buttonColors(containerColor = palette.green),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = when (appLang) {
                                                    AppLanguage.ARABIC -> "استخراج من النص"
                                                    AppLanguage.FRENCH -> "Analyser le texte"
                                                    AppLanguage.ENGLISH -> "Extract from Text"
                                                },
                                                color = Color.White,
                                                maxLines = 1
                                            )
                                        }
                                        if (onRetryFromImage != null) {
                                            OutlinedButton(
                                                onClick = onRetryFromImage,
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, palette.border)
                                            ) {
                                                Text(
                                                    text = when (appLang) {
                                                        AppLanguage.ARABIC -> "إعادة المحاولة"
                                                        AppLanguage.FRENCH -> "Réessayer"
                                                        AppLanguage.ENGLISH -> "Retry Image"
                                                    },
                                                    color = palette.ink,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (entries.isNotEmpty()) {
                                // Save mode selector (Append vs Replace)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = when (appLang) {
                                            AppLanguage.ARABIC -> "طريقة الحفظ (الحصص المخصصة الحالية: $existingCustomCount)"
                                            AppLanguage.FRENCH -> "Mode d'enregistrement ($existingCustomCount séance(s) existante(s))"
                                            AppLanguage.ENGLISH -> "Save mode ($existingCustomCount existing custom entry/entries)"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SaveModeChip(
                                            selected = saveMode == ScheduleSaveMode.APPEND,
                                            label = when (appLang) {
                                                AppLanguage.ARABIC -> "إضافة للجدول الحالي"
                                                AppLanguage.FRENCH -> "Ajouter à l'existant"
                                                AppLanguage.ENGLISH -> "Append to existing"
                                            },
                                            onClick = { saveMode = ScheduleSaveMode.APPEND },
                                            modifier = Modifier.weight(1f)
                                        )
                                        SaveModeChip(
                                            selected = saveMode == ScheduleSaveMode.REPLACE,
                                            label = when (appLang) {
                                                AppLanguage.ARABIC -> "استبدال الجدول المخصص"
                                                AppLanguage.FRENCH -> "Remplacer l'existant"
                                                AppLanguage.ENGLISH -> "Replace existing"
                                            },
                                            destructiveAccent = true,
                                            onClick = { saveMode = ScheduleSaveMode.REPLACE },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                // Bulk reminder bar
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.surface2)
                                        .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    val allEnabled = entries.all { it.reminderEnabled }
                                    Surface(
                                        color = if (allEnabled) palette.green else palette.surface.copy(alpha = 1f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, if (allEnabled) palette.green else palette.border),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                val target = !allEnabled
                                                onEntriesChange(
                                                    entries.map {
                                                        it.copy(
                                                            reminderEnabled = target,
                                                            leadMinutes = globalLeadMinutes
                                                        )
                                                    }
                                                )
                                            }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (allEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                                contentDescription = null,
                                                tint = if (allEnabled) Color.White else palette.green,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = if (allEnabled) {
                                                    when (appLang) {
                                                        AppLanguage.ARABIC -> "تعطيل الكل"
                                                        AppLanguage.FRENCH -> "Tout couper"
                                                        AppLanguage.ENGLISH -> "Disable all"
                                                    }
                                                } else {
                                                    when (appLang) {
                                                        AppLanguage.ARABIC -> "تفعيل تذكير الكل"
                                                        AppLanguage.FRENCH -> "Rappeler tout"
                                                        AppLanguage.ENGLISH -> "Remind all"
                                                    }
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (allEnabled) Color.White else palette.ink
                                            )
                                        }
                                    }

                                    CustomTimetableEntry.ALLOWED_LEAD_MINUTES.forEach { mins ->
                                        val selected = globalLeadMinutes == mins
                                        Surface(
                                            color = if (selected) palette.greenSoft else palette.surface.copy(alpha = 1f),
                                            shape = RoundedCornerShape(9.dp),
                                            border = BorderStroke(1.dp, if (selected) palette.green else palette.border),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(9.dp))
                                                .clickable {
                                                    globalLeadMinutes = mins
                                                    onEntriesChange(
                                                        entries.map {
                                                            if (it.reminderEnabled) it.copy(leadMinutes = mins) else it
                                                        }
                                                    )
                                                }
                                        ) {
                                            Text(
                                                text = when (appLang) {
                                                    AppLanguage.ARABIC -> "-${mins} د"
                                                    AppLanguage.FRENCH -> "-${mins} min"
                                                    AppLanguage.ENGLISH -> "-${mins}m"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (selected) palette.green else palette.muted,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }

                                // Entries grouped by day (Sat -> Fri Algerian university week order)
                                val grouped = entries.groupBy { it.dayOfWeek }
                                orderedDays.forEach { dayId ->
                                    val dayRows = grouped[dayId].orEmpty()
                                        .sortedBy { it.startTime }
                                    if (dayRows.isNotEmpty()) {
                                        Text(
                                            text = "${DarajaAiToolAction.dayLabel(dayId, appLang)} (${dayRows.size})",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = palette.green,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                        dayRows.forEach { row ->
                                            EditableDraftScheduleRow(
                                                entry = row,
                                                appLang = appLang,
                                                orderedDays = orderedDays,
                                                validationError = invalidMap[row.id],
                                                onChange = { updated ->
                                                    onEntriesChange(
                                                        entries.map { if (it.id == row.id) updated else it }
                                                    )
                                                },
                                                onDelete = {
                                                    onEntriesChange(entries.filterNot { it.id == row.id })
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // Manual add & optional toggle for OCR paste box
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val nextEntry = DraftScheduleEntry(
                                            moduleName = "",
                                            dayOfWeek = Calendar.SUNDAY,
                                            startTime = "08:30",
                                            endTime = "10:00",
                                            type = CustomTimetableEntry.TYPE_COURS,
                                            room = "",
                                            reminderEnabled = false,
                                            leadMinutes = globalLeadMinutes,
                                            needsReview = false
                                        )
                                        onEntriesChange(entries + nextEntry)
                                    },
                                    enabled = entries.size < DarajaAiScheduleBuilder.MAX_ENTRIES,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.green, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = when (appLang) {
                                            AppLanguage.ARABIC -> "إضافة حصة يدوياً"
                                            AppLanguage.FRENCH -> "Ajouter séance"
                                            AppLanguage.ENGLISH -> "Add Session"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink,
                                        maxLines = 1
                                    )
                                }
                                if (entries.isNotEmpty() && !showTextPasteBox) {
                                    OutlinedButton(
                                        onClick = { showTextPasteBox = true },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, palette.border)
                                    ) {
                                        Text(
                                            text = when (appLang) {
                                                AppLanguage.ARABIC -> "لصق نص"
                                                AppLanguage.FRENCH -> "Coller texte"
                                                AppLanguage.ENGLISH -> "Paste text"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.ink,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = palette.border)

                    // Footer
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.weight(0.4f)
                        ) {
                            Text(
                                text = when (appLang) {
                                    AppLanguage.ARABIC -> "إلغاء"
                                    AppLanguage.FRENCH -> "Annuler"
                                    AppLanguage.ENGLISH -> "Cancel"
                                },
                                color = palette.ink,
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = { onConfirmSave(entries, saveMode) },
                            enabled = !isExtracting && entries.isNotEmpty() && !hasInvalidEntry,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.green),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                            modifier = Modifier
                                .weight(0.6f)
                                .testTag("ai_schedule_confirm_save")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when (appLang) {
                                    AppLanguage.ARABIC -> "تأكيد وحفظ (${entries.size} | 🔔$remindersCount)"
                                    AppLanguage.FRENCH -> "Confirmer (${entries.size} | 🔔$remindersCount)"
                                    AppLanguage.ENGLISH -> "Confirm & Save (${entries.size} | 🔔$remindersCount)"
                                },
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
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

@Composable
private fun SaveModeChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destructiveAccent: Boolean = false
) {
    val palette = LocalDarajaPalette.current
    val activeColor = if (destructiveAccent) Color(0xFFD97706) else palette.green
    Surface(
        color = if (selected) activeColor.copy(alpha = 0.14f) else palette.surface2,
        shape = RoundedCornerShape(11.dp),
        border = BorderStroke(1.dp, if (selected) activeColor else palette.border),
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) activeColor else palette.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun EditableDraftScheduleRow(
    entry: DraftScheduleEntry,
    appLang: AppLanguage,
    orderedDays: List<Int>,
    validationError: String?,
    onChange: (DraftScheduleEntry) -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    var dayMenuExpanded by remember { mutableStateOf(false) }
    val warnColor = Color(0xFFD97706)
    val borderColor = when {
        validationError != null -> palette.danger
        entry.needsReview -> warnColor.copy(alpha = 0.65f)
        else -> palette.border
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface2)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(11.dp)
    ) {
        // Review or Validation Banner
        if (validationError != null) {
            Text(
                text = validationError,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.danger
            )
        } else if (entry.needsReview) {
            val note = DarajaAiScheduleBuilder.reviewReasonLabel(entry.reviewNote, appLang)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(warnColor.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = warnColor, modifier = Modifier.size(13.dp))
                Text(
                    text = if (note.isNotBlank()) note else when (appLang) {
                        AppLanguage.ARABIC -> "تحتاج مراجعة"
                        AppLanguage.FRENCH -> "À vérifier"
                        AppLanguage.ENGLISH -> "Needs review"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = warnColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Module Name + Delete
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = entry.moduleName,
                onValueChange = { onChange(entry.copy(moduleName = it)) },
                label = {
                    Text(
                        when (appLang) {
                            AppLanguage.ARABIC -> "المادة"
                            AppLanguage.FRENCH -> "Module"
                            AppLanguage.ENGLISH -> "Module"
                        },
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.green,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.ink,
                    unfocusedTextColor = palette.ink,
                    focusedContainerColor = palette.surface.copy(alpha = 1f),
                    unfocusedContainerColor = palette.surface.copy(alpha = 1f)
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.danger, modifier = Modifier.size(19.dp))
            }
        }

        // Day + Start + End
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(modifier = Modifier.weight(1.1f)) {
                Surface(
                    color = palette.surface.copy(alpha = 1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { dayMenuExpanded = true }
                ) {
                    Text(
                        text = DarajaAiToolAction.dayLabel(entry.dayOfWeek, appLang),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 12.dp)
                    )
                }
                DropdownMenu(
                    expanded = dayMenuExpanded,
                    onDismissRequest = { dayMenuExpanded = false }
                ) {
                    orderedDays.forEach { d ->
                        DropdownMenuItem(
                            text = { Text(DarajaAiToolAction.dayLabel(d, appLang)) },
                            onClick = {
                                dayMenuExpanded = false
                                onChange(entry.copy(dayOfWeek = d))
                            }
                        )
                    }
                }
            }
            OutlinedTextField(
                value = entry.startTime,
                onValueChange = { onChange(entry.copy(startTime = it.take(5))) },
                label = { Text(if (appLang == AppLanguage.ARABIC) "من" else if (appLang == AppLanguage.FRENCH) "Début" else "Start", style = MaterialTheme.typography.labelSmall) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.green,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.ink,
                    unfocusedTextColor = palette.ink,
                    focusedContainerColor = palette.surface.copy(alpha = 1f),
                    unfocusedContainerColor = palette.surface.copy(alpha = 1f)
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(0.95f)
            )
            OutlinedTextField(
                value = entry.endTime,
                onValueChange = {
                    val cleaned = entry.reviewNote.split(",")
                        .filterNot { r -> r == "end_missing" || r == "end_invalid" }
                        .joinToString(",")
                    onChange(
                        entry.copy(
                            endTime = it.take(5),
                            reviewNote = cleaned,
                            needsReview = cleaned.isNotBlank()
                        )
                    )
                },
                label = { Text(if (appLang == AppLanguage.ARABIC) "إلى" else if (appLang == AppLanguage.FRENCH) "Fin" else "End", style = MaterialTheme.typography.labelSmall) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.green,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.ink,
                    unfocusedTextColor = palette.ink,
                    focusedContainerColor = palette.surface.copy(alpha = 1f),
                    unfocusedContainerColor = palette.surface.copy(alpha = 1f)
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(0.95f)
            )
        }

        // Type pills + Room
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                CustomTimetableEntry.TYPE_COURS,
                CustomTimetableEntry.TYPE_TD,
                CustomTimetableEntry.TYPE_TP
            ).forEach { t ->
                val active = entry.type.equals(t, ignoreCase = true)
                Surface(
                    color = if (active) palette.green else palette.surface.copy(alpha = 1f),
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, if (active) palette.green else palette.border),
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onChange(entry.copy(type = t)) }
                ) {
                    Text(
                        text = t,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (active) Color.White else palette.muted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                    )
                }
            }
            OutlinedTextField(
                value = entry.room,
                onValueChange = {
                    val cleaned = entry.reviewNote.split(",")
                        .filterNot { r -> r == "room_missing" }
                        .joinToString(",")
                    onChange(
                        entry.copy(
                            room = it.take(40),
                            reviewNote = if (it.isNotBlank()) cleaned else entry.reviewNote,
                            needsReview = if (it.isNotBlank()) cleaned.isNotBlank() else entry.needsReview
                        )
                    )
                },
                placeholder = {
                    Text(
                        when (appLang) {
                            AppLanguage.ARABIC -> "القاعة / المدرج"
                            AppLanguage.FRENCH -> "Salle / Amphi"
                            AppLanguage.ENGLISH -> "Room / Hall"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.muted
                    )
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.green,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.ink,
                    unfocusedTextColor = palette.ink,
                    focusedContainerColor = palette.surface.copy(alpha = 1f),
                    unfocusedContainerColor = palette.surface.copy(alpha = 1f)
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            )
        }

        // Per-row reminder toggle + lead time chips
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Switch(
                checked = entry.reminderEnabled,
                onCheckedChange = { onChange(entry.copy(reminderEnabled = it)) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = palette.green
                )
            )
            Text(
                text = when (appLang) {
                    AppLanguage.ARABIC -> "تذكير"
                    AppLanguage.FRENCH -> "Rappel"
                    AppLanguage.ENGLISH -> "Reminder"
                },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (entry.reminderEnabled) palette.green else palette.muted
            )
            Spacer(Modifier.weight(1f))
            if (entry.reminderEnabled) {
                CustomTimetableEntry.ALLOWED_LEAD_MINUTES.forEach { mins ->
                    val active = entry.leadMinutes == mins
                    Surface(
                        color = if (active) palette.greenSoft else palette.surface.copy(alpha = 1f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (active) palette.green else palette.border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onChange(entry.copy(leadMinutes = mins)) }
                    ) {
                        Text(
                            text = "${mins}m",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (active) palette.green else palette.muted,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
