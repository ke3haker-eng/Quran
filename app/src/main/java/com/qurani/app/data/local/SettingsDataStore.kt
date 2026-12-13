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
import com.qurani.app.data.model.PageTheme
import com.qurani.app.data.model.ReadingCursorStyle
import com.qurani.app.data.model.ReadingMode
import com.qurani.app.data.model.RecitationSettings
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
        val ARABIC_SIZE = floatPreferencesKey("arabic_size")
        val MEANING_SIZE = floatPreferencesKey("meaning_size")
        val LINE_SPACING = floatPreferencesKey("line_spacing")
        val FOLLOW_RECITATION = booleanPreferencesKey("follow_recitation")
        val SHOW_MISTAKES = booleanPreferencesKey("show_mistakes")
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
        val HIGHLIGHT_COLOR = longPreferencesKey("highlight_color")
        val USER_NAME = stringPreferencesKey("user_name")
        val DAILY_REMINDER = booleanPreferencesKey("daily_reminder")
        val LAST_SURAH = intPreferencesKey("last_surah")
        val LAST_AYAH = intPreferencesKey("last_ayah")
        val LAST_PAGE = intPreferencesKey("last_page")
        val MIC_ONBOARDING = booleanPreferencesKey("mic_onboarding")
    }

    val settingsFlow: Flow<RecitationSettings> = context.dataStore.data.map { prefs ->
        RecitationSettings(
            language = prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() } ?: AppLanguage.AR,
            pageTheme = prefs[Keys.PAGE_THEME]?.let { runCatching { PageTheme.valueOf(it) }.getOrNull() } ?: PageTheme.NIGHT,
            textTone = prefs[Keys.TEXT_TONE]?.let { runCatching { TextTone.valueOf(it) }.getOrNull() } ?: TextTone.STANDARD,
            readingMode = prefs[Keys.READING_MODE]?.let { runCatching { ReadingMode.valueOf(it) }.getOrNull() } ?: ReadingMode.READING,
            arabicSizeSp = prefs[Keys.ARABIC_SIZE] ?: 28f,
            meaningSizeSp = prefs[Keys.MEANING_SIZE] ?: 14f,
            lineSpacingMultiplier = prefs[Keys.LINE_SPACING] ?: 1.65f,
            followRecitation = prefs[Keys.FOLLOW_RECITATION] ?: true,
            showMistakes = prefs[Keys.SHOW_MISTAKES] ?: true,
            tajweedColours = prefs[Keys.TAJWEED_COLOURS] ?: false,
            hifzHideMode = prefs[Keys.HIFZ_HIDE_MODE] ?: false,
            spotlightMode = prefs[Keys.SPOTLIGHT_MODE] ?: false,
            lineLockedMode = prefs[Keys.LINE_LOCKED_MODE] ?: false,
            cursorStyle = prefs[Keys.CURSOR_STYLE]?.let { runCatching { ReadingCursorStyle.valueOf(it) }.getOrNull() } ?: ReadingCursorStyle.GLOW,
            hideControlsWhileReading = prefs[Keys.HIDE_CONTROLS] ?: false,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            arabicPageHeadings = prefs[Keys.ARABIC_HEADINGS] ?: true,
            autoScrollEnabled = prefs[Keys.AUTO_SCROLL] ?: true,
            trackingSensitivity = prefs[Keys.SENSITIVITY] ?: 0.72f,
            scrollSpeed = prefs[Keys.SCROLL_SPEED] ?: 1.0f,
            highlightColorArgb = prefs[Keys.HIGHLIGHT_COLOR] ?: 0xFF5B8DEF,
            userName = prefs[Keys.USER_NAME] ?: "قارئ القرآن",
            dailyReminderEnabled = prefs[Keys.DAILY_REMINDER] ?: false,
            lastSurah = prefs[Keys.LAST_SURAH] ?: 1,
            lastAyah = prefs[Keys.LAST_AYAH] ?: 1,
            lastPage = prefs[Keys.LAST_PAGE] ?: 1,
            micOnboardingCompleted = prefs[Keys.MIC_ONBOARDING] ?: false
        )
    }

    suspend fun update(transform: (RecitationSettings) -> RecitationSettings) {
        context.dataStore.edit { prefs ->
            val current = RecitationSettings(
                language = prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() } ?: AppLanguage.AR,
                pageTheme = prefs[Keys.PAGE_THEME]?.let { runCatching { PageTheme.valueOf(it) }.getOrNull() } ?: PageTheme.NIGHT,
                textTone = prefs[Keys.TEXT_TONE]?.let { runCatching { TextTone.valueOf(it) }.getOrNull() } ?: TextTone.STANDARD,
                readingMode = prefs[Keys.READING_MODE]?.let { runCatching { ReadingMode.valueOf(it) }.getOrNull() } ?: ReadingMode.READING,
                arabicSizeSp = prefs[Keys.ARABIC_SIZE] ?: 28f,
                meaningSizeSp = prefs[Keys.MEANING_SIZE] ?: 14f,
                lineSpacingMultiplier = prefs[Keys.LINE_SPACING] ?: 1.65f,
                followRecitation = prefs[Keys.FOLLOW_RECITATION] ?: true,
                showMistakes = prefs[Keys.SHOW_MISTAKES] ?: true,
                tajweedColours = prefs[Keys.TAJWEED_COLOURS] ?: false,
                hifzHideMode = prefs[Keys.HIFZ_HIDE_MODE] ?: false,
                spotlightMode = prefs[Keys.SPOTLIGHT_MODE] ?: false,
                lineLockedMode = prefs[Keys.LINE_LOCKED_MODE] ?: false,
                cursorStyle = prefs[Keys.CURSOR_STYLE]?.let { runCatching { ReadingCursorStyle.valueOf(it) }.getOrNull() } ?: ReadingCursorStyle.GLOW,
                hideControlsWhileReading = prefs[Keys.HIDE_CONTROLS] ?: false,
                keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
                arabicPageHeadings = prefs[Keys.ARABIC_HEADINGS] ?: true,
                autoScrollEnabled = prefs[Keys.AUTO_SCROLL] ?: true,
                trackingSensitivity = prefs[Keys.SENSITIVITY] ?: 0.72f,
                scrollSpeed = prefs[Keys.SCROLL_SPEED] ?: 1.0f,
                highlightColorArgb = prefs[Keys.HIGHLIGHT_COLOR] ?: 0xFF5B8DEF,
                userName = prefs[Keys.USER_NAME] ?: "قارئ القرآن",
                dailyReminderEnabled = prefs[Keys.DAILY_REMINDER] ?: false,
                lastSurah = prefs[Keys.LAST_SURAH] ?: 1,
                lastAyah = prefs[Keys.LAST_AYAH] ?: 1,
                lastPage = prefs[Keys.LAST_PAGE] ?: 1,
                micOnboardingCompleted = prefs[Keys.MIC_ONBOARDING] ?: false
            )
            val next = transform(current)
            prefs[Keys.LANGUAGE] = next.language.name
            prefs[Keys.PAGE_THEME] = next.pageTheme.name
            prefs[Keys.TEXT_TONE] = next.textTone.name
            prefs[Keys.READING_MODE] = next.readingMode.name
            prefs[Keys.ARABIC_SIZE] = next.arabicSizeSp
            prefs[Keys.MEANING_SIZE] = next.meaningSizeSp
            prefs[Keys.LINE_SPACING] = next.lineSpacingMultiplier
            prefs[Keys.FOLLOW_RECITATION] = next.followRecitation
            prefs[Keys.SHOW_MISTAKES] = next.showMistakes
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
            prefs[Keys.HIGHLIGHT_COLOR] = next.highlightColorArgb
            prefs[Keys.USER_NAME] = next.userName
            prefs[Keys.DAILY_REMINDER] = next.dailyReminderEnabled
            prefs[Keys.LAST_SURAH] = next.lastSurah
            prefs[Keys.LAST_AYAH] = next.lastAyah
            prefs[Keys.LAST_PAGE] = next.lastPage
            prefs[Keys.MIC_ONBOARDING] = next.micOnboardingCompleted
        }
    }
}
