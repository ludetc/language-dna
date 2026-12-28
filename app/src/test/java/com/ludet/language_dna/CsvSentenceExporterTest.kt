package com.ludet.language_dna

import com.ludet.language_dna.data.CsvSentenceExporter
import com.ludet.language_dna.data.CsvSentenceParser
import com.ludet.language_dna.data.LanguageFlagCatalog
import com.ludet.language_dna.model.UntranslatedSentence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class CsvSentenceExporterTest {

    @Test
    fun exportUntranslated_formatsHeaderEscapesQuotesAndCommas() {
        val items = listOf(
            UntranslatedSentence(
                id = "1",
                nativeText = "Where is the \"train\" station, please?",
                nativeLanguage = "English",
                targetLanguageName = "Spanish"
            ),
            UntranslatedSentence(
                id = "2",
                nativeText = "I would like a coffee.",
                nativeLanguage = "English",
                targetLanguageName = ""
            )
        )

        val csv = CsvSentenceExporter.exportUntranslated(items, defaultTargetLanguageName = "French")
        val lines = csv.trimEnd().lines()

        assertEquals(3, lines.size)
        assertEquals("native,target,language", lines[0])
        assertEquals("\"Where is the \"\"train\"\" station, please?\",\"\",\"Spanish\"", lines[1])
        assertEquals("\"I would like a coffee.\",\"\",\"French\"", lines[2])
    }

    @Test
    fun exportUntranslated_roundTripsThroughCsvSentenceParserAfterTranslationAdded() {
        val items = listOf(
            UntranslatedSentence(
                id = "1",
                nativeText = "Good morning, friend!",
                nativeLanguage = "English",
                targetLanguageName = "Italian"
            )
        )

        val exported = CsvSentenceExporter.exportUntranslated(items)
        val translatedCsv = exported.replace("\"\",\"Italian\"", "\"Buongiorno, amico!\",\"Italian\"")

        val parsed = CsvSentenceParser.parse(translatedCsv)
        assertEquals(1, parsed.size)
        assertEquals("Good morning, friend!", parsed[0].nativeText)
        assertEquals("Buongiorno, amico!", parsed[0].targetText)
        assertEquals("Italian", parsed[0].languageHint)
    }

    @Test
    fun suggestedFileName_sanitizesLanguageName() {
        assertEquals("untranslated_sentences_spanish.csv", CsvSentenceExporter.suggestedFileName("Spanish"))
        assertEquals(
            "untranslated_sentences_portuguese_brazil.csv",
            CsvSentenceExporter.suggestedFileName("Portuguese (Brazil)")
        )
        assertEquals("untranslated_sentences.csv", CsvSentenceExporter.suggestedFileName("  "))
    }

    @Test
    fun resolveLocaleTag_mapsNativeLanguageNameToBcp47Tag() {
        assertEquals("en-US", LanguageFlagCatalog.resolveLocaleTag("English", Locale.US))
        assertEquals("es-ES", LanguageFlagCatalog.resolveLocaleTag("Spanish", Locale.US))
        assertEquals("fr-FR", LanguageFlagCatalog.resolveLocaleTag("French", Locale.US))
        assertEquals("ja-JP", LanguageFlagCatalog.resolveLocaleTag("Japanese", Locale.US))
        assertTrue(LanguageFlagCatalog.resolveLocaleTag("", Locale.US).startsWith("en"))
    }
}
