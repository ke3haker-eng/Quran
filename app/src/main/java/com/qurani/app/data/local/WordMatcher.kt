package com.qurani.app.data.local

import com.qurani.app.data.model.MistakeAlert
import com.qurani.app.data.model.WordToken
import kotlin.math.max
import kotlin.math.min

data class MatchResult(
    val matchedIndex: Int,
    val jumpedToPage: Int?,
    val jumpedToAyah: Int?,
    val missedIndices: Set<Int>,
    val mistakeAlert: MistakeAlert? = null
)

/**
 * Matches streaming speech tokens against Quran WordTokens.
 * - Checks exact match first in the forward lookahead window so similar words like
 *   "الرحمن" and "الرحيم" never collide prematurely.
 * - When `lockSurahNoJump` is true (default), strictly stays inside `currentSurah`
 *   and never jumps to another Surah with Mutashabihat; instead emits a `MistakeAlert`
 *   pointing to the expected word when the reciter utters an unmatched word.
 */
class WordMatcher(
    private val lookaheadWindow: Int = 8
) {
    fun matchStreaming(
        spokenRaw: String,
        tokens: List<WordToken>,
        currentIndex: Int,
        currentPageNumber: Int = 1,
        sensitivityThreshold: Float = 0.65f,
        lockSurahNoJump: Boolean = false
    ): MatchResult {
        if (tokens.isEmpty() || spokenRaw.isBlank()) {
            return MatchResult(currentIndex, null, null, emptySet())
        }

        val spokenWords = ArabicNormalizer.tokenizeForComparison(spokenRaw)
        if (spokenWords.isEmpty()) {
            return MatchResult(currentIndex, null, null, emptySet())
        }

        val safeCurrent = currentIndex.coerceIn(0, tokens.lastIndex)
        val currentSurah = tokens[safeCurrent].surahNumber
        val recentSpoken = spokenWords.takeLast(min(3, spokenWords.size)).reversed()
        val windowEnd = min(tokens.lastIndex, safeCurrent + lookaheadWindow)

        // 1a. Exact match pass in lookahead window (respecting Surah lock if enabled)
        for (spokenWord in recentSpoken) {
            if (spokenWord.length <= 1 && recentSpoken.size > 1) continue
            for (i in safeCurrent..windowEnd) {
                val tok = tokens[i]
                if (lockSurahNoJump && tok.surahNumber != currentSurah) continue
                val target = tok.normalizedText
                if (target.isNotEmpty() && spokenWord == target) {
                    val missed = if (i > safeCurrent + 1) {
                        ((safeCurrent + 1) until i).toSet()
                    } else {
                        emptySet()
                    }
                    return MatchResult(
                        matchedIndex = i,
                        jumpedToPage = tok.pageNumber,
                        jumpedToAyah = tok.ayahNumber,
                        missedIndices = missed
                    )
                }
            }
        }

        // 1b. Fuzzy match pass in lookahead window (picking highest similarity)
        for (spokenWord in recentSpoken) {
            if (spokenWord.length <= 1 && recentSpoken.size > 1) continue
            var bestIdx = -1
            var bestSim = 0f
            for (i in safeCurrent..windowEnd) {
                val tok = tokens[i]
                if (lockSurahNoJump && tok.surahNumber != currentSurah) continue
                val target = tok.normalizedText
                if (target.isNotEmpty() && isWordMatch(spokenWord, target, sensitivityThreshold)) {
                    val sim = similarity(spokenWord, target)
                    if (sim > bestSim) {
                        bestSim = sim
                        bestIdx = i
                    }
                }
            }
            if (bestIdx != -1) {
                val missed = if (bestIdx > safeCurrent + 1) {
                    ((safeCurrent + 1) until bestIdx).toSet()
                } else {
                    emptySet()
                }
                val tok = tokens[bestIdx]
                return MatchResult(
                    matchedIndex = bestIdx,
                    jumpedToPage = tok.pageNumber,
                    jumpedToAyah = tok.ayahNumber,
                    missedIndices = missed
                )
            }
        }

        // 2. Fast 2-word phrase jump within current visible page + next page (respecting Surah lock)
        if (spokenWords.size >= 2) {
            val tail2 = spokenWords.takeLast(2)
            val pageRange = tokens.indices.filter { idx ->
                val t = tokens[idx]
                (!lockSurahNoJump || t.surahNumber == currentSurah) &&
                    (t.pageNumber == currentPageNumber || t.pageNumber == currentPageNumber + 1)
            }
            if (pageRange.isNotEmpty()) {
                val startIdx = pageRange.first()
                val endIdx = pageRange.last()
                for (idx in startIdx until endIdx) {
                    if (lockSurahNoJump && tokens[idx].surahNumber != currentSurah) continue
                    if (isWordMatch(tail2[0], tokens[idx].normalizedText, sensitivityThreshold)) {
                        val nextLimit = min(endIdx, idx + 2)
                        for (k in (idx + 1)..nextLimit) {
                            if (lockSurahNoJump && tokens[k].surahNumber != currentSurah) continue
                            if (isWordMatch(tail2[1], tokens[k].normalizedText, sensitivityThreshold)) {
                                val tok = tokens[k]
                                return MatchResult(
                                    matchedIndex = k,
                                    jumpedToPage = tok.pageNumber,
                                    jumpedToAyah = tok.ayahNumber,
                                    missedIndices = emptySet()
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Global 3-word phrase jump ONLY when Surah lock is disabled
        if (!lockSurahNoJump && spokenWords.size >= 3) {
            val tail = spokenWords.takeLast(min(4, spokenWords.size))
            var bestScore = 0
            var bestEndIndex = -1

            for (startIdx in 0..tokens.lastIndex) {
                if (!isWordMatch(tail[0], tokens[startIdx].normalizedText, sensitivityThreshold)) continue
                var hits = 1
                var tIdx = startIdx + 1
                for (sIdx in 1 until tail.size) {
                    val sWord = tail[sIdx]
                    val searchLimit = min(tokens.lastIndex, tIdx + 1)
                    for (k in tIdx..searchLimit) {
                        if (isWordMatch(sWord, tokens[k].normalizedText, sensitivityThreshold)) {
                            hits++
                            tIdx = k + 1
                            break
                        }
                    }
                }
                if (hits >= 3 && hits > bestScore) {
                    bestScore = hits
                    bestEndIndex = (tIdx - 1).coerceIn(0, tokens.lastIndex)
                }
            }

            if (bestEndIndex != -1 && bestEndIndex != safeCurrent) {
                val tok = tokens[bestEndIndex]
                return MatchResult(
                    matchedIndex = bestEndIndex,
                    jumpedToPage = tok.pageNumber,
                    jumpedToAyah = tok.ayahNumber,
                    missedIndices = emptySet()
                )
            }
        }

        // 4. Emit non-intrusive MistakeAlert when locked in Surah and reciter spoke an unmatched word
        val expectedIdx = (safeCurrent + 1).coerceAtMost(tokens.lastIndex)
        val expectedTok = tokens[expectedIdx]
        val latestSpoken = spokenWords.lastOrNull() ?: ""
        val mistake = if (lockSurahNoJump && latestSpoken.length >= 2 && expectedTok.surahNumber == currentSurah) {
            MistakeAlert(
                expectedWord = expectedTok.originalText,
                spokenWord = latestSpoken,
                surahNumber = expectedTok.surahNumber,
                ayahNumber = expectedTok.ayahNumber,
                wordGlobalIndex = expectedIdx
            )
        } else {
            null
        }

        return MatchResult(safeCurrent, null, null, emptySet(), mistakeAlert = mistake)
    }

    fun isWordMatch(spoken: String, expected: String, threshold: Float): Boolean {
        if (spoken == expected) return true
        if ((spoken == "الصلاه" && expected == "الصلوه") ||
            (spoken == "الزكاه" && expected == "الزكوه") ||
            (spoken == "الحياه" && expected == "الحيوه") ||
            (spoken == "مالك" && expected == "ملك")
        ) return true

        if (spoken.length >= 3 && expected.length >= 3) {
            if (expected.contains(spoken) || spoken.contains(expected)) {
                val ratio = min(spoken.length, expected.length).toFloat() /
                    max(spoken.length, expected.length).toFloat()
                if (ratio >= 0.68f) return true
            }
        }
        return similarity(spoken, expected) >= threshold
    }

    fun similarity(a: String, b: String): Float {
        if (a == b) return 1f
        val maxLen = max(a.length, b.length)
        if (maxLen == 0) return 1f
        val dist = levenshtein(a, b)
        return 1f - (dist.toFloat() / maxLen.toFloat())
    }

    private fun levenshtein(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
                prev = temp
            }
        }
        return dp[b.length]
    }
}
