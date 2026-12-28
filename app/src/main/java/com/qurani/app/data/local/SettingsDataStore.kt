package com.qurani.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.qurani.app.data.model.AppLanguage
import com.qurani.app.data.model.HifzMistakeRecord
import com.qurani.app.data.model.RecitationHistoryRecord
import org.json.JSONArray
import org.json.JSONObject
import com.qurani.app.data.model.HifzErrorPolicy
import com.qurani.app.data.model.HifzRevealEffect
import com.qurani.app.data.model.WordTrackingMode
import com.qurani.app.data.model.HifzMaskStyle
import com.qurani.app.data.model.PageTransitionStyle
import com.qurani.app.data.model.MushafFontStyle
import com.qurani.app.data.model.PageTheme
import com.qurani.app.data.model.ReadingCursorStyle
import com.qurani.app.data.model.ReadingMode
import com.qurani.app.data.model.RecitationPace
import com.qurani.app.data.model.RecitationSettings
import com.qurani.app.data.model.VerificationLevel
import com.qurani.app.data.model.TextTone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "qurani_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val PAGE_THEME = stringPreferencesKey("page_theme")
        val TEXT_TONE = stringPreferencesKey("text_tone")
        val READING_MODE = stringPreferencesKey("reading_mode")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val FIT_MUSHAF_15_LINES = booleanPreferencesKey("fit_mushaf_15_lines")
        val PINCH_TO_ZOOM = booleanPreferencesKey("pinch_to_zoom")
        val ARABIC_SIZE = floatPreferencesKey("arabic_size")
        val MEANING_SIZE = floatPreferencesKey("meaning_size")
        val LINE_SPACING = floatPreferencesKey("line_spacing")
        val FOLLOW_RECITATION = booleanPreferencesKey("follow_recitation")
        val SHOW_MISTAKES = booleanPreferencesKey("show_mistakes")
        val LOCK_SURAH_NO_JUMP = booleanPreferencesKey("lock_surah_no_jump")
        val MUTASHABIHAT_STRICT_GUARD = booleanPreferencesKey("mutashabihat_strict_guard")
        val SHOW_NEXT_PAGE_HINT = booleanPreferencesKey("show_next_page_hint_hifz")
        val RECORD_AUDIO_ENABLED = booleanPreferencesKey("record_recitation_audio")
        val RECORDING_AUTO_DELETE_DAYS = intPreferencesKey("recording_auto_delete_days")
        val SHOW_SAJDAH_MARKS = booleanPreferencesKey("show_sajdah_marks")
        val SHOW_KHATMAH_TOP_BAR = booleanPreferencesKey("show_khatmah_top_bar")
        val AUTO_CALIBRATE_MIC = booleanPreferencesKey("auto_calibrate_mic")
        val QUIET_VOICE_MODE = booleanPreferencesKey("quiet_voice_mode")
        val SILERO_VAD_ENABLED = booleanPreferencesKey("silero_vad_enabled")
        val ERROR_HAPTIC_ENABLED = booleanPreferencesKey("error_haptic_enabled")
        val AUTO_LOCK_SURAH = booleanPreferencesKey("auto_lock_surah")
        val AUTO_ADVANCE_SURAH_END = booleanPreferencesKey("auto_advance_surah_end")
        val RECITATION_HISTORY_JSON = stringPreferencesKey("recitation_history_json")
        val NOISE_SUPPRESSION = booleanPreferencesKey("noise_suppression")
        val STRICT_HIFZ_MODE = booleanPreferencesKey("strict_hifz_mode")
        val HIFZ_ERROR_POLICY = stringPreferencesKey("hifz_error_policy")
        val HIFZ_REVEAL_ANIMATION = booleanPreferencesKey("hifz_reveal_animation")
        val HIFZ_REVEAL_EFFECT = stringPreferencesKey("hifz_reveal_effect")
        val HINT_FIRST_LETTER_ONLY = booleanPreferencesKey("hint_first_letter_only")
        val PAGE_TRANSITION_STYLE = stringPreferencesKey("page_transition_style")
        val FAST_RESPONSE_MODE = booleanPreferencesKey("fast_response_mode")
        val VERIFICATION_LEVEL = stringPreferencesKey("verification_level")
        val RECITATION_PACE = stringPreferencesKey("recitation_pace")
        val AUTO_SKIP_MINOR_MISTAKES = booleanPreferencesKey("auto_skip_minor_mistakes")
        val DOUBLE_TAP_FULLSCREEN = booleanPreferencesKey("double_tap_fullscreen")
        val ERROR_ALERT_ENABLED = booleanPreferencesKey("error_alert_enabled")
        val TAJWEED_COLOURS = booleanPreferencesKey("tajweed_colours")
        val HIFZ_HIDE_MODE = booleanPreferencesKey("hifz_hide_mode")
        val SPOTLIGHT_MODE = booleanPreferencesKey("spotlight_mode")
        val LINE_LOCKED_MODE = booleanPreferencesKey("line_locked_mode")
        val CURSOR_STYLE = stringPreferencesKey("cursor_style")
        val HIDE_CONTROLS = booleanPreferencesKey("hide_controls")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val ARABIC_HEADINGS = booleanPreferencesKey("arabic_headings")
        val AUTO_SCROLL = booleanPreferencesKey("auto_scroll")
        val SENSITIVITY = floatPreferencesKey("sensitivity")
        val SCROLL_SPEED = floatPreferencesKey("scroll_speed")
        val AUDIO_SPEED = floatPreferencesKey("audio_speed")
        val AUDIO_LOOP = booleanPreferencesKey("audio_loop")
        val SELECTED_RECITER_ID = stringPreferencesKey("selected_reciter_id")
        val DOWNLOAD_WIFI_ONLY = booleanPreferencesKey("download_wifi_only")
        val ACTIVE_VOICE_PACK_ID = stringPreferencesKey("active_voice_pack_id")
        val MADD_DURATION_HINTS = booleanPreferencesKey("madd_duration_hints")
        val TASHKEEL_FEATURE_FIX = booleanPreferencesKey("tashkeel_feature_fix")
        val UTHMANI_MARKS_FIX = booleanPreferencesKey("uthmani_marks_fix")
        val JUSTIFY_MUSHAF_LINES = booleanPreferencesKey("justify_mushaf_lines")
        val STAY_IN_AYAH_CONTEXT = booleanPreferencesKey("stay_in_ayah_context")
        val PRIORITIZE_FORWARD = booleanPreferencesKey("prioritize_forward_progress")
        val SMART_BACKTRACK = booleanPreferencesKey("smart_backtrack_enabled")
        val WORD_TRACKING_MODE = stringPreferencesKey("word_tracking_mode")
        val HIFZ_MASK_STYLE = stringPreferencesKey("hifz_mask_style")
        val FLOATING_MIC_FULLSCREEN = booleanPreferencesKey("floating_mic_fullscreen")
        val FLOATING_MIC_DRAGGABLE = booleanPreferencesKey("floating_mic_draggable")
        val KHATMAH_DAILY_PAGES = intPreferencesKey("khatmah_daily_pages")
        val KHATMAH_START_MILLIS = longPreferencesKey("khatmah_start_millis")
        val HIGHLIGHT_COLOR = longPreferencesKey("highlight_color")
        val USER_NAME = stringPreferencesKey("user_name")
        val DAILY_REMINDER = booleanPreferencesKey("daily_reminder")
        val LAST_SURAH = intPreferencesKey("last_surah")
        val LAST_AYAH = intPreferencesKey("last_ayah")
        val LAST_PAGE = intPreferencesKey("last_page")
        val MIC_ONBOARDING = booleanPreferencesKey("mic_onboarding")
    }

    private fun readFromPrefs(prefs: androidx.datastore.preferences.core.Preferences): RecitationSettings {
        return RecitationSettings(
            language = prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() } ?: AppLanguage.AR,
            pageTheme = prefs[Keys.PAGE_THEME]?.let { runCatching { PageTheme.valueOf(it) }.getOrNull() } ?: PageTheme.SEPIA,
            textTone = prefs[Keys.TEXT_TONE]?.let { runCatching { TextTone.valueOf(it) }.getOrNull() } ?: TextTone.STANDARD,
            readingMode = prefs[Keys.READING_MODE]?.let { runCatching { ReadingMode.valueOf(it) }.getOrNull() } ?: ReadingMode.READING,
            fontStyle = prefs[Keys.FONT_STYLE]?.let { runCatching { MushafFontStyle.valueOf(it) }.getOrNull() } ?: MushafFontStyle.KFGQPC_HAFS_V30,
            fitMushaf15Lines = prefs[Keys.FIT_MUSHAF_15_LINES] ?: true,
            pinchToZoomEnabled = prefs[Keys.PINCH_TO_ZOOM] ?: true,
            arabicSizeSp = prefs[Keys.ARABIC_SIZE] ?: 22f,
            meaningSizeSp = prefs[Keys.MEANING_SIZE] ?: 14f,
            lineSpacingMultiplier = prefs[Keys.LINE_SPACING] ?: 1.62f,
            followRecitation = prefs[Keys.FOLLOW_RECITATION] ?: true,
            showMistakes = prefs[Keys.SHOW_MISTAKES] ?: false,
            lockSurahNoJump = prefs[Keys.LOCK_SURAH_NO_JUMP] ?: true,
            mutashabihatStrictGuard = prefs[Keys.MUTASHABIHAT_STRICT_GUARD] ?: true,
            showNextPageHintInHifz = prefs[Keys.SHOW_NEXT_PAGE_HINT] ?: false,
            recordRecitationAudioEnabled = prefs[Keys.RECORD_AUDIO_ENABLED] ?: false,
            recordingAutoDeleteDays = prefs[Keys.RECORDING_AUTO_DELETE_DAYS] ?: 14,
            showSajdahMarks = prefs[Keys.SHOW_SAJDAH_MARKS] ?: true,
            showKhatmahTopProgressBar = prefs[Keys.SHOW_KHATMAH_TOP_BAR] ?: true,
            autoCalibrateMicSensitivity = prefs[Keys.AUTO_CALIBRATE_MIC] ?: false,
            quietVoiceModeEnabled = prefs[Keys.QUIET_VOICE_MODE] ?: false,
            sileroVadEnabled = prefs[Keys.SILERO_VAD_ENABLED] ?: true,
            errorHapticEnabled = prefs[Keys.ERROR_HAPTIC_ENABLED] ?: true,
            autoLockSurahEnabled = prefs[Keys.AUTO_LOCK_SURAH] ?: true,
            autoAdvanceOnSurahEnd = prefs[Keys.AUTO_ADVANCE_SURAH_END] ?: true,
            noiseSuppressionEnabled = prefs[Keys.NOISE_SUPPRESSION] ?: false,
            strictHifzMode = prefs[Keys.STRICT_HIFZ_MODE] ?: false,
            hifzErrorPolicy = prefs[Keys.HIFZ_ERROR_POLICY]?.let { runCatching { HifzErrorPolicy.valueOf(it) }.getOrNull() } ?: HifzErrorPolicy.ACCURATE_COUNT,
            hifzRevealAnimationEnabled = prefs[Keys.HIFZ_REVEAL_ANIMATION] ?: true,
            hifzRevealEffect = prefs[Keys.HIFZ_REVEAL_EFFECT]?.let { runCatching { HifzRevealEffect.valueOf(it) }.getOrNull() } ?: HifzRevealEffect.FADE,
            hintFirstLetterOnly = prefs[Keys.HINT_FIRST_LETTER_ONLY] ?: false,
            pageTransitionStyle = prefs[Keys.PAGE_TRANSITION_STYLE]?.let { runCatching { PageTransitionStyle.valueOf(it) }.getOrNull() } ?: PageTransitionStyle.BOOK_CURL,
            fastResponseMode = prefs[Keys.FAST_RESPONSE_MODE] ?: true,
            verificationLevel = prefs[Keys.VERIFICATION_LEVEL]?.let { runCatching { VerificationLevel.valueOf(it) }.getOrNull() } ?: VerificationLevel.LENIENT_WORDS,
            recitationPace = prefs[Keys.RECITATION_PACE]?.let { runCatching { RecitationPace.valueOf(it) }.getOrNull() } ?: RecitationPace.BALANCED,
            autoSkipMinorMistakes = prefs[Keys.AUTO_SKIP_MINOR_MISTAKES] ?: true,
            doubleTapFullscreenEnabled = prefs[Keys.DOUBLE_TAP_FULLSCREEN] ?: true,
            errorAlertEnabled = prefs[Keys.ERROR_ALERT_ENABLED] ?: false,
            tajweedColours = prefs[Keys.TAJWEED_COLOURS] ?: false,
            hifzHideMode = prefs[Keys.HIFZ_HIDE_MODE] ?: true,
            spotlightMode = prefs[Keys.SPOTLIGHT_MODE] ?: true,
            lineLockedMode = prefs[Keys.LINE_LOCKED_MODE] ?: false,
            cursorStyle = prefs[Keys.CURSOR_STYLE]?.let { runCatching { ReadingCursorStyle.valueOf(it) }.getOrNull() } ?: ReadingCursorStyle.GLOW,
            hideControlsWhileReading = prefs[Keys.HIDE_CONTROLS] ?: false,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            arabicPageHeadings = prefs[Keys.ARABIC_HEADINGS] ?: true,
            autoScrollEnabled = prefs[Keys.AUTO_SCROLL] ?: true,
            trackingSensitivity = prefs[Keys.SENSITIVITY] ?: 0.62f,
            scrollSpeed = prefs[Keys.SCROLL_SPEED] ?: 1.0f,
            audioSpeed = prefs[Keys.AUDIO_SPEED] ?: 1.0f,
            audioLoop = prefs[Keys.AUDIO_LOOP] ?: false,
            selectedReciterId = prefs[Keys.SELECTED_RECITER_ID] ?: "afs",
            downloadWifiOnly = prefs[Keys.DOWNLOAD_WIFI_ONLY] ?: false,
            activeVoicePackId = prefs[Keys.ACTIVE_VOICE_PACK_ID] ?: "builtin",
            maddDurationHintsEnabled = prefs[Keys.MADD_DURATION_HINTS] ?: true,
            tashkeelFeatureFix = prefs[Keys.TASHKEEL_FEATURE_FIX] ?: true,
            uthmaniMarksFix = prefs[Keys.UTHMANI_MARKS_FIX] ?: true,
            justifyMushafLines = prefs[Keys.JUSTIFY_MUSHAF_LINES] ?: true,
            stayInAyahContext = prefs[Keys.STAY_IN_AYAH_CONTEXT] ?: true,
            prioritizeForwardProgress = prefs[Keys.PRIORITIZE_FORWARD] ?: true,
            smartBacktrackEnabled = prefs[Keys.SMART_BACKTRACK] ?: true,
            wordTrackingMode = prefs[Keys.WORD_TRACKING_MODE]?.let { runCatching { WordTrackingMode.valueOf(it) }.getOrNull() } ?: WordTrackingMode.FORWARD_PRIORITY,
            hifzMaskStyle = prefs[Keys.HIFZ_MASK_STYLE]?.let { runCatching { HifzMaskStyle.valueOf(it) }.getOrNull() } ?: HifzMaskStyle.SOFT_PILL,
            floatingMicInFullscreen = prefs[Keys.FLOATING_MIC_FULLSCREEN] ?: true,
            floatingMicDraggable = prefs[Keys.FLOATING_MIC_DRAGGABLE] ?: true,
            khatmahDailyPages = prefs[Keys.KHATMAH_DAILY_PAGES] ?: 4,
            khatmahStartMillis = prefs[Keys.KHATMAH_START_MILLIS] ?: 0L,
            highlightColorArgb = prefs[Keys.HIGHLIGHT_COLOR] ?: 0xFF3E7BFA,
            userName = prefs[Keys.USER_NAME] ?: "قارئ القرآن",
            dailyReminderEnabled = prefs[Keys.DAILY_REMINDER] ?: false,
            lastSurah = prefs[Keys.LAST_SURAH] ?: 1,
            lastAyah = prefs[Keys.LAST_AYAH] ?: 1,
            lastPage = prefs[Keys.LAST_PAGE] ?: 1,
            micOnboardingCompleted = prefs[Keys.MIC_ONBOARDING] ?: false
        )
    }

    val settingsFlow: Flow<RecitationSettings> = context.dataStore.data.map { prefs ->
        readFromPrefs(prefs)
    }

    suspend fun update(transform: (RecitationSettings) -> RecitationSettings) {
        context.dataStore.edit { prefs ->
            val current = readFromPrefs(prefs)
            val next = transform(current)
            prefs[Keys.LANGUAGE] = next.language.name
            prefs[Keys.PAGE_THEME] = next.pageTheme.name
            prefs[Keys.TEXT_TONE] = next.textTone.name
            prefs[Keys.READING_MODE] = next.readingMode.name
            prefs[Keys.FONT_STYLE] = next.fontStyle.name
            prefs[Keys.FIT_MUSHAF_15_LINES] = next.fitMushaf15Lines
            prefs[Keys.PINCH_TO_ZOOM] = next.pinchToZoomEnabled
            prefs[Keys.ARABIC_SIZE] = next.arabicSizeSp
            prefs[Keys.MEANING_SIZE] = next.meaningSizeSp
            prefs[Keys.LINE_SPACING] = next.lineSpacingMultiplier
            prefs[Keys.FOLLOW_RECITATION] = next.followRecitation
            prefs[Keys.SHOW_MISTAKES] = next.showMistakes
            prefs[Keys.LOCK_SURAH_NO_JUMP] = next.lockSurahNoJump
            prefs[Keys.MUTASHABIHAT_STRICT_GUARD] = next.mutashabihatStrictGuard
            prefs[Keys.SHOW_NEXT_PAGE_HINT] = next.showNextPageHintInHifz
            prefs[Keys.RECORD_AUDIO_ENABLED] = next.recordRecitationAudioEnabled
            prefs[Keys.RECORDING_AUTO_DELETE_DAYS] = next.recordingAutoDeleteDays
            prefs[Keys.SHOW_SAJDAH_MARKS] = next.showSajdahMarks
            prefs[Keys.SHOW_KHATMAH_TOP_BAR] = next.showKhatmahTopProgressBar
            prefs[Keys.AUTO_CALIBRATE_MIC] = next.autoCalibrateMicSensitivity
            prefs[Keys.QUIET_VOICE_MODE] = next.quietVoiceModeEnabled
            prefs[Keys.SILERO_VAD_ENABLED] = next.sileroVadEnabled
            prefs[Keys.ERROR_HAPTIC_ENABLED] = next.errorHapticEnabled
            prefs[Keys.AUTO_LOCK_SURAH] = next.autoLockSurahEnabled
            prefs[Keys.AUTO_ADVANCE_SURAH_END] = next.autoAdvanceOnSurahEnd
            prefs[Keys.NOISE_SUPPRESSION] = next.noiseSuppressionEnabled
            prefs[Keys.STRICT_HIFZ_MODE] = next.strictHifzMode
            prefs[Keys.HIFZ_ERROR_POLICY] = next.hifzErrorPolicy.name
            prefs[Keys.HIFZ_REVEAL_ANIMATION] = next.hifzRevealAnimationEnabled
            prefs[Keys.HIFZ_REVEAL_EFFECT] = next.hifzRevealEffect.name
            prefs[Keys.HINT_FIRST_LETTER_ONLY] = next.hintFirstLetterOnly
            prefs[Keys.PAGE_TRANSITION_STYLE] = next.pageTransitionStyle.name
            prefs[Keys.FAST_RESPONSE_MODE] = next.fastResponseMode
            prefs[Keys.VERIFICATION_LEVEL] = next.verificationLevel.name
            prefs[Keys.RECITATION_PACE] = next.recitationPace.name
            prefs[Keys.AUTO_SKIP_MINOR_MISTAKES] = next.autoSkipMinorMistakes
            prefs[Keys.DOUBLE_TAP_FULLSCREEN] = next.doubleTapFullscreenEnabled
            prefs[Keys.ERROR_ALERT_ENABLED] = next.errorAlertEnabled
            prefs[Keys.TAJWEED_COLOURS] = next.tajweedColours
            prefs[Keys.HIFZ_HIDE_MODE] = next.hifzHideMode
            prefs[Keys.SPOTLIGHT_MODE] = next.spotlightMode
            prefs[Keys.LINE_LOCKED_MODE] = next.lineLockedMode
            prefs[Keys.CURSOR_STYLE] = next.cursorStyle.name
            prefs[Keys.HIDE_CONTROLS] = next.hideControlsWhileReading
            prefs[Keys.KEEP_SCREEN_ON] = next.keepScreenOn
            prefs[Keys.ARABIC_HEADINGS] = next.arabicPageHeadings
            prefs[Keys.AUTO_SCROLL] = next.autoScrollEnabled
            prefs[Keys.SENSITIVITY] = next.trackingSensitivity
            prefs[Keys.SCROLL_SPEED] = next.scrollSpeed
            prefs[Keys.AUDIO_SPEED] = next.audioSpeed
            prefs[Keys.AUDIO_LOOP] = next.audioLoop
            prefs[Keys.SELECTED_RECITER_ID] = next.selectedReciterId
            prefs[Keys.DOWNLOAD_WIFI_ONLY] = next.downloadWifiOnly
            prefs[Keys.ACTIVE_VOICE_PACK_ID] = next.activeVoicePackId
            prefs[Keys.MADD_DURATION_HINTS] = next.maddDurationHintsEnabled
            prefs[Keys.TASHKEEL_FEATURE_FIX] = next.tashkeelFeatureFix
            prefs[Keys.UTHMANI_MARKS_FIX] = next.uthmaniMarksFix
            prefs[Keys.JUSTIFY_MUSHAF_LINES] = next.justifyMushafLines
            prefs[Keys.STAY_IN_AYAH_CONTEXT] = next.stayInAyahContext
            prefs[Keys.PRIORITIZE_FORWARD] = next.prioritizeForwardProgress
            prefs[Keys.SMART_BACKTRACK] = next.smartBacktrackEnabled
            prefs[Keys.WORD_TRACKING_MODE] = next.wordTrackingMode.name
            prefs[Keys.HIFZ_MASK_STYLE] = next.hifzMaskStyle.name
            prefs[Keys.FLOATING_MIC_FULLSCREEN] = next.floatingMicInFullscreen
            prefs[Keys.FLOATING_MIC_DRAGGABLE] = next.floatingMicDraggable
            prefs[Keys.KHATMAH_DAILY_PAGES] = next.khatmahDailyPages
            prefs[Keys.KHATMAH_START_MILLIS] = next.khatmahStartMillis
            prefs[Keys.HIGHLIGHT_COLOR] = next.highlightColorArgb
            prefs[Keys.USER_NAME] = next.userName
            prefs[Keys.DAILY_REMINDER] = next.dailyReminderEnabled
            prefs[Keys.LAST_SURAH] = next.lastSurah
            prefs[Keys.LAST_AYAH] = next.lastAyah
            prefs[Keys.LAST_PAGE] = next.lastPage
            prefs[Keys.MIC_ONBOARDING] = next.micOnboardingCompleted
        }
    }


    val recitationHistoryFlow: Flow<List<RecitationHistoryRecord>> = context.dataStore.data.map { prefs ->
        parseRecitationHistory(prefs[Keys.RECITATION_HISTORY_JSON])
    }

    suspend fun saveRecitationHistoryRecord(record: RecitationHistoryRecord) {
        context.dataStore.edit { prefs ->
            val current = parseRecitationHistory(prefs[Keys.RECITATION_HISTORY_JSON]).toMutableList()
            current.add(0, record)
            val trimmed = current.take(80)
            prefs[Keys.RECITATION_HISTORY_JSON] = encodeRecitationHistory(trimmed)
        }
    }

    suspend fun clearRecitationHistory() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.RECITATION_HISTORY_JSON)
        }
    }

    private fun parseRecitationHistory(raw: String?): List<RecitationHistoryRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val mArr = o.optJSONArray("mistakes") ?: JSONArray()
                    val mistakes = buildList {
                        for (j in 0 until mArr.length()) {
                            val mo = mArr.getJSONObject(j)
                            add(
                                HifzMistakeRecord(
                                    surahNumber = mo.optInt("surahNumber", 1),
                                    ayahNumber = mo.optInt("ayahNumber", 1),
                                    expectedWord = mo.optString("expectedWord", ""),
                                    spokenWord = mo.optString("spokenWord", ""),
                                    reasonAr = mo.optString("reasonAr", ""),
                                    reasonEn = mo.optString("reasonEn", "")
                                )
                            )
                        }
                    }
                    add(
                        RecitationHistoryRecord(
                            id = o.optString("id", i.toString()),
                            timestampMillis = o.optLong("timestampMillis", 0L),
                            titleAr = o.optString("titleAr", ""),
                            titleEn = o.optString("titleEn", ""),
                            totalWords = o.optInt("totalWords", 0),
                            mistakesCount = o.optInt("mistakesCount", 0),
                            accuracyPercent = o.optInt("accuracyPercent", 100),
                            mistakes = mistakes
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeRecitationHistory(records: List<RecitationHistoryRecord>): String {
        val arr = JSONArray()
        for (r in records) {
            val o = JSONObject()
            o.put("id", r.id)
            o.put("timestampMillis", r.timestampMillis)
            o.put("titleAr", r.titleAr)
            o.put("titleEn", r.titleEn)
            o.put("totalWords", r.totalWords)
            o.put("mistakesCount", r.mistakesCount)
            o.put("accuracyPercent", r.accuracyPercent)
            val mArr = JSONArray()
            for (m in r.mistakes) {
                val mo = JSONObject()
                mo.put("surahNumber", m.surahNumber)
                mo.put("ayahNumber", m.ayahNumber)
                mo.put("expectedWord", m.expectedWord)
                mo.put("spokenWord", m.spokenWord)
                mo.put("reasonAr", m.reasonAr)
                mo.put("reasonEn", m.reasonEn)
                mArr.put(mo)
            }
            o.put("mistakes", mArr)
            arr.put(o)
        }
        return arr.toString()
    }

    suspend fun resetToDefaults() {
        update { cur ->
            RecitationSettings(
                userName = cur.userName,
                lastSurah = cur.lastSurah,
                lastAyah = cur.lastAyah,
                lastPage = cur.lastPage,
                micOnboardingCompleted = cur.micOnboardingCompleted,
                khatmahStartMillis = cur.khatmahStartMillis
            )
        }
    }
}
