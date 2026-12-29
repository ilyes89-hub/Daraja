package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.timetable.CustomTimetableEntry
import com.example.timetable.CustomTimetableStore
import com.example.timetable.DarajaTimetableShareCodec
import com.example.timetable.TimetableDecodeResult
import com.example.ui.theme.LocalDarajaPalette

@Composable
fun DarajaTimetableShareDialog(
    lang: AppLanguage,
    entries: List<CustomTimetableEntry>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalDarajaPalette.current
    val tactile = rememberDarajaTactileController()

    val code = remember(entries) { DarajaTimetableShareCodec.encode(entries) }
    val deepLink = remember(code) {
        code?.let {
            "${DarajaTimetableShareCodec.DEEP_LINK_SCHEME}://${DarajaTimetableShareCodec.DEEP_LINK_HOST}?${DarajaTimetableShareCodec.DEEP_LINK_QUERY_KEY}=$it"
        }
    }

    fun copyToClipboard(label: String, value: String, toastMsg: String) {
        runCatching {
            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cb?.setPrimaryClip(ClipData.newPlainText(label, value))
            Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = palette.surface.copy(alpha = if (palette.isDark) 0.96f else 0.99f),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 440.dp)
                .testTag("timetable_share_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.greenSoft)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = palette.green, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "مشاركة الجدول الأسبوعي"
                                AppLanguage.FRENCH -> "Partager l'emploi du temps"
                                AppLanguage.ENGLISH -> "Share Weekly Timetable"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "${entries.size} حصة جاهزة للاستيراد بنقرة واحدة"
                                AppLanguage.FRENCH -> "${entries.size} séances prêtes à partager"
                                AppLanguage.ENGLISH -> "${entries.size} classes ready for one-tap cloning"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                    }
                }

                if (code == null || deepLink == null) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "لا توجد حصص لمشاركتها حالياً."
                            AppLanguage.FRENCH -> "Aucune séance à partager pour le moment."
                            AppLanguage.ENGLISH -> "No classes available to share right now."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surface2,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = BidiText.ltr(deepLink),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    Button(
                        onClick = {
                            tactile.tap()
                            DarajaTimetableShareCodec.shareViaSheet(context, lang, entries)
                        },
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.green,
                            contentColor = if (palette.isDark) Color(0xFF061610) else Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("timetable_share_sheet_btn")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "مشاركة عبر التطبيقات"
                                AppLanguage.FRENCH -> "Partager via une appli"
                                AppLanguage.ENGLISH -> "Share via Apps"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                tactile.tap()
                                copyToClipboard(
                                    "Daraja Timetable Link",
                                    deepLink,
                                    when (lang) {
                                        AppLanguage.ARABIC -> "تم نسخ الرابط!"
                                        AppLanguage.FRENCH -> "Lien copié !"
                                        AppLanguage.ENGLISH -> "Link copied!"
                                    }
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = null, tint = palette.green, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "نسخ الرابط"
                                    AppLanguage.FRENCH -> "Copier lien"
                                    AppLanguage.ENGLISH -> "Copy Link"
                                },
                                color = palette.green,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                tactile.tap()
                                copyToClipboard(
                                    "Daraja Timetable Code",
                                    code,
                                    when (lang) {
                                        AppLanguage.ARABIC -> "تم نسخ الكود!"
                                        AppLanguage.FRENCH -> "Code copié !"
                                        AppLanguage.ENGLISH -> "Code copied!"
                                    }
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.green, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "نسخ الكود"
                                    AppLanguage.FRENCH -> "Copier code"
                                    AppLanguage.ENGLISH -> "Copy Code"
                                },
                                color = palette.green,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "إغلاق"
                                AppLanguage.FRENCH -> "Fermer"
                                AppLanguage.ENGLISH -> "Close"
                            },
                            color = palette.muted,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DarajaTimetableImportDialog(
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onDecoded: (List<CustomTimetableEntry>) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalDarajaPalette.current
    val tactile = rememberDarajaTactileController()

    var rawInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = palette.surface.copy(alpha = if (palette.isDark) 0.96f else 0.99f),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 440.dp)
                .testTag("timetable_import_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.greenSoft)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = palette.green, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "استيراد جدول"
                                AppLanguage.FRENCH -> "Importer un emploi du temps"
                                AppLanguage.ENGLISH -> "Import Timetable"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "الصق رابط daraja:// أو الكود المنسوخ"
                                AppLanguage.FRENCH -> "Collez le lien daraja:// ou le code"
                                AppLanguage.ENGLISH -> "Paste a daraja:// link or share code"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                    }
                }

                OutlinedTextField(
                    value = rawInput,
                    onValueChange = {
                        rawInput = it
                        errorMsg = null
                    },
                    label = {
                        Text(
                            when (lang) {
                                AppLanguage.ARABIC -> "الرابط أو الكود"
                                AppLanguage.FRENCH -> "Lien ou code"
                                AppLanguage.ENGLISH -> "Link or code"
                            }
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    isError = errorMsg != null,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.green,
                        unfocusedBorderColor = palette.border,
                        errorBorderColor = palette.danger,
                        focusedContainerColor = palette.surface2,
                        unfocusedContainerColor = palette.surface2,
                        focusedTextColor = palette.ink,
                        unfocusedTextColor = palette.ink
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("timetable_import_input")
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.danger
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            tactile.tap()
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val pasted = cb?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                            if (pasted.isNotBlank()) {
                                rawInput = pasted
                                errorMsg = null
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.height(46.dp)
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = palette.green, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "لصق"
                                AppLanguage.FRENCH -> "Coller"
                                AppLanguage.ENGLISH -> "Paste"
                            },
                            color = palette.green,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = {
                            tactile.tap()
                            when (val res = DarajaTimetableShareCodec.decode(rawInput)) {
                                is TimetableDecodeResult.Success -> onDecoded(res.entries)
                                is TimetableDecodeResult.Failure -> {
                                    errorMsg = when (lang) {
                                        AppLanguage.ARABIC -> "الرابط أو الكود غير صالح — تأكد من نسخه كاملاً."
                                        AppLanguage.FRENCH -> "Lien ou code invalide — vérifiez la copie."
                                        AppLanguage.ENGLISH -> "Invalid link or code — please check and try again."
                                    }
                                }
                            }
                        },
                        enabled = rawInput.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.green,
                            contentColor = if (palette.isDark) Color(0xFF061610) else Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("timetable_import_preview_btn")
                    ) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "معاينة الجدول"
                                AppLanguage.FRENCH -> "Aperçu"
                                AppLanguage.ENGLISH -> "Preview"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "إلغاء"
                                AppLanguage.FRENCH -> "Annuler"
                                AppLanguage.ENGLISH -> "Cancel"
                            },
                            color = palette.muted,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DarajaTimetablePreviewDialog(
    lang: AppLanguage,
    entries: List<CustomTimetableEntry>,
    onConfirmImport: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val tactile = rememberDarajaTactileController()
    val coveredDays = remember(entries) {
        entries.map { it.dayId }
            .distinct()
            .sortedBy { CustomTimetableStore.daySortOrder(it) }
    }
    val sampleEntries = remember(entries) { entries.take(8) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = palette.surface.copy(alpha = if (palette.isDark) 0.96f else 0.99f),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 460.dp)
                .heightIn(max = 640.dp)
                .testTag("timetable_preview_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.greenSoft)
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = palette.green, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "تأكيد استيراد الجدول"
                                AppLanguage.FRENCH -> "Confirmer l'importation"
                                AppLanguage.ENGLISH -> "Confirm Timetable Import"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "${entries.size} حصة • ${coveredDays.size} أيام"
                                AppLanguage.FRENCH -> "${entries.size} séances • ${coveredDays.size} jours"
                                AppLanguage.ENGLISH -> "${entries.size} classes • ${coveredDays.size} days"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.green
                        )
                    }
                }

                // Covered Days Chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    coveredDays.forEach { dId ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.greenSoft)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = dayLabelFor(dId, lang),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.green
                            )
                        }
                    }
                }

                // Scrollable Sample List
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sampleEntries.forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surface2,
                            border = BorderStroke(0.8.dp, palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = entry.moduleName,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val meta = buildList {
                                        add(dayLabelFor(entry.dayId, lang))
                                        add(BidiText.ltr("${entry.startTime}–${entry.endTime}"))
                                        add(entry.type)
                                        if (entry.room.isNotBlank()) add(entry.room)
                                    }.joinToString(" • ")
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (entries.size > sampleEntries.size) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "... و ${entries.size - sampleEntries.size} حصة أخرى"
                                AppLanguage.FRENCH -> "... et ${entries.size - sampleEntries.size} autres séances"
                                AppLanguage.ENGLISH -> "... and ${entries.size - sampleEntries.size} more classes"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }

                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "سيتم استبدال جدولك الشخصي وتفعيله تلقائياً (وتحديث ويدجت الحصة القادمة)."
                        AppLanguage.FRENCH -> "Remplacera votre emploi du temps personnel et mettra à jour le widget."
                        AppLanguage.ENGLISH -> "Replaces your personal timetable, enables it, and updates the Next Class widget."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            tactile.tap()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("timetable_preview_cancel_btn")
                    ) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "إلغاء"
                                AppLanguage.FRENCH -> "Annuler"
                                AppLanguage.ENGLISH -> "Cancel"
                            },
                            color = palette.ink,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = {
                            tactile.tap()
                            onConfirmImport()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.green,
                            contentColor = if (palette.isDark) Color(0xFF061610) else Color.White
                        ),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("timetable_preview_confirm_btn")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "استيراد وحفظ"
                                AppLanguage.FRENCH -> "Importer"
                                AppLanguage.ENGLISH -> "Import & Save"
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
