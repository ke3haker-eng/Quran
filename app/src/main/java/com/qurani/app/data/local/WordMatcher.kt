package com.qurani.app.data.local

import com.qurani.app.data.model.MistakeAlert
import com.qurani.app.data.model.VerificationLevel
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
 * - Uses forward word-by-word sequential alignment so fast speech advances smoothly without skipping words.
 * - Uses progressive lookahead (near +1..+2 first; +3..+6 only with bigram confirmation) to prevent jumping to similar words below.
 * - Supports 3 VerificationLevel modes: LENIENT_WORDS, BALANCED, and STRICT_TAJWEED.
 * - Requires stronger confirmation (3+ words or unique phrase) before jumping across Surahs.
 */
class WordMatcher(
    private val lookaheadWindow: Int = 6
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
        sensitivityThreshold: Float = 0.62f,
        lockSurahNoJump: Boolean = false,
        strictHifzMode: Boolean = false,
        maxReachedHifzIndex: Int = -1,
        verificationLevel: VerificationLevel = VerificationLevel.BALANCED,
        stayInAyahContext: Boolean = false
    ): MatchResult {
        if (tokens.isEmpty() || spokenRaw.isBlank()) {
            return MatchResult(currentIndex, null, null, emptySet())
        }

        val spokenWords = ArabicNormalizer.tokenizeForComparison(spokenRaw)
        if (spokenWords.isEmpty()) {
            return MatchResult(currentIndex, null, null, emptySet())
        }

        val effectiveThreshold = when (verificationLevel) {
            VerificationLevel.LENIENT_WORDS -> (sensitivityThreshold - 0.12f).coerceIn(0.45f, 0.72f)
            VerificationLevel.BALANCED -> sensitivityThreshold
            VerificationLevel.STRICT_TAJWEED -> (sensitivityThreshold + 0.12f).coerceIn(0.68f, 0.85f)
        }

        val safeCurrent = currentIndex.coerceIn(0, tokens.lastIndex)
        val currentSurah = tokens[safeCurrent].surahNumber
        val effectiveLookahead = when {
            strictHifzMode -> 1
            stayInAyahContext -> 2
            else -> lookaheadWindow
        }
        val windowEnd = min(tokens.lastIndex, safeCurrent + effectiveLookahead)
        val nearEnd = min(windowEnd, if (stayInAyahContext) safeCurrent + 1 else safeCurrent + 2)
        val forwardSpoken = spokenWords.takeLast(min(6, spokenWords.size))

        // 1a-forward. Sequential forward word-by-word walk from safeCurrent + 1
        // Captures rapid multi-word speech (2..5 words) step-by-step without marking intermediate words missed.
        if (safeCurrent + 1 <= windowEnd) {
            val nextTok = tokens[safeCurrent + 1]
            if (!lockSurahNoJump || nextTok.surahNumber == currentSurah) {
                for (startS in forwardSpoken.indices) {
                    val sw = forwardSpoken[startS]
                    if (sw.length < 2 && nextTok.normalizedText.length >= 2) continue
                    if (isWordMatch(sw, nextTok.normalizedText, effectiveThreshold, verificationLevel)) {
                        var cursor = safeCurrent + 1
                        for (sIdx in (startS + 1) until forwardSpoken.size) {
                            val nextPos = cursor + 1
                            if (nextPos > windowEnd) break
                            val candidateTok = tokens[nextPos]
                            if (lockSurahNoJump && candidateTok.surahNumber != currentSurah) break
                            val wNext = forwardSpoken[sIdx]
                            if (wNext.length >= 2 && isWordMatch(wNext, candidateTok.normalizedText, effectiveThreshold, verificationLevel)) {
                                cursor = nextPos
                            } else {
                                break
                            }
                        }
                        pendingCrossSurahHits = 0
                        val endTok = tokens[cursor]
                        return MatchResult(
                            matchedIndex = cursor,
                            jumpedToPage = endTok.pageNumber,
                            jumpedToAyah = endTok.ayahNumber,
                            missedIndices = emptySet()
                        )
                    }
                }
            }
        }

        // 1b-confirmed. 2-word phrase confirmation across lookahead (+2..+6) before single-word fallback
        if (!strictHifzMode && !stayInAyahContext && windowEnd >= safeCurrent + 2 && forwardSpoken.size >= 2) {
            val tail2 = forwardSpoken.takeLast(2)
            for (i in (safeCurrent + 2)..windowEnd) {
                val prevTok = tokens[i - 1]
                val currTok = tokens[i]
                if (lockSurahNoJump && (prevTok.surahNumber != currentSurah || currTok.surahNumber != currentSurah)) continue
                if (isWordMatch(tail2[0], prevTok.normalizedText, effectiveThreshold, verificationLevel) &&
                    isWordMatch(tail2[1], currTok.normalizedText, effectiveThreshold, verificationLevel)
                ) {
                    pendingCrossSurahHits = 0
                    val missed = ((safeCurrent + 1) until (i - 1)).toSet()
                    return MatchResult(i, currTok.pageNumber, currTok.ayahNumber, missed)
                }
            }
        }

        // 1a-near. Progressive lookahead: check near words (+0..+2) in forward chronological order first
        for (spokenWord in forwardSpoken) {
            for (i in safeCurrent..nearEnd) {
                val tok = tokens[i]
                if (lockSurahNoJump && tok.surahNumber != currentSurah) continue
                val target = tok.normalizedText
                if (target.isEmpty()) continue
                if (spokenWord.length < 2 && target.length >= 2) continue
                if (spokenWord == target || (i > safeCurrent && isWordMatch(spokenWord, target, effectiveThreshold, verificationLevel))) {
                    pendingCrossSurahHits = 0
                    val missed = if (i > safeCurrent + 1) ((safeCurrent + 1) until i).toSet() else emptySet()
                    return MatchResult(
                        matchedIndex = i,
                        jumpedToPage = tok.pageNumber,
                        jumpedToAyah = tok.ayahNumber,
                        missedIndices = missed
                    )
                }
            }
        }

        // 1a-merge. Adjacent-token merge check for ASR splits like "يا ايها" vs "يايها" in near window
        if (forwardSpoken.size >= 2) {
            for (idx in 0 until forwardSpoken.lastIndex) {
                val mergedSpoken = forwardSpoken[idx] + forwardSpoken[idx + 1]
                for (i in safeCurrent..nearEnd) {
                    val tok = tokens[i]
                    if (lockSurahNoJump && tok.surahNumber != currentSurah) continue
                    if (tok.normalizedText.isNotEmpty() && isWordMatch(mergedSpoken, tok.normalizedText, effectiveThreshold, verificationLevel)) {
                        pendingCrossSurahHits = 0
                        val missed = if (i > safeCurrent + 1) ((safeCurrent + 1) until i).toSet() else emptySet()
                        return MatchResult(i, tok.pageNumber, tok.ayahNumber, missed)
                    }
                }
            }
        }
        val latestWord = forwardSpoken.last()
        if (latestWord.length >= 3) {
            for (i in safeCurrent until nearEnd) {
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
                if ((mergedTarget.isNotEmpty() && isWordMatch(latestWord, mergedTarget, effectiveThreshold, verificationLevel)) ||
                    (idghamTarget.isNotEmpty() && isWordMatch(latestWord, idghamTarget, effectiveThreshold, verificationLevel))
                ) {
                    pendingCrossSurahHits = 0
                    val missed = if (i > safeCurrent + 1) ((safeCurrent + 1) until i).toSet() else emptySet()
                    return MatchResult(i + 1, tok2.pageNumber, tok2.ayahNumber, missed)
                }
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
                        if (isWordMatch(tail2[0], tok1.normalizedText, effectiveThreshold, verificationLevel) &&
                            isWordMatch(tail2[1], tok2.normalizedText, effectiveThreshold, verificationLevel)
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
                        if (isWordMatch(latest, tok.normalizedText, effectiveThreshold, verificationLevel)) {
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

        // 2. Confirmed 3-word phrase jump within current visible page + next page (prevents accidental 2-word skips)
        if (!strictHifzMode && !stayInAyahContext && spokenWords.size >= 3) {
            val tail3 = spokenWords.takeLast(3)
            if (tail3.all { it.length >= 2 }) {
                val pageRange = tokens.indices.filter { idx ->
                    val t = tokens[idx]
                    (!lockSurahNoJump || t.surahNumber == currentSurah) &&
                        (t.pageNumber == currentPageNumber || t.pageNumber == currentPageNumber + 1)
                }
                if (pageRange.size >= 3) {
                    val startIdx = pageRange.first()
                    val endIdx = pageRange.last()
                    for (idx in startIdx..(endIdx - 2)) {
                        if (lockSurahNoJump && tokens[idx].surahNumber != currentSurah) continue
                        if (isWordMatch(tail3[0], tokens[idx].normalizedText, effectiveThreshold, verificationLevel) &&
                            isWordMatch(tail3[1], tokens[idx + 1].normalizedText, effectiveThreshold, verificationLevel) &&
                            isWordMatch(tail3[2], tokens[idx + 2].normalizedText, effectiveThreshold, verificationLevel)
                        ) {
                            pendingCrossSurahHits = 0
                            val tok = tokens[idx + 2]
                            return MatchResult(
                                matchedIndex = idx + 2,
                                jumpedToPage = tok.pageNumber,
                                jumpedToAyah = tok.ayahNumber,
                                missedIndices = emptySet()
                            )
                        }
                    }
                }
            }
        }

        // 3. Fast O(1)-indexed global phrase jump ONLY when Surah lock & strict Hifz are disabled
        // Requires 3+ matched words OR unique bigram + confirmation to avoid wrong Surah jumps at start.
        if (!strictHifzMode && !stayInAyahContext && !lockSurahNoJump && spokenWords.size >= 2) {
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
            var bestIsSameSurah = false

            for (startIdx in candidates) {
                var hits = 0
                var charLen = 0
                var tIdx = startIdx
                for (sWord in tail) {
                    val searchLimit = min(tokens.lastIndex, tIdx + 1)
                    for (k in tIdx..searchLimit) {
                        if (isWordMatch(sWord, tokens[k].normalizedText, effectiveThreshold, verificationLevel)) {
                            hits++
                            charLen += sWord.length
                            tIdx = k + 1
                            break
                        }
                    }
                }
                val endIdx = (tIdx - 1).coerceIn(0, tokens.lastIndex)
                val sameSurah = tokens[endIdx].surahNumber == currentSurah
                val isUniqueTwoWordJump = spokenWords.size == 2 && hits == 2 && charLen >= 9 && candidates.size <= 2
                val strongMatch = hits >= 3 || (hits >= 2 && charLen >= 11 && candidates.size <= 3) || isUniqueTwoWordJump
                if (strongMatch) {
                    val betterSurahPriority = sameSurah && !bestIsSameSurah && hits >= bestScore
                    val strictlyBetter = (hits > bestScore && (!bestIsSameSurah || sameSurah)) ||
                        (hits == bestScore && sameSurah == bestIsSameSurah && charLen > bestCharLen)
                    if (betterSurahPriority || strictlyBetter) {
                        bestScore = hits
                        bestCharLen = charLen
                        bestEndIndex = endIdx
                        bestIsSameSurah = sameSurah
                    }
                }
            }

            if (bestEndIndex != -1 && bestEndIndex != safeCurrent) {
                val tok = tokens[bestEndIndex]
                val isSameSurah = tok.surahNumber == currentSurah
                val confirmedCrossSurah = isSameSurah || bestScore >= 4 || (bestScore >= 3 && candidates.size <= 3) ||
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
            (expectedTok.normalizedText.startsWith(latestSpoken) || similarity(latestSpoken, expectedTok.normalizedText) >= 0.45f)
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

    fun isWordMatch(
        spoken: String,
        expected: String,
        threshold: Float,
        verificationLevel: VerificationLevel = VerificationLevel.BALANCED
    ): Boolean {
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
                if (ratio >= 0.65f) return true
            }
        }

        // Tanween heard as trailing noon (e.g., حكيم -> حكيمن)
        if (verificationLevel != VerificationLevel.STRICT_TAJWEED &&
            spoken.endsWith('ن') && spoken.length > 2 && spoken.dropLast(1) == expected
        ) return true

        if (verificationLevel == VerificationLevel.LENIENT_WORDS) {
            val lSpoken = lenientPhonetic(spoken)
            val lExpected = lenientPhonetic(expected)
            if (lSpoken == lExpected) return true
            if (similarity(lSpoken, lExpected) >= threshold) return true
        }

        if (verificationLevel != VerificationLevel.STRICT_TAJWEED) {
            val tSpoken = tajweedPhonetic(spoken)
            val tExpected = tajweedPhonetic(expected)
            if (tSpoken == tExpected) return true
            if (similarity(tSpoken, tExpected) >= threshold) return true
        }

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

    private fun lenientPhonetic(word: String): String {
        val base = tajweedPhonetic(word)
        val sb = StringBuilder(base.length)
        var prev = '\u0000'
        for (ch in base) {
            val mapped = when (ch) {
                'ذ', 'ظ' -> 'ز'
                'ث', 'ص' -> 'س'
                'ض' -> 'د'
                'ط' -> 'ت'
                'ق' -> 'ك'
                'ه' -> 'ح'
                'غ' -> 'خ'
                else -> ch
            }
            // Collapse consecutive duplicate madd/letters for forgiving pronunciation matching
            if (mapped != prev || mapped !in charArrayOf('ا', 'و', 'ي')) {
                sb.append(mapped)
            }
            prev = mapped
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
