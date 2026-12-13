package com.qurani.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.qurani.app.data.local.AyahNoteEntity
import com.qurani.app.data.local.AyahWeakAreaEntity
import com.qurani.app.data.local.BookmarkEntity
import com.qurani.app.data.local.CustomTextEntity
import com.qurani.app.data.local.QuraniDatabase
import com.qurani.app.data.local.QuranRepository
import com.qurani.app.data.local.RecitationSessionEntity
import com.qurani.app.data.local.SettingsDataStore
import com.qurani.app.data.local.WordMatcher
import com.qurani.app.data.model.AppLanguage
import com.qurani.app.data.model.Ayah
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
import com.qurani.app.voice.OfflineAudioPlayer
import com.qurani.app.voice.SherpaRecitationEngine
import com.qurani.app.voice.VoiceEngineState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class QuraniViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = QuranRepository(application)
    private val settingsStore = SettingsDataStore(application)
    private val db = QuraniDatabase.getInstance(application)
    private val speechEngine = SherpaRecitationEngine(application)
    private val audioPlayer = OfflineAudioPlayer(application)
    private val matcher = WordMatcher(lookaheadWindow = 8)

    val settings: StateFlow<RecitationSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RecitationSettings())

    val customTexts: StateFlow<List<CustomTextEntity>> = db.customTextDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<RecitationSessionEntity>> = db.recitationStatsDao().observeSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weakAreas: StateFlow<List<AyahWeakAreaEntity>> = db.ayahWeakAreaDao().observeWeakAreas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarks: StateFlow<List<BookmarkEntity>> = db.bookmarkDao().observeBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ayahNotes: StateFlow<List<AyahNoteEntity>> = db.ayahNoteDao().observeNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val voiceState: StateFlow<VoiceEngineState> = speechEngine.state
    val playingSurah: StateFlow<Int?> = audioPlayer.playingSurah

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

    private val _searchResults = MutableStateFlow<List<Ayah>>(emptyList())
    val searchResults: StateFlow<List<Ayah>> = _searchResults.asStateFlow()

    private var sessionStartMillis: Long = 0L
    private var sessionStartWordIndex: Int = 0

    init {
        viewModelScope.launch {
            repository.loadIfNeeded()
            _surahs.value = repository.getSurahs()
            _pages.value = repository.getPagesList()
            val savedPage = settings.value.lastPage.coerceIn(1, (_pages.value.size).coerceAtLeast(1))
            _currentPageNumber.value = savedPage
        }

        viewModelScope.launch {
            settings.collectLatest { cfg ->
                audioPlayer.setSpeed(cfg.audioSpeed)
                audioPlayer.setLoop(cfg.audioLoop)
            }
        }

        viewModelScope.launch {
            speechEngine.partialTranscript.collectLatest { spoken ->
                if (spoken.isBlank()) return@collectLatest
                _lastHeardText.value = spoken
                val tokens = repository.getAllTokens()
                if (tokens.isEmpty()) return@collectLatest

                val visiblePage = _currentPageNumber.value
                val activeTok = _activeWordGlobalIndex.value.let { idx ->
                    if (idx >= 0) tokens.getOrNull(idx) else null
                }
                val currentIdx = if (activeTok != null && activeTok.pageNumber == visiblePage) {
                    activeTok.globalIndex
                } else {
                    repository.getPage(visiblePage)?.ayahs?.firstOrNull()?.words?.firstOrNull()?.globalIndex ?: 0
                }

                val cfg = settings.value
                val result = matcher.matchStreaming(
                    spokenRaw = spoken,
                    tokens = tokens,
                    currentIndex = currentIdx,
                    currentPageNumber = visiblePage,
                    sensitivityThreshold = cfg.trackingSensitivity,
                    lockSurahNoJump = cfg.lockSurahNoJump
                )

                if (result.matchedIndex != currentIdx || result.mistakeAlert == null) {
                    _mistakeAlert.value = null
                }

                if (result.mistakeAlert != null && cfg.errorAlertEnabled) {
                    _mistakeAlert.value = result.mistakeAlert
                    if (cfg.showMistakes) {
                        _missedWordIndices.value = _missedWordIndices.value + result.mistakeAlert.wordGlobalIndex
                    }
                }

                _activeWordGlobalIndex.value = result.matchedIndex
                if (cfg.hifzHideMode) {
                    _revealedHifzIndices.value = _revealedHifzIndices.value + (currentIdx..result.matchedIndex).toSet()
                }
                if (result.missedIndices.isNotEmpty() && cfg.showMistakes) {
                    _missedWordIndices.value = _missedWordIndices.value + result.missedIndices
                    val firstMissed = tokens.getOrNull(result.missedIndices.first())
                    if (firstMissed != null) {
                        val key = "${firstMissed.surahNumber}:${firstMissed.ayahNumber}"
                        val existingCount = weakAreas.value.firstOrNull { it.ayahKey == key }?.mistakeCount ?: 0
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
                if (cfg.followRecitation && result.jumpedToPage != null) {
                    if (result.jumpedToPage != _currentPageNumber.value) {
                        _currentPageNumber.value = result.jumpedToPage
                    }
                    val tok = tokens.getOrNull(result.matchedIndex)
                    if (tok != null) {
                        settingsStore.update {
                            it.copy(lastSurah = tok.surahNumber, lastAyah = tok.ayahNumber, lastPage = tok.pageNumber)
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
        selectPage(page)
    }

    fun jumpToJuz(juzNumber: Int) {
        val page = repository.getJuzStartPage(juzNumber)
        selectPage(page)
    }

    fun startHifzRangeDrill(surahNumber: Int, startAyah: Int) {
        val surah = _surahs.value.firstOrNull { it.number == surahNumber } ?: return
        val ayah = surah.ayahs.firstOrNull { it.numberInSurah == startAyah } ?: surah.ayahs.firstOrNull() ?: return
        val firstWordIdx = ayah.words.firstOrNull()?.globalIndex ?: -1
        _currentPageNumber.value = ayah.page
        _activeWordGlobalIndex.value = firstWordIdx
        _revealedHifzIndices.value = emptySet()
        _missedWordIndices.value = emptySet()
        _mistakeAlert.value = null
        updateSettings {
            it.copy(
                hifzHideMode = true,
                lockSurahNoJump = true,
                errorAlertEnabled = true,
                lastSurah = surahNumber,
                lastAyah = ayah.numberInSurah,
                lastPage = ayah.page
            )
        }
    }

    fun onWordTapped(globalWordIndex: Int, pageNumber: Int, surahNumber: Int, ayahNumber: Int) {
        _activeWordGlobalIndex.value = globalWordIndex
        _missedWordIndices.value = emptySet()
        _mistakeAlert.value = null
        _revealedHifzIndices.value = _revealedHifzIndices.value + globalWordIndex
        _currentPageNumber.value = pageNumber
        viewModelScope.launch {
            settingsStore.update {
                it.copy(lastSurah = surahNumber, lastAyah = ayahNumber, lastPage = pageNumber)
            }
        }
    }

    fun revealHintNextWord() {
        val tokens = repository.getAllTokens()
        if (tokens.isEmpty()) return
        val nextIdx = if (_activeWordGlobalIndex.value >= 0) {
            (_activeWordGlobalIndex.value + 1).coerceAtMost(tokens.lastIndex)
        } else {
            repository.getPage(_currentPageNumber.value)?.ayahs?.firstOrNull()?.words?.firstOrNull()?.globalIndex ?: 0
        }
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

    fun hasOfflineAudio(surahNumber: Int): Boolean = audioPlayer.hasOfflineAudio(surahNumber)

    fun toggleSurahAudio(surahNumber: Int) = audioPlayer.toggleSurah(surahNumber)

    fun stopAudio() = audioPlayer.stop()

    fun toggleRecitation() {
        if (voiceState.value is VoiceEngineState.Listening) {
            stopRecitation()
        } else {
            _lastHeardText.value = ""
            _mistakeAlert.value = null
            val visiblePage = _currentPageNumber.value
            val tokens = repository.getAllTokens()
            val activeTok = _activeWordGlobalIndex.value.let { if (it >= 0) tokens.getOrNull(it) else null }
            if (activeTok == null || activeTok.pageNumber != visiblePage) {
                val firstPageWord = repository.getPage(visiblePage)?.ayahs?.firstOrNull()?.words?.firstOrNull()?.globalIndex ?: 0
                _activeWordGlobalIndex.value = firstPageWord
            }
            sessionStartMillis = System.currentTimeMillis()
            sessionStartWordIndex = _activeWordGlobalIndex.value.coerceAtLeast(0)
            speechEngine.startListening("asr-quran")
        }
    }

    fun stopRecitation() {
        speechEngine.stopListening()
        _lastHeardText.value = ""
        _mistakeAlert.value = null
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
        audioPlayer.stop()
    }
}
