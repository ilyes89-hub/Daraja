package com.example.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.i18n.AppLanguage
import com.example.ui.theme.LocalDarajaPalette
import java.util.Locale

@Composable
internal fun DarajaAiDocsManagerDialog(
    documents: List<DarajaAiDocument>,
    activeDocId: String?,
    appLang: AppLanguage,
    isImporting: Boolean,
    onDismiss: () -> Unit,
    onPickFile: () -> Unit,
    onPickImage: () -> Unit,
    onOpenPasteText: () -> Unit,
    onSelectDoc: (DarajaAiDocument) -> Unit,
    onPreviewDoc: (DarajaAiDocument, Int) -> Unit,
    onDeleteDoc: (DarajaAiDocument) -> Unit
) {
    val palette = LocalDarajaPalette.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.surface.copy(alpha = 1f),
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, palette.border),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 480.dp)
                .testTag("ai_docs_manager_dialog")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "المستندات والصور"
                                AppLanguage.FRENCH -> "Documents et images"
                                AppLanguage.ENGLISH -> "Documents & Images"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink
                        )
                        Text(
                            text = "${documents.size} / ${DarajaAiStore.MAX_SAVED_DOCS} • PDF / TXT / IMG",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.muted)
                    }
                }

                // Import Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPickFile,
                        enabled = !isImporting,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.green,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_import_file_button")
                    ) {
                        if (isImporting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(17.dp))
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "PDF / TXT"
                                AppLanguage.FRENCH -> "PDF / TXT"
                                AppLanguage.ENGLISH -> "PDF / TXT"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onPickImage,
                        enabled = !isImporting,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.green.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_import_image_button")
                    ) {
                        Icon(
                            Icons.Rounded.Image,
                            contentDescription = null,
                            tint = palette.green,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "صورة"
                                AppLanguage.FRENCH -> "Image"
                                AppLanguage.ENGLISH -> "Image"
                            },
                            color = palette.green,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenPasteText,
                        enabled = !isImporting,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.border),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_paste_text_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.NoteAdd,
                            contentDescription = null,
                            tint = palette.ink,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "لصق نص"
                                AppLanguage.FRENCH -> "Coller"
                                AppLanguage.ENGLISH -> "Paste"
                            },
                            color = palette.ink,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                }

                HorizontalDivider(color = palette.border)

                if (documents.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            tint = palette.muted.copy(alpha = 0.6f),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "لا توجد مستندات بعد. استورد ملف PDF أو TXT أو الصق نص الدرس لطرح الأسئلة مع مراجع الصفحات."
                                AppLanguage.FRENCH -> "Aucun document enregistré. Importez un PDF/TXT ou collez un cours pour obtenir des réponses citées."
                                AppLanguage.ENGLISH -> "No saved documents yet. Import a PDF/TXT or paste lecture text to get page-cited answers."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 310.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        documents.forEach { doc ->
                            val isActive = doc.id == activeDocId
                            val sizeLabel = formatBytesCompact(doc.fileSizeBytes)
                            val pagesLabel = when (appLang) {
                                AppLanguage.ARABIC -> "${doc.pageCount} ص"
                                AppLanguage.FRENCH -> "${doc.pageCount} p."
                                AppLanguage.ENGLISH -> "${doc.pageCount} p."
                            }
                            Surface(
                                color = if (isActive) palette.greenSoft else palette.surface2,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isActive) palette.green.copy(alpha = 0.55f) else palette.border
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectDoc(doc) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (doc.isScannedOrUnreadable) {
                                                    palette.dangerSoft
                                                } else if (isActive) {
                                                    palette.green.copy(alpha = 0.16f)
                                                } else {
                                                    palette.surface
                                                }
                                            )
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                doc.isScannedOrUnreadable -> Icons.Rounded.WarningAmber
                                                doc.type == DarajaAiDocType.PDF -> Icons.Rounded.PictureAsPdf
                                                else -> Icons.Rounded.Description
                                            },
                                            contentDescription = null,
                                            tint = when {
                                                doc.isScannedOrUnreadable -> palette.danger
                                                isActive -> palette.green
                                                else -> palette.ink.copy(alpha = 0.78f)
                                            },
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = doc.title,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold
                                                ),
                                                color = if (isActive) palette.green else palette.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (isActive) {
                                                Icon(
                                                    Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = palette.green,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = buildString {
                                                append(pagesLabel)
                                                if (sizeLabel.isNotEmpty()) append(" • ").append(sizeLabel)
                                                if (doc.isScannedOrUnreadable) {
                                                    append(" • ")
                                                    append(
                                                        when (appLang) {
                                                            AppLanguage.ARABIC -> "ممسوح ضوئياً"
                                                            AppLanguage.FRENCH -> "Scanné"
                                                            AppLanguage.ENGLISH -> "Scanned"
                                                        }
                                                    )
                                                } else if (doc.isPageCountTruncated) {
                                                    append(" • ")
                                                    append(
                                                        when (appLang) {
                                                            AppLanguage.ARABIC -> "أول ${DarajaAiStore.MAX_PDF_PAGES} ص"
                                                            AppLanguage.FRENCH -> "${DarajaAiStore.MAX_PDF_PAGES} 1ères p."
                                                            AppLanguage.ENGLISH -> "First ${DarajaAiStore.MAX_PDF_PAGES} p."
                                                        }
                                                    )
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (doc.isScannedOrUnreadable) palette.danger else palette.muted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    IconButton(
                                        onClick = { onPreviewDoc(doc, 1) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Visibility,
                                            contentDescription = null,
                                            tint = palette.ink.copy(alpha = 0.72f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = { onDeleteDoc(doc) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            tint = palette.danger,
                                            modifier = Modifier.size(18.dp)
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
internal fun DarajaAiPasteTextDialog(
    appLang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (title: String, rawText: String) -> Unit
) {
    val palette = LocalDarajaPalette.current
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.surface.copy(alpha = 1f),
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, palette.border),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 480.dp)
                .testTag("ai_paste_text_dialog")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (appLang) {
                            AppLanguage.ARABIC -> "لصق نص درس"
                            AppLanguage.FRENCH -> "Coller un texte de cours"
                            AppLanguage.ENGLISH -> "Paste Lecture Text"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.muted)
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "عنوان الدرس (مثال: الفصل 2 — الاشتقاق)"
                                AppLanguage.FRENCH -> "Titre (ex : Chapitre 2 — Dérivabilité)"
                                AppLanguage.ENGLISH -> "Title (e.g., Chapter 2 — Derivatives)"
                            },
                            color = palette.muted
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.green,
                        unfocusedBorderColor = palette.border,
                        focusedContainerColor = palette.surface2,
                        unfocusedContainerColor = palette.surface2,
                        focusedTextColor = palette.ink,
                        unfocusedTextColor = palette.ink
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    minLines = 6,
                    maxLines = 10,
                    placeholder = {
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "الصق هنا محتوى الدرس أو الملاحظات ليتم تقسيمها إلى صفحات..."
                                AppLanguage.FRENCH -> "Collez ici votre cours ou notes (découpés en sections [Page X])..."
                                AppLanguage.ENGLISH -> "Paste lecture text or notes here (split cleanly into [Page X] sections)..."
                            },
                            color = palette.muted
                        )
                    },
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
                        .heightIn(min = 140.dp, max = 260.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "إلغاء"
                                AppLanguage.FRENCH -> "Annuler"
                                AppLanguage.ENGLISH -> "Cancel"
                            },
                            color = palette.muted
                        )
                    }
                    Button(
                        onClick = {
                            if (body.isNotBlank()) onSave(title, body)
                        },
                        enabled = body.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.green,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "حفظ وإرفاق"
                                AppLanguage.FRENCH -> "Enregistrer"
                                AppLanguage.ENGLISH -> "Save & Attach"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DarajaAiPagePreviewDialog(
    doc: DarajaAiDocument,
    initialPage: Int,
    appLang: AppLanguage,
    fallbackLanguage: DarajaAiLanguage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalDarajaPalette.current
    val hasPdfFile = remember(doc.id, doc.fileName) {
        doc.type == DarajaAiDocType.PDF && DarajaAiStore.resolveDocumentFile(context, doc) != null
    }

    var currentPage by remember(doc.id, initialPage) {
        mutableIntStateOf(initialPage.coerceIn(1, doc.pageCount.coerceAtLeast(1)))
    }
    var showImageMode by remember(doc.id, hasPdfFile, doc.isScannedOrUnreadable) {
        mutableStateOf(hasPdfFile)
    }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember { mutableStateOf(false) }

    val pageText = remember(doc.id, currentPage) {
        doc.pages.firstOrNull { it.pageNumber == currentPage }?.text.orEmpty()
    }

    LaunchedEffect(doc.id, currentPage, showImageMode, hasPdfFile) {
        if (!showImageMode || !hasPdfFile) return@LaunchedEffect
        isRendering = true
        val previous = renderedBitmap
        renderedBitmap = null
        previous?.takeIf { !it.isRecycled }?.recycle()

        val file = DarajaAiStore.resolveDocumentFile(context, doc)
        renderedBitmap = if (file != null) {
            DarajaAiDocumentProcessor.renderPdfPageBitmap(file, currentPage, maxWidthPx = 1080)
        } else null
        isRendering = false
    }

    DisposableEffect(Unit) {
        onDispose {
            renderedBitmap?.takeIf { !it.isRecycled }?.recycle()
            renderedBitmap = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.surface.copy(alpha = 1f),
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, palette.border),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .padding(horizontal = 16.dp)
                .widthIn(max = 560.dp)
                .testTag("ai_page_preview_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = doc.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "الصفحة $currentPage من ${doc.pageCount}"
                                AppLanguage.FRENCH -> "Page $currentPage sur ${doc.pageCount}"
                                AppLanguage.ENGLISH -> "Page $currentPage of ${doc.pageCount}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.green
                        )
                    }

                    if (!showImageMode && pageText.isNotBlank()) {
                        IconButton(
                            onClick = { copyDocPageText(context, pageText, appLang) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = palette.ink,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.muted)
                    }
                }

                // View Mode Toggle (only if PDF copy exists)
                if (hasPdfFile) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = if (showImageMode) palette.green else palette.surface2,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (showImageMode) palette.green else palette.border),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showImageMode = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Image,
                                    contentDescription = null,
                                    tint = if (showImageMode) Color.White else palette.ink,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when (appLang) {
                                        AppLanguage.ARABIC -> "صورة الصفحة"
                                        AppLanguage.FRENCH -> "Image PDF"
                                        AppLanguage.ENGLISH -> "Page Image"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (showImageMode) Color.White else palette.ink
                                )
                            }
                        }

                        Surface(
                            color = if (!showImageMode) palette.green else palette.surface2,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (!showImageMode) palette.green else palette.border),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showImageMode = false }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = if (!showImageMode) Color.White else palette.ink,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when (appLang) {
                                        AppLanguage.ARABIC -> "النص المستخرج"
                                        AppLanguage.FRENCH -> "Texte extrait"
                                        AppLanguage.ENGLISH -> "Extracted Text"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (!showImageMode) Color.White else palette.ink
                                )
                            }
                        }
                    }
                }

                // Preview Content Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.surface2)
                        .border(1.dp, palette.border, RoundedCornerShape(18.dp))
                ) {
                    if (showImageMode && hasPdfFile) {
                        when {
                            isRendering -> {
                                CircularProgressIndicator(
                                    color = palette.green,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                            renderedBitmap != null && !renderedBitmap!!.isRecycled -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState())
                                        .padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Image(
                                        bitmap = renderedBitmap!!.asImageBitmap(),
                                        contentDescription = "Page $currentPage",
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                            }
                            else -> {
                                Text(
                                    text = when (appLang) {
                                        AppLanguage.ARABIC -> "تعذر عرض صورة هذه الصفحة."
                                        AppLanguage.FRENCH -> "Impossible d'afficher l'image de cette page."
                                        AppLanguage.ENGLISH -> "Unable to render this page image."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.muted,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(16.dp)
                                )
                            }
                        }
                    } else {
                        if (pageText.isBlank()) {
                            Text(
                                text = when (appLang) {
                                    AppLanguage.ARABIC -> if (currentPage > DarajaAiStore.MAX_PDF_PAGES) {
                                        "هذه الصفحة تتجاوز حد الاستخراج (${DarajaAiStore.MAX_PDF_PAGES} صفحة)، لكن يمكنك مشاهدتها كصورة."
                                    } else {
                                        "لا يوجد نص قابل للاستخراج في هذه الصفحة."
                                    }
                                    AppLanguage.FRENCH -> if (currentPage > DarajaAiStore.MAX_PDF_PAGES) {
                                        "Cette page dépasse la limite d'extraction (${DarajaAiStore.MAX_PDF_PAGES} pages), mais reste visible en image."
                                    } else {
                                        "Aucun texte extractible sur cette page."
                                    }
                                    AppLanguage.ENGLISH -> if (currentPage > DarajaAiStore.MAX_PDF_PAGES) {
                                        "This page is beyond the ${DarajaAiStore.MAX_PDF_PAGES}-page text extraction cap, but can be viewed as an image."
                                    } else {
                                        "No extractable text found on this page."
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(20.dp)
                            )
                        } else {
                            val isRtl = remember(pageText, fallbackLanguage) {
                                isRtlText(pageText, fallbackLanguage)
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides layoutDirectionFor(isRtl)) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState())
                                        .padding(14.dp)
                                ) {
                                    Text(
                                        text = pageText,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            textDirection = textDirectionFor(isRtl),
                                            textAlign = TextAlign.Start,
                                            lineHeight = MaterialTheme.typography.bodyMedium.lineHeight
                                        ),
                                        color = palette.ink
                                    )
                                }
                            }
                        }
                    }
                }

                // Pagination Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { if (currentPage > 1) currentPage-- },
                        enabled = currentPage > 1,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.border),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "السابقة"
                                AppLanguage.FRENCH -> "Préc."
                                AppLanguage.ENGLISH -> "Prev"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Text(
                        text = "$currentPage / ${doc.pageCount}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink
                    )

                    OutlinedButton(
                        onClick = { if (currentPage < doc.pageCount) currentPage++ },
                        enabled = currentPage < doc.pageCount,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.border),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "التالية"
                                AppLanguage.FRENCH -> "Suiv."
                                AppLanguage.ENGLISH -> "Next"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatBytesCompact(bytes: Long): String {
    if (bytes <= 0L) return ""
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
        else -> String.format(Locale.US, "%.1f MB", bytes.toFloat() / (1024f * 1024f))
    }
}

private fun copyDocPageText(context: Context, text: String, appLang: AppLanguage) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Daraja AI Page", text))
    val msg = when (appLang) {
        AppLanguage.ARABIC -> "تم نسخ نص الصفحة"
        AppLanguage.FRENCH -> "Texte de la page copié"
        AppLanguage.ENGLISH -> "Page text copied"
    }
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
}
