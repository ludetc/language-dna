package com.ludet.language_dna

import com.ludet.language_dna.network.WorkerRequestSigner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class WorkerRequestSignerTest {

    @Test
    fun sha256HexMatchesStandardVector() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            WorkerRequestSigner.sha256Hex("")
        )
    }

    @Test
    fun buildAuthHeadersProducesDeterministic64CharHmac() {
        val headers = WorkerRequestSigner.buildAuthHeaders(
            appId = "com.ludet.language_dna",
            secret = "super-secret-app-key-for-tests-1234567890",
            method = "POST",
            pathname = "/v1/translate",
            rawBody = """{"text":"Hello","sourceLanguage":"English","targetLanguage":"Darija"}""",
            timestampSeconds = 1_798_460_000L
        )

        assertEquals("com.ludet.language_dna", headers[WorkerRequestSigner.HEADER_APP_ID])
        assertEquals("1798460000", headers[WorkerRequestSigner.HEADER_TIMESTAMP])

        val sig = headers[WorkerRequestSigner.HEADER_SIGNATURE]!!
        // Must match worker/src/auth.ts byte-for-byte
        assertEquals(
            "cb8b40c62b56bd2ec4fdd8c43dbe0fd328cc334591c1107f632212723f1088c7",
            sig
        )

        // Changing body or timestamp must change signature
        val tamperedSig = WorkerRequestSigner.sign(
            secret = "super-secret-app-key-for-tests-1234567890",
            method = "POST",
            pathname = "/v1/translate",
            timestampSeconds = 1_798_460_000L,
            rawBody = """{"text":"Tampered","sourceLanguage":"English","targetLanguage":"Darija"}"""
        )
        assertNotEquals(sig, tamperedSig)
    }
}
