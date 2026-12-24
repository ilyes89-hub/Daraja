package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RotateRight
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.BidiText
import com.example.scholarship.BadgeTone
import com.example.scholarship.CapturedPage
import com.example.scholarship.DocItemSpec
import com.example.scholarship.DocPdfBundle
import com.example.scholarship.GeneratedScholarshipPdf
import com.example.scholarship.PdfSizePreset
import com.example.scholarship.ScholarshipContentData
import com.example.scholarship.ScholarshipDocumentEngine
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
    studentBirthDate: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalDarajaPalette.current
    val scope = rememberCoroutineScope()

    var wizardState by remember { mutableStateOf(ScholarshipStore.loadWizardState(context)) }
    var pagesByItem by remember { mutableStateOf(ScholarshipStore.loadItemPages(context)) }
    var generatedPdfs by remember { mutableStateOf(ScholarshipStore.loadGeneratedPdfs(context)) }
    var busyBundleId by remember { mutableStateOf<String?>(null) }
    var isBatchConverting by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var showGuideSheet by remember { mutableStateOf(false) }
    var showFaqSheet by remember { mutableStateOf(false) }
    var expandedHelpItemId by remember { mutableStateOf<String?>(null) }
    var thumbnailRevision by remember { mutableIntStateOf(0) }

    var activeCaptureItemId by remember { mutableStateOf<String?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val autoDetectedOver28 = remember(studentBirthDate) {
        ScholarshipDocumentEngine.isStudentOver28(studentBirthDate)
    }

    fun updateWizard(next: ScholarshipWizardState) {
        wizardState = next
        ScholarshipStore.saveWizardState(context, next)
    }

    fun updateItemPages(itemId: String, pages: List<CapturedPage>) {
        val updated = pagesByItem.toMutableMap()
        if (pages.isEmpty()) updated.remove(itemId) else updated[itemId] = pages
        pagesByItem = updated
        ScholarshipStore.saveItemPages(context, updated)
    }

    fun saveGenerated(pdf: GeneratedScholarshipPdf) {
        val updated = generatedPdfs.toMutableMap()
        updated[pdf.bundleId] = pdf
        generatedPdfs = updated
        ScholarshipStore.saveGeneratedPdfs(context, updated)
    }

    LaunchedEffect(autoDetectedOver28) {
        if (autoDetectedOver28 != null &&
            !wizardState.over28UserTouched &&
            wizardState.over28 != autoDetectedOver28
        ) {
            updateWizard(wizardState.copy(over28 = autoDetectedOver28))
        }
    }

    val bundles = remember(wizardState) {
        ScholarshipDocumentEngine.buildBundles(wizardState)
    }
    val alerts = remember(wizardState) {
        ScholarshipDocumentEngine.buildAlerts(wizardState)
    }

    // Back navigation across stages and wizard steps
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

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val itemId = activeCaptureItemId
        val file = pendingCameraFile
        activeCaptureItemId = null
        pendingCameraFile = null
        if (success && itemId != null && file != null) {
            scope.launch {
                val current = pagesByItem[itemId].orEmpty()
                if (current.size >= ScholarshipDocumentEngine.MAX_PAGES_PER_ITEM) {
                    statusNotice = "الحد الأقصى ${ScholarshipDocumentEngine.MAX_PAGES_PER_ITEM} صفحات لكل وثيقة."
                    return@launch
                }
                val page = ScholarshipPdfConverter.importPageFile(context, itemId, file)
                if (page != null) {
                    updateItemPages(itemId, current + page)
                    statusNotice = "تمت إضافة صورة من الكاميرا."
                } else {
                    statusNotice = "تعذر قراءة الصورة الملتقطة."
                }
            }
        } else {
            runCatching { file?.delete() }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(ScholarshipDocumentEngine.MAX_PAGES_PER_ITEM)
    ) { uris: List<Uri> ->
        val itemId = activeCaptureItemId
        activeCaptureItemId = null
        if (itemId != null && uris.isNotEmpty()) {
            scope.launch {
                val current = pagesByItem[itemId].orEmpty().toMutableList()
                val remaining = ScholarshipDocumentEngine.MAX_PAGES_PER_ITEM - current.size
                if (remaining <= 0) {
                    statusNotice = "وصلت للحد الأقصى (${ScholarshipDocumentEngine.MAX_PAGES_PER_ITEM} صفحات)."
                    return@launch
                }
                val toImport = uris.take(remaining)
                var addedCount = 0
                toImport.forEach { uri ->
                    val page = ScholarshipPdfConverter.importPageImage(context, itemId, uri)
                    if (page != null) {
                        current.add(page)
                        addedCount++
                    }
                }
                if (addedCount > 0) {
                    updateItemPages(itemId, current)
                    statusNotice = if (uris.size > remaining) {
                        "تمت إضافة $addedCount صور (الحد الأقصى ${ScholarshipDocumentEngine.MAX_PAGES_PER_ITEM} صفحات لكل وثيقة)."
                    } else {
                        "تمت إضافة $addedCount صورة بنجاح."
                    }
                }
            }
        }
    }

    fun launchCamera(itemId: String) {
        val current = pagesByItem[itemId].orEmpty()
        if (current.size >= ScholarshipDocumentEngine.MAX_PAGES_PER_ITEM) {
            statusNotice = "الحد الأقصى ${ScholarshipDocumentEngine.MAX_PAGES_PER_ITEM} صفحات لكل وثيقة."
            return
        }
        val (uri, file) = runCatching { ScholarshipPdfConverter.createCameraOutputUri(context) }.getOrNull()
            ?: run {
                statusNotice = "تعذر فتح الكاميرا."
                return
            }
        activeCaptureItemId = itemId
        pendingCameraFile = file
        runCatching { cameraLauncher.launch(uri) }.onFailure {
            activeCaptureItemId = null
            pendingCameraFile = null
            statusNotice = "تعذر تشغيل تطبيق الكاميرا."
        }
    }

    fun launchGallery(itemId: String) {
        val current = pagesByItem[itemId].orEmpty()
        if (current.size >= ScholarshipDocumentEngine.MAX_PAGES_PER_ITEM) {
            statusNotice = "الحد الأقصى ${ScholarshipDocumentEngine.MAX_PAGES_PER_ITEM} صفحات لكل وثيقة."
            return
        }
        activeCaptureItemId = itemId
        galleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun convertSingleBundle(bundle: DocPdfBundle) {
        scope.launch {
            busyBundleId = bundle.id
            statusNotice = null
            val pdf = ScholarshipPdfConverter.convertBundleToPdf(
                context = context,
                bundle = bundle,
                pagesByItem = pagesByItem,
                preset = wizardState.pdfPreset
            )
            busyBundleId = null
            if (pdf != null) {
                saveGenerated(pdf)
                val sizeLabel = ScholarshipStore.formatFileSize(pdf.fileSizeBytes)
                statusNotice = if (pdf.exceededTarget) {
                    "تم إنشاء ${pdf.pdfFileName} ($sizeLabel) — الحجم أكبر قليلاً من الحد المطلوب، جرّب تقليل الصفحات."
                } else {
                    "تم إنشاء ${pdf.pdfFileName} بنجاح ($sizeLabel)."
                }
            } else {
                statusNotice = "أضف صورة واحدة على الأقل قبل التحويل إلى PDF."
            }
        }
    }

    fun convertAllAndOpenReady() {
        scope.launch {
            isBatchConverting = true
            statusNotice = null
            var generatedCount = 0
            bundles.forEach { bundle ->
                val hasPages = bundle.items.any { pagesByItem[it.id].orEmpty().isNotEmpty() }
                if (hasPages) {
                    val pdf = ScholarshipPdfConverter.convertBundleToPdf(
                        context = context,
                        bundle = bundle,
                        pagesByItem = pagesByItem,
                        preset = wizardState.pdfPreset
                    )
                    if (pdf != null) {
                        saveGenerated(pdf)
                        generatedCount++
                    }
                }
            }
            isBatchConverting = false
            val currentReadyCount = bundles.count { generatedPdfs.containsKey(it.id) }
            if (generatedCount > 0 || currentReadyCount > 0) {
                updateWizard(wizardState.copy(stage = ScholarshipStage.READY))
            } else {
                statusNotice = "صوّر أو اختر وثيقة واحدة على الأقل لتحويلها إلى PDF."
            }
        }
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgBase)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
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
                },
                modifier = Modifier.testTag("scholarship_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "رجوع",
                    tint = palette.ink
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "مساعد المنحة الجامعية",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when (wizardState.stage) {
                        ScholarshipStage.WIZARD -> "تحديد ملفك في 4 خطوات"
                        ScholarshipStage.CHECKLIST -> "تجهيز الوثائق وتحويلها إلى PDF"
                        ScholarshipStage.READY -> "ملفاتك جاهزة ✓"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = palette.muted,
                    maxLines = 1
                )
            }
            if (wizardState.stage == ScholarshipStage.READY) {
                TextButton(
                    onClick = { updateWizard(wizardState.copy(stage = ScholarshipStage.WIZARD, currentStep = 1)) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("scholarship_edit_answers")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = palette.green,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "تعديل",
                        color = palette.green,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            } else {
                IconButton(
                    onClick = { showGuideSheet = true },
                    modifier = Modifier.testTag("scholarship_open_guide_top")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = "شرح خطوات موقع منحتي",
                        tint = palette.green
                    )
                }
                IconButton(
                    onClick = { showFaqSheet = true },
                    modifier = Modifier.testTag("scholarship_open_faq_top")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HelpOutline,
                        contentDescription = "الأسئلة الشائعة",
                        tint = palette.ink
                    )
                }
            }
        }

        // Content Body
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AnimatedVisibility(visible = !statusNotice.isNullOrBlank()) {
                    statusNotice?.let { notice ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.greenSoft,
                            border = BorderStroke(1.dp, palette.green.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = notice,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { statusNotice = null },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "إغلاق التنبيه",
                                        tint = palette.muted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                when (wizardState.stage) {
                    ScholarshipStage.WIZARD -> {
                        ScholarshipWizardContent(
                            state = wizardState,
                            autoDetectedOver28 = autoDetectedOver28,
                            onUpdateState = { updateWizard(it) },
                            onFinishWizard = {
                                updateWizard(wizardState.copy(stage = ScholarshipStage.CHECKLIST))
                            }
                        )
                    }

                    ScholarshipStage.CHECKLIST -> {
                        ChecklistStageContent(
                            wizardState = wizardState,
                            alerts = alerts,
                            bundles = bundles,
                            pagesByItem = pagesByItem,
                            generatedPdfs = generatedPdfs,
                            busyBundleId = busyBundleId,
                            isBatchConverting = isBatchConverting,
                            expandedHelpItemId = expandedHelpItemId,
                            thumbnailRevision = thumbnailRevision,
                            onSelectPreset = { preset -> updateWizard(wizardState.copy(pdfPreset = preset)) },
                            onToggleHelp = { itemId ->
                                expandedHelpItemId = if (expandedHelpItemId == itemId) null else itemId
                            },
                            onOpenOfficialUrl = { url -> ScholarshipContentData.openAllowlistedUrl(context, url) },
                            onLaunchCamera = { itemId -> launchCamera(itemId) },
                            onLaunchGallery = { itemId -> launchGallery(itemId) },
                            onRotatePage = { itemId, pageIndex ->
                                val list = pagesByItem[itemId].orEmpty()
                                val target = list.getOrNull(pageIndex) ?: return@ChecklistStageContent
                                scope.launch {
                                    val ok = ScholarshipPdfConverter.rotatePage90Degrees(target.path)
                                    if (ok) {
                                        thumbnailRevision++
                                        statusNotice = "تم تدوير الصفحة 90°."
                                    }
                                }
                            },
                            onToggleEnhance = { itemId, pageIndex ->
                                val list = pagesByItem[itemId].orEmpty().toMutableList()
                                val target = list.getOrNull(pageIndex) ?: return@ChecklistStageContent
                                list[pageIndex] = target.copy(enhanced = !target.enhanced)
                                updateItemPages(itemId, list)
                            },
                            onDeletePage = { itemId, pageIndex ->
                                val list = pagesByItem[itemId].orEmpty().toMutableList()
                                val removed = list.removeAt(pageIndex)
                                runCatching { File(removed.path).delete() }
                                updateItemPages(itemId, list)
                            },
                            onConvertBundle = { bundle -> convertSingleBundle(bundle) },
                            onPreviewPdf = { pdf -> ScholarshipPdfConverter.previewPdf(context, pdf) },
                            onSharePdf = { pdf -> ScholarshipPdfConverter.shareSinglePdf(context, pdf) },
                            onFinishAndOpenReady = { convertAllAndOpenReady() },
                            onEditAnswers = { updateWizard(wizardState.copy(stage = ScholarshipStage.WIZARD)) }
                        )
                    }

                    ScholarshipStage.READY -> {
                        val readyPdfs = remember(bundles, generatedPdfs) {
                            val matching = bundles.mapNotNull { generatedPdfs[it.id] }
                            if (matching.isNotEmpty()) matching else generatedPdfs.values.toList()
                        }
                        ReadyStageContent(
                            pdfs = readyPdfs,
                            onOpenEminha = { ScholarshipPdfConverter.openEminhaPortal(context) },
                            onOpenGuide = { showGuideSheet = true },
                            onOpenFaq = { showFaqSheet = true },
                            onPreviewPdf = { pdf -> ScholarshipPdfConverter.previewPdf(context, pdf) },
                            onSharePdf = { pdf -> ScholarshipPdfConverter.shareSinglePdf(context, pdf) },
                            onShareAll = { ScholarshipPdfConverter.shareAllPdfs(context, readyPdfs) },
                            onBackToChecklist = { updateWizard(wizardState.copy(stage = ScholarshipStage.CHECKLIST)) }
                        )
                    }
                }
            }
        }
    }

    if (showGuideSheet) {
        ModalBottomSheet(
            onDismissRequest = { showGuideSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.surface
        ) {
            EminhaGuideSheetContent(onOpenEminha = { ScholarshipPdfConverter.openEminhaPortal(context) })
        }
    }

    if (showFaqSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFaqSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.surface
        ) {
            EminhaFaqSheetContent()
        }
    }
}

@Composable
private fun ChecklistStageContent(
    wizardState: ScholarshipWizardState,
    alerts: List<com.example.scholarship.ScholarshipAlert>,
    bundles: List<DocPdfBundle>,
    pagesByItem: Map<String, List<CapturedPage>>,
    generatedPdfs: Map<String, GeneratedScholarshipPdf>,
    busyBundleId: String?,
    isBatchConverting: Boolean,
    expandedHelpItemId: String?,
    thumbnailRevision: Int,
    onSelectPreset: (PdfSizePreset) -> Unit,
    onToggleHelp: (String) -> Unit,
    onOpenOfficialUrl: (String) -> Unit,
    onLaunchCamera: (String) -> Unit,
    onLaunchGallery: (String) -> Unit,
    onRotatePage: (String, Int) -> Unit,
    onToggleEnhance: (String, Int) -> Unit,
    onDeletePage: (String, Int) -> Unit,
    onConvertBundle: (DocPdfBundle) -> Unit,
    onPreviewPdf: (GeneratedScholarshipPdf) -> Unit,
    onSharePdf: (GeneratedScholarshipPdf) -> Unit,
    onFinishAndOpenReady: () -> Unit,
    onEditAnswers: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val readyCount = bundles.count { generatedPdfs.containsKey(it.id) }
    val bundlesWithPagesCount = bundles.count { b ->
        b.items.any { pagesByItem[it.id].orEmpty().isNotEmpty() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (alerts.isNotEmpty()) {
            ScholarshipAlertsBanner(alerts = alerts)
        }

        // Compact PDF Preset Selector + Summary
        GlassCard(cornerRadius = 20.dp, contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "حجم ملفات PDF المستهدف",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink
                        )
                        Text(
                            text = "$readyCount جاهز • $bundlesWithPagesCount بها صور من أصل ${bundles.size} ملفات",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.muted
                        )
                    }
                    TextButton(
                        onClick = onEditAnswers,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("تعديل الوضعية", fontWeight = FontWeight.Bold, color = palette.green)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PdfSizePreset.entries.forEach { preset ->
                        val selected = wizardState.pdfPreset == preset
                        val shape = RoundedCornerShape(14.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(shape)
                                .background(if (selected) palette.green else palette.surface2)
                                .border(
                                    1.dp,
                                    if (selected) palette.green else palette.border.copy(alpha = 0.4f),
                                    shape
                                )
                                .clickable { onSelectPreset(preset) }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                                .testTag("scholarship_preset_${preset.code}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset.labelAr,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                ),
                                color = if (selected) Color.White else palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Document Bundles
        bundles.forEach { bundle ->
            val generated = generatedPdfs[bundle.id]
            val isBusy = busyBundleId == bundle.id
            val totalBundlePages = bundle.items.sumOf { pagesByItem[it.id].orEmpty().size }

            GlassCard(cornerRadius = 22.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Bundle Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TintedIconBadge(icon = Icons.Rounded.PictureAsPdf, tone = bundle.tone)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = bundle.titleAr,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.ink
                            )
                            Text(
                                text = "خانة: ${BidiText.ltr(bundle.portalSlotLabel)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.muted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        when {
                            generated != null -> StatusPill("جاهز ✓", BadgeTone.STUDENT_EMERALD)
                            bundle.required -> StatusPill("مطلوب", BadgeTone.ALERT_RED)
                            else -> StatusPill("اختياري", BadgeTone.SOCIAL_BLUE)
                        }
                    }

                    // Filename Chip
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.surface2
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = palette.muted,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = BidiText.ltr(bundle.pdfFileName),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Child Document Items
                    bundle.items.forEachIndexed { idx, item ->
                        if (idx > 0) {
                            HorizontalDivider(color = palette.border.copy(alpha = 0.25f))
                        }
                        DocumentItemSection(
                            item = item,
                            pages = pagesByItem[item.id].orEmpty(),
                            isHelpExpanded = expandedHelpItemId == item.id,
                            thumbnailRevision = thumbnailRevision,
                            onToggleHelp = { onToggleHelp(item.id) },
                            onOpenOfficialUrl = onOpenOfficialUrl,
                            onLaunchCamera = { onLaunchCamera(item.id) },
                            onLaunchGallery = { onLaunchGallery(item.id) },
                            onRotatePage = { pageIdx -> onRotatePage(item.id, pageIdx) },
                            onToggleEnhance = { pageIdx -> onToggleEnhance(item.id, pageIdx) },
                            onDeletePage = { pageIdx -> onDeletePage(item.id, pageIdx) }
                        )
                    }

                    // Generated PDF status & preview/share
                    if (generated != null) {
                        val sizeStr = ScholarshipStore.formatFileSize(generated.fileSizeBytes)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = if (generated.exceededTarget) {
                                badgeColors(BadgeTone.INCOME_AMBER).second
                            } else {
                                palette.greenSoft
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "تم الإنشاء • ${generated.pageCount} صفحات • $sizeStr",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (generated.exceededTarget) {
                                            badgeColors(BadgeTone.INCOME_AMBER).first
                                        } else {
                                            palette.green
                                        }
                                    )
                                    if (generated.exceededTarget) {
                                        Text(
                                            text = "أكبر قليلاً من الحد المستهدف — قلل عدد الصفحات إن لزم.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeColors(BadgeTone.INCOME_AMBER).first
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onPreviewPdf(generated) },
                                        modifier = Modifier.testTag("scholarship_preview_${bundle.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Visibility,
                                            contentDescription = "معاينة PDF",
                                            tint = palette.ink
                                        )
                                    }
                                    IconButton(
                                        onClick = { onSharePdf(generated) },
                                        modifier = Modifier.testTag("scholarship_share_${bundle.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = "مشاركة PDF",
                                            tint = palette.green
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Convert Bundle Button
                    if (totalBundlePages > 0) {
                        Button(
                            onClick = { onConvertBundle(bundle) },
                            enabled = !isBusy && !isBatchConverting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("scholarship_convert_${bundle.id}"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (generated != null) palette.surface2 else palette.green,
                                contentColor = if (generated != null) palette.ink else Color.White
                            )
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = if (generated != null) palette.ink else Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("جاري التحويل...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (generated != null) {
                                        "إعادة إنشاء PDF ($totalBundlePages صفحات)"
                                    } else {
                                        "تحويل إلى PDF ($totalBundlePages صفحات)"
                                    },
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Batch Action
        Button(
            onClick = onFinishAndOpenReady,
            enabled = !isBatchConverting && (bundlesWithPagesCount > 0 || readyCount > 0),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("scholarship_finish_all"),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.green,
                contentColor = Color.White
            )
        ) {
            if (isBatchConverting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("جاري تجهيز ملفات PDF...", fontWeight = FontWeight.ExtraBold)
            } else {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "تجهيز كل ملفات PDF والانتقال",
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun DocumentItemSection(
    item: DocItemSpec,
    pages: List<CapturedPage>,
    isHelpExpanded: Boolean,
    thumbnailRevision: Int,
    onToggleHelp: () -> Unit,
    onOpenOfficialUrl: (String) -> Unit,
    onLaunchCamera: () -> Unit,
    onLaunchGallery: () -> Unit,
    onRotatePage: (Int) -> Unit,
    onToggleEnhance: (Int) -> Unit,
    onDeletePage: (Int) -> Unit
) {
    val palette = LocalDarajaPalette.current
    val (helpFg, helpBg) = badgeColors(BadgeTone.SOCIAL_BLUE)
    val canAddMore = pages.size < ScholarshipDocumentEngine.MAX_PAGES_PER_ITEM

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TintedIconBadge(
                icon = Icons.Rounded.Description,
                tone = item.tone,
                size = 36.dp,
                cornerRadius = 10.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.titleAr,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink
                )
                Text(
                    text = item.subtitleAr,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.muted
                )
            }
            // Inline "?" Help Toggle (48dp touch target)
            IconButton(
                onClick = onToggleHelp,
                modifier = Modifier.testTag("scholarship_help_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.HelpOutline,
                    contentDescription = "من أين أستخرج هذه الوثيقة؟",
                    tint = if (isHelpExpanded) helpFg else palette.muted
                )
            }
        }

        // Inline Source Help Card
        AnimatedVisibility(visible = isHelpExpanded) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = helpBg,
                border = BorderStroke(1.dp, helpFg.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "من أين أستخرج هذه الوثيقة؟ (${item.sourceHelp.labelAr})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = helpFg
                    )
                    Text(
                        text = item.sourceHelp.descriptionAr,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = helpFg.copy(alpha = 0.92f)
                    )
                    val officialUrl = item.sourceHelp.url
                    if (!officialUrl.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { onOpenOfficialUrl(officialUrl) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("scholarship_link_${item.id}"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, helpFg.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = item.sourceHelp.urlLabelAr ?: "فتح الموقع الرسمي",
                                color = helpFg,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = helpFg,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Page counter + status row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                label = if (item.required) "مطلوب" else "اختياري",
                tone = if (item.required) BadgeTone.ALERT_RED else BadgeTone.SOCIAL_BLUE
            )
            Text(
                text = "${pages.size} / ${ScholarshipDocumentEngine.MAX_PAGES_PER_ITEM} صفحات",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (pages.isNotEmpty()) palette.green else palette.muted
            )
        }

        // Thumbnail Strip
        if (pages.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pages.forEachIndexed { pageIndex, page ->
                    PageThumbnailCard(
                        page = page,
                        index = pageIndex,
                        revision = thumbnailRevision,
                        onRotate = { onRotatePage(pageIndex) },
                        onToggleEnhance = { onToggleEnhance(pageIndex) },
                        onDelete = { onDeletePage(pageIndex) }
                    )
                }
            }
        }

        // Camera & Gallery Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onLaunchCamera,
                enabled = canAddMore,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("scholarship_cam_${item.id}"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.border.copy(alpha = 0.55f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    tint = if (canAddMore) palette.ink else palette.muted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "تصوير",
                    color = if (canAddMore) palette.ink else palette.muted,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            OutlinedButton(
                onClick = onLaunchGallery,
                enabled = canAddMore,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("scholarship_gallery_${item.id}"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.border.copy(alpha = 0.55f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    tint = if (canAddMore) palette.ink else palette.muted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "المعرض",
                    color = if (canAddMore) palette.ink else palette.muted,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun PageThumbnailCard(
    page: CapturedPage,
    index: Int,
    revision: Int,
    onRotate: () -> Unit,
    onToggleEnhance: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, page.path, revision) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                BitmapFactory.decodeFile(page.path, opts)
            }.getOrNull()
        }
    }

    val enhanceFilter = remember(page.enhanced) {
        if (page.enhanced) {
            val contrast = 1.18f
            val brightness = 1.05f
            val scale = contrast * brightness
            val translate = (-0.5f * contrast + 0.5f) * 255f
            ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        scale, 0f, 0f, 0f, translate,
                        0f, scale, 0f, 0f, translate,
                        0f, 0f, scale, 0f, translate,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        } else {
            null
        }
    }

    Column(
        modifier = Modifier
            .width(126.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface2)
            .border(
                width = if (page.enhanced) 1.5.dp else 1.dp,
                color = if (page.enhanced) palette.green else palette.border.copy(alpha = 0.35f),
                shape = RoundedCornerShape(14.dp)
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .background(palette.bgTint)
        ) {
            val bmp = bitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "صفحة ${index + 1}",
                    contentScale = ContentScale.Crop,
                    colorFilter = enhanceFilter,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp),
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.62f)
            ) {
                Text(
                    text = "${index + 1}",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            if (page.enhanced) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = palette.green
                ) {
                    Text(
                        text = "تحسين",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onRotate,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.RotateRight,
                    contentDescription = "تدوير 90 درجة",
                    tint = palette.ink,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onToggleEnhance,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoFixHigh,
                    contentDescription = "تحسين المسح الضوئي",
                    tint = if (page.enhanced) palette.green else palette.muted,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "حذف الصفحة",
                    tint = badgeColors(BadgeTone.ALERT_RED).first,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ReadyStageContent(
    pdfs: List<GeneratedScholarshipPdf>,
    onOpenEminha: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenFaq: () -> Unit,
    onPreviewPdf: (GeneratedScholarshipPdf) -> Unit,
    onSharePdf: (GeneratedScholarshipPdf) -> Unit,
    onShareAll: () -> Unit,
    onBackToChecklist: () -> Unit
) {
    val palette = LocalDarajaPalette.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Highlight Ready Banner
        GlassCard(cornerRadius = 24.dp, contentPadding = 18.dp, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TintedIconBadge(
                        icon = Icons.Rounded.CheckCircle,
                        tone = BadgeTone.STUDENT_EMERALD,
                        size = 46.dp,
                        cornerRadius = 14.dp
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "ارفع ملفاتك الآن على موقع منحتي",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink
                        )
                        Text(
                            text = "لديك ${pdfs.size} ملفات PDF منفصلة ومضغوطة (بدون ملف ZIP).",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.muted
                        )
                    }
                }

                // Folder Chip
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surface2
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = palette.green,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = BidiText.ltr(ScholarshipDocumentEngine.EXPORT_FOLDER_DISPLAY),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                    }
                }

                Button(
                    onClick = onOpenEminha,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("scholarship_open_eminha"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.green,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "التوجه لموقع منحتي (progres.mesrs.dz/eminha)",
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenGuide,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("scholarship_open_guide_ready"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = palette.green,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "شرح 9 خطوات",
                            color = palette.ink,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenFaq,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("scholarship_open_faq_ready"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HelpOutline,
                            contentDescription = null,
                            tint = badgeColors(BadgeTone.SOCIAL_BLUE).first,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "الأسئلة الشائعة",
                            color = palette.ink,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Generated PDFs List
        pdfs.forEach { pdf ->
            val sizeLabel = ScholarshipStore.formatFileSize(pdf.fileSizeBytes)
            GlassCard(cornerRadius = 20.dp, contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TintedIconBadge(icon = Icons.Rounded.PictureAsPdf, tone = BadgeTone.STUDENT_EMERALD)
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
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.muted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${pdf.pageCount} صفحات • $sizeLabel",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (pdf.exceededTarget) {
                                    badgeColors(BadgeTone.INCOME_AMBER).first
                                } else {
                                    palette.green
                                }
                            )
                        }
                    }
                    if (pdf.exceededTarget) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = badgeColors(BadgeTone.INCOME_AMBER).second
                        ) {
                            Text(
                                text = "تنبيه: تجاوز هذا الملف الحجم المستهدف قليلاً، يمكنك تقليل الصور وإعادة التوليد.",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = badgeColors(BadgeTone.INCOME_AMBER).first,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onPreviewPdf(pdf) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.border.copy(alpha = 0.5f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = palette.ink,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("معاينة", color = palette.ink, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onSharePdf(pdf) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.green.copy(alpha = 0.45f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                tint = palette.green,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("مشاركة", color = palette.green, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (pdfs.isNotEmpty()) {
            Button(
                onClick = onShareAll,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("scholarship_share_all"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.green,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "مشاركة كل ملفات PDF معاً",
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        OutlinedButton(
            onClick = onBackToChecklist,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("scholarship_back_checklist"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, palette.border.copy(alpha = 0.5f))
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = null,
                tint = palette.ink,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("العودة لقائمة الوثائق", color = palette.ink, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun EminhaGuideSheetContent(onOpenEminha: () -> Unit) {
    val palette = LocalDarajaPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "شرح خطوات موقع منحتي (9 خطوات)",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = palette.ink
        )
        ScholarshipContentData.GUIDE_9_STEPS.forEach { step ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surface2)
                    .padding(12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(palette.green),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = step.number,
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = step.titleAr,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink
                    )
                    Text(
                        text = step.bodyAr,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.muted
                    )
                }
            }
        }
        Button(
            onClick = onOpenEminha,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = palette.green, contentColor = Color.White)
        ) {
            Text("فتح منصة منحتي الآن", fontWeight = FontWeight.ExtraBold)
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun EminhaFaqSheetContent() {
    val palette = LocalDarajaPalette.current
    var expandedIndex by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "الأسئلة الشائعة حول المنحة",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = palette.ink
        )
        ScholarshipContentData.FAQ_ITEMS.forEachIndexed { index, faq ->
            val expanded = expandedIndex == index
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surface2)
                    .clickable { expandedIndex = if (expanded) -1 else index }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = faq.questionAr,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = palette.green
                    )
                }
                AnimatedVisibility(visible = expanded) {
                    Text(
                        text = faq.answerAr,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.muted
                    )
                }
            }
        }
    }
}
