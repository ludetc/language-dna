package com.ludet.language_dna

import com.ludet.language_dna.network.WorkerAiClient
import com.ludet.language_dna.network.WorkerRequestSigner
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets

class WorkerAiClientTest {

    private lateinit var server: HttpServer
    private lateinit var baseUrl: String
    private val testSecret = "test-shared-secret-1234567890"
    private val testAppId = "com.ludet.language_dna"

    @Before
    fun setUp() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/health") { exchange ->
            val payload = """{"ok":true,"service":"languagedna-ai-proxy","openaiModel":"gpt-6-sol","elevenLabsModel":"eleven_v4"}"""
            val bytes = payload.toByteArray(StandardCharsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.createContext("/v1/translate") { exchange ->
            val rawBody = exchange.requestBody.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
            if (!verifyHeaders(exchange.requestMethod, "/v1/translate", exchange.requestHeaders, rawBody)) {
                val err = """{"error":"Unauthorized"}""".toByteArray(StandardCharsets.UTF_8)
                exchange.sendResponseHeaders(401, err.size.toLong())
                exchange.responseBody.use { it.write(err) }
                return@createContext
            }
            val resp = if (rawBody.contains("\"texts\"")) {
                """{"model":"gpt-6-sol","translations":["سلام","بسلامة"]}"""
            } else {
                """{"model":"gpt-6-sol","translation":"فين كاينة المحطة؟"}"""
            }
            val bytes = resp.toByteArray(StandardCharsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.createContext("/v1/tts") { exchange ->
            val rawBody = exchange.requestBody.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
            if (!verifyHeaders(exchange.requestMethod, "/v1/tts", exchange.requestHeaders, rawBody)) {
                val err = """{"error":"Unauthorized"}""".toByteArray(StandardCharsets.UTF_8)
                exchange.sendResponseHeaders(401, err.size.toLong())
                exchange.responseBody.use { it.write(err) }
                return@createContext
            }
            val fakeMp3 = byteArrayOf(0x49, 0x44, 0x33, 0x04, 0x00)
            exchange.responseHeaders.add("Content-Type", "audio/mpeg")
            exchange.sendResponseHeaders(200, fakeMp3.size.toLong())
            exchange.responseBody.use { it.write(fakeMp3) }
        }
        server.start()
        baseUrl = "http://127.0.0.1:${server.address.port}"
    }

    @After
    fun tearDown() {
        server.stop(0)
    }

    private fun verifyHeaders(
        method: String,
        path: String,
        headers: com.sun.net.httpserver.Headers,
        rawBody: String
    ): Boolean {
        val appId = headers.getFirst(WorkerRequestSigner.HEADER_APP_ID) ?: return false
        val ts = headers.getFirst(WorkerRequestSigner.HEADER_TIMESTAMP)?.toLongOrNull() ?: return false
        val sig = headers.getFirst(WorkerRequestSigner.HEADER_SIGNATURE) ?: return false
        if (appId != testAppId) return false
        val expected = WorkerRequestSigner.sign(testSecret, method, path, ts, rawBody)
        return expected == sig
    }

    @Test
    fun healthTranslateAndTtsWorkEndToEndWithSignedRequests() = runBlocking {
        val client = WorkerAiClient(
            baseUrl = baseUrl,
            appSecret = testSecret,
            appId = testAppId
        )

        val health = client.checkHealth()
        assertTrue(health.ok)
        assertEquals("gpt-6-sol", health.openaiModel)
        assertEquals("eleven_v4", health.elevenLabsModel)

        val single = client.translate(
            text = "Where is the station?",
            sourceLanguage = "English",
            targetLanguage = "Moroccan Darija"
        )
        assertEquals("فين كاينة المحطة؟", single)

        val batch = client.translateBatch(
            texts = listOf("Hello", "Goodbye"),
            sourceLanguage = "English",
            targetLanguage = "Moroccan Darija"
        )
        assertEquals(listOf("سلام", "بسلامة"), batch)

        val audio = client.synthesizeSpeech(
            text = "سلام",
            voiceId = "MoroccanVoice12345",
            modelId = "eleven_v4",
            languageCode = "ary",
            languageName = "Moroccan Darija"
        )
        assertArrayEquals(byteArrayOf(0x49, 0x44, 0x33, 0x04, 0x00), audio)
    }
}
