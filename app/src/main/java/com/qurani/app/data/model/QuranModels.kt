package com.qurani.app.data.model

import androidx.compose.ui.graphics.Color

enum class PageTheme { NIGHT, CHARCOAL, SEPIA, PAPER }
enum class TextTone { STANDARD, SOFT, WARM }
enum class ReadingMode { READING, TRANSLATION, WORDS }
enum class ReadingCursorStyle { GLOW, GLASS }
enum class AppLanguage(val code: String) { AR("ar"), EN("en") }

data class WordToken(
    val globalIndex: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val pageNumber: Int,
    val originalText: String,
    val normalizedText: String,
    val wordMeaning: String = ""
)

data class Ayah(
    val globalNumber: Int,
    val surahNumber: Int,
    val numberInSurah: Int,
    val textUthmani: String,
    val translationEn: String,
    val tafsirAr: String = "",
    val juz: Int,
    val page: Int,
    val sajda: Boolean = false,
    val words: List<WordToken> = emptyList()
)

data class Surah(
    val number: Int,
    val nameAr: String,
    val nameEn: String,
    val englishTranslation: String,
    val revelationType: String,
    val ayahs: List<Ayah>
)

data class QuranPage(
    val pageNumber: Int,
    val juzNumber: Int,
    val primarySurahNumber: Int,
    val primarySurahNameAr: String,
    val primarySurahNameEn: String,
    val ayahs: List<Ayah>
)

data class RecitationSettings(
    val language: AppLanguage = AppLanguage.AR,
    val pageTheme: PageTheme = PageTheme.NIGHT,
    val textTone: TextTone = TextTone.STANDARD,
    val readingMode: ReadingMode = ReadingMode.READING,
    val arabicSizeSp: Float = 28f,
    val meaningSizeSp: Float = 14f,
    val lineSpacingMultiplier: Float = 1.65f,
    val followRecitation: Boolean = true,
    val showMistakes: Boolean = true,
    val tajweedColours: Boolean = false,
    val hifzHideMode: Boolean = false,
    val spotlightMode: Boolean = false,
    val lineLockedMode: Boolean = false,
    val cursorStyle: ReadingCursorStyle = ReadingCursorStyle.GLOW,
    val hideControlsWhileReading: Boolean = false,
    val keepScreenOn: Boolean = true,
    val arabicPageHeadings: Boolean = true,
    val autoScrollEnabled: Boolean = true,
    val trackingSensitivity: Float = 0.72f,
    val scrollSpeed: Float = 1.0f,
    val highlightColorArgb: Long = 0xFF5B8DEF,
    val userName: String = "قارئ القرآن",
    val dailyReminderEnabled: Boolean = false,
    val lastSurah: Int = 1,
    val lastAyah: Int = 1,
    val lastPage: Int = 1,
    val micOnboardingCompleted: Boolean = false
)

data class ThemeColors(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val border: Color,
    val isDark: Boolean
)

fun resolveThemeColors(theme: PageTheme, tone: TextTone, highlightArgb: Long): ThemeColors {
    val isDark = theme == PageTheme.NIGHT || theme == PageTheme.CHARCOAL
    val bg = when (theme) {
        PageTheme.NIGHT -> Color(0xFF000000)
        PageTheme.CHARCOAL -> Color(0xFF16181D)
        PageTheme.SEPIA -> Color(0xFFF3EBD8)
        PageTheme.PAPER -> Color(0xFFF7F7F5)
    }
    val surface = when (theme) {
        PageTheme.NIGHT -> Color(0xFF141519)
        PageTheme.CHARCOAL -> Color(0xFF20232A)
        PageTheme.SEPIA -> Color(0xFFEBE0C8)
        PageTheme.PAPER -> Color(0xFFFFFFFF)
    }
    val surfaceElevated = when (theme) {
        PageTheme.NIGHT -> Color(0xFF1F2128)
        PageTheme.CHARCOAL -> Color(0xFF2B2F38)
        PageTheme.SEPIA -> Color(0xFFE2D4B7)
        PageTheme.PAPER -> Color(0xFFF0F0EE)
    }
    val textPrimary = if (isDark) {
        when (tone) {
            TextTone.STANDARD -> Color(0xFFF2F3F5)
            TextTone.SOFT -> Color(0xFFD0D3D9)
            TextTone.WARM -> Color(0xFFEDE0C8)
        }
    } else {
        when (tone) {
            TextTone.STANDARD -> Color(0xFF121316)
            TextTone.SOFT -> Color(0xFF34373D)
            TextTone.WARM -> Color(0xFF3B2F1E)
        }
    }
    val textSecondary = if (isDark) Color(0xFF9399A6) else Color(0xFF6B707B)
    val border = if (isDark) Color(0x22FFFFFF) else Color(0x18000000)
    return ThemeColors(
        background = bg,
        surface = surface,
        surfaceElevated = surfaceElevated,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        accent = Color(highlightArgb),
        border = border,
        isDark = isDark
    )
}
