package com.ludet.language_dna.speech

import java.util.Locale

/**
 * Post-processes raw speech-to-text transcripts from Android's SpeechRecognizer,
 * which frequently omits punctuation (especially '?') and capitalization even when
 * EXTRA_ENABLE_FORMATTING is requested.
 */
object TranscriptPunctuator {

    private val whitespaceRegex = Regex("\\s+")
    private val standaloneEnglishIRegex = Regex("(?<=\\s)i(?=\\s|'|$|[.,!?])")
    private val leadingOpenersRegex = Regex(
        "^(?:(?:hey|hi|hello|excuse me|sorry|pardon me|please|um|uh|so|well|wait|okay|ok|listen)[,\\s]+)+",
        RegexOption.IGNORE_CASE
    )
    private val spokenQuestionMarkRegex = Regex("\\s+question\\s+mark\\.?$", RegexOption.IGNORE_CASE)

    private val englishWhWords = setOf(
        "what", "what's", "whats",
        "where", "where's", "wheres",
        "when", "when's", "whens",
        "why", "why's", "whys",
        "who", "who's", "whos", "whom", "whose",
        "which",
        "how", "how's", "hows"
    )

    private val englishExclamationAdjectives = setOf(
        "nice", "great", "cool", "sweet", "funny", "weird", "strange",
        "amazing", "awesome", "beautiful", "lovely", "sad", "bad",
        "terrible", "wonderful", "cute", "crazy", "interesting"
    )

    private val englishAlwaysQuestionStarters = setOf(
        "is", "are", "am", "was", "were",
        "can", "could", "will", "would", "shall", "should", "may", "might",
        "does", "did", "has", "had",
        "isn't", "aren't", "wasn't", "weren't",
        "doesn't", "didn't",
        "can't", "couldn't", "won't", "wouldn't", "shouldn't",
        "haven't", "hasn't", "hadn't"
    )

    private val englishSubjectPronouns = setOf(
        "you", "i", "we", "they", "he", "she", "it", "there", "anyone", "anybody", "everyone"
    )

    private val englishTagEndings = listOf(
        "isn't it", "aren't you", "don't you", "do you", "didn't you",
        "can't you", "won't you", "wouldn't you", "isn't he", "isn't she",
        "aren't they", "haven't you", "right", "huh", "or not", "or what"
    )

    private val englishWhenNonQuestionSubjects = setOf(
        "i", "i'm", "i've", "i'll", "i'd",
        "you", "you're", "you've", "you'll", "you'd",
        "we", "we're", "we've", "we'll", "we'd",
        "they", "they're", "they've", "they'll", "they'd",
        "he", "he's", "she", "she's", "it", "it's"
    )

    private val frenchQuestionStarters = listOf(
        "est-ce que", "est-ce qu'", "qu'est-ce que", "qu'est-ce qu'",
        "où ", "ou est", "comment ", "pourquoi ", "combien ",
        "quel ", "quelle ", "quels ", "quelles ",
        "qui est", "qui a", "qui peut", "qui veut",
        "as-tu", "avez-vous", "es-tu", "êtes-vous", "etes-vous",
        "peux-tu", "pouvez-vous", "veux-tu", "voulez-vous",
        "vas-tu", "allez-vous", "sais-tu", "savez-vous", "y a-t-il"
    )

    private val frenchTagEndings = listOf(
        "n'est-ce pas", "pas vrai", "d'accord"
    )

    private val spanishQuestionStarters = listOf(
        "qué ", "que es", "que haces", "que pasa", "que tal",
        "dónde ", "donde esta", "donde está", "donde queda",
        "cuándo ", "cuando es", "por qué ", "por que ",
        "quién ", "quien es", "cuál ", "cuáles ", "cómo ", "como estas", "como estás",
        "cuánto ", "cuántos ", "cuánta ", "cuántas ",
        "puedes ", "puede ", "tienes ", "tiene ", "sabes ", "quieres "
    )

    private val arabicQuestionStarters = listOf(
        "هل ", "أين ", "اين ", "فين ", "شحال ", "علاش ",
        "إيمتى ", "ايمتى ", "شنو ", "اشنو ", "واش ", "كيفاش ", "شكون "
    )

    fun format(rawTranscript: String, localeTag: String = "en-US"): String {
        var text = rawTranscript.trim().replace(whitespaceRegex, " ")
        if (text.isEmpty()) return ""

        val lang = localeTag.trim().lowercase(Locale.US).substringBefore('-').substringBefore('_')

        // Handle literal spoken "question mark" at the end
        var forcedQuestion = false
        if (lang == "en" || lang.isEmpty()) {
            val replaced = spokenQuestionMarkRegex.replace(text, "")
            if (replaced != text) {
                text = replaced.trimEnd()
                forcedQuestion = true
            }
        }

        // Capitalize first character and standalone English "I"
        text = capitalizeSentence(text, lang)

        // Respect already-explicit '?' / '!' / '؟'
        val lastChar = text.lastOrNull()
        if (lastChar == '?' || lastChar == '!' || lastChar == '؟') {
            return if (lang == "es" && lastChar == '?' && !text.startsWith("¿")) {
                "¿$text"
            } else {
                text
            }
        }

        // Strip trailing period while checking whether the sentence is actually a question
        val hadTrailingPeriod = lastChar == '.'
        val bodyWithoutPeriod = if (hadTrailingPeriod) text.dropLast(1).trimEnd() else text

        val question = forcedQuestion || isQuestion(bodyWithoutPeriod, lang)
        if (!question) {
            return text
        }

        return when (lang) {
            "ar" -> "$bodyWithoutPeriod؟"
            "es" -> if (bodyWithoutPeriod.startsWith("¿")) {
                "$bodyWithoutPeriod?"
            } else {
                "¿$bodyWithoutPeriod?"
            }
            else -> "$bodyWithoutPeriod?"
        }
    }

    internal fun isQuestion(text: String, lang: String): Boolean {
        val normalized = text.trim().lowercase(Locale.US)
        if (normalized.isEmpty()) return false

        return when (lang) {
            "fr" -> isFrenchQuestion(normalized)
            "es" -> isSpanishQuestion(normalized)
            "ar" -> isArabicQuestion(normalized)
            else -> isEnglishQuestion(normalized)
        }
    }

    private fun isEnglishQuestion(lower: String): Boolean {
        val core = leadingOpenersRegex.replace(lower, "").trim()
        if (core.isEmpty()) return false

        val words = core.split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return false

        val first = words[0].trim(',', ';')
        val second = words.getOrNull(1)?.trim(',', ';')

        // Check tag questions at end (e.g. "You're coming, right", "It's cold, isn't it")
        if (words.size >= 3) {
            for (tag in englishTagEndings) {
                if (core.endsWith(" $tag") || core.endsWith(", $tag")) {
                    return true
                }
            }
        }

        // Wh-questions: "what are you doing", "where is the station", "how much is this"
        if (first in englishWhWords) {
            // Exclude exclamations like "what a nice day" / "what an idea"
            if (first == "what" && (second == "a" || second == "an")) {
                return false
            }
            // Exclude exclamations like "how nice" / "how wonderful" (unless inverted like "how nice is that")
            if (first == "how" && second in englishExclamationAdjectives) {
                val third = words.getOrNull(2)
                return third in englishAlwaysQuestionStarters
            }
            // Exclude temporal clauses like "when I get home" / "when you arrive"
            if (first == "when" && second in englishWhenNonQuestionSubjects) {
                return false
            }
            return true
        }

        if (words.size < 2) return false

        // Auxiliary / modal inversions: "are you ready", "can you speak slower", "would you like coffee"
        if (first in englishAlwaysQuestionStarters) {
            return true
        }

        // "do you...", "don't you...", "have you..." (avoids imperatives like "don't worry", "have a nice day")
        if (first == "do" || first == "don't" || first == "dont" || first == "have") {
            return second in englishSubjectPronouns
        }

        return false
    }

    private fun isFrenchQuestion(lower: String): Boolean {
        if (frenchQuestionStarters.any { lower.startsWith(it) }) return true
        if (frenchTagEndings.any { lower.endsWith(" $it") || lower.endsWith(", $it") }) return true
        return false
    }

    private fun isSpanishQuestion(lower: String): Boolean {
        return spanishQuestionStarters.any { lower.startsWith(it) }
    }

    private fun isArabicQuestion(text: String): Boolean {
        return arabicQuestionStarters.any { text.startsWith(it) }
    }

    private fun capitalizeSentence(text: String, lang: String): String {
        val withFirstCap = text.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
        }
        return if (lang == "en" || lang.isEmpty()) {
            standaloneEnglishIRegex.replace(withFirstCap, "I")
        } else {
            withFirstCap
        }
    }
}
