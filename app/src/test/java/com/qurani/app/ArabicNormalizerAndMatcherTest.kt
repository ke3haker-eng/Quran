package com.qurani.app

import com.qurani.app.data.local.ArabicNormalizer
import com.qurani.app.data.local.WordMatcher
import com.qurani.app.data.model.WordToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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

    @Test
    fun lockedSurahNeverJumpsToMutashabihatAndFlagsMistake() {
        val tokens = listOf(
            WordToken(0, surahNumber = 2, ayahNumber = 1, pageNumber = 2, originalText = "الم", normalizedText = "الم"),
            WordToken(1, surahNumber = 2, ayahNumber = 2, pageNumber = 2, originalText = "ذلك", normalizedText = "ذلك"),
            WordToken(2, surahNumber = 2, ayahNumber = 2, pageNumber = 2, originalText = "الكتاب", normalizedText = "الكتاب"),
            // Mutashabihat in Surah 3 on page 50
            WordToken(3, surahNumber = 3, ayahNumber = 1, pageNumber = 50, originalText = "الله", normalizedText = "الله"),
            WordToken(4, surahNumber = 3, ayahNumber = 1, pageNumber = 50, originalText = "لا", normalizedText = "لا"),
            WordToken(5, surahNumber = 3, ayahNumber = 1, pageNumber = 50, originalText = "اله", normalizedText = "اله"),
            WordToken(6, surahNumber = 3, ayahNumber = 1, pageNumber = 50, originalText = "الا", normalizedText = "الا")
        )

        val matcher = WordMatcher(lookaheadWindow = 5)
        val res = matcher.matchStreaming(
            spokenRaw = "الله لا اله الا",
            tokens = tokens,
            currentIndex = 0,
            currentPageNumber = 2,
            lockSurahNoJump = true
        )

        // Must stay on Surah 2 (index 0) and emit mistakeAlert for "ذلك"
        assertEquals(0, res.matchedIndex)
        assertEquals(null, res.jumpedToPage)
        assertNotNull(res.mistakeAlert)
        assertEquals("ذلك", res.mistakeAlert?.expectedWord)
    }
}
