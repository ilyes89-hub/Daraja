package com.example.wallet

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.i18n.AppLanguage
import com.example.ui.components.Daraja3DPngIcon
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Composable
internal fun WalletMetadataDialog(
    initialTitle: String,
    initialCategory: WalletDocumentCategory,
    initialYear: String,
    initialNotes: String,
    initialPinned: Boolean,
    initialExpiryIso: String,
    isEditing: Boolean,
    isSaving: Boolean,
    fileSummary: String?,
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        category: WalletDocumentCategory,
        academicYear: String,
        notes: String,
        isPinned: Boolean,
        expiryDateIso: String
    ) -> Unit
) {
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current

    var title by remember { mutableStateOf(initialTitle) }
    var category by remember { mutableStateOf(initialCategory) }
    var academicYear by remember { mutableStateOf(initialYear) }
    var notes by remember { mutableStateOf(initialNotes) }
    var isPinned by remember { mutableStateOf(initialPinned) }
    var expiryIso by remember { mutableStateOf(initialExpiryIso) }

    val dialogTitle = when (lang) {
        AppLanguage.ARABIC -> if (isEditing) "تعديل بيانات الوثيقة" else "إضافة وثيقة إلى الخزنة"
        AppLanguage.FRENCH -> if (isEditing) "Modifier le document" else "Ajouter au coffre"
        AppLanguage.ENGLISH -> if (isEditing) "Edit document details" else "Add to Wallet"
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.green,
        unfocusedBorderColor = palette.muted.copy(alpha = 0.28f),
        focusedTextColor = palette.ink,
        unfocusedTextColor = palette.ink,
        focusedLabelColor = palette.green,
        unfocusedLabelColor = palette.muted,
        cursorColor = palette.green
    )

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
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
                .widthIn(max = 520.dp)
                .heightIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = dialogTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isSaving,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = palette.muted
                        )
                    }
                }

                if (!fileSummary.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.greenSoft)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = palette.green,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = fileSummary,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.green,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(StudentWalletLimits.MAX_TITLE_LENGTH) },
                    label = {
                        Text(
                            when (lang) {
                                AppLanguage.ARABIC -> "اسم الوثيقة"
                                AppLanguage.FRENCH -> "Titre du document"
                                AppLanguage.ENGLISH -> "Document title"
                            }
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "التصنيف"
                        AppLanguage.FRENCH -> "Catégorie"
                        AppLanguage.ENGLISH -> "Category"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.muted
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WalletDocumentCategory.entries.forEach { item ->
                        val selected = item == category
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) palette.greenSoft else palette.bgBase)
                                .border(
                                    BorderStroke(
                                        1.dp,
                                        if (selected) palette.green else palette.muted.copy(alpha = 0.22f)
                                    ),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { category = item }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Daraja3DPngIcon(resId = item.iconResId, size = 20.dp)
                            Text(
                                text = item.label(lang),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) palette.green else palette.ink,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = academicYear,
                        onValueChange = { academicYear = it.take(StudentWalletLimits.MAX_YEAR_LENGTH) },
                        label = {
                            Text(
                                when (lang) {
                                    AppLanguage.ARABIC -> "السنة الجامعية"
                                    AppLanguage.FRENCH -> "Année"
                                    AppLanguage.ENGLISH -> "Year"
                                }
                            )
                        },
                        placeholder = { Text("2026-2027") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = textFieldColors,
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = expiryIso,
                        onValueChange = { expiryIso = it.take(10) },
                        label = {
                            Text(
                                when (lang) {
                                    AppLanguage.ARABIC -> "انتهاء الصلاحية"
                                    AppLanguage.FRENCH -> "Expiration"
                                    AppLanguage.ENGLISH -> "Expiry"
                                }
                            )
                        },
                        placeholder = { Text("YYYY-MM-DD") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = textFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(StudentWalletLimits.MAX_NOTE_LENGTH) },
                    label = {
                        Text(
                            when (lang) {
                                AppLanguage.ARABIC -> "ملاحظة قصيرة (اختياري)"
                                AppLanguage.FRENCH -> "Note (optionnel)"
                                AppLanguage.ENGLISH -> "Short note (optional)"
                            }
                        )
                    },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.bgBase)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = palette.green,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "تثبيت للوصول السريع"
                                AppLanguage.FRENCH -> "Épingler en accès rapide"
                                AppLanguage.ENGLISH -> "Pin for quick access"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.ink
                        )
                    }
                    Switch(
                        checked = isPinned,
                        onCheckedChange = { isPinned = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = palette.green
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.muted.copy(alpha = 0.30f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "إلغاء"
                                AppLanguage.FRENCH -> "Annuler"
                                AppLanguage.ENGLISH -> "Cancel"
                            },
                            color = palette.ink
                        )
                    }

                    Button(
                        onClick = {
                            onConfirm(
                                title.trim().ifEmpty { category.label(lang) },
                                category,
                                academicYear.trim(),
                                notes.trim(),
                                isPinned,
                                expiryIso.trim()
                            )
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.green,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.weight(1.3f)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> if (isEditing) "حفظ التعديلات" else "تشفير وحفظ"
                                    AppLanguage.FRENCH -> if (isEditing) "Enregistrer" else "Chiffrer & sauver"
                                    AppLanguage.ENGLISH -> if (isEditing) "Save changes" else "Encrypt & save"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun WalletDeleteConfirmDialog(
    doc: WalletDocument,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.surface.copy(alpha = 1f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, palette.border),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(palette.dangerSoft)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = palette.danger,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "حذف الوثيقة نهائياً؟"
                        AppLanguage.FRENCH -> "Supprimer ce document ?"
                        AppLanguage.ENGLISH -> "Delete document permanently?"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink
                )

                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "سيتم مسح النسخة المشفرة من «${doc.title}» من جهازك فوراً ولا يمكن التراجع."
                        AppLanguage.FRENCH -> "La copie chiffrée de « ${doc.title} » sera supprimée définitivement de votre appareil."
                        AppLanguage.ENGLISH -> "The encrypted copy of \"${doc.title}\" will be permanently erased from your device."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "إلغاء"
                                AppLanguage.FRENCH -> "Annuler"
                                AppLanguage.ENGLISH -> "Cancel"
                            },
                            color = palette.ink
                        )
                    }

                    Button(
                        onClick = onConfirmDelete,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.danger,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "حذف"
                                AppLanguage.FRENCH -> "Supprimer"
                                AppLanguage.ENGLISH -> "Delete"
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
internal fun WalletNoLockNoticeDialog(
    onDismiss: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.surface.copy(alpha = 1f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, palette.border),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(palette.greenSoft)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = palette.green,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "فعّل قفل التطبيق أولاً"
                        AppLanguage.FRENCH -> "Activez d'abord le verrouillage"
                        AppLanguage.ENGLISH -> "Enable app lock first"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink
                )

                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "لقفل خزنة الوثائق، قم بتفعيل البصمة أو رمز PIN من الإعدادات ← الأمان."
                        AppLanguage.FRENCH -> "Pour verrouiller le coffre, activez la biométrie ou un code PIN dans Réglages → Sécurité."
                        AppLanguage.ENGLISH -> "To require a lock for the Wallet, enable Biometrics or a 4-digit PIN in Settings → Security."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )

                TextButton(onClick = onDismiss) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "حسناً"
                            AppLanguage.FRENCH -> "Compris"
                            AppLanguage.ENGLISH -> "Got it"
                        },
                        color = palette.green,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
internal fun WalletDocumentViewerDialog(
    doc: WalletDocument,
    onShare: (WalletDocument) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current

    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var imageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pdfTempFile by remember { mutableStateOf<File?>(null) }
    var pdfPageCount by remember { mutableIntStateOf(doc.pageCount.coerceAtLeast(1)) }
    var currentPageIndex by remember { mutableIntStateOf(0) }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    // Initial decrypt (PDF to scoped temp file; image strictly in memory).
    LaunchedEffect(doc.id) {
        isLoading = true
        errorMsg = null
        if (doc.isPdf) {
            when (val res = StudentWalletStore.decryptToTempPdfForViewer(context, doc)) {
                is WalletResult.Success -> {
                    pdfTempFile = res.data
                    val (bmp, count) = withContext(Dispatchers.IO) {
                        renderPdfPage(res.data, 0)
                    }
                    if (bmp != null) {
                        pdfPageCount = count
                        imageBitmap = bmp
                    } else {
                        errorMsg = WalletError.ReadFailed.message(lang)
                    }
                }
                is WalletResult.Failure -> errorMsg = res.error.message(lang)
            }
        } else {
            when (val res = StudentWalletStore.decryptToBytes(context, doc)) {
                is WalletResult.Success -> {
                    val decoded = withContext(Dispatchers.IO) {
                        try {
                            decodeSafeBitmap(res.data, maxDimension = 2048)
                        } finally {
                            res.data.fill(0)
                        }
                    }
                    if (decoded != null) {
                        imageBitmap = decoded
                    } else {
                        errorMsg = WalletError.ReadFailed.message(lang)
                    }
                }
                is WalletResult.Failure -> errorMsg = res.error.message(lang)
            }
        }
        isLoading = false
    }

    // Load PDF page whenever index changes, recycling the previous bitmap cleanly.
    LaunchedEffect(pdfTempFile, currentPageIndex) {
        val file = pdfTempFile ?: return@LaunchedEffect
        if (!doc.isPdf) return@LaunchedEffect
        zoomScale = 1f
        panX = 0f
        panY = 0f
        val (newBmp, count) = withContext(Dispatchers.IO) {
            renderPdfPage(file, currentPageIndex)
        }
        if (newBmp != null) {
            val old = imageBitmap
            imageBitmap = newBmp
            pdfPageCount = count
            if (old != null && old !== newBmp && !old.isRecycled) {
                old.recycle()
            }
        }
    }

    // Always recycle bitmaps & erase temp decrypted PDF on close.
    DisposableEffect(Unit) {
        onDispose {
            val bmp = imageBitmap
            imageBitmap = null
            if (bmp != null && !bmp.isRecycled) {
                bmp.recycle()
            }
            pdfTempFile?.let { runCatching { it.delete() } }
            pdfTempFile = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            color = if (palette.isDark) Color(0xFF07110D) else Color(0xFF0E1B16),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = Color.White
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = doc.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(doc.category.label(lang))
                                if (doc.academicYear.isNotBlank()) append(" • ${doc.academicYear}")
                                append(" • ${doc.formattedSize()}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = { onShare(doc) },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF10B981).copy(alpha = 0.25f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            tint = Color(0xFF6EE7B7),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Viewport with pinch-to-zoom, pan, and double-tap reset
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black.copy(alpha = 0.35f))
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (zoomScale > 1.2f) {
                                        zoomScale = 1f
                                        panX = 0f
                                        panY = 0f
                                    } else {
                                        zoomScale = 2.4f
                                    }
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (zoomScale * zoom).coerceIn(1f, 4f)
                                zoomScale = nextScale
                                if (nextScale > 1f) {
                                    val maxOffset = 700f * (nextScale - 1f)
                                    panX = (panX + pan.x).coerceIn(-maxOffset, maxOffset)
                                    panY = (panY + pan.y).coerceIn(-maxOffset, maxOffset)
                                } else {
                                    panX = 0f
                                    panY = 0f
                                }
                            }
                        }
                ) {
                    when {
                        isLoading -> {
                            CircularProgressIndicator(color = Color(0xFF34D399))
                        }
                        errorMsg != null -> {
                            Text(
                                text = errorMsg.orEmpty(),
                                color = Color(0xFFFDA4AF),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                        imageBitmap != null && !imageBitmap!!.isRecycled -> {
                            Image(
                                bitmap = imageBitmap!!.asImageBitmap(),
                                contentDescription = doc.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = zoomScale
                                        scaleY = zoomScale
                                        translationX = panX
                                        translationY = panY
                                    }
                            )
                        }
                    }
                }

                // Bottom PDF pagination bar (only when multi-page PDF)
                if (doc.isPdf && pdfPageCount > 1 && !isLoading) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 20.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (currentPageIndex > 0) currentPageIndex-- },
                            enabled = currentPageIndex > 0,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = if (currentPageIndex > 0) 0.14f else 0.05f))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = if (currentPageIndex > 0) 1f else 0.35f)
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%d / %d", currentPageIndex + 1, pdfPageCount),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        IconButton(
                            onClick = { if (currentPageIndex < pdfPageCount - 1) currentPageIndex++ },
                            enabled = currentPageIndex < pdfPageCount - 1,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    Color.White.copy(
                                        alpha = if (currentPageIndex < pdfPageCount - 1) 0.14f else 0.05f
                                    )
                                )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = Color.White.copy(
                                    alpha = if (currentPageIndex < pdfPageCount - 1) 1f else 0.35f
                                )
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.height(14.dp))
                }
            }
        }
    }
}

private fun renderPdfPage(file: File, pageIndex: Int): Pair<Bitmap?, Int> {
    var pfd: ParcelFileDescriptor? = null
    var renderer: PdfRenderer? = null
    return try {
        pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        renderer = PdfRenderer(pfd)
        val count = renderer.pageCount.coerceAtLeast(1)
        val safeIdx = pageIndex.coerceIn(0, count - 1)
        val page = renderer.openPage(safeIdx)
        val scale = (1440f / page.width.coerceAtLeast(1)).coerceIn(1f, 2.5f)
        val bmpW = (page.width * scale).toInt().coerceIn(200, 2200)
        val bmpH = (page.height * scale).toInt().coerceIn(200, 3200)
        val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(android.graphics.Color.WHITE)
        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        page.close()
        bitmap to count
    } catch (_: Exception) {
        null to 1
    } finally {
        runCatching { renderer?.close() }
        runCatching { pfd?.close() }
    }
}

private fun decodeSafeBitmap(bytes: ByteArray, maxDimension: Int): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val largest = maxOf(bounds.outWidth, bounds.outHeight)
        while (largest / sample > maxDimension * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    } catch (_: Exception) {
        null
    }
}
