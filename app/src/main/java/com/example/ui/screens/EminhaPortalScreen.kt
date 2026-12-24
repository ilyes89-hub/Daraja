package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.i18n.BidiText
import com.example.scholarship.BadgeTone
import com.example.scholarship.GeneratedScholarshipPdf
import com.example.scholarship.ScholarshipContentData
import com.example.scholarship.ScholarshipDocumentEngine
import com.example.scholarship.ScholarshipPdfConverter
import com.example.scholarship.ScholarshipStore
import com.example.ui.theme.LocalDarajaPalette
import kotlinx.coroutines.delay

private const val EMINHA_HOST = "progres.mesrs.dz"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EminhaPortalScreen(
    registrationNumber: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalDarajaPalette.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    // Default CSS wrapper OFF so the pure official E-MINHA page always renders first
    var enhancedMode by remember { mutableStateOf(false) }
    var showHelperSheet by remember { mutableStateOf(false) }
    var helperTab by remember { mutableIntStateOf(0) }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var copiedFeedback by remember { mutableStateOf<String?>(null) }

    val latestEnhancedMode by rememberUpdatedState(enhancedMode)
    val accentHex = remember(palette.green) {
        String.format("#%06X", 0xFFFFFF and palette.green.toArgb())
    }
    val latestAccentHex by rememberUpdatedState(accentHex)
    val bgArgb = remember(palette.bgBase) { palette.bgBase.toArgb() }

    val savedPdfs = remember(showHelperSheet) {
        ScholarshipStore.loadGeneratedPdfs(context).values.toList()
    }

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback != null) {
            delay(1800)
            copiedFeedback = null
        }
    }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = pendingFileCallback
        pendingFileCallback = null
        if (callback == null) return@rememberLauncherForActivityResult
        val uris: Array<Uri>? = try {
            if (result.resultCode == Activity.RESULT_OK) {
                val data = result.data
                val clip = data?.clipData
                when {
                    clip != null && clip.itemCount > 0 -> {
                        Array(clip.itemCount) { idx -> clip.getItemAt(idx).uri }
                    }
                    data?.data != null -> arrayOf(data.data!!)
                    else -> null
                }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
        runCatching { callback.onReceiveValue(uris) }
    }

    // Lifecycle & teardown safety — keyed ONLY on lifecycleOwner so WebView is never destroyed on recomposition
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> webViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> webViewRef?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            pendingFileCallback?.let { cb ->
                runCatching { cb.onReceiveValue(null) }
                pendingFileCallback = null
            }
            webViewRef?.let { wv ->
                runCatching {
                    wv.stopLoading()
                    wv.destroy()
                }
            }
            webViewRef = null
        }
    }

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onBack()
        }
    }

    fun copyToClipboard(label: String, text: String, feedback: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        copiedFeedback = feedback
    }

    fun reloadPortal(loadHome: Boolean = false) {
        errorMessage = null
        isLoading = true
        pageProgress = 0
        val wv = webViewRef ?: return
        if (loadHome) {
            wv.loadUrl(ScholarshipDocumentEngine.EMINHA_URL)
        } else {
            wv.reload()
        }
    }

    // Explicit bounded full-screen Column structure
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgBase)
            .zIndex(100f)
    ) {
        // 1. Visible Top Header Bar with statusBarsPadding()
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(2f),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 3.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        val wv = webViewRef
                        if (wv != null && wv.canGoBack()) wv.goBack() else onBack()
                    },
                    modifier = Modifier.testTag("eminha_portal_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "رجوع",
                        tint = palette.ink
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = palette.green,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "منصة منحتي",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = BidiText.ltr(EMINHA_HOST),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.muted,
                        maxLines = 1
                    )
                }

                // CSS Mode Toggle (Default OFF = أصلي)
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            enhancedMode = !enhancedMode
                            reloadPortal(loadHome = false)
                        }
                        .testTag("eminha_portal_mode_toggle"),
                    shape = RoundedCornerShape(999.dp),
                    color = if (enhancedMode) palette.greenSoft else palette.surface2,
                    border = BorderStroke(
                        1.dp,
                        if (enhancedMode) palette.green.copy(alpha = 0.45f) else palette.border.copy(alpha = 0.4f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (enhancedMode) palette.green else palette.muted,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (enhancedMode) "محسّن" else "أصلي",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (enhancedMode) palette.green else palette.ink
                        )
                    }
                }

                IconButton(
                    onClick = { reloadPortal(loadHome = false) },
                    modifier = Modifier.testTag("eminha_portal_refresh")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "إعادة التحميل",
                        tint = palette.ink,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = { ScholarshipPdfConverter.openEminhaPortal(context) },
                    modifier = Modifier.testTag("eminha_portal_open_external")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "فتح في المتصفح",
                        tint = palette.green,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 2. Thin Live Progress Bar while loading (pageProgress < 100)
        if (isLoading && pageProgress < 100 && errorMessage == null) {
            LinearProgressIndicator(
                progress = { (pageProgress / 100f).coerceIn(0.05f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .zIndex(2f),
                color = palette.green,
                trackColor = palette.greenSoft
            )
        }

        // 3. Full Bounded WebView Container
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(palette.bgBase)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(bgArgb)
                        setLayerType(View.LAYER_TYPE_HARDWARE, null)
                        val webView = this
                        setupEminhaSettings()
                        CookieManager.getInstance().apply {
                            setAcceptCookie(true)
                            setAcceptThirdPartyCookies(webView, true)
                        }
                        setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                            handlePortalDownload(ctx, url, userAgent, contentDisposition, mimeType)
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val uri = request?.url ?: return false
                                val isAllowedHttps = uri.scheme.equals("https", ignoreCase = true) &&
                                    uri.host.equals(EMINHA_HOST, ignoreCase = true)
                                return if (isAllowedHttps) {
                                    false
                                } else {
                                    runCatching {
                                        ctx.startActivity(
                                            Intent(Intent.ACTION_VIEW, uri).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        )
                                    }
                                    true
                                }
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                isLoading = true
                                errorMessage = null
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                isLoading = false
                                pageProgress = 100
                                if (latestEnhancedMode && view != null) {
                                    injectSafeVisualWrapper(view, latestAccentHex)
                                }
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                super.onReceivedError(view, request, error)
                                if (request?.isForMainFrame == true) {
                                    isLoading = false
                                    val desc = error?.description?.toString()?.takeIf { it.isNotBlank() }
                                    val code = error?.errorCode
                                    errorMessage = if (desc != null) {
                                        "$desc (رمز: $code)"
                                    } else {
                                        "تعذر الاتصال بموقع منحتي (رمز: $code)"
                                    }
                                }
                            }

                            override fun onReceivedHttpError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                errorResponse: WebResourceResponse?
                            ) {
                                super.onReceivedHttpError(view, request, errorResponse)
                                val status = errorResponse?.statusCode ?: return
                                if (request?.isForMainFrame == true && status >= 400) {
                                    isLoading = false
                                    val reason = errorResponse.reasonPhrase?.takeIf { it.isNotBlank() }
                                    errorMessage = if (reason != null) {
                                        "خطأ من الخادم الرسمي: $status ($reason)"
                                    } else {
                                        "خطأ من الخادم الرسمي: $status"
                                    }
                                }
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                super.onProgressChanged(view, newProgress)
                                pageProgress = newProgress
                                if (newProgress >= 100) {
                                    isLoading = false
                                }
                            }

                            override fun onShowFileChooser(
                                webView: WebView?,
                                filePathCallback: ValueCallback<Array<Uri>>?,
                                fileChooserParams: FileChooserParams?
                            ): Boolean {
                                pendingFileCallback?.let { prev ->
                                    runCatching { prev.onReceiveValue(null) }
                                }
                                pendingFileCallback = filePathCallback
                                return try {
                                    val baseIntent = fileChooserParams?.createIntent()
                                        ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                                            addCategory(Intent.CATEGORY_OPENABLE)
                                        }
                                    if (baseIntent.type.isNullOrBlank()) {
                                        baseIntent.type = "application/pdf"
                                    }
                                    if (fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE) {
                                        baseIntent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                                    }
                                    fileChooserLauncher.launch(baseIntent)
                                    true
                                } catch (_: Exception) {
                                    pendingFileCallback?.let { cb ->
                                        runCatching { cb.onReceiveValue(null) }
                                    }
                                    pendingFileCallback = null
                                    false
                                }
                            }
                        }
                        // Call loadUrl ONCE in factory — never reload in update block!
                        loadUrl(ScholarshipDocumentEngine.EMINHA_URL)
                        webViewRef = this
                    }
                }
            )

            // Visible Loading Card while pageProgress < 100 and no error
            if (isLoading && pageProgress < 100 && errorMessage == null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                        .zIndex(3f),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, palette.border.copy(alpha = 0.35f)),
                    shadowElevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(32.dp),
                            color = palette.green,
                            strokeWidth = 3.dp
                        )
                        Text(
                            text = "جاري تحميل منصة منحتي...",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink
                        )
                        Text(
                            text = "${BidiText.ltr(EMINHA_HOST)} • $pageProgress%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.muted
                        )
                    }
                }
            }

            // Visible Error Card on Network / HTTP >= 400 Error
            val currentError = errorMessage
            if (currentError != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.bgBase.copy(alpha = 0.98f))
                        .padding(24.dp)
                        .zIndex(4f),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.35f)),
                        shadowElevation = 4.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TintedIconBadge(
                                icon = Icons.Rounded.CloudOff,
                                tone = BadgeTone.ALERT_RED,
                                size = 54.dp,
                                cornerRadius = 16.dp
                            )
                            Text(
                                text = "تعذر تحميل منصة منحتي",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.ink
                            )
                            Text(
                                text = currentError,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.muted,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { reloadPortal(loadHome = true) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("eminha_portal_retry"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.green,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إعادة المحاولة", fontWeight = FontWeight.ExtraBold)
                            }
                            OutlinedButton(
                                onClick = { ScholarshipPdfConverter.openEminhaPortal(context) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.border.copy(alpha = 0.55f))
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    tint = palette.ink,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("فتح في المتصفح الخارجي", color = palette.ink, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Floating Bottom Helper Pill ("ملفاتي الجاهزة") aligned BottomCenter with navigationBarsPadding()
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
                    .heightIn(min = 48.dp)
                    .zIndex(5f)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { showHelperSheet = true }
                    .testTag("eminha_helper_pill"),
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, palette.green.copy(alpha = 0.35f)),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = palette.green,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = "ملفاتي الجاهزة",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.green
                    ) {
                        Text(
                            text = "${savedPdfs.size} PDF",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }

    // Helper Modal Bottom Sheet (keeps WebView session alive)
    if (showHelperSheet) {
        ModalBottomSheet(
            onDismissRequest = { showHelperSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!registrationNumber.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = palette.greenSoft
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
                                    text = "رقم التسجيل (لتسجيل الدخول السريع)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.muted
                                )
                                Text(
                                    text = BidiText.ltr(registrationNumber),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.ink
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        copyToClipboard("matricule", registrationNumber, "تم النسخ ✓")
                                    }
                                    .testTag("eminha_copy_matricule"),
                                shape = RoundedCornerShape(12.dp),
                                color = palette.green
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (copiedFeedback == "تم النسخ ✓") Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = copiedFeedback ?: "نسخ الرقم",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = copiedFeedback != null && copiedFeedback != "تم النسخ ✓") {
                    copiedFeedback?.let { msg ->
                        Text(
                            text = msg,
                            color = palette.green,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surface2)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SheetTabButton(
                        label = "ملفاتي (${savedPdfs.size})",
                        selected = helperTab == 0,
                        modifier = Modifier.weight(1f),
                        onClick = { helperTab = 0 }
                    )
                    SheetTabButton(
                        label = "دليل الرفع (9 خطوات)",
                        selected = helperTab == 1,
                        modifier = Modifier.weight(1f),
                        onClick = { helperTab = 1 }
                    )
                }

                if (helperTab == 0) {
                    if (savedPdfs.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surface2
                        ) {
                            Text(
                                text = "لا توجد ملفات PDF مولّدة بعد. ارجع لمساعد المنحة لتصوير وثائقك وإنشاء ملفات PDF في مجلد Documents/Daraja/Dossier_Bourse.",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.muted,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        savedPdfs.forEach { pdf ->
                            HelperPdfRow(
                                pdf = pdf,
                                onShare = { ScholarshipPdfConverter.shareSinglePdf(context, pdf) },
                                onCopyName = {
                                    copyToClipboard("pdf_name", pdf.pdfFileName, "تم نسخ اسم الملف ✓")
                                }
                            )
                        }
                    }
                } else {
                    ScholarshipContentData.GUIDE_9_STEPS.forEach { step ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.surface2)
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(palette.green),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = step.number,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = step.titleAr,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.ink
                                )
                                Text(
                                    text = step.bodyAr,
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
}

@Composable
private fun SheetTabButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) palette.green else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = if (selected) Color.White else palette.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HelperPdfRow(
    pdf: GeneratedScholarshipPdf,
    onShare: () -> Unit,
    onCopyName: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val sizeStr = ScholarshipStore.formatFileSize(pdf.fileSizeBytes)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface2)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TintedIconBadge(
            icon = Icons.Rounded.PictureAsPdf,
            tone = BadgeTone.STUDENT_EMERALD,
            size = 36.dp,
            cornerRadius = 10.dp
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = BidiText.ltr(pdf.pdfFileName),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "خانة: ${BidiText.ltr(pdf.slotLabelFr)}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${pdf.pageCount} صفحة • $sizeStr",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.green
            )
        }
        IconButton(onClick = onCopyName) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "نسخ اسم الملف",
                tint = palette.ink,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(onClick = onShare) {
            Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = "مشاركة PDF",
                tint = palette.green,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun WebView.setupEminhaSettings() {
    settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        useWideViewPort = true
        loadWithOverviewMode = true
        builtInZoomControls = true
        displayZoomControls = false
        allowFileAccess = false
        allowContentAccess = true
        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
    }
}

private fun handlePortalDownload(
    context: Context,
    url: String,
    userAgent: String,
    contentDisposition: String,
    mimeType: String
) {
    val parsed = runCatching { Uri.parse(url) }.getOrNull() ?: return
    val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
    val queued = runCatching {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val request = DownloadManager.Request(parsed).apply {
            setMimeType(mimeType)
            addRequestHeader("User-Agent", userAgent)
            CookieManager.getInstance().getCookie(url)?.let { addRequestHeader("Cookie", it) }
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
        }
        dm.enqueue(request)
    }.isSuccess
    if (!queued) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, parsed).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            )
        }
    }
}

private fun injectSafeVisualWrapper(webView: WebView, accentHex: String) {
    val js = """
        (function() {
            try {
                var vp = document.querySelector('meta[name="viewport"]');
                if (!vp) {
                    vp = document.createElement('meta');
                    vp.name = 'viewport';
                    document.head.appendChild(vp);
                }
                vp.content = 'width=device-width, initial-scale=1.0, maximum-scale=3.0';

                if (!document.getElementById('daraja-eminha-polish')) {
                    var style = document.createElement('style');
                    style.id = 'daraja-eminha-polish';
                    style.textContent =
                        '*, *::before, *::after { box-sizing: border-box; }' +
                        'img { max-width: 100%; height: auto; }' +
                        'table { display: block; max-width: 100%; overflow-x: auto; -webkit-overflow-scrolling: touch; }' +
                        'input:not([type="checkbox"]):not([type="radio"]):not([type="hidden"]), select, textarea { border-radius: 10px !important; padding: 8px 10px !important; max-width: 100%; }' +
                        'button, input[type="submit"], input[type="button"], .btn { border-radius: 10px !important; }' +
                        'input:focus, select:focus, textarea:focus { outline: 2px solid $accentHex !important; outline-offset: 1px; }' +
                        'body { -webkit-text-size-adjust: 100%; line-height: 1.45; }';
                    document.head.appendChild(style);
                }
            } catch (e) {}
        })();
    """.trimIndent()
    webView.evaluateJavascript(js, null)
}
