package com.qurani.app.data.local

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString

object TajweedHighlighter {
    private val MADD_COLOR = Color(0xFFE05263)     // Rose crimson for Madd (long vowels)
    private val GHUNNAH_COLOR = Color(0xFF2ECC71)  // Emerald for Ghunnah / Shaddah on Noon/Meem
    private val QALQALAH_COLOR = Color(0xFF38BDF8) // Cyan for Qalqalah

    private val QALQALAH_LETTERS = setOf('ق', 'ط', 'ب', 'ج', 'د')
    private const val SHADDAH = '\u0651'
    private const val SUKOON = '\u0652'
    private const val KHAANJARIYAH = '\u0670'
    private const val MADD_SIGN = '\u0653'

    private fun isArabicMark(ch: Char): Boolean {
        val code = ch.code
        return code in 0x0610..0x061A ||
            code in 0x064B..0x065F ||
            code == 0x0670 ||
            code in 0x06D6..0x06ED ||
            code in 0x08D3..0x08FF
    }

    /**
     * Applies Tajweed color over the complete word cluster so OpenType contextual
     * joining and ligatures (e.g. لآ، آلْـ، مّ، نّ) never break in any Quranic font.
     */
    fun applyTajweed(text: String, enabled: Boolean): AnnotatedString {
        if (!enabled || text.isEmpty()) return AnnotatedString(text)
        var hasGhunnah = false
        var hasMadd = false
        var hasQalqalah = false

        var i = 0
        while (i < text.length) {
            val base = text[i]
            if (isArabicMark(base)) {
                i++
                continue
            }
            var end = i + 1
            while (end < text.length && isArabicMark(text[end])) {
                end++
            }
            val marks = text.substring(i + 1, end)
            if ((base == 'ن' || base == 'م') && SHADDAH in marks) {
                hasGhunnah = true
            } else if (base == 'آ' || MADD_SIGN in marks || KHAANJARIYAH in marks) {
                hasMadd = true
            } else if (base in QALQALAH_LETTERS && SUKOON in marks) {
                hasQalqalah = true
            }
            i = end
        }

        val wordColor = when {
            hasGhunnah -> GHUNNAH_COLOR
            hasMadd -> MADD_COLOR
            hasQalqalah -> QALQALAH_COLOR
            else -> null
        } ?: return AnnotatedString(text)

        return buildAnnotatedString {
            append(text)
            addStyle(SpanStyle(color = wordColor), 0, text.length)
        }
    }
}
