package com.example.wallet

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Isolated AES-256-GCM encryption engine backed by Android Keystore exclusively for
 * the offline Student Document Wallet (`filesDir/student_wallet/`).
 *
 * Binary payload format:
 * `[1 byte version = 1][12 bytes GCM IV][ciphertext + 16-byte auth tag]`
 *
 * Never stores any key material on disk or in SharedPreferences.
 */
object StudentWalletCrypto {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "daraja_student_wallet_aes_gcm_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val FORMAT_VERSION: Byte = 1
    private const val GCM_IV_LENGTH_BYTES = 12
    private const val GCM_TAG_LENGTH_BITS = 128

    @Volatile
    private var jvmFallbackKey: SecretKey? = null

    @Synchronized
    private fun getOrCreateKey(): SecretKey {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
            if (existing != null) {
                existing.secretKey
            } else {
                val generator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES,
                    ANDROID_KEYSTORE
                )
                val spec = KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(true)
                    .build()
                generator.init(spec)
                generator.generateKey()
            }
        } catch (_: Exception) {
            // Fallback strictly for headless JVM environments without AndroidKeyStore.
            jvmFallbackKey ?: KeyGenerator.getInstance("AES").apply { init(256) }
                .generateKey()
                .also { jvmFallbackKey = it }
        }
    }

    fun encryptBytes(plainBytes: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        require(iv != null && iv.size == GCM_IV_LENGTH_BYTES) { "Unexpected GCM IV length" }
        val ciphertext = cipher.doFinal(plainBytes)

        val output = ByteArray(1 + iv.size + ciphertext.size)
        output[0] = FORMAT_VERSION
        System.arraycopy(iv, 0, output, 1, iv.size)
        System.arraycopy(ciphertext, 0, output, 1 + iv.size, ciphertext.size)
        return output
    }

    fun decryptBytes(payload: ByteArray): ByteArray {
        require(payload.size > 1 + GCM_IV_LENGTH_BYTES) { "Corrupted encrypted wallet payload" }
        require(payload[0] == FORMAT_VERSION) { "Unsupported encrypted wallet format version" }

        val iv = payload.copyOfRange(1, 1 + GCM_IV_LENGTH_BYTES)
        val ciphertext = payload.copyOfRange(1 + GCM_IV_LENGTH_BYTES, payload.size)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), spec)
        return cipher.doFinal(ciphertext)
    }
}
