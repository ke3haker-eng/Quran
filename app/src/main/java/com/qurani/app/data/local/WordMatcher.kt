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
 * - Handles common ASR word splits/merges (e.g., "يا ايها" <-> "يايها").
 * - Ignores 1-character noise hallucinations unless matching single-letter Muqatta'at.
 * - Uses an O(1) bigram index when Surah Lock is off so cross-surah jumps are instant and accurate.
 */
class WordMatcher(
    private val lookaheadWindow: Int = 8
) {
    private var indexedTokenCount: Int = -1
    private var bigramIndex: HashMap<String, MutableList<Int>> = HashMap()
    private var pendingCrossSurahTarget: Int = -1
    private var pendingCrossSurahHits: Int = 0

    private fun ensureBigramIndex(tokens: List<WordToken>) {
        if (indexedTokenCount == tokens.size && bigramIndex.isNotEmpty()) return
        val map = HashMap<String, MutableList<Int>>(tokens.size / 2)
        for (i in 0 until tokens.lastIndex) {
            val w1 = tokens[i].normalizedText
            val w2 = tokens[i + 1].normalizedText
            if (w1.isEmpty() || w2.isEmpty()) continue
            val key = "$w1 $w2"
            map.getOrPut(key) { ArrayList(2) }.add(i)
        }
        bigramIndex = map
        indexedTokenCount = tokens.size
    }

    private val ikhfaLetters = setOf('ت', 'ث', 'ج', 'د', 'ذ', 'ز', 'س', 'ش', 'ص', 'ض', 'ط', 'ظ', 'ف', 'ق', 'ك')
    private val idghamLetters = setOf('ي', 'ر', 'م', 'ل', 'و', 'ن')

    fun matchStreaming(
        spokenRaw: String,
        tokens: List<WordToken>,
        currentIndex: Int,
        currentPageNumber: Int = 1,
        sensitivityThreshold: Float = 0.65f,
        lockSurahNoJump: Boolean = false,
        strictHifzMode: Boolean = false,
        maxReachedHifzIndex: Int = -1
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
        val effectiveLookahead = if (strictHifzMode) 1 else lookaheadWindow
        val windowEnd = min(tokens.lastIndex, safeCurrent + effectiveLookahead)

        // 1a-seq. Sequential 2-word forward match so speaking two rapid words never flags the first as missed
        if (spokenWords.size >= 2 && safeCurrent + 2 <= windowEnd) {
            val wPrev = spokenWords[spokenWords.lastIndex - 1]
            val wCurr = spokenWords.last()
            val tok1 = tokens[safeCurrent + 1]
            val tok2 = tokens[safeCurrent + 2]
            if ((!lockSurahNoJump || (tok1.surahNumber == currentSurah && tok2.surahNumber == currentSurah)) &&
                isWordMatch(wPrev, tok1.normalizedText, sensitivityThreshold) &&
                isWordMatch(wCurr, tok2.normalizedText, sensitivityThreshold)
            ) {
                pendingCrossSurahHits = 0
                return MatchResult(
                    matchedIndex = safeCurrent + 2,
                    jumpedToPage = tok2.pageNumber,
                    jumpedToAyah = tok2.ayahNumber,
                    missedIndices = emptySet()
                )
            }
        }

        // 1a. Exact match pass in lookahead window (respecting Surah lock if enabled)
        for (spokenWord in recentSpoken) {
            for (i in safeCurrent..windowEnd) {
                val tok = tokens[i]
                if (lockSurahNoJump && tok.surahNumber != currentSurah) continue
                val target = tok.normalizedText
                if (target.isEmpty()) continue
                if (spokenWord.length < 2 && target.length >= 2) continue
                if (spokenWord == target) {
                    pendingCrossSurahHits = 0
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

        // 1a-merge. Adjacent-token merge check for ASR splits like "يا ايها" vs "يايها"
        if (spokenWords.size >= 2) {
            val mergedSpoken = spokenWords[spokenWords.lastIndex - 1] + spokenWords.last()
            for (i in safeCurrent..windowEnd) {
                val tok = tokens[i]
                if (lockSurahNoJump && tok.surahNumber != currentSurah) continue
                if (tok.normalizedText.isNotEmpty() && mergedSpoken == tok.normalizedText) {
                    pendingCrossSurahHits = 0
                    val missed = if (i > safeCurrent + 1) ((safeCurrent + 1) until i).toSet() else emptySet()
                    return MatchResult(i, tok.pageNumber, tok.ayahNumber, missed)
                }
            }
        }
        val latestWord = spokenWords.last()
        if (latestWord.length >= 3) {
            for (i in safeCurrent until windowEnd) {
                val tok1 = tokens[i]
                val tok2 = tokens[i + 1]
                if (lockSurahNoJump && (tok1.surahNumber != currentSurah || tok2.surahNumber != currentSurah)) continue
                val mergedTarget = tok1.normalizedText + tok2.normalizedText
                val idghamTarget = if (tok1.normalizedText.endsWith('ن') &&
                    tok2.normalizedText.firstOrNull() in idghamLetters
                ) {
                    tok1.normalizedText.dropLast(1) + tok2.normalizedText
                } else {
                    ""
                }
                if ((mergedTarget.isNotEmpty() && isWordMatch(latestWord, mergedTarget, sensitivityThreshold)) ||
                    (idghamTarget.isNotEmpty() && isWordMatch(latestWord, idghamTarget, sensitivityThreshold))
                ) {
                    pendingCrossSurahHits = 0
                    val missed = if (i > safeCurrent + 1) ((safeCurrent + 1) until i).toSet() else emptySet()
                    return MatchResult(i + 1, tok2.pageNumber, tok2.ayahNumber, missed)
                }
            }
        }

        // 1b. Fuzzy match pass in forward lookahead window (excluding safeCurrent so mistakes aren't masked)
        val fuzzyStart = min(windowEnd, safeCurrent + 1)
        for (spokenWord in recentSpoken) {
            if (spokenWord.length < 2) continue
            var bestIdx = -1
            var bestSim = 0f
            for (i in fuzzyStart..windowEnd) {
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
                pendingCrossSurahHits = 0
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

        // 1c. In strict Hifz mode, allow returning backward to an already-recited word/ayah (<= maxReachedHifzIndex)
        if (strictHifzMode && safeCurrent > 0) {
            val backCap = if (maxReachedHifzIndex >= 0) min(safeCurrent - 1, maxReachedHifzIndex) else safeCurrent - 1
            val backStart = max(0, backCap - 35)
            if (backStart <= backCap) {
                if (spokenWords.size >= 2) {
                    val tail2 = spokenWords.takeLast(2)
                    for (idx in backCap downTo backStart + 1) {
                        val tok1 = tokens[idx - 1]
                        val tok2 = tokens[idx]
                        if (lockSurahNoJump && (tok1.surahNumber != currentSurah || tok2.surahNumber != currentSurah)) continue
                        if (isWordMatch(tail2[0], tok1.normalizedText, sensitivityThreshold) &&
                            isWordMatch(tail2[1], tok2.normalizedText, sensitivityThreshold)
                        ) {
                            return MatchResult(idx, tok2.pageNumber, tok2.ayahNumber, emptySet())
                        }
                    }
                }
                val latest = spokenWords.last()
                if (latest.length >= 4) {
                    var uniqueBackIdx = -1
                    var hits = 0
                    for (idx in backCap downTo backStart) {
                        val tok = tokens[idx]
                        if (lockSurahNoJump && tok.surahNumber != currentSurah) continue
                        if (isWordMatch(latest, tok.normalizedText, sensitivityThreshold)) {
                            uniqueBackIdx = idx
                            hits++
                            if (hits > 1) break
                        }
                    }
                    if (hits == 1 && uniqueBackIdx != -1) {
                        val tok = tokens[uniqueBackIdx]
                        return MatchResult(uniqueBackIdx, tok.pageNumber, tok.ayahNumber, emptySet())
                    }
                }
            }
        }

        // 2. Fast 2-word phrase jump within current visible page + next page (disabled in strict Hifz gate)
        if (!strictHifzMode && spokenWords.size >= 2) {
            val tail2 = spokenWords.takeLast(2)
            if (tail2[0].length >= 2 && tail2[1].length >= 2) {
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
                                    pendingCrossSurahHits = 0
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
        }

        // 3. Fast O(1)-indexed global phrase jump ONLY when Surah lock & strict Hifz are disabled
        if (!strictHifzMode && !lockSurahNoJump && spokenWords.size >= 2) {
            ensureBigramIndex(tokens)
            val tail = spokenWords.takeLast(min(5, spokenWords.size))
            val candidates = LinkedHashSet<Int>()
            for (s in 0 until tail.lastIndex) {
                val key = "${tail[s]} ${tail[s + 1]}"
                bigramIndex[key]?.forEach { pos ->
                    candidates.add((pos - s).coerceAtLeast(0))
                }
            }

            var bestScore = 0
            var bestEndIndex = -1
            var bestCharLen = 0

            for (startIdx in candidates) {
                var hits = 0
                var charLen = 0
                var tIdx = startIdx
                for (sWord in tail) {
                    val searchLimit = min(tokens.lastIndex, tIdx + 1)
                    for (k in tIdx..searchLimit) {
                        if (isWordMatch(sWord, tokens[k].normalizedText, sensitivityThreshold)) {
                            hits++
                            charLen += sWord.length
                            tIdx = k + 1
                            break
                        }
                    }
                }
                val isRareTwoWordJump = spokenWords.size == 2 && hits == 2 && charLen >= 8 && candidates.size <= 4
                val strongMatch = hits >= 3 || (hits >= 2 && charLen >= 10 && candidates.size <= 6) || isRareTwoWordJump
                if (strongMatch && (hits > bestScore || (hits == bestScore && charLen > bestCharLen))) {
                    bestScore = hits
                    bestCharLen = charLen
                    bestEndIndex = (tIdx - 1).coerceIn(0, tokens.lastIndex)
                }
            }

            if (bestEndIndex != -1 && bestEndIndex != safeCurrent) {
                val tok = tokens[bestEndIndex]
                val isSameSurah = tok.surahNumber == currentSurah
                val confirmedCrossSurah = isSameSurah || bestScore >= 3 || candidates.size <= 4 ||
                    (pendingCrossSurahTarget == tok.surahNumber && pendingCrossSurahHits >= 1)

                if (confirmedCrossSurah) {
                    pendingCrossSurahHits = 0
                    pendingCrossSurahTarget = -1
                    return MatchResult(
                        matchedIndex = bestEndIndex,
                        jumpedToPage = tok.pageNumber,
                        jumpedToAyah = tok.ayahNumber,
                        missedIndices = emptySet()
                    )
                } else {
                    if (pendingCrossSurahTarget == tok.surahNumber) {
                        pendingCrossSurahHits++
                    } else {
                        pendingCrossSurahTarget = tok.surahNumber
                        pendingCrossSurahHits = 1
                    }
                }
            }
        }

        // 4. Emit non-intrusive MistakeAlert when locked in Surah and reciter spoke a real unmatched word
        val expectedIdx = (safeCurrent + 1).coerceAtMost(tokens.lastIndex)
        val expectedTok = tokens[expectedIdx]
        val latestSpoken = spokenWords.lastOrNull() ?: ""
        val isPartialPrefix = latestSpoken.length >= 2 &&
            (expectedTok.normalizedText.startsWith(latestSpoken) || similarity(latestSpoken, expectedTok.normalizedText) >= 0.48f)
        val mistake = if ((lockSurahNoJump || strictHifzMode) && latestSpoken.length >= 3 && !isPartialPrefix && expectedTok.surahNumber == currentSurah) {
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
            (spoken == "مالك" && expected == "ملك") ||
            (spoken == "السماوات" && expected == "السموت") ||
            (spoken == "سماوات" && expected == "سموت") ||
            (spoken == "اولئك" && expected == "اوليك") ||
            (spoken == "الرحمن" && expected == "الرحمن")
        ) return true

        if (spoken.length >= 3 && expected.length >= 3) {
            if (expected.contains(spoken) || spoken.contains(expected)) {
                val ratio = min(spoken.length, expected.length).toFloat() /
                    max(spoken.length, expected.length).toFloat()
                if (ratio >= 0.68f) return true
            }
        }
        // Tanween heard as trailing noon (e.g., حكيم -> حكيمن)
        if (spoken.endsWith('ن') && spoken.length > 2 && spoken.dropLast(1) == expected) return true

        // Tajweed Ikhfa / Iqlab phonetic tolerance
        val tSpoken = tajweedPhonetic(spoken)
        val tExpected = tajweedPhonetic(expected)
        if (tSpoken == tExpected) return true
        if (similarity(tSpoken, tExpected) >= threshold) return true

        return similarity(spoken, expected) >= threshold
    }

    private fun tajweedPhonetic(word: String): String {
        if (word.length < 3) return word
        val sb = StringBuilder(word.length)
        for (i in word.indices) {
            val ch = word[i]
            val next = word.getOrNull(i + 1)
            if (ch == 'ن' && i > 0 && next != null) {
                when {
                    next in ikhfaLetters -> continue // Ikhfa: softened/hidden noon
                    next == 'ب' -> sb.append('م')    // Iqlab: noon -> meem before baa
                    else -> sb.append(ch)
                }
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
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
