package com.ludet.language_dna.data

import java.util.Locale

data class FlagOption(
    val flag: String,
    val label: String,
    val shortLabel: String = label,
    val isoCode: String = "",
    val countryCode: String = "",
    val keywords: List<String> = emptyList()
)

object LanguageFlagCatalog {

    const val DEFAULT_FLAG = "🌐"

    fun countryCodeToFlagEmoji(countryCode: String): String {
        val clean = countryCode.trim().uppercase(Locale.US)
        if (clean.length != 2 || clean.any { it !in 'A'..'Z' }) return DEFAULT_FLAG
        val first = Character.toChars(0x1F1E6 + (clean[0] - 'A'))
        val second = Character.toChars(0x1F1E6 + (clean[1] - 'A'))
        return String(first) + String(second)
    }

    private fun entry(
        countryCode: String,
        label: String,
        shortLabel: String = label,
        isoCode: String = "",
        vararg keywords: String
    ): FlagOption = FlagOption(
        flag = countryCodeToFlagEmoji(countryCode),
        label = label,
        shortLabel = shortLabel,
        isoCode = isoCode,
        countryCode = countryCode.uppercase(Locale.US),
        keywords = keywords.toList()
    )

    private val curatedOptions: List<FlagOption> = listOf(
        // Widely studied languages & major regional variants
        entry("ES", "Spanish (Spain)", "Spanish", "es", "spanish", "español", "espanol", "spain", "castilian"),
        entry("MX", "Spanish (Mexico)", "Mexico", "es", "spanish", "mexican", "mexico", "español", "latam"),
        entry("AR", "Spanish (Argentina)", "Argentina", "es", "spanish", "argentina", "argentine", "rioplatense"),
        entry("CO", "Spanish (Colombia)", "Colombia", "es", "spanish", "colombia", "colombian"),
        entry("FR", "French (France)", "French", "fr", "french", "français", "francais", "france"),
        entry("CA", "French / English (Canada)", "Canada", "fr", "french", "canadian", "canada", "quebec", "english"),
        entry("DE", "German (Germany)", "German", "de", "german", "deutsch", "germany"),
        entry("AT", "German (Austria)", "Austria", "de", "german", "austria", "austrian", "deutsch"),
        entry("CH", "Swiss (German / French / Italian)", "Switzerland", "de", "swiss", "switzerland", "german", "french", "italian"),
        entry("IT", "Italian (Italy)", "Italian", "it", "italian", "italiano", "italy"),
        entry("PT", "Portuguese (Portugal)", "Portuguese", "pt", "portuguese", "português", "portugues", "portugal"),
        entry("BR", "Portuguese (Brazil)", "Brazil", "pt", "portuguese", "brazil", "brazilian", "português", "brasileiro"),
        entry("JP", "Japanese (Japan)", "Japanese", "ja", "japanese", "japan", "nihongo", "jp", "ja"),
        entry("KR", "Korean (South Korea)", "Korean", "ko", "korean", "korea", "south korea", "hangul", "kr", "ko"),
        entry("CN", "Chinese / Mandarin (China)", "Chinese", "zh", "chinese", "mandarin", "china", "simplified", "putonghua", "zh", "cn"),
        entry("TW", "Chinese (Taiwan)", "Taiwan", "zh", "chinese", "mandarin", "taiwan", "taiwanese", "traditional", "tw"),
        entry("HK", "Cantonese (Hong Kong)", "Hong Kong", "yue", "cantonese", "chinese", "hong kong", "hk"),
        entry("GB", "English (United Kingdom)", "UK", "en", "english", "british", "uk", "united kingdom", "britain", "england"),
        entry("US", "English (United States)", "USA", "en", "english", "american", "us", "usa", "united states"),
        entry("AU", "English (Australia)", "Australia", "en", "english", "australia", "australian"),
        entry("IE", "Irish / English (Ireland)", "Ireland", "ga", "irish", "gaelic", "ireland", "english", "gaeilge"),
        entry("SA", "Arabic (Saudi Arabia)", "Arabic", "ar", "arabic", "saudi", "saudi arabia", "msa"),
        entry("EG", "Arabic (Egypt)", "Egypt", "ar", "arabic", "egypt", "egyptian"),
        entry("MA", "Arabic (Morocco)", "Morocco", "ar", "arabic", "morocco", "moroccan", "darija"),
        entry("AE", "Arabic (UAE)", "UAE", "ar", "arabic", "uae", "emirates", "dubai", "gulf"),
        entry("RU", "Russian (Russia)", "Russian", "ru", "russian", "russia", "russkiy"),
        entry("IN", "Hindi (India)", "Hindi", "hi", "hindi", "india", "indian", "sanskrit", "tamil", "telugu", "punjabi", "gujarati", "marathi", "bengali"),
        entry("NL", "Dutch (Netherlands)", "Dutch", "nl", "dutch", "netherlands", "holland", "nederlands"),
        entry("BE", "Dutch / French (Belgium)", "Belgium", "nl", "belgium", "belgian", "flemish", "dutch", "french"),
        entry("SE", "Swedish (Sweden)", "Swedish", "sv", "swedish", "sweden", "svenska"),
        entry("NO", "Norwegian (Norway)", "Norwegian", "no", "norwegian", "norway", "norsk", "bokmal", "nynorsk", "nb"),
        entry("DK", "Danish (Denmark)", "Danish", "da", "danish", "denmark", "dansk"),
        entry("FI", "Finnish (Finland)", "Finnish", "fi", "finnish", "finland", "suomi"),
        entry("IS", "Icelandic (Iceland)", "Icelandic", "is", "icelandic", "iceland", "islenska"),
        entry("PL", "Polish (Poland)", "Polish", "pl", "polish", "poland", "polski"),
        entry("CZ", "Czech (Czechia)", "Czech", "cs", "czech", "czechia", "czech republic", "cesky"),
        entry("SK", "Slovak (Slovakia)", "Slovak", "sk", "slovak", "slovakia"),
        entry("HU", "Hungarian (Hungary)", "Hungarian", "hu", "hungarian", "hungary", "magyar"),
        entry("RO", "Romanian (Romania)", "Romanian", "ro", "romanian", "romania"),
        entry("GR", "Greek (Greece)", "Greek", "el", "greek", "greece", "hellenic", "ellinika"),
        entry("TR", "Turkish (Turkey)", "Turkish", "tr", "turkish", "turkey", "turkiye", "turkce"),
        entry("UA", "Ukrainian (Ukraine)", "Ukrainian", "uk", "ukrainian", "ukraine"),
        entry("IL", "Hebrew (Israel)", "Hebrew", "he", "hebrew", "israel", "ivrit", "iw"),
        entry("VN", "Vietnamese (Vietnam)", "Vietnamese", "vi", "vietnamese", "vietnam", "tieng viet"),
        entry("TH", "Thai (Thailand)", "Thai", "th", "thai", "thailand"),
        entry("ID", "Indonesian (Indonesia)", "Indonesian", "id", "indonesian", "indonesia", "bahasa"),
        entry("MY", "Malay (Malaysia)", "Malay", "ms", "malay", "malaysia", "bahasa melayu"),
        entry("PH", "Tagalog / Filipino (Philippines)", "Filipino", "tl", "tagalog", "filipino", "philippines", "pinoy"),
        entry("KE", "Swahili (Kenya)", "Swahili", "sw", "swahili", "kiswahili", "kenya"),
        entry("TZ", "Swahili (Tanzania)", "Tanzania", "sw", "swahili", "kiswahili", "tanzania"),
        entry("IR", "Persian / Farsi (Iran)", "Persian", "fa", "persian", "farsi", "iran", "iranian"),
        entry("PK", "Urdu (Pakistan)", "Urdu", "ur", "urdu", "pakistan", "punjabi"),
        entry("BD", "Bengali (Bangladesh)", "Bengali", "bn", "bengali", "bangla", "bangladesh"),
        entry("HR", "Croatian (Croatia)", "Croatian", "hr", "croatian", "croatia", "hrvatski"),
        entry("RS", "Serbian (Serbia)", "Serbian", "sr", "serbian", "serbia"),
        entry("BG", "Bulgarian (Bulgaria)", "Bulgarian", "bg", "bulgarian", "bulgaria"),
        entry("SI", "Slovenian (Slovenia)", "Slovenian", "sl", "slovenian", "slovene", "slovenia"),
        entry("LT", "Lithuanian (Lithuania)", "Lithuanian", "lt", "lithuanian", "lithuania"),
        entry("LV", "Latvian (Latvia)", "Latvian", "lv", "latvian", "latvia"),
        entry("EE", "Estonian (Estonia)", "Estonian", "et", "estonian", "estonia"),
        entry("AL", "Albanian (Albania)", "Albanian", "sq", "albanian", "albania", "shqip"),
        entry("GE", "Georgian (Georgia)", "Georgian", "ka", "georgian", "georgia"),
        entry("AM", "Armenian (Armenia)", "Armenian", "hy", "armenian", "armenia"),
        entry("AZ", "Azerbaijani (Azerbaijan)", "Azerbaijani", "az", "azerbaijani", "azerbaijan", "azeri"),
        entry("KZ", "Kazakh (Kazakhstan)", "Kazakh", "kk", "kazakh", "kazakhstan"),
        entry("MN", "Mongolian (Mongolia)", "Mongolian", "mn", "mongolian", "mongolia"),
        entry("NP", "Nepali (Nepal)", "Nepali", "ne", "nepali", "nepal"),
        entry("LK", "Sinhala (Sri Lanka)", "Sri Lanka", "si", "sinhala", "sinhalese", "sri lanka", "tamil"),
        entry("MM", "Burmese (Myanmar)", "Myanmar", "my", "burmese", "myanmar"),
        entry("KH", "Khmer (Cambodia)", "Cambodia", "km", "khmer", "cambodian", "cambodia"),
        entry("LA", "Lao (Laos)", "Laos", "lo", "lao", "laotian", "laos"),
        entry("ET", "Amharic (Ethiopia)", "Ethiopia", "am", "amharic", "ethiopia", "ethiopian"),
        entry("SO", "Somali (Somalia)", "Somalia", "so", "somali", "somalia"),
        entry("ZA", "Afrikaans / Zulu (South Africa)", "South Africa", "af", "afrikaans", "zulu", "xhosa", "south africa"),
        entry("NG", "Yoruba / Igbo / Hausa (Nigeria)", "Nigeria", "yo", "yoruba", "igbo", "hausa", "nigeria"),
        entry("AD", "Catalan (Andorra)", "Catalan", "ca", "catalan", "catala", "andorra", "catalonia"),
        entry("VA", "Latin (Vatican City)", "Latin", "la", "latin", "vatican"),
        FlagOption(
            flag = "🏴󠁧󠁢󠁷󠁬󠁳󠁿",
            label = "Welsh (Wales)",
            shortLabel = "Wales",
            isoCode = "cy",
            countryCode = "GB-WLS",
            keywords = listOf("welsh", "wales", "cymraeg", "cy")
        ),
        FlagOption(
            flag = "🏴󠁧󠁢󠁳󠁣󠁴󠁿",
            label = "Scottish Gaelic (Scotland)",
            shortLabel = "Scotland",
            isoCode = "gd",
            countryCode = "GB-SCT",
            keywords = listOf("scottish", "scots", "scotland", "gaelic", "gd")
        ),
        FlagOption(
            flag = DEFAULT_FLAG,
            label = "Global / Constructed (Esperanto, etc.)",
            shortLabel = "Global",
            isoCode = "eo",
            countryCode = "",
            keywords = listOf("global", "world", "globe", "esperanto", "default", "international")
        )
    )

    val quickDefaults: List<FlagOption> = listOf(
        "IT", "JP", "PT", "BR", "KR", "CN", "ES", "MX", "FR", "DE", "SA", "NL", "RU", "IN", "SE", "GR"
    ).mapNotNull { code -> curatedOptions.firstOrNull { it.countryCode == code } }

    val allOptions: List<FlagOption> by lazy {
        val curatedFlags = curatedOptions.map { it.flag }.toHashSet()
        val isoCountryOptions = Locale.getISOCountries()
            .asSequence()
            .map { code -> code.uppercase(Locale.US) }
            .filter { it.length == 2 && it.all { ch -> ch in 'A'..'Z' } }
            .map { code ->
                val flag = countryCodeToFlagEmoji(code)
                val displayName = Locale.Builder().setRegion(code).build()
                    .getDisplayCountry(Locale.ENGLISH)
                    .ifBlank { code }
                FlagOption(
                    flag = flag,
                    label = displayName,
                    shortLabel = displayName,
                    isoCode = "",
                    countryCode = code,
                    keywords = listOf(displayName.lowercase(Locale.US), code.lowercase(Locale.US))
                )
            }
            .filter { it.flag !in curatedFlags }
            .sortedBy { it.label }
            .toList()

        curatedOptions + isoCountryOptions
    }

    /**
     * Returns true when the input contains ASCII letters, indicating the user is typing a lookup
     * query (e.g. "italy", "jp", "brazil") rather than an emoji.
     */
    fun isTextLookupQuery(input: String): Boolean {
        val cleaned = input.replace(DEFAULT_FLAG, "").trim()
        return cleaned.isNotEmpty() && cleaned.any { it in 'a'..'z' || it in 'A'..'Z' }
    }

    fun search(query: String, limit: Int = 25): List<FlagOption> {
        val normalized = query.replace(DEFAULT_FLAG, "").trim().lowercase(Locale.US)
        if (normalized.isEmpty()) {
            return allOptions.take(limit)
        }

        val tokens = normalized.split(Regex("[\\s,()/-]+")).filter { it.isNotEmpty() }

        return allOptions
            .asSequence()
            .mapNotNull { option ->
                val score = matchScore(option, normalized, tokens)
                if (score > 0) option to score else null
            }
            .sortedByDescending { it.second }
            .map { it.first }
            .distinctBy { it.flag }
            .take(limit)
            .toList()
    }

    fun suggestFlags(
        languageName: String,
        isoCode: String,
        flagInput: String = "",
        limit: Int = 12
    ): List<FlagOption> {
        if (isTextLookupQuery(flagInput)) {
            return search(flagInput, limit)
        }

        val cleanName = languageName.trim()
        val cleanCode = isoCode.trim()

        if (cleanName.isEmpty() && cleanCode.isEmpty()) {
            return quickDefaults.take(limit)
        }

        val combined = LinkedHashMap<String, FlagOption>()
        if (cleanName.isNotEmpty()) {
            for (opt in search(cleanName, limit)) {
                combined.putIfAbsent(opt.flag, opt)
            }
        }
        if (cleanCode.isNotEmpty()) {
            for (opt in search(cleanCode, limit)) {
                combined.putIfAbsent(opt.flag, opt)
            }
        }
        return combined.values.take(limit)
    }

    /**
     * Automatically resolves a flag emoji as the user types a language name or ISO code.
     * Requires at least 2 characters so single-letter typing doesn't jump to unrelated flags.
     */
    fun autoResolveFlag(languageName: String, isoCode: String): String? {
        val cleanCode = isoCode.trim().lowercase(Locale.US)
        val cleanName = languageName.trim().lowercase(Locale.US)

        if (cleanName.length >= 2) {
            val nameMatches = search(cleanName, limit = 1)
            if (nameMatches.isNotEmpty()) {
                return nameMatches.first().flag
            }
        }

        if (cleanCode.length >= 2) {
            val exactCodeMatch = allOptions.firstOrNull {
                it.isoCode.equals(cleanCode, ignoreCase = true) ||
                    it.countryCode.equals(cleanCode, ignoreCase = true)
            }
            if (exactCodeMatch != null) return exactCodeMatch.flag

            val codeMatches = search(cleanCode, limit = 1)
            if (codeMatches.isNotEmpty()) {
                return codeMatches.first().flag
            }
        }

        return null
    }

    /**
     * Resolves the final flag to store when adding a language.
     * If the user typed a search word like "japan" directly into the flag field, converts it to 🇯🇵.
     */
    fun resolveFinalFlag(flagInput: String, languageName: String, isoCode: String): String {
        val trimmed = flagInput.trim()
        if (trimmed.isEmpty()) {
            return autoResolveFlag(languageName, isoCode) ?: DEFAULT_FLAG
        }
        if (isTextLookupQuery(trimmed)) {
            return search(trimmed, limit = 1).firstOrNull()?.flag
                ?: autoResolveFlag(languageName, isoCode)
                ?: DEFAULT_FLAG
        }
        return trimmed
    }

    /**
     * Resolves a BCP-47 locale tag (e.g. "en-US", "es-ES", "fr-FR") from a configured language name
     * for Android SpeechRecognizer. Prefers the device's default region when the language matches.
     */
    fun resolveLocaleTag(languageName: String, deviceDefault: Locale = Locale.getDefault()): String {
        val trimmed = languageName.trim()
        if (trimmed.isEmpty()) return deviceDefault.toLanguageTag()

        val match = search(trimmed, limit = 1).firstOrNull()
        val iso = match?.isoCode?.lowercase(Locale.US)?.takeIf { it.isNotBlank() }
            ?: return deviceDefault.toLanguageTag()

        if (deviceDefault.language.equals(iso, ignoreCase = true) && deviceDefault.country.isNotBlank()) {
            return deviceDefault.toLanguageTag()
        }

        val region = match.countryCode.uppercase(Locale.US)
            .takeIf { it.length == 2 && it.all { ch -> ch in 'A'..'Z' } }

        return if (region != null) "$iso-$region" else iso
    }

    private fun matchScore(option: FlagOption, query: String, tokens: List<String>): Int {
        val labelLower = option.label.lowercase(Locale.US)
        val shortLower = option.shortLabel.lowercase(Locale.US)
        val isoLower = option.isoCode.lowercase(Locale.US)
        val countryLower = option.countryCode.lowercase(Locale.US)
        val keywordsLower = option.keywords.map { it.lowercase(Locale.US) }

        if (option.flag == query) return 1000

        var best = 0

        if (query == isoLower && isoLower.isNotEmpty()) best = maxOf(best, 950)
        if (query == countryLower && countryLower.isNotEmpty()) best = maxOf(best, 940)
        if (query == shortLower || query == labelLower) best = maxOf(best, 930)
        if (labelLower.startsWith("$query ") ||
            labelLower.startsWith("$query/") ||
            labelLower.startsWith("$query(")
        ) {
            best = maxOf(best, 925)
        }
        if (keywordsLower.firstOrNull() == query) best = maxOf(best, 915)
        if (keywordsLower.any { it == query }) best = maxOf(best, 880)

        if (shortLower.startsWith(query) || labelLower.startsWith(query)) best = maxOf(best, 800)
        if (keywordsLower.any { it.startsWith(query) }) best = maxOf(best, 760)
        if (isoLower.isNotEmpty() && isoLower.startsWith(query)) best = maxOf(best, 720)
        if (countryLower.isNotEmpty() && countryLower.startsWith(query)) best = maxOf(best, 700)

        if (best == 0 && query.length >= 2) {
            if (labelLower.contains(query)) best = maxOf(best, 520)
            if (keywordsLower.any { it.contains(query) }) best = maxOf(best, 500)
        }

        // Multi-word queries like "brazilian portuguese" or "spanish mexico"
        if (tokens.size > 1) {
            val searchableText = buildString {
                append(labelLower).append(' ')
                append(shortLower).append(' ')
                append(isoLower).append(' ')
                append(countryLower).append(' ')
                keywordsLower.forEach { append(it).append(' ') }
            }
            val matchedTokens = tokens.count { token -> searchableText.contains(token) }
            if (matchedTokens == tokens.size) {
                best = maxOf(best, 880)
            } else if (matchedTokens > 0 && best == 0) {
                best = maxOf(best, 400 + matchedTokens * 50)
            }
        }

        // Small boost for curated language entries over raw ISO fallback countries on ties
        if (best > 0 && option.isoCode.isNotEmpty()) {
            best += 15
        }

        return best
    }
}
