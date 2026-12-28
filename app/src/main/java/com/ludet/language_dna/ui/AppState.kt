package com.ludet.language_dna.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ludet.language_dna.BuildConfig
import com.ludet.language_dna.data.CsvSentenceExporter
import com.ludet.language_dna.data.CsvSentenceParser
import com.ludet.language_dna.data.LanguageFlagCatalog
import com.ludet.language_dna.model.LanguageProfile
import com.ludet.language_dna.model.SentenceItem
import com.ludet.language_dna.model.SentenceStatus
import com.ludet.language_dna.model.SessionSummary
import com.ludet.language_dna.model.StudyMode
import com.ludet.language_dna.model.UntranslatedSentence
import com.ludet.language_dna.network.WorkerAiClient
import com.ludet.language_dna.network.WorkerHealthInfo
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class AppDestination(val label: String) {
    DASHBOARD("Home"),
    PRACTICE("Practice"),
    SENTENCES("Sentences"),
    LANGUAGES("Languages"),
    SETTINGS("Settings")
}

enum class SentencesTab(val label: String) {
    TRANSLATED("Translated"),
    UNTRANSLATED("Voice / Untranslated")
}

class LanguageDnaState(context: Context) {
    private val prefs = context.getSharedPreferences("language_dna_prefs", Context.MODE_PRIVATE)

    var currentDestination by mutableStateOf(AppDestination.DASHBOARD)
    var selectedStudyMode by mutableStateOf(StudyMode.STANDARD_REVIEW)
    var selectedSentencesTab by mutableStateOf(SentencesTab.TRANSLATED)

    var nativeLanguageName by mutableStateOf(
        prefs.getString(KEY_NATIVE_LANGUAGE, "English") ?: "English"
    )
        private set

    var workerBaseUrl by mutableStateOf(
        prefs.getString(KEY_WORKER_BASE_URL, null)
            ?.ifBlank { BuildConfig.WORKER_BASE_URL }
            ?: BuildConfig.WORKER_BASE_URL
    )
        private set

    var workerAppSecret by mutableStateOf(
        prefs.getString(KEY_WORKER_APP_SECRET, null)
            ?.ifBlank { BuildConfig.WORKER_APP_SECRET }
            ?: BuildConfig.WORKER_APP_SECRET
    )
        private set

    var elevenLabsDefaultVoiceId by mutableStateOf(
        prefs.getString(KEY_ELEVENLABS_VOICE_ID, DEFAULT_ELEVENLABS_VOICE_ID)
            ?: DEFAULT_ELEVENLABS_VOICE_ID
    )
        private set

    var elevenLabsModelId by mutableStateOf(
        prefs.getString(KEY_ELEVENLABS_MODEL_ID, DEFAULT_ELEVENLABS_MODEL_ID)
            ?: DEFAULT_ELEVENLABS_MODEL_ID
    )
        private set

    val isWorkerConfigured: Boolean
        get() = workerBaseUrl.isNotBlank() && workerAppSecret.isNotBlank()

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

    fun saveWorkerSettings(
        baseUrl: String,
        appSecret: String,
        defaultVoiceId: String,
        modelId: String
    ) {
        workerBaseUrl = baseUrl.trim().trimEnd('/')
        workerAppSecret = appSecret.trim()
        elevenLabsDefaultVoiceId = defaultVoiceId.trim().ifBlank { DEFAULT_ELEVENLABS_VOICE_ID }
        elevenLabsModelId = modelId.trim().ifBlank { DEFAULT_ELEVENLABS_MODEL_ID }
        prefs.edit()
            .putString(KEY_WORKER_BASE_URL, workerBaseUrl)
            .putString(KEY_WORKER_APP_SECRET, workerAppSecret)
            .putString(KEY_ELEVENLABS_VOICE_ID, elevenLabsDefaultVoiceId)
            .putString(KEY_ELEVENLABS_MODEL_ID, elevenLabsModelId)
            .apply()
    }

    fun effectiveVoiceIdFor(language: LanguageProfile): String =
        language.elevenLabsVoiceId.trim().ifBlank { elevenLabsDefaultVoiceId }

    fun updateTargetLanguageVoiceId(languageId: String, voiceId: String) {
        val index = targetLanguages.indexOfFirst { it.id == languageId }
        if (index == -1) return
        val trimmed = voiceId.trim()
        targetLanguages[index] = targetLanguages[index].copy(elevenLabsVoiceId = trimmed)
        persistLanguageVoiceOverrides()
    }

    private fun createWorkerClient(): WorkerAiClient = WorkerAiClient(
        baseUrl = workerBaseUrl,
        appSecret = workerAppSecret,
        appId = BuildConfig.APPLICATION_ID
    )

    suspend fun testWorkerConnection(): Result<WorkerHealthInfo> = runCatching {
        createWorkerClient().checkHealth()
    }

    suspend fun translateSentence(
        nativeText: String,
        sourceLanguage: String = nativeLanguageName,
        targetLanguage: String = activeTargetLanguage.name
    ): Result<String> = runCatching {
        createWorkerClient().translate(
            text = nativeText,
            sourceLanguage = sourceLanguage,
            targetLanguage = targetLanguage
        )
    }

    suspend fun translateAllUntranslated(): Result<Int> = runCatching {
        val snapshot = untranslatedSentences.toList()
        if (snapshot.isEmpty()) return@runCatching 0

        val client = createWorkerClient()
        var promotedCount = 0

        val grouped = snapshot.groupBy { item ->
            val src = item.nativeLanguage.ifBlank { nativeLanguageName }
            val tgt = item.targetLanguageName.ifBlank { activeTargetLanguage.name }
            src to tgt
        }

        for ((pair, items) in grouped) {
            val (sourceLang, targetLang) = pair
            // Process in chunks of 50 to stay within Worker batch limits
            for (chunk in items.chunked(50)) {
                val translations = client.translateBatch(
                    texts = chunk.map { it.nativeText },
                    sourceLanguage = sourceLang,
                    targetLanguage = targetLang
                )
                chunk.zip(translations).forEach { (item, translated) ->
                    if (translated.isNotBlank() && promoteUntranslatedSentence(item.id, translated)) {
                        promotedCount++
                    }
                }
            }
        }
        promotedCount
    }

    suspend fun synthesizeTargetSpeech(
        text: String,
        targetLanguage: LanguageProfile = activeTargetLanguage
    ): Result<ByteArray> = runCatching {
        createWorkerClient().synthesizeSpeech(
            text = text,
            voiceId = effectiveVoiceIdFor(targetLanguage),
            modelId = elevenLabsModelId,
            languageCode = targetLanguage.code,
            languageName = targetLanguage.name
        )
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
        if (profile.elevenLabsVoiceId.isNotBlank()) {
            persistLanguageVoiceOverrides()
        }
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
        val resolvedFlag = LanguageFlagCatalog.autoResolveFlag(languageHint, code)
            ?: LanguageFlagCatalog.DEFAULT_FLAG
        val newProfile = LanguageProfile(
            id = "$code-${UUID.randomUUID().toString().take(4)}",
            name = languageHint.replaceFirstChar { it.uppercase() },
            code = code,
            flagEmoji = resolvedFlag
        )
        targetLanguages.add(newProfile)
        return newProfile.id
    }

    val untranslatedSentences = mutableStateListOf<UntranslatedSentence>()

    init {
        loadLanguageVoiceOverrides()
        loadUntranslatedSentences()
    }

    fun openVoiceCapture() {
        selectedSentencesTab = SentencesTab.UNTRANSLATED
        currentDestination = AppDestination.SENTENCES
    }

    fun addUntranslatedSentence(
        nativeText: String,
        targetLanguageName: String = activeTargetLanguage.name
    ): Boolean {
        val cleanText = nativeText.trim()
        if (cleanText.isEmpty()) return false
        val alreadyExists = untranslatedSentences.any {
            it.nativeText.equals(cleanText, ignoreCase = true)
        }
        if (alreadyExists) return false

        untranslatedSentences.add(
            0,
            UntranslatedSentence(
                id = UUID.randomUUID().toString(),
                nativeText = cleanText,
                nativeLanguage = nativeLanguageName,
                targetLanguageName = targetLanguageName.trim()
            )
        )
        persistUntranslatedSentences()
        return true
    }

    fun updateUntranslatedSentence(id: String, updatedText: String) {
        val clean = updatedText.trim()
        if (clean.isEmpty()) return
        val index = untranslatedSentences.indexOfFirst { it.id == id }
        if (index == -1) return
        untranslatedSentences[index] = untranslatedSentences[index].copy(nativeText = clean)
        persistUntranslatedSentences()
    }

    fun removeUntranslatedSentence(id: String) {
        if (untranslatedSentences.removeAll { it.id == id }) {
            persistUntranslatedSentences()
        }
    }

    fun clearUntranslatedSentences() {
        if (untranslatedSentences.isNotEmpty()) {
            untranslatedSentences.clear()
            persistUntranslatedSentences()
        }
    }

    fun promoteUntranslatedSentence(id: String, targetText: String): Boolean {
        val cleanTarget = targetText.trim()
        if (cleanTarget.isEmpty()) return false
        val item = untranslatedSentences.firstOrNull { it.id == id } ?: return false
        val targetLangId = resolveLanguageId(item.targetLanguageName.ifBlank { null })

        val alreadyExists = sentences.any {
            it.targetLanguageId == targetLangId &&
                it.targetText.equals(cleanTarget, ignoreCase = true)
        }
        if (!alreadyExists) {
            sentences.add(
                0,
                SentenceItem(
                    id = UUID.randomUUID().toString(),
                    targetLanguageId = targetLangId,
                    nativeText = item.nativeText,
                    targetText = cleanTarget,
                    status = SentenceStatus.NEW
                )
            )
        }
        removeUntranslatedSentence(id)
        return true
    }

    fun exportUntranslatedCsv(): String = CsvSentenceExporter.exportUntranslated(
        sentences = untranslatedSentences.toList(),
        defaultTargetLanguageName = activeTargetLanguage.name
    )

    private fun loadUntranslatedSentences() {
        val rawJson = prefs.getString(KEY_UNTRANSLATED_SENTENCES, null) ?: return
        runCatching {
            val array = JSONArray(rawJson)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val nativeText = obj.optString("nativeText").trim()
                if (nativeText.isNotEmpty()) {
                    untranslatedSentences.add(
                        UntranslatedSentence(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            nativeText = nativeText,
                            nativeLanguage = obj.optString("nativeLanguage").ifBlank { nativeLanguageName },
                            targetLanguageName = obj.optString("targetLanguageName"),
                            createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis())
                        )
                    )
                }
            }
        }
    }

    private fun persistUntranslatedSentences() {
        val array = JSONArray()
        for (item in untranslatedSentences) {
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("nativeText", item.nativeText)
                    put("nativeLanguage", item.nativeLanguage)
                    put("targetLanguageName", item.targetLanguageName)
                    put("createdAtEpochMs", item.createdAtEpochMs)
                }
            )
        }
        prefs.edit().putString(KEY_UNTRANSLATED_SENTENCES, array.toString()).apply()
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

    private fun loadLanguageVoiceOverrides() {
        val raw = prefs.getString(KEY_LANGUAGE_VOICE_OVERRIDES, null) ?: return
        runCatching {
            val obj = JSONObject(raw)
            for (i in targetLanguages.indices) {
                val lang = targetLanguages[i]
                val savedVoice = obj.optString(lang.id, "").trim()
                if (savedVoice.isNotEmpty()) {
                    targetLanguages[i] = lang.copy(elevenLabsVoiceId = savedVoice)
                }
            }
        }
    }

    private fun persistLanguageVoiceOverrides() {
        val obj = JSONObject()
        for (lang in targetLanguages) {
            if (lang.elevenLabsVoiceId.isNotBlank()) {
                obj.put(lang.id, lang.elevenLabsVoiceId.trim())
            }
        }
        prefs.edit().putString(KEY_LANGUAGE_VOICE_OVERRIDES, obj.toString()).apply()
    }

    companion object {
        private const val KEY_NATIVE_LANGUAGE = "native_language"
        private const val KEY_WORKER_BASE_URL = "worker_base_url"
        private const val KEY_WORKER_APP_SECRET = "worker_app_secret"
        private const val KEY_ELEVENLABS_VOICE_ID = "elevenlabs_voice_id"
        private const val KEY_ELEVENLABS_MODEL_ID = "elevenlabs_model_id"
        private const val KEY_LANGUAGE_VOICE_OVERRIDES = "language_voice_overrides_json"
        private const val KEY_UNTRANSLATED_SENTENCES = "untranslated_sentences_json"

        const val DEFAULT_ELEVENLABS_VOICE_ID = "21m00Tcm4TlvDq8ikWAM"
        const val DEFAULT_ELEVENLABS_MODEL_ID = "eleven_v4"
    }
}
