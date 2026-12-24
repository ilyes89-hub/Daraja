package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.scholarship.BadgeTone
import com.example.scholarship.CapturedPage
import com.example.scholarship.DocItemSpec
import com.example.scholarship.GeneratedScholarshipPdf
import com.example.scholarship.ScholarshipContentData
import com.example.scholarship.ScholarshipDocumentEngine
import com.example.scholarship.ScholarshipPdfConverter
import com.example.scholarship.ScholarshipStage
import com.example.scholarship.ScholarshipStore
import com.example.scholarship.ScholarshipWizardState
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalDarajaPalette
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScholarshipScreen(
    studentBirthDate: String? = null,
    onBack: () -> Unit,
    onOpenInAppPortal: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalDarajaPalette.current
    val scope = rememberCoroutineScope()

    // Always open at WIZARD step 1 while preserving all saved answers/pages/PDFs
    var wizardState by remember {
        mutableStateOf(
            ScholarshipStore.loadWizardState(context).copy(
                stage = ScholarshipStage.WIZARD,
                currentStep = 1
            )
        )
    }
    var previousMode by remember { mutableStateOf(ScholarshipStage.WIZARD) }
    var pagesByItem by remember { mutableStateOf(ScholarshipStore.loadItemPages(context)) }
    var generatedPdfs by remember { mutableStateOf(ScholarshipStore.loadGeneratedPdfs(context)) }
    var isBatchConverting by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var expandedHelpItemId by remember { mutableStateOf<String?>(null) }
    var thumbnailRevision by remember { mutableIntStateOf(0) }
    var attachTargetItem by remember { mutableStateOf<DocItemSpec?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    var activeCaptureItemId by remember { mutableStateOf<String?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val autoDetectedOver28 = remember(studentBirthDate) {
        ScholarshipDocumentEngine.isStudentOver28(studentBirthDate)
    }

    fun updateWizard(next: ScholarshipWizardState) {
        wizardState = next
        ScholarshipStore.saveWizardState(context, next)
    }

    fun openOverlayMode(target: ScholarshipStage) {
        if (wizardState.stage != ScholarshipStage.FAQ && wizardState.stage != ScholarshipStage.GUIDE) {
            previousMode = wizardState.stage
        }
        updateWizard(wizardState.copy(stage = target))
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
    val requiredGroups = remember(bundles) { bundles.filter { it.required } }
    val extraBundle = remember { ScholarshipDocumentEngine.extraDocsBundle() }
    val optionalGroups = remember(bundles, extraBundle) {
        bundles.filter { !it.required } + extraBundle
    }
    val allActiveBundles = remember(requiredGroups, optionalGroups) {
        requiredGroups + optionalGroups
    }
    val alerts = remember(wizardState) {
        ScholarshipDocumentEngine.buildAlerts(wizardState)
    }

    val handleBack: () -> Unit = {
        when (wizardState.stage) {
            ScholarshipStage.FAQ, ScholarshipStage.GUIDE -> {
                updateWizard(wizardState.copy(stage = previousMode))
            }
            ScholarshipStage.DONE -> updateWizard(wizardState.copy(stage = ScholarshipStage.BUILDER))
            ScholarshipStage.BUILDER -> updateWizard(wizardState.copy(stage = ScholarshipStage.WIZARD))
            ScholarshipStage.WIZARD -> {
                if (wizardState.currentStep > 1) {
                    updateWizard(wizardState.copy(currentStep = wizardState.currentStep - 1))
                } else {
                    onBack()
                }
            }
        }
    }
    BackHandler(onBack = handleBack)

    fun remainingCapacityFor(itemId: String): Int {
        val itemRemaining = ScholarshipDocumentEngine.MAX_PAGES_PER_ITEM - pagesByItem[itemId].orEmpty().size
        val totalRemaining = ScholarshipDocumentEngine.MAX_TOTAL_PAGES - pagesByItem.values.sumOf { it.size }
        return minOf(itemRemaining, totalRemaining).coerceAtLeast(0)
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
                if (remainingCapacityFor(itemId) <= 0) {
                    statusNotice = "وصلت للحد الأقصى للصور (${ScholarshipDocumentEngine.MAX_PAGES_PER_ITEM} للوثيقة / ${ScholarshipDocumentEngine.MAX_TOTAL_PAGES} للملف)."
                    runCatching { file.delete() }
                    return@launch
                }
                val page = ScholarshipPdfConverter.importPageFile(context, itemId, file)
                if (page != null) {
                    updateItemPages(itemId, pagesByItem[itemId].orEmpty() + page)
                    statusNotice = null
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
                val allowed = remainingCapacityFor(itemId)
                if (allowed <= 0) {
                    statusNotice = "وصلت للحد الأقصى للصور (${ScholarshipDocumentEngine.MAX_PAGES_PER_ITEM} للوثيقة / ${ScholarshipDocumentEngine.MAX_TOTAL_PAGES} للملف)."
                    return@launch
                }
                val current = pagesByItem[itemId].orEmpty().toMutableList()
                var added = 0
                uris.take(allowed).forEach { uri ->
                    val page = ScholarshipPdfConverter.importPageImage(context, itemId, uri)
                    if (page != null) {
                        current.add(page)
                        added++
                    }
                }
                if (added > 0) {
                    updateItemPages(itemId, current)
                    statusNotice = if (uris.size > allowed) {
                        "تمت إضافة $added صور فقط (الحد الأقصى ${ScholarshipDocumentEngine.MAX_PAGES_PER_ITEM} للوثيقة / ${ScholarshipDocumentEngine.MAX_TOTAL_PAGES} للملف)."
                    } else {
                        null
                    }
                }
            }
        }
    }

    fun launchCamera(itemId: String) {
        if (remainingCapacityFor(itemId) <= 0) {
            statusNotice = "وصلت للحد الأقصى للصور (${ScholarshipDocumentEngine.MAX_PAGES_PER_ITEM} للوثيقة / ${ScholarshipDocumentEngine.MAX_TOTAL_PAGES} للملف)."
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
        if (remainingCapacityFor(itemId) <= 0) {
            statusNotice = "وصلت للحد الأقصى للصور (${ScholarshipDocumentEngine.MAX_PAGES_PER_ITEM} للوثيقة / ${ScholarshipDocumentEngine.MAX_TOTAL_PAGES} للملف)."
            return
        }
        activeCaptureItemId = itemId
        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun exportAllBundles() {
        scope.launch {
            isBatchConverting = true
            statusNotice = null
            val freshMap = mutableMapOf<String, GeneratedScholarshipPdf>()
            allActiveBundles.forEach { bundle ->
                val hasPages = bundle.items.any { pagesByItem[it.id].orEmpty().isNotEmpty() }
                if (hasPages) {
                    val pdf = ScholarshipPdfConverter.convertBundleToPdf(
                        context = context,
                        bundle = bundle,
                        pagesByItem = pagesByItem,
                        preset = wizardState.pdfPreset,
                        forceEnhance = wizardState.enhanceScan
                    )
                    if (pdf != null) {
                        freshMap[pdf.bundleId] = pdf
                    }
                }
            }
            isBatchConverting = false
            if (freshMap.isNotEmpty()) {
                generatedPdfs = freshMap
                ScholarshipStore.saveGeneratedPdfs(context, freshMap)
                updateWizard(wizardState.copy(stage = ScholarshipStage.DONE))
            } else {
                statusNotice = "أرفق صورة واحدة على الأقل قبل إنشاء ملفات PDF."
            }
        }
    }

    // Plain non-scrolling Column — MainActivity.kt provides WindowInsets.safeDrawing and verticalScroll
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Unified Clean Header Card per Mode
        GlassCard(cornerRadius = 22.dp, contentPadding = 10.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = handleBack,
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
                        text = when (wizardState.stage) {
                            ScholarshipStage.WIZARD -> "مساعد المنحة الجامعية"
                            ScholarshipStage.BUILDER -> "ملف المنحة (${requiredGroups.size} PDF)"
                            ScholarshipStage.DONE -> "ملفاتك جاهزة ✓"
                            ScholarshipStage.FAQ -> "الأسئلة الشائعة"
                            ScholarshipStage.GUIDE -> "دليل موقع منحتي"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when (wizardState.stage) {
                            ScholarshipStage.WIZARD -> "تحديد ملفك في ${wizardState.totalSteps} خطوات"
                            ScholarshipStage.BUILDER -> "ملفات PDF منفصلة جاهزة لمنحتي"
                            ScholarshipStage.DONE -> "ارفع كل ملف في خانته المطابقة"
                            ScholarshipStage.FAQ -> "10 إجابات سريعة حول E-MINHA"
                            ScholarshipStage.GUIDE -> "9 خطوات لاستعمال progres.mesrs.dz/eminha"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                when (wizardState.stage) {
                    ScholarshipStage.WIZARD -> {
                        IconButton(
                            onClick = { openOverlayMode(ScholarshipStage.GUIDE) },
                            modifier = Modifier.testTag("scholarship_open_guide_top")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = "دليل موقع منحتي",
                                tint = palette.green
                            )
                        }
                        IconButton(
                            onClick = { openOverlayMode(ScholarshipStage.FAQ) },
                            modifier = Modifier.testTag("scholarship_open_faq_top")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HelpOutline,
                                contentDescription = "الأسئلة الشائعة",
                                tint = palette.ink
                            )
                        }
                    }

                    ScholarshipStage.BUILDER, ScholarshipStage.DONE -> {
                        IconButton(
                            onClick = { openOverlayMode(ScholarshipStage.FAQ) },
                            modifier = Modifier.testTag("scholarship_open_faq_top")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HelpOutline,
                                contentDescription = "الأسئلة الشائعة",
                                tint = palette.ink
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    updateWizard(
                                        wizardState.copy(stage = ScholarshipStage.WIZARD, currentStep = 1)
                                    )
                                }
                                .testTag("scholarship_edit_answers"),
                            shape = RoundedCornerShape(999.dp),
                            color = palette.greenSoft
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = palette.green,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "تعديل",
                                    color = palette.green,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                                )
                            }
                        }
                    }

                    ScholarshipStage.FAQ, ScholarshipStage.GUIDE -> {
                        TextButton(
                            onClick = handleBack,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("إغلاق", color = palette.green, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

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
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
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
                                contentDescription = "إغلاق",
                                tint = palette.muted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Compact Portal Shortcut Banner above Wizard & Builder
        if (wizardState.stage == ScholarshipStage.WIZARD || wizardState.stage == ScholarshipStage.BUILDER) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenInAppPortal)
                    .testTag("scholarship_shortcut_portal"),
                shape = RoundedCornerShape(16.dp),
                color = palette.greenSoft,
                border = BorderStroke(1.dp, palette.green.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TintedIconBadge(
                        icon = Icons.Rounded.PhoneAndroid,
                        tone = BadgeTone.STUDENT_EMERALD,
                        size = 34.dp,
                        cornerRadius = 10.dp
                    )
                    Text(
                        text = "لديك ملفاتك جاهزة؟",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.green
                    ) {
                        Text(
                            text = "فتح بوابة منحتي",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Exact 5-Mode Switch
        when (wizardState.stage) {
            ScholarshipStage.WIZARD -> {
                ScholarshipWizardContent(
                    state = wizardState,
                    autoDetectedOver28 = autoDetectedOver28,
                    onUpdateState = { updateWizard(it) },
                    onFinishWizard = { updateWizard(wizardState.copy(stage = ScholarshipStage.BUILDER)) }
                )
            }

            ScholarshipStage.BUILDER -> {
                ScholarshipBuilderContent(
                    wizardState = wizardState,
                    alerts = alerts,
                    requiredGroups = requiredGroups,
                    optionalGroups = optionalGroups,
                    pagesByItem = pagesByItem,
                    expandedHelpItemId = expandedHelpItemId,
                    thumbnailRevision = thumbnailRevision,
                    isBatchConverting = isBatchConverting,
                    onToggleHelp = { itemId ->
                        expandedHelpItemId = if (expandedHelpItemId == itemId) null else itemId
                    },
                    onOpenOfficialUrl = { url -> ScholarshipContentData.openAllowlistedUrl(context, url) },
                    onRequestAttach = { item -> attachTargetItem = item },
                    onRotatePage = { itemId, pageIdx ->
                        val target = pagesByItem[itemId]?.getOrNull(pageIdx) ?: return@ScholarshipBuilderContent
                        scope.launch {
                            if (ScholarshipPdfConverter.rotatePage90Degrees(target.path)) {
                                thumbnailRevision++
                            }
                        }
                    },
                    onDeletePage = { itemId, pageIdx ->
                        val list = pagesByItem[itemId].orEmpty().toMutableList()
                        val removed = list.getOrNull(pageIdx) ?: return@ScholarshipBuilderContent
                        list.removeAt(pageIdx)
                        runCatching { File(removed.path).delete() }
                        updateItemPages(itemId, list)
                    },
                    onSelectPreset = { preset -> updateWizard(wizardState.copy(pdfPreset = preset)) },
                    onToggleEnhance = { updateWizard(wizardState.copy(enhanceScan = !wizardState.enhanceScan)) },
                    onRequestClearAll = { showClearConfirm = true },
                    onExportAll = { exportAllBundles() }
                )
            }

            ScholarshipStage.DONE -> {
                val readyPdfs = remember(allActiveBundles, generatedPdfs) {
                    val ordered = allActiveBundles.mapNotNull { generatedPdfs[it.id] }
                    if (ordered.isNotEmpty()) ordered else generatedPdfs.values.toList()
                }
                ScholarshipDoneContent(
                    pdfs = readyPdfs,
                    onOpenInAppPortal = onOpenInAppPortal,
                    onOpenEminha = { ScholarshipPdfConverter.openEminhaPortal(context) },
                    onOpenGuide = { openOverlayMode(ScholarshipStage.GUIDE) },
                    onPreviewPdf = { pdf -> ScholarshipPdfConverter.previewPdf(context, pdf) },
                    onSharePdf = { pdf -> ScholarshipPdfConverter.shareSinglePdf(context, pdf) },
                    onShareAll = { ScholarshipPdfConverter.shareAllPdfs(context, readyPdfs) }
                )
            }

            ScholarshipStage.FAQ -> {
                ScholarshipFaqContent()
            }

            ScholarshipStage.GUIDE -> {
                ScholarshipGuideContent(
                    onOpenEminha = { ScholarshipPdfConverter.openEminhaPortal(context) }
                )
            }
        }
    }

    // Compact Attach Sheet (Camera / Gallery)
    val targetItem = attachTargetItem
    if (targetItem != null) {
        ModalBottomSheet(
            onDismissRequest = { attachTargetItem = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = targetItem.titleAr,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink
                )
                Text(
                    text = "المرفقات: ${pagesByItem[targetItem.id].orEmpty().size} / ${ScholarshipDocumentEngine.MAX_PAGES_PER_ITEM} صفحات",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = palette.muted
                )
                AttachSourceRow(
                    icon = Icons.Rounded.CameraAlt,
                    label = "التقاط بالكاميرا",
                    subtitle = "صوّر الوثيقة بوضوح",
                    tone = BadgeTone.STUDENT_EMERALD,
                    testTag = "scholarship_sheet_camera",
                    onClick = {
                        attachTargetItem = null
                        launchCamera(targetItem.id)
                    }
                )
                AttachSourceRow(
                    icon = Icons.Rounded.PhotoLibrary,
                    label = "اختيار من المعرض",
                    subtitle = "يمكن اختيار عدة صور معاً",
                    tone = BadgeTone.SOCIAL_BLUE,
                    testTag = "scholarship_sheet_gallery",
                    onClick = {
                        attachTargetItem = null
                        launchGallery(targetItem.id)
                    }
                )
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text("مسح جميع الصور؟", fontWeight = FontWeight.ExtraBold, color = palette.ink)
            },
            text = {
                Text(
                    "سيتم حذف جميع الصور المرفقة وملفات PDF المؤقتة والبدء من جديد مع الاحتفاظ بإجاباتك.",
                    color = palette.muted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        ScholarshipStore.clearAllPagesAndPdfs(context)
                        pagesByItem = emptyMap()
                        generatedPdfs = emptyMap()
                        statusNotice = "تم مسح جميع الصور."
                    }
                ) {
                    Text(
                        "مسح الكل",
                        color = badgeColors(BadgeTone.ALERT_RED).first,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("إلغاء", color = palette.ink, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun AttachSourceRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    subtitle: String,
    tone: BadgeTone,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface2)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TintedIconBadge(icon = icon, tone = tone)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.ink
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = palette.muted
            )
        }
    }
}
