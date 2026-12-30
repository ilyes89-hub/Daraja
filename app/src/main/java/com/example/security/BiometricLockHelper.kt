package com.example.security

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal

/**
 * Zero-dependency biometric & device-credential authentication helper.
 * - Uses native Android SDK `android.hardware.biometrics.BiometricPrompt` (API 28+).
 * - Falls back to `KeyguardManager.createConfirmDeviceCredentialIntent` (PIN/pattern/password)
 *   on Android 7.0–8.1 (API 24–27).
 * - Never reads, copies, or stores any raw biometric data; verification is performed
 *   exclusively by Android system hardware/Keystore.
 */
object BiometricLockHelper {

    fun canAuthenticate(context: Context): Boolean {
        return try {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    val bm = context.getSystemService(BiometricManager::class.java)
                        ?: return isKeyguardSecure(context)
                    val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    bm.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS ||
                        isKeyguardSecure(context)
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    val bm = context.getSystemService(BiometricManager::class.java)
                    @Suppress("DEPRECATION")
                    (bm?.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS) ||
                        isKeyguardSecure(context)
                }
                else -> isKeyguardSecure(context)
            }
        } catch (_: Exception) {
            isKeyguardSecure(context)
        }
    }

    /**
     * Checks strictly whether the device has enrolled biometric credentials
     * (fingerprint / face / iris) — unlike [canAuthenticate], does NOT return true
     * for PIN/pattern-only devices.
     */
    fun hasEnrolledBiometrics(context: Context): Boolean {
        return try {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    val bm = context.getSystemService(BiometricManager::class.java) ?: return false
                    val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK
                    bm.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    val bm = context.getSystemService(BiometricManager::class.java) ?: return false
                    @Suppress("DEPRECATION")
                    bm.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> {
                    @Suppress("DEPRECATION")
                    val fm = context.getSystemService(Context.FINGERPRINT_SERVICE) as? android.hardware.fingerprint.FingerprintManager
                    @Suppress("DEPRECATION")
                    fm != null && fm.isHardwareDetected && fm.hasEnrolledFingerprints()
                }
                else -> false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun isKeyguardSecure(context: Context): Boolean {
        return try {
            val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.isDeviceSecure == true
        } catch (_: Exception) {
            false
        }
    }

    fun createLegacyCredentialIntent(
        context: Context,
        title: String,
        subtitle: String
    ): Intent? {
        return try {
            val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            if (km?.isDeviceSecure == true) {
                @Suppress("DEPRECATION")
                km.createConfirmDeviceCredentialIntent(title, subtitle)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Launches system BiometricPrompt on API 28+.
     * Returns false if BiometricPrompt is unavailable (caller should launch legacy Keyguard intent).
     */
    fun promptBiometric(
        activity: Activity,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        onSuccess: () -> Unit,
        onFallbackToPassword: () -> Unit,
        onError: (String) -> Unit,
        onCancelled: () -> Unit
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return false
        }
        return try {
            val cancellationSignal = CancellationSignal()
            val builder = BiometricPrompt.Builder(activity)
                .setTitle(title)
                .setSubtitle(subtitle)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            } else {
                builder.setNegativeButton(
                    negativeButtonText,
                    activity.mainExecutor
                ) { _, _ ->
                    onFallbackToPassword()
                }
            }

            val prompt = builder.build()
            prompt.authenticate(
                cancellationSignal,
                activity.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        super.onAuthenticationSucceeded(result)
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        super.onAuthenticationError(errorCode, errString)
                        when (errorCode) {
                            BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED,
                            BiometricPrompt.BIOMETRIC_ERROR_CANCELED -> onCancelled()
                            BiometricPrompt.BIOMETRIC_ERROR_NO_BIOMETRICS,
                            BiometricPrompt.BIOMETRIC_ERROR_HW_NOT_PRESENT,
                            BiometricPrompt.BIOMETRIC_ERROR_NO_DEVICE_CREDENTIAL -> {
                                onError(errString?.toString().orEmpty())
                            }
                            else -> onError(errString?.toString().orEmpty())
                        }
                    }
                }
            )
            true
        } catch (_: Exception) {
            false
        }
    }
}
