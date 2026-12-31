package com.example.network

import okhttp3.Request
import java.nio.charset.StandardCharsets
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * HMAC-SHA256 request signer for official WebEtu/PROGRES and ONOU calls.
 * MyBus requests MUST NOT be signed.
 */
object WebetuCrypto {
    const val USER_AGENT = "okhttp/4.12.0"
    const val CONTENT_TYPE = "application/json"
    const val ACCEPT = "application/json, text/plain, */*"
    private const val HMAC_ALGORITHM = "HmacSHA256"
    private const val SIGNING_SECRET = "pUzHUW2WX54uCzhO8JC2eQ6g1Ol21upw"

    data class SignedHeaders(
        val userAgent: String,
        val contentType: String,
        val accept: String,
        val timestamp: String,
        val nonce: String,
        val signatureHex: String
    )

    fun computeHmacSha256Hex(
        timestamp: String,
        nonce: String,
        bodyJson: String,
        secret: String = SIGNING_SECRET
    ): String {
        val message = "$timestamp|$nonce|$bodyJson"
        val mac = Mac.getInstance(HMAC_ALGORITHM)
        val keySpec = SecretKeySpec(secret.toByteArray(StandardCharsets.UTF_8), HMAC_ALGORITHM)
        mac.init(keySpec)
        val digest = mac.doFinal(message.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun generateHeaders(
        bodyJson: String = "",
        timestampSeconds: String = (System.currentTimeMillis() / 1000L).toString(),
        nonce: String = UUID.randomUUID().toString()
    ): SignedHeaders {
        val sig = computeHmacSha256Hex(timestampSeconds, nonce, bodyJson)
        return SignedHeaders(
            userAgent = USER_AGENT,
            contentType = CONTENT_TYPE,
            accept = ACCEPT,
            timestamp = timestampSeconds,
            nonce = nonce,
            signatureHex = sig
        )
    }

    /**
     * Attached to signed OkHttp requests so the network interceptor can regenerate a fresh
     * X-Nonce, X-Timestamp, and X-Signature on every wire attempt, retry, or redirect.
     */
    data class SignedBodyTag(val bodyJson: String)

    /**
     * Attaches the full required WebEtu/ONOU header set:
     * User-Agent, Content-Type, Accept, X-Timestamp, X-Nonce, X-Signature.
     */
    fun applyTo(builder: Request.Builder, bodyJson: String = ""): Request.Builder {
        val headers = generateHeaders(bodyJson)
        return builder
            .tag(SignedBodyTag::class.java, SignedBodyTag(bodyJson))
            .header("User-Agent", headers.userAgent)
            .header("Content-Type", headers.contentType)
            .header("Accept", headers.accept)
            .header("X-Timestamp", headers.timestamp)
            .header("X-Nonce", headers.nonce)
            .header("X-Signature", headers.signatureHex)
    }
}
