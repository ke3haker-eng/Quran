package com.qurani.app.data.local

import com.qurani.app.data.model.MistakeAlert
import com.qurani.app.data.model.VerificationLevel
import com.qurani.app.data.model.WordToken
import kotlin.math.abs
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
    private var lastCrossSurahJumpMs: Long = 0L
    private var lastBacktrackMs: Long = 0L
    private var lastMatchedIndex: Int = -1
    private var lastMatchedWordTimeMs: Long = 0L

    private fun ensureBigramIndex(tokens: List<WordToken>) {
        if (indexedTokenCount == tokens.size && bigramIndex.isNotEmpty()) return
        val map = HashMap<String, MutableList<Int>>(tokens.size / 2)
        for (i in 0 until tokens.lastIndex) {
            val w1 = ArabicNormalizer.canonicalForComparison(tokens[i].normalizedText)
            val w2 = ArabicNormalizer.canonicalForComparison(tokens[i + 1].normalizedText)
            if (w1.isEmpty() || w2.isEmpty()) continue
            val key = "$w1 $w2"
            map.getOrPut(key) { ArrayList(2) }.add(i)
        }
        bigramIndex = map
        indexedTokenCount = tokens.size
    }

    private val ikhfaLetters = setOf('ت', 'ث', 'ج', 'د', 'ذ', 'ز', 'س', 'ش', 'ص', 'ض', 'ط', 'ظ', 'ف', 'ق', 'ك')

    private val muqattaatVariants: Map<String, List<List<String>>> = mapOf(
        "الم" to listOf(listOf("الف", "لام", "ميم"), listOf("الم")),
        "المص" to listOf(listOf("الف", "لام", "ميم", "صاد"), listOf("المص")),
        "الر" to listOf(listOf("الف", "لام", "را"), listOf("الف", "لام", "راء"), listOf("الر")),
        "المر" to listOf(listOf("الف", "لام", "ميم", "را"), listOf("الف", "لام", "ميم", "راء"), listOf("المر")),
        "كهيعص" to listOf(listOf("كاف", "ها", "يا", "عين", "صاد"), listOf("كاف", "هاء", "ياء", "عين", "صاد"), listOf("كهيعص")),
        "طه" to listOf(listOf("طا", "ها"), listOf("طاء", "هاء"), listOf("طه")),
        "طسم" to listOf(listOf("طا", "سين", "ميم"), listOf("طاء", "سين", "ميم"), listOf("طسم")),
        "طس" to listOf(listOf("طا", "سين"), listOf("طاء", "سين"), listOf("طس")),
        "يس" to listOf(listOf("يا", "سين"), listOf("ياء", "سين"), listOf("ياسين"), listOf("يس")),
        "ص" to listOf(listOf("صاد"), listOf("ص")),
        "ق" to listOf(listOf("قاف"), listOf("ق")),
        "ن" to listOf(listOf("نون"), listOf("ن")),
        "حم" to listOf(listOf("حا", "ميم"), listOf("حاء", "ميم"), listOf("حاميم"), listOf("حم")),
        "عسق" to listOf(listOf("عين", "سين", "قاف"), listOf("عسق"))
    )

    private fun matchesMuqattaat(spokenWindow: List<String>, targetNormalized: String): Boolean {
        val variants = muqattaatVariants[targetNormalized] ?: return false
        if (spokenWindow.isEmpty()) return false
        for (seq in variants) {
            if (seq.size == 1) {
                val expected = seq[0]
                if (spokenWindow.any { it == expected || (expected.length >= 2 && similarity(it, expected) >= 0.75f) }) {
                    return true
                }
            } else if (spokenWindow.size >= seq.size) {
                for (start in 0..(spokenWindow.size - seq.size)) {
                    var allOk = true
                    for (j in seq.indices) {
                        val sw = spokenWindow[start + j]
                        val exp = seq[j]
                        if (sw != exp && similarity(sw, exp) < 0.72f) {
                            allOk = false
                            break
                        }
                    }
                    if (allOk) return true
                }
            }
        }
        return false
    }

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
        stayInAyahContext: Boolean = false,
        prioritizeForwardProgress: Boolean = true,
        strictWordByWord: Boolean = false,
        smartBacktrackEnabled: Boolean = true,
        mutashabihatStrictGuard: Boolean = true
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
            VerificationLevel.STRICT_TAJWEED -> (sensitivityThreshold + 0.08f).coerceIn(0.62f, 0.78f)
        }

        val safeCurrent = currentIndex.coerceIn(0, tokens.lastIndex)
        val currentSurah = tokens[safeCurrent].surahNumber
        val currentAyah = tokens[safeCurrent].ayahNumber
        val effectiveLookahead = when {
            strictHifzMode -> 1
            strictWordByWord -> 2
            stayInAyahContext -> 5
            else -> lookaheadWindow.coerceIn(5, 8)
        }
        val windowEnd = min(tokens.lastIndex, safeCurrent + effectiveLookahead)
        val nearEnd = min(windowEnd, if (stayInAyahContext || strictWordByWord) safeCurrent + 1 else safeCurrent + 2)
        val forwardSpoken = spokenWords.takeLast(min(10, spokenWords.size))

        // 1a-forward. Sequential forward word-by-word walk from safeCurrent + 1
        // Captures rapid multi-word speech (2..5 words) step-by-step without marking intermediate words missed.
        if (safeCurrent + 1 <= windowEnd) {
            val curTok = tokens[safeCurrent]
            val nextTok = tokens[safeCurrent + 1]
            val isDuplicateAdjacent = curTok.normalizedText.isNotEmpty() &&
                curTok.normalizedText == nextTok.normalizedText
            val nowMatchMs = System.currentTimeMillis()
            val allowDuplicateAdvance = if (!isDuplicateAdjacent) {
                true
            } else {
                val spokenMatchCount = forwardSpoken.count {
                    isWordMatch(it, nextTok.normalizedText, effectiveThreshold, verificationLevel)
                }
                val followUpTok = tokens.getOrNull(safeCurrent + 2)
                val hasFollowUpWord = followUpTok != null && forwardSpoken.any {
                    isWordMatch(it, followUpTok.normalizedText, effectiveThreshold, verificationLevel)
                }
                val pauseElapsed = lastMatchedIndex == safeCurrent && (nowMatchMs - lastMatchedWordTimeMs >= 350L)
                spokenMatchCount >= 2 || hasFollowUpWord || pauseElapsed
            }
            if (allowDuplicateAdvance && (!lockSurahNoJump || nextTok.surahNumber == currentSurah)) {
                val isShortCommonNext = nextTok.normalizedText.length <= 2 ||
                    nextTok.normalizedText in setOf("علي", "الي", "قال", "كان", "انها", "الذي", "التي", "الله", "هذا", "ذلك")
                val minStartIndex = if (isShortCommonNext && forwardSpoken.size > 3) forwardSpoken.size - 3 else 0
                for (startS in minStartIndex until forwardSpoken.size) {
                    val sw = forwardSpoken[startS]
                    val isMuqMatch = matchesMuqattaat(forwardSpoken, nextTok.normalizedText)
                    if (!isMuqMatch && sw.length < 2 && nextTok.normalizedText.length >= 2) continue
                    if (isMuqMatch || isWordMatch(sw, nextTok.normalizedText, effectiveThreshold, verificationLevel)) {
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
                        lastMatchedIndex = cursor
                        lastMatchedWordTimeMs = System.currentTimeMillis()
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

        // 1b-confirmed. 2-word phrase confirmation across lookahead (+2..+12) so fast/very-fast reading never stalls
        if (!strictHifzMode && windowEnd >= safeCurrent + 2 && forwardSpoken.size >= 2) {
            val tail2 = forwardSpoken.takeLast(2)
            for (i in (safeCurrent + 2)..windowEnd) {
                val prevTok = tokens[i - 1]
                val currTok = tokens[i]
                if (lockSurahNoJump && (prevTok.surahNumber != currentSurah || currTok.surahNumber != currentSurah)) continue
                if (stayInAyahContext && (prevTok.surahNumber != currentSurah || prevTok.ayahNumber != currentAyah || currTok.surahNumber != currentSurah || currTok.ayahNumber != currentAyah)) continue
                if (isWordMatch(tail2[0], prevTok.normalizedText, effectiveThreshold, verificationLevel) &&
                    isWordMatch(tail2[1], currTok.normalizedText, effectiveThreshold, verificationLevel)
                ) {
                    pendingCrossSurahHits = 0
                    val missed = ((safeCurrent + 1) until (i - 1)).toSet()
                    return MatchResult(i, currTok.pageNumber, currTok.ayahNumber, missed)
                }
            }
        }

        // 1a-near. Progressive lookahead: protect repeated words (e.g. Al-Qari'ah, Al-Fatihah Bismillah/Ar-Rahman)
        val currentNorm = tokens[safeCurrent].normalizedText
        val recentNearSpoken = forwardSpoken.takeLast(min(4, forwardSpoken.size)).asReversed()
        for (spokenWord in recentNearSpoken) {
            val matchesCurrentWord = currentNorm.isNotEmpty() &&
                isWordMatch(spokenWord, currentNorm, effectiveThreshold, verificationLevel)
            val orderedTargets = buildList {
                for (idx in (safeCurrent + 1)..nearEnd) add(idx)
                add(safeCurrent)
            }
            for (i in orderedTargets) {
                val tok = tokens[i]
                if (lockSurahNoJump && tok.surahNumber != currentSurah) continue
                val target = tok.normalizedText
                if (target.isEmpty()) continue
                // Never jump ahead on a single word that equals the current word (e.g. القارعة -> ما القارعة)
                if (i > safeCurrent && matchesCurrentWord && target == currentNorm) continue
                if (i > safeCurrent && matchesCurrentWord && spokenWord == currentNorm) continue
                val isMuqNear = matchesMuqattaat(forwardSpoken, target)
                if (!isMuqNear && spokenWord.length < 2 && target.length >= 2) continue
                if (isMuqNear || spokenWord == target || (i > safeCurrent && isWordMatch(spokenWord, target, effectiveThreshold, verificationLevel))) {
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
                val t2First = tok2.normalizedText.firstOrNull()
                val idghamTarget = if (tok1.normalizedText.endsWith('ن') && t2First in idghamLetters) {
                    tok1.normalizedText.dropLast(1) + tok2.normalizedText
                } else {
                    ""
                }
                // Iqlab (ن + ب -> م + ب or dropped ن) & Idgham Shafawi (م + م -> م)
                val iqlabTarget = if (tok1.normalizedText.endsWith('ن') && t2First == 'ب') {
                    tok1.normalizedText.dropLast(1) + 'م' + tok2.normalizedText
                } else {
                    ""
                }
                val shafawiTarget = if (tok1.normalizedText.endsWith('م') && t2First == 'م') {
                    tok1.normalizedText.dropLast(1) + tok2.normalizedText
                } else {
                    ""
                }
                if ((mergedTarget.isNotEmpty() && isWordMatch(latestWord, mergedTarget, effectiveThreshold, verificationLevel)) ||
                    (idghamTarget.isNotEmpty() && isWordMatch(latestWord, idghamTarget, effectiveThreshold, verificationLevel)) ||
                    (iqlabTarget.isNotEmpty() && isWordMatch(latestWord, iqlabTarget, effectiveThreshold, verificationLevel)) ||
                    (shafawiTarget.isNotEmpty() && isWordMatch(latestWord, shafawiTarget, effectiveThreshold, verificationLevel))
                ) {
                    pendingCrossSurahHits = 0
                    val missed = if (i > safeCurrent + 1) ((safeCurrent + 1) until i).toSet() else emptySet()
                    return MatchResult(i + 1, tok2.pageNumber, tok2.ayahNumber, missed)
                }
            }
        }



        // 1a-ghunnah. Two-word Ghunnah / Iqlab / Idgham split tolerance (e.g. ASR emits "مم بعد" or "م يعمل")
        if (forwardSpoken.size >= 2) {
            val sp1 = forwardSpoken[forwardSpoken.lastIndex - 1]
            val sp2 = forwardSpoken.last()
            for (i in safeCurrent until nearEnd) {
                val tok1 = tokens[i]
                val tok2 = tokens[i + 1]
                if (lockSurahNoJump && (tok1.surahNumber != currentSurah || tok2.surahNumber != currentSurah)) continue
                val n1 = tok1.normalizedText
                val n2 = tok2.normalizedText
                if (n1.endsWith('ن') && n2.isNotEmpty()) {
                    val t2First = n2.first()
                    val t1Dropped = n1.dropLast(1)
                    val t1Iqlab = if (t2First == 'ب') t1Dropped + 'م' else ""
                    val t1Matches = (t1Dropped.isNotEmpty() && isWordMatch(sp1, t1Dropped, effectiveThreshold, verificationLevel)) ||
                        (t1Iqlab.isNotEmpty() && isWordMatch(sp1, t1Iqlab, effectiveThreshold, verificationLevel)) ||
                        isWordMatch(sp1, n1, effectiveThreshold, verificationLevel)
                    if (t1Matches && isWordMatch(sp2, n2, effectiveThreshold, verificationLevel)) {
                        pendingCrossSurahHits = 0
                        val missed = if (i > safeCurrent + 1) ((safeCurrent + 1) until i).toSet() else emptySet()
                        return MatchResult(i + 1, tok2.pageNumber, tok2.ayahNumber, missed)
                    }
                }
            }
        }

        // 1c-catchup. If the reciter previously stepped back and is now catching up toward maxReachedHifzIndex, let them jump forward cleanly
        if (strictHifzMode && maxReachedHifzIndex > safeCurrent + 1 && spokenWords.size >= 2) {
            val catchCap = min(tokens.lastIndex, maxReachedHifzIndex + 1)
            val tail2 = spokenWords.takeLast(2)
            for (idx in (safeCurrent + 2)..catchCap) {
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

        // 1c. Backward return in strict Hifz mode: when prioritizeForwardProgress is enabled, require 3 consecutive words
        // (or 2 words within last 8 tokens of same ayah) and never jump back on a single word.
        if (strictHifzMode && safeCurrent > 0) {
            val backCap = if (maxReachedHifzIndex >= 0) min(safeCurrent - 1, maxReachedHifzIndex) else safeCurrent - 1
            val lookbackSpan = if (prioritizeForwardProgress) 12 else 35
            val backStart = max(0, backCap - lookbackSpan)
            if (backStart <= backCap) {
                if (prioritizeForwardProgress) {
                    if (spokenWords.size >= 3) {
                        val tail3 = spokenWords.takeLast(3)
                        for (idx in backCap downTo backStart + 2) {
                            val tok0 = tokens[idx - 2]
                            val tok1 = tokens[idx - 1]
                            val tok2 = tokens[idx]
                            if (lockSurahNoJump && (tok0.surahNumber != currentSurah || tok1.surahNumber != currentSurah || tok2.surahNumber != currentSurah)) continue
                            if (isWordMatch(tail3[0], tok0.normalizedText, effectiveThreshold, verificationLevel) &&
                                isWordMatch(tail3[1], tok1.normalizedText, effectiveThreshold, verificationLevel) &&
                                isWordMatch(tail3[2], tok2.normalizedText, effectiveThreshold, verificationLevel)
                            ) {
                                return MatchResult(idx, tok2.pageNumber, tok2.ayahNumber, emptySet())
                            }
                        }
                    }
                    if (spokenWords.size >= 2) {
                        val tail2 = spokenWords.takeLast(2)
                        val sameAyahStart = max(backStart + 1, safeCurrent - 16)
                        for (idx in backCap downTo sameAyahStart) {
                            val tok1 = tokens[idx - 1]
                            val tok2 = tokens[idx]
                            if (tok1.surahNumber != currentSurah || tok2.surahNumber != currentSurah) continue
                            if (isWordMatch(tail2[0], tok1.normalizedText, effectiveThreshold, verificationLevel) &&
                                isWordMatch(tail2[1], tok2.normalizedText, effectiveThreshold, verificationLevel)
                            ) {
                                return MatchResult(idx, tok2.pageNumber, tok2.ayahNumber, emptySet())
                            }
                        }
                    }
                } else {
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
        }

        // 1c-smart-backtrack: Ultra-fast intra-ayah self-correction (runs ONLY if forward checks did not advance).
        // Guards: (1) 1.5s cooldown prevents ping-ponging, (2) uniqueness check requires a unique 2-word match
        // inside the last 10 words of the same ayah, (3) if repeated, escalates to a unique 3-word match or skips.
        if (smartBacktrackEnabled && safeCurrent >= 2 && forwardSpoken.size >= 2) {
            val nowMs = System.currentTimeMillis()
            if (nowMs - lastBacktrackMs >= 900L) {
                val tail2 = forwardSpoken.takeLast(2)
                val backLimit = max(1, safeCurrent - 35)
                var uniqueHit = -1
                var hitCount = 0
                for (i in (safeCurrent - 1) downTo backLimit) {
                    val prevTok = tokens[i - 1]
                    val currTok = tokens[i]
                    if (currTok.surahNumber != currentSurah) break
                    if (prevTok.surahNumber != currentSurah) break
                    if (isWordMatch(tail2[0], prevTok.normalizedText, effectiveThreshold, verificationLevel) &&
                        isWordMatch(tail2[1], currTok.normalizedText, effectiveThreshold, verificationLevel)
                    ) {
                        hitCount++
                        if (hitCount == 1) uniqueHit = i
                        if (hitCount >= 2) break
                    }
                }
                var targetIdx = if (hitCount == 1 && (!mutashabihatStrictGuard || forwardSpoken.size >= 3)) uniqueHit else -1
                if (hitCount >= 2 && forwardSpoken.size >= 3) {
                    val tail3 = forwardSpoken.takeLast(3)
                    var triHit = -1
                    var triCount = 0
                    for (i in (safeCurrent - 1) downTo max(2, backLimit)) {
                        val t0 = tokens[i - 2]
                        val t1 = tokens[i - 1]
                        val t2 = tokens[i]
                        if (t2.surahNumber != currentSurah) break
                        if (t1.surahNumber != currentSurah) break
                        if (t0.surahNumber != currentSurah) break
                        if (isWordMatch(tail3[0], t0.normalizedText, effectiveThreshold, verificationLevel) &&
                            isWordMatch(tail3[1], t1.normalizedText, effectiveThreshold, verificationLevel) &&
                            isWordMatch(tail3[2], t2.normalizedText, effectiveThreshold, verificationLevel)
                        ) {
                            triCount++
                            if (triCount == 1) triHit = i
                            if (triCount >= 2) break
                        }
                    }
                    if (triCount == 1) targetIdx = triHit
                }
                if (targetIdx >= 0) {
                    val currTok = tokens[targetIdx]
                    lastBacktrackMs = nowMs
                    pendingCrossSurahHits = 0
                    return MatchResult(
                        matchedIndex = targetIdx,
                        jumpedToPage = currTok.pageNumber,
                        jumpedToAyah = currTok.ayahNumber,
                        missedIndices = emptySet()
                    )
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
                val nowMs = System.currentTimeMillis()
                val cooldownOk = (nowMs - lastCrossSurahJumpMs) >= 2000L
                val confirmedCrossSurah = isSameSurah || (cooldownOk && (bestScore >= 4 ||
                    (bestScore >= 3 && candidates.size <= 2 && bestCharLen >= 12) ||
                    (pendingCrossSurahTarget == tok.surahNumber && pendingCrossSurahHits >= 2)))

                if (confirmedCrossSurah) {
                    if (!isSameSurah) lastCrossSurahJumpMs = nowMs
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

        // 4. Emit non-intrusive MistakeAlert only when reciter clearly spoke a different word (never lingering/partial)
        val expectedIdx = (safeCurrent + 1).coerceAtMost(tokens.lastIndex)
        val expectedTok = tokens[expectedIdx]
        val currentTok = tokens.getOrNull(safeCurrent)
        val prevTok = tokens.getOrNull(safeCurrent - 1)
        val next2Tok = tokens.getOrNull(safeCurrent + 2)
        val latestSpoken = spokenWords.lastOrNull() ?: ""
        val isPartialOrPrefix = latestSpoken.length >= 2 && (
            expectedTok.normalizedText.startsWith(latestSpoken) ||
                latestSpoken.startsWith(expectedTok.normalizedText) ||
                similarity(latestSpoken, expectedTok.normalizedText) >= 0.42f
            )
        val isLingeringCurrentOrPrev = (currentTok != null && (
            isWordMatch(latestSpoken, currentTok.normalizedText, 0.78f, VerificationLevel.BALANCED) ||
                (latestSpoken.length >= 4 && currentTok.normalizedText.endsWith(latestSpoken))
            )) || (prevTok != null && isWordMatch(latestSpoken, prevTok.normalizedText, 0.78f, VerificationLevel.BALANCED))
        val isNextWordAhead = next2Tok != null && isWordMatch(latestSpoken, next2Tok.normalizedText, 0.78f, VerificationLevel.BALANCED)
        val mistake = if (
            (lockSurahNoJump || strictHifzMode) &&
            latestSpoken.length >= 3 &&
            !isPartialOrPrefix &&
            !isLingeringCurrentOrPrev &&
            !isNextWordAhead &&
            expectedTok.surahNumber == currentSurah
        ) {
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
            (spoken == "ابراهيم" && expected == "ابرهيم") ||
            (spoken == "اسماعيل" && expected == "اسمعيل") ||
            (spoken == "اسحاق" && expected == "اسحق") ||
            (spoken == "هارون" && expected == "هرون") ||
            (spoken == "داوود" && expected == "داود") ||
            (spoken == "الربا" && expected == "الربوا") ||
            (spoken == "الغداة" && expected == "الغدوة")
        ) return true

        // Strictly distinguish similar-looking particles/words like (إن) vs (إنما) vs (وإنما)
        if ((spoken == "ان" && expected.contains("ما")) || (expected == "ان" && spoken.contains("ما"))) {
            return false
        }
        if (verificationLevel != VerificationLevel.LENIENT_WORDS &&
            (spoken.startsWith('و') != expected.startsWith('و')) &&
            ((spoken.length > 2 && spoken.drop(1) == expected) || (expected.length > 2 && expected.drop(1) == spoken))
        ) {
            return false
        }

        if (spoken.length >= 3 && expected.length >= 3 && abs(spoken.length - expected.length) <= 1) {
            if (expected.contains(spoken) || spoken.contains(expected)) {
                val ratio = min(spoken.length, expected.length).toFloat() /
                    max(spoken.length, expected.length).toFloat()
                if (ratio >= 0.80f) return true
            }
        }

        // Tanween heard as trailing noon (e.g., حكيم -> حكيمن)
        if (verificationLevel != VerificationLevel.STRICT_TAJWEED &&
            spoken.endsWith('ن') && spoken.length > 2 && spoken.dropLast(1) == expected
        ) return true

        // Gentle length-adaptive threshold: slightly firmer on tiny 1-2 char particles,
        // slightly more forgiving on long words (6+ chars), always capped inside [0.45f, 0.74f]
        val adaptiveThreshold = when {
            expected.length <= 2 && verificationLevel != VerificationLevel.LENIENT_WORDS ->
                max(threshold, 0.60f).coerceIn(0.45f, 0.74f)
            expected.length >= 6 ->
                (threshold - 0.04f).coerceIn(0.45f, 0.72f)
            else ->
                threshold.coerceIn(0.45f, 0.74f)
        }

        if (verificationLevel == VerificationLevel.LENIENT_WORDS) {
            val lSpoken = lenientPhonetic(spoken)
            val lExpected = lenientPhonetic(expected)
            if (lSpoken == lExpected) return true
            if (similarity(lSpoken, lExpected) >= adaptiveThreshold) return true
        }

        if (verificationLevel != VerificationLevel.STRICT_TAJWEED) {
            val tSpoken = tajweedPhonetic(spoken)
            val tExpected = tajweedPhonetic(expected)
            if (tSpoken == tExpected) return true
            if (similarity(tSpoken, tExpected) >= adaptiveThreshold) return true
        }

        return similarity(spoken, expected) >= adaptiveThreshold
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
        if (a == b || ArabicNormalizer.areWordsEquivalent(a, b)) return 1f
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
