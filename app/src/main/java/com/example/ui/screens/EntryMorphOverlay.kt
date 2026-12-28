package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.network.NetworkFailureCategory
import com.example.ui.components.DarajaAmbientBackground
import com.example.ui.components.DarajaCalligraphicProgress
import com.example.ui.components.DarajaGlassCard
import com.example.ui.components.DarajaSpatialEasing
import com.example.ui.components.DarajaWordmark
import com.example.ui.components.GlassLanguageDropdownButton
import com.example.ui.components.MiniStairsWave
import com.example.ui.components.ThemeToggleSpinButton
import com.example.ui.components.darajaTactile
import com.example.ui.components.rememberReducedMotion
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import com.example.viewmodel.BannerNotice
import com.example.viewmodel.DarajaUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Persistent Shared-Logo Splash -> Login Morph Overlay (GPU-accelerated via `graphicsLayer`).
 *
 * Guarantees ZERO flicker, ZERO jump, and ZERO double-logo flash because:
 * - ONE single `Box(fillMaxSize())` stays mounted across Splash -> Morph -> Login.
 * - The EXACT SAME Daraja logo tile + wordmark node stays mounted in the overlay and glides
 *   seamlessly from the measured screen center into its exact resting slot above the Login card
 *   using `onGloballyPositioned` deltas driven purely through `graphicsLayer { translationY; scaleX; scaleY }`.
 * - When `shouldShowLoginAfterSplash == false` (authenticated cold launch), the Splash gracefully
 *   fades/scales out directly into the app without flashing the Login form.
 */
@Composable
fun EntryMorphOverlay(
    uiState: DarajaUiState,
    shouldShowLoginAfterSplash: Boolean,
    startInLoginMode: Boolean,
    onLogin: (String, String) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onToggleTheme: (Boolean) -> Unit = {},
    onSplashDismissed: () -> Unit = {},
    homeLogoTargetCenterInRoot: Offset = Offset.Zero,
    homeLogoTargetSizePx: Float = 0f,
    onHomeEntranceStart: () -> Unit = {},
    onHomeLogoReveal: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val lang = LocalAppLanguage.current
    val palette = LocalDarajaPalette.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val reducedMotion = rememberReducedMotion()
    val scrollState = rememberScrollState()

    // Internal phase: false = Splash, true = Morphed into Login
    var modeLogin by rememberSaveable(startInLoginMode) {
        mutableStateOf(startInLoginMode)
    }
    var dismissStarted by remember { mutableStateOf(false) }

    // Login form state (password strictly in-memory via remember — never saved to Bundle)
    var username by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var acceptedTerms by rememberSaveable { mutableStateOf(true) }
    var localValidationError by remember { mutableStateOf<String?>(null) }

    // Shared-element anchor measurements in root pixels
    var rootCenterY by remember { mutableFloatStateOf(0f) }
    var loginLogoSlotCenterY by remember { mutableFloatStateOf(0f) }
    var splashBrandBaseTopY by remember { mutableFloatStateOf(0f) }
    var splashBrandHeight by remember { mutableFloatStateOf(0f) }
    var splashTileCenterInRoot by remember { mutableStateOf(Offset.Zero) }
    var splashTileSizePx by remember { mutableFloatStateOf(0f) }
    var homeMorphStarted by remember { mutableStateOf(false) }
    var homeEntranceFired by remember { mutableStateOf(false) }
    var homeLogoRevealed by remember { mutableStateOf(false) }

    // Phase 1 animations (0ms–900ms): staggered stair bars (100ms, 260ms, 420ms) + ring + title
    val bar1 = remember { Animatable(if (reducedMotion || modeLogin) 1f else 0f) }
    val bar2 = remember { Animatable(if (reducedMotion || modeLogin) 1f else 0f) }
    val bar3 = remember { Animatable(if (reducedMotion || modeLogin) 1f else 0f) }
    val diamondAlpha = remember { Animatable(if (reducedMotion || modeLogin) 1f else 0f) }
    val entryRing = remember { Animatable(if (reducedMotion || modeLogin) 1f else 0f) }
    val wordmarkProgress = remember { Animatable(if (reducedMotion || modeLogin) 1f else 0f) }
    val splashProgress = remember { Animatable(if (reducedMotion || modeLogin) 1f else 0f) }

    // Phase 2 animations (780ms shared morph): logo glide, ring burst, splash fade, login card rise
    val morph = remember { Animatable(if (modeLogin) 1f else 0f) }
    val morphBurst = remember { Animatable(0f) }
    val overlayExitAlpha = remember { Animatable(1f) }
    val overlayExitScale = remember { Animatable(1f) }
    val homeMorph = remember { Animatable(0f) }

    // Login fields staggered by 55ms each
    val fieldAnim0 = remember { Animatable(if (modeLogin && reducedMotion) 1f else 0f) }
    val fieldAnim1 = remember { Animatable(if (modeLogin && reducedMotion) 1f else 0f) }
    val fieldAnim2 = remember { Animatable(if (modeLogin && reducedMotion) 1f else 0f) }
    val fieldAnim3 = remember { Animatable(if (modeLogin && reducedMotion) 1f else 0f) }
    val fieldAnim4 = remember { Animatable(if (modeLogin && reducedMotion) 1f else 0f) }

    val skipLabel = when (lang) {
        AppLanguage.ARABIC -> "تخطي"
        AppLanguage.FRENCH -> "Passer"
        AppLanguage.ENGLISH -> "Skip"
    }
    val initLabel = when (lang) {
        AppLanguage.ARABIC -> "جاري تهيئة بوابتك..."
        AppLanguage.FRENCH -> "Initialisation du portail..."
        AppLanguage.ENGLISH -> "Initializing your portal..."
    }
    val preparingAppLabel = when (lang) {
        AppLanguage.ARABIC -> "جاري تهيئة التطبيق..."
        AppLanguage.FRENCH -> "Préparation de l'application..."
        AppLanguage.ENGLISH -> "Preparing the app..."
    }
    val subtitleLabel = when (lang) {
        AppLanguage.ARABIC -> "بوابة الطالب الجامعي الذكية"
        AppLanguage.FRENCH -> "Portail étudiant universitaire intelligent"
        AppLanguage.ENGLISH -> "Smart University Student Portal"
    }
    val regLabel = when (lang) {
        AppLanguage.ARABIC -> "رقم التسجيل الجامعي"
        AppLanguage.FRENCH -> "Numéro d'inscription"
        AppLanguage.ENGLISH -> "Registration Number"
    }
    val termsLabel = when (lang) {
        AppLanguage.ARABIC -> "تذكر الجلسة بأمان دون حفظ كلمة المرور"
        AppLanguage.FRENCH -> "Rester connecté sans enregistrer le mot de passe"
        AppLanguage.ENGLISH -> "Remember session securely without saving password"
    }
    // Orchestrate Phase 1 (Splash entry) -> Phase 2 (Shared Morph to Login OR graceful fade-out to Home)
    LaunchedEffect(modeLogin, shouldShowLoginAfterSplash) {
        if (!modeLogin) {
            if (reducedMotion) {
                bar1.snapTo(1f)
                bar2.snapTo(1f)
                bar3.snapTo(1f)
                diamondAlpha.snapTo(1f)
                entryRing.snapTo(1f)
                wordmarkProgress.snapTo(1f)
                splashProgress.snapTo(1f)
                delay(400L)
                if (shouldShowLoginAfterSplash) {
                    modeLogin = true
                } else if (!dismissStarted) {
                    dismissStarted = true
                    if (!homeEntranceFired) {
                        homeEntranceFired = true
                        onHomeEntranceStart()
                    }
                    if (!homeLogoRevealed) {
                        homeLogoRevealed = true
                        onHomeLogoReveal()
                    }
                    onSplashDismissed()
                }
                return@LaunchedEffect
            }

            // Phase 1: staggered bars (100ms, 260ms, 420ms) + concentric ring + title rise
            launch {
                delay(100L)
                bar1.animateTo(1f, spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow))
            }
            launch {
                delay(260L)
                bar2.animateTo(1f, spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow))
            }
            launch {
                delay(420L)
                bar3.animateTo(1f, spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow))
            }
            launch {
                delay(520L)
                diamondAlpha.animateTo(1f, tween(340, easing = DarajaSpatialEasing))
            }
            launch {
                delay(180L)
                entryRing.animateTo(1f, tween(880, easing = DarajaSpatialEasing))
            }
            launch {
                delay(340L)
                wordmarkProgress.animateTo(1f, tween(540, easing = DarajaSpatialEasing))
            }
            launch {
                splashProgress.animateTo(1f, tween(2100, easing = LinearEasing))
                if (!modeLogin) {
                    if (shouldShowLoginAfterSplash) {
                        modeLogin = true
                    } else if (!homeMorphStarted) {
                        homeMorphStarted = true
                    }
                }
            }
        } else {
            // Ensure Phase 1 logo pieces are fully settled during morph
            bar1.snapTo(1f)
            bar2.snapTo(1f)
            bar3.snapTo(1f)
            diamondAlpha.snapTo(1f)
            wordmarkProgress.snapTo(1f)
            splashProgress.snapTo(1f)

            if (reducedMotion) {
                morph.snapTo(1f)
                fieldAnim0.snapTo(1f)
                fieldAnim1.snapTo(1f)
                fieldAnim2.snapTo(1f)
                fieldAnim3.snapTo(1f)
                fieldAnim4.snapTo(1f)
                return@LaunchedEffect
            }

            if (morph.value < 0.99f) {
                launch {
                    morphBurst.snapTo(0f)
                    morphBurst.animateTo(1f, tween(820, easing = DarajaSpatialEasing))
                }
                launch {
                    morph.animateTo(1f, tween(780, easing = DarajaSpatialEasing))
                }
            }

            // Staggered login fields by 55ms each
            val baseDelay = if (startInLoginMode) 40L else 170L
            launch {
                delay(baseDelay)
                fieldAnim0.animateTo(1f, tween(420, easing = DarajaSpatialEasing))
            }
            launch {
                delay(baseDelay + 55L)
                fieldAnim1.animateTo(1f, tween(420, easing = DarajaSpatialEasing))
            }
            launch {
                delay(baseDelay + 110L)
                fieldAnim2.animateTo(1f, tween(420, easing = DarajaSpatialEasing))
            }
            launch {
                delay(baseDelay + 165L)
                fieldAnim3.animateTo(1f, tween(420, easing = DarajaSpatialEasing))
            }
            launch {
                delay(baseDelay + 220L)
                fieldAnim4.animateTo(1f, tween(420, easing = DarajaSpatialEasing))
            }
        }
    }

    // Orchestrate smooth 780ms Splash -> Home shared-logo morph with staggered Home reveal & zero double-logo flash
    LaunchedEffect(homeMorphStarted) {
        if (!homeMorphStarted || dismissStarted) return@LaunchedEffect
        bar1.snapTo(1f)
        bar2.snapTo(1f)
        bar3.snapTo(1f)
        diamondAlpha.snapTo(1f)
        wordmarkProgress.snapTo(1f)
        splashProgress.snapTo(1f)

        if (reducedMotion) {
            if (!homeEntranceFired) {
                homeEntranceFired = true
                onHomeEntranceStart()
            }
            if (!homeLogoRevealed) {
                homeLogoRevealed = true
                onHomeLogoReveal()
            }
            dismissStarted = true
            onSplashDismissed()
            return@LaunchedEffect
        }

        launch {
            morphBurst.snapTo(0f)
            morphBurst.animateTo(1f, tween(760, easing = DarajaSpatialEasing))
        }
        homeMorph.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 780, easing = DarajaSpatialEasing)
        ) {
            if (!homeEntranceFired && value >= 0.52f) {
                homeEntranceFired = true
                onHomeEntranceStart()
            }
            if (!homeLogoRevealed && value >= 0.85f) {
                homeLogoRevealed = true
                onHomeLogoReveal()
            }
        }
        if (!homeEntranceFired) {
            homeEntranceFired = true
            onHomeEntranceStart()
        }
        if (!homeLogoRevealed) {
            homeLogoRevealed = true
            onHomeLogoReveal()
        }
        dismissStarted = true
        onSplashDismissed()
    }

    val errorLineText: String? = when (val notice = uiState.loginErrorNotice) {
        is BannerNotice.WrongCredentials -> strings.wrongCredentialsError
        is BannerNotice.SessionExpired -> strings.sessionExpiredError
        is BannerNotice.NoNetwork -> strings.noNetworkError
        is BannerNotice.ServerDown -> strings.serverDownError
        is BannerNotice.SchemaMismatch -> strings.schemaValidationError
        is BannerNotice.ClassifiedFailure -> {
            if (notice.technicalDetails.httpStatusCode == 401 || notice.technicalDetails.httpStatusCode == 403) {
                strings.wrongCredentialsError
            } else {
                when (notice.technicalDetails.category) {
                    NetworkFailureCategory.DNS_OR_NO_INTERNET -> strings.noNetworkError
                    NetworkFailureCategory.INVALID_UNREADABLE_RESPONSE -> strings.schemaValidationError
                    else -> strings.serverDownError
                }
            }
        }
        is BannerNotice.StepFailure -> strings.serverDownError
        is BannerNotice.UnverifiedFeature -> strings.serverDownError
        null -> localValidationError
    }

    val backoffLineText: String? = if (uiState.loginBackoffRemainingSeconds > 0) {
        "${strings.loginBackoffWaitPrefix} ${BidiText.ltr("${uiState.loginBackoffRemainingSeconds}s")}"
    } else {
        null
    }

    val diagnosticDetailText: String? = when (val notice = uiState.loginErrorNotice) {
        is BannerNotice.ClassifiedFailure -> notice.technicalDetails.diagnosticSummary
        is BannerNotice.StepFailure -> notice.technicalDetails?.diagnosticSummary
        else -> null
    }?.takeIf { it.isNotBlank() }

    val displayedError = backoffLineText ?: errorLineText
    val canSubmit = !uiState.isSigningIn && uiState.loginBackoffRemainingSeconds == 0 && acceptedTerms

    val submitAction = {
        focusManager.clearFocus()
        if (!acceptedTerms) {
            localValidationError = when (lang) {
                AppLanguage.ARABIC -> "يرجى الموافقة على شروط الاستخدام أولاً"
                AppLanguage.FRENCH -> "Veuillez accepter les conditions d'utilisation"
                AppLanguage.ENGLISH -> "Please accept the terms first"
            }
        } else if (username.isBlank() || password.isEmpty()) {
            localValidationError = strings.emptyCredentialsError
        } else {
            onLogin(username, password)
        }
    }

    val hm = homeMorph.value.coerceIn(0f, 1f)
    val bgAlpha = if (!shouldShowLoginAfterSplash) {
        (1f - ((hm - 0.05f) / 0.85f).coerceIn(0f, 1f))
    } else {
        overlayExitAlpha.value
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                if (shouldShowLoginAfterSplash) {
                    alpha = overlayExitAlpha.value
                    scaleX = overlayExitScale.value
                    scaleY = overlayExitScale.value
                }
            }
    ) {
        // Backdrop dissolves independently during Splash -> Home morph so the gliding logo stays crisp
        DarajaAmbientBackground(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = bgAlpha }
        ) {}

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .onGloballyPositioned { coords ->
                    val pos = coords.positionInRoot()
                    rootCenterY = pos.y + coords.size.height * 0.44f
                }
                .testTag(if (!modeLogin) "daraja_splash_screen" else "daraja_entry_login")
        ) {
            val containerW = maxWidth
            val containerH = maxHeight
            val m = morph.value
            val isRtlLayout = LocalLayoutDirection.current == LayoutDirection.Rtl
            val fallbackHomeTargetX = with(density) {
                val inset = 31.dp.toPx() // 16dp padding + 15dp half logo
                if (isRtlLayout) containerW.toPx() - inset else inset
            }
            val fallbackHomeTargetY = with(density) { 44.dp.toPx() }
            val hasMeasuredSplashTile = splashTileSizePx > 0f
            val resolvedHomeTargetCenter = if (homeLogoTargetCenterInRoot != Offset.Zero) {
                homeLogoTargetCenterInRoot
            } else {
                Offset(fallbackHomeTargetX, fallbackHomeTargetY)
            }
            val homeLogoTx = if (!shouldShowLoginAfterSplash && hasMeasuredSplashTile) {
                (resolvedHomeTargetCenter.x - splashTileCenterInRoot.x) * hm
            } else 0f
            val homeLogoTy = if (!shouldShowLoginAfterSplash && hasMeasuredSplashTile) {
                (resolvedHomeTargetCenter.y - splashTileCenterInRoot.y) * hm
            } else 0f
            val targetHomeScale = if (homeLogoTargetSizePx > 0f && hasMeasuredSplashTile) {
                (homeLogoTargetSizePx / splashTileSizePx).coerceIn(0.24f, 1f)
            } else {
                0.3125f // 30dp / 96dp
            }
            val homeLogoScale = if (!shouldShowLoginAfterSplash) {
                1f + (targetHomeScale - 1f) * hm
            } else 1f
            val homeLogoOverlayAlpha = if (!shouldShowLoginAfterSplash && hm >= 0.85f) {
                ((1f - hm) / 0.15f).coerceIn(0f, 1f)
            } else 1f
            val splashUiDissolve = if (!shouldShowLoginAfterSplash) {
                (1f - hm * 2.2f).coerceIn(0f, 1f)
            } else 1f

            // Fallback anchor calculation in px if slot hasn't laid out yet
            val fallbackTargetCenterY = with(density) { (containerH * 0.19f).toPx() }
            val resolvedStartCenterY = if (splashBrandHeight > 0f) {
                splashBrandBaseTopY + splashBrandHeight / 2f
            } else {
                rootCenterY
            }
            val resolvedTargetCenterY = if (loginLogoSlotCenterY > 0f) {
                loginLogoSlotCenterY
            } else {
                fallbackTargetCenterY
            }
            val morphTranslationYPx = (resolvedTargetCenterY - resolvedStartCenterY) * m
            val sharedScale = 1f + (0.76f - 1f) * m
            val logoReady = !startInLoginMode || (splashBrandHeight > 0f && loginLogoSlotCenterY > 0f)

            // Phase 1 expanding concentric emerald ripple ring behind the logo tile
            val er = entryRing.value
            if (!modeLogin && !homeMorphStarted && er > 0.01f && er < 0.99f) {
                Canvas(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = containerH * 0.44f - 110.dp)
                        .size(220.dp)
                ) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val a1 = ((1f - er) * 0.42f).coerceIn(0f, 1f)
                    drawCircle(
                        color = Color(0xFF10B981).copy(alpha = a1),
                        radius = size.minDimension * (0.22f + er * 0.28f),
                        center = c,
                        style = Stroke(width = (10.dp.toPx() * (1f - er * 0.72f)).coerceAtLeast(2f))
                    )
                    val er2 = ((er - 0.18f) / 0.82f).coerceIn(0f, 1f)
                    if (er2 > 0.01f) {
                        drawCircle(
                            color = Color(0xFF34D399).copy(alpha = (1f - er2) * 0.28f),
                            radius = size.minDimension * (0.20f + er2 * 0.30f),
                            center = c,
                            style = Stroke(width = (6.dp.toPx() * (1f - er2 * 0.75f)).coerceAtLeast(1.5f))
                        )
                    }
                }
            }

            // Phase 2 burst emerald rounded glow ring expanding during shared morph
            val mb = morphBurst.value
            if ((modeLogin || homeMorphStarted) && mb > 0.005f && mb < 0.995f) {
                val ringScale = 0.95f + (4.2f - 0.95f) * mb
                val ringAlpha = ((1f - mb) * 0.88f).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = containerH * 0.44f - 48.dp)
                        .size(96.dp)
                        .graphicsLayer {
                            scaleX = ringScale
                            scaleY = ringScale
                            alpha = ringAlpha
                        }
                        .border(
                            width = 2.5.dp,
                            color = Color(0xFF2BC48A),
                            shape = RoundedCornerShape(32.dp)
                        )
                )
            }

            // Top controls bar is rendered AFTER the scroll layer (with zIndex) so touches are never swallowed.

            // Login scroll layer: invisible resting logo anchor slot + rising DarajaGlassCard
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(modifier = Modifier.height((containerH * 0.085f).coerceAtLeast(72.dp)))

                // Invisible exact resting anchor for the shared mounted logo + wordmark node
                Spacer(
                    modifier = Modifier
                        .size(width = 180.dp, height = 148.dp)
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInRoot()
                            loginLogoSlotCenterY = pos.y + coords.size.height / 2f
                        }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Login glass card gliding up (48.dp -> 0.dp, scale 0.96f -> 1f, alpha 0f -> 1f)
                val cardAlpha = ((m - 0.10f) / 0.90f).coerceIn(0f, 1f)
                if (m > 0.02f) {
                    DarajaGlassCard(
                        cornerRadius = 26.dp,
                        contentPadding = 20.dp,
                        elevation = 10.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            .graphicsLayer {
                                alpha = cardAlpha
                                translationY = (1f - cardAlpha) * 48.dp.toPx()
                                val cs = 0.96f + 0.04f * cardAlpha
                                scaleX = cs
                                scaleY = cs
                            }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Field 0 (Heading + PROGRES pill)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        alpha = fieldAnim0.value
                                        translationY = (1f - fieldAnim0.value) * 14.dp.toPx()
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = strings.loginTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.ink
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(palette.greenSoft)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "PROGRES",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.5.sp
                                        ),
                                        color = palette.green
                                    )
                                }
                            }

                            // Field 1 (+55ms): Registration Number
                            MorphInputField(
                                value = username,
                                onValueChange = {
                                    username = it
                                    localValidationError = null
                                },
                                placeholder = regLabel,
                                leadingIcon = Icons.Rounded.Person,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier
                                    .graphicsLayer {
                                        alpha = fieldAnim1.value
                                        translationY = (1f - fieldAnim1.value) * 14.dp.toPx()
                                    }
                                    .testTag("login_username_input")
                            )

                            // Field 2 (+110ms): Password + Eye Toggle
                            MorphInputField(
                                value = password,
                                onValueChange = {
                                    password = it
                                    localValidationError = null
                                },
                                placeholder = strings.passwordLabel,
                                leadingIcon = Icons.Rounded.Lock,
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { if (canSubmit) submitAction() }
                                ),
                                trailingContent = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (showPassword) strings.hidePasswordLabel else strings.showPasswordLabel,
                                            tint = palette.muted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .graphicsLayer {
                                        alpha = fieldAnim2.value
                                        translationY = (1f - fieldAnim2.value) * 14.dp.toPx()
                                    }
                                    .testTag("login_password_input")
                            )

                            // Field 3 (+165ms): Remember / Hint checkbox
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        alpha = fieldAnim3.value
                                        translationY = (1f - fieldAnim3.value) * 12.dp.toPx()
                                    }
                                    .clip(RoundedCornerShape(12.dp))
                                    .darajaTactile(pressedScale = 0.98f, playSound = false) {
                                        acceptedTerms = !acceptedTerms
                                        localValidationError = null
                                    }
                                    .padding(vertical = 6.dp)
                                    .testTag("login_terms_checkbox")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (acceptedTerms) Color(0xFF0D5C3D) else palette.surface2)
                                        .border(
                                            width = 1.5.dp,
                                            color = if (acceptedTerms) Color(0xFF0D5C3D) else palette.border,
                                            shape = RoundedCornerShape(7.dp)
                                        )
                                ) {
                                    if (acceptedTerms) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = termsLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.muted,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Error banner + preserved diagnosticDetailText
                            if (displayedError != null) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.roseBg)
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = displayedError,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.roseFg,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("login_error_banner")
                                    )
                                    if (diagnosticDetailText != null) {
                                        Text(
                                            text = BidiText.ltr(diagnosticDetailText),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.muted,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("login_error_diagnostic")
                                        )
                                    }
                                }
                            }

                            // Field 4 (+220ms): Primary Emerald Submit Button with MiniStairsWave
                            val buttonShape = RoundedCornerShape(18.dp)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        alpha = fieldAnim4.value
                                        translationY = (1f - fieldAnim4.value) * 12.dp.toPx()
                                    }
                                    .height(54.dp)
                                    .shadow(
                                        elevation = if (canSubmit) 10.dp else 0.dp,
                                        shape = buttonShape,
                                        ambientColor = palette.greenGlow,
                                        spotColor = Color(0xFF0B5239).copy(alpha = 0.30f)
                                    )
                                    .clip(buttonShape)
                                    .background(
                                        brush = Brush.linearGradient(
                                            colors = listOf(Color(0xFF10B981), Color(0xFF0F6A4A), Color(0xFF0B5239))
                                        ),
                                        alpha = if (canSubmit) 1f else 0.55f
                                    )
                                    .darajaTactile(
                                        enabled = canSubmit,
                                        pressedScale = 0.96f,
                                        rippleColor = Color.White.copy(alpha = 0.22f),
                                        onClick = submitAction
                                    )
                                    .testTag("login_submit_button")
                            ) {
                                if (uiState.isSigningIn) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        MiniStairsWave(color = Color.White)
                                        Text(
                                            text = strings.signingIn,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                } else {
                                    Text(
                                        text = strings.signInButton,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))
            }

            // Fixed-position LTR Top controls bar rendered ABOVE the scroll layer so clicks always work
            // and neither button flips sides when switching between Arabic (RTL) and French/English (LTR).
            if (m > 0.01f) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .zIndex(10f)
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .graphicsLayer {
                                alpha = m
                                translationY = (1f - m) * (-16.dp).toPx()
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        GlassLanguageDropdownButton(
                            selectedLanguage = lang,
                            onSelectLanguage = onSelectLanguage,
                            compact = true,
                            testTag = "login_lang_dropdown"
                        )

                        ThemeToggleSpinButton(
                            isDark = palette.isDark,
                            onToggle = { onToggleTheme(!palette.isDark) },
                            testTag = "login_theme_toggle"
                        )
                    }
                }
            }

            // ONE PERSISTENT SHARED LOGO + WORDMARK NODE (never unmounted between Splash & Login)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (containerH * 0.44f - 84.dp).coerceAtLeast(48.dp))
                    .onGloballyPositioned { coords ->
                        splashBrandBaseTopY = coords.positionInRoot().y
                        splashBrandHeight = coords.size.height.toFloat()
                    }
                    .graphicsLayer {
                        alpha = if (logoReady) 1f else 0f
                        translationY = morphTranslationYPx
                        scaleX = sharedScale
                        scaleY = sharedScale
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    }
            ) {
                SharedDarajaLogoTile(
                    bar1Progress = bar1.value,
                    bar2Progress = bar2.value,
                    bar3Progress = bar3.value,
                    diamondAlpha = diamondAlpha.value,
                    reducedMotion = reducedMotion,
                    modifier = Modifier
                        .onGloballyPositioned { coords ->
                            if (!homeMorphStarted && coords.size.width > 0) {
                                val pos = coords.positionInRoot()
                                splashTileCenterInRoot = Offset(
                                    pos.x + coords.size.width / 2f,
                                    pos.y + coords.size.height / 2f
                                )
                                splashTileSizePx = coords.size.width.toFloat()
                            }
                        }
                        .graphicsLayer {
                            if (!shouldShowLoginAfterSplash) {
                                translationX = homeLogoTx
                                translationY = homeLogoTy
                                scaleX = homeLogoScale
                                scaleY = homeLogoScale
                                alpha = homeLogoOverlayAlpha
                                transformOrigin = TransformOrigin(0.5f, 0.5f)
                            }
                        }
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.graphicsLayer {
                        alpha = wordmarkProgress.value * splashUiDissolve
                        translationY = (1f - wordmarkProgress.value) * 16.dp.toPx() + (hm * 18.dp.toPx())
                    }
                ) {
                    DarajaWordmark(fontSize = 28.sp)
                    Text(
                        text = subtitleLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.muted,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Splash bottom progress (calligraphic stroke writer for returning users, clean bar for login) + label + Skip pill
            val footerAlpha = if (shouldShowLoginAfterSplash) {
                (1f - m * 1.45f).coerceIn(0f, 1f)
            } else {
                (1f - hm * 2.4f).coerceIn(0f, 1f)
            }
            if (footerAlpha > 0.01f) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (shouldShowLoginAfterSplash) 10.dp else 8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 38.dp)
                        .graphicsLayer {
                            alpha = footerAlpha
                            translationY = (m + hm) * 14.dp.toPx()
                        }
                ) {
                    if (!shouldShowLoginAfterSplash) {
                        DarajaCalligraphicProgress(
                            progress = splashProgress.value,
                            isArabic = lang == AppLanguage.ARABIC,
                            modifier = Modifier.testTag("splash_calligraphic_loader")
                        )
                        Text(
                            text = preparingAppLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.muted
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .width(120.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (palette.isDark) Color(0xFF34D399).copy(alpha = 0.20f)
                                    else Color(0xFF0D5C3D).copy(alpha = 0.14f)
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = splashProgress.value.coerceIn(0f, 1f)
                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                    }
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(Color(0xFF10B981), Color(0xFF0D5C3D))
                                        )
                                    )
                            )
                        }

                        Text(
                            text = initLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.muted
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.glassCardStrong)
                            .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(999.dp))
                            .darajaTactile(
                                pressedScale = 0.96f,
                                onClick = {
                                    if (!modeLogin) {
                                        if (shouldShowLoginAfterSplash) {
                                            modeLogin = true
                                        } else if (!homeMorphStarted && !dismissStarted) {
                                            homeMorphStarted = true
                                        }
                                    }
                                }
                            )
                            .padding(horizontal = 22.dp, vertical = 9.dp)
                            .testTag("splash_skip_button")
                    ) {
                        Text(
                            text = skipLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.green
                        )
                    }
                }
            }
        }
    }
}

/**
 * Exact 96x96.dp, RoundedCornerShape(28.dp) Daraja logo tile matching the HTML prototype SVG:
 * - 3-stop diagonal gradient: #2BC48A -> #0F6A4A -> #0B5239
 * - Soft outer emerald glow shadow + inner top highlight border
 * - Stepped-stairs bars (s1, s2, s3) popping with staggered springs (translateY + scale + alpha)
 * - Mint diamond (#A7F3D0) floating at SVG (7.5, 5.4) above s1/s2
 * - Diagonal light shimmer sweep (2100ms loop)
 */
@Composable
private fun SharedDarajaLogoTile(
    bar1Progress: Float,
    bar2Progress: Float,
    bar3Progress: Float,
    diamondAlpha: Float,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "shared_logo_shimmer")
    val shimmerX by infinite.animateFloat(
        initialValue = -0.75f,
        targetValue = 1.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shared_logo_shimmer_x"
    )

    val tileShape = RoundedCornerShape(28.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(96.dp)
            .shadow(
                elevation = 20.dp,
                shape = tileShape,
                ambientColor = Color(0xFF10B981).copy(alpha = 0.40f),
                spotColor = Color(0xFF073B27).copy(alpha = 0.46f)
            )
            .clip(tileShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF2BC48A),
                        Color(0xFF0F6A4A),
                        Color(0xFF0B5239)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(180f, 180f)
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.62f),
                        Color.White.copy(alpha = 0.14f),
                        Color.Transparent
                    )
                ),
                shape = tileShape
            )
    ) {
        Canvas(modifier = Modifier.size(62.dp)) {
            val sx = size.width / 24f
            val sy = size.height / 24f

            fun drawStep(
                x: Float,
                y: Float,
                w: Float,
                h: Float,
                rx: Float,
                baseAlpha: Float,
                progress: Float
            ) {
                val p = progress.coerceIn(0f, 1.25f)
                val alphaVal = (progress.coerceIn(0f, 1f) * baseAlpha)
                if (alphaVal <= 0.01f) return
                val stepBottom = (y + h) * sy
                val drawH = h * sy * p
                val dipOffset = (1f - progress.coerceIn(0f, 1f)) * 4f * sy
                drawRoundRect(
                    color = Color.White.copy(alpha = alphaVal),
                    topLeft = Offset(x * sx, stepBottom - drawH + dipOffset),
                    size = Size(w * sx, drawH),
                    cornerRadius = CornerRadius(rx * sx, rx * sy)
                )
            }

            // Exact prototype SVG bars: s1, s2, s3
            drawStep(x = 3f, y = 14f, w = 4.4f, h = 6.2f, rx = 1.6f, baseAlpha = 0.52f, progress = bar1Progress)
            drawStep(x = 9.6f, y = 10f, w = 4.4f, h = 10.2f, rx = 1.6f, baseAlpha = 0.82f, progress = bar2Progress)
            drawStep(x = 16.2f, y = 4.8f, w = 4.8f, h = 15.4f, rx = 1.8f, baseAlpha = 1.0f, progress = bar3Progress)

            // Exact prototype SVG mint diamond: M7.5 3.6 L9.1 5.4 L7.5 7.2 L5.9 5.4 Z
            if (diamondAlpha > 0.01f) {
                val diamond = Path().apply {
                    moveTo(7.5f * sx, 3.6f * sy)
                    lineTo(9.1f * sx, 5.4f * sy)
                    lineTo(7.5f * sx, 7.2f * sy)
                    lineTo(5.9f * sx, 5.4f * sy)
                    close()
                }
                drawPath(
                    path = diamond,
                    color = Color(0xFFA7F3D0).copy(alpha = diamondAlpha.coerceIn(0f, 1f))
                )
            }
        }

        // Diagonal light shimmer sweep across the entire tile (2100ms loop)
        if (!reducedMotion) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val sweep = size.width * shimmerX
                rotate(degrees = 22f, pivot = Offset(size.width / 2f, size.height / 2f)) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.34f),
                                Color.Transparent
                            ),
                            startX = sweep - size.width * 0.28f,
                            endX = sweep + size.width * 0.28f
                        ),
                        topLeft = Offset(-size.width * 0.5f, -size.height * 0.5f),
                        size = Size(size.width * 2f, size.height * 2f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MorphInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val palette = LocalDarajaPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) palette.green else palette.border,
        animationSpec = tween(durationMillis = 160),
        label = "morph_field_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) palette.glassCardStrong else palette.surface2.copy(alpha = if (palette.isDark) 0.72f else 0.78f),
        animationSpec = tween(durationMillis = 160),
        label = "morph_field_bg"
    )

    val shape = RoundedCornerShape(16.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(shape)
            .background(bgColor)
            .border(BorderStroke(1.5.dp, borderColor), shape = shape)
            .padding(start = 14.dp, end = if (trailingContent != null) 4.dp else 14.dp)
    ) {
        Icon(
            imageVector = leadingIcon,
            contentDescription = placeholder,
            tint = if (isFocused) palette.green else palette.muted,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier.weight(1f)
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted,
                    maxLines = 1
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.ink),
                cursorBrush = SolidColor(palette.green),
                visualTransformation = visualTransformation,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                interactionSource = interactionSource,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (trailingContent != null) {
            trailingContent()
        }
    }
}
