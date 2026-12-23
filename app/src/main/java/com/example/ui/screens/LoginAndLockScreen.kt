package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.network.NetworkFailureCategory
import com.example.ui.components.GlassCard
import com.example.ui.components.MintIconBadge
import com.example.ui.theme.BadgeSettingsBg
import com.example.ui.theme.BadgeSettingsFg
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MatteCardBorder
import com.example.ui.theme.MatteDarkBorder
import com.example.ui.theme.MatteDarkPrimary
import com.example.ui.theme.MatteDarkTinted
import com.example.ui.theme.MatteHeroSurface
import com.example.ui.theme.MattePrimary
import com.example.ui.theme.MatteTextMuted
import com.example.ui.theme.MatteTextPrimary
import com.example.ui.theme.MatteTintedSurface
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.viewmodel.BannerNotice
import com.example.viewmodel.DarajaUiState

/**
 * Clean, distraction-free Login Screen:
 * Only:
 * 1. App logo & app name
 * 2. Title
 * 3. Registration number field
 * 4. Password field (with show/hide toggle)
 * 5. One small error line under the fields (in the selected language only)
 * 6. Login button
 * Handles keyboard insets (`imePadding()` + `verticalScroll`) so the focused field and button stay visible.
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
    val isDark = LocalIsDarkTheme.current
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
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
    val canSubmit = !uiState.isSigningIn && uiState.loginBackoffRemainingSeconds == 0

    val submitAction = {
        focusManager.clearFocus()
        if (username.isBlank() || password.isEmpty()) {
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
            .padding(16.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(vertical = 16.dp)
        ) {
            // Clean typographic header (no decorative logo or spinning artwork)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) MaterialTheme.colorScheme.onSurface else MatteTextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.appSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else MatteTextMuted,
                    textAlign = TextAlign.Center
                )
            }

            // Login Card
            val accentColor = if (isDark) MatteDarkPrimary else MattePrimary
            val borderColor = if (isDark) MatteDarkBorder else MatteCardBorder
            val fieldBg = if (isDark) MatteDarkTinted else MatteTintedSurface
            val errorFg = if (isDark) Color(0xFFE58288) else StatusErrorFg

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
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            username = it
                            localValidationError = null
                        },
                        label = { Text(strings.registrationNumberLabel) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = strings.registrationNumberLabel,
                                tint = accentColor,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = borderColor,
                            focusedContainerColor = fieldBg,
                            unfocusedContainerColor = fieldBg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_username_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            localValidationError = null
                        },
                        label = { Text(strings.passwordLabel) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = strings.passwordLabel,
                                tint = accentColor,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showPassword) strings.hidePasswordLabel else strings.showPasswordLabel,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (canSubmit) submitAction()
                            }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = borderColor,
                            focusedContainerColor = fieldBg,
                            unfocusedContainerColor = fieldBg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input")
                    )

                    // Single small error line under the fields
                    if (displayedError != null) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = displayedError,
                                style = MaterialTheme.typography.labelSmall,
                                color = errorFg,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_error_banner")
                            )
                            if (diagnosticDetailText != null) {
                                Text(
                                    text = BidiText.ltr(diagnosticDetailText),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("login_error_diagnostic")
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = submitAction,
                        enabled = canSubmit,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MatteHeroSurface,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("login_submit_button")
                    ) {
                        if (uiState.isSigningIn) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.signingIn,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Text(
                                text = strings.signInButton,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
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
    val isDark = LocalIsDarkTheme.current
    val borderColor = if (isDark) MatteDarkBorder else MatteCardBorder
    val fieldBg = if (isDark) MatteDarkTinted else MatteTintedSurface
    val errorFg = if (isDark) Color(0xFFE58288) else StatusErrorFg
    val errorBg = if (isDark) Color(0xFF3C1A1E) else StatusErrorBg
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
                    tint = if (isDark) MatteDarkPrimary else BadgeSettingsFg,
                    backgroundColor = if (isDark) MatteDarkTinted else BadgeSettingsBg,
                    containerSize = 52.dp,
                    iconSize = 26.dp,
                    cornerRadius = 14.dp
                )
                Text(
                    text = strings.lockScreenTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.enterPinPrompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MattePrimary,
                        unfocusedBorderColor = borderColor,
                        focusedContainerColor = fieldBg,
                        unfocusedContainerColor = fieldBg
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
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MatteHeroSurface,
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("unlock_pin_button")
                ) {
                    Text(strings.unlockButton, fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onWipeAndLogout,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, borderColor),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = errorBg,
                        contentColor = errorFg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(strings.wipeAndLogoutButton, color = errorFg, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
