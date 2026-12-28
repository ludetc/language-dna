package com.ludet.language_dna.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ludet.language_dna.data.CsvSentenceParser
import com.ludet.language_dna.model.LanguageProfile
import com.ludet.language_dna.model.SentenceItem
import com.ludet.language_dna.model.SentenceStatus
import com.ludet.language_dna.model.SessionSummary
import com.ludet.language_dna.model.StudyMode
import java.util.UUID

enum class AppDestination(val label: String) {
    DASHBOARD("Home"),
    PRACTICE("Practice"),
    SENTENCES("CSV / Sentences"),
    LANGUAGES("Languages"),
    SETTINGS("Settings")
}

class LanguageDnaState(context: Context) {
    private val prefs = context.getSharedPreferences("language_dna_prefs", Context.MODE_PRIVATE)

    var currentDestination by mutableStateOf(AppDestination.DASHBOARD)
    var selectedStudyMode by mutableStateOf(StudyMode.STANDARD_REVIEW)

    var nativeLanguageName by mutableStateOf(
        prefs.getString(KEY_NATIVE_LANGUAGE, "English") ?: "English"
    )
        private set

    var elevenLabsApiKey by mutableStateOf(
        prefs.getString(KEY_ELEVENLABS_API_KEY, "") ?: ""
    )
        private set

    var elevenLabsDefaultVoiceId by mutableStateOf(
        prefs.getString(KEY_ELEVENLABS_VOICE_ID, "21m00Tcm4TlvDq8ikWAM") ?: "21m00Tcm4TlvDq8ikWAM"
    )
        private set

    val targetLanguages = mutableStateListOf(
        LanguageProfile(id = "es", name = "Spanish", code = "es", flagEmoji = "🇪🇸"),
        LanguageProfile(id = "fr", name = "French", code = "fr", flagEmoji = "🇫🇷"),
        LanguageProfile(id = "de", name = "German", code = "de", flagEmoji = "🇩🇪")
    )

    var activeTargetLanguageId by mutableStateOf("es")

    val activeTargetLanguage: LanguageProfile
        get() = targetLanguages.firstOrNull { it.id == activeTargetLanguageId }
            ?: targetLanguages.first()

    val sentences = mutableStateListOf(
        SentenceItem(
            id = "sample-es-1",
            targetLanguageId = "es",
            nativeText = "Where is the train station?",
            targetText = "¿Dónde está la estación de tren?",
            status = SentenceStatus.FAMILIAR,
            totalAttempts = 4,
            correctAnswers = 3,
            incorrectAnswers = 1,
            separateSessionsCount = 2,
            recentConfidence = 0.8f,
            longTermConfidence = 0.45f
        ),
        SentenceItem(
            id = "sample-es-2",
            targetLanguageId = "es",
            nativeText = "I would like a cup of coffee, please.",
            targetText = "Me gustaría una taza de café, por favor.",
            status = SentenceStatus.LEARNING,
            totalAttempts = 2,
            correctAnswers = 1,
            incorrectAnswers = 1,
            separateSessionsCount = 1,
            recentConfidence = 0.5f,
            longTermConfidence = 0.2f
        ),
        SentenceItem(
            id = "sample-es-3",
            targetLanguageId = "es",
            nativeText = "Can you speak a little slower?",
            targetText = "¿Puedes hablar un poco más despacio?",
            status = SentenceStatus.NEW
        ),
        SentenceItem(
            id = "sample-fr-1",
            targetLanguageId = "fr",
            nativeText = "Where is the train station?",
            targetText = "Où est la gare ?",
            status = SentenceStatus.NEW
        )
    )

    val sessionHistory = mutableStateListOf(
        SessionSummary(
            id = "sess-1",
            targetLanguageId = "es",
            mode = StudyMode.STANDARD_REVIEW,
            correctCount = 4,
            totalCount = 5,
            timestampMs = System.currentTimeMillis() - 86_400_000L
        )
    )

    fun sentencesForActiveLanguage(): List<SentenceItem> =
        sentences.filter { it.targetLanguageId == activeTargetLanguageId }

    fun saveNativeLanguage(name: String) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) {
            nativeLanguageName = trimmed
            prefs.edit().putString(KEY_NATIVE_LANGUAGE, trimmed).apply()
        }
    }

    fun saveElevenLabsSettings(apiKey: String, defaultVoiceId: String) {
        elevenLabsApiKey = apiKey.trim()
        elevenLabsDefaultVoiceId = defaultVoiceId.trim()
        prefs.edit()
            .putString(KEY_ELEVENLABS_API_KEY, elevenLabsApiKey)
            .putString(KEY_ELEVENLABS_VOICE_ID, elevenLabsDefaultVoiceId)
            .apply()
    }

    fun addTargetLanguage(name: String, code: String, flagEmoji: String = "🌐", voiceId: String = "") {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val cleanCode = code.trim().lowercase().ifEmpty {
            cleanName.take(2).lowercase()
        }
        val existing = targetLanguages.firstOrNull {
            it.name.equals(cleanName, ignoreCase = true) || it.code.equals(cleanCode, ignoreCase = true)
        }
        if (existing != null) {
            activeTargetLanguageId = existing.id
            return
        }
        val id = "$cleanCode-${UUID.randomUUID().toString().take(4)}"
        val profile = LanguageProfile(
            id = id,
            name = cleanName,
            code = cleanCode,
            flagEmoji = flagEmoji.ifBlank { "🌐" },
            elevenLabsVoiceId = voiceId.trim()
        )
        targetLanguages.add(profile)
        activeTargetLanguageId = profile.id
    }

    fun removeTargetLanguage(languageId: String) {
        if (targetLanguages.size <= 1) return
        targetLanguages.removeAll { it.id == languageId }
        sentences.removeAll { it.targetLanguageId == languageId }
        if (activeTargetLanguageId == languageId) {
            activeTargetLanguageId = targetLanguages.first().id
        }
    }

    fun importCsvContent(csvContent: String): Int {
        val parsedRows = CsvSentenceParser.parse(csvContent)
        var addedCount = 0

        for (row in parsedRows) {
            val targetLangId = resolveLanguageId(row.languageHint)
            val alreadyExists = sentences.any {
                it.targetLanguageId == targetLangId &&
                    it.targetText.equals(row.targetText, ignoreCase = true)
            }
            if (!alreadyExists) {
                sentences.add(
                    SentenceItem(
                        id = UUID.randomUUID().toString(),
                        targetLanguageId = targetLangId,
                        nativeText = row.nativeText,
                        targetText = row.targetText,
                        status = SentenceStatus.NEW
                    )
                )
                addedCount++
            }
        }
        return addedCount
    }

    private fun resolveLanguageId(languageHint: String?): String {
        if (languageHint.isNullOrBlank()) return activeTargetLanguageId
        val matched = targetLanguages.firstOrNull {
            it.name.equals(languageHint, ignoreCase = true) ||
                it.code.equals(languageHint, ignoreCase = true)
        }
        if (matched != null) return matched.id

        // Create a new desired language automatically if the CSV specifies one
        val code = languageHint.take(2).lowercase()
        val newProfile = LanguageProfile(
            id = "$code-${UUID.randomUUID().toString().take(4)}",
            name = languageHint.replaceFirstChar { it.uppercase() },
            code = code
        )
        targetLanguages.add(newProfile)
        return newProfile.id
    }

    fun recordAttempt(sentenceId: String, isCorrect: Boolean) {
        val index = sentences.indexOfFirst { it.id == sentenceId }
        if (index == -1) return
        val item = sentences[index]
        val newAttempts = item.totalAttempts + 1
        val newCorrect = item.correctAnswers + if (isCorrect) 1 else 0
        val newIncorrect = item.incorrectAnswers + if (!isCorrect) 1 else 0

        val updatedStatus = when {
            !isCorrect && item.status == SentenceStatus.MASTERED -> SentenceStatus.CONSOLIDATING
            !isCorrect -> SentenceStatus.LEARNING
            item.status == SentenceStatus.NEW && isCorrect -> SentenceStatus.LEARNING
            item.status == SentenceStatus.LEARNING && newCorrect >= 2 -> SentenceStatus.FAMILIAR
            else -> item.status
        }

        sentences[index] = item.copy(
            totalAttempts = newAttempts,
            correctAnswers = newCorrect,
            incorrectAnswers = newIncorrect,
            status = updatedStatus,
            lastTestedEpochMs = System.currentTimeMillis(),
            recentlyForgotten = !isCorrect && item.status != SentenceStatus.NEW
        )
    }

    companion object {
        private const val KEY_NATIVE_LANGUAGE = "native_language"
        private const val KEY_ELEVENLABS_API_KEY = "elevenlabs_api_key"
        private const val KEY_ELEVENLABS_VOICE_ID = "elevenlabs_voice_id"
    }
}
