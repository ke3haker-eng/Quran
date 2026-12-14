package com.qurani.app

import com.qurani.app.data.local.ArabicNormalizer
import com.qurani.app.data.local.UthmaniTextSanitizer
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

    @Test
    fun ignoresSingleCharNoiseAndSupportsMergedTokens() {
        val tokens = listOf(
            WordToken(0, surahNumber = 109, ayahNumber = 1, pageNumber = 603, originalText = "قُلْ", normalizedText = "قل"),
            WordToken(1, surahNumber = 109, ayahNumber = 1, pageNumber = 603, originalText = "يَـٰٓأَيُّهَا", normalizedText = "يايها"),
            WordToken(2, surahNumber = 109, ayahNumber = 1, pageNumber = 603, originalText = "ٱلْكَـٰفِرُونَ", normalizedText = "الكافرون")
        )
        val matcher = WordMatcher(lookaheadWindow = 5)

        // Single-char noise "د" should neither advance nor emit a MistakeAlert
        val noiseRes = matcher.matchStreaming("د", tokens, currentIndex = 0, currentPageNumber = 603, lockSurahNoJump = true)
        assertEquals(0, noiseRes.matchedIndex)
        assertEquals(null, noiseRes.mistakeAlert)

        // Split ASR "يا ايها" should match merged Uthmani "يايها"
        val mergeRes = matcher.matchStreaming("يا ايها", tokens, currentIndex = 0, currentPageNumber = 603, lockSurahNoJump = true)
        assertEquals(1, mergeRes.matchedIndex)
    }

    @Test
    fun strictHifzFreezesCursorOnSkipAndFlagsMistake() {
        val tokens = listOf(
            WordToken(0, surahNumber = 1, ayahNumber = 1, pageNumber = 1, originalText = "بسم", normalizedText = "بسم"),
            WordToken(1, surahNumber = 1, ayahNumber = 1, pageNumber = 1, originalText = "الله", normalizedText = "الله"),
            WordToken(2, surahNumber = 1, ayahNumber = 1, pageNumber = 1, originalText = "الرحمن", normalizedText = "الرحمن"),
            WordToken(3, surahNumber = 1, ayahNumber = 1, pageNumber = 1, originalText = "الرحيم", normalizedText = "الرحيم")
        )
        val matcher = WordMatcher(lookaheadWindow = 8)

        // Skipping "الله" directly to "الرحمن الرحيم" must freeze cursor at 0 and flag MistakeAlert
        val res = matcher.matchStreaming(
            spokenRaw = "الرحمن الرحيم",
            tokens = tokens,
            currentIndex = 0,
            currentPageNumber = 1,
            lockSurahNoJump = true,
            strictHifzMode = true
        )
        assertEquals(0, res.matchedIndex)
        assertNotNull(res.mistakeAlert)
        assertEquals("الله", res.mistakeAlert?.expectedWord)
    }

    @Test
    fun tajweedIkhfaIqlabAndBackwardHifzWork() {
        val tokens = listOf(
            WordToken(0, surahNumber = 56, ayahNumber = 19, pageNumber = 535, originalText = "لَّا", normalizedText = "لا"),
            WordToken(1, surahNumber = 56, ayahNumber = 19, pageNumber = 535, originalText = "يُصَدَّعُونَ", normalizedText = "يصدعون"),
            WordToken(2, surahNumber = 56, ayahNumber = 19, pageNumber = 535, originalText = "عَنْهَا", normalizedText = "عنها"),
            WordToken(3, surahNumber = 56, ayahNumber = 19, pageNumber = 535, originalText = "وَلَا", normalizedText = "ولا"),
            WordToken(4, surahNumber = 56, ayahNumber = 19, pageNumber = 535, originalText = "يُنزِفُونَ", normalizedText = "ينزفون")
        )
        val matcher = WordMatcher(lookaheadWindow = 8)

        // Ikhfa phonetic match: "يزفون" matches "ينزفون"
        val ikhfaRes = matcher.matchStreaming(
            spokenRaw = "يزفون",
            tokens = tokens,
            currentIndex = 3,
            currentPageNumber = 535,
            lockSurahNoJump = true,
            strictHifzMode = true
        )
        assertEquals(4, ikhfaRes.matchedIndex)

        // Backward repeat in strict Hifz: repeating "لا يصدعون" from index 4 jumps back to 1
        val backRes = matcher.matchStreaming(
            spokenRaw = "لا يصدعون",
            tokens = tokens,
            currentIndex = 4,
            currentPageNumber = 535,
            lockSurahNoJump = true,
            strictHifzMode = true,
            maxReachedHifzIndex = 4
        )
        assertEquals(1, backRes.matchedIndex)
    }

    @Test
    fun stayInAyahContextPreventsJumpingToSimilarAyahOnSamePage() {
        val tokens = listOf(
            WordToken(0, surahNumber = 2, ayahNumber = 3, pageNumber = 2, originalText = "الذين", normalizedText = "الذين"),
            WordToken(1, surahNumber = 2, ayahNumber = 3, pageNumber = 2, originalText = "يؤمنون", normalizedText = "يؤمنون"),
            WordToken(2, surahNumber = 2, ayahNumber = 3, pageNumber = 2, originalText = "بالغيب", normalizedText = "بالغيب"),
            // Earlier/later repeated phrase on the same page
            WordToken(3, surahNumber = 2, ayahNumber = 4, pageNumber = 2, originalText = "والذين", normalizedText = "والذين"),
            WordToken(4, surahNumber = 2, ayahNumber = 4, pageNumber = 2, originalText = "يؤمنون", normalizedText = "يؤمنون"),
            WordToken(5, surahNumber = 2, ayahNumber = 4, pageNumber = 2, originalText = "بما", normalizedText = "بما"),
            WordToken(6, surahNumber = 2, ayahNumber = 4, pageNumber = 2, originalText = "انزل", normalizedText = "انزل")
        )
        val matcher = WordMatcher(lookaheadWindow = 8)

        val stayPhraseRes = matcher.matchStreaming(
            spokenRaw = "بما انزل",
            tokens = tokens,
            currentIndex = 0,
            currentPageNumber = 2,
            lockSurahNoJump = true,
            strictHifzMode = false,
            stayInAyahContext = true
        )
        assertEquals(0, stayPhraseRes.matchedIndex)

        val jumpPhraseRes = matcher.matchStreaming(
            spokenRaw = "بما انزل",
            tokens = tokens,
            currentIndex = 0,
            currentPageNumber = 2,
            lockSurahNoJump = true,
            strictHifzMode = false,
            stayInAyahContext = false
        )
        assertEquals(6, jumpPhraseRes.matchedIndex)

        val staySimilarRes = matcher.matchStreaming(
            spokenRaw = "والذين يؤمنون بما",
            tokens = tokens,
            currentIndex = 1,
            currentPageNumber = 2,
            lockSurahNoJump = true,
            strictHifzMode = false,
            stayInAyahContext = true
        )
        assertEquals(1, staySimilarRes.matchedIndex)

        val jumpSimilarRes = matcher.matchStreaming(
            spokenRaw = "والذين يؤمنون بما",
            tokens = tokens,
            currentIndex = 1,
            currentPageNumber = 2,
            lockSurahNoJump = true,
            strictHifzMode = false,
            stayInAyahContext = false
        )
        assertEquals(5, jumpSimilarRes.matchedIndex)
    }

    @Test
    fun uthmaniTextSanitizerFixesIqlabAndDottedCircle() {
        // Stray small low meem on non-Iqlab tanween before Waw/Faa must be stripped
        val strayWaw = UthmaniTextSanitizer.sanitizeToken("نَعْجَةٌۭ", "وَلِىَ", fixMarks = true, isUthmanicHafsFont = true)
        assertEquals("نَعْجَةٌ", strayWaw)

        val strayFaa = UthmaniTextSanitizer.sanitizeToken("وَاحِدَةٌۭ", "فَقَالَ", fixMarks = true, isUthmanicHafsFont = true)
        assertEquals("وَاحِدَةٌ", strayFaa)

        // True Iqlab before Baa (next word or same word) must be preserved
        val trueNextBaa = UthmaniTextSanitizer.sanitizeToken("سَمِيعٌۢ", "بَصِيرٌ", fixMarks = true, isUthmanicHafsFont = true)
        assertEquals("سَمِيعٌۢ", trueNextBaa)

        val trueSameWordBaa = UthmaniTextSanitizer.sanitizeToken("أَنۢبِئْهُم", "بِأَسْمَآئِهِمْ", fixMarks = true, isUthmanicHafsFont = true)
        assertEquals("أَنۢبِئْهُم", trueSameWordBaa)

        // Dotted-circle trigger U+06DF removed for UthmanicHafs1 Ver18, preserved for AmiriQuran
        val zeroFixed = UthmaniTextSanitizer.sanitizeToken("وَدُّوا۟", "لَوْ", fixMarks = true, isUthmanicHafsFont = true)
        assertEquals("وَدُّوا", zeroFixed)
        val zeroAmiri = UthmaniTextSanitizer.sanitizeToken("وَدُّوا۟", "لَوْ", fixMarks = true, isUthmanicHafsFont = false)
        assertEquals("وَدُّوا۟", zeroAmiri)
    }
}
