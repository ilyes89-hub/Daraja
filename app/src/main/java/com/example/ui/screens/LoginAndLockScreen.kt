package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.GradeCoral
import com.example.ui.theme.LocalDarajaStrings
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
            // App Logo + App Name
            DarajaLogoEmblem()

            Text(
                text = strings.appName,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            // Login Card
            GlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.loginTitle,
                        style = MaterialTheme.typography.titleMedium,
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
                                imageVector = Icons.Outlined.Person,
                                contentDescription = strings.registrationNumberLabel,
                                tint = AuroraCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AuroraCyan,
                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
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
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = strings.passwordLabel,
                                tint = AuroraViolet,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showPassword) strings.hidePasswordLabel else strings.showPasswordLabel,
                                    modifier = Modifier.size(20.dp)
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
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AuroraCyan,
                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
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
                                color = GradeCoral,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_error_banner")
                            )
                            if (diagnosticDetailText != null) {
                                Text(
                                    text = BidiText.ltr(diagnosticDetailText),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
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
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AuroraViolet,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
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

@Composable
private fun DarajaLogoEmblem() {
    Canvas(modifier = Modifier.size(56.dp)) {
        val w = size.width
        val h = size.height
        if (w > 1f && h > 1f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AuroraViolet.copy(alpha = 0.28f), Color.Transparent),
                    radius = maxOf(w * 0.5f, 4f)
                ),
                radius = maxOf(w * 0.5f, 4f)
            )
            val capPath = Path().apply {
                moveTo(w * 0.5f, h * 0.18f)
                lineTo(w * 0.86f, h * 0.38f)
                lineTo(w * 0.5f, h * 0.58f)
                lineTo(w * 0.14f, h * 0.38f)
                close()
            }
            drawPath(
                path = capPath,
                color = AuroraCyan,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
            drawLine(
                color = AuroraViolet,
                start = Offset(w * 0.28f, h * 0.68f),
                end = Offset(w * 0.72f, h * 0.68f),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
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
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = strings.lockScreenTitle,
                    tint = AuroraCyan,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = strings.lockScreenTitle,
                    style = MaterialTheme.typography.titleMedium,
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
                    shape = RoundedCornerShape(16.dp),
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
                        containerColor = AuroraViolet,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("unlock_pin_button")
                ) {
                    Text(strings.unlockButton, fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onWipeAndLogout,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, GradeCoral.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(strings.wipeAndLogoutButton, color = GradeCoral)
                }
            }
        }
    }
}
