package com.example.util

/**
 * Normalizes Arabic and English phone model names, brands, and group codes
 * so instant search ignores case, redundant spaces, punctuation, Arabic diacritics,
 * and common Arabic letter variations (أ/إ/آ -> ا, ى -> ي, ة -> ه).
 */
object SearchNormalizer {

    private val DIACRITICS_REGEX = Regex("[\\u064B-\\u065F\\u0670\\u0640]")
    private val NON_ALPHANUMERIC_AR_EN = Regex("[^a-z0-9+\\u0621-\\u064A]")
    private val MULTI_SPACE_REGEX = Regex("\\s+")

    fun normalizeArabicAndDigits(input: String): String {
        if (input.isBlank()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ى' -> sb.append('ي')
                'ة' -> sb.append('ه')
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ي')
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                else -> sb.append(ch.lowercaseChar())
            }
        }
        return DIACRITICS_REGEX.replace(sb.toString(), "")
    }

    fun normalizeSpaced(input: String): String {
        return MULTI_SPACE_REGEX
            .replace(normalizeArabicAndDigits(input).trim(), " ")
            .trim()
    }

    fun normalizeCompact(input: String): String {
        val normalized = normalizeArabicAndDigits(input)
        return NON_ALPHANUMERIC_AR_EN.replace(normalized, "")
    }

    fun tokenizeQuery(query: String): List<String> {
        val spaced = normalizeSpaced(query)
        if (spaced.isEmpty()) return emptyList()
        return spaced.split(' ')
            .map { normalizeCompact(it) }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    fun buildIdentityKey(brand: String, modelName: String): String {
        return "${normalizeCompact(brand)}::${normalizeCompact(modelName)}"
    }

    fun buildSearchBlob(
        brand: String,
        modelName: String,
        aliases: String
    ): String {
        val parts = listOf(
            normalizeCompact(brand),
            normalizeCompact(modelName),
            normalizeCompact("$brand$modelName"),
            normalizeCompact(aliases),
            normalizeSpaced(brand),
            normalizeSpaced(modelName),
            normalizeSpaced(aliases)
        ).filter { it.isNotEmpty() }
        return parts.joinToString(" ")
    }
}
