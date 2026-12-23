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
object RequestSigner {
    const val USER_AGENT = WebetuCrypto.USER_AGENT

    data class SignatureHeaders(
        val userAgent: String,
        val timestamp: String,
        val nonce: String,
        val signatureHex: String
    )

    fun computeHmacSha256Hex(
        timestamp: String,
        nonce: String,
        bodyString: String
    ): String = WebetuCrypto.computeHmacSha256Hex(timestamp, nonce, bodyString)

    fun generateHeaders(
        bodyString: String = "",
        timestampSeconds: String = (System.currentTimeMillis() / 1000L).toString(),
        nonce: String = UUID.randomUUID().toString()
    ): SignatureHeaders {
        val headers = WebetuCrypto.generateHeaders(bodyString, timestampSeconds, nonce)
        return SignatureHeaders(
            userAgent = headers.userAgent,
            timestamp = headers.timestamp,
            nonce = headers.nonce,
            signatureHex = headers.signatureHex
        )
    }

    fun applyTo(builder: Request.Builder, bodyString: String = ""): Request.Builder =
        WebetuCrypto.applyTo(builder, bodyString)
}
