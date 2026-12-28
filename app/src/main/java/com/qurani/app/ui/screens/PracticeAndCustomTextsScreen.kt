package com.qurani.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qurani.app.R
import com.qurani.app.data.local.ArabicNormalizer
import com.qurani.app.data.local.AyahNoteEntity
import com.qurani.app.data.local.AyahWeakAreaEntity
import com.qurani.app.data.local.AzkarData
import com.qurani.app.data.local.BookmarkEntity
import com.qurani.app.data.local.CustomTextEntity
import com.qurani.app.data.local.MutashabihatData
import android.content.Intent
import android.media.MediaPlayer
import androidx.core.content.FileProvider
import com.qurani.app.data.local.QuraniStorageHelper
import com.qurani.app.data.local.RecitationRecorder
import com.qurani.app.data.local.RecitationSessionEntity
import com.qurani.app.voice.OnlineReciterCatalog
import com.qurani.app.voice.ReciterInfo
import kotlinx.coroutines.launch
import com.qurani.app.data.model.AppLanguage
import com.qurani.app.data.model.Ayah
import com.qurani.app.data.model.RecitationHistoryRecord
import androidx.compose.material3.Checkbox
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.qurani.app.data.model.RecitationSettings
import com.qurani.app.data.model.Surah
import com.qurani.app.data.model.ThemeColors
import com.qurani.app.data.model.WordToken
import com.qurani.app.ui.i18n.AppStrings
import com.qurani.app.ui.theme.QuraniFonts
import com.qurani.app.voice.AVAILABLE_RECITERS
import com.qurani.app.voice.VoiceEngineState

@Composable
fun PracticeScreen(
    settings: RecitationSettings,
    themeColors: ThemeColors,
    strings: AppStrings,
    surahs: List<Surah>,
    sessions: List<RecitationSessionEntity>,
    weakAreas: List<AyahWeakAreaEntity>,
    bookmarks: List<BookmarkEntity>,
    ayahNotes: List<AyahNoteEntity>,
    customTexts: List<CustomTextEntity>,
    playingSurah: Int?,
    downloadingProgress: Map<Int, Float> = emptyMap(),
    audioDownloadedTick: Int = 0,
    audioDownloadError: String? = null,
    isSurahDownloaded: (Int) -> Boolean = { false },
    isSurahBundled: (Int) -> Boolean = { false },
    getSurahSizeMb: (Int) -> Float = { 0f },
    getTotalDownloadedMb: () -> Float = { 0f },
    onDownloadSurah: (Int) -> Unit = {},
    onDownloadMultipleSurahs: (List<Int>) -> Unit = {},
    onCancelDownload: (Int) -> Unit = {},
    onDeleteSurahAudio: (Int) -> Unit = {},
    onUpdateSettings: ((RecitationSettings) -> RecitationSettings) -> Unit = {},
    voiceState: VoiceEngineState,
    onContinueMushaf: () -> Unit,
    onOpenPrayerTimes: () -> Unit = {},
    onOpenPage: (Int) -> Unit,
    onOpenSurah: (Int) -> Unit,
    onStartHifzRangeDrill: (Int, Int, Int, Boolean) -> Unit,
    onStartMultiHifzRangeDrill: (List<Triple<Int, Int, Int>>, Boolean) -> Unit = { specs, m -> specs.firstOrNull()?.let { onStartHifzRangeDrill(it.first, it.second, it.third, m) } },
    recitationHistory: List<RecitationHistoryRecord> = emptyList(),
    onClearRecitationHistory: () -> Unit = {},
    onUpdateKhatmahDailyPages: (Int) -> Unit,
    onToggleSurahAudio: (Int) -> Unit,
    onMarkWeakMastered: (String) -> Unit,
    onSaveCustomText: (Long, String, String, String, String) -> Unit,
    onDeleteCustomText: (CustomTextEntity) -> Unit,
    onToggleRecite: () -> Unit
) {
    val context = LocalContext.current
    val totalXp = sessions.sumOf { it.xpEarned }
    val streak = if (sessions.isEmpty()) 0 else 1
    val lastSurah = surahs.firstOrNull { it.number == settings.lastSurah }

    var showEditor by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<CustomTextEntity?>(null) }
    var activeCustomReader by remember { mutableStateOf<CustomTextEntity?>(null) }
    var showMutashabihat by remember { mutableStateOf(false) }
    var showAzkar by remember { mutableStateOf(false) }
    var showReciteTogether by remember { mutableStateOf(false) }
    var showImitateSheet by remember { mutableStateOf(false) }
    var showAudioManager by remember { mutableStateOf(false) }
    var showHifzRangeDialog by remember { mutableStateOf(false) }
    var showRecitationHistory by remember { mutableStateOf(false) }
    var showRecordingsManager by remember { mutableStateOf(false) }
    var showDownloadsLibrary by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { content ->
                val title = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Imported Text"
                onSaveCustomText(0L, title, "Imported", content, settings.language.code)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(themeColors.background)
            .verticalScroll(rememberScrollState())
            .padding(top = 48.dp, start = 18.dp, end = 18.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(R.drawable.ic_waveform), null, tint = themeColors.textPrimary, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(painterResource(R.drawable.ic_xp), null, tint = Color.Unspecified, modifier = Modifier.size(20.dp))
                Text("$totalXp", color = themeColors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.width(24.dp))
            Icon(painterResource(R.drawable.ic_streak), null, tint = Color.Unspecified, modifier = Modifier.size(20.dp))
            if (streak > 0) {
                Spacer(modifier = Modifier.width(4.dp))
                Text("$streak", color = Color(0xFFF5B041), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }

        PracticePrayerTimesCard(
            onOpenPrayerTimes = onOpenPrayerTimes
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "${strings.salaamGreeting} ${settings.userName}",
                color = themeColors.textPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = QuraniFonts.uiArabic(context)
            )
            Text(
                text = strings.beginAgainHint,
                color = themeColors.textSecondary,
                fontSize = 14.sp,
                fontFamily = QuraniFonts.uiArabic(context)
            )
        }

        // Continue Reading Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = themeColors.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, themeColors.border, RoundedCornerShape(24.dp))
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF3EFE6))
                        .padding(16.dp)
                ) {
                    val sampleText = lastSurah?.ayahs?.take(2)?.joinToString(" ۝ ") { it.textUthmani }
                        ?: strings.bismillah
                    Text(
                        text = sampleText,
                        color = Color(0xFF1E1E1E),
                        fontSize = 18.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        fontFamily = QuraniFonts.uthmanic(context)
                    )
                }
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = lastSurah?.nameEn ?: "Al-Fatiha",
                                color = themeColors.textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${strings.surahLabel} ${settings.lastSurah} • ${strings.pageLabel} ${settings.lastPage}",
                                color = themeColors.textSecondary,
                                fontSize = 12.sp,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        }
                        Text(
                            text = lastSurah?.nameAr ?: "سورة الفاتحة",
                            color = themeColors.textPrimary,
                            fontSize = 18.sp,
                            fontFamily = QuraniFonts.uthmanic(context)
                        )
                    }

                    Button(
                        onClick = onContinueMushaf,
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE7E9EE),
                            contentColor = Color(0xFF141519)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = strings.continueBtn,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }
                }
            }
        }

        // Today Goal Ring
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF0A1612),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF1C3B2F), RoundedCornerShape(22.dp))
                .clickable { onOpenSurah(18) }
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Box(modifier = Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(Color(0xFF1B3A2E), 0f, 360f, false, style = Stroke(width = 16f, cap = StrokeCap.Round))
                        drawArc(Color(0xFF4ADE80), -90f, 35f, false, style = Stroke(width = 16f, cap = StrokeCap.Round))
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.alKahfGoal,
                        color = Color(0xFF4ADE80),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                    Text(
                        text = strings.everyFriday,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                }
            }
        }

        // Practice & Hifz Tools
        Text(
            text = strings.practiceSection,
            color = themeColors.textPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = QuraniFonts.uiArabic(context)
        )

        // Theme-reactive vector hero artwork (Open Quran + golden sound waveform)
        PracticeHeroArtwork(
            themeColors = themeColors,
            isAr = settings.language == AppLanguage.AR
        )

        // Group 1: Hifz & Recitation
        Text(
            text = if (settings.language == AppLanguage.AR) "التسميع والحفظ" else "Hifz & Recitation",
            color = themeColors.accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = QuraniFonts.uiArabic(context)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BentoActionTile(
                title = strings.hifzRangeTitle,
                subtitle = strings.hifzRangeSubtitle,
                iconRes = R.drawable.ic_mic,
                accentColor = themeColors.accent,
                themeColors = themeColors,
                highlighted = true,
                modifier = Modifier.weight(1.25f),
                onClick = { showHifzRangeDialog = true }
            )
            BentoActionTile(
                title = strings.recitationHistoryTitle,
                subtitle = if (recitationHistory.isEmpty()) strings.noRecitationHistory else "${recitationHistory.size}",
                iconRes = R.drawable.ic_xp,
                accentColor = Color(0xFF2E9E6B),
                themeColors = themeColors,
                highlighted = false,
                modifier = Modifier.weight(0.95f),
                onClick = { showRecitationHistory = true }
            )
        }
        PracticeActionCard(
            title = strings.reciteTogetherTitle,
            subtitle = strings.reciteTogetherSubtitle,
            iconRes = R.drawable.ic_profile,
            themeColors = themeColors,
            onClick = { showReciteTogether = true }
        )

        // Group 2: Audio & Files
        Text(
            text = if (settings.language == AppLanguage.AR) "الصوتيات والملفات" else "Audio & Files",
            color = themeColors.accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = QuraniFonts.uiArabic(context)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BentoActionTile(
                title = strings.imitateTitle,
                subtitle = strings.imitateSubtitle,
                iconRes = R.drawable.ic_practice,
                accentColor = Color(0xFF3E7BFA),
                themeColors = themeColors,
                modifier = Modifier.weight(1f),
                onClick = { showImitateSheet = true }
            )
            BentoActionTile(
                title = strings.audioManagerTitle,
                subtitle = strings.audioManagerSubtitle,
                iconRes = R.drawable.ic_download,
                accentColor = Color(0xFF0EA5E9),
                themeColors = themeColors,
                modifier = Modifier.weight(1f),
                onClick = { showAudioManager = true }
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val recCount = remember(showRecordingsManager) {
                RecitationRecorder(context).listRecordings().size
            }
            BentoActionTile(
                title = if (settings.language == AppLanguage.AR) "تسجيلاتي الصوتية" else "My Recordings",
                subtitle = if (settings.language == AppLanguage.AR) {
                    if (recCount > 0) "$recCount تسجيل محفوظ" else "تشغيل وإدارة تسجيلات التسميع"
                } else {
                    if (recCount > 0) "$recCount saved" else "Play & manage recordings"
                },
                iconRes = R.drawable.ic_mic,
                accentColor = Color(0xFFEC4899),
                themeColors = themeColors,
                modifier = Modifier.weight(1f),
                onClick = { showRecordingsManager = true }
            )
            BentoActionTile(
                title = if (settings.language == AppLanguage.AR) "مكتبة التنزيلات" else "Downloads Library",
                subtitle = "Download/Qurani",
                iconRes = R.drawable.ic_download,
                accentColor = Color(0xFF14B8A6),
                themeColors = themeColors,
                modifier = Modifier.weight(1f),
                onClick = {
                    QuraniStorageHelper.ensureFolderStructure(context)
                    showDownloadsLibrary = true
                }
            )
        }

        // Group 3: Wird & Review
        Text(
            text = if (settings.language == AppLanguage.AR) "الورد والمراجعة" else "Wird & Review",
            color = themeColors.accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = QuraniFonts.uiArabic(context)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BentoActionTile(
                title = strings.mutashabihatTitle,
                subtitle = strings.mutashabihatSubtitle,
                iconRes = R.drawable.ic_surah,
                accentColor = Color(0xFFD97706),
                themeColors = themeColors,
                modifier = Modifier.weight(1f),
                onClick = { showMutashabihat = true }
            )
            BentoActionTile(
                title = strings.azkarTitle,
                subtitle = strings.azkarSubtitle,
                iconRes = R.drawable.ic_xp,
                accentColor = Color(0xFF8B5CF6),
                themeColors = themeColors,
                modifier = Modifier.weight(1f),
                onClick = { showAzkar = true }
            )
        }

        // Khatmah Planner Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = themeColors.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, themeColors.border, RoundedCornerShape(22.dp))
        ) {
            val dailyPages = settings.khatmahDailyPages.coerceIn(1, 30)
            val remainingPages = (604 - settings.lastPage).coerceAtLeast(0)
            val daysLeft = ((remainingPages + dailyPages - 1) / dailyPages).coerceAtLeast(1)
            val progressPct = ((settings.lastPage.toFloat() / 604f) * 100f).toInt().coerceIn(0, 100)
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.khatmahTitle,
                        color = themeColors.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                    Text(
                        text = "$progressPct% • $daysLeft ${strings.khatmahRemainingDays}",
                        color = themeColors.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(themeColors.surfaceElevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((settings.lastPage.toFloat() / 604f).coerceIn(0.02f, 1f))
                            .height(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(themeColors.accent)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$dailyPages ${strings.khatmahDailyPages}",
                        color = themeColors.textSecondary,
                        fontSize = 13.sp,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onUpdateKhatmahDailyPages((dailyPages - 1).coerceAtLeast(1)) },
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("-") }
                        OutlinedButton(
                            onClick = { onUpdateKhatmahDailyPages((dailyPages + 1).coerceAtMost(30)) },
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("+") }
                    }
                }
            }
        }



        // Weak Areas / Spaced Repetition Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = themeColors.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, themeColors.border, RoundedCornerShape(22.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.weakAreasTitle,
                    color = themeColors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                if (weakAreas.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Canvas(modifier = Modifier.size(34.dp)) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            drawCircle(
                                color = themeColors.accent.copy(alpha = 0.14f),
                                radius = size.minDimension * 0.48f,
                                center = Offset(cx, cy)
                            )
                            drawLine(
                                color = themeColors.accent,
                                start = Offset(cx - 7f, cy + 1f),
                                end = Offset(cx - 2f, cy + 6f),
                                strokeWidth = 2.8f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = themeColors.accent,
                                start = Offset(cx - 2f, cy + 6f),
                                end = Offset(cx + 8f, cy - 5f),
                                strokeWidth = 2.8f,
                                cap = StrokeCap.Round
                            )
                        }
                        Text(
                            text = strings.weakAreasEmpty,
                            color = themeColors.textSecondary,
                            fontSize = 13.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }
                } else {
                    weakAreas.take(5).forEach { w ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(themeColors.surfaceElevated)
                                .clickable { onOpenPage(w.pageNumber) }
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${strings.surahLabel} ${w.surahNumber} • ${w.ayahNumber} (${strings.pageLabel} ${w.pageNumber})",
                                color = themeColors.textPrimary,
                                fontSize = 13.sp,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                            TextButton(onClick = { onMarkWeakMastered(w.ayahKey) }) {
                                Text(strings.deleteBtn, color = Color(0xFF4ADE80), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Bookmarks & Personal Notes Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = themeColors.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, themeColors.border, RoundedCornerShape(22.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.bookmarksTitle,
                    color = themeColors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                if (bookmarks.isEmpty() && ayahNotes.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Canvas(modifier = Modifier.size(34.dp)) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            drawCircle(
                                color = themeColors.accent.copy(alpha = 0.14f),
                                radius = size.minDimension * 0.48f,
                                center = Offset(cx, cy)
                            )
                            drawRoundRect(
                                color = themeColors.accent,
                                topLeft = Offset(cx - 6f, cy - 9f),
                                size = androidx.compose.ui.geometry.Size(12f, 17f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.5f, 2.5f),
                                style = Stroke(width = 2.4f)
                            )
                            drawLine(
                                color = themeColors.accent,
                                start = Offset(cx - 5f, cy + 8f),
                                end = Offset(cx, cy + 3.5f),
                                strokeWidth = 2.2f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = themeColors.accent,
                                start = Offset(cx + 5f, cy + 8f),
                                end = Offset(cx, cy + 3.5f),
                                strokeWidth = 2.2f,
                                cap = StrokeCap.Round
                            )
                        }
                        Text(
                            text = strings.bookmarksEmpty,
                            color = themeColors.textSecondary,
                            fontSize = 13.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }
                } else {
                    bookmarks.take(4).forEach { b ->
                        val sName = surahs.firstOrNull { it.number == b.surahNumber }?.nameAr ?: "${strings.surahLabel} ${b.surahNumber}"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(themeColors.surfaceElevated)
                                .clickable { onOpenPage(b.pageNumber) }
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$sName • ${ArabicNormalizer.toArabicIndicDigits(b.ayahNumber)}",
                                color = themeColors.textPrimary,
                                fontSize = 13.sp,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                            Text(
                                text = "${strings.pageLabel} ${ArabicNormalizer.toArabicIndicDigits(b.pageNumber)}",
                                color = themeColors.accent,
                                fontSize = 12.sp,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        }
                    }
                    ayahNotes.take(3).forEach { note ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(themeColors.surfaceElevated)
                                .clickable { onOpenPage(note.pageNumber) }
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${strings.surahLabel} ${note.surahNumber}:${note.ayahNumber}",
                                color = themeColors.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                            Text(
                                text = note.noteText,
                                color = themeColors.textPrimary,
                                fontSize = 13.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        }
                    }
                }
            }
        }

        // Custom Texts Library Section
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = themeColors.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, themeColors.border, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(painterResource(R.drawable.ic_notes), null, tint = themeColors.accent)
                    Column {
                        Text(
                            text = strings.customTextsTitle,
                            color = themeColors.textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                        Text(
                            text = strings.customTextsSubtitle,
                            color = themeColors.textSecondary,
                            fontSize = 12.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            editingItem = null
                            showEditor = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = themeColors.accent),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(painterResource(R.drawable.ic_add), null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.addText, fontFamily = QuraniFonts.uiArabic(context))
                    }
                    OutlinedButton(
                        onClick = { filePicker.launch(arrayOf("text/plain", "application/json")) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(painterResource(R.drawable.ic_upload), null, tint = themeColors.textPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.importFile, color = themeColors.textPrimary, fontFamily = QuraniFonts.uiArabic(context))
                    }
                }

                customTexts.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(themeColors.surfaceElevated)
                            .clickable { activeCustomReader = item }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                color = themeColors.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                            Text(
                                text = item.category,
                                color = themeColors.textSecondary,
                                fontSize = 12.sp,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        }
                        Row {
                            IconButton(onClick = {
                                editingItem = item
                                showEditor = true
                            }) {
                                Icon(painterResource(R.drawable.ic_edit), null, tint = themeColors.textSecondary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteCustomText(item) }) {
                                Icon(painterResource(R.drawable.ic_delete), null, tint = Color(0xFFE05263), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(112.dp))
    }

    if (showHifzRangeDialog) {
        var selectedSurahNum by remember { mutableIntStateOf(settings.lastSurah.coerceIn(1, 114)) }
        val selectedSurahObj = surahs.firstOrNull { it.number == selectedSurahNum }
        val maxAyahs = selectedSurahObj?.ayahs?.size?.coerceAtLeast(1) ?: 286
        var startAyahInput by remember { mutableStateOf("1") }
        var endAyahInput by remember(selectedSurahNum) { mutableStateOf(maxAyahs.toString()) }
        var maskWords by remember { mutableStateOf(true) }
        var showSurahPicker by remember { mutableStateOf(false) }
        var surahSearch by remember { mutableStateOf("") }
        var queuedSegments by remember { mutableStateOf<List<Triple<Int, Int, Int>>>(emptyList()) }

        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = themeColors.textPrimary,
            unfocusedTextColor = themeColors.textPrimary,
            focusedLabelColor = themeColors.accent,
            unfocusedLabelColor = themeColors.textSecondary,
            focusedBorderColor = themeColors.accent,
            unfocusedBorderColor = themeColors.border,
            cursorColor = themeColors.accent
        )

        AlertDialog(
            onDismissRequest = { showHifzRangeDialog = false },
            containerColor = themeColors.surface,
            title = {
                Text(
                    text = strings.hifzRangeTitle,
                    color = themeColors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Surah Picker Button
                    val surahDisplayName = selectedSurahObj?.let {
                        if (settings.language == AppLanguage.AR) "${it.number}. ${it.nameAr}" else "${it.number}. ${it.nameEn}"
                    } ?: "${strings.surahLabel} $selectedSurahNum"
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = themeColors.surfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, themeColors.border, RoundedCornerShape(14.dp))
                            .clickable { showSurahPicker = !showSurahPicker }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = surahDisplayName,
                                color = themeColors.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                            Icon(
                                painter = painterResource(R.drawable.ic_chevron_down),
                                contentDescription = null,
                                tint = themeColors.textSecondary
                            )
                        }
                    }

                    if (showSurahPicker) {
                        OutlinedTextField(
                            value = surahSearch,
                            onValueChange = { surahSearch = it },
                            label = { Text(strings.selectSurahLabel, fontFamily = QuraniFonts.uiArabic(context)) },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val filteredSurahs = surahs.filter {
                            surahSearch.isBlank() ||
                                it.nameAr.contains(surahSearch) ||
                                it.nameEn.contains(surahSearch, ignoreCase = true) ||
                                it.number.toString() == surahSearch.trim()
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            filteredSurahs.forEach { s ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (s.number == selectedSurahNum) themeColors.accent.copy(alpha = 0.16f) else Color.Transparent)
                                        .clickable {
                                            selectedSurahNum = s.number
                                            startAyahInput = "1"
                                            endAyahInput = s.ayahs.size.coerceAtLeast(1).toString()
                                            showSurahPicker = false
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${s.number}. ${if (settings.language == AppLanguage.AR) s.nameAr else s.nameEn}",
                                        color = themeColors.textPrimary,
                                        fontSize = 14.sp,
                                        fontFamily = QuraniFonts.uiArabic(context)
                                    )
                                    Text(
                                        text = "${s.ayahs.size} ${strings.ayahsCount}",
                                        color = themeColors.textSecondary,
                                        fontSize = 12.sp,
                                        fontFamily = QuraniFonts.uiArabic(context)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = startAyahInput,
                            onValueChange = { startAyahInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text(strings.startAyahLabel, fontFamily = QuraniFonts.uiArabic(context)) },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endAyahInput,
                            onValueChange = { endAyahInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text(strings.endAyahLabel, fontFamily = QuraniFonts.uiArabic(context)) },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val startNum = (startAyahInput.toIntOrNull() ?: 1).coerceIn(1, maxAyahs)
                            val endNum = (endAyahInput.toIntOrNull() ?: maxAyahs).coerceIn(startNum, maxAyahs)
                            queuedSegments = queuedSegments + Triple(selectedSurahNum, startNum, endNum)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("+ ${strings.addSurahRangeBtn}", fontFamily = QuraniFonts.uiArabic(context))
                    }

                    if (queuedSegments.isNotEmpty()) {
                        Text(
                            text = "${strings.selectedRangesLabel} (${queuedSegments.size})",
                            color = themeColors.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            queuedSegments.forEachIndexed { idx, (sNum, a1, a2) ->
                                val sObj = surahs.firstOrNull { it.number == sNum }
                                val sName = if (settings.language == AppLanguage.AR) (sObj?.nameAr ?: "$sNum") else (sObj?.nameEn ?: "$sNum")
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(themeColors.surfaceElevated)
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$sName ($a1 - $a2)",
                                        color = themeColors.textPrimary,
                                        fontSize = 12.sp,
                                        fontFamily = QuraniFonts.uiArabic(context)
                                    )
                                    IconButton(
                                        onClick = { queuedSegments = queuedSegments.filterIndexed { i, _ -> i != idx } },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(painterResource(R.drawable.ic_close), null, tint = Color(0xFFE05263), modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.hifzMaskWordsOption,
                            color = themeColors.textPrimary,
                            fontSize = 13.sp,
                            fontFamily = QuraniFonts.uiArabic(context),
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = maskWords, onCheckedChange = { maskWords = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val startNum = (startAyahInput.toIntOrNull() ?: 1).coerceIn(1, maxAyahs)
                    val endNum = (endAyahInput.toIntOrNull() ?: maxAyahs).coerceIn(startNum, maxAyahs)
                    val finalList = if (queuedSegments.isEmpty()) {
                        listOf(Triple(selectedSurahNum, startNum, endNum))
                    } else {
                        queuedSegments
                    }
                    showHifzRangeDialog = false
                    onStartMultiHifzRangeDrill(finalList, maskWords)
                }) {
                    Text(strings.startDrillBtn, fontFamily = QuraniFonts.uiArabic(context))
                }
            },
            dismissButton = {
                TextButton(onClick = { showHifzRangeDialog = false }) {
                    Text(strings.cancelBtn, color = themeColors.textPrimary, fontFamily = QuraniFonts.uiArabic(context))
                }
            }
        )
    }

    if (showAudioManager) {
        AudioManagerDialog(
            surahs = surahs,
            settings = settings,
            themeColors = themeColors,
            strings = strings,
            playingSurah = playingSurah,
            downloadingProgress = downloadingProgress,
            audioDownloadedTick = audioDownloadedTick,
            audioDownloadError = audioDownloadError,
            isSurahDownloaded = isSurahDownloaded,
            isSurahBundled = isSurahBundled,
            getSurahSizeMb = getSurahSizeMb,
            getTotalDownloadedMb = getTotalDownloadedMb,
            onDownloadSurah = onDownloadSurah,
            onDownloadMultipleSurahs = onDownloadMultipleSurahs,
            onCancelDownload = onCancelDownload,
            onDeleteSurahAudio = onDeleteSurahAudio,
            onToggleSurahAudio = onToggleSurahAudio,
            onUpdateSettings = onUpdateSettings,
            onClose = { showAudioManager = false }
        )
    }

    if (showImitateSheet) {
        val juz29And30 = surahs.filter { it.number in 67..114 }
        AlertDialog(
            onDismissRequest = { showImitateSheet = false },
            containerColor = themeColors.surface,
            title = { Text(strings.imitateTitle, color = themeColors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.height(360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    juz29And30.forEach { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(themeColors.surfaceElevated)
                                .clickable {
                                    showImitateSheet = false
                                    onOpenSurah(s.number)
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${s.number}. ${s.nameAr}", color = themeColors.textPrimary, fontFamily = QuraniFonts.uthmanic(context))
                            IconButton(onClick = { onToggleSurahAudio(s.number) }) {
                                Icon(
                                    painterResource(if (playingSurah == s.number) R.drawable.ic_stop else R.drawable.ic_practice),
                                    null,
                                    tint = themeColors.accent
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showImitateSheet = false }) { Text(strings.cancelBtn) }
            }
        )
    }


    if (showRecitationHistory) {
        var expandedRecordId by remember { mutableStateOf<String?>(null) }
        val dateFmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }
        AlertDialog(
            onDismissRequest = { showRecitationHistory = false },
            containerColor = themeColors.surface,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.recitationHistoryTitle,
                        color = themeColors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                    if (recitationHistory.isNotEmpty()) {
                        TextButton(onClick = onClearRecitationHistory) {
                            Text(strings.clearHistoryBtn, color = Color(0xFFE05263), fontSize = 12.sp, fontFamily = QuraniFonts.uiArabic(context))
                        }
                    }
                }
            },
            text = {
                if (recitationHistory.isEmpty()) {
                    Text(
                        text = strings.noRecitationHistory,
                        color = themeColors.textSecondary,
                        fontSize = 13.sp,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(recitationHistory, key = { it.id }) { rec ->
                            val isExp = expandedRecordId == rec.id
                            val title = if (settings.language == AppLanguage.AR) rec.titleAr else rec.titleEn
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(themeColors.surfaceElevated)
                                    .clickable { expandedRecordId = if (isExp) null else rec.id }
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = title,
                                            color = themeColors.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            fontFamily = QuraniFonts.uiArabic(context)
                                        )
                                        Text(
                                            text = "${dateFmt.format(Date(rec.timestampMillis))} • ${strings.accuracyLabel}: ${rec.accuracyPercent}%",
                                            color = themeColors.textSecondary,
                                            fontSize = 11.sp,
                                            fontFamily = QuraniFonts.uiArabic(context)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (rec.mistakesCount == 0) Color(0xFF2E9E6B).copy(alpha = 0.16f) else Color(0xFFE05263).copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "${rec.mistakesCount}",
                                            color = if (rec.mistakesCount == 0) Color(0xFF2E9E6B) else Color(0xFFE05263),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (isExp && rec.mistakes.isNotEmpty()) {
                                    Text(
                                        text = strings.mistakesLogLabel,
                                        color = themeColors.accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = QuraniFonts.uiArabic(context)
                                    )
                                    rec.mistakes.take(15).forEach { m ->
                                        val sName = surahs.firstOrNull { it.number == m.surahNumber }?.nameAr ?: "${m.surahNumber}"
                                        Text(
                                            text = "• $sName (${m.ayahNumber}): ${m.expectedWord} ← ${m.spokenWord}",
                                            color = themeColors.textPrimary,
                                            fontSize = 11.sp,
                                            fontFamily = QuraniFonts.uiArabic(context)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRecitationHistory = false }) {
                    Text(strings.cancelBtn, fontFamily = QuraniFonts.uiArabic(context))
                }
            }
        )
    }

    if (showRecordingsManager) {
        RecordingsManagerDialog(
            isAr = settings.language == AppLanguage.AR,
            themeColors = themeColors,
            onClose = { showRecordingsManager = false }
        )
    }

    if (showDownloadsLibrary) {
        DownloadsLibraryDialog(
            isAr = settings.language == AppLanguage.AR,
            themeColors = themeColors,
            surahs = surahs,
            onClose = { showDownloadsLibrary = false }
        )
    }

    if (showMutashabihat) {
        AlertDialog(
            onDismissRequest = { showMutashabihat = false },
            containerColor = themeColors.surface,
            title = { Text(strings.mutashabihatTitle, color = themeColors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.height(380.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MutashabihatData.pairs.forEach { pair ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(themeColors.surfaceElevated)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (settings.language == AppLanguage.AR) pair.titleAr else pair.titleEn,
                                color = themeColors.accent,
                                fontWeight = FontWeight.Bold
                            )
                            Text("${pair.refA}: ${pair.verseA}", color = themeColors.textPrimary, fontSize = 14.sp, fontFamily = QuraniFonts.uthmanic(context))
                            Text("${pair.refB}: ${pair.verseB}", color = themeColors.textPrimary, fontSize = 14.sp, fontFamily = QuraniFonts.uthmanic(context))
                            HorizontalDivider(color = themeColors.border)
                            Text(
                                text = if (settings.language == AppLanguage.AR) pair.differenceNoteAr else pair.differenceNoteEn,
                                color = themeColors.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMutashabihat = false }) { Text(strings.cancelBtn) }
            }
        )
    }

    if (showAzkar) {
        var tasbihCount by remember { mutableIntStateOf(0) }
        AlertDialog(
            onDismissRequest = { showAzkar = false },
            containerColor = themeColors.surface,
            title = { Text(strings.azkarTitle, color = themeColors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.height(380.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { tasbihCount++ },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(54.dp)
                    ) {
                        Text("${strings.azkarTitle}: $tasbihCount", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                    AzkarData.items.forEach { z ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(themeColors.surfaceElevated)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(z.categoryAr, color = themeColors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(z.textAr, color = themeColors.textPrimary, fontSize = 16.sp, fontFamily = QuraniFonts.uthmanic(context))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAzkar = false }) { Text(strings.cancelBtn) }
            }
        )
    }

    if (showReciteTogether) {
        var activePlayer by remember { mutableIntStateOf(1) }
        AlertDialog(
            onDismissRequest = { showReciteTogether = false },
            containerColor = themeColors.surface,
            title = { Text(strings.reciteTogetherTitle, color = themeColors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = if (activePlayer == 1) "دور القارئ الأول" else "دور القارئ الثاني",
                        color = themeColors.accent,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.reciteTogetherSubtitle,
                        color = themeColors.textSecondary,
                        fontSize = 13.sp
                    )
                    Button(
                        onClick = { activePlayer = if (activePlayer == 1) 2 else 1 },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("الآية التالية / تمرير الدور")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReciteTogether = false }) { Text(strings.cancelBtn) }
            }
        )
    }

    if (showEditor) {
        CustomTextEditorDialog(
            initial = editingItem,
            strings = strings,
            onDismiss = { showEditor = false },
            onSave = { title, cat, body ->
                onSaveCustomText(editingItem?.id ?: 0L, title, cat, body, settings.language.code)
                showEditor = false
            }
        )
    }

    activeCustomReader?.let { item ->
        CustomTextReaderDialog(
            item = item,
            settings = settings,
            themeColors = themeColors,
            strings = strings,
            voiceState = voiceState,
            onToggleRecite = onToggleRecite,
            onClose = { activeCustomReader = null }
        )
    }
}

@Composable
private fun BentoActionTile(
    title: String,
    subtitle: String,
    iconRes: Int,
    accentColor: Color,
    themeColors: ThemeColors,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (highlighted) accentColor.copy(alpha = 0.12f) else themeColors.surface,
        modifier = modifier
            .height(142.dp)
            .border(
                width = if (highlighted) 1.4.dp else 1.dp,
                color = if (highlighted) accentColor.copy(alpha = 0.5f) else themeColors.border,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(iconRes), null, tint = accentColor, modifier = Modifier.size(20.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = themeColors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                Text(
                    text = subtitle,
                    color = themeColors.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
            }
        }
    }
}

@Composable
private fun PracticeActionCard(
    title: String,
    subtitle: String,
    iconRes: Int,
    themeColors: ThemeColors,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = themeColors.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, themeColors.border, RoundedCornerShape(22.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(themeColors.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(iconRes), null, tint = themeColors.accent, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = themeColors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                Text(
                    text = subtitle,
                    color = themeColors.textSecondary,
                    fontSize = 12.sp,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
            }
            Icon(painterResource(R.drawable.ic_back), null, tint = themeColors.textSecondary)
        }
    }
}

@Composable
private fun CustomTextEditorDialog(
    initial: CustomTextEntity?,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "") }
    var body by remember { mutableStateOf(initial?.body ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.addText else strings.editBtn) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.titleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text(strings.categoryLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text(strings.bodyLabel) },
                    minLines = 5,
                    maxLines = 9,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank() && body.isNotBlank()) onSave(title, category, body) }
            ) {
                Text(strings.saveBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelBtn) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomTextReaderDialog(
    item: CustomTextEntity,
    settings: RecitationSettings,
    themeColors: ThemeColors,
    strings: AppStrings,
    voiceState: VoiceEngineState,
    onToggleRecite: () -> Unit,
    onClose: () -> Unit
) {
    var activeWordIdx by remember { mutableIntStateOf(0) }
    val words = remember(item.body) {
        item.body.trim().split(Regex("\\s+")).mapIndexed { idx, w ->
            WordToken(
                globalIndex = idx,
                surahNumber = 0,
                ayahNumber = 1,
                pageNumber = 1,
                originalText = w,
                normalizedText = ArabicNormalizer.normalizeForComparison(w)
            )
        }
    }

    AlertDialog(
        onDismissRequest = onClose,
        containerColor = themeColors.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(item.title, color = themeColors.textPrimary, fontWeight = FontWeight.Bold)
                IconButton(onClick = onClose) {
                    Icon(painterResource(R.drawable.ic_close), null, tint = themeColors.textPrimary)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    words.forEachIndexed { idx, tok ->
                        val selected = idx == activeWordIdx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) themeColors.accent.copy(alpha = 0.28f) else Color.Transparent)
                                .clickable { activeWordIdx = idx }
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = tok.originalText,
                                color = themeColors.textPrimary,
                                fontSize = (settings.arabicSizeSp * 0.85f).sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onToggleRecite) {
                Icon(
                    painterResource(if (voiceState is VoiceEngineState.Listening) R.drawable.ic_stop else R.drawable.ic_mic),
                    null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (voiceState is VoiceEngineState.Listening) strings.listening else strings.recite)
            }
        }
    )
}

@Composable
private fun AudioManagerDialog(
    surahs: List<Surah>,
    settings: RecitationSettings,
    themeColors: ThemeColors,
    strings: AppStrings,
    playingSurah: Int?,
    downloadingProgress: Map<Int, Float>,
    audioDownloadedTick: Int,
    audioDownloadError: String?,
    isSurahDownloaded: (Int) -> Boolean,
    isSurahBundled: (Int) -> Boolean,
    getSurahSizeMb: (Int) -> Float,
    getTotalDownloadedMb: () -> Float,
    onDownloadSurah: (Int) -> Unit,
    onDownloadMultipleSurahs: (List<Int>) -> Unit = {},
    onCancelDownload: (Int) -> Unit,
    onDeleteSurahAudio: (Int) -> Unit,
    onToggleSurahAudio: (Int) -> Unit,
    onUpdateSettings: ((RecitationSettings) -> RecitationSettings) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedSurahs by remember { mutableStateOf<Set<Int>>(emptySet()) }
    val isArAudio = settings.language == AppLanguage.AR
    var wbwSelectedSurah by remember { mutableIntStateOf(1) }
    var showWbwSurahPicker by remember { mutableStateOf(false) }
    var wbwSurahSearch by remember { mutableStateOf("") }
    val totalMb = remember(audioDownloadedTick) { getTotalDownloadedMb() }
    val filteredSurahs = remember(surahs, query) {
        val rawQ = query.trim()
        val normQ = ArabicNormalizer.normalizeForComparison(rawQ)
            .replace(Regex("^(سوره|سورة)\\s+"), "")
            .trim()
        val bareQ = normQ.removePrefix("ال").trim()
        if (normQ.isEmpty() && rawQ.isEmpty()) surahs
        else surahs.filter { s ->
            val sNorm = ArabicNormalizer.normalizeForComparison(s.nameAr)
                .replace(Regex("^(سوره|سورة)\\s+"), "")
                .trim()
            val sBare = sNorm.removePrefix("ال").trim()
            sNorm.contains(normQ) ||
                (bareQ.isNotEmpty() && sBare.contains(bareQ)) ||
                s.nameEn.lowercase().contains(rawQ.lowercase()) ||
                s.number.toString() == rawQ
        }
    }

    AlertDialog(
        onDismissRequest = onClose,
        containerColor = themeColors.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.audioManagerTitle,
                        color = themeColors.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                    Text(
                        text = "${strings.storageUsedLabel}: ${String.format("%.1f", totalMb)} MB",
                        color = themeColors.textSecondary,
                        fontSize = 11.sp,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(painterResource(R.drawable.ic_close), null, tint = themeColors.textPrimary)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 380.dp, max = 540.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.reciterLabel,
                    color = themeColors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                val coroutineScope = rememberCoroutineScope()
                var reciterRefreshTick by remember { mutableIntStateOf(0) }
                val allReciters = remember(reciterRefreshTick) {
                    OnlineReciterCatalog.getAllReciters(context)
                }
                var onlineQuery by remember { mutableStateOf("") }
                var onlineSearching by remember { mutableStateOf(false) }
                var onlineError by remember { mutableStateOf<String?>(null) }
                var onlineResults by remember { mutableStateOf<List<ReciterInfo>>(emptyList()) }
                androidx.compose.runtime.LaunchedEffect(onlineQuery) {
                    val trimmed = onlineQuery.trim()
                    if (trimmed.length < 2) {
                        onlineResults = emptyList()
                        onlineError = null
                        onlineSearching = false
                        return@LaunchedEffect
                    }
                    kotlinx.coroutines.delay(280L)
                    onlineSearching = true
                    onlineError = null
                    val res = OnlineReciterCatalog.searchReciters(context, trimmed)
                    onlineSearching = false
                    res.onSuccess { list ->
                        onlineResults = list
                        if (list.isEmpty()) {
                            onlineError = if (isArAudio) "لا توجد نتائج مطابقة" else "No matching reciters"
                        }
                    }.onFailure { err ->
                        onlineError = err.message ?: (if (isArAudio) "تعذر البحث" else "Search failed")
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(allReciters, key = { it.id }) { reciter ->
                        val selected = settings.selectedReciterId == reciter.id
                        val rName = if (isArAudio) reciter.nameAr else reciter.nameEn
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) themeColors.accent else themeColors.surfaceElevated,
                            modifier = Modifier.clickable {
                                onUpdateSettings { it.copy(selectedReciterId = reciter.id) }
                            }
                        ) {
                            val isCustomReciter = reciter.id.startsWith("mp3q_")
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(
                                    start = 12.dp,
                                    end = if (isCustomReciter) 6.dp else 12.dp,
                                    top = 7.dp,
                                    bottom = 7.dp
                                ),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = rName,
                                    color = if (selected) Color.White else themeColors.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                                if (isCustomReciter) {
                                    Text(
                                        text = "×",
                                        color = if (selected) Color.White else Color(0xFFE05263),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clickable {
                                                OnlineReciterCatalog.removeAdoptedReciter(context, reciter.id)
                                                if (selected) {
                                                    onUpdateSettings { it.copy(selectedReciterId = AVAILABLE_RECITERS.first().id) }
                                                }
                                                reciterRefreshTick += 1
                                            }
                                            .padding(horizontal = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Online reciter search via mp3quran.net (200+ reciters)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = onlineQuery,
                        onValueChange = { onlineQuery = it },
                        placeholder = {
                            Text(
                                text = if (isArAudio) "ابحث عن قارئ آخر عبر الإنترنت..." else "Search online reciters...",
                                fontSize = 11.sp,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        enabled = !onlineSearching,
                        onClick = {
                            onlineSearching = true
                            onlineError = null
                            coroutineScope.launch {
                                val res = OnlineReciterCatalog.searchReciters(context, onlineQuery)
                                onlineSearching = false
                                res.onSuccess { list ->
                                    onlineResults = list
                                    if (list.isEmpty()) {
                                        onlineError = if (isArAudio) "لا توجد نتائج مطابقة" else "No matching reciters"
                                    }
                                }.onFailure { err ->
                                    onlineError = err.message ?: (if (isArAudio) "تعذر البحث" else "Search failed")
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (onlineSearching) "..." else (if (isArAudio) "بحث" else "Search"),
                            fontSize = 12.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }
                }
                if (!onlineError.isNullOrBlank()) {
                    Text(
                        text = onlineError!!,
                        color = Color(0xFFE05263),
                        fontSize = 11.sp,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                }
                if (onlineResults.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(onlineResults, key = { it.id }) { rec ->
                            val alreadyAdopted = allReciters.any { it.id == rec.id }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(themeColors.surfaceElevated, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = rec.nameAr,
                                    color = themeColors.textPrimary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontFamily = QuraniFonts.uiArabic(context),
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        OnlineReciterCatalog.adoptReciter(context, rec)
                                        reciterRefreshTick += 1
                                        onUpdateSettings { it.copy(selectedReciterId = rec.id) }
                                        onlineResults = emptyList()
                                        onlineQuery = ""
                                    }
                                ) {
                                    Text(
                                        text = if (alreadyAdopted) (if (isArAudio) "اختيار" else "Select") else (if (isArAudio) "اعتماد" else "Add"),
                                        fontSize = 11.sp,
                                        color = themeColors.accent,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = QuraniFonts.uiArabic(context)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.wifiOnlyDownload,
                        color = themeColors.textPrimary,
                        fontSize = 13.sp,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                    Switch(
                        checked = settings.downloadWifiOnly,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(downloadWifiOnly = c) } }
                    )
                }

                if (!audioDownloadError.isNullOrBlank()) {
                    Text(
                        text = audioDownloadError,
                        color = Color(0xFFE05263),
                        fontSize = 12.sp,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                }

                // Multi-select + Download Full Juz controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            multiSelectMode = !multiSelectMode
                            if (!multiSelectMode) selectedSurahs = emptySet()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (multiSelectMode && selectedSurahs.isNotEmpty()) "${strings.downloadSelectedBtn} (${selectedSurahs.size})" else strings.multiSelectLabel,
                            fontSize = 11.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }
                    if (multiSelectMode && selectedSurahs.isNotEmpty()) {
                        Button(
                            onClick = {
                                onDownloadMultipleSurahs(selectedSurahs.toList())
                                multiSelectMode = false
                                selectedSurahs = emptySet()
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("↓", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Quick Juz Download Strip (1..30)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items((1..30).toList()) { juzNum ->
                        val juzSurahs = remember(juzNum, surahs) {
                            surahs.filter { sr -> sr.ayahs.any { it.juz == juzNum } }.map { it.number }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = themeColors.surfaceElevated,
                            modifier = Modifier
                                .border(1.dp, themeColors.border, RoundedCornerShape(10.dp))
                                .clickable { onDownloadMultipleSurahs(juzSurahs) }
                        ) {
                            Text(
                                text = "↓ ${strings.juzLabel} $juzNum",
                                color = themeColors.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = QuraniFonts.uiArabic(context),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(strings.searchSurahPlaceholder, fontSize = 12.sp, fontFamily = QuraniFonts.uiArabic(context))
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 170.dp, max = 250.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredSurahs, key = { it.number }) { surah ->
                        val downloaded = remember(surah.number, settings.selectedReciterId, audioDownloadedTick) {
                            isSurahDownloaded(surah.number)
                        }
                        val bundled = isSurahBundled(surah.number)
                        val prog = downloadingProgress[surah.number]
                        val sizeMb = remember(surah.number, settings.selectedReciterId, audioDownloadedTick) {
                            getSurahSizeMb(surah.number)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(themeColors.surfaceElevated)
                                .clickable(enabled = multiSelectMode) {
                                    selectedSurahs = if (surah.number in selectedSurahs) selectedSurahs - surah.number else selectedSurahs + surah.number
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (multiSelectMode) {
                                Checkbox(
                                    checked = surah.number in selectedSurahs,
                                    onCheckedChange = { checked ->
                                        selectedSurahs = if (checked) selectedSurahs + surah.number else selectedSurahs - surah.number
                                    }
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${surah.number}. ${if (settings.language == AppLanguage.AR) surah.nameAr else surah.nameEn}",
                                    color = themeColors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                                val statusText = when {
                                    prog != null -> "${(prog * 100).toInt()}%"
                                    downloaded -> "${strings.downloadedLabel} (${String.format("%.1f", sizeMb)} MB)"
                                    bundled -> strings.bundledLabel
                                    else -> "${surah.ayahs.size} ${strings.ayahsCount}"
                                }
                                Text(
                                    text = statusText,
                                    color = themeColors.textSecondary,
                                    fontSize = 11.sp,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (downloaded || bundled) {
                                    IconButton(
                                        onClick = { onToggleSurahAudio(surah.number) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(
                                                if (playingSurah == surah.number) R.drawable.ic_stop else R.drawable.ic_practice
                                            ),
                                            contentDescription = null,
                                            tint = themeColors.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (prog != null) {
                                    IconButton(
                                        onClick = { onCancelDownload(surah.number) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            progress = { prog },
                                            strokeWidth = 2.5.dp,
                                            color = themeColors.accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                } else if (downloaded) {
                                    IconButton(
                                        onClick = { onDeleteSurahAudio(surah.number) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_delete),
                                            contentDescription = strings.deleteBtn,
                                            tint = Color(0xFFE05263),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = { onDownloadSurah(surah.number) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_download),
                                            contentDescription = strings.downloadSurah,
                                            tint = themeColors.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                val isAr = isArAudio
                val dlScope = coroutineScope
                var wbwRunning by remember { mutableStateOf(false) }
                var wbwCancel by remember { mutableStateOf(false) }
                var wbwDone by remember { mutableIntStateOf(0) }
                var wbwTotal by remember { mutableIntStateOf(0) }
                var wbwSelectedJuz by remember { mutableIntStateOf(30) }
                var wbwCachedCount by remember {
                    mutableIntStateOf(java.io.File(context.cacheDir, "wbw").listFiles()?.size ?: 0)
                }

                HorizontalDivider(color = themeColors.border)
                Text(
                    text = if (isAr) "تحميل نطق الكلمات (كلمة بكلمة) أوفلاين" else "Bulk Word-by-Word Audio",
                    color = themeColors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                Text(
                    text = if (isAr) "محفوظ حالياً: $wbwCachedCount ملف كلمة" else "Currently cached: $wbwCachedCount words",
                    color = themeColors.textSecondary,
                    fontSize = 11.sp,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                fun startWbwBatch(targetAyahs: List<Ayah>) {
                    if (wbwRunning || targetAyahs.isEmpty()) return
                    val items = targetAyahs.flatMap { ay ->
                        val wCount = ay.words.size.coerceAtLeast(0)
                        (1..wCount).map { wi -> Triple(ay.surahNumber, ay.numberInSurah, wi) }
                    }
                    if (items.isEmpty()) return
                    wbwCancel = false
                    wbwRunning = true
                    wbwDone = 0
                    wbwTotal = items.size
                    dlScope.launch {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            val dir = java.io.File(context.cacheDir, "wbw")
                            if (!dir.exists()) dir.mkdirs()
                            for ((sNum, aNum, wIdx) in items) {
                                if (wbwCancel) break
                                runCatching {
                                    val fn = String.format(java.util.Locale.US, "%03d_%03d_%03d.mp3", sNum, aNum, wIdx)
                                    val f = java.io.File(dir, fn)
                                    if (!f.exists() || f.length() < 500L) {
                                        val conn = java.net.URL("https://verses.quran.com/wbw/$fn").openConnection() as java.net.HttpURLConnection
                                        conn.connectTimeout = 7000
                                        conn.readTimeout = 7000
                                        if (conn.responseCode == 200) {
                                            conn.inputStream.use { inp -> f.outputStream().use { out -> inp.copyTo(out) } }
                                        }
                                        conn.disconnect()
                                    }
                                }
                                wbwDone++
                            }
                        }
                        wbwRunning = false
                        wbwCachedCount = java.io.File(context.cacheDir, "wbw").listFiles()?.size ?: 0
                    }
                }
                if (wbwRunning) {
                    Text(
                        text = if (isAr) "جاري التحميل: $wbwDone / $wbwTotal" else "Downloading: $wbwDone / $wbwTotal",
                        color = themeColors.accent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                    TextButton(onClick = { wbwCancel = true }) {
                        Text(if (isAr) "إيقاف التحميل" else "Cancel", color = Color(0xFFE05263), fontFamily = QuraniFonts.uiArabic(context))
                    }
                } else {
                    val selectedSurahObj = surahs.firstOrNull { it.number == wbwSelectedSurah }
                    val selectedSurahTitle = selectedSurahObj?.let {
                        if (isAr) it.nameAr else it.nameEn
                    } ?: (if (isAr) "سورة $wbwSelectedSurah" else "Surah $wbwSelectedSurah")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                wbwSurahSearch = ""
                                showWbwSurahPicker = true
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "$selectedSurahTitle ▾",
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = themeColors.textPrimary,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        }
                        Button(
                            onClick = {
                                val target = selectedSurahObj?.ayahs.orEmpty()
                                startWbwBatch(target)
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isAr) "تحميل السورة" else "Download",
                                fontSize = 11.sp,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { wbwSelectedJuz = (wbwSelectedJuz - 1).coerceAtLeast(1) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) { Text("-") }
                        OutlinedButton(
                            onClick = { wbwSelectedJuz = (wbwSelectedJuz + 1).coerceAtMost(30) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) { Text("+") }
                        Button(
                            onClick = {
                                val target = surahs.flatMap { it.ayahs }.filter { it.juz == wbwSelectedJuz }
                                startWbwBatch(target)
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(if (isAr) "جزء $wbwSelectedJuz" else "Juz $wbwSelectedJuz", fontSize = 11.sp, fontFamily = QuraniFonts.uiArabic(context))
                        }
                    }
                    OutlinedButton(
                        onClick = { startWbwBatch(surahs.flatMap { it.ayahs }) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isAr) "تحميل المصحف كاملاً (كلمة بكلمة)" else "Download Full Quran (WBW)", fontSize = 11.5.sp, fontFamily = QuraniFonts.uiArabic(context))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) {
                Text(strings.saveBtn, color = themeColors.accent, fontFamily = QuraniFonts.uiArabic(context))
            }
        }
    )

    if (showWbwSurahPicker) {
        val pickerFiltered = remember(surahs, wbwSurahSearch) {
            val rawQ = wbwSurahSearch.trim()
            val normQ = ArabicNormalizer.normalizeForComparison(rawQ)
                .replace(Regex("^(سوره|سورة)\\s+"), "")
                .trim()
            val bareQ = normQ.removePrefix("ال").trim()
            if (normQ.isEmpty() && rawQ.isEmpty()) surahs
            else surahs.filter { s ->
                val sNorm = ArabicNormalizer.normalizeForComparison(s.nameAr)
                    .replace(Regex("^(سوره|سورة)\\s+"), "")
                    .trim()
                val sBare = sNorm.removePrefix("ال").trim()
                sNorm.contains(normQ) ||
                    (bareQ.isNotEmpty() && sBare.contains(bareQ)) ||
                    s.nameEn.lowercase().contains(rawQ.lowercase()) ||
                    s.number.toString() == rawQ
            }
        }
        AlertDialog(
            onDismissRequest = { showWbwSurahPicker = false },
            containerColor = themeColors.surface,
            title = {
                Text(
                    text = if (isArAudio) "اختر السورة لتحميل نطق كلماتها" else "Choose Surah (WBW)",
                    color = themeColors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = wbwSurahSearch,
                        onValueChange = { wbwSurahSearch = it },
                        placeholder = {
                            Text(
                                text = strings.searchSurahPlaceholder,
                                fontSize = 12.sp,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(pickerFiltered, key = { it.number }) { sr ->
                            val isSel = sr.number == wbwSelectedSurah
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) themeColors.accent.copy(alpha = 0.18f) else themeColors.surfaceElevated)
                                    .clickable {
                                        wbwSelectedSurah = sr.number
                                        showWbwSurahPicker = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${sr.number}. ${if (isArAudio) sr.nameAr else sr.nameEn}",
                                    color = if (isSel) themeColors.accent else themeColors.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                                Text(
                                    text = "${sr.ayahs.size} ${strings.ayahsCount}",
                                    color = themeColors.textSecondary,
                                    fontSize = 11.sp,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWbwSurahPicker = false }) {
                    Text((if (isArAudio) "إغلاق" else "Close"), color = themeColors.accent, fontFamily = QuraniFonts.uiArabic(context))
                }
            }
        )
    }
}


@Composable
private fun RecordingsManagerDialog(
    isAr: Boolean,
    themeColors: ThemeColors,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val recorder = remember { RecitationRecorder(context) }
    var refreshTick by remember { mutableIntStateOf(0) }
    val recordings = remember(refreshTick) { recorder.listRecordings() }
    var playingFileName by remember { mutableStateOf<String?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { player?.stop() }
            runCatching { player?.release() }
            player = null
        }
    }

    AlertDialog(
        onDismissRequest = {
            runCatching { player?.stop() }
            runCatching { player?.release() }
            player = null
            onClose()
        },
        containerColor = themeColors.surface,
        title = {
            Text(
                text = if (isAr) "تسجيلاتي الصوتية" else "My Voice Recordings",
                color = themeColors.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = QuraniFonts.uiArabic(context)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = themeColors.surfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isAr) {
                            "يتم حفظ نسخة تلقائياً في:\nDownload/Qurani/Audio"
                        } else {
                            "Copies are auto-saved in:\nDownload/Qurani/Audio"
                        },
                        color = themeColors.accent,
                        fontSize = 11.sp,
                        fontFamily = QuraniFonts.uiArabic(context),
                        modifier = Modifier.padding(10.dp)
                    )
                }
                if (recordings.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Canvas(modifier = Modifier.size(64.dp)) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            drawCircle(
                                color = themeColors.accent.copy(alpha = 0.14f),
                                radius = size.minDimension * 0.46f,
                                center = Offset(cx, cy)
                            )
                            // Minimalist microphone capsule
                            drawRoundRect(
                                color = themeColors.accent,
                                topLeft = Offset(cx - 8f, cy - 18f),
                                size = androidx.compose.ui.geometry.Size(16f, 26f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f)
                            )
                            // Stand arc
                            drawArc(
                                color = themeColors.accent.copy(alpha = 0.75f),
                                startAngle = 0f,
                                sweepAngle = 180f,
                                useCenter = false,
                                topLeft = Offset(cx - 14f, cy - 6f),
                                size = androidx.compose.ui.geometry.Size(28f, 20f),
                                style = Stroke(width = 3f, cap = StrokeCap.Round)
                            )
                            // Base line
                            drawLine(
                                color = themeColors.accent.copy(alpha = 0.75f),
                                start = Offset(cx, cy + 14f),
                                end = Offset(cx, cy + 21f),
                                strokeWidth = 3f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = themeColors.accent.copy(alpha = 0.75f),
                                start = Offset(cx - 8f, cy + 21f),
                                end = Offset(cx + 8f, cy + 21f),
                                strokeWidth = 3f,
                                cap = StrokeCap.Round
                            )
                        }
                        Text(
                            text = if (isAr) {
                                "لا توجد تسجيلات بعد. فعّل خيار «تسجيل الصوت أثناء التسميع» من الإعدادات ثم ابدأ جلسة تسميع."
                            } else {
                                "No recordings yet. Enable recitation audio recording in Settings and start a session."
                            },
                            color = themeColors.textSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(recordings, key = { it.fileName }) { meta ->
                            val isPlaying = playingFileName == meta.fileName
                            val dateStr = remember(meta.createdAtMs) {
                                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(meta.createdAtMs))
                            }
                            val sec = (meta.durationMs / 1000L).coerceAtLeast(0L)
                            val durStr = String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = themeColors.surfaceElevated,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = meta.title,
                                                color = themeColors.textPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = QuraniFonts.uiArabic(context)
                                            )
                                            Text(
                                                text = "$dateStr • $durStr • ${meta.mistakes.size} ${if (isAr) "أخطاء" else "mistakes"}",
                                                color = themeColors.textSecondary,
                                                fontSize = 11.sp,
                                                fontFamily = QuraniFonts.uiArabic(context)
                                            )
                                            if (meta.mistakes.isNotEmpty()) {
                                                LazyRow(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    modifier = Modifier.padding(top = 4.dp)
                                                ) {
                                                    items(meta.mistakes) { stamp ->
                                                        val sSec = (stamp.offsetMs / 1000L).coerceAtLeast(0L)
                                                        val sTime = String.format(Locale.US, "%02d:%02d", sSec / 60, sSec % 60)
                                                        Surface(
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = Color(0xFFE05263).copy(alpha = 0.14f),
                                                            modifier = Modifier.clickable {
                                                                val f = recorder.getRecordingFile(meta.fileName)
                                                                if (f.exists()) {
                                                                    runCatching {
                                                                        if (playingFileName != meta.fileName || player == null) {
                                                                            runCatching { player?.stop() }
                                                                            runCatching { player?.release() }
                                                                            player = MediaPlayer().apply {
                                                                                setDataSource(f.absolutePath)
                                                                                setOnCompletionListener { playingFileName = null }
                                                                                prepare()
                                                                                start()
                                                                            }
                                                                            playingFileName = meta.fileName
                                                                        }
                                                                        player?.seekTo(stamp.offsetMs.toInt().coerceAtLeast(0))
                                                                    }
                                                                }
                                                            }
                                                        ) {
                                                            Text(
                                                                text = "${stamp.surahNumber}:${stamp.ayahNumber} • $sTime",
                                                                color = Color(0xFFE05263),
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        TextButton(
                                            onClick = {
                                                recorder.toggleStar(meta.fileName)
                                                refreshTick += 1
                                            }
                                        ) {
                                            Text(
                                                text = if (meta.starred) "★" else "☆",
                                                fontSize = 18.sp,
                                                color = if (meta.starred) Color(0xFFF59E0B) else themeColors.textSecondary
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                if (isPlaying) {
                                                    runCatching { player?.stop() }
                                                    runCatching { player?.release() }
                                                    player = null
                                                    playingFileName = null
                                                } else {
                                                    runCatching { player?.stop() }
                                                    runCatching { player?.release() }
                                                    val f = recorder.getRecordingFile(meta.fileName)
                                                    if (f.exists()) {
                                                        player = MediaPlayer().apply {
                                                            setDataSource(f.absolutePath)
                                                            setOnCompletionListener {
                                                                playingFileName = null
                                                            }
                                                            prepare()
                                                            start()
                                                        }
                                                        playingFileName = meta.fileName
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = if (isPlaying) (if (isAr) "إيقاف" else "Stop") else (if (isAr) "تشغيل" else "Play"),
                                                fontSize = 12.sp,
                                                fontFamily = QuraniFonts.uiArabic(context)
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                val f = recorder.getRecordingFile(meta.fileName)
                                                if (f.exists()) {
                                                    runCatching {
                                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                                                        val share = Intent(Intent.ACTION_SEND).apply {
                                                            type = "audio/mp4"
                                                            putExtra(Intent.EXTRA_STREAM, uri)
                                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                        }
                                                        context.startActivity(Intent.createChooser(share, meta.title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                                    }
                                                }
                                            }
                                        ) {
                                            Text(if (isAr) "مشاركة" else "Share", fontSize = 11.sp, color = themeColors.accent)
                                        }
                                        TextButton(
                                            onClick = {
                                                if (isPlaying) {
                                                    runCatching { player?.stop() }
                                                    runCatching { player?.release() }
                                                    player = null
                                                    playingFileName = null
                                                }
                                                recorder.deleteRecording(meta.fileName)
                                                refreshTick += 1
                                            }
                                        ) {
                                            Text(if (isAr) "حذف" else "Delete", fontSize = 11.sp, color = Color(0xFFE05263))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) {
                Text(if (isAr) "إغلاق" else "Close", fontFamily = QuraniFonts.uiArabic(context))
            }
        }
    )
}

@Composable
private fun DownloadsLibraryDialog(
    isAr: Boolean,
    themeColors: ThemeColors,
    surahs: List<Surah>,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val dlScope = rememberCoroutineScope()
    var wbwSelectedSurah by remember { mutableIntStateOf(1) }
    var wbwSelectedJuz by remember { mutableIntStateOf(30) }
    var wbwRunning by remember { mutableStateOf(false) }
    var wbwCancel by remember { mutableStateOf(false) }
    var wbwDone by remember { mutableIntStateOf(0) }
    var wbwTotal by remember { mutableIntStateOf(0) }
    var wbwCachedCount by remember {
        mutableIntStateOf(java.io.File(context.cacheDir, "wbw").listFiles()?.size ?: 0)
    }
    val audioCount = remember { QuraniStorageHelper.countFilesInSubDir(context, QuraniStorageHelper.SUBDIR_AUDIO) }
    val imagesCount = remember { QuraniStorageHelper.countFilesInSubDir(context, QuraniStorageHelper.SUBDIR_IMAGES) }
    val reportsCount = remember { QuraniStorageHelper.countFilesInSubDir(context, QuraniStorageHelper.SUBDIR_REPORTS) }
    val videosCount = remember { QuraniStorageHelper.countFilesInSubDir(context, QuraniStorageHelper.SUBDIR_VIDEOS) }

    val folders = listOf(
        Triple("Download/Qurani/Audio", if (isAr) "تسجيلات التسميع الصوتية (.m4a)" else "Recitation Audio (.m4a)", audioCount),
        Triple("Download/Qurani/Images", if (isAr) "صور الآيات المستخرجة والبطاقات (.png)" else "Extracted Ayah Images (.png)", imagesCount),
        Triple("Download/Qurani/Reports", if (isAr) "تقارير جلسات التسميع (.png)" else "Session Report Cards (.png)", reportsCount),
        Triple("Download/Qurani/Videos", if (isAr) "مجلد الفيديو (جاهز للإصدارات القادمة)" else "Videos Folder (Ready)", videosCount)
    )

    AlertDialog(
        onDismissRequest = onClose,
        containerColor = themeColors.surface,
        title = {
            Text(
                text = if (isAr) "مكتبة التنزيلات المنظمة" else "Organized Downloads Library",
                color = themeColors.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = QuraniFonts.uiArabic(context)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isAr) {
                        "كل ملف تستخرجه أو تسجله يُحفظ باسم فريد (السورة والآية والوقت) داخل مجلد التنزيلات حتى لا تتعارض الملفات:"
                    } else {
                        "Every exported image, report, or recording gets a unique name (surah, ayah & timestamp) inside Downloads:"
                    },
                    color = themeColors.textSecondary,
                    fontSize = 12.sp,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                folders.forEach { (path, desc, count) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = themeColors.surfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = path,
                                    color = themeColors.accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                                Text(
                                    text = desc,
                                    color = themeColors.textSecondary,
                                    fontSize = 11.sp,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                            Text(
                                text = "$count",
                                color = themeColors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) {
                Text(if (isAr) "حسناً" else "OK", fontFamily = QuraniFonts.uiArabic(context))
            }
        }
    )
}


@Composable
private fun PracticeHeroArtwork(
    themeColors: ThemeColors,
    isAr: Boolean
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = themeColors.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, themeColors.accent.copy(alpha = 0.28f), RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            themeColors.accent.copy(alpha = if (themeColors.isDark) 0.16f else 0.10f),
                            themeColors.surface
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Canvas(modifier = Modifier.size(width = 74.dp, height = 50.dp)) {
                val w = size.width
                val h = size.height
                val mid = w / 2f
                val accent = themeColors.accent
                val gold = if (themeColors.isDark) Color(0xFFF5C96B) else Color(0xFFC59B27)
                // Waveform bars rising gently above the open Quran
                val heights = listOf(0.18f, 0.34f, 0.26f, 0.42f, 0.24f, 0.34f, 0.18f)
                val barSpacing = w * 0.08f
                val startX = mid - (heights.size - 1) * barSpacing / 2f
                heights.forEachIndexed { i, hf ->
                    val bx = startX + i * barSpacing
                    val bh = h * hf
                    drawLine(
                        color = if (i == 3) accent else gold.copy(alpha = 0.8f),
                        start = Offset(bx, h * 0.48f - bh),
                        end = Offset(bx, h * 0.48f),
                        strokeWidth = 3.2f,
                        cap = StrokeCap.Round
                    )
                }
                // Left page of open Quran
                drawRoundRect(
                    color = accent.copy(alpha = 0.18f),
                    topLeft = Offset(w * 0.10f, h * 0.50f),
                    size = androidx.compose.ui.geometry.Size(w * 0.38f, h * 0.40f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = accent.copy(alpha = 0.65f),
                    topLeft = Offset(w * 0.10f, h * 0.50f),
                    size = androidx.compose.ui.geometry.Size(w * 0.38f, h * 0.40f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
                    style = Stroke(width = 2.2f)
                )
                // Right page of open Quran
                drawRoundRect(
                    color = accent.copy(alpha = 0.18f),
                    topLeft = Offset(w * 0.52f, h * 0.50f),
                    size = androidx.compose.ui.geometry.Size(w * 0.38f, h * 0.40f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = accent.copy(alpha = 0.65f),
                    topLeft = Offset(w * 0.52f, h * 0.50f),
                    size = androidx.compose.ui.geometry.Size(w * 0.38f, h * 0.40f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
                    style = Stroke(width = 2.2f)
                )
                // Subtle script lines on both pages
                listOf(0.62f, 0.72f, 0.81f).forEach { yf ->
                    drawLine(
                        color = themeColors.textSecondary.copy(alpha = 0.38f),
                        start = Offset(w * 0.16f, h * yf),
                        end = Offset(w * 0.42f, h * yf),
                        strokeWidth = 1.8f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = themeColors.textSecondary.copy(alpha = 0.38f),
                        start = Offset(w * 0.58f, h * yf),
                        end = Offset(w * 0.84f, h * yf),
                        strokeWidth = 1.8f,
                        cap = StrokeCap.Round
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isAr) "مساحة التدريب والتسميع" else "Training & Recitation Space",
                    color = themeColors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                Text(
                    text = if (isAr) "رتّل واحفظ وراجع بواجهة هادئة تتكيف مع لون مصحفك" else "Recite, memorize, and review in a calm theme-adaptive space",
                    color = themeColors.textSecondary,
                    fontSize = 11.5.sp,
                    fontFamily = QuraniFonts.uiArabic(context),
                    maxLines = 2
                )
            }
        }
    }
}
