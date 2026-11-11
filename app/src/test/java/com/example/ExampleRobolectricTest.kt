package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.security.AesGcmCryptoBox
import com.example.security.EncryptedAcademicCache
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app_name string resource is Daraja`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Daraja", appName)
    }

    @Test
    fun `AES-GCM cache encrypts with random IV, decrypts verbatim payload, and wipes cleanly on logout`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val key = AesGcmCryptoBox.generateInMemoryKey()
        val cryptoBox = AesGcmCryptoBox { key }
        val cache = EncryptedAcademicCache(context, cryptoBox)

        // 1. Encrypting the same plaintext twice produces distinct ciphertexts (random 12-byte IV)
        val samplePayload = """[{"id":1,"moyenneSemestre":14.37}]"""
        val c1 = cryptoBox.encrypt(samplePayload)
        val c2 = cryptoBox.encrypt(samplePayload)
        assertNotEquals(c1, c2)
        assertEquals(samplePayload, cryptoBox.decrypt(c1))
        assertEquals(samplePayload, cryptoBox.decrypt(c2))

        // 2. Save session token (never password) and encrypted endpoint cache
        cache.saveSession(
            token = "eyJhbGciOiJIUzUxMiJ9.officialToken",
            uuid = "student-uuid-1234",
            etablissementId = 42,
            userName = "202231099999",
            expirationDate = "2026-12-31T23:59:59Z"
        )
        assertTrue(cache.isLoggedIn())
        assertEquals("eyJhbGciOiJIUzUxMiJ9.officialToken", cache.getToken())
        assertEquals("student-uuid-1234", cache.getUuid())
        assertEquals(42, cache.getEstablishmentId())

        cache.putCachedResponse(
            endpointKey = "https://progres.mesrs.dz/api/infos/bac/student-uuid-1234/dias",
            rawJson = samplePayload,
            syncedAtIso = "2026-11-11T10:00:00Z"
        )
        val retrieved = cache.getCachedResponse("https://progres.mesrs.dz/api/infos/bac/student-uuid-1234/dias")
        assertNotNull(retrieved)
        assertEquals(samplePayload, retrieved?.rawJson)
        assertEquals("2026-11-11T10:00:00Z", retrieved?.lastSyncedIso)

        // 3. Wipe all data on logout
        cache.wipeAllSessionAndAcademicData()
        assertFalse(cache.isLoggedIn())
        assertNull(cache.getToken())
        assertNull(cache.getUuid())
        assertNull(cache.getCachedResponse("https://progres.mesrs.dz/api/infos/bac/student-uuid-1234/dias"))
    }

    @Test
    fun `login backoff increases exponentially after failed attempts`() {
        assertEquals(0L, EncryptedAcademicCache.calculateLoginBackoffMs(0))
        assertEquals(0L, EncryptedAcademicCache.calculateLoginBackoffMs(1))
        assertEquals(3_000L, EncryptedAcademicCache.calculateLoginBackoffMs(2))
        assertEquals(8_000L, EncryptedAcademicCache.calculateLoginBackoffMs(3))
        assertEquals(20_000L, EncryptedAcademicCache.calculateLoginBackoffMs(4))
        assertEquals(60_000L, EncryptedAcademicCache.calculateLoginBackoffMs(5))
    }
}
