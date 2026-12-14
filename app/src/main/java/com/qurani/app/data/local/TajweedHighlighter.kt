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
     * Applies Tajweed colors strictly over complete base-letter + combining-marks clusters
     * so Arabic harakat and small Quranic signs never detach or overlap.
     */
    fun applyTajweed(text: String, enabled: Boolean): AnnotatedString {
        if (!enabled || text.isEmpty()) return AnnotatedString(text)
        return buildAnnotatedString {
            append(text)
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
                val clusterMarks = text.substring(i + 1, end)

                val color = when {
                    base == 'آ' || MADD_SIGN in clusterMarks || KHAANJARIYAH in clusterMarks -> MADD_COLOR
                    (base == 'ن' || base == 'م') && SHADDAH in clusterMarks -> GHUNNAH_COLOR
                    base in QALQALAH_LETTERS && SUKOON in clusterMarks -> QALQALAH_COLOR
                    else -> null
                }

                if (color != null) {
                    addStyle(SpanStyle(color = color), i, end)
                }
                i = end
            }
        }
    }
}
