package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.network.NetworkFailureCategory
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
 * Unified Splash -> Login Morph Experience matching the Pearl-Mint / Obsidian-Emerald prototype:
 * - Splash phase (~2.1s): centered 96x96.dp rounded (28.dp) emerald tile with 3 sequentially rising
 *   white stair bars (delays 100/260/420ms, spring overshoot) + #A7F3D0 diamond cap + diagonal
 *   shimmer sweep (2.1s loop), kinetic wordmark (380ms delay), bottom 120x5.dp progress bar, and
 *   "تخطي" pill button.
 * - Morph transition (780ms, CubicBezierEasing(0.22f, 1f, 0.36f, 1f)):
 *   expanding rounded emerald glow ring (scale 0.95 -> 4.2, alpha 0.9 -> 0), the EXACT SAME logo +
 *   wordmark glides upward from 44% to 19% height and scales 1.0 -> 0.76, frosted-glass Login card
 *   slides up (28.dp -> 0.dp, scale 0.94 -> 1.0) with staggered fields (200/270/340/410/480ms),
 *   and MiniStairsWave animates inside the Sign-In button while authenticating.
 */
@Composable
fun EntryOverlay(
    uiState: DarajaUiState,
    onLogin: (String, String) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onToggleTheme: (Boolean) -> Unit = {},
    onOpenContractAudit: () -> Unit = {},
    startInLoginMode: Boolean = false,
    onSplashComplete: () -> Unit = {},
    isReplayMode: Boolean = false,
    onExitReplay: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val lang = LocalAppLanguage.current
    val palette = LocalDarajaPalette.current
    val focusManager = LocalFocusManager.current
    val reducedMotion = rememberReducedMotion()
    val scrollState = rememberScrollState()

    if (isReplayMode) {
        BackHandler(onBack = onExitReplay)
    }

    // Core morph state: false = Splash phase, true = Login phase
    var modeLogin by rememberSaveable(isReplayMode) {
        mutableStateOf(startInLoginMode && !isReplayMode)
    }

    // Login form state
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var acceptedTerms by rememberSaveable { mutableStateOf(true) }
    var localValidationError by remember { mutableStateOf<String?>(null) }

    // Sequential bar animations inside the 96x96.dp logo tile
    val bar1Scale = remember { Animatable(if (reducedMotion || modeLogin) 1f else 0f) }
    val bar2Scale = remember { Animatable(if (reducedMotion || modeLogin) 1f else 0f) }
    val bar3Scale = remember { Animatable(if (reducedMotion || modeLogin) 1f else 0f) }
    val capAlpha = remember { Animatable(if (reducedMotion || modeLogin) 1f else 0f) }
    val wordmarkProgress = remember { Animatable(if (reducedMotion || modeLogin) 1f else 0f) }
    val splashProgress = remember { Animatable(if (reducedMotion || modeLogin) 1f else 0f) }

    // Morph transition animations (Splash -> Login)
    val morphProgress = remember { Animatable(if (modeLogin) 1f else 0f) }
    val glowRingProgress = remember { Animatable(0f) }

    // Staggered login card & field animations
    val field1 = remember { Animatable(if (modeLogin && reducedMotion) 1f else 0f) }
    val field2 = remember { Animatable(if (modeLogin && reducedMotion) 1f else 0f) }
    val field3 = remember { Animatable(if (modeLogin && reducedMotion) 1f else 0f) }
    val field4 = remember { Animatable(if (modeLogin && reducedMotion) 1f else 0f) }
    val field5 = remember { Animatable(if (modeLogin && reducedMotion) 1f else 0f) }

    val skipLabel = when (lang) {
        AppLanguage.ARABIC -> "تخطي"
        AppLanguage.FRENCH -> "Passer"
        AppLanguage.ENGLISH -> "Skip"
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
    val closePreviewLabel = when (lang) {
        AppLanguage.ARABIC -> "العودة للتطبيق"
        AppLanguage.FRENCH -> "Retour à l'app"
        AppLanguage.ENGLISH -> "Back to app"
    }

    // Play Splash intro & auto-advance at 2.1s
    LaunchedEffect(modeLogin) {
        if (!modeLogin) {
            if (reducedMotion) {
                bar1Scale.snapTo(1f)
                bar2Scale.snapTo(1f)
                bar3Scale.snapTo(1f)
                capAlpha.snapTo(1f)
                wordmarkProgress.snapTo(1f)
                splashProgress.snapTo(1f)
                delay(450L)
                modeLogin = true
                onSplashComplete()
                return@LaunchedEffect
            }

            launch {
                delay(100L)
                bar1Scale.animateTo(
                    1f,
                    spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow)
                )
            }
            launch {
                delay(260L)
                bar2Scale.animateTo(
                    1f,
                    spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow)
                )
            }
            launch {
                delay(420L)
                bar3Scale.animateTo(
                    1f,
                    spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow)
                )
            }
            launch {
                delay(560L)
                capAlpha.animateTo(1f, tween(340, easing = DarajaSpatialEasing))
            }
            launch {
                delay(380L)
                wordmarkProgress.animateTo(1f, tween(520, easing = DarajaSpatialEasing))
            }
            launch {
                splashProgress.animateTo(1f, tween(2100, easing = LinearEasing))
                if (!modeLogin) {
                    modeLogin = true
                    onSplashComplete()
                }
            }
        } else {
            // Ensure splash visuals are fully settled before/during morph
            bar1Scale.snapTo(1f)
            bar2Scale.snapTo(1f)
            bar3Scale.snapTo(1f)
            capAlpha.snapTo(1f)
            wordmarkProgress.snapTo(1f)
            splashProgress.snapTo(1f)

            if (reducedMotion) {
                morphProgress.snapTo(1f)
                field1.snapTo(1f)
                field2.snapTo(1f)
                field3.snapTo(1f)
                field4.snapTo(1f)
                field5.snapTo(1f)
                return@LaunchedEffect
            }

            if (morphProgress.value < 0.99f) {
                launch {
                    glowRingProgress.snapTo(0f)
                    glowRingProgress.animateTo(
                        1f,
                        tween(durationMillis = 820, easing = DarajaSpatialEasing)
                    )
                }
                launch {
                    morphProgress.animateTo(
                        1f,
                        tween(durationMillis = 780, easing = DarajaSpatialEasing)
                    )
                }
            }

            // Staggered login fields (200ms, 270ms, 340ms, 410ms, 480ms)
            launch {
                delay(200L)
                field1.animateTo(1f, tween(420, easing = DarajaSpatialEasing))
            }
            launch {
                delay(270L)
                field2.animateTo(1f, tween(420, easing = DarajaSpatialEasing))
            }
            launch {
                delay(340L)
                field3.animateTo(1f, tween(420, easing = DarajaSpatialEasing))
            }
            launch {
                delay(410L)
                field4.animateTo(1f, tween(420, easing = DarajaSpatialEasing))
            }
            launch {
                delay(480L)
                field5.animateTo(1f, tween(420, easing = DarajaSpatialEasing))
            }
        }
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
        if (isReplayMode) {
            onExitReplay()
        } else if (!acceptedTerms) {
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .testTag(if (!modeLogin) "daraja_splash_screen" else "daraja_entry_login")
    ) {
        val containerH = maxHeight
        val m = morphProgress.value

        // Brand node center Y glides smoothly from 44% -> 19% of screen height
        val brandCenterY: Dp = (containerH * (0.44f + (0.19f - 0.44f) * m))
        val brandScale = 1f + (0.76f - 1f) * m

        // Expanding rounded emerald glow ring at 44% height during morph
        val glowP = glowRingProgress.value
        if (modeLogin && glowP > 0.005f && glowP < 0.995f) {
            val ringScale = 0.95f + (4.2f - 0.95f) * glowP
            val ringAlpha = ((1f - glowP) * 0.90f).coerceIn(0f, 1f)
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
                        width = 3.dp,
                        color = Color(0xFF10B981),
                        shape = RoundedCornerShape(32.dp)
                    )
            )
        }

        // Top controls bar fading in once morph starts
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .graphicsLayer {
                    alpha = m
                    translationY = (1f - m) * -18f
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassLanguageDropdownButton(
                    selectedLanguage = lang,
                    onSelectLanguage = onSelectLanguage,
                    compact = true,
                    testTag = "login_lang_dropdown"
                )
                if (isReplayMode) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surface2)
                            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                            .darajaTactile(onClick = onExitReplay)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("exit_replay_entry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = closePreviewLabel,
                            tint = palette.ink,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = closePreviewLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                    }
                }
            }

            ThemeToggleSpinButton(
                isDark = palette.isDark,
                onToggle = { onToggleTheme(!palette.isDark) },
                testTag = "login_theme_toggle"
            )
        }

        // Frosted Glass Login Card sliding up & fading in smoothly under the morphed brand header
        if (m > 0.02f) {
            val cardAlpha = ((m - 0.12f) / 0.88f).coerceIn(0f, 1f)
            val cardOffsetY = (1f - cardAlpha) * 28f
            val cardScale = 0.94f + 0.06f * cardAlpha

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(modifier = Modifier.height((containerH * 0.31f).coerceAtLeast(218.dp)))

                DarajaGlassCard(
                    cornerRadius = 26.dp,
                    contentPadding = 20.dp,
                    elevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .graphicsLayer {
                            alpha = cardAlpha
                            translationY = cardOffsetY.dp.toPx()
                            scaleX = cardScale
                            scaleY = cardScale
                        }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Field 1 (200ms): Heading
                        Text(
                            text = strings.loginTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink,
                            modifier = Modifier.graphicsLayer {
                                alpha = field1.value
                                translationY = (1f - field1.value) * 16f
                            }
                        )

                        // Field 2 (270ms): Registration Number
                        EntryInputField(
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
                                    alpha = field2.value
                                    translationY = (1f - field2.value) * 16f
                                }
                                .testTag("login_username_input")
                        )

                        // Field 3 (340ms): Password + eye toggle
                        EntryInputField(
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
                                    alpha = field3.value
                                    translationY = (1f - field3.value) * 16f
                                }
                                .testTag("login_password_input")
                        )

                        // Field 4 (410ms): Secure session checkbox
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    alpha = field4.value
                                    translationY = (1f - field4.value) * 14f
                                }
                                .clip(RoundedCornerShape(12.dp))
                                .darajaTactile(playSound = false) {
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

                        // Field 5 (480ms): Emerald Submit button with MiniStairsWave loader
                        val buttonShape = RoundedCornerShape(18.dp)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    alpha = field5.value
                                    translationY = (1f - field5.value) * 14f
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
                                    text = if (isReplayMode) closePreviewLabel else strings.signInButton,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))
            }
        }

        // EXACT SAME brand node (96x96.dp tile + wordmark + tagline) gliding from 44% -> 19% & scaling 1.0 -> 0.76
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (brandCenterY - 82.dp).coerceAtLeast(50.dp))
                .graphicsLayer {
                    scaleX = brandScale
                    scaleY = brandScale
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                }
        ) {
            MorphingDarajaLogoTile(
                bar1 = bar1Scale.value,
                bar2 = bar2Scale.value,
                bar3 = bar3Scale.value,
                capAlpha = capAlpha.value,
                reducedMotion = reducedMotion
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.graphicsLayer {
                    alpha = wordmarkProgress.value
                    translationY = (1f - wordmarkProgress.value) * 18f
                }
            ) {
                DarajaWordmark(fontSize = 30.sp)
                Text(
                    text = subtitleLabel,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.muted,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Bottom Splash Progress Bar (120x5.dp) + frosted "تخطي" pill button
        if (m < 0.99f) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 38.dp)
                    .alpha((1f - m * 1.4f).coerceIn(0f, 1f))
            ) {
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

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.surface2)
                        .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(999.dp))
                        .darajaTactile(
                            onClick = {
                                if (!modeLogin) {
                                    modeLogin = true
                                    onSplashComplete()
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

/**
 * 96x96.dp, 28.dp radius emerald gradient tile (#2BC48A -> #0F6A4A -> #0B5239)
 * with 3 sequentially ascending white bars (s1, s2, s3), mint diamond cap (#A7F3D0),
 * and a silky diagonal white shimmer sweep (2.1s infinite loop).
 */
@Composable
private fun MorphingDarajaLogoTile(
    bar1: Float,
    bar2: Float,
    bar3: Float,
    capAlpha: Float,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "entry_logo_shimmer")
    val shimmerProgress by infinite.animateFloat(
        initialValue = -0.7f,
        targetValue = 1.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "entry_logo_shimmer_x"
    )

    val tileShape = RoundedCornerShape(28.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(96.dp)
            .shadow(
                elevation = 18.dp,
                shape = tileShape,
                ambientColor = Color(0xFF10B981).copy(alpha = 0.36f),
                spotColor = Color(0xFF09442D).copy(alpha = 0.42f)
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
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.55f),
                        Color.White.copy(alpha = 0.10f)
                    )
                ),
                shape = tileShape
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val baseBottom = h * 0.78f
            val barWidth = w * 0.155f
            val radius = CornerRadius(w * 0.045f, w * 0.045f)

            // s1 (left / shortest)
            val s1H = h * 0.24f * bar1.coerceIn(0f, 1.25f)
            if (s1H > 1f) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.90f),
                    topLeft = Offset(w * 0.205f, baseBottom - s1H),
                    size = Size(barWidth, s1H),
                    cornerRadius = radius
                )
            }
            // s2 (middle / medium)
            val s2H = h * 0.38f * bar2.coerceIn(0f, 1.25f)
            if (s2H > 1f) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.95f),
                    topLeft = Offset(w * 0.422f, baseBottom - s2H),
                    size = Size(barWidth, s2H),
                    cornerRadius = radius
                )
            }
            // s3 (right / tallest)
            val s3H = h * 0.52f * bar3.coerceIn(0f, 1.25f)
            if (s3H > 1f) {
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(w * 0.640f, baseBottom - s3H),
                    size = Size(barWidth, s3H),
                    cornerRadius = radius
                )
            }

            // Mint diamond cap (#A7F3D0) floating above s3
            if (capAlpha > 0.02f) {
                val cx = w * 0.717f
                val cy = baseBottom - h * 0.52f - h * 0.095f
                val d = w * 0.068f
                val diamond = Path().apply {
                    moveTo(cx, cy - d)
                    lineTo(cx + d, cy)
                    lineTo(cx, cy + d)
                    lineTo(cx - d, cy)
                    close()
                }
                drawPath(
                    path = diamond,
                    color = Color(0xFFA7F3D0).copy(alpha = capAlpha.coerceIn(0f, 1f))
                )
            }

            // Diagonal white shimmer sweep (2.1s loop)
            if (!reducedMotion) {
                val sweepCenter = w * shimmerProgress
                rotate(degrees = 24f, pivot = Offset(w / 2f, h / 2f)) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.30f),
                                Color.Transparent
                            ),
                            startX = sweepCenter - w * 0.28f,
                            endX = sweepCenter + w * 0.28f
                        ),
                        topLeft = Offset(-w * 0.5f, -h * 0.5f),
                        size = Size(w * 2f, h * 2f)
                    )
                }
            }
        }
    }
}

@Composable
private fun EntryInputField(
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
        label = "entry_field_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) palette.glassCardStrong else palette.surface2.copy(alpha = if (palette.isDark) 0.72f else 0.78f),
        animationSpec = tween(durationMillis = 160),
        label = "entry_field_bg"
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
