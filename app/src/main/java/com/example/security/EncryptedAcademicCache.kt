package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * AES-GCM (256-bit) encrypted academic cache and secure session storage.
 *
 * Security Rules Enforced:
 * - Never stores the student's password.
 * - Stores only the session token, uuid, etablissementId, and expirationDate in encrypted storage.
 * - All cached academic data is encrypted with AES/GCM/NoPadding (12-byte random IV, 128-bit tag);
 *   the master key is kept in Android Keystore.
 * - Logout / Wipe destroys all tokens, encrypted cache entries, and notification diff state.
 * - Implements exponential login backoff after failed attempts to prevent locking the student's account.
 */
data class CachedEnvelope(
    val rawJson: String,
    val lastSyncedIso: String
)

class AesGcmCryptoBox(
    private val secretKeyProvider: () -> SecretKey
) {
    private val secureRandom = SecureRandom()

    fun encrypt(plaintext: String): String {
        val iv = ByteArray(GCM_IV_LENGTH_BYTES)
        secureRandom.nextBytes(iv)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.ENCRYPT_MODE, secretKeyProvider(), spec)
        val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))

        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    fun decrypt(encodedCiphertext: String): String {
        val combined = Base64.decode(encodedCiphertext, Base64.NO_WRAP)
        require(combined.size > GCM_IV_LENGTH_BYTES) { "Invalid AES-GCM payload length" }
        val iv = combined.copyOfRange(0, GCM_IV_LENGTH_BYTES)
        val ciphertext = combined.copyOfRange(GCM_IV_LENGTH_BYTES, combined.size)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, secretKeyProvider(), spec)
        val decryptedBytes = cipher.doFinal(ciphertext)
        return String(decryptedBytes, StandardCharsets.UTF_8)
    }

    companion object {
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH_BYTES = 12
        private const val GCM_TAG_LENGTH_BITS = 128

        fun generateInMemoryKey(): SecretKey {
            val keyGen = KeyGenerator.getInstance("AES")
            keyGen.init(256)
            return keyGen.generateKey()
        }
    }
}

class EncryptedAcademicCache(
    context: Context,
    customCryptoBox: AesGcmCryptoBox? = null
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_FILE_NAME, Context.MODE_PRIVATE)

    private val cryptoBox: AesGcmCryptoBox = customCryptoBox ?: AesGcmCryptoBox {
        getOrCreateHardwareOrFallbackKey()
    }

    @Volatile
    private var fallbackKey: SecretKey? = null

    @Synchronized
    private fun getOrCreateHardwareOrFallbackKey(): SecretKey {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getEntry(KEYSTORE_ALIAS, null) as? KeyStore.SecretKeyEntry
            if (existing != null) {
                existing.secretKey
            } else {
                val keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES,
                    ANDROID_KEYSTORE
                )
                val spec = KeyGenParameterSpec.Builder(
                    KEYSTORE_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(false)
                    .build()
                keyGenerator.init(spec)
                keyGenerator.generateKey()
            }
        } catch (_: Exception) {
            // JVM / Robolectric unit test fallback when AndroidKeyStore provider is not mounted
            fallbackKey ?: AesGcmCryptoBox.generateInMemoryKey().also { fallbackKey = it }
        }
    }

    // --- Session Token & Identity (NEVER stores password) ---

    fun saveSession(
        token: String,
        uuid: String,
        etablissementId: Int,
        userName: String,
        expirationDate: String
    ) {
        prefs.edit()
            .putString(KEY_TOKEN, cryptoBox.encrypt(token))
            .putString(KEY_UUID, cryptoBox.encrypt(uuid))
            .putString(KEY_ETAB_ID, cryptoBox.encrypt(etablissementId.toString()))
            .putString(KEY_USERNAME, cryptoBox.encrypt(userName))
            .putString(KEY_EXPIRATION, cryptoBox.encrypt(expirationDate))
            .apply()
    }

    fun getToken(): String? = readDecrypted(KEY_TOKEN)

    fun getUuid(): String? = readDecrypted(KEY_UUID)

    fun getEstablishmentId(): Int? = readDecrypted(KEY_ETAB_ID)?.toIntOrNull()

    fun getUserName(): String? = readDecrypted(KEY_USERNAME)

    fun getExpirationDate(): String? = readDecrypted(KEY_EXPIRATION)

    fun isLoggedIn(): Boolean = !getToken().isNullOrBlank() && !getUuid().isNullOrBlank()

    // --- Selected Academic Year ---

    fun saveSelectedYear(yearId: Int, yearCode: String) {
        prefs.edit()
            .putString(KEY_SELECTED_YEAR_ID, cryptoBox.encrypt(yearId.toString()))
            .putString(KEY_SELECTED_YEAR_CODE, cryptoBox.encrypt(yearCode))
            .apply()
    }

    fun getSelectedYearId(): Int? = readDecrypted(KEY_SELECTED_YEAR_ID)?.toIntOrNull()

    fun getSelectedYearCode(): String? = readDecrypted(KEY_SELECTED_YEAR_CODE)

    // --- Encrypted Academic Endpoint Cache ---

    fun putCachedResponse(endpointKey: String, rawJson: String, syncedAtIso: String) {
        val wrapper = JSONObject().apply {
            put("rawJson", rawJson)
            put("lastSyncedIso", syncedAtIso)
        }
        val encrypted = cryptoBox.encrypt(wrapper.toString())
        prefs.edit().putString("$CACHE_PREFIX$endpointKey", encrypted).apply()
    }

    fun getCachedResponse(endpointKey: String): CachedEnvelope? {
        val encrypted = prefs.getString("$CACHE_PREFIX$endpointKey", null) ?: return null
        return try {
            val decrypted = cryptoBox.decrypt(encrypted)
            val obj = JSONObject(decrypted)
            CachedEnvelope(
                rawJson = obj.getString("rawJson"),
                lastSyncedIso = obj.getString("lastSyncedIso")
            )
        } catch (_: Exception) {
            // Tampered or unreadable cache entry is rejected and deleted
            prefs.edit().remove("$CACHE_PREFIX$endpointKey").apply()
            null
        }
    }

    // --- Notification Baseline Snapshot ---

    fun saveNotificationSnapshot(snapshotJson: String) {
        prefs.edit().putString(KEY_NOTIF_SNAPSHOT, cryptoBox.encrypt(snapshotJson)).apply()
    }

    fun getNotificationSnapshot(): String? = readDecrypted(KEY_NOTIF_SNAPSHOT)

    // --- App Lock PIN & Security Preferences ---

    fun savePinHash(pin: String) {
        prefs.edit().putString(KEY_PIN_LOCK, cryptoBox.encrypt(pin)).apply()
        resetPinLockoutState()
    }

    fun getPinFailedAttempts(): Int = prefs.getInt(KEY_PIN_FAILED_ATTEMPTS, 0)

    fun getPinLockoutUntilMs(): Long = prefs.getLong(KEY_PIN_LOCKOUT_UNTIL_MS, 0L)

    fun getPinLockoutRemainingMs(nowMs: Long = System.currentTimeMillis()): Long {
        val until = getPinLockoutUntilMs()
        if (until <= 0L || nowMs >= until) return 0L
        return (until - nowMs).coerceAtMost(PIN_MAX_LOCKOUT_MS)
    }

    fun resetPinLockoutState() {
        prefs.edit()
            .remove(KEY_PIN_FAILED_ATTEMPTS)
            .remove(KEY_PIN_LOCKOUT_UNTIL_MS)
            .apply()
    }

    fun verifyPin(inputPin: String): Boolean {
        if (getPinLockoutRemainingMs() > 0L) return false
        val stored = readDecrypted(KEY_PIN_LOCK) ?: return false
        val storedBytes = stored.toByteArray(StandardCharsets.UTF_8)
        val inputBytes = inputPin.toByteArray(StandardCharsets.UTF_8)
        val matches = MessageDigest.isEqual(storedBytes, inputBytes)
        if (matches) {
            resetPinLockoutState()
            return true
        }
        val attempts = getPinFailedAttempts() + 1
        val lockoutMs = calculatePinLockoutMs(attempts)
        val editor = prefs.edit().putInt(KEY_PIN_FAILED_ATTEMPTS, attempts)
        if (lockoutMs > 0L) {
            editor.putLong(KEY_PIN_LOCKOUT_UNTIL_MS, System.currentTimeMillis() + lockoutMs)
        } else {
            editor.remove(KEY_PIN_LOCKOUT_UNTIL_MS)
        }
        editor.apply()
        return false
    }

    fun isLockEnabled(): Boolean = !readDecrypted(KEY_PIN_LOCK).isNullOrBlank()

    fun clearPinLock() {
        prefs.edit().remove(KEY_PIN_LOCK).apply()
        resetPinLockoutState()
    }

    // --- Optional Daraja AI BYOK Key (AES-256-GCM Encrypted) ---

    fun saveAiByokApiKey(apiKey: String) {
        val cleaned = apiKey.trim()
        if (cleaned.isEmpty()) {
            clearAiByokApiKey()
        } else {
            prefs.edit().putString(KEY_AI_BYOK_KEY, cryptoBox.encrypt(cleaned)).apply()
        }
    }

    fun getAiByokApiKey(): String? = readDecrypted(KEY_AI_BYOK_KEY)?.takeIf { it.isNotBlank() }

    fun clearAiByokApiKey() {
        prefs.edit().remove(KEY_AI_BYOK_KEY).apply()
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_LOCK_ENABLED, enabled).apply()
    }

    fun isBiometricLockEnabled(): Boolean = prefs.getBoolean(KEY_BIOMETRIC_LOCK_ENABLED, false)

    fun setBiometricPromptShown(shown: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_PROMPT_SHOWN, shown).apply()
    }

    fun hasBiometricPromptBeenShown(): Boolean = prefs.getBoolean(KEY_BIOMETRIC_PROMPT_SHOWN, false)

    fun setLanguage(langCode: String) {
        prefs.edit().putString(KEY_LANGUAGE, langCode).apply()
    }

    fun getLanguage(): String = prefs.getString(KEY_LANGUAGE, "ar") ?: "ar"

    fun setDarkTheme(isDark: Boolean) {
        prefs.edit()
            .putBoolean(KEY_DARK_THEME, isDark)
            .putString(KEY_THEME_MODE, if (isDark) "dark" else "light")
            .apply()
    }

    fun isDarkTheme(): Boolean = prefs.getBoolean(KEY_DARK_THEME, false)

    fun setThemeMode(modeCode: String) {
        prefs.edit()
            .putString(KEY_THEME_MODE, modeCode)
            .putBoolean(KEY_DARK_THEME, modeCode == "dark")
            .apply()
    }

    fun getThemeMode(): String = prefs.getString(KEY_THEME_MODE, "light") ?: "light"

    fun setAccentPaletteCode(code: String) {
        prefs.edit().putString(KEY_ACCENT_PALETTE, code).apply()
    }

    fun getAccentPaletteCode(): String = prefs.getString(KEY_ACCENT_PALETTE, "emerald") ?: "emerald"

    fun setNotificationSoundKey(soundKey: String) {
        prefs.edit().putString(KEY_NOTIFICATION_SOUND, soundKey).apply()
    }

    fun getNotificationSoundKey(): String =
        prefs.getString(KEY_NOTIFICATION_SOUND, "daraja_ascending") ?: "daraja_ascending"

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply()
    }

    fun isNotificationsEnabled(): Boolean = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)

    fun setScreenshotProtectionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SCREENSHOT_PROTECT, enabled).apply()
    }

    fun isScreenshotProtectionEnabled(): Boolean =
        prefs.getBoolean(KEY_SCREENSHOT_PROTECT, false)

    // --- ONOU Token & Dynamic Endpoint Configuration ---

    fun saveOnouToken(token: String) {
        prefs.edit().putString(KEY_ONOU_TOKEN, cryptoBox.encrypt(token)).apply()
    }

    fun getOnouToken(): String? = readDecrypted(KEY_ONOU_TOKEN)

    fun clearOnouToken() {
        prefs.edit().remove(KEY_ONOU_TOKEN).apply()
    }

    fun saveOnouBaseUrl(url: String) {
        prefs.edit().putString(KEY_ONOU_BASE_URL, url.trimEnd('/')).apply()
    }

    fun getOnouBaseUrl(): String? = prefs.getString(KEY_ONOU_BASE_URL, null)

    fun saveBusBaseUrl(url: String) {
        prefs.edit().putString(KEY_BUS_BASE_URL, url.trimEnd('/')).apply()
    }

    fun getBusBaseUrl(): String? = prefs.getString(KEY_BUS_BASE_URL, null)

    fun saveConfigFetchedAtMs(timestampMs: Long) {
        prefs.edit().putLong(KEY_CONFIG_FETCHED_AT, timestampMs).apply()
    }

    fun getConfigFetchedAtMs(): Long = prefs.getLong(KEY_CONFIG_FETCHED_AT, 0L)

    // --- Favorite MyBus Lines ---

    fun saveFavoriteBusLinesJson(json: String) {
        prefs.edit().putString(KEY_FAVORITE_BUS_LINES, cryptoBox.encrypt(json)).apply()
    }

    fun getFavoriteBusLinesJson(): String? = readDecrypted(KEY_FAVORITE_BUS_LINES)

    // --- ONOU Weekly Auto-Booking Config & Context (Encrypted) ---

    fun saveMealAutoBookConfigJson(json: String) {
        prefs.edit().putString(KEY_MEAL_AUTOBOOK_CONFIG, cryptoBox.encrypt(json)).apply()
    }

    fun getMealAutoBookConfigJson(): String? = readDecrypted(KEY_MEAL_AUTOBOOK_CONFIG)

    fun saveOnouContext(wilaya: String?, residence: String?) {
        val obj = JSONObject().apply {
            if (!wilaya.isNullOrBlank()) put("wilaya", wilaya)
            if (!residence.isNullOrBlank()) put("residence", residence)
        }
        prefs.edit().putString(KEY_ONOU_CONTEXT, cryptoBox.encrypt(obj.toString())).apply()
    }

    fun getOnouContext(): Pair<String?, String?> {
        val raw = readDecrypted(KEY_ONOU_CONTEXT) ?: return null to null
        return try {
            val obj = JSONObject(raw)
            val w = obj.optString("wilaya").takeIf { it.isNotBlank() }
            val r = obj.optString("residence").takeIf { it.isNotBlank() }
            w to r
        } catch (_: Exception) {
            null to null
        }
    }

    // --- Cached Nominatim Geocoded Coordinates ---

    fun saveGeocodedLocationsJson(json: String) {
        prefs.edit().putString(KEY_GEOCODED_LOCATIONS, cryptoBox.encrypt(json)).apply()
    }

    fun getGeocodedLocationsJson(): String? = readDecrypted(KEY_GEOCODED_LOCATIONS)

    /**
     * Logout / Wipe Data:
     * Wipes session token, UUID, all AES-GCM encrypted academic cache entries,
     * and notification diff snapshots. Preserves UI language and theme preferences.
     */
    fun wipeAllSessionAndAcademicData() {
        val lang = getLanguage()
        val dark = isDarkTheme()
        val mode = getThemeMode()
        val accent = getAccentPaletteCode()
        val soundKey = getNotificationSoundKey()
        prefs.edit().clear()
            .putString(KEY_LANGUAGE, lang)
            .putBoolean(KEY_DARK_THEME, dark)
            .putString(KEY_THEME_MODE, mode)
            .putString(KEY_ACCENT_PALETTE, accent)
            .putString(KEY_NOTIFICATION_SOUND, soundKey)
            .apply()
        try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (keyStore.containsAlias(KEYSTORE_ALIAS)) {
                keyStore.deleteEntry(KEYSTORE_ALIAS)
            }
        } catch (_: Exception) {
            // Ignore in JVM environment
        }
        fallbackKey = null
    }

    private fun readDecrypted(key: String): String? {
        val cipherText = prefs.getString(key, null) ?: return null
        return try {
            cryptoBox.decrypt(cipherText)
        } catch (_: Exception) {
            prefs.edit().remove(key).apply()
            null
        }
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEYSTORE_ALIAS = "daraja_aes_gcm_master_key_v1"
        private const val PREFS_FILE_NAME = "daraja_encrypted_store"

        private const val KEY_TOKEN = "session_token"
        private const val KEY_UUID = "session_uuid"
        private const val KEY_ETAB_ID = "session_etab_id"
        private const val KEY_USERNAME = "session_username"
        private const val KEY_EXPIRATION = "session_expiration"
        private const val KEY_SELECTED_YEAR_ID = "selected_year_id"
        private const val KEY_SELECTED_YEAR_CODE = "selected_year_code"
        private const val KEY_NOTIF_SNAPSHOT = "notif_verified_snapshot"
        private const val KEY_PIN_LOCK = "app_lock_pin"
        private const val KEY_PIN_FAILED_ATTEMPTS = "app_lock_pin_failed_attempts"
        private const val KEY_PIN_LOCKOUT_UNTIL_MS = "app_lock_pin_lockout_until_ms"
        private const val KEY_BIOMETRIC_LOCK_ENABLED = "app_lock_biometric_enabled"
        private const val KEY_BIOMETRIC_PROMPT_SHOWN = "app_lock_biometric_prompt_shown"
        private const val KEY_LANGUAGE = "pref_lang"
        private const val KEY_DARK_THEME = "pref_dark_theme"
        private const val KEY_THEME_MODE = "pref_theme_mode"
        private const val KEY_ACCENT_PALETTE = "pref_accent_palette"
        private const val KEY_NOTIFICATION_SOUND = "pref_notification_sound"
        private const val KEY_NOTIFICATIONS_ENABLED = "pref_notif_enabled"
        private const val KEY_SCREENSHOT_PROTECT = "pref_screenshot_protect"
        private const val KEY_ONOU_TOKEN = "onou_token"
        private const val KEY_ONOU_BASE_URL = "onou_base_url"
        private const val KEY_BUS_BASE_URL = "bus_base_url"
        private const val KEY_CONFIG_FETCHED_AT = "config_fetched_at_ms"
        private const val KEY_FAVORITE_BUS_LINES = "favorite_bus_lines"
        private const val KEY_MEAL_AUTOBOOK_CONFIG = "meal_autobook_config"
        private const val KEY_ONOU_CONTEXT = "onou_location_context"
        private const val KEY_GEOCODED_LOCATIONS = "geocoded_locations_cache"
        private const val KEY_AI_BYOK_KEY = "daraja_ai_byok_key"
        private const val CACHE_PREFIX = "enc_cache_"

        const val AUTO_LOCK_BACKGROUND_MS = 60_000L
        const val PIN_LOCKOUT_THRESHOLD = 8
        private const val PIN_MAX_LOCKOUT_MS = 300_000L

        /**
         * Escalating PIN lockout duration after wrong attempts:
         * - Fewer than 8 wrong attempts: 0ms
         * - 8 wrong attempts: 30,000ms (30s)
         * - 9 wrong attempts: 60,000ms (60s)
         * - 10+ wrong attempts: 300,000ms (5 min)
         */
        fun calculatePinLockoutMs(failedAttempts: Int): Long {
            return when {
                failedAttempts < PIN_LOCKOUT_THRESHOLD -> 0L
                failedAttempts == PIN_LOCKOUT_THRESHOLD -> 30_000L
                failedAttempts == PIN_LOCKOUT_THRESHOLD + 1 -> 60_000L
                else -> PIN_MAX_LOCKOUT_MS
            }
        }

        /**
         * Exponential backoff after failed login attempts to avoid locking the student's PROGRES account:
         * - 0 or 1 failed attempt: 0ms
         * - 2 failed attempts: 3,000ms (3s)
         * - 3 failed attempts: 8,000ms (8s)
         * - 4 failed attempts: 20,000ms (20s)
         * - 5+ failed attempts: 60,000ms (60s cap)
         */
        fun calculateLoginBackoffMs(failedAttempts: Int): Long {
            return when {
                failedAttempts <= 1 -> 0L
                failedAttempts == 2 -> 3_000L
                failedAttempts == 3 -> 8_000L
                failedAttempts == 4 -> 20_000L
                else -> 60_000L
            }
        }
    }
}
