package com.qurani.app.data.local

/**
 * Sanitizes Uthmani Quran tokens for accurate Tajweed marks and clean OpenType rendering:
 * 1. Ensures Iqlab small Meem (\u06E2 / \u06ED) only appears when Noon Sakinah or Tanween is
 *    actually followed by Baa ('ب'), removing stray marks from non-Iqlab words (e.g. نعجةٌ ولي).
 * 2. Removes unsupported \u06DF (Small High Rounded Zero) when using UthmanicHafs1 Ver18.ttf,
 *    preventing Android HarfBuzz from rendering a dotted circle (◌) after words like ودّوا / كفروا.
 */
object UthmaniTextSanitizer {
    private const val SMALL_HIGH_ROUNDED_ZERO = '\u06DF'
    private const val SMALL_HIGH_MEEM = '\u06E2'
    private const val SMALL_LOW_MEEM = '\u06ED'

    private val ARABIC_MARKS = setOf(
        '\u064B', '\u064C', '\u064D', '\u064E', '\u064F', '\u0650', '\u0651', '\u0652',
        '\u0653', '\u0654', '\u0655', '\u0670', '\u06D6', '\u06D7', '\u06D8', '\u06D9',
        '\u06DA', '\u06DB', '\u06DC', '\u06DF', '\u06E0', '\u06E1', '\u06E2', '\u06E3',
        '\u06E4', '\u06E5', '\u06E6', '\u06E7', '\u06E8', '\u06EA', '\u06EB', '\u06EC',
        '\u06ED'
    )

    private fun isMark(ch: Char): Boolean {
        val code = ch.code
        return ch in ARABIC_MARKS ||
            code in 0x0610..0x061A ||
            code in 0x064B..0x065F ||
            code in 0x06D6..0x06ED ||
            code in 0x08D3..0x08FF
    }

    private fun firstBaseLetter(word: String?): Char? {
        if (word.isNullOrEmpty()) return null
        for (ch in word) {
            if (!isMark(ch) && ch != '\u0640' && !ch.isWhitespace()) {
                return ch
            }
        }
        return null
    }

    private fun nextBaseLetterAfter(word: String, index: Int): Char? {
        for (i in (index + 1) until word.length) {
            val ch = word[i]
            if (!isMark(ch) && ch != '\u0640' && !ch.isWhitespace()) {
                return ch
            }
        }
        return null
    }

    fun sanitizeToken(
        tokenText: String,
        nextTokenText: String?,
        fixMarks: Boolean,
        isUthmanicHafsFont: Boolean
    ): String {
        if (!fixMarks || tokenText.isEmpty()) return tokenText

        val nextWordFirstBase = firstBaseLetter(nextTokenText)
        val sb = StringBuilder(tokenText.length)

        for (i in tokenText.indices) {
            val ch = tokenText[i]
            if (ch == SMALL_HIGH_ROUNDED_ZERO && isUthmanicHafsFont) {
                // UthmanicHafs1 Ver18.ttf lacks a GPOS anchor for U+06DF on Alif, causing a dotted circle (◌).
                continue
            }
            if (ch == SMALL_HIGH_MEEM || ch == SMALL_LOW_MEEM) {
                val nextBaseInWord = nextBaseLetterAfter(tokenText, i)
                val effectiveNextBase = nextBaseInWord ?: nextWordFirstBase
                if (effectiveNextBase != 'ب') {
                    // Not an Iqlab position (next letter is not Baa) -> strip stray Meem mark.
                    continue
                }
            }
            sb.append(ch)
        }
        return sb.toString()
    }

    fun sanitizeAyahText(
        ayahText: String,
        fixMarks: Boolean = true,
        stripRoundedZero: Boolean = true
    ): String {
        if (!fixMarks || ayahText.isEmpty()) return ayahText
        val parts = ayahText.split(' ')
        return parts.mapIndexed { idx, tok ->
            sanitizeToken(
                tokenText = tok,
                nextTokenText = parts.getOrNull(idx + 1),
                fixMarks = true,
                isUthmanicHafsFont = stripRoundedZero
            )
        }.joinToString(" ")
    }
}
