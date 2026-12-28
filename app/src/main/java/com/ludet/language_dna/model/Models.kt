package com.ludet.language_dna.model

enum class SentenceStatus(val label: String, val description: String) {
    NEW("New", "Never tested"),
    LEARNING("Learning", "Being actively learned, not yet reliable"),
    FAMILIAR("Familiar", "Usually understood, not yet proven over time"),
    CONSOLIDATING("Consolidating", "Successfully recalled across multiple sessions"),
    MASTERED("Mastered", "Consistently recalled after increasingly long gaps")
}

enum class StudyMode(val title: String, val subtitle: String) {
    STANDARD_REVIEW(
        title = "Standard Review",
        subtitle = "Spaced repetition across your sentence collection"
    ),
    FOCUS_MODE(
        title = "Focus Mode",
        subtitle = "Intensive practice of 3–5 sentences, prioritizing weak spots"
    )
}

data class LanguageProfile(
    val id: String,
    val name: String,
    val code: String,
    val flagEmoji: String = "🌐",
    val elevenLabsVoiceId: String = ""
)

data class SentenceItem(
    val id: String,
    val targetLanguageId: String,
    val nativeText: String,
    val targetText: String,
    val status: SentenceStatus = SentenceStatus.NEW,
    val totalAttempts: Int = 0,
    val correctAnswers: Int = 0,
    val incorrectAnswers: Int = 0,
    val separateSessionsCount: Int = 0,
    val lastTestedEpochMs: Long? = null,
    val longestGapMs: Long = 0L,
    val recentConfidence: Float = 0f,
    val longTermConfidence: Float = 0f,
    val recentlyForgotten: Boolean = false,
    val audioFileName: String? = null
)

data class SessionSummary(
    val id: String,
    val targetLanguageId: String,
    val mode: StudyMode,
    val correctCount: Int,
    val totalCount: Int,
    val timestampMs: Long
)

data class UntranslatedSentence(
    val id: String,
    val nativeText: String,
    val nativeLanguage: String,
    val targetLanguageName: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
