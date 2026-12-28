package com.ludet.language_dna

import com.ludet.language_dna.data.LocalStateSerializer
import com.ludet.language_dna.model.LanguageProfile
import com.ludet.language_dna.model.SentenceItem
import com.ludet.language_dna.model.SentenceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class LocalStateSerializerTest {

    @Test
    fun languagesRoundTripPreservesAddedDarijaAndRemovedGerman() {
        val saved = listOf(
            LanguageProfile(id = "es", name = "Spanish", code = "es", flagEmoji = "🇪🇸"),
            LanguageProfile(id = "fr", name = "French", code = "fr", flagEmoji = "🇫🇷"),
            LanguageProfile(
                id = "ar-9a1b",
                name = "Moroccan Darija",
                code = "ar",
                flagEmoji = "🇲🇦",
                elevenLabsVoiceId = "DarijaVoice12345"
            )
        )

        val json = LocalStateSerializer.encodeLanguages(saved)
        val restored = LocalStateSerializer.decodeLanguages(json)

        assertNotNull(restored)
        assertEquals(saved, restored)
    }

    @Test
    fun sentencesRoundTripPreservesProgressAndUnicodeText() {
        val saved = listOf(
            SentenceItem(
                id = "s-1",
                targetLanguageId = "ar-9a1b",
                nativeText = "Where is the train station?",
                targetText = "فين كاينة المحطة ديال التران؟",
                status = SentenceStatus.CONSOLIDATING,
                totalAttempts = 6,
                correctAnswers = 5,
                incorrectAnswers = 1,
                separateSessionsCount = 3,
                lastTestedEpochMs = 1_798_460_000_000L,
                longestGapMs = 172_800_000L,
                recentConfidence = 0.85f,
                longTermConfidence = 0.7f,
                recentlyForgotten = false,
                audioFileName = "sentence_s-1.mp3"
            )
        )

        val json = LocalStateSerializer.encodeSentences(saved)
        val restored = LocalStateSerializer.decodeSentences(json)

        assertNotNull(restored)
        assertEquals(saved, restored)
    }
}
