package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.BidiText
import com.example.scholarship.GeneratedScholarshipPdf
import com.example.scholarship.ScholarshipDocumentEngine
import com.example.scholarship.ScholarshipDocumentSlot
import com.example.scholarship.ScholarshipPdfConverter
import com.example.scholarship.ScholarshipStage
import com.example.scholarship.ScholarshipStore
import com.example.scholarship.ScholarshipWizardState
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalDarajaPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScholarshipScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalDarajaPalette.current
    val scope = rememberCoroutineScope()

    var wizardState by remember { mutableStateOf(ScholarshipStore.loadWizardState(context)) }
    var pagesBySlot by remember { mutableStateOf(ScholarshipStore.loadPagesMap(context)) }
    var generatedPdfs by remember { mutableStateOf(ScholarshipStore.loadGeneratedPdfs(context)) }
    var busySlotId by remember { mutableStateOf<String?>(null) }
    var isBatchConverting by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var showGuideSheet by remember { mutableStateOf(false) }

    // Track active slot & temp camera file for ActivityResult callbacks
    var activeCaptureSlotId by remember { mutableStateOf<String?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val requiredSlots = remember(wizardState) {
        ScholarshipDocumentEngine.buildRequiredSlots(wizardState)
    }

    fun updateWizard(next: ScholarshipWizardState) {
        wizardState = next
        ScholarshipStore.saveWizardState(context, next)
    }

    fun updatePages(slotId: String, paths: List<String>) {
        val nextMap = if (paths.isEmpty()) pagesBySlot - slotId else pagesBySlot + (slotId to paths)
        pagesBySlot = nextMap
        ScholarshipStore.savePagesMap(context, nextMap)
    }

    fun convertSlot(slot: ScholarshipDocumentSlot, paths: List<String>, onDone: (() -> Unit)? = null) {
        if (paths.isEmpty()) return
        scope.launch {
            busySlotId = slot.id
            statusNotice = null
            val result = ScholarshipPdfConverter.convertSlotToPdf(context, slot, paths)
            busySlotId = null
            if (result != null) {
                val nextPdfs = generatedPdfs + (slot.id to result)
                generatedPdfs = nextPdfs
                ScholarshipStore.saveGeneratedPdfs(context, nextPdfs)
                statusNotice = "تم تجهيز ${result.pdfFileName} (${ScholarshipStore.formatFileSize(result.fileSizeBytes)})"
            } else {
                statusNotice = "تعذر تحويل الصور إلى PDF — تأكد من وضوح الصورة"
            }
            onDone?.invoke()
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val slotId = activeCaptureSlotId
        val camFile = pendingCameraFile
        pendingCameraFile = null
        if (success && slotId != null && camFile != null) {
            scope.launch {
                val imported = ScholarshipPdfConverter.importPageFile(context, slotId, camFile)
                if (imported != null) {
                    val updated = pagesBySlot[slotId].orEmpty() + imported
                    updatePages(slotId, updated)
                    val slot = requiredSlots.firstOrNull { it.id == slotId }
                    if (slot != null) convertSlot(slot, updated)
                }
            }
        }
    }

    val pickImagesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12)
    ) { uris: List<Uri> ->
        val slotId = activeCaptureSlotId ?: return@rememberLauncherForActivityResult
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            busySlotId = slotId
            val importedList = mutableListOf<String>()
            uris.forEach { uri ->
                ScholarshipPdfConverter.importPageImage(context, slotId, uri)?.let { importedList.add(it) }
            }
            busySlotId = null
            if (importedList.isNotEmpty()) {
                val updated = pagesBySlot[slotId].orEmpty() + importedList
                updatePages(slotId, updated)
                val slot = requiredSlots.firstOrNull { it.id == slotId }
                if (slot != null) convertSlot(slot, updated)
            }
        }
    }

    // Back handling respects internal stages cleanly
    BackHandler {
        when (wizardState.stage) {
            ScholarshipStage.READY -> updateWizard(wizardState.copy(stage = ScholarshipStage.CHECKLIST))
            ScholarshipStage.CHECKLIST -> updateWizard(wizardState.copy(stage = ScholarshipStage.WIZARD))
            ScholarshipStage.WIZARD -> {
                if (wizardState.currentStep > 1) {
                    updateWizard(wizardState.copy(currentStep = wizardState.currentStep - 1))
                } else {
                    onBack()
                }
            }
        }
    }

    val readyPdfsForCurrent = remember(requiredSlots, generatedPdfs) {
        requiredSlots.mapNotNull { generatedPdfs[it.id] }
    }

    val headerTitle = when (wizardState.stage) {
        ScholarshipStage.WIZARD -> "مساعد المنحة الجامعية"
        ScholarshipStage.CHECKLIST -> "ملفاتك المطلوبة"
        ScholarshipStage.READY -> "ملفاتك جاهزة ✓"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = {
                        when (wizardState.stage) {
                            ScholarshipStage.READY -> updateWizard(wizardState.copy(stage = ScholarshipStage.CHECKLIST))
                            ScholarshipStage.CHECKLIST -> updateWizard(wizardState.copy(stage = ScholarshipStage.WIZARD))
                            ScholarshipStage.WIZARD -> onBack()
                        }
                    },
                    modifier = Modifier.testTag("scholarship_back_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surface)
                            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع",
                            tint = palette.ink,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "تحضير ملفات منحتي (Eminha) بصيغة PDF",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.muted
                    )
                }
            }

            if (wizardState.stage != ScholarshipStage.WIZARD) {
                OutlinedButton(
                    onClick = {
                        updateWizard(wizardState.copy(stage = ScholarshipStage.WIZARD, currentStep = 1))
                    },
                    shape = RoundedCornerShape(13.dp),
                    border = BorderStroke(1.dp, palette.border),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = palette.surface,
                        contentColor = palette.green
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("scholarship_edit_wizard_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تعديل", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (!statusNotice.isNullOrBlank()) {
            Surface(
                color = palette.greenSoft,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.green.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { statusNotice = null }
            ) {
                Text(
                    text = statusNotice.orEmpty(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.green,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        when (wizardState.stage) {
            ScholarshipStage.WIZARD -> {
                ScholarshipWizardContent(
                    state = wizardState,
                    onUpdateState = ::updateWizard,
                    onFinishWizard = {
                        updateWizard(wizardState.copy(stage = ScholarshipStage.CHECKLIST))
                    }
                )
            }

            ScholarshipStage.CHECKLIST -> {
                // Summary Progress Strip
                val preparedCount = requiredSlots.count { generatedPdfs.containsKey(it.id) }
                GlassCard(cornerRadius = 20.dp, contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(palette.greenSoft)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = palette.green,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "تم تجهيز $preparedCount من ${requiredSlots.size} ملفات",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.ink
                                )
                                Text(
                                    text = "صوّر كل وثيقة أو اختر صورها ليتم تحويلها تلقائياً إلى PDF",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.muted
                                )
                            }
                        }
                    }
                }

                // Required Document Cards
                requiredSlots.forEach { slot ->
                    val slotPages = pagesBySlot[slot.id].orEmpty()
                    val pdf = generatedPdfs[slot.id]
                    val isBusy = busySlotId == slot.id

                    ScholarshipSlotCard(
                        slot = slot,
                        pagePaths = slotPages,
                        generatedPdf = pdf,
                        isBusy = isBusy,
                        onCaptureCamera = {
                            activeCaptureSlotId = slot.id
                            val (uri, file) = ScholarshipPdfConverter.createCameraOutputUri(context)
                            pendingCameraFile = file
                            runCatching { takePictureLauncher.launch(uri) }
                        },
                        onPickGallery = {
                            activeCaptureSlotId = slot.id
                            pickImagesLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onRemovePage = { pathToRemove ->
                            val updated = slotPages - pathToRemove
                            runCatching { File(pathToRemove).delete() }
                            updatePages(slot.id, updated)
                            if (updated.isEmpty()) {
                                val nextPdfs = generatedPdfs - slot.id
                                generatedPdfs = nextPdfs
                                ScholarshipStore.saveGeneratedPdfs(context, nextPdfs)
                            } else {
                                convertSlot(slot, updated)
                            }
                        },
                        onConvertToPdf = {
                            convertSlot(slot, slotPages)
                        },
                        onPreviewPdf = {
                            if (pdf != null) ScholarshipPdfConverter.previewPdf(context, pdf)
                        }
                    )
                }

                // Proceed to Ready Screen Button (auto-converts any slot with captured pages lacking a PDF)
                Button(
                    onClick = {
                        scope.launch {
                            isBatchConverting = true
                            val nextPdfs = generatedPdfs.toMutableMap()
                            requiredSlots.forEach { slot ->
                                val paths = pagesBySlot[slot.id].orEmpty()
                                if (paths.isNotEmpty() && !nextPdfs.containsKey(slot.id)) {
                                    ScholarshipPdfConverter.convertSlotToPdf(context, slot, paths)?.let {
                                        nextPdfs[slot.id] = it
                                    }
                                }
                            }
                            generatedPdfs = nextPdfs
                            ScholarshipStore.saveGeneratedPdfs(context, nextPdfs)
                            isBatchConverting = false
                            updateWizard(wizardState.copy(stage = ScholarshipStage.READY))
                        }
                    },
                    enabled = !isBatchConverting && readyPdfsForCurrent.isNotEmpty(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.green,
                        contentColor = Color.White,
                        disabledContainerColor = palette.greenSoft,
                        disabledContentColor = palette.muted
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("scholarship_open_ready_button")
                ) {
                    if (isBatchConverting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("جاري حفظ ملفات PDF...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "متابعة لشاشة ملفاتك الجاهزة (${readyPdfsForCurrent.size})",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            ScholarshipStage.READY -> {
                ScholarshipReadyContent(
                    readyPdfs = readyPdfsForCurrent,
                    onOpenEminha = { ScholarshipPdfConverter.openEminhaPortal(context) },
                    onOpenGuide = { showGuideSheet = true },
                    onPreviewPdf = { ScholarshipPdfConverter.previewPdf(context, it) },
                    onShareSingle = { ScholarshipPdfConverter.shareSinglePdf(context, it) },
                    onShareAll = { ScholarshipPdfConverter.shareAllPdfs(context, readyPdfsForCurrent) }
                )
            }
        }
    }

    if (showGuideSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showGuideSheet = false },
            sheetState = sheetState,
            containerColor = palette.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HelpOutline,
                        contentDescription = null,
                        tint = palette.green,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "شرح خطوات الرفع على موقع منحتي",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink
                    )
                }

                val steps = listOf(
                    "1" to "اضغط على زر «التوجه لموقع منحتي» وسجّل الدخول برقم تسجيلك وكلمة المرور الخاصة بـ PROGRES.",
                    "2" to "افتح تبويب «Mes documents» (وثائقي) داخل استمارة طلب المنحة.",
                    "3" to "لكل خانة رفع، ستجد هنا ملف PDF بنفس الاسم المطابق (دون الحاجة إلى ضغط ZIP).",
                    "4" to "اختر الملف من المجلد Documents/Daraja/Dossier_Bourse وارفعه مباشرة ثم احفظ الطلب وتابع النتيجة."
                )
                steps.forEach { (num, text) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surface2)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(palette.green)
                        ) {
                            Text(
                                text = num,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                        }
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.ink,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Button(
                    onClick = {
                        showGuideSheet = false
                        ScholarshipPdfConverter.openEminhaPortal(context)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.green,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("فتح progres.mesrs.dz/eminha", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun ScholarshipSlotCard(
    slot: ScholarshipDocumentSlot,
    pagePaths: List<String>,
    generatedPdf: GeneratedScholarshipPdf?,
    isBusy: Boolean,
    onCaptureCamera: () -> Unit,
    onPickGallery: () -> Unit,
    onRemovePage: (String) -> Unit,
    onConvertToPdf: () -> Unit,
    onPreviewPdf: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val isReady = generatedPdf != null

    GlassCard(
        cornerRadius = 22.dp,
        contentPadding = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("scholarship_slot_${slot.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (isReady) palette.validatedBg else palette.greenSoft)
                    ) {
                        Icon(
                            imageVector = if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            tint = if (isReady) palette.validatedFg else palette.green,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = slot.titleAr,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink
                        )
                        Text(
                            text = slot.subtitleAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                        Text(
                            text = "خانة: ${BidiText.ltr(slot.slotLabelFr)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.green
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (isReady) palette.validatedBg else palette.pendingBg)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isReady) "جاهز ✓" else "لم يُجهَّز بعد",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isReady) palette.validatedFg else palette.pendingFg,
                        maxLines = 1
                    )
                }
            }

            // Thumbnail strip when multiple pages captured
            if (pagePaths.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pagePaths.forEachIndexed { idx, path ->
                        PageThumbnail(
                            path = path,
                            pageNumber = idx + 1,
                            onRemove = { onRemovePage(path) }
                        )
                    }
                }
            }

            // Camera + Gallery Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCaptureCamera,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(13.dp),
                    border = BorderStroke(1.dp, palette.green.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = palette.greenSoft,
                        contentColor = palette.green
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("scholarship_camera_${slot.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("تصوير", fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onPickGallery,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(13.dp),
                    border = BorderStroke(1.dp, palette.border),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = palette.surface2,
                        contentColor = palette.ink
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("scholarship_gallery_${slot.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("المعرض", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            // Status / Convert to PDF / Preview Strip
            if (isBusy) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        color = palette.green,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "جاري تحويل الصور إلى PDF...",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.green
                    )
                }
            } else if (pagePaths.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val infoText = if (generatedPdf != null) {
                        "${generatedPdf.pageCount} صفحة • ${ScholarshipStore.formatFileSize(generatedPdf.fileSizeBytes)}"
                    } else {
                        "${pagePaths.size} صفحة ملتقطة"
                    }
                    Text(
                        text = infoText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.muted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (generatedPdf != null) {
                            OutlinedButton(
                                onClick = onPreviewPdf,
                                shape = RoundedCornerShape(11.dp),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Visibility,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("معاينة", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                        Button(
                            onClick = onConvertToPdf,
                            shape = RoundedCornerShape(11.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.green,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("scholarship_convert_${slot.id}")
                        ) {
                            Text(
                                text = "تحويل إلى PDF",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PageThumbnail(
    path: String,
    pageNumber: Int,
    onRemove: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val thumb by produceState<android.graphics.Bitmap?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                BitmapFactory.decodeFile(path, opts)
            }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .size(width = 72.dp, height = 92.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface2)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
    ) {
        val resolved = thumb
        if (resolved != null) {
            Image(
                bitmap = resolved.asImageBitmap(),
                contentDescription = "صفحة $pageNumber",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(4.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(horizontal = 5.dp, vertical = 1.dp)
        ) {
            Text(
                text = "$pageNumber",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(3.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(palette.danger)
                .clickable(onClick = onRemove)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "حذف الصفحة",
                tint = Color.White,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun ScholarshipReadyContent(
    readyPdfs: List<GeneratedScholarshipPdf>,
    onOpenEminha: () -> Unit,
    onOpenGuide: () -> Unit,
    onPreviewPdf: (GeneratedScholarshipPdf) -> Unit,
    onShareSingle: (GeneratedScholarshipPdf) -> Unit,
    onShareAll: () -> Unit
) {
    val palette = LocalDarajaPalette.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Highlight Upload Card
        GlassCard(cornerRadius = 24.dp, contentPadding = 18.dp, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(palette.validatedBg)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = palette.validatedFg,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "ارفع ملفاتك الآن على موقع منحتي",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink
                        )
                        Text(
                            text = "تم حفظ ${readyPdfs.size} ملفات PDF منفصلة (بدون ZIP). افتح تبويب Mes documents وارفع كل ملف في خانته المطابقة.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.muted
                        )
                    }
                }

                // Folder Chip
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surface2)
                        .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = palette.green,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = BidiText.ltr(ScholarshipDocumentEngine.EXPORT_FOLDER_DISPLAY),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onOpenEminha,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.green,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("scholarship_open_eminha_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "التوجه لموقع منحتي (progres.mesrs.dz/eminha)",
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onOpenGuide,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.green.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = palette.greenSoft,
                        contentColor = palette.green
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("scholarship_upload_guide_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HelpOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("شرح خطوات الرفع على موقع منحتي", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Generated PDFs List
        Text(
            text = "ملفات PDF الجاهزة (${readyPdfs.size})",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = palette.ink
        )

        readyPdfs.forEach { pdf ->
            GlassCard(cornerRadius = 20.dp, contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.greenSoft)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                tint = palette.green,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = BidiText.ltr(pdf.pdfFileName),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "خانة: ${BidiText.ltr(pdf.slotLabelFr)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.green,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${pdf.pageCount} صفحة • ${ScholarshipStore.formatFileSize(pdf.fileSizeBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
                        }
                    }

                    HorizontalDivider(color = palette.border, thickness = 1.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onPreviewPdf(pdf) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scholarship_preview_${pdf.slotId}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("معاينة", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onShareSingle(pdf) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.green.copy(alpha = 0.35f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = palette.greenSoft,
                                contentColor = palette.green
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scholarship_share_${pdf.slotId}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("مشاركة", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Bottom Share All PDFs Together Button
        if (readyPdfs.isNotEmpty()) {
            Button(
                onClick = onShareAll,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.green,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("scholarship_share_all_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("مشاركة كل ملفات PDF معاً", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
