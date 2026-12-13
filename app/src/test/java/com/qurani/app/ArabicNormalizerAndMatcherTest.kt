package com.qurani.app

import com.qurani.app.data.local.ArabicNormalizer
import com.qurani.app.data.local.WordMatcher
import com.qurani.app.data.model.WordToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArabicNormalizerAndMatcherTest {

    @Test
    fun normalizesArabicTashkeelAndLetters() {
        val raw = "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَـٰلَمِينَ"
        val normalized = ArabicNormalizer.normalizeForComparison(raw)
        assertTrue(normalized.contains("الحمد لله رب"))

        assertEquals("ا", ArabicNormalizer.normalizeForComparison("أ"))
        assertEquals("ا", ArabicNormalizer.normalizeForComparison("إ"))
        assertEquals("ا", ArabicNormalizer.normalizeForComparison("آ"))
        assertEquals("ه", ArabicNormalizer.normalizeForComparison("ة"))
        assertEquals("ي", ArabicNormalizer.normalizeForComparison("ى"))
    }

    @Test
    fun lookaheadAndHalfAyahJumpWork() {
        val sampleWords = listOf(
            "بسم", "الله", "الرحمن", "الرحيم",
            "الحمد", "لله", "رب", "العالمين",
            "اياك", "نعبد", "واياك", "نستعين"
        )
        val tokens = sampleWords.mapIndexed { idx, w ->
            WordToken(
                globalIndex = idx,
                surahNumber = 1,
                ayahNumber = (idx / 4) + 1,
                pageNumber = if (idx < 8) 1 else 2,
                originalText = w,
                normalizedText = w
            )
        }

        val matcher = WordMatcher(lookaheadWindow = 5)

        // Lookahead skip
        val res1 = matcher.matchStreaming("الرحمن الرحيم", tokens, currentIndex = 0)
        assertEquals(3, res1.matchedIndex)

        // Half-ayah / multi-word jump to Ayah 3 on Page 2
        val res2 = matcher.matchStreaming("اياك نعبد واياك", tokens, currentIndex = 1)
        assertEquals(10, res2.matchedIndex)
        assertEquals(2, res2.jumpedToPage)
        assertEquals(3, res2.jumpedToAyah)
    }
}
