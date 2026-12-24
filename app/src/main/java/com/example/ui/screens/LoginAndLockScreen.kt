package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.network.NetworkFailureCategory
import com.example.security.BiometricLockHelper
import com.example.ui.components.DarajaLogoMark
import com.example.ui.components.DarajaWordmark
import com.example.ui.components.GlassCard
import com.example.ui.components.MiniStairsWave
import com.example.ui.components.MintIconBadge
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import com.example.viewmodel.BannerNotice
import com.example.viewmodel.DarajaUiState

/**
 * Daraja (درجة) Login Screen:
 * - Soft ambient green blur orbs
 * - Top bar: AR/FR/EN pills + replay splash logo icon + theme toggle
 * - 80.dp rounded 24.dp stepped-stairs logo with sheen sweep + درجة | Daraja
 * - 24.dp glass form card with رقم التسجيل الجامعي, password + eye toggle, terms checkbox
 * - #1B6B4A submit button with MiniStairsWave loader when signing in
 * - Preserves diagnosticDetailText on login failure
 */
@Composable
fun LoginScreen(
    uiState: DarajaUiState,
    onLogin: (String, String) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onToggleTheme: (Boolean) -> Unit = {},
    onOpenContractAudit: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val lang = LocalAppLanguage.current
    val palette = LocalDarajaPalette.current
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var acceptedTerms by rememberSaveable { mutableStateOf(true) }
    var localValidationError by remember { mutableStateOf<String?>(null) }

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

    val termsLabel = when (lang) {
        AppLanguage.ARABIC -> "تذكر الجلسة بأمان دون حفظ كلمة المرور"
        AppLanguage.FRENCH -> "Rester connecté sans enregistrer le mot de passe"
        AppLanguage.ENGLISH -> "Remember session securely without saving password"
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
    ) {
        // Ambient green blur orbs
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 70.dp, y = (-40).dp)
                .size(210.dp)
                .blur(58.dp)
                .clip(CircleShape)
                .background(Color(0xFF6FD49B).copy(alpha = if (palette.isDark) 0.14f else 0.22f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-70).dp, y = 40.dp)
                .size(240.dp)
                .blur(64.dp)
                .clip(CircleShape)
                .background(Color(0xFF2E7D52).copy(alpha = if (palette.isDark) 0.18f else 0.14f))
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top controls bar: AR/FR/EN pills + replay logo icon + theme toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.surface)
                        .border(BorderStroke(1.dp, palette.border), RoundedCornerShape(999.dp))
                        .padding(3.dp)
                ) {
                    listOf(
                        AppLanguage.ARABIC to "AR",
                        AppLanguage.FRENCH to "FR",
                        AppLanguage.ENGLISH to "EN"
                    ).forEach { (appLang, code) ->
                        val active = lang == appLang
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) Color(0xFF1B6B4A) else Color.Transparent)
                                .clickable { onSelectLanguage(appLang) }
                                .padding(horizontal = 12.dp)
                                .testTag("login_lang_${code.lowercase()}")
                        ) {
                            Text(
                                text = code,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (active) Color.White else palette.muted
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { onToggleTheme(!palette.isDark) },
                    modifier = Modifier.testTag("login_theme_toggle")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.surface)
                            .border(BorderStroke(1.dp, palette.border), CircleShape)
                    ) {
                        Icon(
                            imageVector = if (palette.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Toggle theme",
                            tint = palette.green,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
            ) {
                // 80.dp rounded 24.dp stepped-stairs logo with sheen sweep
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DarajaLogoMark(
                        size = 80.dp,
                        animated = true,
                        showHalo = true,
                        showSheen = true,
                        modifier = Modifier.clip(RoundedCornerShape(24.dp))
                    )
                    DarajaWordmark(fontSize = 28.sp)
                    Text(
                        text = subtitleLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted,
                        textAlign = TextAlign.Center
                    )
                }

                // 24.dp Glass Form Card
                GlassCard(
                    cornerRadius = 24.dp,
                    contentPadding = 20.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = strings.loginTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )

                        DarajaInputField(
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
                            modifier = Modifier.testTag("login_username_input")
                        )

                        DarajaInputField(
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
                                onDone = {
                                    if (canSubmit) submitAction()
                                }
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
                            modifier = Modifier.testTag("login_password_input")
                        )

                        // Remember-me / secure session checkbox
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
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
                                    .background(if (acceptedTerms) Color(0xFF1B6B4A) else palette.surface2)
                                    .border(
                                        width = 1.5.dp,
                                        color = if (acceptedTerms) Color(0xFF1B6B4A) else palette.border,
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

                        // #1B6B4A Submit button with MiniStairsWave loader
                        val buttonShape = RoundedCornerShape(18.dp)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .shadow(
                                    elevation = if (canSubmit) 8.dp else 0.dp,
                                    shape = buttonShape,
                                    ambientColor = palette.greenGlow,
                                    spotColor = Color(0xFF1B6B4A).copy(alpha = 0.25f)
                                )
                                .clip(buttonShape)
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = listOf(Color(0xFF1B6B4A), Color(0xFF114831))
                                    ),
                                    alpha = if (canSubmit) 1f else 0.55f
                                )
                                .clickable(enabled = canSubmit, onClick = submitAction)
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
        }
    }
}

@Composable
private fun DarajaInputField(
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
        label = "login_field_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) palette.surface else palette.surface2,
        animationSpec = tween(durationMillis = 160),
        label = "login_field_bg"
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

/**
 * Full-screen matte-glass App Lock Screen featuring the درجة logo,
 * automatic Android BiometricPrompt trigger (API 28+) with KeyguardManager fallback (API 24-27),
 * optional PIN input, and password login fallback button.
 */
@Composable
fun AppLockOverlayScreen(
    isBiometricEnabled: Boolean,
    isPinConfigured: Boolean,
    onBiometricSuccess: () -> Unit,
    onAwaitingSystemBiometric: (Boolean) -> Unit,
    onUnlockWithPin: (String) -> Boolean,
    onFallbackToPasswordLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val activity = remember(context) { context.findHostActivity() }

    var pinInput by rememberSaveable { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    var biometricError by remember { mutableStateOf<String?>(null) }

    val promptTitle = when (lang) {
        AppLanguage.ARABIC -> "فتح تطبيق درجة"
        AppLanguage.FRENCH -> "Déverrouiller Daraja"
        AppLanguage.ENGLISH -> "Unlock Daraja"
    }
    val promptSubtitle = when (lang) {
        AppLanguage.ARABIC -> "تحقق بالبصمة أو الوجه للوصول إلى حسابك"
        AppLanguage.FRENCH -> "Vérifiez votre identité pour accéder à votre compte"
        AppLanguage.ENGLISH -> "Verify your identity to access your account"
    }
    val passwordFallbackLabel = when (lang) {
        AppLanguage.ARABIC -> "تسجيل الدخول بكلمة المرور"
        AppLanguage.FRENCH -> "Se connecter avec le mot de passe"
        AppLanguage.ENGLISH -> "Sign in with password"
    }
    val biometricBtnLabel = when (lang) {
        AppLanguage.ARABIC -> "فتح بالبصمة أو الوجه"
        AppLanguage.FRENCH -> "Déverrouiller par biométrie"
        AppLanguage.ENGLISH -> "Unlock with Biometrics"
    }

    val legacyCredentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        onAwaitingSystemBiometric(false)
        if (result.resultCode == Activity.RESULT_OK) {
            onBiometricSuccess()
        }
    }

    val launchBiometric: () -> Unit = {
        biometricError = null
        val host = activity
        if (host != null && BiometricLockHelper.canAuthenticate(context)) {
            onAwaitingSystemBiometric(true)
            val started = BiometricLockHelper.promptBiometric(
                activity = host,
                title = promptTitle,
                subtitle = promptSubtitle,
                negativeButtonText = passwordFallbackLabel,
                onSuccess = {
                    onAwaitingSystemBiometric(false)
                    onBiometricSuccess()
                },
                onFallbackToPassword = {
                    onAwaitingSystemBiometric(false)
                    onFallbackToPasswordLogin()
                },
                onError = { msg ->
                    onAwaitingSystemBiometric(false)
                    if (msg.isNotBlank()) biometricError = msg
                },
                onCancelled = {
                    onAwaitingSystemBiometric(false)
                }
            )
            if (!started) {
                val intent = BiometricLockHelper.createLegacyCredentialIntent(
                    context = context,
                    title = promptTitle,
                    subtitle = promptSubtitle
                )
                if (intent != null) {
                    legacyCredentialLauncher.launch(intent)
                } else {
                    onAwaitingSystemBiometric(false)
                }
            }
        }
    }

    LaunchedEffect(isBiometricEnabled) {
        if (isBiometricEnabled) {
            launchBiometric()
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .padding(20.dp)
            .testTag("app_lock_overlay")
    ) {
        GlassCard(
            cornerRadius = 28.dp,
            contentPadding = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                DarajaLogoMark(
                    size = 76.dp,
                    animated = true,
                    showHalo = true,
                    showSheen = false
                )
                DarajaWordmark(fontSize = 22.sp, compact = true)

                Text(
                    text = promptTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isBiometricEnabled) promptSubtitle else strings.enterPinPrompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted,
                    textAlign = TextAlign.Center
                )

                if (!biometricError.isNullOrBlank()) {
                    Text(
                        text = biometricError.orEmpty(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.roseFg,
                        textAlign = TextAlign.Center
                    )
                }

                if (isBiometricEnabled) {
                    Button(
                        onClick = launchBiometric,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1B6B4A),
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("unlock_biometric_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(biometricBtnLabel, fontWeight = FontWeight.Bold)
                    }
                }

                if (isPinConfigured) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            if (it.length <= 4 && it.all { ch -> ch.isDigit() }) {
                                pinInput = it
                                pinError = false
                            }
                        },
                        label = { Text(strings.pinDigitsLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done
                        ),
                        isError = pinError,
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.green,
                            unfocusedBorderColor = palette.border,
                            focusedContainerColor = palette.surface,
                            unfocusedContainerColor = palette.surface2
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unlock_pin_input")
                    )

                    Button(
                        onClick = {
                            if (!onUnlockWithPin(pinInput)) {
                                pinError = true
                                pinInput = ""
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.green,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("unlock_pin_button")
                    ) {
                        Text(strings.unlockButton, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = onFallbackToPasswordLogin,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, palette.border),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = palette.surface2,
                        contentColor = palette.ink
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("lock_password_fallback_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(passwordFallbackLabel, color = palette.ink, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun Context.findHostActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
