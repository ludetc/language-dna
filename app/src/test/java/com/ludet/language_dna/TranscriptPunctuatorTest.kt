package com.ludet.language_dna

import com.ludet.language_dna.speech.TranscriptPunctuator
import org.junit.Assert.assertEquals
import org.junit.Test

class TranscriptPunctuatorTest {

    @Test
    fun addsQuestionMarkAndCapitalizationToEnglishQuestions() {
        assertEquals(
            "What are you doing?",
            TranscriptPunctuator.format("what are you doing", "en-US")
        )
        assertEquals(
            "Where is the train station?",
            TranscriptPunctuator.format("where is the train station", "en-US")
        )
        assertEquals(
            "Can you speak a little slower?",
            TranscriptPunctuator.format("can you speak a little slower", "en-US")
        )
        assertEquals(
            "Do you have coffee?",
            TranscriptPunctuator.format("do you have coffee", "en-US")
        )
        assertEquals(
            "Could I get the bill please?",
            TranscriptPunctuator.format("could i get the bill please", "en-US")
        )
        assertEquals(
            "Hey what are you doing?",
            TranscriptPunctuator.format("hey what are you doing", "en-US")
        )
        assertEquals(
            "How much does this cost?",
            TranscriptPunctuator.format("how much does this cost.", "en-US")
        )
        assertEquals(
            "You are ready right?",
            TranscriptPunctuator.format("you are ready right", "en-US")
        )
    }

    @Test
    fun doesNotAddQuestionMarkToStatementsImperativesOrExclamations() {
        assertEquals(
            "I would like a cup of coffee please",
            TranscriptPunctuator.format("i would like a cup of coffee please", "en-US")
        )
        assertEquals(
            "Have a nice day",
            TranscriptPunctuator.format("have a nice day", "en-US")
        )
        assertEquals(
            "Don't worry about it",
            TranscriptPunctuator.format("don't worry about it", "en-US")
        )
        assertEquals(
            "What a beautiful day",
            TranscriptPunctuator.format("what a beautiful day", "en-US")
        )
        assertEquals(
            "When I get home I will call you",
            TranscriptPunctuator.format("when i get home i will call you", "en-US")
        )
    }

    @Test
    fun preservesExistingPunctuationAndHandlesSpokenQuestionMark() {
        assertEquals(
            "What are you doing?",
            TranscriptPunctuator.format("What are you doing?", "en-US")
        )
        assertEquals(
            "What are you doing?",
            TranscriptPunctuator.format("what are you doing question mark", "en-US")
        )
        assertEquals(
            "Est-ce que tu parles anglais?",
            TranscriptPunctuator.format("est-ce que tu parles anglais", "fr-FR")
        )
        assertEquals(
            "¿Dónde está la estación?",
            TranscriptPunctuator.format("dónde está la estación", "es-ES")
        )
    }
}
