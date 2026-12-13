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

    fun applyTajweed(text: String, enabled: Boolean): AnnotatedString {
        if (!enabled) return AnnotatedString(text)
        return buildAnnotatedString {
            append(text)
            var i = 0
            while (i < text.length) {
                val ch = text[i]
                val next = if (i + 1 < text.length) text[i + 1] else '\u0000'
                val next2 = if (i + 2 < text.length) text[i + 2] else '\u0000'

                // Maddah sign or Madd letter (~)
                if (ch == MADD_SIGN || ch == KHAANJARIYAH || ch == 'آ' || next == MADD_SIGN) {
                    val end = minOf(text.length, i + 2)
                    addStyle(SpanStyle(color = MADD_COLOR), i, end)
                }
                // Ghunnah: Noon or Meem with Shaddah
                if ((ch == 'ن' || ch == 'م') && (next == SHADDAH || next2 == SHADDAH)) {
                    val end = minOf(text.length, i + 3)
                    addStyle(SpanStyle(color = GHUNNAH_COLOR), i, end)
                }
                // Qalqalah: Qalqalah letter with Sukoon
                if (ch in QALQALAH_LETTERS && next == SUKOON) {
                    val end = minOf(text.length, i + 2)
                    addStyle(SpanStyle(color = QALQALAH_COLOR), i, end)
                }
                i++
            }
        }
    }
}
