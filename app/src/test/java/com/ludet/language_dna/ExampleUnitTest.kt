package com.ludet.language_dna

import com.ludet.language_dna.data.CsvSentenceParser
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun csvParser_parsesTwoAndThreeColumnRowsAndSkipsHeader() {
        val sampleCsv = """
            native,target,language
            "Where is the train station?","¿Dónde está la estación de tren?",Spanish
            "Hello, friend","Bonjour, mon ami",French
        """.trimIndent()

        val rows = CsvSentenceParser.parse(sampleCsv)
        assertEquals(2, rows.size)
        assertEquals("Where is the train station?", rows[0].nativeText)
        assertEquals("¿Dónde está la estación de tren?", rows[0].targetText)
        assertEquals("Spanish", rows[0].languageHint)
        assertEquals("Hello, friend", rows[1].nativeText)
        assertEquals("Bonjour, mon ami", rows[1].targetText)
        assertEquals("French", rows[1].languageHint)
    }
}
