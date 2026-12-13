package com.qurani.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.qurani.app.data.local.RecitationSessionEntity
import com.qurani.app.data.model.AppLanguage
import com.qurani.app.data.model.RecitationSettings
import com.qurani.app.data.model.Surah
import com.qurani.app.data.model.ThemeColors
import com.qurani.app.data.model.WordToken
import com.qurani.app.ui.i18n.AppStrings
import com.qurani.app.ui.theme.QuraniFonts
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
    voiceState: VoiceEngineState,
    onContinueMushaf: () -> Unit,
    onOpenPage: (Int) -> Unit,
    onOpenSurah: (Int) -> Unit,
    onStartHifzRangeDrill: (Int, Int) -> Unit,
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
    var showHifzRangeDialog by remember { mutableStateOf(false) }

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
            .padding(top = 48.dp, start = 18.dp, end = 18.dp, bottom = 120.dp),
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

        // Imitate Juz 29 & 30 Offline
        PracticeActionCard(
            title = strings.imitateTitle,
            subtitle = strings.imitateSubtitle,
            iconRes = R.drawable.ic_practice,
            themeColors = themeColors,
            onClick = { showImitateSheet = true }
        )

        // Mutashabihat
        PracticeActionCard(
            title = strings.mutashabihatTitle,
            subtitle = strings.mutashabihatSubtitle,
            iconRes = R.drawable.ic_surah,
            themeColors = themeColors,
            onClick = { showMutashabihat = true }
        )

        // Azkar & Tasbih
        PracticeActionCard(
            title = strings.azkarTitle,
            subtitle = strings.azkarSubtitle,
            iconRes = R.drawable.ic_xp,
            themeColors = themeColors,
            onClick = { showAzkar = true }
        )

        // Recite Together (Local 2-Player)
        PracticeActionCard(
            title = strings.reciteTogetherTitle,
            subtitle = strings.reciteTogetherSubtitle,
            iconRes = R.drawable.ic_profile,
            themeColors = themeColors,
            onClick = { showReciteTogether = true }
        )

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

        // Cumulative Hifz Range Drill
        PracticeActionCard(
            title = strings.hifzRangeTitle,
            subtitle = strings.hifzRangeSubtitle,
            iconRes = R.drawable.ic_mic,
            themeColors = themeColors,
            onClick = { showHifzRangeDialog = true }
        )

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
                    Text(
                        text = strings.bookmarksEmpty,
                        color = themeColors.textSecondary,
                        fontSize = 13.sp,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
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
                    Text(
                        text = strings.weakAreasEmpty,
                        color = themeColors.textSecondary,
                        fontSize = 13.sp,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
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
    }

    if (showHifzRangeDialog) {
        var selectedSurahNum by remember { mutableIntStateOf(settings.lastSurah.coerceIn(1, 114)) }
        var startAyahInput by remember { mutableStateOf("1") }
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
                    OutlinedTextField(
                        value = selectedSurahNum.toString(),
                        onValueChange = { v ->
                            v.toIntOrNull()?.let { selectedSurahNum = it.coerceIn(1, 114) }
                        },
                        label = { Text("${strings.surahLabel} (1-114)", fontFamily = QuraniFonts.uiArabic(context)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = startAyahInput,
                        onValueChange = { startAyahInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.startAyahLabel, fontFamily = QuraniFonts.uiArabic(context)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val ayahNum = startAyahInput.toIntOrNull()?.coerceAtLeast(1) ?: 1
                    showHifzRangeDialog = false
                    onStartHifzRangeDrill(selectedSurahNum, ayahNum)
                }) {
                    Text(strings.startDrillBtn, fontFamily = QuraniFonts.uiArabic(context))
                }
            },
            dismissButton = {
                TextButton(onClick = { showHifzRangeDialog = false }) {
                    Text(strings.cancelBtn, fontFamily = QuraniFonts.uiArabic(context))
                }
            }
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
