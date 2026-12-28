package com.qurani.app.viewmodel

import com.qurani.app.data.local.ArabicNormalizer

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.qurani.app.data.local.AyahNoteEntity
import com.qurani.app.data.local.AyahWeakAreaEntity
import com.qurani.app.data.local.BookmarkEntity
import com.qurani.app.data.local.CustomTextEntity
import com.qurani.app.data.local.QuraniDatabase
import com.qurani.app.data.local.QuranRepository
import com.qurani.app.data.local.RecitationRecorder
import com.qurani.app.data.local.RecitationSessionEntity
import com.qurani.app.data.local.SettingsDataStore
import com.qurani.app.data.local.WordMatcher
import com.qurani.app.data.model.AppLanguage
import com.qurani.app.data.model.Ayah
import com.qurani.app.data.local.FontPackManager
import com.qurani.app.data.local.QcfFontPackState
import com.qurani.app.data.model.HifzErrorPolicy
import com.qurani.app.data.model.VerificationLevel
import com.qurani.app.data.model.WordTrackingMode
import com.qurani.app.data.model.HifzMistakeRecord
import com.qurani.app.data.model.HifzRangeSegment
import com.qurani.app.data.model.HifzRangeSession
import com.qurani.app.data.model.RecitationHistoryRecord
import com.qurani.app.data.model.MistakeAlert
import com.qurani.app.data.model.MushafFontStyle
import com.qurani.app.data.model.PageTheme
import com.qurani.app.data.model.QuranPage
import com.qurani.app.data.model.ReadingCursorStyle
import com.qurani.app.data.model.ReadingMode
import com.qurani.app.data.model.RecitationSettings
import com.qurani.app.data.model.Surah
import com.qurani.app.data.model.TextTone
import com.qurani.app.voice.DailyReminderWorker
import com.qurani.app.voice.AVAILABLE_RECITERS
import com.qurani.app.voice.OfflineAudioPlayer
import com.qurani.app.voice.OnlineReciterCatalog
import com.qurani.app.voice.ReciterInfo
import com.qurani.app.voice.SherpaRecitationEngine
import com.qurani.app.voice.SurahAudioDownloader
import com.qurani.app.voice.AVAILABLE_VOICE_PACKS
import com.qurani.app.voice.VoiceEngineState
import com.qurani.app.voice.VoiceEngineType
import com.qurani.app.voice.VoicePackDownloader
import com.qurani.app.voice.VoicePackProgress
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class QuraniViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = QuranRepository(application)
    private val settingsStore = SettingsDataStore(application)
    private val db = QuraniDatabase.getInstance(application)
    private val speechEngine = SherpaRecitationEngine(application)
    private val audioPlayer = OfflineAudioPlayer(application)
    private val audioDownloader = SurahAudioDownloader(application)
    private val voicePackDownloader = VoicePackDownloader(application)
    private val fontPackManager = FontPackManager(application)
    private val recitationRecorder = RecitationRecorder(application)
    private val matcher = WordMatcher(lookaheadWindow = 8)

    val settings: StateFlow<RecitationSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RecitationSettings())

    val customTexts: StateFlow<List<CustomTextEntity>> = db.customTextDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<RecitationSessionEntity>> = db.recitationStatsDao().observeSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weakAreas: StateFlow<List<AyahWeakAreaEntity>> = db.ayahWeakAreaDao().observeWeakAreas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recitationHistory: StateFlow<List<RecitationHistoryRecord>> = settingsStore.recitationHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarks: StateFlow<List<BookmarkEntity>> = db.bookmarkDao().observeBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ayahNotes: StateFlow<List<AyahNoteEntity>> = db.ayahNoteDao().observeNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val voiceState: StateFlow<VoiceEngineState> = speechEngine.state
    val voiceEngineDiagnostics: StateFlow<String> = speechEngine.engineDiagnostics
    val voiceEngineErrorDetail: StateFlow<String?> = speechEngine.lastErrorDetail
    val playingSurah: StateFlow<Int?> = audioPlayer.playingSurah
    val playingReciterId: StateFlow<String> = audioPlayer.playingReciterId
    val audioIsPaused: StateFlow<Boolean> = audioPlayer.isPaused
    val audioPositionMs: StateFlow<Long> = audioPlayer.playbackPositionMs
    val audioDurationMs: StateFlow<Long> = audioPlayer.playbackDurationMs
    val downloadingProgress: StateFlow<Map<Int, Float>> = audioDownloader.downloadingProgress
    val audioDownloadedTick: StateFlow<Int> = audioDownloader.downloadedTick
    val audioDownloadError: StateFlow<String?> = audioDownloader.lastError
    val voicePackStates: StateFlow<Map<String, VoicePackProgress>> = voicePackDownloader.packStates
    val voicePackInstalledTick: StateFlow<Int> = voicePackDownloader.installedTick
    val voicePackDownloadError: StateFlow<String?> = voicePackDownloader.lastError
    val qcfFontPackState: StateFlow<QcfFontPackState> = fontPackManager.state

    private val _surahs = MutableStateFlow<List<Surah>>(emptyList())
    val surahs: StateFlow<List<Surah>> = _surahs.asStateFlow()

    private val _pages = MutableStateFlow<List<QuranPage>>(emptyList())
    val pages: StateFlow<List<QuranPage>> = _pages.asStateFlow()

    private val _currentPageNumber = MutableStateFlow(1)
    val currentPageNumber: StateFlow<Int> = _currentPageNumber.asStateFlow()

    private val _activeWordGlobalIndex = MutableStateFlow(-1)
    val activeWordGlobalIndex: StateFlow<Int> = _activeWordGlobalIndex.asStateFlow()

    private val _missedWordIndices = MutableStateFlow<Set<Int>>(emptySet())
    val missedWordIndices: StateFlow<Set<Int>> = _missedWordIndices.asStateFlow()

    private val _revealedHifzIndices = MutableStateFlow<Set<Int>>(emptySet())
    val revealedHifzIndices: StateFlow<Set<Int>> = _revealedHifzIndices.asStateFlow()

    private val _lastHeardText = MutableStateFlow("")
    val lastHeardText: StateFlow<String> = _lastHeardText.asStateFlow()

    private val _mistakeAlert = MutableStateFlow<MistakeAlert?>(null)
    val mistakeAlert: StateFlow<MistakeAlert?> = _mistakeAlert.asStateFlow()

    private val _hifzRangeSession = MutableStateFlow<HifzRangeSession?>(null)
    val hifzRangeSession: StateFlow<HifzRangeSession?> = _hifzRangeSession.asStateFlow()

    private val _isAutoLockedSurah = MutableStateFlow(false)
    val isAutoLockedSurah: StateFlow<Boolean> = _isAutoLockedSurah.asStateFlow()

    private val _hintFirstLetter = MutableStateFlow<String?>(null)
    val hintFirstLetter: StateFlow<String?> = _hintFirstLetter.asStateFlow()

    private val _pendingScrollToSurah = MutableStateFlow<Int?>(null)
    val pendingScrollToSurah: StateFlow<Int?> = _pendingScrollToSurah.asStateFlow()

    private val _isVoiceSearchMode = MutableStateFlow(false)
    val isVoiceSearchMode: StateFlow<Boolean> = _isVoiceSearchMode.asStateFlow()

    private val _voiceSearchQuery = MutableStateFlow("")
    val voiceSearchQuery: StateFlow<String> = _voiceSearchQuery.asStateFlow()

    private val _voiceSearchResults = MutableStateFlow<List<Ayah>>(emptyList())
    val voiceSearchResults: StateFlow<List<Ayah>> = _voiceSearchResults.asStateFlow()

    private var autoLockSurahCandidate: Int = -1
    private var autoLockConsecutiveHits: Int = 0
    private var maxReachedHifzIndex: Int = -1
    private var pendingMistakeIndex: Int = -1
    private var pendingMistakeHits: Int = 0
    private var pendingMistakeTimeMs: Long = 0L
    private var pendingMistakeFirstTimeMs: Long = 0L
    private var lastAlertedMistakeWordIdx: Int = -1
    private var lastAlertedMistakeTimeMs: Long = 0L
    private var mistakeAutoHideJob: Job? = null

    private val _searchResults = MutableStateFlow<List<Ayah>>(emptyList())
    val searchResults: StateFlow<List<Ayah>> = _searchResults.asStateFlow()

    private var sessionStartMillis: Long = 0L
    private var sessionStartWordIndex: Int = 0

    init {
        viewModelScope.launch {
            var prevHifzHide: Boolean? = null
            settings.map { it.hifzHideMode }.distinctUntilChanged().collect { hideMode ->
                if (prevHifzHide != null && prevHifzHide != hideMode) {
                    _revealedHifzIndices.value = emptySet()
                    _hintFirstLetter.value = null
                    maxReachedHifzIndex = _activeWordGlobalIndex.value
                }
                prevHifzHide = hideMode
            }
        }
        viewModelScope.launch {
            repository.loadIfNeeded()
            _surahs.value = repository.getSurahs()
            _pages.value = repository.getPagesList()
            val savedPage = settings.value.lastPage.coerceIn(1, (_pages.value.size).coerceAtLeast(1))
            _currentPageNumber.value = savedPage
            initActiveVoicePack(settings.value.activeVoicePackId)
        }

        viewModelScope.launch {
            settings.collectLatest { cfg ->
                audioPlayer.setSpeed(cfg.audioSpeed)
                audioPlayer.setLoop(cfg.audioLoop)
            }
        }

        viewModelScope.launch {
            speechEngine.partialTranscript.collect { spoken ->
                if (spoken.isBlank()) return@collect
                if (_isVoiceSearchMode.value || _voiceSearchResults.value.isNotEmpty()) {
                    _voiceSearchQuery.value = spoken
                    val qWords = ArabicNormalizer.tokenizeForComparison(spoken)
                    if (qWords.size >= 2) {
                        val found = repository.search(spoken, limit = 6)
                        if (found.isNotEmpty()) {
                            _voiceSearchResults.value = found
                        }
                        val activeCandidates = _voiceSearchResults.value
                        val distinctSurahs = activeCandidates.map { it.surahNumber }.distinct()
                        if (qWords.size >= 4 && distinctSurahs.size == 1 && activeCandidates.isNotEmpty()) {
                            val targetAyah = activeCandidates.first()
                            val firstWordIdx = targetAyah.words.firstOrNull()?.globalIndex ?: -1
                            _currentPageNumber.value = targetAyah.page
                            if (firstWordIdx >= 0) {
                                _activeWordGlobalIndex.value = firstWordIdx
                                maxReachedHifzIndex = firstWordIdx
                                if (settings.value.hifzHideMode) {
                                    _revealedHifzIndices.value = (0 until firstWordIdx).toSet()
                                }
                            }
                            pendingMistakeIndex = -1
                            pendingMistakeHits = 0
                            pendingMistakeFirstTimeMs = 0L
                            pendingMistakeTimeMs = 0L
                            _mistakeAlert.value = null
                            if (settings.value.autoLockSurahEnabled) {
                                _isAutoLockedSurah.value = true
                            }
                            _lastHeardText.value = ""
                            _isVoiceSearchMode.value = false
                            _voiceSearchResults.value = emptyList()
                            _voiceSearchQuery.value = ""
                        }
                    }
                    return@collect
                }
                _lastHeardText.value = spoken
                val tokens = repository.getAllTokens()
                if (tokens.isEmpty()) return@collect

                val visiblePage = _currentPageNumber.value
                val activeTok = _activeWordGlobalIndex.value.let { idx ->
                    if (idx >= 0) tokens.getOrNull(idx) else null
                }
                val currentIdx = if (activeTok != null && activeTok.pageNumber == visiblePage) {
                    activeTok.globalIndex
                } else {
                    repository.getPage(visiblePage)?.ayahs?.firstOrNull()?.words?.firstOrNull()?.globalIndex ?: 0
                }

                val currentTok = tokens.getOrNull(currentIdx)
                if (currentTok != null && currentTok.surahNumber != 1 && currentTok.surahNumber != 9 && currentTok.ayahNumber == 1) {
                    val spokenWordsCheck = ArabicNormalizer.tokenizeForComparison(spoken)
                    val bismillahSet = setOf("بسم", "الله", "الرحمن", "الرحيم")
                    if (spokenWordsCheck.isNotEmpty() && spokenWordsCheck.all { it in bismillahSet }) {
                        mistakeAutoHideJob?.cancel()
                        _mistakeAlert.value = null
                        return@collect
                    }
                }

                val cfg = settings.value
                val curTok = tokens.getOrNull(currentIdx)
                val isAtSurahBoundary = curTok != null && (
                    tokens.getOrNull(currentIdx + 1)?.surahNumber != curTok.surahNumber ||
                        tokens.getOrNull(currentIdx + 2)?.surahNumber != curTok.surahNumber ||
                        tokens.getOrNull(currentIdx + 3)?.surahNumber != curTok.surahNumber
                    )
                val rawLockSurah = cfg.lockSurahNoJump || _isAutoLockedSurah.value
                val effectiveLockSurah = if (rawLockSurah && cfg.autoAdvanceOnSurahEnd && isAtSurahBoundary) false else rawLockSurah
                val effectiveStrictHoldOnly = cfg.hifzHideMode && cfg.hifzErrorPolicy == HifzErrorPolicy.STRICT_HOLD
                val effectiveStrictHoldBacktrack = cfg.hifzHideMode && cfg.hifzErrorPolicy == HifzErrorPolicy.STRICT_HOLD_BACKTRACK
                val effectiveStrictHifz = effectiveStrictHoldOnly || effectiveStrictHoldBacktrack
                val effectiveAccurateHifz = cfg.hifzHideMode && cfg.hifzErrorPolicy == HifzErrorPolicy.ACCURATE_COUNT
                val effectiveSmartBacktrack = cfg.smartBacktrackEnabled && !effectiveStrictHoldOnly
                val effectiveVerification = cfg.verificationLevel
                val effectiveStayInAyah = when (cfg.wordTrackingMode) {
                    WordTrackingMode.WORD_BY_WORD -> true
                    WordTrackingMode.FORWARD_PRIORITY -> cfg.stayInAyahContext
                    WordTrackingMode.FREE -> false
                }
                val effectivePrioritizeForward = when (cfg.wordTrackingMode) {
                    WordTrackingMode.WORD_BY_WORD -> true
                    WordTrackingMode.FORWARD_PRIORITY -> cfg.prioritizeForwardProgress
                    WordTrackingMode.FREE -> false
                }
                val result = matcher.matchStreaming(
                    spokenRaw = spoken,
                    tokens = tokens,
                    currentIndex = currentIdx,
                    currentPageNumber = visiblePage,
                    sensitivityThreshold = cfg.trackingSensitivity,
                    lockSurahNoJump = effectiveLockSurah,
                    strictHifzMode = effectiveStrictHifz,
                    maxReachedHifzIndex = maxReachedHifzIndex,
                    verificationLevel = effectiveVerification,
                    stayInAyahContext = effectiveStayInAyah,
                    prioritizeForwardProgress = effectivePrioritizeForward,
                    strictWordByWord = cfg.wordTrackingMode == WordTrackingMode.WORD_BY_WORD,
                    smartBacktrackEnabled = effectiveSmartBacktrack,
                    mutashabihatStrictGuard = cfg.mutashabihatStrictGuard
                )

                if (result.matchedIndex != currentIdx || result.mistakeAlert == null) {
                    mistakeAutoHideJob?.cancel()
                    _mistakeAlert.value = null
                    if (result.matchedIndex != currentIdx) {
                        _hintFirstLetter.value = null
                        pendingMistakeIndex = -1
                        pendingMistakeHits = 0
                        pendingMistakeFirstTimeMs = 0L
                        lastAlertedMistakeWordIdx = -1
                    }
                }
                if (effectiveStrictHifz && result.matchedIndex > maxReachedHifzIndex) {
                    maxReachedHifzIndex = result.matchedIndex
                }

                // Auto-Lock Surah after 4 consecutive matched words in the same Surah
                if (result.matchedIndex != currentIdx && !cfg.lockSurahNoJump && cfg.autoLockSurahEnabled && !_isAutoLockedSurah.value) {
                    val matchedTok = tokens.getOrNull(result.matchedIndex)
                    if (matchedTok != null) {
                        if (matchedTok.surahNumber == autoLockSurahCandidate) {
                            autoLockConsecutiveHits++
                        } else {
                            autoLockSurahCandidate = matchedTok.surahNumber
                            autoLockConsecutiveHits = 1
                        }
                        if (autoLockConsecutiveHits >= 6) {
                            _isAutoLockedSurah.value = true
                        }
                    }
                }

                if (result.mistakeAlert != null) {
                    val nowMs = System.currentTimeMillis()
                    if (pendingMistakeIndex == result.mistakeAlert.wordGlobalIndex && (nowMs - pendingMistakeTimeMs) <= 2600L) {
                        if (nowMs - pendingMistakeTimeMs >= 320L) {
                            pendingMistakeHits++
                            pendingMistakeTimeMs = nowMs
                        }
                    } else {
                        pendingMistakeIndex = result.mistakeAlert.wordGlobalIndex
                        pendingMistakeHits = 1
                        pendingMistakeFirstTimeMs = nowMs
                        pendingMistakeTimeMs = nowMs
                    }
                    val mistakeHeldMs = nowMs - pendingMistakeFirstTimeMs

                    // Show mistake alert & haptic BEFORE auto-skipping in ACCURATE_COUNT so the user never misses feedback
                    if (!effectiveStrictHifz && ((effectiveAccurateHifz && pendingMistakeHits >= 4 && mistakeHeldMs >= 1400L) || (cfg.autoSkipMinorMistakes && pendingMistakeHits >= 5 && mistakeHeldMs >= 1700L))) {
                        val skipIdx = result.mistakeAlert.wordGlobalIndex.coerceIn(0, tokens.lastIndex)
                        val skipTok = tokens[skipIdx]
                        _activeWordGlobalIndex.value = skipIdx
                        if (cfg.hifzHideMode) {
                            _revealedHifzIndices.value = _revealedHifzIndices.value + skipIdx
                        }
                        if (cfg.showMistakes) {
                            _missedWordIndices.value = _missedWordIndices.value + skipIdx
                        }
                        if (effectiveStrictHifz && skipIdx > maxReachedHifzIndex) {
                            maxReachedHifzIndex = skipIdx
                        }
                        _mistakeAlert.value = null
                        pendingMistakeHits = 0
                        pendingMistakeIndex = -1
                        pendingMistakeFirstTimeMs = 0L
                        if (cfg.followRecitation && skipTok.pageNumber != _currentPageNumber.value) {
                            _currentPageNumber.value = skipTok.pageNumber
                        }
                    } else if (cfg.errorAlertEnabled && pendingMistakeHits >= 2 && mistakeHeldMs >= 600L) {
                        val sameWordCooldown = lastAlertedMistakeWordIdx == result.mistakeAlert.wordGlobalIndex &&
                            (nowMs - lastAlertedMistakeTimeMs) < 2200L
                        if (!sameWordCooldown) {
                            lastAlertedMistakeWordIdx = result.mistakeAlert.wordGlobalIndex
                            lastAlertedMistakeTimeMs = nowMs
                            if (cfg.errorHapticEnabled) {
                                triggerErrorHaptic()
                            }
                        }
                        _mistakeAlert.value = result.mistakeAlert.copy(isHifzMasked = effectiveStrictHifz)
                        mistakeAutoHideJob?.cancel()
                        mistakeAutoHideJob = viewModelScope.launch {
                            delay(2400L)
                            _mistakeAlert.value = null
                        }
                        _hifzRangeSession.value?.let { rng ->
                            if (!rng.completed) {
                                val rec = HifzMistakeRecord(
                                    surahNumber = result.mistakeAlert.surahNumber,
                                    ayahNumber = result.mistakeAlert.ayahNumber,
                                    expectedWord = result.mistakeAlert.expectedWord,
                                    spokenWord = result.mistakeAlert.spokenWord,
                                    reasonAr = "إبدال كلمة أو خطأ في النطق / التشكيل",
                                    reasonEn = "Word mismatch or pronunciation / Tashkeel error"
                                )
                                val dup = rng.mistakes.any {
                                    it.ayahNumber == rec.ayahNumber &&
                                        it.expectedWord == rec.expectedWord &&
                                        it.spokenWord == rec.spokenWord
                                }
                                if (!dup) {
                                    runCatching {
                                        recitationRecorder.addMistakeStamp(
                                            surahNumber = result.mistakeAlert.surahNumber,
                                            ayahNumber = result.mistakeAlert.ayahNumber,
                                            expectedWord = result.mistakeAlert.expectedWord,
                                            spokenWord = result.mistakeAlert.spokenWord
                                        )
                                    }
                                    _hifzRangeSession.value = rng.copy(
                                        mistakesCount = rng.mistakesCount + 1,
                                        mistakes = rng.mistakes + rec
                                    )
                                }
                            }
                        }
                    }
                }

                if (result.matchedIndex > currentIdx) {
                    speechEngine.trimConsumedAudio()
                }
                _activeWordGlobalIndex.value = result.matchedIndex
                val finishedTok = tokens.getOrNull(result.matchedIndex)
                val nextPageFirstTok = tokens.getOrNull(result.matchedIndex + 1)
                val activeRng = _hifzRangeSession.value
                val nextWithinRng = activeRng == null || nextPageFirstTok == null || nextPageFirstTok.globalIndex <= activeRng.endGlobalWordIndex
                val twoAheadTok = tokens.getOrNull(result.matchedIndex + 2)
                if (finishedTok != null && twoAheadTok != null &&
                    twoAheadTok.pageNumber == finishedTok.pageNumber + 1 &&
                    finishedTok.pageNumber == _currentPageNumber.value
                ) {
                    // Flush decoder immediately on the second-to-last word so the last word of the page never lags
                    speechEngine.requestImmediateFlush()
                }
                if (finishedTok != null && nextPageFirstTok != null &&
                    nextPageFirstTok.pageNumber == finishedTok.pageNumber + 1 &&
                    finishedTok.pageNumber == _currentPageNumber.value &&
                    nextWithinRng
                ) {
                    _currentPageNumber.value = nextPageFirstTok.pageNumber
                }
                if (cfg.hifzHideMode) {
                    val canReveal = !effectiveStrictHifz ||
                        (result.matchedIndex >= currentIdx && result.matchedIndex <= currentIdx + 2)
                    if (canReveal) {
                        // Reveal ONLY the word actually matched by speech — never unmask unspoken adjacent/gap words
                        _revealedHifzIndices.value = _revealedHifzIndices.value + result.matchedIndex
                    }
                }
                val meaningfulMissed = result.missedIndices.filter { mIdx ->
                    val normLen = tokens.getOrNull(mIdx)?.normalizedText?.length ?: 0
                    normLen >= 2
                }.toSet()
                if (meaningfulMissed.isNotEmpty() && cfg.hifzErrorPolicy != HifzErrorPolicy.FREE_FLOW) {
                    _missedWordIndices.value = _missedWordIndices.value + meaningfulMissed
                }

                _hifzRangeSession.value?.let { rng ->
                    if (!rng.completed) {
                        val newRecords = if (meaningfulMissed.isNotEmpty()) {
                            meaningfulMissed.mapNotNull { mIdx ->
                                tokens.getOrNull(mIdx)?.let { tok ->
                                    HifzMistakeRecord(
                                        surahNumber = tok.surahNumber,
                                        ayahNumber = tok.ayahNumber,
                                        expectedWord = tok.originalText,
                                        spokenWord = "—",
                                        reasonAr = "تجاوز أو نسيان كلمة أثناء التسميع",
                                        reasonEn = "Skipped or forgotten word during recitation"
                                    )
                                }
                            }
                        } else emptyList()
                        val updatedMistakes = rng.mistakes + newRecords
                        val updatedMistakesCount = rng.mistakesCount + newRecords.size
                        val reachedEndOfSeg = result.matchedIndex >= rng.endGlobalWordIndex
                        val nextSegIdx = rng.currentSegmentIndex + 1
                        if (reachedEndOfSeg && nextSegIdx < rng.segments.size) {
                            val nextSeg = rng.segments[nextSegIdx]
                            val nextStartTok = tokens.getOrNull(nextSeg.startGlobalWordIndex)
                            if (nextStartTok != null) {
                                _currentPageNumber.value = nextStartTok.pageNumber
                            }
                            _pendingScrollToSurah.value = nextSeg.surahNumber
                            _activeWordGlobalIndex.value = nextSeg.startGlobalWordIndex
                            maxReachedHifzIndex = nextSeg.startGlobalWordIndex
                            pendingMistakeIndex = -1
                            pendingMistakeHits = 0
                            pendingMistakeFirstTimeMs = 0L
                            speechEngine.trimConsumedAudio()
                            _hifzRangeSession.value = rng.copy(
                                surahNumber = nextSeg.surahNumber,
                                surahNameAr = nextSeg.surahNameAr,
                                surahNameEn = nextSeg.surahNameEn,
                                startAyah = nextSeg.startAyah,
                                endAyah = nextSeg.endAyah,
                                startGlobalWordIndex = nextSeg.startGlobalWordIndex,
                                endGlobalWordIndex = nextSeg.endGlobalWordIndex,
                                currentSegmentIndex = nextSegIdx,
                                mistakesCount = updatedMistakesCount,
                                mistakes = updatedMistakes
                            )
                        } else {
                            val completedNow = reachedEndOfSeg
                            val updatedSession = rng.copy(
                                completed = completedNow,
                                mistakesCount = updatedMistakesCount,
                                mistakes = updatedMistakes
                            )
                            _hifzRangeSession.value = updatedSession
                            if (completedNow) {
                                saveSessionToHistory(updatedSession)
                                stopRecitation()
                            }
                        }
                    }
                }
                if (meaningfulMissed.isNotEmpty() && cfg.showMistakes) {
                    _missedWordIndices.value = _missedWordIndices.value + meaningfulMissed
                    val firstMissed = tokens.getOrNull(meaningfulMissed.first())
                    if (firstMissed != null) {
                        val key = "${firstMissed.surahNumber}:${firstMissed.ayahNumber}"
                        val existingCount = weakAreas.value.firstOrNull { it.ayahKey == key }?.mistakeCount ?: 0
                        viewModelScope.launch {
                            db.ayahWeakAreaDao().upsert(
                                AyahWeakAreaEntity(
                                    ayahKey = key,
                                    surahNumber = firstMissed.surahNumber,
                                    ayahNumber = firstMissed.ayahNumber,
                                    pageNumber = firstMissed.pageNumber,
                                    mistakeCount = existingCount + 1,
                                    nextReviewMillis = System.currentTimeMillis() + 86_400_000L
                                )
                            )
                        }
                    }
                }
                if (cfg.followRecitation && result.jumpedToPage != null) {
                    if (result.jumpedToPage != _currentPageNumber.value) {
                        _currentPageNumber.value = result.jumpedToPage
                    }
                    val tok = tokens.getOrNull(result.matchedIndex)
                    if (tok != null) {
                        viewModelScope.launch {
                            settingsStore.update {
                                it.copy(lastSurah = tok.surahNumber, lastAyah = tok.ayahNumber, lastPage = tok.pageNumber)
                            }
                        }
                    }
                }
            }
        }
    }

    fun dismissMistakeAlert() {
        _mistakeAlert.value = null
    }

    fun selectPage(pageNumber: Int) {
        val maxPage = (_pages.value.size).coerceAtLeast(1)
        val clamped = pageNumber.coerceIn(1, maxPage)
        _currentPageNumber.value = clamped
        _mistakeAlert.value = null

        val activeIdx = _activeWordGlobalIndex.value
        if (activeIdx >= 0) {
            val activeTok = repository.getAllTokens().getOrNull(activeIdx)
            if (activeTok != null && activeTok.pageNumber != clamped) {
                _activeWordGlobalIndex.value = -1
            }
        }

        val page = repository.getPage(clamped)
        val firstAyah = page?.ayahs?.firstOrNull()
        if (firstAyah != null) {
            viewModelScope.launch {
                settingsStore.update {
                    it.copy(
                        lastPage = clamped,
                        lastSurah = firstAyah.surahNumber,
                        lastAyah = firstAyah.numberInSurah
                    )
                }
            }
        }
    }

    fun jumpToSurah(surahNumber: Int) {
        val page = repository.getSurahStartPage(surahNumber)
        _pendingScrollToSurah.value = surahNumber
        selectPage(page)
    }

    fun clearPendingScrollToSurah() {
        _pendingScrollToSurah.value = null
    }

    fun startVoiceSearch() {
        _isVoiceSearchMode.value = true
        _voiceSearchQuery.value = ""
        _voiceSearchResults.value = emptyList()
        val cfg = settings.value
        val pack = AVAILABLE_VOICE_PACKS.firstOrNull { it.id == cfg.activeVoicePackId }
            ?: AVAILABLE_VOICE_PACKS.first()
        val packDir = if (pack.isBuiltIn) null else voicePackDownloader.getPackDir(pack.id)
        speechEngine.startListening(
            packId = pack.id,
            packDir = packDir,
            engineType = pack.engineType,
            noiseSuppressionEnabled = cfg.noiseSuppressionEnabled,
            fastResponseMode = cfg.fastResponseMode,
            recitationPace = cfg.recitationPace,
            autoCalibrateMicSensitivity = cfg.autoCalibrateMicSensitivity,
            quietVoiceModeEnabled = cfg.quietVoiceModeEnabled,
            sileroVadEnabled = cfg.sileroVadEnabled
        )
    }

    fun stopVoiceSearchAndResolve() {
        if (!_isVoiceSearchMode.value) return
        _isVoiceSearchMode.value = false
        val q = _voiceSearchQuery.value.trim()
        if (q.isNotBlank()) {
            val found = repository.search(q, limit = 6)
            _voiceSearchResults.value = found
            if (found.isEmpty()) {
                speechEngine.stopListening()
            }
        } else {
            speechEngine.stopListening()
        }
    }

    fun dismissVoiceSearchResults() {
        _voiceSearchResults.value = emptyList()
        _voiceSearchQuery.value = ""
        if (!_isVoiceSearchMode.value && voiceState.value is VoiceEngineState.Listening) {
            speechEngine.stopListening()
        }
    }

    fun testVoicePack(packId: String) {
        val pack = AVAILABLE_VOICE_PACKS.firstOrNull { it.id == packId } ?: return
        val packDir = if (pack.isBuiltIn) null else voicePackDownloader.getPackDir(pack.id)
        speechEngine.initModel(
            packId = pack.id,
            packDir = packDir,
            engineType = pack.engineType
        )
    }

    fun jumpToJuz(juzNumber: Int) {
        val page = repository.getJuzStartPage(juzNumber)
        selectPage(page)
    }

    fun startHifzRangeDrill(
        surahNumber: Int,
        startAyah: Int,
        endAyah: Int = startAyah,
        maskWords: Boolean = true
    ) {
        val surah = _surahs.value.firstOrNull { it.number == surahNumber } ?: return
        val safeStart = startAyah.coerceIn(1, surah.ayahs.size.coerceAtLeast(1))
        val safeEnd = endAyah.coerceIn(safeStart, surah.ayahs.size.coerceAtLeast(safeStart))
        val startAyahObj = surah.ayahs.firstOrNull { it.numberInSurah == safeStart } ?: surah.ayahs.firstOrNull() ?: return
        val endAyahObj = surah.ayahs.firstOrNull { it.numberInSurah == safeEnd } ?: startAyahObj
        val firstWordIdx = startAyahObj.words.firstOrNull()?.globalIndex ?: -1
        val lastWordIdx = endAyahObj.words.lastOrNull()?.globalIndex ?: firstWordIdx
        val totalWords = surah.ayahs
            .filter { it.numberInSurah in safeStart..safeEnd }
            .sumOf { it.words.size }
            .coerceAtLeast(1)

        _currentPageNumber.value = startAyahObj.page
        _activeWordGlobalIndex.value = firstWordIdx
        maxReachedHifzIndex = firstWordIdx
        _revealedHifzIndices.value = emptySet()
        _missedWordIndices.value = emptySet()
        _mistakeAlert.value = null
        _hifzRangeSession.value = HifzRangeSession(
            surahNumber = surahNumber,
            surahNameAr = surah.nameAr,
            surahNameEn = surah.nameEn,
            startAyah = safeStart,
            endAyah = safeEnd,
            startGlobalWordIndex = firstWordIdx,
            endGlobalWordIndex = lastWordIdx,
            totalWords = totalWords
        )
        updateSettings {
            it.copy(
                lastSurah = surahNumber,
                lastAyah = startAyahObj.numberInSurah,
                lastPage = startAyahObj.page
            )
        }
    }

    private fun saveSessionToHistory(session: HifzRangeSession) {
        val total = session.totalWords.coerceAtLeast(1)
        val accuracy = (((total - session.mistakesCount).coerceAtLeast(0).toFloat() / total.toFloat()) * 100f)
            .toInt().coerceIn(0, 100)
        val titleAr = if (session.segments.size > 1) {
            session.segments.joinToString(" + ") { "${it.surahNameAr} (${it.startAyah}-${it.endAyah})" }
        } else {
            "${session.surahNameAr} (${session.startAyah}-${session.endAyah})"
        }
        val titleEn = if (session.segments.size > 1) {
            session.segments.joinToString(" + ") { "${it.surahNameEn} (${it.startAyah}-${it.endAyah})" }
        } else {
            "${session.surahNameEn} (${session.startAyah}-${session.endAyah})"
        }
        val record = RecitationHistoryRecord(
            id = System.currentTimeMillis().toString(),
            timestampMillis = System.currentTimeMillis(),
            titleAr = titleAr,
            titleEn = titleEn,
            totalWords = total,
            mistakesCount = session.mistakesCount,
            accuracyPercent = accuracy,
            mistakes = session.mistakes
        )
        viewModelScope.launch {
            settingsStore.saveRecitationHistoryRecord(record)
        }
    }

    fun clearRecitationHistory() {
        viewModelScope.launch {
            settingsStore.clearRecitationHistory()
        }
    }

    fun startMultiHifzRangeDrill(
        segmentSpecs: List<Triple<Int, Int, Int>>,
        maskWords: Boolean = true
    ) {
        if (segmentSpecs.isEmpty()) return
        if (segmentSpecs.size == 1) {
            val (s, a1, a2) = segmentSpecs.first()
            startHifzRangeDrill(s, a1, a2, maskWords)
            return
        }
        val builtSegments = segmentSpecs.mapNotNull { (surahNum, sAyah, eAyah) ->
            val surah = _surahs.value.firstOrNull { it.number == surahNum } ?: return@mapNotNull null
            val safeStart = sAyah.coerceIn(1, surah.ayahs.size.coerceAtLeast(1))
            val safeEnd = eAyah.coerceIn(safeStart, surah.ayahs.size.coerceAtLeast(safeStart))
            val startAyahObj = surah.ayahs.firstOrNull { it.numberInSurah == safeStart } ?: return@mapNotNull null
            val endAyahObj = surah.ayahs.firstOrNull { it.numberInSurah == safeEnd } ?: startAyahObj
            val firstIdx = startAyahObj.words.firstOrNull()?.globalIndex ?: -1
            val lastIdx = endAyahObj.words.lastOrNull()?.globalIndex ?: firstIdx
            val wordsCount = surah.ayahs.filter { it.numberInSurah in safeStart..safeEnd }.sumOf { it.words.size }.coerceAtLeast(1)
            HifzRangeSegment(
                surahNumber = surahNum,
                surahNameAr = surah.nameAr,
                surahNameEn = surah.nameEn,
                startAyah = safeStart,
                endAyah = safeEnd,
                startGlobalWordIndex = firstIdx,
                endGlobalWordIndex = lastIdx,
                totalWords = wordsCount
            )
        }
        if (builtSegments.isEmpty()) return
        val first = builtSegments.first()
        val firstAyahPage = _surahs.value.firstOrNull { it.number == first.surahNumber }
            ?.ayahs?.firstOrNull { it.numberInSurah == first.startAyah }?.page ?: 1
        _currentPageNumber.value = firstAyahPage
        _activeWordGlobalIndex.value = first.startGlobalWordIndex
        maxReachedHifzIndex = first.startGlobalWordIndex
        _revealedHifzIndices.value = emptySet()
        _missedWordIndices.value = emptySet()
        _mistakeAlert.value = null
        _hifzRangeSession.value = HifzRangeSession(
            surahNumber = first.surahNumber,
            surahNameAr = first.surahNameAr,
            surahNameEn = first.surahNameEn,
            startAyah = first.startAyah,
            endAyah = first.endAyah,
            startGlobalWordIndex = first.startGlobalWordIndex,
            endGlobalWordIndex = first.endGlobalWordIndex,
            totalWords = builtSegments.sumOf { it.totalWords }.coerceAtLeast(1),
            segments = builtSegments,
            currentSegmentIndex = 0
        )
        updateSettings {
            it.copy(
                hifzHideMode = maskWords,
                lastSurah = first.surahNumber,
                lastAyah = first.startAyah,
                lastPage = firstAyahPage
            )
        }
    }

    fun repeatHifzRangeDrill() {
        val rng = _hifzRangeSession.value ?: return
        if (rng.segments.size > 1) {
            startMultiHifzRangeDrill(
                segmentSpecs = rng.segments.map { Triple(it.surahNumber, it.startAyah, it.endAyah) },
                maskWords = settings.value.hifzHideMode
            )
        } else {
            startHifzRangeDrill(
                surahNumber = rng.surahNumber,
                startAyah = rng.startAyah,
                endAyah = rng.endAyah,
                maskWords = settings.value.hifzHideMode
            )
        }
    }

    fun dismissHifzRangeSession() {
        _hifzRangeSession.value = null
    }

    fun onWordTapped(globalWordIndex: Int, pageNumber: Int, surahNumber: Int, ayahNumber: Int) {
        _activeWordGlobalIndex.value = globalWordIndex
        maxReachedHifzIndex = globalWordIndex
        _missedWordIndices.value = emptySet()
        _mistakeAlert.value = null
        _hintFirstLetter.value = null
        _revealedHifzIndices.value = _revealedHifzIndices.value + globalWordIndex
        _currentPageNumber.value = pageNumber
        viewModelScope.launch {
            settingsStore.update {
                it.copy(lastSurah = surahNumber, lastAyah = ayahNumber, lastPage = pageNumber)
            }
        }
    }

    fun unlockAutoSurah() {
        _isAutoLockedSurah.value = false
        autoLockConsecutiveHits = 0
        autoLockSurahCandidate = -1
        pendingMistakeIndex = -1
        pendingMistakeHits = 0
    }

    fun revealHintNextWord() {
        val tokens = repository.getAllTokens()
        if (tokens.isEmpty()) return
        val nextIdx = if (_activeWordGlobalIndex.value >= 0) {
            (_activeWordGlobalIndex.value + 1).coerceAtMost(tokens.lastIndex)
        } else {
            repository.getPage(_currentPageNumber.value)?.ayahs?.firstOrNull()?.words?.firstOrNull()?.globalIndex ?: 0
        }
        val cfg = settings.value
        if (cfg.hifzHideMode && (cfg.strictHifzMode || cfg.hintFirstLetterOnly) && _hintFirstLetter.value == null) {
            val tok = tokens[nextIdx]
            val firstChar = tok.normalizedText.firstOrNull()?.toString() ?: tok.originalText.take(1)
            _hintFirstLetter.value = "$firstChar..."
            return
        }
        _hintFirstLetter.value = null
        _activeWordGlobalIndex.value = nextIdx
        _revealedHifzIndices.value = _revealedHifzIndices.value + nextIdx
        _mistakeAlert.value = null
    }

    fun toggleBookmark(ayah: Ayah) {
        val key = "${ayah.surahNumber}:${ayah.numberInSurah}"
        viewModelScope.launch {
            val exists = bookmarks.value.any { it.ayahKey == key }
            if (exists) {
                db.bookmarkDao().remove(key)
            } else {
                db.bookmarkDao().upsert(
                    BookmarkEntity(
                        ayahKey = key,
                        surahNumber = ayah.surahNumber,
                        ayahNumber = ayah.numberInSurah,
                        pageNumber = ayah.page
                    )
                )
            }
        }
    }

    fun saveAyahNote(ayah: Ayah, noteText: String) {
        val key = "${ayah.surahNumber}:${ayah.numberInSurah}"
        viewModelScope.launch {
            if (noteText.isBlank()) {
                db.ayahNoteDao().remove(key)
            } else {
                db.ayahNoteDao().upsert(
                    AyahNoteEntity(
                        ayahKey = key,
                        surahNumber = ayah.surahNumber,
                        ayahNumber = ayah.numberInSurah,
                        pageNumber = ayah.page,
                        noteText = noteText.trim()
                    )
                )
            }
        }
    }

    fun markWeakAreaMastered(ayahKey: String) {
        viewModelScope.launch {
            db.ayahWeakAreaDao().markMastered(ayahKey)
        }
    }

    fun hasOfflineAudio(surahNumber: Int): Boolean =
        audioPlayer.hasOfflineAudio(surahNumber, settings.value.selectedReciterId)

    fun isSurahDownloaded(surahNumber: Int): Boolean =
        audioDownloader.isDownloaded(surahNumber, settings.value.selectedReciterId)

    fun isSurahBundled(surahNumber: Int): Boolean =
        audioPlayer.hasBundledAudio(surahNumber)

    fun getSurahAudioSizeMb(surahNumber: Int): Float =
        audioDownloader.getSurahSizeMb(surahNumber, settings.value.selectedReciterId)

    fun getTotalDownloadedAudioMb(): Float = audioDownloader.getTotalDownloadedMb()

    fun downloadMultipleSurahAudio(surahNumbers: List<Int>, wifiRequiredMsg: String) {
        audioDownloader.downloadMultipleSurahs(
            surahNumbers = surahNumbers,
            reciterId = settings.value.selectedReciterId,
            wifiOnly = settings.value.downloadWifiOnly,
            wifiRequiredMsg = wifiRequiredMsg
        )
    }

    fun downloadSurahAudio(surahNumber: Int, wifiRequiredMsg: String) {
        audioDownloader.downloadSurah(
            surahNumber = surahNumber,
            reciterId = settings.value.selectedReciterId,
            wifiOnly = settings.value.downloadWifiOnly,
            wifiRequiredMsg = wifiRequiredMsg
        )
    }

    fun cancelSurahDownload(surahNumber: Int) = audioDownloader.cancelDownload(surahNumber)

    fun deleteSurahAudio(surahNumber: Int) =
        audioDownloader.deleteSurah(surahNumber, settings.value.selectedReciterId)

    fun clearAudioDownloadError() = audioDownloader.clearError()

    private fun resolveActivePackSpec(requestedId: String) =
        AVAILABLE_VOICE_PACKS.firstOrNull { it.id == requestedId && voicePackDownloader.isPackInstalled(it.id) }
            ?: AVAILABLE_VOICE_PACKS.first()

    private fun initActiveVoicePack(requestedId: String) {
        val spec = resolveActivePackSpec(requestedId)
        val packDir = if (spec.isBuiltIn) null else voicePackDownloader.getPackDir(spec.id)
        speechEngine.initModel(
            modelDir = "asr-quran",
            packId = spec.id,
            packDir = packDir,
            engineType = spec.engineType
        )
    }

    fun downloadOrResumeVoicePack(packId: String, wifiRequiredMsg: String) {
        voicePackDownloader.downloadOrResumePack(
            packId = packId,
            wifiOnly = settings.value.downloadWifiOnly,
            wifiRequiredMsg = wifiRequiredMsg,
            isArabic = settings.value.language == AppLanguage.AR
        )
    }

    fun pauseVoicePackDownload(packId: String) = voicePackDownloader.pauseDownload(packId)
    fun cancelVoicePackDownload(packId: String) = voicePackDownloader.cancelDownload(packId)

    fun deleteVoicePack(packId: String) {
        if (settings.value.activeVoicePackId == packId) {
            activateVoicePack("builtin")
        }
        voicePackDownloader.deletePack(packId)
    }

    fun activateVoicePack(packId: String) {
        val spec = AVAILABLE_VOICE_PACKS.firstOrNull { it.id == packId } ?: return
        if (!spec.isBuiltIn && !voicePackDownloader.isPackInstalled(packId)) return
        val wasListening = voiceState.value is VoiceEngineState.Listening
        if (wasListening) stopRecitation()
        updateSettings { it.copy(activeVoicePackId = spec.id) }
        initActiveVoicePack(spec.id)
    }

    fun getTotalVoicePacksMb(): Float = voicePackDownloader.getTotalInstalledPacksMb()
    fun clearVoicePackError() = voicePackDownloader.clearError()

    fun getAvailableRecitersForSurah(surahNumber: Int): List<ReciterInfo> =
        audioPlayer.getAvailableRecitersForSurah(surahNumber)

    fun toggleSurahAudio(surahNumber: Int) {
        val surahName = _surahs.value.firstOrNull { it.number == surahNumber }?.nameAr ?: "سورة $surahNumber"
        val recId = settings.value.selectedReciterId
        val recName = AVAILABLE_RECITERS.firstOrNull { it.id == recId }?.nameAr ?: ""
        audioPlayer.toggleSurah(surahNumber, recId, surahName, recName)
    }

    fun toggleAudioPauseResume() = audioPlayer.togglePauseResume()

    fun seekAudioTo(positionMs: Long) = audioPlayer.seekTo(positionMs)

    fun seekAudioBy(deltaMs: Long) = audioPlayer.seekBy(deltaMs)

    fun switchAudioReciter(reciterId: String) {
        val surah = playingSurah.value ?: return
        val surahName = _surahs.value.firstOrNull { it.number == surah }?.nameAr ?: "سورة $surah"
        val recName = OnlineReciterCatalog.findById(getApplication(), reciterId)?.nameAr ?: ""
        updateSettings { it.copy(selectedReciterId = reciterId) }
        audioPlayer.switchReciter(reciterId, surahName, recName)
    }

    fun stopAudio() = audioPlayer.stop()

    fun toggleManualSurahLock() {
        val currentlyLocked = settings.value.lockSurahNoJump || _isAutoLockedSurah.value
        if (currentlyLocked) {
            _isAutoLockedSurah.value = false
            autoLockConsecutiveHits = 0
            autoLockSurahCandidate = -1
            updateSettings { it.copy(lockSurahNoJump = false) }
        } else {
            updateSettings { it.copy(lockSurahNoJump = true) }
        }
        pendingMistakeIndex = -1
        pendingMistakeHits = 0
    }

    fun toggleRecitation() {
        if (voiceState.value is VoiceEngineState.Listening) {
            stopRecitation()
        } else {
            _lastHeardText.value = ""
            _mistakeAlert.value = null
            _hintFirstLetter.value = null
            _isAutoLockedSurah.value = false
            autoLockConsecutiveHits = 0
            autoLockSurahCandidate = -1
            val visiblePage = _currentPageNumber.value
            val tokens = repository.getAllTokens()
            val activeTok = _activeWordGlobalIndex.value.let { if (it >= 0) tokens.getOrNull(it) else null }
            if (activeTok == null || activeTok.pageNumber != visiblePage) {
                val firstPageWord = repository.getPage(visiblePage)?.ayahs?.firstOrNull()?.words?.firstOrNull()?.globalIndex ?: 0
                _activeWordGlobalIndex.value = firstPageWord
            }
            sessionStartMillis = System.currentTimeMillis()
            sessionStartWordIndex = _activeWordGlobalIndex.value.coerceAtLeast(0)
            val recCfg = settings.value
            val useSingleMicRecording = recCfg.recordRecitationAudioEnabled
            if (useSingleMicRecording) {
                recitationRecorder.pruneOldRecordings(recCfg.recordingAutoDeleteDays)
                recitationRecorder.startPcmSession("تسميع ص${_currentPageNumber.value}")
            }
            maxReachedHifzIndex = _activeWordGlobalIndex.value
            pendingMistakeIndex = -1
            pendingMistakeHits = 0
            val resolvedPack = resolveActivePackSpec(settings.value.activeVoicePackId)
            val packDir = if (resolvedPack.isBuiltIn) null else voicePackDownloader.getPackDir(resolvedPack.id)
            speechEngine.startListening(
                modelDir = "asr-quran",
                packId = resolvedPack.id,
                packDir = packDir,
                engineType = resolvedPack.engineType,
                noiseSuppressionEnabled = settings.value.noiseSuppressionEnabled,
                fastResponseMode = settings.value.fastResponseMode,
                recitationPace = settings.value.recitationPace,
                autoCalibrateMicSensitivity = settings.value.autoCalibrateMicSensitivity,
                quietVoiceModeEnabled = settings.value.quietVoiceModeEnabled,
                sileroVadEnabled = settings.value.sileroVadEnabled,
                onRawPcmFrame = if (useSingleMicRecording) { samples, count ->
                    recitationRecorder.feedPcmFrame(samples, count)
                } else null
            )
        }
    }

    fun stopRecitation() {
        speechEngine.stopListening()
        runCatching { recitationRecorder.stopAndSave("جلسة تسميع") }
        _lastHeardText.value = ""
        _mistakeAlert.value = null
        _hintFirstLetter.value = null
        _isAutoLockedSurah.value = false
        autoLockConsecutiveHits = 0
        autoLockSurahCandidate = -1
        if (sessionStartMillis > 0L) {
            val durationSec = ((System.currentTimeMillis() - sessionStartMillis) / 1000L).toInt().coerceAtLeast(1)
            val wordsRecited = (_activeWordGlobalIndex.value - sessionStartWordIndex).coerceAtLeast(0)
            val estAyat = (wordsRecited / 8).coerceAtLeast(if (durationSec > 5) 1 else 0)
            val xp = estAyat * 15 + (durationSec / 10)
            if (xp > 0) {
                viewModelScope.launch {
                    db.recitationStatsDao().insertSession(
                        RecitationSessionEntity(
                            surahNumber = settings.value.lastSurah,
                            ayahCount = estAyat,
                            durationSeconds = durationSec,
                            xpEarned = xp
                        )
                    )
                }
            }
            sessionStartMillis = 0L
        }
    }

    fun searchQuran(query: String) {
        _searchResults.value = repository.search(query)
    }

    fun resetSettingsToDefaults() {
        viewModelScope.launch {
            settingsStore.resetToDefaults()
        }
    }

    fun updateSettings(transform: (RecitationSettings) -> RecitationSettings) {
        viewModelScope.launch {
            settingsStore.update(transform)
        }
    }

    fun setLanguage(lang: AppLanguage) = updateSettings { it.copy(language = lang) }
    fun setPageTheme(theme: PageTheme) = updateSettings { it.copy(pageTheme = theme) }
    fun setTextTone(tone: TextTone) = updateSettings { it.copy(textTone = tone) }
    fun setReadingMode(mode: ReadingMode) = updateSettings { it.copy(readingMode = mode) }
    fun setCursorStyle(style: ReadingCursorStyle) = updateSettings { it.copy(cursorStyle = style) }
    fun setFontStyle(style: MushafFontStyle) = updateSettings { it.copy(fontStyle = style) }

    fun toggleHifzHideMode() {
        val next = !settings.value.hifzHideMode
        _revealedHifzIndices.value = emptySet()
        _hintFirstLetter.value = null
        maxReachedHifzIndex = _activeWordGlobalIndex.value
        updateSettings { it.copy(hifzHideMode = next) }
    }

    fun downloadQcfFontPack(wifiRequiredMsg: String) {
        fontPackManager.downloadAllPages(
            wifiOnly = settings.value.downloadWifiOnly,
            wifiRequiredMsg = wifiRequiredMsg
        )
    }

    fun pauseQcfFontPackDownload() = fontPackManager.pauseOrCancelDownload()

    fun deleteQcfFontPack() = fontPackManager.deletePack()

    fun setDailyReminder(enabled: Boolean) {
        DailyReminderWorker.setEnabled(getApplication(), enabled)
        updateSettings { it.copy(dailyReminderEnabled = enabled) }
    }

    fun saveCustomText(id: Long = 0, title: String, category: String, body: String, langCode: String) {
        viewModelScope.launch {
            val entity = CustomTextEntity(
                id = id,
                title = title.trim(),
                category = category.trim().ifEmpty { "عام" },
                body = body.trim(),
                languageCode = langCode,
                updatedAt = System.currentTimeMillis()
            )
            if (id == 0L) db.customTextDao().insert(entity) else db.customTextDao().update(entity)
        }
    }

    fun deleteCustomText(item: CustomTextEntity) {
        viewModelScope.launch { db.customTextDao().delete(item) }
    }

    override fun onCleared() {
        super.onCleared()
        speechEngine.release()
        audioPlayer.release()
    }

    private fun triggerErrorHaptic() {
        runCatching {
            val appCtx = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vmgr = appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vmgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(45L)
                }
            }
        }
    }
}
