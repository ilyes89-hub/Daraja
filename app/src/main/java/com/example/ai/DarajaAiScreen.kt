package com.example.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.i18n.AppLanguage
import com.example.security.EncryptedAcademicCache
import com.example.timetable.ClassReminderScheduler
import com.example.timetable.CustomTimetableStore
import com.example.ui.components.DarajaGlassCard
import com.example.ui.components.darajaTactile
import com.example.ui.components.rememberReducedMotion
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.viewmodel.DarajaUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun DarajaAiScreen(
    uiState: DarajaUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    toolCallbacks: DarajaAiToolCallbacks = DarajaAiToolCallbacks(),
    bottomNavVisible: Boolean = true,
    onBottomNavVisibilityChange: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val palette = LocalDarajaPalette.current
    val appLang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val encryptedCache = remember(context) { EncryptedAcademicCache(context) }
    var composerFocused by remember { mutableStateOf(false) }
    var chatInteracted by remember { mutableStateOf(false) }

    var prefs by remember { mutableStateOf(DarajaAiStore.loadPreferences(context)) }
    var threads by remember { mutableStateOf(DarajaAiStore.loadThreads(context)) }
    var activeThreadId by remember {
        mutableStateOf(
            threads.firstOrNull()?.id ?: createNewThread(appLang).also { fresh ->
                threads = listOf(fresh)
            }.id
        )
    }
    var hasByokKey by remember { mutableStateOf(!encryptedCache.getAiByokApiKey().isNullOrBlank()) }
    var composerText by remember { mutableStateOf("") }
    var activeStreamJob by remember { mutableStateOf<Job?>(null) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var savedDocs by remember { mutableStateOf(DarajaAiStore.loadDocuments(context)) }
    var isImportingDoc by remember { mutableStateOf(false) }
    var showDocsDialog by remember { mutableStateOf(false) }
    var showPasteTextDialog by remember { mutableStateOf(false) }
    var previewTarget by remember { mutableStateOf<Pair<DarajaAiDocument, Int>?>(null) }
    var attachedImage by remember { mutableStateOf<DarajaAiImageAttachment?>(null) }
    var attachedImageThumb by remember { mutableStateOf<Bitmap?>(null) }
    var studyData by remember { mutableStateOf(DarajaAiStudyStore.load(context)) }
    var showQuizDialog by remember { mutableStateOf(false) }
    var showFlashcardsDialog by remember { mutableStateOf(false) }
    var showToolsDialog by remember { mutableStateOf(false) }
    // Phase D: Vision & OCR Smart Schedule Builder state
    var pendingScheduleExtractAfterPick by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var scheduleDraftEntries by remember { mutableStateOf<List<DraftScheduleEntry>>(emptyList()) }
    var scheduleIsExtracting by remember { mutableStateOf(false) }
    var scheduleErrorNotice by remember { mutableStateOf<String?>(null) }
    var scheduleNeedsTextFallback by remember { mutableStateOf(false) }
    var scheduleSourceImage by remember { mutableStateOf<DarajaAiImageAttachment?>(null) }
    var scheduleRawOcrText by remember { mutableStateOf("") }
    var showBetaNoticeDialog by remember {
        mutableStateOf(!DarajaAiStore.hasSeenBetaNotice(context))
    }

    LaunchedEffect(attachedImage?.id) {
        val prev = attachedImageThumb
        attachedImageThumb = null
        prev?.takeIf { !it.isRecycled }?.recycle()
        val img = attachedImage
        if (img != null) {
            attachedImageThumb = DarajaAiImageProcessor.loadThumbnailBitmap(context, img, maxPx = 220)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            attachedImageThumb?.takeIf { !it.isRecycled }?.recycle()
            attachedImageThumb = null
        }
    }

    val listState = rememberLazyListState()
    val activeThread = threads.firstOrNull { it.id == activeThreadId } ?: threads.firstOrNull()
    val activeDoc = remember(savedDocs, activeThread?.attachedDocId) {
        activeThread?.attachedDocId?.let { id -> savedDocs.firstOrNull { it.id == id } }
    }
    val totalDueCards = remember(studyData) {
        val now = System.currentTimeMillis()
        studyData.decks.sumOf { it.dueCount(now) }
    }
    val messages = activeThread?.messages.orEmpty()
    val isStreaming = activeStreamJob?.isActive == true || messages.any { it.isStreaming }
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val chatAtTop = messages.isEmpty() ||
        (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset <= 12)
    val shouldHideNav = isImeVisible ||
        composerFocused ||
        isStreaming ||
        listState.isScrollInProgress ||
        (chatInteracted && !chatAtTop) ||
        (chatInteracted && messages.isNotEmpty())
    LaunchedEffect(shouldHideNav) {
        onBottomNavVisibilityChange(!shouldHideNav)
    }
    LaunchedEffect(messages.isEmpty(), isImeVisible, composerFocused) {
        if (messages.isEmpty() && !isImeVisible && !composerFocused) {
            chatInteracted = false
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            onBottomNavVisibilityChange(true)
        }
    }

    val academicContext = remember(
        uiState.selectedEnrollment,
        uiState.courseCoefficients,
        uiState.examResults,
        uiState.transcripts,
        uiState.examSchedule,
        uiState.weeklySessions,
        uiState.customTimetableEntries,
        uiState.preferCustomTimetable
    ) {
        DarajaAiContextBuilder.buildAnonymizedContext(uiState)
    }

    fun persistThreads(updated: List<DarajaAiThread>) {
        threads = updated.sortedByDescending { it.updatedAtMs }
        DarajaAiStore.saveThreads(context, threads)
    }

    fun updatePrefs(next: DarajaAiPreferences) {
        prefs = next
        DarajaAiStore.savePreferences(context, next)
    }

    fun clearAttachedImage() {
        val img = attachedImage
        attachedImage = null
        if (img != null) {
            DarajaAiStore.deleteImageFile(context, img.fileName)
        }
    }

    fun attachDocToActiveThread(docId: String?) {
        val targetId = activeThreadId
        val updated = threads.map { t ->
            if (t.id == targetId) t.copy(attachedDocId = docId, updatedAtMs = System.currentTimeMillis())
            else t
        }
        persistThreads(updated)
    }

    fun handleImportResult(result: DocumentImportResult) {
        when (result) {
            is DocumentImportResult.Success -> {
                savedDocs = DarajaAiStore.loadDocuments(context)
                attachDocToActiveThread(result.document.id)
                showDocsDialog = false
                showPasteTextDialog = false
                val msg = if (result.document.isScannedOrUnreadable) {
                    when (appLang) {
                        AppLanguage.ARABIC -> "تم حفظ الملف، لكنه يبدو ممسوحاً ضوئياً (صور فقط)."
                        AppLanguage.FRENCH -> "Fichier ajouté, mais il semble scanné (images uniquement)."
                        AppLanguage.ENGLISH -> "File saved, but it appears scanned/image-only."
                    }
                } else {
                    when (appLang) {
                        AppLanguage.ARABIC -> "تم إرفاق «${result.document.title}» (${result.document.pageCount} ص)"
                        AppLanguage.FRENCH -> "« ${result.document.title} » joint (${result.document.pageCount} p.)"
                        AppLanguage.ENGLISH -> "Attached \"${result.document.title}\" (${result.document.pageCount} p.)"
                    }
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
            is DocumentImportResult.Error -> {
                Toast.makeText(context, result.error.localizedMessage(appLang), Toast.LENGTH_LONG).show()
            }
        }
    }

    fun extractScheduleFromImage(img: DarajaAiImageAttachment) {
        scheduleSourceImage = img
        scheduleDraftEntries = emptyList()
        scheduleErrorNotice = null
        scheduleNeedsTextFallback = false
        scheduleIsExtracting = true
        showScheduleDialog = true
        val byokKey = if (prefs.transportMode == DarajaAiTransportMode.BYOK) {
            encryptedCache.getAiByokApiKey()
        } else null

        scope.launch {
            try {
                val payload = DarajaAiImageProcessor.loadImagePayload(context, img)
                if (payload == null) {
                    scheduleNeedsTextFallback = true
                    scheduleErrorNotice = when (appLang) {
                        AppLanguage.ARABIC -> "تعذر تحميل ملف الصورة للتحليل. يمكنك لصق نص الجدول بدلاً من ذلك."
                        AppLanguage.FRENCH -> "Impossible de charger l'image. Vous pouvez coller le texte du planning."
                        AppLanguage.ENGLISH -> "Could not load the image payload. You can paste timetable text instead."
                    }
                    return@launch
                }
                val prompt = DarajaAiScheduleBuilder.buildScheduleExtractionPrompt(prefs.language)
                val res = DarajaAiTransport.collectCompletion(
                    context = context,
                    messages = listOf(DarajaAiMessage(role = DarajaAiRole.USER, content = prompt)),
                    academicContext = "",
                    preferences = prefs,
                    byokApiKey = byokKey,
                    maxTokens = DarajaAiScheduleBuilder.EXTRACTION_MAX_TOKENS,
                    image = payload,
                    temperature = 0.15,
                    topP = 0.90
                )
                res.fold(
                    onSuccess = { raw ->
                        val parsed = DarajaAiScheduleBuilder.parseDraftScheduleEntries(raw)
                        if (parsed.isEmpty()) {
                            scheduleNeedsTextFallback = true
                            scheduleErrorNotice = when (appLang) {
                                AppLanguage.ARABIC -> "لم يتم العثور على حصص واضحة في الصورة. تأكد من وضوح الصورة أو الصق نص الجدول."
                                AppLanguage.FRENCH -> "Aucune séance lisible détectée. Essayez une photo plus nette ou collez le texte."
                                AppLanguage.ENGLISH -> "No readable timetable sessions were found. Try a clearer photo or paste the text."
                            }
                        } else {
                            scheduleDraftEntries = parsed
                            scheduleErrorNotice = null
                        }
                    },
                    onFailure = { err ->
                        val aiErr = (err as? DarajaAiTransportException)?.aiError
                        scheduleNeedsTextFallback = true
                        scheduleErrorNotice = if (aiErr == DarajaAiError.ImageUnsupported) {
                            when (appLang) {
                                AppLanguage.ARABIC -> "الوضع الحالي (Proxy) لا يدعم قراءة الصور مباشرة. يمكنك تفعيل مفتاح Gemini (BYOK) لقراءة الصور تلقائياً، أو نسخ نص الجدول (مثلاً عبر عدسة Google) ولصقه أدناه."
                                AppLanguage.FRENCH -> "Le mode Proxy actuel ne lit pas directement les images. Utilisez une clé Gemini (BYOK) pour la vision directe, ou collez le texte copié depuis la photo (ex. Google Lens) ci-dessous."
                                AppLanguage.ENGLISH -> "The current Proxy mode does not read images directly. Switch to BYOK Gemini Vision, or copy the text from your photo (e.g. Google Lens) and paste it below."
                            }
                        } else {
                            aiErr?.localizedMessage(appLang) ?: (err.message ?: when (appLang) {
                                AppLanguage.ARABIC -> "تعذر تحليل صورة الجدول."
                                AppLanguage.FRENCH -> "Échec de l'analyse de l'image."
                                AppLanguage.ENGLISH -> "Failed to analyze timetable image."
                            })
                        }
                    }
                )
            } finally {
                scheduleIsExtracting = false
            }
        }
    }

    fun extractScheduleFromText(rawText: String) {
        val clean = rawText.trim()
        if (clean.length < 5) return
        scheduleRawOcrText = clean
        scheduleErrorNotice = null
        scheduleIsExtracting = true
        showScheduleDialog = true
        val byokKey = if (prefs.transportMode == DarajaAiTransportMode.BYOK) {
            encryptedCache.getAiByokApiKey()
        } else null

        scope.launch {
            try {
                val prompt = DarajaAiScheduleBuilder.buildScheduleExtractionPrompt(
                    language = prefs.language,
                    ocrTextOrNull = clean
                )
                val res = DarajaAiTransport.collectCompletion(
                    context = context,
                    messages = listOf(DarajaAiMessage(role = DarajaAiRole.USER, content = prompt)),
                    academicContext = "",
                    preferences = prefs,
                    byokApiKey = byokKey,
                    maxTokens = DarajaAiScheduleBuilder.EXTRACTION_MAX_TOKENS,
                    temperature = 0.15,
                    topP = 0.90
                )
                res.fold(
                    onSuccess = { raw ->
                        val parsed = DarajaAiScheduleBuilder.parseDraftScheduleEntries(raw)
                        if (parsed.isEmpty()) {
                            scheduleNeedsTextFallback = true
                            scheduleErrorNotice = when (appLang) {
                                AppLanguage.ARABIC -> "لم يتم العثور على حصص صالحة في النص. أضف اليوم والوقت (مثال: الأحد 08:30-10:00)."
                                AppLanguage.FRENCH -> "Aucune séance valide trouvée dans le texte. Précisez le jour et l'heure (ex. Dimanche 08:30-10:00)."
                                AppLanguage.ENGLISH -> "No valid sessions found in the text. Include day and time (e.g. Sunday 08:30-10:00)."
                            }
                        } else {
                            scheduleDraftEntries = parsed
                            scheduleNeedsTextFallback = false
                            scheduleErrorNotice = null
                        }
                    },
                    onFailure = { err ->
                        val aiErr = (err as? DarajaAiTransportException)?.aiError
                        scheduleNeedsTextFallback = true
                        scheduleErrorNotice = aiErr?.localizedMessage(appLang) ?: (err.message ?: "Extraction failed")
                    }
                )
            } finally {
                scheduleIsExtracting = false
            }
        }
    }

    fun commitExtractedSchedule(drafts: List<DraftScheduleEntry>, mode: ScheduleSaveMode) {
        val customEntries = drafts.map { it.toCustomEntry() }
        if (customEntries.isEmpty()) return
        var scheduledReminders = 0
        runCatching {
            if (mode == ScheduleSaveMode.REPLACE) {
                toolCallbacks.onReplaceTimetableEntries(customEntries)
                customEntries.forEach { entry ->
                    if (entry.reminderEnabled) {
                        ClassReminderScheduler.schedule(context, entry)
                        scheduledReminders++
                    }
                }
            } else {
                customEntries.forEach { entry ->
                    toolCallbacks.onSaveTimetableEntry(entry)
                    if (entry.reminderEnabled) scheduledReminders++
                }
            }
        }.onSuccess {
            val summary = when (appLang) {
                AppLanguage.ARABIC -> if (mode == ScheduleSaveMode.REPLACE) {
                    "تم استبدال الجدول وحفظ ${customEntries.size} حصة وتفعيل $scheduledReminders تذكير."
                } else {
                    "تمت إضافة ${customEntries.size} حصة للجدول وتفعيل $scheduledReminders تذكير."
                }
                AppLanguage.FRENCH -> if (mode == ScheduleSaveMode.REPLACE) {
                    "Emploi du temps remplacé : ${customEntries.size} séance(s) enregistrée(s), $scheduledReminders rappel(s) planifié(s)."
                } else {
                    "${customEntries.size} séance(s) ajoutée(s), $scheduledReminders rappel(s) planifié(s)."
                }
                AppLanguage.ENGLISH -> if (mode == ScheduleSaveMode.REPLACE) {
                    "Timetable replaced: ${customEntries.size} entries saved, $scheduledReminders reminders scheduled."
                } else {
                    "${customEntries.size} entries saved, $scheduledReminders reminders scheduled."
                }
            }
            Toast.makeText(context, summary, Toast.LENGTH_LONG).show()
            val targetId = activeThreadId
            val now = System.currentTimeMillis()
            val confirmMsg = DarajaAiMessage(
                role = DarajaAiRole.ASSISTANT,
                content = summary,
                createdAtMs = now
            )
            persistThreads(
                threads.map { t ->
                    if (t.id == targetId) {
                        t.copy(updatedAtMs = now, messages = t.messages + confirmMsg)
                    } else t
                }
            )
            showScheduleDialog = false
            scheduleDraftEntries = emptyList()
            scheduleRawOcrText = ""
            scheduleErrorNotice = null
            scheduleNeedsTextFallback = false
            scheduleSourceImage = null
        }.onFailure { err ->
            val failText = err.message ?: when (appLang) {
                AppLanguage.ARABIC -> "تعذر حفظ الجدول."
                AppLanguage.FRENCH -> "Impossible d'enregistrer l'emploi du temps."
                AppLanguage.ENGLISH -> "Failed to save schedule."
            }
            scheduleErrorNotice = failText
            Toast.makeText(context, failText, Toast.LENGTH_LONG).show()
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val shouldExtractSchedule = pendingScheduleExtractAfterPick
        pendingScheduleExtractAfterPick = false
        if (uri == null || isImportingDoc) return@rememberLauncherForActivityResult
        isImportingDoc = true
        scope.launch {
            try {
                val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()
                if (mime.startsWith("image/")) {
                    val img = DarajaAiImageProcessor.importAndCompressImage(context, uri)
                    if (img != null) {
                        clearAttachedImage()
                        attachedImage = img
                        showDocsDialog = false
                        if (shouldExtractSchedule) {
                            extractScheduleFromImage(img)
                        } else {
                            val msg = when (appLang) {
                                AppLanguage.ARABIC -> "تم إرفاق الصورة وجاهزة للتحليل أو استخراج النص."
                                AppLanguage.FRENCH -> "Image jointe et prête pour l'analyse."
                                AppLanguage.ENGLISH -> "Image attached and ready to analyze."
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        val msg = when (appLang) {
                            AppLanguage.ARABIC -> "تعذر قراءة أو ضغط الصورة المختارة."
                            AppLanguage.FRENCH -> "Impossible de lire ou compresser cette image."
                            AppLanguage.ENGLISH -> "Failed to read or compress the selected image."
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    }
                } else {
                    val res = DarajaAiDocumentProcessor.importFromUri(
                        context = context,
                        uri = uri,
                        existingCount = savedDocs.size
                    )
                    handleImportResult(res)
                }
            } finally {
                isImportingDoc = false
            }
        }
    }

    fun openCitationPage(pageNum: Int, preferredSourceName: String?) {
        val targetDoc = when {
            activeDoc != null && (preferredSourceName.isNullOrBlank() || activeDoc.title == preferredSourceName) -> activeDoc
            !preferredSourceName.isNullOrBlank() -> savedDocs.firstOrNull { it.title == preferredSourceName } ?: activeDoc
            else -> activeDoc ?: savedDocs.firstOrNull()
        }
        if (targetDoc != null) {
            previewTarget = targetDoc to pageNum.coerceIn(1, targetDoc.pageCount.coerceAtLeast(1))
        } else {
            val msg = when (appLang) {
                AppLanguage.ARABIC -> "المستند المرجعي غير موجود حالياً."
                AppLanguage.FRENCH -> "Le document source n'est plus disponible."
                AppLanguage.ENGLISH -> "Source document is no longer available."
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    fun stopStreaming() {
        activeStreamJob?.cancel()
        activeStreamJob = null
        val tId = activeThreadId
        val updated = threads.map { t ->
            if (t.id != tId) t
            else t.copy(
                messages = t.messages.map { m ->
                    if (m.isStreaming) m.copy(isStreaming = false) else m
                }
            )
        }
        persistThreads(updated)
    }

    fun startNewThread() {
        stopStreaming()
        val fresh = createNewThread(appLang)
        activeThreadId = fresh.id
        threads = listOf(fresh) + threads
    }

    fun deleteThread(threadId: String) {
        if (threadId == activeThreadId) {
            stopStreaming()
        }
        val remaining = DarajaAiStore.deleteThread(context, threadId)
        if (remaining.isEmpty()) {
            val fresh = createNewThread(appLang)
            threads = listOf(fresh)
            activeThreadId = fresh.id
        } else {
            threads = remaining
            if (activeThreadId == threadId) {
                activeThreadId = remaining.first().id
            }
        }
    }

    fun deleteDocument(doc: DarajaAiDocument) {
        savedDocs = DarajaAiStore.deleteDocument(context, doc.id)
        if (previewTarget?.first?.id == doc.id) {
            previewTarget = null
        }
        val affected = threads.any { it.attachedDocId == doc.id }
        if (affected) {
            persistThreads(
                threads.map { t ->
                    if (t.attachedDocId == doc.id) t.copy(attachedDocId = null) else t
                }
            )
        }
    }

    fun executeToolMessage(targetThreadId: String, messageId: String, action: DarajaAiToolAction) {
        persistThreads(
            threads.map { t ->
                if (t.id != targetThreadId) t
                else t.copy(
                    updatedAtMs = System.currentTimeMillis(),
                    messages = t.messages.map { m ->
                        if (m.id == messageId) m.copy(toolStatus = DarajaAiToolStatus.EXECUTING.code) else m
                    }
                )
            }
        )
        val execResult = DarajaAiToolExecutor.execute(
            context = context,
            action = action,
            uiState = uiState,
            lang = appLang,
            callbacks = toolCallbacks
        )
        val (statusCode, summary) = execResult.fold(
            onSuccess = { DarajaAiToolStatus.SUCCEEDED.code to it },
            onFailure = { DarajaAiToolStatus.FAILED.code to (it.message ?: "Execution failed") }
        )
        persistThreads(
            threads.map { t ->
                if (t.id != targetThreadId) t
                else t.copy(
                    updatedAtMs = System.currentTimeMillis(),
                    messages = t.messages.map { m ->
                        if (m.id == messageId) m.copy(toolStatus = statusCode, toolResultText = summary) else m
                    }
                )
            }
        )
    }

    fun cancelToolMessage(targetThreadId: String, messageId: String) {
        persistThreads(
            threads.map { t ->
                if (t.id != targetThreadId) t
                else t.copy(
                    updatedAtMs = System.currentTimeMillis(),
                    messages = t.messages.map { m ->
                        if (m.id == messageId) m.copy(toolStatus = DarajaAiToolStatus.CANCELLED.code) else m
                    }
                )
            }
        )
    }

    fun enqueueLocalToolAction(userPrompt: String, action: DarajaAiToolAction) {
        val now = System.currentTimeMillis()
        val currentThread = threads.firstOrNull { it.id == activeThreadId } ?: createNewThread(appLang).also {
            activeThreadId = it.id
            threads = listOf(it) + threads
        }
        val targetThreadId = currentThread.id
        val userMsg = DarajaAiMessage(
            role = DarajaAiRole.USER,
            content = userPrompt,
            createdAtMs = now
        )
        val assistantId = UUID.randomUUID().toString()
        val initialStatus = if (action.requiresConfirmation) {
            DarajaAiToolStatus.PENDING_CONFIRMATION.code
        } else {
            DarajaAiToolStatus.EXECUTING.code
        }
        val assistantMsg = DarajaAiMessage(
            id = assistantId,
            role = DarajaAiRole.ASSISTANT,
            content = "",
            createdAtMs = now,
            toolActionJson = action.toJson(),
            toolStatus = initialStatus
        )
        val updatedTitle = if (currentThread.messages.isEmpty()) userPrompt.take(40) else currentThread.title
        composerText = ""
        persistThreads(
            threads.map { t ->
                if (t.id == targetThreadId) {
                    t.copy(title = updatedTitle, updatedAtMs = now, messages = currentThread.messages + userMsg + assistantMsg)
                } else t
            }
        )
        // Read-only local queries and user-entered GPA math execute immediately on-device
        if (!action.requiresConfirmation) {
            executeToolMessage(targetThreadId, assistantId, action)
        }
    }

    fun generateInlineQuiz(
        intent: DarajaAiQuizIntent,
        userDisplayText: String? = null,
        retryReplaceAssistantId: String? = null
    ) {
        if (isStreaming) return
        val now = System.currentTimeMillis()
        val currentThread = threads.firstOrNull { it.id == activeThreadId } ?: createNewThread(appLang).also {
            activeThreadId = it.id
            threads = listOf(it) + threads
        }
        val attachedDocSnapshot = currentThread.attachedDocId?.let { id ->
            savedDocs.firstOrNull { it.id == id }
        }
        val assistantId = UUID.randomUUID().toString()
        val displayPrompt = userDisplayText?.trim()?.takeIf { it.isNotEmpty() } ?: when (appLang) {
            AppLanguage.ARABIC -> "أنشئ ${intent.mode.label(appLang)} (${intent.count} أسئلة • ${intent.difficulty.label(appLang)}) — ${intent.topic}"
            AppLanguage.FRENCH -> "Génère un ${intent.mode.label(appLang)} (${intent.count} questions • ${intent.difficulty.label(appLang)}) — ${intent.topic}"
            AppLanguage.ENGLISH -> "Generate a ${intent.mode.label(appLang)} (${intent.count} questions • ${intent.difficulty.label(appLang)}) — ${intent.topic}"
        }

        val baseMessages: List<DarajaAiMessage>
        val updatedTitle: String
        if (retryReplaceAssistantId != null) {
            val cleaned = currentThread.messages.filterNot { it.id == retryReplaceAssistantId }
            baseMessages = cleaned + DarajaAiMessage(
                id = assistantId,
                role = DarajaAiRole.ASSISTANT,
                content = "",
                createdAtMs = now,
                isStreaming = true,
                quizMode = intent.mode.code,
                quizDifficulty = intent.difficulty.code
            )
            updatedTitle = currentThread.title.ifBlank { displayPrompt.take(40) }
        } else {
            val userMsg = DarajaAiMessage(
                role = DarajaAiRole.USER,
                content = displayPrompt,
                createdAtMs = now
            )
            baseMessages = currentThread.messages + userMsg + DarajaAiMessage(
                id = assistantId,
                role = DarajaAiRole.ASSISTANT,
                content = "",
                createdAtMs = now,
                isStreaming = true,
                quizMode = intent.mode.code,
                quizDifficulty = intent.difficulty.code
            )
            updatedTitle = if (currentThread.messages.isEmpty()) displayPrompt.take(40) else currentThread.title
            composerText = ""
        }

        val targetThreadId = currentThread.id
        persistThreads(
            threads.map { t ->
                if (t.id == targetThreadId) t.copy(title = updatedTitle, updatedAtMs = now, messages = baseMessages) else t
            }
        )

        val prompt = buildPhaseBQuizPrompt(
            intent = intent,
            doc = attachedDocSnapshot,
            language = prefs.language
        )
        val docBlock = if (attachedDocSnapshot != null && !attachedDocSnapshot.isScannedOrUnreadable) {
            val chunks = DarajaAiRag.retrieveRelevantChunks(
                attachedDocSnapshot,
                "quiz qcm summary overview ${intent.topic}"
            )
            if (chunks.isNotEmpty()) {
                DarajaAiRag.buildGroundedDocumentBlock(attachedDocSnapshot, chunks, prefs.language)
            } else ""
        } else ""

        val byokKey = if (prefs.transportMode == DarajaAiTransportMode.BYOK) {
            encryptedCache.getAiByokApiKey()
        } else null

        activeStreamJob = scope.launch {
            var createdSessionId: String? = null
            var errorResult: DarajaAiError? = null
            var fallbackNotice = ""
            try {
                val res = DarajaAiTransport.collectCompletion(
                    context = context,
                    messages = listOf(DarajaAiMessage(role = DarajaAiRole.USER, content = prompt)),
                    academicContext = academicContext,
                    preferences = prefs,
                    byokApiKey = byokKey,
                    maxTokens = DarajaAiTransport.DEFAULT_MAX_TOKENS,
                    documentContext = docBlock
                )
                res.fold(
                    onSuccess = { raw ->
                        val parsed = parseQuizQuestionsFromAi(
                            raw = raw,
                            maxPageNumber = attachedDocSnapshot?.pageCount?.coerceAtLeast(1)
                        )
                        if (parsed.isEmpty()) {
                            errorResult = DarajaAiError.ServerError(
                                detail = when (appLang) {
                                    AppLanguage.ARABIC -> "تعذر قراءة أسئلة الكويز — أعد المحاولة"
                                    AppLanguage.FRENCH -> "Impossible d'analyser le quiz — réessayez"
                                    AppLanguage.ENGLISH -> "Could not parse quiz JSON — please retry"
                                }
                            )
                        } else {
                            val session = DarajaQuizSession(
                                title = intent.topic.ifBlank {
                                    attachedDocSnapshot?.title ?: intent.mode.label(appLang)
                                }.take(56),
                                sourceDocId = attachedDocSnapshot?.id,
                                sourceDocTitle = attachedDocSnapshot?.title,
                                questions = parsed
                            )
                            studyData = DarajaAiStudyStore.upsertQuiz(context, session)
                            createdSessionId = session.id
                            fallbackNotice = ""
                        }
                    },
                    onFailure = { err ->
                        errorResult = (err as? DarajaAiTransportException)?.aiError
                            ?: DarajaAiError.ServerError(detail = err.message)
                    }
                )
            } finally {
                val finalized = threads.map { t ->
                    if (t.id != targetThreadId) t
                    else t.copy(
                        updatedAtMs = System.currentTimeMillis(),
                        messages = t.messages.map { m ->
                            if (m.id == assistantId) {
                                m.copy(
                                    content = fallbackNotice,
                                    isStreaming = false,
                                    error = errorResult,
                                    quizSessionId = createdSessionId,
                                    quizMode = intent.mode.code,
                                    quizDifficulty = intent.difficulty.code
                                )
                            } else m
                        }
                    )
                }
                persistThreads(finalized)
                activeStreamJob = null
            }
        }
    }

    fun sendPrompt(promptText: String, retryReplaceAssistantId: String? = null) {
        val cleanPrompt = promptText.trim()
        if (cleanPrompt.isEmpty() || isStreaming) return
        chatInteracted = true

        // Phase D: Vision / OCR Smart Schedule Builder intent interception
        if (retryReplaceAssistantId == null) {
            val currentImg = attachedImage
            if (DarajaAiScheduleBuilder.detectScheduleBuildIntent(cleanPrompt, currentImg != null)) {
                composerText = ""
                if (currentImg != null) {
                    extractScheduleFromImage(currentImg)
                } else {
                    pendingScheduleExtractAfterPick = true
                    openDocLauncher.launch(arrayOf("image/*"))
                }
                return
            }
        }

        // Phase C: Local-only & confirmation-gated tool intent interception (zero network / zero grade leakage!)
        if (retryReplaceAssistantId == null && attachedImage == null) {
            val localTool = DarajaAiToolParser.detectLocalToolIntent(cleanPrompt)
            if (localTool != null) {
                enqueueLocalToolAction(cleanPrompt, localTool)
                return
            }
        }

        // Natural-language Quiz/QCM intent routing when no image is attached
        if (retryReplaceAssistantId == null && attachedImage == null) {
            val activeDocTitle = (threads.firstOrNull { it.id == activeThreadId }?.attachedDocId)
                ?.let { id -> savedDocs.firstOrNull { it.id == id }?.title }
            val detectedQuiz = detectQuizIntent(cleanPrompt, activeDocTitle, prefs.language)
            if (detectedQuiz != null) {
                generateInlineQuiz(detectedQuiz, userDisplayText = cleanPrompt)
                return
            }
        }

        val now = System.currentTimeMillis()
        val currentThread = threads.firstOrNull { it.id == activeThreadId } ?: createNewThread(appLang).also {
            activeThreadId = it.id
            threads = listOf(it) + threads
        }

        val assistantId = UUID.randomUUID().toString()
        val baseMessages: List<DarajaAiMessage>
        val historyForRequest: List<DarajaAiMessage>
        val updatedTitle: String

        if (retryReplaceAssistantId != null) {
            val cleaned = currentThread.messages.filterNot { it.id == retryReplaceAssistantId }
            val userMsg = cleaned.lastOrNull { it.role == DarajaAiRole.USER }
                ?: DarajaAiMessage(role = DarajaAiRole.USER, content = cleanPrompt, createdAtMs = now)
            historyForRequest = cleaned.filter { it.error == null }
            baseMessages = cleaned + DarajaAiMessage(
                id = assistantId,
                role = DarajaAiRole.ASSISTANT,
                content = "",
                createdAtMs = now,
                isStreaming = true
            )
            updatedTitle = currentThread.title.ifBlank { userMsg.content.take(40) }
        } else {
            val userMsg = DarajaAiMessage(
                role = DarajaAiRole.USER,
                content = cleanPrompt,
                createdAtMs = now
            )
            historyForRequest = (currentThread.messages + userMsg).filter { it.error == null }
            baseMessages = currentThread.messages + userMsg + DarajaAiMessage(
                id = assistantId,
                role = DarajaAiRole.ASSISTANT,
                content = "",
                createdAtMs = now,
                isStreaming = true
            )
            updatedTitle = if (currentThread.messages.isEmpty()) cleanPrompt.take(40) else currentThread.title
            composerText = ""
        }

        val targetThreadId = currentThread.id
        val initialUpdated = threads.map { t ->
            if (t.id == targetThreadId) {
                t.copy(title = updatedTitle, updatedAtMs = now, messages = baseMessages)
            } else t
        }
        persistThreads(initialUpdated)

        val attachedDocSnapshot = currentThread.attachedDocId?.let { id ->
            savedDocs.firstOrNull { it.id == id }
        }
        val documentContext = if (attachedDocSnapshot != null && !attachedDocSnapshot.isScannedOrUnreadable) {
            val relevantChunks = DarajaAiRag.retrieveRelevantChunks(attachedDocSnapshot, cleanPrompt)
            if (relevantChunks.isNotEmpty()) {
                DarajaAiRag.buildGroundedDocumentBlock(
                    doc = attachedDocSnapshot,
                    chunks = relevantChunks,
                    language = prefs.language
                )
            } else ""
        } else ""

        val imageSnapshot = attachedImage
        if (retryReplaceAssistantId == null && imageSnapshot != null) {
            attachedImage = null
        }

        val byokKey = if (prefs.transportMode == DarajaAiTransportMode.BYOK) {
            encryptedCache.getAiByokApiKey()
        } else null

        activeStreamJob = scope.launch {
            val buffer = StringBuilder()
            var finishedWithError: DarajaAiError? = null

            try {
                val imagePayload = imageSnapshot?.let { img ->
                    DarajaAiImageProcessor.loadImagePayload(context, img)
                }
                DarajaAiTransport.streamChat(
                    context = context,
                    messages = historyForRequest,
                    academicContext = academicContext,
                    preferences = prefs,
                    byokApiKey = byokKey,
                    maxTokens = DarajaAiTransport.DEFAULT_MAX_TOKENS,
                    image = imagePayload,
                    documentContext = documentContext
                ).collect { event ->
                    when (event) {
                        is DarajaAiStreamEvent.Delta -> {
                            buffer.append(event.text)
                            val snapshot = buffer.toString()
                            threads = threads.map { t ->
                                if (t.id != targetThreadId) t
                                else t.copy(
                                    updatedAtMs = System.currentTimeMillis(),
                                    messages = t.messages.map { m ->
                                        if (m.id == assistantId) m.copy(content = snapshot, isStreaming = true)
                                        else m
                                    }
                                )
                            }
                        }
                        is DarajaAiStreamEvent.Error -> {
                            finishedWithError = event.error
                        }
                        DarajaAiStreamEvent.Done -> Unit
                    }
                }
            } finally {
                val rawFinal = buffer.toString()
                val (finalContent, emittedTool) = if (finishedWithError == null) {
                    DarajaAiToolParser.extractToolBlock(rawFinal)
                } else {
                    rawFinal to null
                }
                val extractedCitations = if (attachedDocSnapshot != null && !attachedDocSnapshot.isScannedOrUnreadable) {
                    extractCitedPages(finalContent)
                        .filter { it in 1..attachedDocSnapshot.pageCount.coerceAtLeast(1) }
                        .map { page -> DarajaAiCitation(sourceName = attachedDocSnapshot.title, pageNumber = page) }
                } else {
                    emptyList()
                }
                val finalized = threads.map { t ->
                    if (t.id != targetThreadId) t
                    else t.copy(
                        updatedAtMs = System.currentTimeMillis(),
                        messages = t.messages.map { m ->
                            if (m.id == assistantId) {
                                m.copy(
                                    content = finalContent,
                                    citations = extractedCitations,
                                    isStreaming = false,
                                    error = finishedWithError,
                                    toolActionJson = emittedTool?.toJson(),
                                    toolStatus = emittedTool?.let { DarajaAiToolStatus.PENDING_CONFIRMATION.code }
                                )
                            } else m
                        }
                    )
                }
                persistThreads(finalized)
                activeStreamJob = null
            }
        }
    }

    val isNearBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount == 0 || lastVisible >= (info.totalItemsCount - 2)
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty() && isNearBottom) {
            runCatching {
                listState.animateScrollToItem(messages.lastIndex)
            }
        }
    }

    LaunchedEffect(messages.lastOrNull()?.content?.length) {
        if (messages.isNotEmpty() && messages.lastOrNull()?.isStreaming == true && isNearBottom) {
            runCatching {
                listState.scrollToItem(messages.lastIndex)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activeStreamJob?.cancel()
        }
    }

    BackHandler {
        when {
            showBetaNoticeDialog -> {
                DarajaAiStore.markBetaNoticeSeen(context)
                showBetaNoticeDialog = false
            }
            showToolsDialog -> showToolsDialog = false
            showQuizDialog -> showQuizDialog = false
            showFlashcardsDialog -> showFlashcardsDialog = false
            previewTarget != null -> previewTarget = null
            showPasteTextDialog -> showPasteTextDialog = false
            showDocsDialog -> showDocsDialog = false
            showHistoryDialog -> showHistoryDialog = false
            showSettingsDialog -> showSettingsDialog = false
            else -> {
                stopStreaming()
                onBack()
            }
        }
    }

    val reducedMotion = rememberReducedMotion()
    val entranceEase = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
    val headerProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val logoPop = remember { Animatable(if (reducedMotion) 1f else 0.78f) }
    val bodyProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            headerProgress.snapTo(1f)
            logoPop.snapTo(1f)
            bodyProgress.snapTo(1f)
            return@LaunchedEffect
        }
        launch {
            headerProgress.animateTo(1f, tween(420, easing = entranceEase))
        }
        launch {
            logoPop.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium))
        }
        launch {
            delay(70L)
            bodyProgress.animateTo(1f, tween(460, easing = entranceEase))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = palette.bgGradientColors
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .testTag("daraja_ai_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
        ) {
            // Minimal, airy Top Bar: Back + animated DarajaAiLogo + Wordmark + single unified Controls button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val v = headerProgress.value
                        alpha = v
                        translationY = (1f - v) * (-12.dp.toPx())
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.border, RoundedCornerShape(13.dp))
                        .darajaTactile(onClick = {
                            stopStreaming()
                            onBack()
                        })
                        .testTag("ai_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box(
                    modifier = Modifier.graphicsLayer {
                        scaleX = logoPop.value
                        scaleY = logoPop.value
                    }
                ) {
                    DarajaAiLogo(size = 38.dp, animate = true)
                }

                Column(modifier = Modifier.weight(1f)) {
                    DarajaAiWordmark(
                        textColor = palette.ink,
                        isDark = palette.isDark,
                        fontSize = 16.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(palette.green)
                        )
                        Text(
                            text = buildString {
                                append(prefs.language.pillLabel)
                                append(" • ")
                                append(
                                    if (prefs.transportMode == DarajaAiTransportMode.BYOK) {
                                        when (appLang) {
                                            AppLanguage.ARABIC -> "مفتاح خاص"
                                            AppLanguage.FRENCH -> "Clé perso"
                                            AppLanguage.ENGLISH -> "Personal key"
                                        }
                                    } else {
                                        when (appLang) {
                                            AppLanguage.ARABIC -> "جاهز"
                                            AppLanguage.FRENCH -> "Prêt"
                                            AppLanguage.ENGLISH -> "Ready"
                                        }
                                    }
                                )
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp
                            ),
                            color = palette.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Single Unified Controls Button (Language, Study Tools, Conversations, Connection & Privacy)
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                        .darajaTactile(onClick = { showSettingsDialog = true })
                        .testTag("ai_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier
                            .size(20.dp)
                            .align(Alignment.Center)
                    )
                    if (totalDueCards > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(7.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(palette.green)
                        )
                    }
                }
            }

            // Chat Message List / Empty State (maximum vertical breathing room!)
            if (messages.isEmpty()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier.graphicsLayer {
                            val v = bodyProgress.value
                            alpha = v
                            val sc = 0.84f + 0.16f * v
                            scaleX = sc
                            scaleY = sc
                        }
                    ) {
                        DarajaAiLogo(size = 78.dp, animate = true)
                    }

                    DarajaAiWordmark(
                        textColor = palette.ink,
                        isDark = palette.isDark,
                        fontSize = 21.sp,
                        modifier = Modifier.graphicsLayer {
                            val v = bodyProgress.value
                            alpha = v
                            translationY = (1f - v) * 10.dp.toPx()
                        }
                    )

                    Text(
                        text = when (appLang) {
                            AppLanguage.ARABIC -> "كيف أساعدك في دراستك اليوم؟"
                            AppLanguage.FRENCH -> "Comment puis-je vous aider aujourd'hui ?"
                            AppLanguage.ENGLISH -> "How can I help you study today?"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp
                        ),
                        color = palette.ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer {
                            val v = bodyProgress.value
                            alpha = v
                            translationY = (1f - v) * 12.dp.toPx()
                        }
                    )
                    Text(
                        text = when (appLang) {
                            AppLanguage.ARABIC -> "اسأل عن دروسك أو ملفات PDF أو الصور، أو جرّب الكويز والبطاقات من زر الإعدادات."
                            AppLanguage.FRENCH -> "Posez vos questions de cours, importez un PDF ou une image, ou lancez un Quiz depuis les réglages."
                            AppLanguage.ENGLISH -> "Ask about your courses, attach PDFs or images, or open Quiz & Flashcards from controls."
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 21.sp
                        ),
                        color = palette.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(horizontal = 10.dp)
                            .graphicsLayer {
                                val v = bodyProgress.value
                                alpha = v
                                translationY = (1f - v) * 12.dp.toPx()
                            }
                    )

                    val quickPrompts = remember(prefs.language, appLang) {
                        when (prefs.language) {
                            DarajaAiLanguage.AR -> listOf(
                                "تعرّف على تطبيق درجة ✨",
                                "اقترح لي خطة مراجعة سريعة لامتحاناتي القادمة",
                                "اشرح لي الفرق بين المفاهيم الأساسية في تخصصي",
                                "أعطني نصائح فعّالة للحفظ والفهم قبل الامتحان"
                            )
                            DarajaAiLanguage.DZ_DARJA -> listOf(
                                "تعرّف على تطبيق درجة ✨",
                                "عاونّي ننظم المراجعة تاعي للامتحانات الجاية",
                                "فهمني بطريقة ساهلة كيفاش نحضّر لموديل صعيب",
                                "عطيني نصائح باش نركز مليح كي نقرا"
                            )
                            DarajaAiLanguage.FR -> listOf(
                                "Découvrir Daraja ✨",
                                "Propose un plan de révision pour mes prochains examens",
                                "Explique-moi comment réviser efficacement cette semaine",
                                "Quelles méthodes actives pour mieux mémoriser un cours ?"
                            )
                            DarajaAiLanguage.EN -> listOf(
                                "Explore Daraja App ✨",
                                "Build a quick study plan for my upcoming exams",
                                "How can I revise effectively using my weekly timetable?",
                                "Explain active recall and spaced repetition simply"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    quickPrompts.forEachIndexed { idx, suggestion ->
                        val cardAnim = remember(idx, reducedMotion) {
                            Animatable(if (reducedMotion) 1f else 0f)
                        }
                        LaunchedEffect(idx, reducedMotion) {
                            if (reducedMotion) return@LaunchedEffect
                            delay(120L + idx * 55L)
                            cardAnim.animateTo(1f, tween(380, easing = entranceEase))
                        }
                        val suggestionIsRtl = isRtlText(suggestion, prefs.language)
                        CompositionLocalProvider(LocalLayoutDirection provides layoutDirectionFor(suggestionIsRtl)) {
                            DarajaGlassCard(
                                cornerRadius = 18.dp,
                                contentPadding = 14.dp,
                                borderColorOverride = palette.green.copy(alpha = if (idx == 0) 0.42f else 0.2f),
                                onClick = { sendPrompt(suggestion) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        val v = cardAnim.value
                                        alpha = v
                                        translationY = (1f - v) * 14.dp.toPx()
                                        val sc = 0.96f + 0.04f * v
                                        scaleX = sc
                                        scaleY = sc
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = palette.green,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = suggestion,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 14.5.sp,
                                            fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Medium,
                                            textDirection = textDirectionFor(suggestionIsRtl),
                                            textAlign = TextAlign.Start
                                        ),
                                        color = palette.ink,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val v = bodyProgress.value
                                alpha = v
                                translationY = (1f - v) * 14.dp.toPx()
                            }
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            if (msg.role == DarajaAiRole.USER) {
                                UserMessageBubble(
                                    text = msg.content,
                                    fallbackLanguage = prefs.language
                                )
                            } else {
                                val previousUserText = remember(messages, msg.id) {
                                    val idx = messages.indexOfFirst { it.id == msg.id }
                                    if (idx > 0) messages.subList(0, idx).lastOrNull { it.role == DarajaAiRole.USER }?.content
                                    else null
                                }
                                val linkedQuiz = msg.quizSessionId?.let { qId ->
                                    studyData.quizzes.firstOrNull { it.id == qId }
                                }
                                val parsedTool = remember(msg.toolActionJson) {
                                    msg.toolActionJson?.let { DarajaAiToolAction.fromJson(it) }
                                }
                                if (linkedQuiz != null && !msg.isStreaming) {
                                    DarajaAiInlineQuizCard(
                                        session = linkedQuiz,
                                        initialMode = QuizPlayMode.fromCode(msg.quizMode),
                                        difficulty = QuizDifficulty.fromCode(msg.quizDifficulty),
                                        appLang = appLang,
                                        fallbackLanguage = prefs.language,
                                        onScoreRecorded = { updated ->
                                            studyData = DarajaAiStudyStore.upsertQuiz(context, updated)
                                        },
                                        onCitationClick = { pageNum, srcName ->
                                            openCitationPage(pageNum, srcName)
                                        }
                                    )
                                } else if (parsedTool == null || msg.content.isNotBlank() || msg.isStreaming || msg.error != null) {
                                    AssistantMessageBubble(
                                        message = msg,
                                        appLang = appLang,
                                        fallbackLanguage = prefs.language,
                                        canRegenerate = !isStreaming && !previousUserText.isNullOrBlank(),
                                        onCopy = {
                                            copyToClipboard(context, msg.content, appLang)
                                        },
                                        onShare = {
                                            shareAiResponse(context, msg.content, appLang)
                                        },
                                        onRetry = {
                                            if (!previousUserText.isNullOrBlank()) {
                                                if (msg.quizMode != null) {
                                                    val retryIntent = DarajaAiQuizIntent(
                                                        count = 5,
                                                        difficulty = QuizDifficulty.fromCode(msg.quizDifficulty),
                                                        topic = activeDoc?.title ?: previousUserText.take(60),
                                                        mode = QuizPlayMode.fromCode(msg.quizMode)
                                                    )
                                                    generateInlineQuiz(retryIntent, retryReplaceAssistantId = msg.id)
                                                } else {
                                                    sendPrompt(previousUserText, retryReplaceAssistantId = msg.id)
                                                }
                                            }
                                        },
                                        onOpenSettings = { showSettingsDialog = true },
                                        onCitationClick = { pageNum, srcName ->
                                            openCitationPage(pageNum, srcName)
                                        }
                                    )
                                }
                                if (parsedTool != null && !msg.isStreaming) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val tId = activeThread?.id.orEmpty()
                                    DarajaAiToolCard(
                                        action = parsedTool,
                                        status = DarajaAiToolStatus.fromCode(msg.toolStatus),
                                        resultText = msg.toolResultText,
                                        appLang = appLang,
                                        onConfirm = {
                                            if (tId.isNotEmpty()) executeToolMessage(tId, msg.id, parsedTool)
                                        },
                                        onCancel = {
                                            if (tId.isNotEmpty()) cancelToolMessage(tId, msg.id)
                                        },
                                        onRetry = {
                                            if (tId.isNotEmpty()) executeToolMessage(tId, msg.id, parsedTool)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Calm floating jump-to-bottom pill when reading higher up in a long reply
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !isNearBottom,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                    ) {
                        Surface(
                            color = palette.surface.copy(alpha = 0.96f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, palette.green.copy(alpha = 0.35f)),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable {
                                    scope.launch {
                                        runCatching { listState.animateScrollToItem(messages.lastIndex) }
                                    }
                                }
                                .testTag("ai_scroll_to_bottom_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = palette.green,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Composer Bar
            Surface(
                color = palette.surface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, palette.border),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Active Image Pill (thumbnail + one-tap Extract text + remove)
                    if (attachedImage != null) {
                        val imgInfo = attachedImage!!
                        Surface(
                            color = palette.greenSoft,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, palette.green.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 12.dp, top = 10.dp)
                                .testTag("ai_active_image_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val thumb = attachedImageThumb
                                if (thumb != null && !thumb.isRecycled) {
                                    Image(
                                        bitmap = thumb.asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(palette.surface)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Image,
                                            contentDescription = null,
                                            tint = palette.green,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when (appLang) {
                                            AppLanguage.ARABIC -> "صورة مرفقة"
                                            AppLanguage.FRENCH -> "Image jointe"
                                            AppLanguage.ENGLISH -> "Image attached"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${imgInfo.widthPx}×${imgInfo.heightPx} • ${(imgInfo.sizeBytes / 1024L).coerceAtLeast(1L)} KB",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.muted,
                                        maxLines = 1
                                    )
                                }

                                Surface(
                                    color = palette.green,
                                    shape = RoundedCornerShape(99.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .darajaTactile(
                                            enabled = !isStreaming,
                                            onClick = {
                                                sendPrompt(DarajaAiImageProcessor.buildExtractTextPrompt(prefs.language))
                                            }
                                        )
                                        .testTag("ai_extract_image_text_chip")
                                ) {
                                    Text(
                                        text = when (appLang) {
                                            AppLanguage.ARABIC -> "استخراج النص"
                                            AppLanguage.FRENCH -> "Extraire texte"
                                            AppLanguage.ENGLISH -> "Extract text"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        maxLines = 1
                                    )
                                }

                                IconButton(
                                    onClick = { clearAttachedImage() },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = palette.muted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Active Document Pill / Scanned PDF Notice
                    if (activeDoc != null) {
                        if (activeDoc.isScannedOrUnreadable) {
                            Surface(
                                color = palette.dangerSoft,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, top = 10.dp)
                                    .testTag("ai_scanned_doc_banner")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = palette.danger,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = activeDoc.title,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = palette.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = when (appLang) {
                                                    AppLanguage.ARABIC -> "هذا الملف يبدو ممسوحاً ضوئياً (صور فقط). الصق نص الدرس أو استخدم PDF نصياً."
                                                    AppLanguage.FRENCH -> "Ce PDF semble scanné (images uniquement). Collez le texte ou utilisez un PDF textuel."
                                                    AppLanguage.ENGLISH -> "This PDF appears scanned/image-only. Paste the lecture text or use a text-based PDF."
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.danger
                                            )
                                        }
                                        IconButton(
                                            onClick = { attachDocToActiveThread(null) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = null,
                                                tint = palette.muted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(
                                            onClick = { previewTarget = activeDoc to 1 },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Text(
                                                text = when (appLang) {
                                                    AppLanguage.ARABIC -> "معاينة"
                                                    AppLanguage.FRENCH -> "Aperçu"
                                                    AppLanguage.ENGLISH -> "Preview"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = palette.ink
                                            )
                                        }
                                        TextButton(
                                            onClick = { showPasteTextDialog = true },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Text(
                                                text = when (appLang) {
                                                    AppLanguage.ARABIC -> "لصق نص الدرس"
                                                    AppLanguage.FRENCH -> "Coller le texte"
                                                    AppLanguage.ENGLISH -> "Paste text"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = palette.green
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, top = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = palette.greenSoft,
                                    shape = RoundedCornerShape(99.dp),
                                    border = BorderStroke(1.dp, palette.green.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable { previewTarget = activeDoc to 1 }
                                        .testTag("ai_active_doc_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (activeDoc.type == DarajaAiDocType.PDF) {
                                                Icons.Rounded.PictureAsPdf
                                            } else {
                                                Icons.Rounded.Description
                                            },
                                            contentDescription = null,
                                            tint = palette.green,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = activeDoc.title,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Text(
                                            text = "${activeDoc.pageCount}p",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.green
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = null,
                                            tint = palette.muted,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .clickable { attachDocToActiveThread(null) }
                                        )
                                    }
                                }

                                Surface(
                                    color = palette.green,
                                    shape = RoundedCornerShape(99.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .darajaTactile(
                                            enabled = !isStreaming,
                                            onClick = {
                                                sendPrompt(DarajaAiRag.buildSmartSummaryPrompt(activeDoc, prefs.language))
                                            }
                                        )
                                        .testTag("ai_smart_summary_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = when (appLang) {
                                                AppLanguage.ARABIC -> "ملخص ذكي"
                                                AppLanguage.FRENCH -> "Résumé"
                                                AppLanguage.ENGLISH -> "Summary"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Sleek "+" Quick Study Tools Button (Quiz, QCM, Test Me, Practice, Flashcards, PDF/Image)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (activeDoc != null) palette.greenSoft else palette.surface2)
                                .border(
                                    1.dp,
                                    if (activeDoc != null) palette.green.copy(alpha = 0.5f) else palette.border,
                                    RoundedCornerShape(16.dp)
                                )
                                .darajaTactile(
                                    enabled = !isImportingDoc,
                                    onClick = { showToolsDialog = true }
                                )
                                .testTag("ai_composer_tools_button")
                        ) {
                            if (isImportingDoc) {
                                CircularProgressIndicator(
                                    color = palette.green,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = if (activeDoc != null) palette.green else palette.ink,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        val composerIsRtl = remember(composerText, prefs.language) {
                            isRtlText(composerText, prefs.language)
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides layoutDirectionFor(composerIsRtl)) {
                            OutlinedTextField(
                                value = composerText,
                                onValueChange = { composerText = it },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    textDirection = textDirectionFor(composerIsRtl),
                                    textAlign = TextAlign.Start
                                ),
                                placeholder = {
                                    Text(
                                        text = when (appLang) {
                                            AppLanguage.ARABIC -> if (activeDoc != null && !activeDoc.isScannedOrUnreadable) {
                                                "اسأل عن هذا المستند..."
                                            } else {
                                                "اكتب سؤالك الدراسي..."
                                            }
                                            AppLanguage.FRENCH -> if (activeDoc != null && !activeDoc.isScannedOrUnreadable) {
                                                "Question sur ce document..."
                                            } else {
                                                "Posez votre question..."
                                            }
                                            AppLanguage.ENGLISH -> if (activeDoc != null && !activeDoc.isScannedOrUnreadable) {
                                                "Ask about this document..."
                                            } else {
                                                "Ask your study question..."
                                            }
                                        },
                                        color = palette.muted,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            textDirection = textDirectionFor(composerIsRtl),
                                            textAlign = TextAlign.Start
                                        )
                                    )
                                },
                                maxLines = 4,
                                shape = RoundedCornerShape(20.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.green,
                                    unfocusedBorderColor = palette.border,
                                    focusedContainerColor = palette.surface2,
                                    unfocusedContainerColor = palette.surface2,
                                    focusedTextColor = palette.ink,
                                    unfocusedTextColor = palette.ink
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .onFocusChanged { state ->
                                        composerFocused = state.isFocused
                                        if (state.isFocused) chatInteracted = true
                                    }
                                    .testTag("ai_composer_input")
                            )
                        }

                        if (isStreaming) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(palette.danger)
                                    .darajaTactile(onClick = { stopStreaming() })
                                    .testTag("ai_stop_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        } else {
                            val canSend = composerText.isNotBlank() || attachedImage != null
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (canSend) palette.green else palette.greenSoft)
                                    .darajaTactile(
                                        enabled = canSend,
                                        onClick = {
                                            val textToSend = composerText.ifBlank {
                                                DarajaAiImageProcessor.buildExtractTextPrompt(prefs.language)
                                            }
                                            sendPrompt(textToSend)
                                        }
                                    )
                                    .testTag("ai_send_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = null,
                                    tint = if (canSend) Color.White else palette.muted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    val composerNavClearance by animateDpAsState(
                        targetValue = if (bottomNavVisible && !isImeVisible) 90.dp else 0.dp,
                        animationSpec = tween(durationMillis = 300, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
                        label = "ai_composer_nav_clearance"
                    )
                    Spacer(modifier = Modifier.height(composerNavClearance))
                }
            }
        }
    }

    if (showToolsDialog) {
        DarajaAiComposerToolsDialog(
            appLang = appLang,
            activeDocTitle = activeDoc?.takeIf { !it.isScannedOrUnreadable }?.title,
            dueFlashcardsCount = totalDueCards,
            onDismiss = { showToolsDialog = false },
            onLaunchInlineQuiz = { count, difficulty, mode, label ->
                showToolsDialog = false
                val topic = activeDoc?.takeIf { !it.isScannedOrUnreadable }?.title
                    ?: composerText.trim().takeIf { it.length >= 3 }
                    ?: when (appLang) {
                        AppLanguage.ARABIC -> "مراجعة $label"
                        AppLanguage.FRENCH -> "$label de révision"
                        AppLanguage.ENGLISH -> "Study $label"
                    }
                generateInlineQuiz(
                    intent = DarajaAiQuizIntent(
                        count = count,
                        difficulty = difficulty,
                        topic = topic,
                        mode = mode
                    )
                )
            },
            onOpenFlashcards = {
                showToolsDialog = false
                showFlashcardsDialog = true
            },
            onOpenDocs = {
                showToolsDialog = false
                showDocsDialog = true
            },
            onOpenPasteText = {
                showToolsDialog = false
                showPasteTextDialog = true
            },
            onExtractScheduleFromImage = {
                showToolsDialog = false
                val currentImg = attachedImage
                if (currentImg != null) {
                    extractScheduleFromImage(currentImg)
                } else {
                    pendingScheduleExtractAfterPick = true
                    openDocLauncher.launch(arrayOf("image/*"))
                }
            }
        )
    }

    if (showScheduleDialog) {
        val existingCount = remember(showScheduleDialog, uiState.customTimetableEntries) {
            CustomTimetableStore.loadEntries(context).size
        }
        DarajaAiSchedulePreviewDialog(
            appLang = appLang,
            entries = scheduleDraftEntries,
            existingCustomCount = existingCount,
            isExtracting = scheduleIsExtracting,
            isByokVision = prefs.transportMode == DarajaAiTransportMode.BYOK,
            errorNotice = scheduleErrorNotice,
            needsTextFallback = scheduleNeedsTextFallback,
            initialOcrText = scheduleRawOcrText,
            onEntriesChange = { scheduleDraftEntries = it },
            onExtractFromText = { text -> extractScheduleFromText(text) },
            onRetryFromImage = scheduleSourceImage?.let { img ->
                { extractScheduleFromImage(img) }
            },
            onConfirmSave = { drafts, mode -> commitExtractedSchedule(drafts, mode) },
            onDismiss = {
                if (!scheduleIsExtracting) {
                    showScheduleDialog = false
                }
            }
        )
    }

    if (showDocsDialog) {
        DarajaAiDocsManagerDialog(
            documents = savedDocs,
            activeDocId = activeDoc?.id,
            appLang = appLang,
            isImporting = isImportingDoc,
            onDismiss = { showDocsDialog = false },
            onPickFile = {
                openDocLauncher.launch(arrayOf("application/pdf", "text/plain", "image/*"))
            },
            onPickImage = {
                openDocLauncher.launch(arrayOf("image/*"))
            },
            onOpenPasteText = {
                showDocsDialog = false
                showPasteTextDialog = true
            },
            onSelectDoc = { doc ->
                attachDocToActiveThread(doc.id)
                showDocsDialog = false
            },
            onPreviewDoc = { doc, page ->
                previewTarget = doc to page
            },
            onDeleteDoc = { doc -> deleteDocument(doc) }
        )
    }

    if (showQuizDialog) {
        val byokKey = if (prefs.transportMode == DarajaAiTransportMode.BYOK) {
            encryptedCache.getAiByokApiKey()
        } else null
        DarajaAiQuizDialog(
            activeDoc = activeDoc,
            academicContext = academicContext,
            preferences = prefs,
            byokApiKey = byokKey,
            savedQuizzes = studyData.quizzes,
            appLang = appLang,
            onQuizzesChanged = { updatedQuizzes ->
                studyData = studyData.copy(quizzes = updatedQuizzes)
            },
            onOpenCitation = { page, src ->
                showQuizDialog = false
                openCitationPage(page, src)
            },
            onDismiss = { showQuizDialog = false }
        )
    }

    if (showFlashcardsDialog) {
        val byokKey = if (prefs.transportMode == DarajaAiTransportMode.BYOK) {
            encryptedCache.getAiByokApiKey()
        } else null
        DarajaAiFlashcardsDialog(
            activeDoc = activeDoc,
            academicContext = academicContext,
            preferences = prefs,
            byokApiKey = byokKey,
            savedDecks = studyData.decks,
            appLang = appLang,
            onDecksChanged = { updatedDecks ->
                studyData = studyData.copy(decks = updatedDecks)
            },
            onOpenCitation = { page, src ->
                showFlashcardsDialog = false
                openCitationPage(page, src)
            },
            onDismiss = { showFlashcardsDialog = false }
        )
    }

    if (showPasteTextDialog) {
        DarajaAiPasteTextDialog(
            appLang = appLang,
            onDismiss = { showPasteTextDialog = false },
            onSave = { title, rawText ->
                isImportingDoc = true
                scope.launch {
                    try {
                        val res = DarajaAiDocumentProcessor.importFromPastedText(
                            context = context,
                            title = title,
                            rawText = rawText,
                            existingCount = savedDocs.size
                        )
                        handleImportResult(res)
                    } finally {
                        isImportingDoc = false
                    }
                }
            }
        )
    }

    previewTarget?.let { (doc, initialPage) ->
        DarajaAiPagePreviewDialog(
            doc = doc,
            initialPage = initialPage,
            appLang = appLang,
            fallbackLanguage = prefs.language,
            onDismiss = { previewTarget = null }
        )
    }

    if (showHistoryDialog) {
        DarajaAiHistoryDialog(
            threads = threads,
            activeThreadId = activeThreadId,
            appLang = appLang,
            onDismiss = { showHistoryDialog = false },
            onNewThread = {
                startNewThread()
                showHistoryDialog = false
            },
            onSelectThread = { id ->
                stopStreaming()
                activeThreadId = id
                showHistoryDialog = false
            },
            onDeleteThread = { id -> deleteThread(id) }
        )
    }

    if (showSettingsDialog) {
        DarajaAiSettingsDialog(
            preferences = prefs,
            hasSavedByokKey = hasByokKey,
            dueCardsCount = totalDueCards,
            savedDocsCount = savedDocs.size,
            appLang = appLang,
            onDismiss = { showSettingsDialog = false },
            onUpdatePreferences = { updatePrefs(it) },
            onOpenQuiz = {
                showSettingsDialog = false
                showQuizDialog = true
            },
            onOpenFlashcards = {
                showSettingsDialog = false
                showFlashcardsDialog = true
            },
            onOpenDocs = {
                showSettingsDialog = false
                showDocsDialog = true
            },
            onNewThread = {
                showSettingsDialog = false
                startNewThread()
            },
            onOpenHistory = {
                showSettingsDialog = false
                showHistoryDialog = true
            },
            onSaveByokKey = { key ->
                encryptedCache.saveAiByokApiKey(key)
                hasByokKey = !encryptedCache.getAiByokApiKey().isNullOrBlank()
                if (hasByokKey) {
                    updatePrefs(prefs.copy(transportMode = DarajaAiTransportMode.BYOK))
                }
            },
            onClearByokKey = {
                encryptedCache.clearAiByokApiKey()
                hasByokKey = false
                if (prefs.transportMode == DarajaAiTransportMode.BYOK) {
                    updatePrefs(prefs.copy(transportMode = DarajaAiTransportMode.PROXY))
                }
            }
        )
    }

    val noOtherAiDialogOpen = !showSettingsDialog &&
        !showHistoryDialog &&
        !showDocsDialog &&
        !showPasteTextDialog &&
        !showQuizDialog &&
        !showFlashcardsDialog &&
        !showToolsDialog &&
        !showScheduleDialog &&
        previewTarget == null

    if (showBetaNoticeDialog && noOtherAiDialogOpen) {
        DarajaAiBetaNoticeDialog(
            appLang = appLang,
            onAccept = {
                DarajaAiStore.markBetaNoticeSeen(context)
                showBetaNoticeDialog = false
            }
        )
    }
}

@Composable
private fun DarajaAiBetaNoticeDialog(
    appLang: AppLanguage,
    onAccept: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val title = when (appLang) {
        AppLanguage.ARABIC -> "تنبيه — نسخة تجريبية"
        AppLanguage.FRENCH -> "Avis — Version bêta"
        AppLanguage.ENGLISH -> "Notice — Beta Version"
    }
    val body = when (appLang) {
        AppLanguage.ARABIC ->
            "يُرجى العلم أن مساعد Daraja AI لا يزال في مرحلته التجريبية، ويعمل فريق درجة باستمرار على تطويره وتحسين دقته. قد تحتوي بعض الإجابات على أخطاء أو معلومات غير مكتملة، لذا يُنصح دائماً بمراجعة المعلومات الأكاديمية الهامة والتأكد من المصادر الرسمية. ملاحظاتك وتجربتك تساعدنا على جعله أفضل في كل تحديث."
        AppLanguage.FRENCH ->
            "Veuillez noter que l'assistant Daraja AI est encore en version bêta et que l'équipe Daraja travaille continuellement à son amélioration et à sa précision. Certaines réponses peuvent contenir des erreurs ou des informations incomplètes ; il est donc toujours recommandé de vérifier les informations académiques importantes auprès des sources officielles. Vos retours nous aident à l'améliorer à chaque mise à jour."
        AppLanguage.ENGLISH ->
            "Please note that the Daraja AI assistant is still in beta, and the Daraja team is continuously working to improve it and enhance its accuracy. Some responses may contain errors or incomplete information, so it is always recommended to verify important academic details against official sources. Your feedback helps us make it better with every update."
    }
    val buttonText = when (appLang) {
        AppLanguage.ARABIC -> "فهمت، ابدأ التجربة"
        AppLanguage.FRENCH -> "Compris, commencer"
        AppLanguage.ENGLISH -> "Got it, get started"
    }
    val isRtl = appLang == AppLanguage.ARABIC

    Dialog(
        onDismissRequest = onAccept,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = palette.surface.copy(alpha = 1f),
                border = BorderStroke(1.2.dp, palette.green.copy(alpha = 0.28f)),
                tonalElevation = 0.dp,
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 420.dp)
                    .testTag("daraja_ai_beta_notice_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.amberBg)
                            .border(
                                1.dp,
                                palette.amberFg.copy(alpha = 0.28f),
                                RoundedCornerShape(18.dp)
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = palette.amberFg,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        ),
                        color = palette.ink,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            lineHeight = 22.sp
                        ),
                        color = palette.muted,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Button(
                        onClick = onAccept,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.green,
                            contentColor = if (palette.isDark) Color(0xFF041D14) else Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("daraja_ai_beta_notice_accept_button")
                    ) {
                        Text(
                            text = buttonText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UserMessageBubble(
    text: String,
    fallbackLanguage: DarajaAiLanguage
) {
    val palette = LocalDarajaPalette.current
    val isRtl = remember(text, fallbackLanguage) { isRtlText(text, fallbackLanguage) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            color = palette.green,
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = 20.dp,
                bottomEnd = 6.dp
            ),
            modifier = Modifier.widthIn(max = 312.dp)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirectionFor(isRtl)) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.5.sp,
                        lineHeight = 25.sp,
                        textDirection = textDirectionFor(isRtl),
                        textAlign = TextAlign.Start
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp)
                )
            }
        }
    }
}

@Composable
private fun AssistantMessageBubble(
    message: DarajaAiMessage,
    appLang: AppLanguage,
    fallbackLanguage: DarajaAiLanguage,
    canRegenerate: Boolean = true,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onCitationClick: (pageNumber: Int, sourceName: String?) -> Unit
) {
    val palette = LocalDarajaPalette.current
    val appLayoutDirection = LocalLayoutDirection.current
    val bodyInk = if (palette.isDark) Color(0xFFF1F7F4) else Color(0xFF0E1F17)
    val codeBg = if (palette.isDark) Color(0xFF1A3A2E) else Color(0xFFE2EFE9)
    val codeFg = if (palette.isDark) Color(0xFF6EE7B7) else Color(0xFF0A4A31)
    val mathFg = if (palette.isDark) Color(0xFF99F6E4) else Color(0xFF0B5D41)
    val citationBg = if (palette.isDark) Color(0xFF0D4633) else Color(0xFFD5F3E6)
    val citationFg = if (palette.isDark) Color(0xFF6EE7B7) else Color(0xFF065F46)
    val quoteBg = if (palette.isDark) Color(0xFF102A20) else Color(0xFFEBF7F1)
    val defaultSourceName = message.citations.firstOrNull()?.sourceName

    val messageIsRtl = remember(message.content, fallbackLanguage) {
        isRtlText(message.content, fallbackLanguage)
    }
    val blocks = remember(message.content) {
        parseAiMarkdownBlocks(message.content)
    }
    val lastContentBlockIdx = remember(blocks) {
        blocks.indexOfLast { it !is AiMarkdownBlock.Blank }
    }

    val pulseAlpha by rememberInfiniteTransition(label = "ai_cursor").animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ai_cursor_alpha"
    )

    // Free-flow ChatGPT-style reading surface: zero enclosing card, border, or bubble box!
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
                when {
                    message.content.isNotEmpty() -> {
                        CompositionLocalProvider(LocalLayoutDirection provides layoutDirectionFor(messageIsRtl)) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                blocks.forEachIndexed { idx, block ->
                                    val cursor = if (message.isStreaming && idx == lastContentBlockIdx) " ▍" else null
                                    when (block) {
                                        AiMarkdownBlock.Blank -> {
                                            Spacer(modifier = Modifier.height(2.dp))
                                        }
                                        AiMarkdownBlock.Divider -> {
                                            HorizontalDivider(
                                                color = palette.border.copy(alpha = 0.8f),
                                                modifier = Modifier.padding(vertical = 4.dp)
                                            )
                                        }
                                        is AiMarkdownBlock.Blockquote -> {
                                            val blockIsRtl = isRtlText(block.rawText, fallbackLanguage)
                                            CompositionLocalProvider(
                                                LocalLayoutDirection provides layoutDirectionFor(blockIsRtl)
                                            ) {
                                                val formatted = remember(
                                                    block.rawText, codeBg, codeFg, mathFg, citationBg, citationFg, cursor, defaultSourceName
                                                ) {
                                                    formatAiInlineMarkdown(
                                                        raw = block.rawText,
                                                        codeBg = codeBg,
                                                        codeFg = codeFg,
                                                        trailingCursor = cursor,
                                                        mathFg = mathFg,
                                                        citationBg = citationBg,
                                                        citationFg = citationFg,
                                                        onCitationClick = { page -> onCitationClick(page, defaultSourceName) }
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(quoteBg)
                                                        .border(1.dp, palette.green.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                                                        .padding(horizontal = 11.dp, vertical = 9.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(3.dp)
                                                            .height(22.dp)
                                                            .clip(RoundedCornerShape(99.dp))
                                                            .background(palette.green)
                                                    )
                                                    Text(
                                                        text = formatted,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontSize = 15.sp,
                                                            lineHeight = 25.5.sp,
                                                            textDirection = textDirectionFor(blockIsRtl),
                                                            textAlign = TextAlign.Start
                                                        ),
                                                        color = bodyInk,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                        is AiMarkdownBlock.Table -> {
                                            val tableSample = (block.headers + block.rows.flatten()).joinToString(" ")
                                            val tableIsRtl = isRtlText(tableSample, fallbackLanguage)
                                            CompositionLocalProvider(
                                                LocalLayoutDirection provides layoutDirectionFor(tableIsRtl)
                                            ) {
                                                Column(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    if (block.rows.isEmpty()) {
                                                        Surface(
                                                            color = palette.surface2,
                                                            shape = RoundedCornerShape(12.dp),
                                                            border = BorderStroke(1.dp, palette.border),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Text(
                                                                text = block.headers.joinToString("  •  "),
                                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                                    fontSize = 14.5.sp,
                                                                    lineHeight = 22.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    textDirection = textDirectionFor(tableIsRtl),
                                                                    textAlign = TextAlign.Start
                                                                ),
                                                                color = bodyInk,
                                                                modifier = Modifier.padding(10.dp)
                                                            )
                                                        }
                                                    } else {
                                                        block.rows.forEach { rowCells ->
                                                            Surface(
                                                                color = palette.surface2,
                                                                shape = RoundedCornerShape(12.dp),
                                                                border = BorderStroke(1.dp, palette.border),
                                                                modifier = Modifier.fillMaxWidth()
                                                            ) {
                                                                Column(
                                                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                                ) {
                                                                    rowCells.forEachIndexed { colIdx, cell ->
                                                                        val header = block.headers.getOrNull(colIdx).orEmpty()
                                                                        if (cell.isNotBlank()) {
                                                                            val formattedCell = remember(
                                                                                cell, header, codeBg, codeFg, mathFg, citationBg, citationFg, defaultSourceName
                                                                            ) {
                                                                                val lineText = if (header.isNotBlank()) "**$header:** $cell" else cell
                                                                                formatAiInlineMarkdown(
                                                                                    raw = lineText,
                                                                                    codeBg = codeBg,
                                                                                    codeFg = codeFg,
                                                                                    mathFg = mathFg,
                                                                                    citationBg = citationBg,
                                                                                    citationFg = citationFg,
                                                                                    onCitationClick = { page -> onCitationClick(page, defaultSourceName) }
                                                                                )
                                                                            }
                                                                            Text(
                                                                                text = formattedCell,
                                                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                                                    fontSize = 14.5.sp,
                                                                                    lineHeight = 22.sp,
                                                                                    textDirection = textDirectionFor(tableIsRtl),
                                                                                    textAlign = TextAlign.Start
                                                                                ),
                                                                                color = bodyInk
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
                                        is AiMarkdownBlock.Heading -> {
                                            val blockIsRtl = isRtlText(block.rawText, fallbackLanguage)
                                            val headingSize = when {
                                                block.level <= 1 -> 18.sp
                                                block.level == 2 -> 16.5.sp
                                                else -> 15.5.sp
                                            }
                                            val headingLineHeight = when {
                                                block.level <= 1 -> 27.sp
                                                block.level == 2 -> 25.sp
                                                else -> 24.sp
                                            }
                                            CompositionLocalProvider(
                                                LocalLayoutDirection provides layoutDirectionFor(blockIsRtl)
                                            ) {
                                                val formatted = remember(
                                                    block.rawText, codeBg, codeFg, mathFg, citationBg, citationFg, cursor, defaultSourceName
                                                ) {
                                                    formatAiInlineMarkdown(
                                                        raw = block.rawText,
                                                        codeBg = codeBg,
                                                        codeFg = codeFg,
                                                        trailingCursor = cursor,
                                                        mathFg = mathFg,
                                                        citationBg = citationBg,
                                                        citationFg = citationFg,
                                                        onCitationClick = { page -> onCitationClick(page, defaultSourceName) }
                                                    )
                                                }
                                                Text(
                                                    text = formatted,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontSize = headingSize,
                                                        lineHeight = headingLineHeight,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        textDirection = textDirectionFor(blockIsRtl),
                                                        textAlign = TextAlign.Start
                                                    ),
                                                    color = palette.ink,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(top = if (idx > 0) 4.dp else 0.dp)
                                                )
                                            }
                                        }
                                        is AiMarkdownBlock.Bullet -> {
                                            val blockIsRtl = isRtlText(block.rawText, fallbackLanguage)
                                            CompositionLocalProvider(
                                                LocalLayoutDirection provides layoutDirectionFor(blockIsRtl)
                                            ) {
                                                val formatted = remember(
                                                    block.rawText, codeBg, codeFg, mathFg, citationBg, citationFg, cursor, defaultSourceName
                                                ) {
                                                    formatAiInlineMarkdown(
                                                        raw = block.rawText,
                                                        codeBg = codeBg,
                                                        codeFg = codeFg,
                                                        trailingCursor = cursor,
                                                        mathFg = mathFg,
                                                        citationBg = citationBg,
                                                        citationFg = citationFg,
                                                        onCitationClick = { page -> onCitationClick(page, defaultSourceName) }
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.Top,
                                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                                ) {
                                                    Text(
                                                        text = "•",
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontSize = 16.sp,
                                                            lineHeight = 26.sp,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = palette.green
                                                    )
                                                    Text(
                                                        text = formatted,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontSize = 15.5.sp,
                                                            lineHeight = 26.sp,
                                                            textDirection = textDirectionFor(blockIsRtl),
                                                            textAlign = TextAlign.Start
                                                        ),
                                                        color = bodyInk,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                        is AiMarkdownBlock.Numbered -> {
                                            val blockIsRtl = isRtlText(block.rawText, fallbackLanguage)
                                            CompositionLocalProvider(
                                                LocalLayoutDirection provides layoutDirectionFor(blockIsRtl)
                                            ) {
                                                val formatted = remember(
                                                    block.rawText, codeBg, codeFg, mathFg, citationBg, citationFg, cursor, defaultSourceName
                                                ) {
                                                    formatAiInlineMarkdown(
                                                        raw = block.rawText,
                                                        codeBg = codeBg,
                                                        codeFg = codeFg,
                                                        trailingCursor = cursor,
                                                        mathFg = mathFg,
                                                        citationBg = citationBg,
                                                        citationFg = citationFg,
                                                        onCitationClick = { page -> onCitationClick(page, defaultSourceName) }
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.Top,
                                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                                ) {
                                                    Text(
                                                        text = block.marker,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontSize = 15.5.sp,
                                                            lineHeight = 26.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            textDirection = TextDirection.Ltr
                                                        ),
                                                        color = palette.green
                                                    )
                                                    Text(
                                                        text = formatted,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontSize = 15.5.sp,
                                                            lineHeight = 26.sp,
                                                            textDirection = textDirectionFor(blockIsRtl),
                                                            textAlign = TextAlign.Start
                                                        ),
                                                        color = bodyInk,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                        is AiMarkdownBlock.Paragraph -> {
                                            val blockIsRtl = isRtlText(block.rawText, fallbackLanguage)
                                            CompositionLocalProvider(
                                                LocalLayoutDirection provides layoutDirectionFor(blockIsRtl)
                                            ) {
                                                val formatted = remember(
                                                    block.rawText, codeBg, codeFg, mathFg, citationBg, citationFg, cursor, defaultSourceName
                                                ) {
                                                    formatAiInlineMarkdown(
                                                        raw = block.rawText,
                                                        codeBg = codeBg,
                                                        codeFg = codeFg,
                                                        trailingCursor = cursor,
                                                        mathFg = mathFg,
                                                        citationBg = citationBg,
                                                        citationFg = citationFg,
                                                        onCitationClick = { page -> onCitationClick(page, defaultSourceName) }
                                                    )
                                                }
                                                Text(
                                                    text = formatted,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontSize = 15.5.sp,
                                                        lineHeight = 26.sp,
                                                        textDirection = textDirectionFor(blockIsRtl),
                                                        textAlign = TextAlign.Start
                                                    ),
                                                    color = bodyInk,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    message.isStreaming -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .alpha(pulseAlpha)
                                    .clip(CircleShape)
                                    .background(palette.green)
                            )
                            Text(
                                text = when (appLang) {
                                    AppLanguage.ARABIC -> "جاري التفكير..."
                                    AppLanguage.FRENCH -> "Réflexion..."
                                    AppLanguage.ENGLISH -> "Thinking..."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted
                            )
                        }
                    }
                }

                // Compact, ellipsized grouped source citations (no horizontal overflow!)
                if (message.citations.isNotEmpty()) {
                    val grouped = remember(message.citations) {
                        message.citations
                            .groupBy { it.sourceName.orEmpty().trim() }
                            .entries
                            .map { (src, items) ->
                                src to items.mapNotNull { it.pageNumber }.distinct().sorted()
                            }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        grouped.forEach { (src, pages) ->
                            val shortSrc = if (src.length > 16) "${src.take(15).trimEnd()}…" else src
                            val pagePrefix = if (appLang == AppLanguage.ARABIC) "ص. " else "p. "
                            val pageSep = if (appLang == AppLanguage.ARABIC) "، " else ", "
                            val pagesText = when {
                                pages.isEmpty() -> ""
                                pages.size <= 4 -> "$pagePrefix${pages.joinToString(pageSep)}"
                                else -> "$pagePrefix${pages.take(3).joinToString(pageSep)} +${pages.size - 3}"
                            }
                            val label = listOf(shortSrc, pagesText).filter { it.isNotBlank() }.joinToString(" · ")
                            val firstPage = pages.firstOrNull()
                            if (label.isNotBlank()) {
                                Surface(
                                    color = citationBg,
                                    shape = RoundedCornerShape(99.dp),
                                    border = BorderStroke(1.dp, palette.green.copy(alpha = 0.28f)),
                                    modifier = Modifier
                                        .widthIn(max = 260.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable(enabled = firstPage != null) {
                                            if (firstPage != null) {
                                                onCitationClick(firstPage, src.ifBlank { null })
                                            }
                                        }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = citationFg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (message.error != null) {
                    Surface(
                        color = palette.dangerSoft,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = message.error.localizedMessage(appLang),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.danger
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = onRetry,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.5f)),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = palette.danger,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = when (appLang) {
                                            AppLanguage.ARABIC -> "إعادة المحاولة"
                                            AppLanguage.FRENCH -> "Réessayer"
                                            AppLanguage.ENGLISH -> "Retry"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.danger
                                    )
                                }
                                if (message.error is DarajaAiError.InvalidKey || message.error is DarajaAiError.RateLimited) {
                                    TextButton(
                                        onClick = onOpenSettings,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Text(
                                            text = when (appLang) {
                                                AppLanguage.ARABIC -> "الإعدادات"
                                                AppLanguage.FRENCH -> "Paramètres"
                                                AppLanguage.ENGLISH -> "Settings"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.green
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !message.isStreaming && message.content.isNotBlank(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides appLayoutDirection) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onCopy() }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                    .testTag("ai_msg_copy_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = palette.muted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = when (appLang) {
                                        AppLanguage.ARABIC -> "نسخ"
                                        AppLanguage.FRENCH -> "Copier"
                                        AppLanguage.ENGLISH -> "Copy"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = palette.muted
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onShare() }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                    .testTag("ai_msg_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    tint = palette.muted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = when (appLang) {
                                        AppLanguage.ARABIC -> "مشاركة"
                                        AppLanguage.FRENCH -> "Partager"
                                        AppLanguage.ENGLISH -> "Share"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = palette.muted
                                )
                            }
                            if (canRegenerate) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onRetry() }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                        .testTag("ai_msg_regenerate_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = palette.muted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = when (appLang) {
                                            AppLanguage.ARABIC -> "إعادة توليد"
                                            AppLanguage.FRENCH -> "Régénérer"
                                            AppLanguage.ENGLISH -> "Regenerate"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = palette.muted
                                    )
                                }
                            }
                        }
                    }
                }
    }
}

@Composable
private fun DarajaAiHistoryDialog(
    threads: List<DarajaAiThread>,
    activeThreadId: String,
    appLang: AppLanguage,
    onDismiss: () -> Unit,
    onNewThread: () -> Unit,
    onSelectThread: (String) -> Unit,
    onDeleteThread: (String) -> Unit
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
                .widthIn(max = 460.dp)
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
                            AppLanguage.ARABIC -> "سجل المحادثات"
                            AppLanguage.FRENCH -> "Historique"
                            AppLanguage.ENGLISH -> "Conversations"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.muted)
                    }
                }

                Button(
                    onClick = onNewThread,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.green, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("ai_new_thread_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (appLang) {
                            AppLanguage.ARABIC -> "محادثة جديدة"
                            AppLanguage.FRENCH -> "Nouvelle discussion"
                            AppLanguage.ENGLISH -> "New conversation"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                HorizontalDivider(color = palette.border)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 440.dp)
                        .height(260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    threads.forEach { thread ->
                        val active = thread.id == activeThreadId
                        Surface(
                            color = if (active) palette.greenSoft else palette.surface2,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (active) palette.green.copy(alpha = 0.4f) else palette.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectThread(thread.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = thread.title.ifBlank {
                                            when (appLang) {
                                                AppLanguage.ARABIC -> "محادثة جديدة"
                                                AppLanguage.FRENCH -> "Nouvelle discussion"
                                                AppLanguage.ENGLISH -> "New conversation"
                                            }
                                        },
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (active) palette.green else palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${thread.messages.size} " + when (appLang) {
                                            AppLanguage.ARABIC -> "رسالة"
                                            AppLanguage.FRENCH -> "messages"
                                            AppLanguage.ENGLISH -> "messages"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.muted
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteThread(thread.id) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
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

@Composable
private fun DarajaAiSettingsDialog(
    preferences: DarajaAiPreferences,
    hasSavedByokKey: Boolean,
    dueCardsCount: Int,
    savedDocsCount: Int,
    appLang: AppLanguage,
    onDismiss: () -> Unit,
    onUpdatePreferences: (DarajaAiPreferences) -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenDocs: () -> Unit,
    onNewThread: () -> Unit,
    onOpenHistory: () -> Unit,
    onSaveByokKey: (String) -> Unit,
    onClearByokKey: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val scope = rememberCoroutineScope()

    // Strictly use `remember` (never `rememberSaveable`) for API key input.
    var apiKeyInput by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var healthState by remember { mutableStateOf<Boolean?>(null) }
    var checkingHealth by remember { mutableStateOf(false) }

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
                .widthIn(max = 460.dp)
                .testTag("ai_unified_controls_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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
                        DarajaAiLogo(size = 32.dp, animate = false)
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "التحكم والأدوات"
                                AppLanguage.FRENCH -> "Contrôles Daraja AI"
                                AppLanguage.ENGLISH -> "Daraja AI Controls"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.muted)
                    }
                }

                // 1. Response Language Selector
                Text(
                    text = when (appLang) {
                        AppLanguage.ARABIC -> "لغة الرد"
                        AppLanguage.FRENCH -> "Langue des réponses"
                        AppLanguage.ENGLISH -> "Reply Language"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DarajaAiLanguage.entries.forEach { langOption ->
                        val selected = preferences.language == langOption
                        Surface(
                            color = if (selected) palette.green else palette.surface2.copy(alpha = 1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (selected) palette.green else palette.border),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onUpdatePreferences(preferences.copy(language = langOption)) }
                                .testTag("ai_lang_${langOption.code}")
                        ) {
                            Text(
                                text = langOption.pillLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) Color.White else palette.ink,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = palette.border)

                // 2. Study Tools Shortcuts
                Text(
                    text = when (appLang) {
                        AppLanguage.ARABIC -> "أدوات الدراسة"
                        AppLanguage.FRENCH -> "Outils d'étude"
                        AppLanguage.ENGLISH -> "Study Tools"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = palette.surface2.copy(alpha = 1f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.green.copy(alpha = 0.30f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .darajaTactile(onClick = onOpenQuiz)
                            .testTag("ai_quiz_chip")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Quiz, contentDescription = null, tint = palette.green, modifier = Modifier.size(20.dp))
                            Text(
                                text = when (appLang) {
                                    AppLanguage.ARABIC -> "كويز"
                                    AppLanguage.FRENCH -> "Quiz"
                                    AppLanguage.ENGLISH -> "Quiz"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        color = if (dueCardsCount > 0) palette.greenSoft else palette.surface2.copy(alpha = 1f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.green.copy(alpha = if (dueCardsCount > 0) 0.55f else 0.30f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .darajaTactile(onClick = onOpenFlashcards)
                            .testTag("ai_flashcards_chip")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Style, contentDescription = null, tint = palette.green, modifier = Modifier.size(20.dp))
                            Text(
                                text = buildString {
                                    append(
                                        when (appLang) {
                                            AppLanguage.ARABIC -> "بطاقات"
                                            AppLanguage.FRENCH -> "Cartes"
                                            AppLanguage.ENGLISH -> "Cards"
                                        }
                                    )
                                    if (dueCardsCount > 0) append(" ($dueCardsCount)")
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (dueCardsCount > 0) palette.green else palette.ink,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        color = palette.surface2.copy(alpha = 1f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.green.copy(alpha = 0.30f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .darajaTactile(onClick = onOpenDocs)
                            .testTag("ai_controls_docs_chip")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, tint = palette.green, modifier = Modifier.size(20.dp))
                            Text(
                                text = buildString {
                                    append(
                                        when (appLang) {
                                            AppLanguage.ARABIC -> "المستندات"
                                            AppLanguage.FRENCH -> "Docs"
                                            AppLanguage.ENGLISH -> "Docs"
                                        }
                                    )
                                    if (savedDocsCount > 0) append(" ($savedDocsCount)")
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink,
                                maxLines = 1
                            )
                        }
                    }
                }

                // 3. Conversations (New Chat & History)
                Text(
                    text = when (appLang) {
                        AppLanguage.ARABIC -> "المحادثات"
                        AppLanguage.FRENCH -> "Discussions"
                        AppLanguage.ENGLISH -> "Conversations"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onNewThread,
                        shape = RoundedCornerShape(13.dp),
                        border = BorderStroke(1.dp, palette.green.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_controls_new_chat")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.green, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "محادثة جديدة"
                                AppLanguage.FRENCH -> "Nouvelle"
                                AppLanguage.ENGLISH -> "New Chat"
                            },
                            color = palette.green,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenHistory,
                        shape = RoundedCornerShape(13.dp),
                        border = BorderStroke(1.dp, palette.border),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_history_button")
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = palette.ink, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "السجل"
                                AppLanguage.FRENCH -> "Historique"
                                AppLanguage.ENGLISH -> "History"
                            },
                            color = palette.ink,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                }

                HorizontalDivider(color = palette.border)

                // 4. Connection Mode Selector
                Text(
                    text = when (appLang) {
                        AppLanguage.ARABIC -> "مصدر الاتصال"
                        AppLanguage.FRENCH -> "Mode de connexion"
                        AppLanguage.ENGLISH -> "Connection Mode"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        DarajaAiTransportMode.PROXY to when (appLang) {
                            AppLanguage.ARABIC -> "خادم درجة (افتراضي)"
                            AppLanguage.FRENCH -> "Proxy (défaut)"
                            AppLanguage.ENGLISH -> "Proxy (default)"
                        },
                        DarajaAiTransportMode.BYOK to when (appLang) {
                            AppLanguage.ARABIC -> "مفتاح Gemini الخاص"
                            AppLanguage.FRENCH -> "Clé Gemini (BYOK)"
                            AppLanguage.ENGLISH -> "Own Gemini Key"
                        }
                    ).forEach { (mode, label) ->
                        val active = preferences.transportMode == mode
                        Surface(
                            color = if (active) palette.greenSoft else palette.surface2,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, if (active) palette.green else palette.border),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onUpdatePreferences(preferences.copy(transportMode = mode)) }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (active) palette.green else palette.ink,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                            )
                        }
                    }
                }

                // Live Proxy Health Check
                Surface(
                    color = palette.surface2,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (appLang) {
                                    AppLanguage.ARABIC -> "حالة خادم درجة"
                                    AppLanguage.FRENCH -> "Statut du proxy"
                                    AppLanguage.ENGLISH -> "Proxy Health"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            Text(
                                text = when {
                                    checkingHealth -> when (appLang) {
                                        AppLanguage.ARABIC -> "جارٍ الفحص..."
                                        AppLanguage.FRENCH -> "Vérification..."
                                        AppLanguage.ENGLISH -> "Checking..."
                                    }
                                    healthState == true -> when (appLang) {
                                        AppLanguage.ARABIC -> "متصل وجاهز"
                                        AppLanguage.FRENCH -> "En ligne"
                                        AppLanguage.ENGLISH -> "Online & ready"
                                    }
                                    healthState == false -> when (appLang) {
                                        AppLanguage.ARABIC -> "غير متاح حالياً"
                                        AppLanguage.FRENCH -> "Indisponible"
                                        AppLanguage.ENGLISH -> "Unavailable"
                                    }
                                    else -> "daraja-ai-proxy"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when (healthState) {
                                    true -> palette.green
                                    false -> palette.danger
                                    null -> palette.muted
                                }
                            )
                        }
                        if (checkingHealth) {
                            CircularProgressIndicator(
                                color = palette.green,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            TextButton(
                                onClick = {
                                    checkingHealth = true
                                    scope.launch {
                                        healthState = DarajaAiTransport.checkProxyHealth()
                                        checkingHealth = false
                                    }
                                }
                            ) {
                                Text(
                                    text = when (appLang) {
                                        AppLanguage.ARABIC -> "فحص"
                                        AppLanguage.FRENCH -> "Tester"
                                        AppLanguage.ENGLISH -> "Check"
                                    },
                                    color = palette.green,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Preserve scientific terms toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = when (appLang) {
                            AppLanguage.ARABIC -> "إبقاء المصطلحات العلمية بلغتها الأصلية"
                            AppLanguage.FRENCH -> "Garder les termes scientifiques d'origine"
                            AppLanguage.ENGLISH -> "Keep scientific terms in original language"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.ink,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = preferences.preserveScientificTerms,
                        onCheckedChange = { onUpdatePreferences(preferences.copy(preserveScientificTerms = it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = palette.green
                        )
                    )
                }

                HorizontalDivider(color = palette.border)

                // Optional Encrypted BYOK Gemini API Key
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Key, contentDescription = null, tint = palette.green, modifier = Modifier.size(18.dp))
                    Text(
                        text = when (appLang) {
                            AppLanguage.ARABIC -> "مفتاح Gemini الخاص (اختياري ومشفّر محلياً)"
                            AppLanguage.FRENCH -> "Clé Gemini personnelle (chiffrée)"
                            AppLanguage.ENGLISH -> "Personal Gemini Key (encrypted locally)"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink
                    )
                }

                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    placeholder = {
                        Text(
                            text = if (hasSavedByokKey) "••••••••••••••••" else "AIza...",
                            color = palette.muted
                        )
                    },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = palette.muted
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_byok_key_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (apiKeyInput.isNotBlank()) {
                                onSaveByokKey(apiKeyInput)
                                apiKeyInput = ""
                            }
                        },
                        enabled = apiKeyInput.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.green, contentColor = Color.White),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "حفظ مشفّر"
                                AppLanguage.FRENCH -> "Enregistrer"
                                AppLanguage.ENGLISH -> "Save Key"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (hasSavedByokKey) {
                        OutlinedButton(
                            onClick = {
                                onClearByokKey()
                                apiKeyInput = ""
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = when (appLang) {
                                    AppLanguage.ARABIC -> "حذف المفتاح"
                                    AppLanguage.FRENCH -> "Supprimer"
                                    AppLanguage.ENGLISH -> "Clear Key"
                                },
                                color = palette.danger,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Privacy Guarantee Card
                Surface(
                    color = palette.greenSoft.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = palette.green,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "الخصوصية: لا يُرسل أبداً اسمك أو رقم تسجيلك أو كلمة مرورك أو رموز جلستك. يُرسل فقط سياق دراسي مجهول الهوية (الشعبة، المقاييس، الامتحانات والجدول)."
                                AppLanguage.FRENCH -> "Confidentialité : votre nom, matricule, mot de passe et jetons ne sont jamais envoyés. Seul un contexte d'étude anonymisé est partagé."
                                AppLanguage.ENGLISH -> "Privacy: your name, registration number, password, and session tokens are never sent. Only anonymized academic context is used."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.ink
                        )
                    }
                }
            }
        }
    }
}

private fun createNewThread(appLang: AppLanguage): DarajaAiThread {
    val defaultTitle = when (appLang) {
        AppLanguage.ARABIC -> "محادثة جديدة"
        AppLanguage.FRENCH -> "Nouvelle discussion"
        AppLanguage.ENGLISH -> "New conversation"
    }
    return DarajaAiThread(title = defaultTitle)
}

private fun copyToClipboard(context: Context, text: String, appLang: AppLanguage) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Daraja AI", text))
    val msg = when (appLang) {
        AppLanguage.ARABIC -> "تم نسخ الرد"
        AppLanguage.FRENCH -> "Réponse copiée"
        AppLanguage.ENGLISH -> "Response copied"
    }
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
}

private fun shareAiResponse(context: Context, text: String, appLang: AppLanguage) {
    if (text.isBlank()) return
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooserTitle = when (appLang) {
        AppLanguage.ARABIC -> "مشاركة الرد"
        AppLanguage.FRENCH -> "Partager la réponse"
        AppLanguage.ENGLISH -> "Share response"
    }
    runCatching {
        context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
    }
}
