package com.ludet.language_dna.data

import com.ludet.language_dna.model.LanguageProfile
import com.ludet.language_dna.model.SentenceItem
import com.ludet.language_dna.model.SentenceStatus
import com.ludet.language_dna.network.WorkerJson

/**
 * Pure-Kotlin JSON serialization for persisted languages and sentences so
 * round-trip persistence can be verified in local JVM unit tests as well as on Android.
 */
object LocalStateSerializer {

    fun encodeLanguages(languages: List<LanguageProfile>): String {
        val items = languages.map { lang ->
            linkedMapOf<String, Any?>(
                "id" to lang.id,
                "name" to lang.name,
                "code" to lang.code,
                "flagEmoji" to lang.flagEmoji,
                "elevenLabsVoiceId" to lang.elevenLabsVoiceId
            )
        }
        return WorkerJson.encodeObject(linkedMapOf("languages" to items))
    }

    fun decodeLanguages(rawJson: String): List<LanguageProfile>? = runCatching {
        val root = WorkerJson.parseObject(rawJson)
        val rawList = root["languages"] as? List<*> ?: return null
        rawList.mapNotNull { entry ->
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            val id = (obj["id"] as? String)?.trim().orEmpty()
            val name = (obj["name"] as? String)?.trim().orEmpty()
            if (id.isEmpty() || name.isEmpty()) return@mapNotNull null
            val code = (obj["code"] as? String)?.trim().orEmpty().ifEmpty {
                name.take(2).lowercase()
            }
            val flagEmoji = (obj["flagEmoji"] as? String)?.ifBlank {
                LanguageFlagCatalog.DEFAULT_FLAG
            } ?: LanguageFlagCatalog.DEFAULT_FLAG
            val voiceId = (obj["elevenLabsVoiceId"] as? String)?.trim().orEmpty()
            LanguageProfile(
                id = id,
                name = name,
                code = code,
                flagEmoji = flagEmoji,
                elevenLabsVoiceId = voiceId
            )
        }
    }.getOrNull()

    fun encodeSentences(sentences: List<SentenceItem>): String {
        val items = sentences.map { s ->
            linkedMapOf<String, Any?>(
                "id" to s.id,
                "targetLanguageId" to s.targetLanguageId,
                "nativeText" to s.nativeText,
                "targetText" to s.targetText,
                "status" to s.status.name,
                "totalAttempts" to s.totalAttempts,
                "correctAnswers" to s.correctAnswers,
                "incorrectAnswers" to s.incorrectAnswers,
                "separateSessionsCount" to s.separateSessionsCount,
                "lastTestedEpochMs" to s.lastTestedEpochMs,
                "longestGapMs" to s.longestGapMs,
                "recentConfidence" to s.recentConfidence.toDouble(),
                "longTermConfidence" to s.longTermConfidence.toDouble(),
                "recentlyForgotten" to s.recentlyForgotten,
                "audioFileName" to s.audioFileName
            )
        }
        return WorkerJson.encodeObject(linkedMapOf("sentences" to items))
    }

    fun decodeSentences(rawJson: String): List<SentenceItem>? = runCatching {
        val root = WorkerJson.parseObject(rawJson)
        val rawList = root["sentences"] as? List<*> ?: return null
        rawList.mapNotNull { entry ->
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            val id = (obj["id"] as? String)?.trim().orEmpty()
            val targetLanguageId = (obj["targetLanguageId"] as? String)?.trim().orEmpty()
            val nativeText = (obj["nativeText"] as? String)?.trim().orEmpty()
            val targetText = (obj["targetText"] as? String)?.trim().orEmpty()
            if (id.isEmpty() || targetLanguageId.isEmpty() || nativeText.isEmpty() || targetText.isEmpty()) {
                return@mapNotNull null
            }
            val statusName = obj["status"] as? String
            val status = SentenceStatus.entries.firstOrNull { it.name == statusName }
                ?: SentenceStatus.NEW
            SentenceItem(
                id = id,
                targetLanguageId = targetLanguageId,
                nativeText = nativeText,
                targetText = targetText,
                status = status,
                totalAttempts = (obj["totalAttempts"] as? Number)?.toInt() ?: 0,
                correctAnswers = (obj["correctAnswers"] as? Number)?.toInt() ?: 0,
                incorrectAnswers = (obj["incorrectAnswers"] as? Number)?.toInt() ?: 0,
                separateSessionsCount = (obj["separateSessionsCount"] as? Number)?.toInt() ?: 0,
                lastTestedEpochMs = (obj["lastTestedEpochMs"] as? Number)?.toLong(),
                longestGapMs = (obj["longestGapMs"] as? Number)?.toLong() ?: 0L,
                recentConfidence = (obj["recentConfidence"] as? Number)?.toFloat() ?: 0f,
                longTermConfidence = (obj["longTermConfidence"] as? Number)?.toFloat() ?: 0f,
                recentlyForgotten = obj["recentlyForgotten"] as? Boolean ?: false,
                audioFileName = (obj["audioFileName"] as? String)?.trim()?.ifEmpty { null }
            )
        }
    }.getOrNull()
}
