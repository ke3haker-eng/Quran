package com.qurani.app.data.local

import com.qurani.app.data.model.WordToken
import kotlin.math.max
import kotlin.math.min

data class MatchResult(
    val matchedIndex: Int,
    val jumpedToPage: Int?,
    val jumpedToAyah: Int?,
    val missedIndices: Set<Int>
)

/**
 * Matches streaming partial/final Vosk speech tokens against a list of WordTokens.
 * Supports:
 * 1. Lookahead window (3-5 words) for smooth forward progress across pauses/skips.
 * 2. Smart half-ayah / multi-word phrase jump: if the reciter starts reciting a different
 *    ayah (or reaches ~half an ayah on the page/surah), smoothly jumps to that exact spot.
 */
class WordMatcher(
    private val lookaheadWindow: Int = 5
) {
    fun matchStreaming(
        spokenRaw: String,
        tokens: List<WordToken>,
        currentIndex: Int,
        sensitivityThreshold: Float = 0.72f
    ): MatchResult {
        if (tokens.isEmpty() || spokenRaw.isBlank()) {
            return MatchResult(currentIndex, null, null, emptySet())
        }

        val spokenWords = ArabicNormalizer.tokenizeForComparison(spokenRaw)
        if (spokenWords.isEmpty()) {
            return MatchResult(currentIndex, null, null, emptySet())
        }

        val safeCurrent = currentIndex.coerceIn(0, tokens.lastIndex)
        val lastSpoken = spokenWords.last()

        // 1. Check lookahead window (0..lookaheadWindow) from current position
        val windowEnd = min(tokens.lastIndex, safeCurrent + lookaheadWindow)
        for (i in safeCurrent..windowEnd) {
            val target = tokens[i].normalizedText
            if (target.isNotEmpty() && isWordMatch(lastSpoken, target, sensitivityThreshold)) {
                val missed = if (i > safeCurrent + 1) {
                    ((safeCurrent + 1) until i).toSet()
                } else {
                    emptySet()
                }
                val tok = tokens[i]
                return MatchResult(
                    matchedIndex = i,
                    jumpedToPage = tok.pageNumber,
                    jumpedToAyah = tok.ayahNumber,
                    missedIndices = missed
                )
            }
        }

        // 2. Smart Phrase / Half-Ayah Jump:
        // Look at the last 3-4 spoken words and search across all tokens for a strong sequence match
        if (spokenWords.size >= 3) {
            val tail = spokenWords.takeLast(min(4, spokenWords.size))
            var bestScore = 0
            var bestEndIndex = -1

            for (startIdx in 0..tokens.lastIndex) {
                var hits = 0
                var tIdx = startIdx
                for (sWord in tail) {
                    // allow 1 word gap inside the phrase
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

        return MatchResult(safeCurrent, null, null, emptySet())
    }

    fun isWordMatch(spoken: String, expected: String, threshold: Float): Boolean {
        if (spoken == expected) return true
        if (spoken.length >= 3 && expected.length >= 3) {
            if (expected.contains(spoken) || spoken.contains(expected)) {
                val ratio = min(spoken.length, expected.length).toFloat() /
                    max(spoken.length, expected.length).toFloat()
                if (ratio >= 0.72f) return true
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
