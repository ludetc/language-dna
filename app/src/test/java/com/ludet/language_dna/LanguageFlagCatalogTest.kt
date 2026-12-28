package com.ludet.language_dna

import com.ludet.language_dna.data.LanguageFlagCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageFlagCatalogTest {

    @Test
    fun countryCodeToFlagEmoji_convertsIsoCodes() {
        assertEquals("🇮🇹", LanguageFlagCatalog.countryCodeToFlagEmoji("it"))
        assertEquals("🇯🇵", LanguageFlagCatalog.countryCodeToFlagEmoji("JP"))
        assertEquals("🇧🇷", LanguageFlagCatalog.countryCodeToFlagEmoji("br"))
        assertEquals(LanguageFlagCatalog.DEFAULT_FLAG, LanguageFlagCatalog.countryCodeToFlagEmoji("invalid"))
    }

    @Test
    fun autoResolveFlag_matchesPartialLanguageNamesAndIsoCodes() {
        assertEquals("🇮🇹", LanguageFlagCatalog.autoResolveFlag("Ita", ""))
        assertEquals("🇯🇵", LanguageFlagCatalog.autoResolveFlag("Jap", ""))
        assertEquals("🇪🇸", LanguageFlagCatalog.autoResolveFlag("Span", ""))
        assertEquals("🇬🇧", LanguageFlagCatalog.autoResolveFlag("English", ""))
        assertEquals("🇵🇹", LanguageFlagCatalog.autoResolveFlag("Port", ""))
        assertEquals("🇨🇳", LanguageFlagCatalog.autoResolveFlag("Mandarin", ""))
        assertEquals("🇯🇵", LanguageFlagCatalog.autoResolveFlag("", "ja"))
        assertEquals("🇰🇷", LanguageFlagCatalog.autoResolveFlag("", "ko"))
        assertNull(LanguageFlagCatalog.autoResolveFlag("j", ""))
    }

    @Test
    fun suggestFlags_returnsRegionalVariantsAndSupportsFlagFieldSearch() {
        val spanishMatches = LanguageFlagCatalog.suggestFlags("Spanish", "")
        assertTrue(spanishMatches.isNotEmpty())
        assertEquals("🇪🇸", spanishMatches.first().flag)
        assertTrue(spanishMatches.any { it.flag == "🇲🇽" })
        assertTrue(spanishMatches.any { it.flag == "🇦🇷" })

        val directFlagQuery = LanguageFlagCatalog.suggestFlags("Spanish", "es", flagInput = "mex")
        assertEquals("🇲🇽", directFlagQuery.first().flag)
    }

    @Test
    fun search_includesAllIsoCountriesAsFallback() {
        val jamaica = LanguageFlagCatalog.search("Jamaica")
        assertTrue(jamaica.any { it.flag == "🇯🇲" })

        val peru = LanguageFlagCatalog.search("Peru")
        assertTrue(peru.any { it.flag == "🇵🇪" })
    }

    @Test
    fun resolveFinalFlag_convertsTypedSearchTermsAndPreservesCustomEmojis() {
        assertEquals("🇧🇷", LanguageFlagCatalog.resolveFinalFlag("brazil", "Portuguese", "pt"))
        assertEquals("🇯🇵", LanguageFlagCatalog.resolveFinalFlag("", "Japanese", "ja"))
        assertEquals("🏴‍☠️", LanguageFlagCatalog.resolveFinalFlag("🏴‍☠️", "Pirate", "pi"))
    }
}
