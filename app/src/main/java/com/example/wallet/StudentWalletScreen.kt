package com.example.wallet

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.R
import com.example.i18n.AppLanguage
import com.example.security.BiometricLockHelper
import com.example.ui.components.Daraja3DPngIcon
import com.example.ui.components.darajaTactileScale
import com.example.ui.components.rememberDarajaTactileController
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.viewmodel.DarajaUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Standalone, offline, locally encrypted Student Document Wallet (`خزنة وثائق الطالب`).
 *
 * Security invariants:
 * - Mounted outside any `verticalScroll` container.
 * - Enables `WindowManager.LayoutParams.FLAG_SECURE` while visible and restores previous flag on exit.
 * - Reuses existing `BiometricLockHelper` and app PIN verification (`onVerifyPin`) with zero duplicated
 *   PIN storage and strictly `remember` (never `rememberSaveable`) for PIN input.
 * - Cleans up decrypted viewer/share temp files on `ON_RESUME` and `onDispose`.
 */
@Composable
fun StudentWalletScreen(
    uiState: DarajaUiState,
    onVerifyPin: (String) -> Boolean,
    onBack: () -> Unit,
    bottomNavVisible: Boolean = true,
    onBottomNavVisibilityChange: (Boolean) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var walletPickerActive by remember { mutableStateOf(false) }

    val hasSystemLock = uiState.isBiometricLockEnabled || uiState.isPinConfigured
    var lockRequired by remember {
        mutableStateOf(StudentWalletStore.isLockRequired(context, hasSystemLock))
    }
    var isUnlocked by remember {
        mutableStateOf(!lockRequired || !hasSystemLock)
    }

    var documents by remember { mutableStateOf<List<WalletDocument>>(emptyList()) }
    var isLoadingDocs by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<WalletDocumentCategory?>(null) }

    var pendingImport by remember { mutableStateOf<WalletPendingImport?>(null) }
    var editingDoc by remember { mutableStateOf<WalletDocument?>(null) }
    var viewingDoc by remember { mutableStateOf<WalletDocument?>(null) }
    var deletingDoc by remember { mutableStateOf<WalletDocument?>(null) }
    var showNoLockDialog by remember { mutableStateOf(false) }
    var bannerError by remember { mutableStateOf<String?>(null) }
    var bannerSuccess by remember { mutableStateOf<String?>(null) }

    // Smooth interaction-based auto-hide for the floating bottom navigation bar
    val walletAtTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset <= 24
    val shouldHideNav = isUnlocked && (
        listState.isScrollInProgress ||
            !walletAtTop ||
            walletPickerActive ||
            pendingImport != null ||
            viewingDoc != null ||
            editingDoc != null ||
            deletingDoc != null
        )
    LaunchedEffect(shouldHideNav) {
        onBottomNavVisibilityChange(!shouldHideNav)
    }
    DisposableEffect(Unit) {
        onDispose {
            onBottomNavVisibilityChange(true)
        }
    }

    // Enforce FLAG_SECURE while the Wallet screen is visible; restore prior setting on exit.
    DisposableEffect(activity, uiState.screenshotProtectionEnabled) {
        val window = activity?.window
        window?.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        onDispose {
            if (!uiState.screenshotProtectionEnabled) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            StudentWalletStore.cleanupTempFiles(context)
        }
    }

    // Wipe temporary decrypted share files whenever the user returns from a share sheet.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                StudentWalletStore.cleanupTempFiles(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(isUnlocked) {
        if (isUnlocked) {
            isLoadingDocs = true
            documents = StudentWalletStore.loadDocuments(context)
            isLoadingDocs = false
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        walletPickerActive = false
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            bannerError = null
            when (val res = StudentWalletStore.inspectPendingImport(context, uri)) {
                is WalletResult.Success -> pendingImport = res.data
                is WalletResult.Failure -> bannerError = res.error.message(lang)
            }
        }
    }

    val defaultYear = uiState.selectedEnrollment?.anneeAcademiqueCode?.takeIf { it.isNotBlank() }
        ?: uiState.currentAcademicYear?.code.orEmpty()

    fun shareDocument(doc: WalletDocument) {
        scope.launch {
            bannerError = null
            when (val res = StudentWalletStore.prepareShareUri(context, doc)) {
                is WalletResult.Success -> {
                    val (uri, mime) = res.data
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = mime
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_TITLE, doc.title)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(
                        sendIntent,
                        when (lang) {
                            AppLanguage.ARABIC -> "مشاركة الوثيقة"
                            AppLanguage.FRENCH -> "Partager le document"
                            AppLanguage.ENGLISH -> "Share document"
                        }
                    )
                    runCatching { context.startActivity(chooser) }.onFailure {
                        bannerError = when (lang) {
                            AppLanguage.ARABIC -> "تعذر فتح قائمة المشاركة"
                            AppLanguage.FRENCH -> "Impossible d'ouvrir le partage"
                            AppLanguage.ENGLISH -> "Could not open share sheet"
                        }
                    }
                }
                is WalletResult.Failure -> bannerError = res.error.message(lang)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        if (!isUnlocked && hasSystemLock) {
            WalletLockGate(
                activity = activity,
                isBiometricEnabled = uiState.isBiometricLockEnabled,
                isPinConfigured = uiState.isPinConfigured,
                pinFailedAttempts = uiState.pinFailedAttempts,
                pinLockoutUntilMs = uiState.pinLockoutUntilMs,
                onVerifyPin = onVerifyPin,
                onUnlocked = { isUnlocked = true },
                onBack = onBack
            )
            return@Box
        }

        val totalSizeBytes = remember(documents) { documents.sumOf { it.sizeBytes } }
        val totalSizeText = remember(totalSizeBytes) {
            when {
                totalSizeBytes >= 1024L * 1024L ->
                    String.format(Locale.US, "%.1f MB", totalSizeBytes / (1024.0 * 1024.0))
                totalSizeBytes >= 1024L ->
                    String.format(Locale.US, "%.0f KB", totalSizeBytes / 1024.0)
                else -> "0 KB"
            }
        }

        val categoryCounts = remember(documents) {
            documents.groupingBy { it.category }.eachCount()
        }

        val pinnedDocs = remember(documents) {
            documents.filter { it.isPinned }
        }

        val filteredDocs = remember(documents, searchQuery, selectedCategory) {
            val q = searchQuery.trim().lowercase(Locale.ROOT)
            documents.filter { doc ->
                val matchesCat = selectedCategory == null || doc.category == selectedCategory
                val matchesQuery = q.isEmpty() ||
                    doc.title.lowercase(Locale.ROOT).contains(q) ||
                    doc.academicYear.lowercase(Locale.ROOT).contains(q) ||
                    doc.notes.lowercase(Locale.ROOT).contains(q) ||
                    doc.category.label(lang).lowercase(Locale.ROOT).contains(q)
                matchesCat && matchesQuery
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surface)
                        .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(14.dp))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Daraja3DPngIcon(resId = R.drawable.ic_3d_security, size = 36.dp)

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "خزنة الوثائق"
                            AppLanguage.FRENCH -> "Coffre documents"
                            AppLanguage.ENGLISH -> "Document Wallet"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = palette.green,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.ARABIC -> "مشفر محلياً AES-256 • بدون إنترنت"
                                AppLanguage.FRENCH -> "Chiffré AES-256 local • Hors-ligne"
                                AppLanguage.ENGLISH -> "Local AES-256 • Offline only"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.green,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = {
                        if (!hasSystemLock) {
                            showNoLockDialog = true
                        } else {
                            val next = !lockRequired
                            lockRequired = next
                            StudentWalletStore.setLockRequired(context, next)
                            bannerSuccess = when (lang) {
                                AppLanguage.ARABIC -> if (next) "تم تفعيل قفل الخزنة" else "تم إيقاف قفل الخزنة"
                                AppLanguage.FRENCH -> if (next) "Verrouillage du coffre activé" else "Verrouillage désactivé"
                                AppLanguage.ENGLISH -> if (next) "Wallet lock enabled" else "Wallet lock disabled"
                            }
                        }
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (lockRequired && hasSystemLock) palette.greenSoft else palette.surface)
                        .border(
                            BorderStroke(
                                1.dp,
                                if (lockRequired && hasSystemLock) palette.green.copy(alpha = 0.45f) else palette.border
                            ),
                            RoundedCornerShape(13.dp)
                        )
                ) {
                    Icon(
                        imageVector = if (lockRequired && hasSystemLock) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint = if (lockRequired && hasSystemLock) palette.green else palette.muted,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = { openDocumentLauncher.launch(arrayOf("application/pdf", "image/*")) },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(palette.green)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            // Status banners
            bannerError?.let { msg ->
                WalletInlineBanner(
                    text = msg,
                    isError = true,
                    onDismiss = { bannerError = null },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            bannerSuccess?.let { msg ->
                WalletInlineBanner(
                    text = msg,
                    isError = false,
                    onDismiss = { bannerSuccess = null },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            // Storage summary strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surface)
                    .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${documents.size} / ${StudentWalletLimits.MAX_DOCUMENTS} " + when (lang) {
                        AppLanguage.ARABIC -> "وثيقة محفوظة"
                        AppLanguage.FRENCH -> "documents"
                        AppLanguage.ENGLISH -> "documents"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink
                )
                Text(
                    text = "$totalSizeText • ${
                        when (lang) {
                            AppLanguage.ARABIC -> "لقطات الشاشة محجوبة"
                            AppLanguage.FRENCH -> "Captures bloquées"
                            AppLanguage.ENGLISH -> "Screenshots blocked"
                        }
                    }",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted
                )
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        when (lang) {
                            AppLanguage.ARABIC -> "ابحث بالاسم، السنة، أو الملاحظة..."
                            AppLanguage.FRENCH -> "Rechercher par titre, année, note..."
                            AppLanguage.ENGLISH -> "Search title, year, or note..."
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = palette.muted
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = palette.muted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.green,
                    unfocusedBorderColor = palette.border,
                    focusedContainerColor = palette.surface,
                    unfocusedContainerColor = palette.surface,
                    focusedTextColor = palette.ink,
                    unfocusedTextColor = palette.ink,
                    cursorColor = palette.green
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )

            // Category Filter Chips with counts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WalletFilterChip(
                    label = when (lang) {
                        AppLanguage.ARABIC -> "الكل (${documents.size})"
                        AppLanguage.FRENCH -> "Tout (${documents.size})"
                        AppLanguage.ENGLISH -> "All (${documents.size})"
                    },
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null }
                )
                WalletDocumentCategory.entries.forEach { cat ->
                    val count = categoryCounts[cat] ?: 0
                    WalletFilterChip(
                        label = "${cat.label(lang)} ($count)",
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat }
                    )
                }
            }

            // Document list
            if (isLoadingDocs) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    CircularProgressIndicator(color = palette.green)
                }
            } else {
                val walletAnimEase = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
                val listBottomPad by animateDpAsState(
                    targetValue = if (bottomNavVisible) 174.dp else 96.dp,
                    animationSpec = tween(durationMillis = 300, easing = walletAnimEase),
                    label = "wallet_list_bottom_pad"
                )
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = listBottomPad
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (pinnedDocs.isNotEmpty() && selectedCategory == null && searchQuery.isBlank()) {
                        item(key = "pinned_strip") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = null,
                                        tint = palette.green,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.ARABIC -> "وصول سريع (مثبّت)"
                                            AppLanguage.FRENCH -> "Accès rapide (épinglés)"
                                            AppLanguage.ENGLISH -> "Pinned quick access"
                                        },
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pinnedDocs.forEach { pDoc ->
                                        PinnedWalletTile(
                                            doc = pDoc,
                                            onClick = { viewingDoc = pDoc }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (filteredDocs.isEmpty()) {
                        item(key = "empty_state") {
                            WalletEmptyState(
                                hasAnyDocs = documents.isNotEmpty(),
                                onAddClick = {
                                    walletPickerActive = true
                                    openDocumentLauncher.launch(arrayOf("application/pdf", "image/*"))
                                }
                            )
                        }
                    } else {
                        items(filteredDocs, key = { it.id }) { doc ->
                            WalletDocumentCard(
                                doc = doc,
                                onPreview = { viewingDoc = doc },
                                onShare = { shareDocument(doc) },
                                onEdit = { editingDoc = doc },
                                onDelete = { deletingDoc = doc },
                                onTogglePin = {
                                    scope.launch {
                                        when (
                                            val res = StudentWalletStore.updateDocumentMetadata(
                                                context,
                                                doc.copy(isPinned = !doc.isPinned)
                                            )
                                        ) {
                                            is WalletResult.Success -> documents = res.data
                                            is WalletResult.Failure -> bannerError = res.error.message(lang)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Bottom-end Floating Add button (glides smoothly above/below floating bottom nav)
        val fabBottomPad by animateDpAsState(
            targetValue = if (bottomNavVisible) 98.dp else 20.dp,
            animationSpec = tween(durationMillis = 300, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
            label = "wallet_fab_bottom_pad"
        )
        FloatingActionButton(
            onClick = {
                walletPickerActive = true
                openDocumentLauncher.launch(arrayOf("application/pdf", "image/*"))
            },
            containerColor = palette.green,
            contentColor = Color.White,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = fabBottomPad)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = when (lang) {
                    AppLanguage.ARABIC -> "إضافة وثيقة"
                    AppLanguage.FRENCH -> "Ajouter un document"
                    AppLanguage.ENGLISH -> "Add document"
                }
            )
        }
    }

    // Add Metadata Dialog
    pendingImport?.let { pending ->
        val sizeStr = if (pending.estimatedSizeBytes > 0) {
            if (pending.estimatedSizeBytes >= 1024L * 1024L) {
                String.format(Locale.US, "%.1f MB", pending.estimatedSizeBytes / (1024.0 * 1024.0))
            } else {
                String.format(Locale.US, "%.0f KB", pending.estimatedSizeBytes / 1024.0)
            }
        } else ""
        val typeLabel = if (pending.mimeType == "application/pdf") {
            "PDF • ${pending.pageCount} p."
        } else {
            when (lang) {
                AppLanguage.ARABIC -> "صورة"
                AppLanguage.FRENCH -> "Image"
                AppLanguage.ENGLISH -> "Image"
            }
        }
        val summary = listOf(typeLabel, sizeStr).filter { it.isNotEmpty() }.joinToString(" • ")

        WalletMetadataDialog(
            initialTitle = pending.suggestedTitle,
            initialCategory = WalletDocumentCategory.OTHER,
            initialYear = defaultYear,
            initialNotes = "",
            initialPinned = false,
            initialExpiryIso = "",
            isEditing = false,
            isSaving = isSaving,
            fileSummary = summary,
            onDismiss = { if (!isSaving) pendingImport = null },
            onConfirm = { title, cat, year, note, pinned, expiry ->
                scope.launch {
                    isSaving = true
                    bannerError = null
                    when (
                        val res = StudentWalletStore.importDocument(
                            context = context,
                            pending = pending,
                            title = title,
                            category = cat,
                            academicYear = year,
                            notes = note,
                            isPinned = pinned,
                            expiryDateIso = expiry
                        )
                    ) {
                        is WalletResult.Success -> {
                            documents = StudentWalletStore.loadDocuments(context)
                            pendingImport = null
                            bannerSuccess = when (lang) {
                                AppLanguage.ARABIC -> "تم تشفير الوثيقة وحفظها محلياً بنجاح"
                                AppLanguage.FRENCH -> "Document chiffré et enregistré localement"
                                AppLanguage.ENGLISH -> "Document encrypted and saved locally"
                            }
                        }
                        is WalletResult.Failure -> bannerError = res.error.message(lang)
                    }
                    isSaving = false
                }
            }
        )
    }

    // Edit Metadata Dialog
    editingDoc?.let { target ->
        WalletMetadataDialog(
            initialTitle = target.title,
            initialCategory = target.category,
            initialYear = target.academicYear,
            initialNotes = target.notes,
            initialPinned = target.isPinned,
            initialExpiryIso = target.expiryDateIso,
            isEditing = true,
            isSaving = isSaving,
            fileSummary = "${if (target.isPdf) "PDF • ${target.pageCount} p." else "Image"} • ${target.formattedSize()}",
            onDismiss = { if (!isSaving) editingDoc = null },
            onConfirm = { title, cat, year, note, pinned, expiry ->
                scope.launch {
                    isSaving = true
                    bannerError = null
                    val updated = target.copy(
                        title = title,
                        category = cat,
                        academicYear = year,
                        notes = note,
                        isPinned = pinned,
                        expiryDateIso = expiry
                    )
                    when (val res = StudentWalletStore.updateDocumentMetadata(context, updated)) {
                        is WalletResult.Success -> {
                            documents = res.data
                            editingDoc = null
                        }
                        is WalletResult.Failure -> bannerError = res.error.message(lang)
                    }
                    isSaving = false
                }
            }
        )
    }

    // Fullscreen In-App Viewer
    viewingDoc?.let { doc ->
        WalletDocumentViewerDialog(
            doc = doc,
            onShare = { shareDocument(it) },
            onDismiss = { viewingDoc = null }
        )
    }

    // Delete Confirmation Dialog
    deletingDoc?.let { doc ->
        WalletDeleteConfirmDialog(
            doc = doc,
            onDismiss = { deletingDoc = null },
            onConfirmDelete = {
                scope.launch {
                    when (val res = StudentWalletStore.deleteDocument(context, doc.id)) {
                        is WalletResult.Success -> {
                            documents = res.data
                            deletingDoc = null
                        }
                        is WalletResult.Failure -> {
                            bannerError = res.error.message(lang)
                            deletingDoc = null
                        }
                    }
                }
            }
        )
    }

    if (showNoLockDialog) {
        WalletNoLockNoticeDialog(onDismiss = { showNoLockDialog = false })
    }
}

@Composable
private fun WalletLockGate(
    activity: Activity?,
    isBiometricEnabled: Boolean,
    isPinConfigured: Boolean,
    pinFailedAttempts: Int,
    pinLockoutUntilMs: Long,
    onVerifyPin: (String) -> Boolean,
    onUnlocked: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current

    // Strictly use `remember` (never `rememberSaveable`) for PIN input.
    var pinInput by remember { mutableStateOf("") }
    var wrongPinError by remember { mutableStateOf(false) }
    var biometricError by remember { mutableStateOf<String?>(null) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val lockoutRemainingSec = remember(pinLockoutUntilMs, nowMs) {
        val diff = pinLockoutUntilMs - nowMs
        if (diff > 0L) ((diff + 999L) / 1000L).toInt() else 0
    }

    LaunchedEffect(pinLockoutUntilMs) {
        while (System.currentTimeMillis() < pinLockoutUntilMs) {
            nowMs = System.currentTimeMillis()
            delay(500L)
        }
        nowMs = System.currentTimeMillis()
    }

    val legacyCredentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) onUnlocked()
    }

    fun triggerBiometric() {
        val act = activity ?: return
        biometricError = null
        val launched = BiometricLockHelper.promptBiometric(
            activity = act,
            title = when (lang) {
                AppLanguage.ARABIC -> "فتح خزنة الوثائق"
                AppLanguage.FRENCH -> "Déverrouiller le coffre"
                AppLanguage.ENGLISH -> "Unlock Document Wallet"
            },
            subtitle = when (lang) {
                AppLanguage.ARABIC -> "تحقق من هويتك لعرض الوثائق المشفرة"
                AppLanguage.FRENCH -> "Authentifiez-vous pour accéder à vos documents"
                AppLanguage.ENGLISH -> "Authenticate to view encrypted documents"
            },
            negativeButtonText = when (lang) {
                AppLanguage.ARABIC -> "إلغاء"
                AppLanguage.FRENCH -> "Annuler"
                AppLanguage.ENGLISH -> "Cancel"
            },
            onSuccess = onUnlocked,
            onFallbackToPassword = {},
            onError = { msg -> if (msg.isNotBlank()) biometricError = msg },
            onCancelled = {}
        )
        if (!launched) {
            val legacyIntent = BiometricLockHelper.createLegacyCredentialIntent(
                context,
                when (lang) {
                    AppLanguage.ARABIC -> "خزنة الوثائق"
                    AppLanguage.FRENCH -> "Coffre documents"
                    AppLanguage.ENGLISH -> "Document Wallet"
                },
                when (lang) {
                    AppLanguage.ARABIC -> "تأكيد الهوية"
                    AppLanguage.FRENCH -> "Confirmer l'identité"
                    AppLanguage.ENGLISH -> "Confirm identity"
                }
            )
            if (legacyIntent != null) {
                legacyCredentialLauncher.launch(legacyIntent)
            }
        }
    }

    LaunchedEffect(isBiometricEnabled, activity) {
        if (isBiometricEnabled && activity != null) {
            triggerBiometric()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Daraja3DPngIcon(resId = R.drawable.ic_3d_security, size = 72.dp)
        Spacer(Modifier.height(14.dp))
        Text(
            text = when (lang) {
                AppLanguage.ARABIC -> "خزنة الوثائق مقفلة"
                AppLanguage.FRENCH -> "Coffre verrouillé"
                AppLanguage.ENGLISH -> "Wallet is locked"
            },
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = palette.ink
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = when (lang) {
                AppLanguage.ARABIC -> "وثائقك محمية بتشفير AES-256 محلي"
                AppLanguage.FRENCH -> "Vos documents sont protégés par chiffrement AES-256"
                AppLanguage.ENGLISH -> "Your documents are protected with local AES-256"
            },
            style = MaterialTheme.typography.bodySmall,
            color = palette.muted,
            textAlign = TextAlign.Center
        )

        if (isPinConfigured) {
            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(4) { idx ->
                    val filled = idx < pinInput.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    wrongPinError -> palette.danger
                                    filled -> palette.green
                                    else -> palette.muted.copy(alpha = 0.25f)
                                }
                            )
                    )
                }
            }

            if (lockoutRemainingSec > 0) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "انتظر $lockoutRemainingSec ثانية قبل المحاولة مجدداً"
                        AppLanguage.FRENCH -> "Réessayez dans ${lockoutRemainingSec}s"
                        AppLanguage.ENGLISH -> "Try again in ${lockoutRemainingSec}s"
                    },
                    color = palette.danger,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
            } else if (wrongPinError) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "رمز غير صحيح ($pinFailedAttempts محاولات)"
                        AppLanguage.FRENCH -> "Code incorrect ($pinFailedAttempts essais)"
                        AppLanguage.ENGLISH -> "Incorrect PIN ($pinFailedAttempts attempts)"
                    },
                    color = palette.danger,
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Spacer(Modifier.height(20.dp))
            val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        row.forEach { digit ->
                            PinKeyButton(
                                label = digit,
                                enabled = lockoutRemainingSec <= 0,
                                onClick = {
                                    wrongPinError = false
                                    if (pinInput.length < 4) {
                                        val next = pinInput + digit
                                        pinInput = next
                                        if (next.length == 4) {
                                            if (onVerifyPin(next)) {
                                                pinInput = ""
                                                onUnlocked()
                                            } else {
                                                wrongPinError = true
                                                pinInput = ""
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(modifier = Modifier.size(68.dp), contentAlignment = Alignment.Center) {
                        if (isBiometricEnabled) {
                            IconButton(onClick = { triggerBiometric() }, modifier = Modifier.size(58.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.Fingerprint,
                                    contentDescription = null,
                                    tint = palette.green,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                    PinKeyButton(
                        label = "0",
                        enabled = lockoutRemainingSec <= 0,
                        onClick = {
                            wrongPinError = false
                            if (pinInput.length < 4) {
                                val next = pinInput + "0"
                                pinInput = next
                                if (next.length == 4) {
                                    if (onVerifyPin(next)) {
                                        pinInput = ""
                                        onUnlocked()
                                    } else {
                                        wrongPinError = true
                                        pinInput = ""
                                    }
                                }
                            }
                        }
                    )
                    Box(modifier = Modifier.size(68.dp), contentAlignment = Alignment.Center) {
                        IconButton(
                            onClick = {
                                wrongPinError = false
                                if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = null,
                                tint = palette.muted
                            )
                        }
                    }
                }
            }
        } else if (isBiometricEnabled) {
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { triggerBiometric() },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.green, contentColor = Color.White),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp)
            ) {
                Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "فتح بالبصمة"
                        AppLanguage.FRENCH -> "Déverrouiller"
                        AppLanguage.ENGLISH -> "Unlock with Biometrics"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }

        biometricError?.let { err ->
            Spacer(Modifier.height(10.dp))
            Text(text = err, color = palette.danger, style = MaterialTheme.typography.labelSmall)
        }

        Spacer(Modifier.height(24.dp))
        Text(
            text = when (lang) {
                AppLanguage.ARABIC -> "رجوع"
                AppLanguage.FRENCH -> "Retour"
                AppLanguage.ENGLISH -> "Go back"
            },
            color = palette.muted,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onBack)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun PinKeyButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.size(68.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) palette.ink else palette.muted.copy(alpha = 0.4f)
            )
        }
    }
}

@Composable
private fun WalletFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) palette.green else palette.surface)
            .border(
                BorderStroke(1.dp, if (selected) palette.green else palette.border),
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) Color.White else palette.ink,
            maxLines = 1
        )
    }
}

@Composable
private fun PinnedWalletTile(
    doc: WalletDocument,
    onClick: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    val tactile = rememberDarajaTactileController()
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .widthIn(min = 165.dp, max = 230.dp)
            .darajaTactileScale(interactionSource, pressedScale = 0.945f, pressedOffsetY = 2.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(palette.greenSoft)
            .border(BorderStroke(1.dp, palette.green.copy(alpha = 0.30f)), RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = palette.green.copy(alpha = 0.14f)),
                onClick = {
                    tactile.tap()
                    onClick()
                }
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Daraja3DPngIcon(resId = doc.category.iconResId, size = 34.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = doc.title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = doc.category.label(lang),
                style = MaterialTheme.typography.labelSmall,
                color = palette.green,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WalletDocumentCard(
    doc: WalletDocument,
    onPreview: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePin: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current

    val todayIso = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
    val isExpired = doc.expiryDateIso.length == 10 && doc.expiryDateIso < todayIso

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.surface)
            .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(22.dp))
            .clickable(onClick = onPreview)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Daraja3DPngIcon(resId = doc.category.iconResId, size = 44.dp)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = doc.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = doc.category.label(lang),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.green,
                        maxLines = 1
                    )
                    if (doc.academicYear.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.greenSoft)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = doc.academicYear,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = palette.green
                            )
                        }
                    }
                }
                Text(
                    text = buildString {
                        append(if (doc.isPdf) "PDF • ${doc.pageCount} p." else "IMG")
                        append(" • ${doc.formattedSize()}")
                        if (doc.expiryDateIso.isNotBlank()) {
                            append(" • ${doc.expiryDateIso}")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isExpired) palette.danger else palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onTogglePin,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = if (doc.isPinned) palette.green else palette.muted.copy(alpha = 0.45f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        if (doc.notes.isNotBlank()) {
            Text(
                text = doc.notes,
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WalletActionChip(
                icon = Icons.Rounded.Visibility,
                label = when (lang) {
                    AppLanguage.ARABIC -> "عرض"
                    AppLanguage.FRENCH -> "Voir"
                    AppLanguage.ENGLISH -> "View"
                },
                tint = palette.green,
                bg = palette.greenSoft,
                onClick = onPreview,
                modifier = Modifier.weight(1f)
            )
            WalletActionChip(
                icon = Icons.Rounded.Share,
                label = when (lang) {
                    AppLanguage.ARABIC -> "مشاركة"
                    AppLanguage.FRENCH -> "Partager"
                    AppLanguage.ENGLISH -> "Share"
                },
                tint = palette.ink,
                bg = palette.bgBase,
                onClick = onShare,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onEdit,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(palette.bgBase)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = palette.muted,
                    modifier = Modifier.size(17.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(palette.dangerSoft)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = palette.danger,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun WalletActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
private fun WalletInlineBanner(
    text: String,
    isError: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isError) palette.dangerSoft else palette.greenSoft)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (isError) palette.danger else palette.green,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = null,
                tint = if (isError) palette.danger else palette.green,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun WalletEmptyState(
    hasAnyDocs: Boolean,
    onAddClick: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 44.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Daraja3DPngIcon(resId = R.drawable.ic_3d_security, size = 64.dp)
        Text(
            text = when (lang) {
                AppLanguage.ARABIC -> if (hasAnyDocs) "لا توجد نتائج مطابقة" else "خزنتك فارغة حالياً"
                AppLanguage.FRENCH -> if (hasAnyDocs) "Aucun résultat" else "Votre coffre est vide"
                AppLanguage.ENGLISH -> if (hasAnyDocs) "No matching documents" else "Your wallet is empty"
            },
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = palette.ink
        )
        Text(
            text = when (lang) {
                AppLanguage.ARABIC -> "احفظ بطاقة الطالب، شهادة التسجيل، كشوف النقاط وملفات المنحة مشفرة على جهازك فقط."
                AppLanguage.FRENCH -> "Stockez carte d'étudiant, certificats, relevés et bourse chiffrés localement."
                AppLanguage.ENGLISH -> "Store your student card, certificates, transcripts, and scholarship docs encrypted locally."
            },
            style = MaterialTheme.typography.bodySmall,
            color = palette.muted,
            textAlign = TextAlign.Center
        )
        if (!hasAnyDocs) {
            Button(
                onClick = onAddClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.green, contentColor = Color.White)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "إضافة أول وثيقة"
                        AppLanguage.FRENCH -> "Ajouter un document"
                        AppLanguage.ENGLISH -> "Add first document"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
