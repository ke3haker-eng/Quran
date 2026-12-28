package com.qurani.app.data.model

import androidx.compose.ui.graphics.Color

enum class PageTheme { NIGHT, CHARCOAL, SEPIA, PAPER }
enum class TextTone { STANDARD, SOFT, WARM }
enum class ReadingMode { READING, TRANSLATION, WORDS }
enum class VerificationLevel {
    LENIENT_WORDS,
    BALANCED,
    STRICT_TAJWEED
}

enum class RecitationPace {
    FAST_HADR,
    BALANCED,
    SLOW_TARTIL
}

enum class ReadingCursorStyle { GLOW, GLASS, LIQUID_GLASS, BUBBLE, UNDERLINE, FRAME }
enum class AyahCardTheme { SEPIA, DARK, EMERALD, LIGHT }
enum class MushafFontStyle { KFGQPC_HAFS_V30, UTHMANIC_HAFS, AMIRI_QURAN, MADANI_15_QPC, MADANI_QCF_V2 }
enum class HifzMaskStyle { DOTTED_LINE, SOFT_PILL, FAINT_HINT }
enum class WordTrackingMode { WORD_BY_WORD, FORWARD_PRIORITY, FREE }
enum class ReadingPreset { FAST_HADR, BALANCED, STRICT_HIFZ, FREE_FOLLOW, TEACHING, CUSTOM }
enum class HifzErrorPolicy { FREE_FLOW, ACCURATE_COUNT, STRICT_HOLD, STRICT_HOLD_BACKTRACK, AUTO_SKIP }
enum class HifzRevealEffect { FADE, SOFT_GLOW, SOFT_SLIDE, INSTANT }
enum class PageTransitionStyle { BOOK_CURL, DEPTH_FADE, CARD_STACK, SNAPPY_SLIDE, INSTANT }
enum class AppLanguage(val code: String) { AR("ar"), EN("en") }

data class MistakeAlert(
    val expectedWord: String,
    val spokenWord: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val wordGlobalIndex: Int,
    val isHifzMasked: Boolean = false
)

data class HifzMistakeRecord(
    val surahNumber: Int,
    val ayahNumber: Int,
    val expectedWord: String,
    val spokenWord: String,
    val reasonAr: String,
    val reasonEn: String
)

data class HifzRangeSegment(
    val surahNumber: Int,
    val surahNameAr: String,
    val surahNameEn: String,
    val startAyah: Int,
    val endAyah: Int,
    val startGlobalWordIndex: Int,
    val endGlobalWordIndex: Int,
    val totalWords: Int
)

data class RecitationHistoryRecord(
    val id: String,
    val timestampMillis: Long,
    val titleAr: String,
    val titleEn: String,
    val totalWords: Int,
    val mistakesCount: Int,
    val accuracyPercent: Int,
    val mistakes: List<HifzMistakeRecord> = emptyList()
)

data class HifzRangeSession(
    val surahNumber: Int,
    val surahNameAr: String,
    val surahNameEn: String,
    val startAyah: Int,
    val endAyah: Int,
    val startGlobalWordIndex: Int,
    val endGlobalWordIndex: Int,
    val totalWords: Int,
    val completed: Boolean = false,
    val mistakesCount: Int = 0,
    val mistakes: List<HifzMistakeRecord> = emptyList(),
    val segments: List<HifzRangeSegment> = emptyList(),
    val currentSegmentIndex: Int = 0
)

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
    val pageTheme: PageTheme = PageTheme.SEPIA,
    val textTone: TextTone = TextTone.STANDARD,
    val readingMode: ReadingMode = ReadingMode.READING,
    val fontStyle: MushafFontStyle = MushafFontStyle.KFGQPC_HAFS_V30,
    val fitMushaf15Lines: Boolean = true,
    val pinchToZoomEnabled: Boolean = true,
    val arabicSizeSp: Float = 22f,
    val meaningSizeSp: Float = 14f,
    val lineSpacingMultiplier: Float = 1.62f,
    val followRecitation: Boolean = true,
    val showMistakes: Boolean = false,
    val lockSurahNoJump: Boolean = true,
    val mutashabihatStrictGuard: Boolean = true,
    val showNextPageHintInHifz: Boolean = false,
    val recordRecitationAudioEnabled: Boolean = false,
    val recordingAutoDeleteDays: Int = 14,
    val showSajdahMarks: Boolean = true,
    val showKhatmahTopProgressBar: Boolean = true,
    val autoCalibrateMicSensitivity: Boolean = false,
    val quietVoiceModeEnabled: Boolean = false,
    val sileroVadEnabled: Boolean = true,
    val errorHapticEnabled: Boolean = true,
    val autoLockSurahEnabled: Boolean = true,
    val autoAdvanceOnSurahEnd: Boolean = true,
    val noiseSuppressionEnabled: Boolean = false,
    val strictHifzMode: Boolean = false,
    val hifzErrorPolicy: HifzErrorPolicy = HifzErrorPolicy.ACCURATE_COUNT,
    val hifzRevealAnimationEnabled: Boolean = true,
    val hifzRevealEffect: HifzRevealEffect = HifzRevealEffect.FADE,
    val hintFirstLetterOnly: Boolean = false,
    val pageTransitionStyle: PageTransitionStyle = PageTransitionStyle.DEPTH_FADE,
    val fastResponseMode: Boolean = true,
    val verificationLevel: VerificationLevel = VerificationLevel.LENIENT_WORDS,
    val recitationPace: RecitationPace = RecitationPace.BALANCED,
    val autoSkipMinorMistakes: Boolean = true,
    val doubleTapFullscreenEnabled: Boolean = true,
    val errorAlertEnabled: Boolean = false,
    val tajweedColours: Boolean = false,
    val hifzHideMode: Boolean = true,
    val spotlightMode: Boolean = true,
    val lineLockedMode: Boolean = false,
    val cursorStyle: ReadingCursorStyle = ReadingCursorStyle.GLOW,
    val hideControlsWhileReading: Boolean = false,
    val keepScreenOn: Boolean = true,
    val arabicPageHeadings: Boolean = true,
    val autoScrollEnabled: Boolean = true,
    val trackingSensitivity: Float = 0.62f,
    val scrollSpeed: Float = 1.0f,
    val audioSpeed: Float = 1.0f,
    val audioLoop: Boolean = false,
    val selectedReciterId: String = "afs",
    val downloadWifiOnly: Boolean = false,
    val activeVoicePackId: String = "builtin",
    val maddDurationHintsEnabled: Boolean = true,
    val tashkeelFeatureFix: Boolean = true,
    val uthmaniMarksFix: Boolean = true,
    val justifyMushafLines: Boolean = true,
    val stayInAyahContext: Boolean = true,
    val prioritizeForwardProgress: Boolean = true,
    val smartBacktrackEnabled: Boolean = true,
    val wordTrackingMode: WordTrackingMode = WordTrackingMode.FORWARD_PRIORITY,
    val hifzMaskStyle: HifzMaskStyle = HifzMaskStyle.SOFT_PILL,
    val floatingMicInFullscreen: Boolean = true,
    val floatingMicDraggable: Boolean = true,
    val khatmahDailyPages: Int = 4,
    val khatmahStartMillis: Long = 0L,
    val highlightColorArgb: Long = 0xFF3E7BFA,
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
        PageTheme.SEPIA -> Color(0xFFF5ECD8)
        PageTheme.PAPER -> Color(0xFFFAF9F6)
    }
    val surface = when (theme) {
        PageTheme.NIGHT -> Color(0xFF121318)
        PageTheme.CHARCOAL -> Color(0xFF20232A)
        PageTheme.SEPIA -> Color(0xFFECE0C6)
        PageTheme.PAPER -> Color(0xFFFFFFFF)
    }
    val surfaceElevated = when (theme) {
        PageTheme.NIGHT -> Color(0xFF1D1F27)
        PageTheme.CHARCOAL -> Color(0xFF2B2F38)
        PageTheme.SEPIA -> Color(0xFFE3D3B2)
        PageTheme.PAPER -> Color(0xFFF1EFEA)
    }
    val textPrimary = if (isDark) {
        when (tone) {
            TextTone.STANDARD -> Color(0xFFF6F7F9)
            TextTone.SOFT -> Color(0xFFB4BAC6)
            TextTone.WARM -> Color(0xFFF4DCAC)
        }
    } else {
        when (tone) {
            TextTone.STANDARD -> Color(0xFF111215)
            TextTone.SOFT -> Color(0xFF4A4F5A)
            TextTone.WARM -> Color(0xFF5D3A1A)
        }
    }
    val textSecondary = if (isDark) Color(0xFF9399A6) else Color(0xFF6B707B)
    val border = if (isDark) Color(0x26FFFFFF) else Color(0x1C000000)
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
