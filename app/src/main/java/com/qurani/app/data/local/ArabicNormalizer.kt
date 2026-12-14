package com.qurani.app.data.local

object ArabicNormalizer {

    // Harakat, Tashkeel, small Alef, Quranic annotation marks, Tatweel
    private val DIACRITICS_REGEX = Regex(
        "[\u0610-\u061A\u0640\u064B-\u065F\u0670\u06D6-\u06ED\u08D3-\u08FF]"
    )

    // Punctuation & non-letter symbols (keeping Arabic/English letters and digits)
    private val NON_WORD_REGEX = Regex("[^\\p{L}\\p{Nd}\\s]")

    // Arabic Eastern/Indic digits + Ayah ornament characters + Hizb/Sajda marks
    private val ARABIC_DIGITS_REGEX = Regex("[\u0660-\u0669\u06F0-\u06F9\u06DD\u06DE\u06E9\uFD3E\uFD3F]")

    private val MULTI_SPACE_REGEX = Regex("\\s+")

    /**
     * Normalizes Arabic (and English) text ONLY for voice comparison.
     * Displayed Uthmani text remains untouched with full Tashkeel.
     */
    fun normalizeForComparison(input: String): String {
        if (input.isBlank()) return ""
        val noDiacritics = DIACRITICS_REGEX.replace(input, "")
        val noDigits = ARABIC_DIGITS_REGEX.replace(noDiacritics, "")
        val sb = StringBuilder(noDigits.length)
        for (ch in noDigits) {
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ', 'ٲ', 'ٳ', 'ٵ' -> sb.append('ا')
                'ة', 'ۀ' -> sb.append('ه')
                'ى', 'ی' -> sb.append('ي')
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ي')
                'ک' -> sb.append('ك')
                'ء', '۬' -> { /* drop standalone hamza/tasheel so قرءان matches قران */ }
                else -> sb.append(ch.lowercaseChar())
            }
        }
        return NON_WORD_REGEX.replace(sb.toString(), " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
    }

    fun tokenizeForComparison(input: String): List<String> {
        val norm = normalizeForComparison(input)
        if (norm.isEmpty()) return emptyList()
        return norm.split(" ").filter { it.isNotBlank() }
    }

    fun toArabicIndicDigits(number: Int): String {
        val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        return number.toString().map { ch ->
            if (ch in '0'..'9') digits[ch - '0'] else ch
        }.joinToString("")
    }
}
