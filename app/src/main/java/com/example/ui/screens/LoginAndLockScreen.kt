package com.example.ui.screens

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.ui.components.DarajaLogoMark
import com.example.ui.components.DarajaWordmark
import com.example.ui.components.GlassCard
import com.example.ui.components.MintIconBadge
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import com.example.viewmodel.BannerNotice
import com.example.viewmodel.DarajaUiState

/**
 * Daraja Login Screen:
 * - Centered 100.dp animated logo with halo pulse
 * - "دارجة" (34.sp bold) & "منصة الجامعة الذكية"
 * - 54.dp height inputs (16.dp radius, 1.5.dp border with green focus ring + password toggle)
 * - Terms checkbox (22.dp, 7.dp radius)
 * - Full-width 56.dp gradient login button (#1DBF6E → #0D8A4F → #0A6B3D)
 * - Diagnostic summary shown below error banner when login fails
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
        AppLanguage.ARABIC -> "أوافق على استخدام بياناتي للاتصال المباشر والآمن بمنصة PROGRES دون حفظ كلمة المرور"
        AppLanguage.FRENCH -> "J'accepte la connexion directe et sécurisée à PROGRES sans enregistrer le mot de passe"
        AppLanguage.ENGLISH -> "I agree to direct, secure PROGRES login without saving my password"
    }
    val subtitleLabel = when (lang) {
        AppLanguage.ARABIC -> "منصة الجامعة الذكية"
        AppLanguage.FRENCH -> "Plateforme universitaire intelligente"
        AppLanguage.ENGLISH -> "Smart University Companion"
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
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(vertical = 12.dp)
        ) {
            // Centered 100.dp animated logo with halo pulse + brand wordmark
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DarajaLogoMark(
                    size = 100.dp,
                    animated = true,
                    showHalo = true
                )
                DarajaWordmark(fontSize = 34.sp)
                Text(
                    text = subtitleLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted,
                    textAlign = TextAlign.Center
                )
            }

            // Login Form Card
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
                        placeholder = strings.registrationNumberLabel,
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

                    // Terms checkbox (22.dp, 7.dp radius) with 48.dp touch target row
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
                                .background(if (acceptedTerms) palette.green else palette.surface2)
                                .border(
                                    width = 1.5.dp,
                                    color = if (acceptedTerms) palette.green else palette.border,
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

                    // Error banner + diagnostic summary
                    if (displayedError != null) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.dangerSoft)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = displayedError,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.danger,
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

                    // Full-width gradient login button (56.dp, 16.dp radius)
                    val buttonShape = RoundedCornerShape(16.dp)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .shadow(
                                elevation = if (canSubmit) 8.dp else 0.dp,
                                shape = buttonShape,
                                ambientColor = palette.greenGlow,
                                spotColor = palette.greenGlow
                            )
                            .clip(buttonShape)
                            .background(
                                brush = palette.brandGradientBrush,
                                alpha = if (canSubmit) 1f else 0.5f
                            )
                            .clickable(enabled = canSubmit, onClick = submitAction)
                            .testTag("login_submit_button")
                    ) {
                        if (uiState.isSigningIn) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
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
 * Full-screen PIN Lock Overlay shown when the app returns from >60s in background
 * or on cold start if PIN Lock is enabled.
 */
@Composable
fun AppLockOverlayScreen(
    onUnlockWithPin: (String) -> Boolean,
    onWipeAndLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val palette = LocalDarajaPalette.current
    var pinInput by rememberSaveable { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .padding(16.dp)
            .testTag("app_lock_overlay")
    ) {
        GlassCard(
            cornerRadius = 24.dp,
            contentPadding = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                MintIconBadge(
                    icon = Icons.Rounded.Lock,
                    contentDescription = strings.lockScreenTitle,
                    tint = palette.green,
                    backgroundColor = palette.greenSoft,
                    containerSize = 52.dp,
                    iconSize = 26.dp,
                    cornerRadius = 16.dp
                )
                Text(
                    text = strings.lockScreenTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.enterPinPrompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted,
                    textAlign = TextAlign.Center
                )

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

                OutlinedButton(
                    onClick = onWipeAndLogout,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = palette.dangerSoft,
                        contentColor = palette.danger
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(strings.wipeAndLogoutButton, color = palette.danger, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
