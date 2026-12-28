package com.ludet.language_dna.data

import com.ludet.language_dna.model.UntranslatedSentence

object CsvSentenceExporter {

    /**
     * Exports untranslated native sentences to an RFC 4180 CSV format compatible with
     * [CsvSentenceParser] once the user fills in the `target` translation column.
     */
    fun exportUntranslated(
        sentences: List<UntranslatedSentence>,
        defaultTargetLanguageName: String = ""
    ): String {
        val sb = StringBuilder()
        sb.append("native,target,language\n")
        for (sentence in sentences) {
            val languageColumn = sentence.targetLanguageName
                .ifBlank { defaultTargetLanguageName }
                .trim()
            sb.append(escapeCsvField(sentence.nativeText.trim()))
            sb.append(',')
            sb.append(escapeCsvField(""))
            sb.append(',')
            sb.append(escapeCsvField(languageColumn))
            sb.append('\n')
        }
        return sb.toString()
    }

    fun escapeCsvField(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun suggestedFileName(targetLanguageName: String): String {
        val slug = targetLanguageName
            .trim()
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        return if (slug.isNotEmpty()) {
            "untranslated_sentences_${slug}.csv"
        } else {
            "untranslated_sentences.csv"
        }
    }
}
