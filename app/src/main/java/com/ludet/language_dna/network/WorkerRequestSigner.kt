package com.ludet.language_dna.network

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Produces HMAC-SHA256 authentication headers matching `worker/src/auth.ts`.
 *
 * Canonical string:
 * `${METHOD}\n${PATH}\n${TIMESTAMP_SEC}\n${SHA256_HEX(RAW_BODY)}`
 */
object WorkerRequestSigner {
    const val HEADER_APP_ID = "X-App-Id"
    const val HEADER_TIMESTAMP = "X-Timestamp"
    const val HEADER_SIGNATURE = "X-Signature"

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(StandardCharsets.UTF_8))
        return bytesToHex(digest)
    }

    fun buildCanonicalString(
        method: String,
        pathname: String,
        timestampSeconds: Long,
        bodySha256Hex: String
    ): String = "${method.uppercase()}\n$pathname\n$timestampSeconds\n$bodySha256Hex"

    fun sign(
        secret: String,
        method: String,
        pathname: String,
        timestampSeconds: Long,
        rawBody: String
    ): String {
        val bodyHash = sha256Hex(rawBody)
        val canonical = buildCanonicalString(method, pathname, timestampSeconds, bodyHash)
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(StandardCharsets.UTF_8), "HmacSHA256"))
        val rawSig = mac.doFinal(canonical.toByteArray(StandardCharsets.UTF_8))
        return bytesToHex(rawSig)
    }

    fun buildAuthHeaders(
        appId: String,
        secret: String,
        method: String,
        pathname: String,
        rawBody: String,
        timestampSeconds: Long = System.currentTimeMillis() / 1000L
    ): Map<String, String> {
        val signature = sign(
            secret = secret,
            method = method,
            pathname = pathname,
            timestampSeconds = timestampSeconds,
            rawBody = rawBody
        )
        return mapOf(
            HEADER_APP_ID to appId,
            HEADER_TIMESTAMP to timestampSeconds.toString(),
            HEADER_SIGNATURE to signature
        )
    }

    private fun bytesToHex(bytes: ByteArray): String {
        val hexChars = CharArray(bytes.size * 2)
        val digits = "0123456789abcdef"
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            hexChars[i * 2] = digits[v ushr 4]
            hexChars[i * 2 + 1] = digits[v and 0x0F]
        }
        return String(hexChars)
    }
}
