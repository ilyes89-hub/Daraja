package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppLanguage
import com.example.security.BiometricLockHelper
import com.example.security.EncryptedAcademicCache
import com.example.ui.components.DarajaLogoMark
import com.example.ui.components.DarajaWordmark
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import kotlinx.coroutines.delay

/**
 * Full-screen matte-glass App Lock Screen featuring the درجة logo,
 * automatic Android BiometricPrompt trigger (API 28+) with KeyguardManager fallback (API 24-27),
 * optional PIN input, and password login fallback button.
 */
@Composable
fun AppLockOverlayScreen(
    isBiometricEnabled: Boolean,
    isPinConfigured: Boolean,
    pinFailedAttempts: Int = 0,
    pinLockoutUntilMs: Long = 0L,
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

    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    var biometricError by remember { mutableStateOf<String?>(null) }
    var remainingLockoutSeconds by remember(pinLockoutUntilMs) {
        val remMs = (pinLockoutUntilMs - System.currentTimeMillis()).coerceAtLeast(0L)
        mutableIntStateOf(((remMs + 999L) / 1000L).toInt())
    }
    LaunchedEffect(pinLockoutUntilMs) {
        while (pinLockoutUntilMs > System.currentTimeMillis()) {
            val remMs = (pinLockoutUntilMs - System.currentTimeMillis()).coerceAtLeast(0L)
            remainingLockoutSeconds = ((remMs + 999L) / 1000L).toInt()
            delay(500L)
        }
        remainingLockoutSeconds = 0
    }
    val isPinLockedOut = remainingLockoutSeconds > 0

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
                            if (!isPinLockedOut && it.length <= 4 && it.all { ch -> ch.isDigit() }) {
                                pinInput = it
                                pinError = false
                            }
                        },
                        enabled = !isPinLockedOut,
                        label = { Text(strings.pinDigitsLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done
                        ),
                        isError = pinError || isPinLockedOut,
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

                    if (isPinLockedOut) {
                        val lockoutMsg = when (lang) {
                            AppLanguage.ARABIC -> "محاولات كثيرة خاطئة — حاول بعد ${remainingLockoutSeconds} ث"
                            AppLanguage.FRENCH -> "Trop de tentatives — réessayez dans ${remainingLockoutSeconds} s"
                            AppLanguage.ENGLISH -> "Too many wrong attempts — try again in ${remainingLockoutSeconds}s"
                        }
                        Text(
                            text = lockoutMsg,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.roseFg,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("pin_lockout_message")
                        )
                    } else if (pinError) {
                        val remaining = (EncryptedAcademicCache.PIN_LOCKOUT_THRESHOLD - pinFailedAttempts).coerceAtLeast(0)
                        val wrongMsg = when (lang) {
                            AppLanguage.ARABIC -> "رمز PIN غير صحيح (${remaining} محاولات متبقية)"
                            AppLanguage.FRENCH -> "Code PIN incorrect ($remaining essais restants)"
                            AppLanguage.ENGLISH -> "Incorrect PIN ($remaining attempts remaining)"
                        }
                        Text(
                            text = wrongMsg,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.roseFg,
                            textAlign = TextAlign.Center
                        )
                    }

                    Button(
                        onClick = {
                            if (!isPinLockedOut && !onUnlockWithPin(pinInput)) {
                                pinError = true
                                pinInput = ""
                            }
                        },
                        enabled = !isPinLockedOut,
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
