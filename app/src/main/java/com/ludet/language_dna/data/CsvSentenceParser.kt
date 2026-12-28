package com.ludet.language_dna.data

data class ParsedCsvRow(
    val nativeText: String,
    val targetText: String,
    val languageHint: String? = null
)

object CsvSentenceParser {

    fun parse(csvContent: String): List<ParsedCsvRow> {
        val lines = csvContent
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        if (lines.isEmpty()) return emptyList()

        val rows = mutableListOf<ParsedCsvRow>()
        lines.forEachIndexed { index, line ->
            val columns = splitCsvLine(line)
            if (columns.size >= 2) {
                val first = columns[0].trim()
                val second = columns[1].trim()
                val third = columns.getOrNull(2)?.trim()?.takeIf { it.isNotEmpty() }

                // Skip typical header row on line 0
                if (index == 0 && isHeaderRow(first, second)) {
                    return@forEachIndexed
                }

                if (first.isNotEmpty() && second.isNotEmpty()) {
                    rows.add(
                        ParsedCsvRow(
                            nativeText = first,
                            targetText = second,
                            languageHint = third
                        )
                    )
                }
            }
        }
        return rows
    }

    private fun isHeaderRow(col1: String, col2: String): Boolean {
        val c1 = col1.lowercase()
        val c2 = col2.lowercase()
        val headerKeywords = setOf(
            "native", "source", "english", "native_language", "native sentence",
            "target", "desired", "translation", "desired_language", "target sentence"
        )
        return c1 in headerKeywords && c2 in headerKeywords
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                (ch == ',' || ch == ';') && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString())
        return result
    }
}
