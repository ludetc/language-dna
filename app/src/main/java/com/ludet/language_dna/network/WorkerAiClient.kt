package com.ludet.language_dna.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.nio.charset.StandardCharsets

data class WorkerHealthInfo(
    val ok: Boolean,
    val service: String,
    val openaiModel: String,
    val elevenLabsModel: String
)

class WorkerApiException(
    val statusCode: Int,
    override val message: String
) : IOException(message)

class WorkerAiClient(
    private val baseUrl: String,
    private val appSecret: String,
    private val appId: String = DEFAULT_APP_ID,
    private val connectTimeoutMs: Int = 15_000,
    private val readTimeoutMs: Int = 45_000
) {
    private val normalizedBaseUrl: String = baseUrl.trim().trimEnd('/')

    suspend fun checkHealth(): WorkerHealthInfo = withContext(Dispatchers.IO) {
        val endpoint = requireEndpoint("/health")
        val connection = openConnection(endpoint, method = "GET")
        try {
            val status = connection.responseCode
            val text = readResponseText(connection, status)
            if (status !in 200..299) {
                throw WorkerApiException(status, parseErrorMessage(text, "Health check failed ($status)."))
            }
            val obj = WorkerJson.parseObject(text)
            WorkerHealthInfo(
                ok = obj["ok"] as? Boolean ?: false,
                service = obj["service"] as? String ?: "languagedna-ai-proxy",
                openaiModel = obj["openaiModel"] as? String ?: "gpt-6-sol",
                elevenLabsModel = obj["elevenLabsModel"] as? String ?: "eleven_v4"
            )
        } finally {
            connection.disconnect()
        }
    }

    suspend fun translate(
        text: String,
        sourceLanguage: String,
        targetLanguage: String,
        notes: String? = null
    ): String = withContext(Dispatchers.IO) {
        val fields = linkedMapOf<String, Any?>(
            "text" to text.trim(),
            "sourceLanguage" to sourceLanguage.trim(),
            "targetLanguage" to targetLanguage.trim()
        )
        if (!notes.isNullOrBlank()) {
            fields["notes"] = notes.trim()
        }
        val responseText = postSignedJson("/v1/translate", WorkerJson.encodeObject(fields))
        val obj = WorkerJson.parseObject(responseText)
        val translation = (obj["translation"] as? String)?.trim().orEmpty()
        if (translation.isEmpty()) {
            throw WorkerApiException(502, "Worker returned an empty translation.")
        }
        translation
    }

    suspend fun translateBatch(
        texts: List<String>,
        sourceLanguage: String,
        targetLanguage: String,
        notes: String? = null
    ): List<String> = withContext(Dispatchers.IO) {
        if (texts.isEmpty()) return@withContext emptyList()
        val fields = linkedMapOf<String, Any?>(
            "texts" to texts.map { it.trim() },
            "sourceLanguage" to sourceLanguage.trim(),
            "targetLanguage" to targetLanguage.trim()
        )
        if (!notes.isNullOrBlank()) {
            fields["notes"] = notes.trim()
        }
        val responseText = postSignedJson("/v1/translate", WorkerJson.encodeObject(fields))
        val obj = WorkerJson.parseObject(responseText)
        val list = obj["translations"] as? List<*>
            ?: throw WorkerApiException(502, "Worker returned no translations array.")
        val result = list.map { (it as? String)?.trim().orEmpty() }
        if (result.size != texts.size) {
            throw WorkerApiException(502, "Worker returned ${result.size} translations for ${texts.size} sentences.")
        }
        result
    }

    suspend fun synthesizeSpeech(
        text: String,
        voiceId: String? = null,
        modelId: String? = null,
        languageCode: String? = null,
        languageName: String? = null
    ): ByteArray = withContext(Dispatchers.IO) {
        requireAuthConfigured()
        val path = "/v1/tts"
        val endpoint = requireEndpoint(path)
        val fields = linkedMapOf<String, Any?>("text" to text.trim())
        if (!voiceId.isNullOrBlank()) fields["voiceId"] = voiceId.trim()
        if (!modelId.isNullOrBlank()) fields["modelId"] = modelId.trim()
        if (!languageCode.isNullOrBlank()) fields["languageCode"] = languageCode.trim()
        if (!languageName.isNullOrBlank()) fields["languageName"] = languageName.trim()

        val rawBody = WorkerJson.encodeObject(fields)
        val pathname = URI(endpoint.toString()).rawPath
        val authHeaders = WorkerRequestSigner.buildAuthHeaders(
            appId = appId,
            secret = appSecret.trim(),
            method = "POST",
            pathname = pathname,
            rawBody = rawBody
        )

        val connection = openConnection(endpoint, method = "POST")
        try {
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("Accept", "audio/mpeg")
            authHeaders.forEach { (k, v) -> connection.setRequestProperty(k, v) }
            connection.doOutput = true
            connection.outputStream.use { out ->
                out.write(rawBody.toByteArray(StandardCharsets.UTF_8))
            }

            val status = connection.responseCode
            if (status !in 200..299) {
                val errText = readResponseText(connection, status)
                throw WorkerApiException(status, parseErrorMessage(errText, "TTS request failed ($status)."))
            }
            connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }

    private fun postSignedJson(path: String, rawBody: String): String {
        requireAuthConfigured()
        val endpoint = requireEndpoint(path)
        val pathname = URI(endpoint.toString()).rawPath
        val authHeaders = WorkerRequestSigner.buildAuthHeaders(
            appId = appId,
            secret = appSecret.trim(),
            method = "POST",
            pathname = pathname,
            rawBody = rawBody
        )

        val connection = openConnection(endpoint, method = "POST")
        try {
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("Accept", "application/json")
            authHeaders.forEach { (k, v) -> connection.setRequestProperty(k, v) }
            connection.doOutput = true
            connection.outputStream.use { out ->
                out.write(rawBody.toByteArray(StandardCharsets.UTF_8))
            }

            val status = connection.responseCode
            val text = readResponseText(connection, status)
            if (status !in 200..299) {
                throw WorkerApiException(status, parseErrorMessage(text, "Request failed ($status)."))
            }
            return text
        } finally {
            connection.disconnect()
        }
    }

    private fun requireEndpoint(path: String): URL {
        if (normalizedBaseUrl.isBlank()) {
            throw WorkerApiException(0, "Worker URL is not configured. Set it in Settings.")
        }
        return URL("$normalizedBaseUrl$path")
    }

    private fun requireAuthConfigured() {
        if (appSecret.trim().isEmpty()) {
            throw WorkerApiException(0, "Worker App Auth Secret is not configured. Set it in Settings.")
        }
    }

    private fun openConnection(url: URL, method: String): HttpURLConnection {
        return (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            useCaches = false
        }
    }

    private fun readResponseText(connection: HttpURLConnection, status: Int): String {
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        if (stream == null) return ""
        return stream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
    }

    private fun parseErrorMessage(rawText: String, fallback: String): String {
        if (rawText.isBlank()) return fallback
        return runCatching {
            val obj = WorkerJson.parseObject(rawText)
            (obj["error"] as? String)?.takeIf { it.isNotBlank() } ?: fallback
        }.getOrDefault(rawText.take(200))
    }

    companion object {
        const val DEFAULT_APP_ID = "com.ludet.language_dna"
    }
}

/**
 * Minimal pure-Kotlin RFC 8259 JSON encoder/decoder so [WorkerAiClient] works
 * identically on Android runtime and local JVM unit tests without extra dependencies.
 */
internal object WorkerJson {

    fun encodeObject(map: Map<String, Any?>): String = buildString {
        append('{')
        var first = true
        for ((key, value) in map) {
            if (!first) append(',')
            first = false
            appendQuoted(key)
            append(':')
            appendValue(value)
        }
        append('}')
    }

    private fun StringBuilder.appendValue(value: Any?) {
        when (value) {
            null -> append("null")
            is String -> appendQuoted(value)
            is Boolean, is Number -> append(value.toString())
            is List<*> -> {
                append('[')
                value.forEachIndexed { idx, item ->
                    if (idx > 0) append(',')
                    appendValue(item)
                }
                append(']')
            }
            is Map<*, *> -> {
                append('{')
                var first = true
                for ((k, v) in value) {
                    if (!first) append(',')
                    first = false
                    appendQuoted(k.toString())
                    append(':')
                    appendValue(v)
                }
                append('}')
            }
            else -> appendQuoted(value.toString())
        }
    }

    private fun StringBuilder.appendQuoted(str: String) {
        append('"')
        for (ch in str) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) {
                    append("\\u")
                    append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    append(ch)
                }
            }
        }
        append('"')
    }

    fun parseObject(input: String): Map<String, Any?> {
        val parser = Parser(input)
        val result = parser.parseValue()
        parser.skipWhitespace()
        if (!parser.isAtEnd()) {
            throw IllegalArgumentException("Unexpected trailing JSON content.")
        }
        @Suppress("UNCHECKED_CAST")
        return result as? Map<String, Any?>
            ?: throw IllegalArgumentException("Expected JSON object.")
    }

    private class Parser(private val src: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= src.length

        fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        fun parseValue(): Any? {
            skipWhitespace()
            if (isAtEnd()) throw IllegalArgumentException("Unexpected end of JSON.")
            return when (src[pos]) {
                '{' -> parseObj()
                '[' -> parseArr()
                '"' -> parseStr()
                't' -> expectLiteral("true", true)
                'f' -> expectLiteral("false", false)
                'n' -> expectLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected char '${src[pos]}' at index $pos")
            }
        }

        private fun parseObj(): Map<String, Any?> {
            pos++ // '{'
            skipWhitespace()
            val map = linkedMapOf<String, Any?>()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseStr()
                skipWhitespace()
                if (isAtEnd() || src[pos] != ':') {
                    throw IllegalArgumentException("Expected ':' after key at index $pos")
                }
                pos++
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (isAtEnd()) throw IllegalArgumentException("Unterminated JSON object.")
                when (src[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at index $pos")
                }
            }
        }

        private fun parseArr(): List<Any?> {
            pos++ // '['
            skipWhitespace()
            val list = mutableListOf<Any?>()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                if (isAtEnd()) throw IllegalArgumentException("Unterminated JSON array.")
                when (src[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at index $pos")
                }
            }
        }

        private fun parseStr(): String {
            if (isAtEnd() || src[pos] != '"') {
                throw IllegalArgumentException("Expected '\"' at index $pos")
            }
            pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (isAtEnd()) throw IllegalArgumentException("Unterminated escape.")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) {
                                    throw IllegalArgumentException("Invalid unicode escape.")
                                }
                                val code = src.substring(pos, pos + 4).toInt(16)
                                pos += 4
                                sb.append(code.toChar())
                            }
                            else -> throw IllegalArgumentException("Invalid escape '\\$esc'")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated JSON string.")
        }

        private fun expectLiteral(literal: String, value: Any?): Any? {
            if (!src.startsWith(literal, pos)) {
                throw IllegalArgumentException("Expected '$literal' at index $pos")
            }
            pos += literal.length
            return value
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos] in '0'..'9') pos++
            var isFloat = false
            if (pos < src.length && src[pos] == '.') {
                isFloat = true
                pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }
    }
}
