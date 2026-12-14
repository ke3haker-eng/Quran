package com.qurani.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qurani.app.R
import com.qurani.app.data.local.ArabicNormalizer
import com.qurani.app.data.local.AyahNoteEntity
import com.qurani.app.data.local.AyahShareHelper
import com.qurani.app.data.local.BookmarkEntity
import com.qurani.app.data.local.TajweedHighlighter
import com.qurani.app.data.model.AppLanguage
import com.qurani.app.data.model.Ayah
import com.qurani.app.data.model.HifzRangeSession
import com.qurani.app.data.model.MistakeAlert
import com.qurani.app.data.model.MushafFontStyle
import com.qurani.app.data.model.PageTheme
import com.qurani.app.data.model.QuranPage
import com.qurani.app.data.model.ReadingCursorStyle
import com.qurani.app.data.model.ReadingMode
import com.qurani.app.data.model.RecitationSettings
import com.qurani.app.data.model.Surah
import com.qurani.app.data.model.TextTone
import com.qurani.app.data.model.ThemeColors
import com.qurani.app.ui.i18n.AppStrings
import com.qurani.app.ui.theme.QuraniFonts
import com.qurani.app.voice.VoiceEngineState
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafScreen(
    pages: List<QuranPage>,
    surahs: List<Surah>,
    currentPageNumber: Int,
    activeWordGlobalIndex: Int,
    missedWordIndices: Set<Int>,
    revealedHifzIndices: Set<Int>,
    playingSurah: Int?,
    hasOfflineAudio: (Int) -> Boolean,
    downloadingProgress: Map<Int, Float> = emptyMap(),
    audioDownloadedTick: Int = 0,
    onDownloadSurah: (Int) -> Unit = {},
    onCancelDownload: (Int) -> Unit = {},
    settings: RecitationSettings,
    themeColors: ThemeColors,
    strings: AppStrings,
    voiceState: VoiceEngineState,
    lastHeardText: String,
    mistakeAlert: MistakeAlert?,
    hifzRangeSession: HifzRangeSession?,
    isAutoLockedSurah: Boolean = false,
    hintFirstLetter: String? = null,
    bookmarks: List<BookmarkEntity>,
    ayahNotes: List<AyahNoteEntity>,
    searchResults: List<Ayah>,
    onSelectPage: (Int) -> Unit,
    onSelectSurah: (Int) -> Unit,
    onSelectJuz: (Int) -> Unit,
    onWordTapped: (Int, Int, Int, Int) -> Unit,
    onHintNextWord: () -> Unit,
    onUnlockAutoSurah: () -> Unit = {},
    onDismissMistakeAlert: () -> Unit,
    onToggleBookmark: (Ayah) -> Unit,
    onSaveAyahNote: (Ayah, String) -> Unit,
    onToggleSurahAudio: (Int) -> Unit,
    onToggleRecite: () -> Unit,
    onSearch: (String) -> Unit,
    onUpdateSettings: ((RecitationSettings) -> RecitationSettings) -> Unit,
    onRepeatHifzRange: () -> Unit,
    onDismissHifzRange: () -> Unit,
    onResetDefaults: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    var landscapeTwoPageSpread by remember { mutableStateOf(false) }
    val isWideScreen = isLandscape && landscapeTwoPageSpread
    var controlsVisible by remember { mutableStateOf(true) }
    var showDisplaySheet by remember { mutableStateOf(false) }
    var showQuickJumpSheet by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var selectedAyahForTafsir by remember { mutableStateOf<Ayah?>(null) }

    LaunchedEffect(mistakeAlert) {
        if (mistakeAlert != null && settings.errorAlertEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val isListening = voiceState is VoiceEngineState.Listening
    val pageCount = pages.size.coerceAtLeast(1)
    val spreadCount = if (isWideScreen && pages.size >= 2) (pageCount + 1) / 2 else pageCount
    val pagerState = rememberPagerState(
        initialPage = ((currentPageNumber - 1) / (if (isWideScreen && pages.size >= 2) 2 else 1)).coerceIn(0, spreadCount - 1),
        pageCount = { spreadCount }
    )

    LaunchedEffect(currentPageNumber, spreadCount, isWideScreen) {
        val targetIdx = if (isWideScreen && pages.size >= 2) {
            ((currentPageNumber - 1) / 2).coerceIn(0, spreadCount - 1)
        } else {
            (currentPageNumber - 1).coerceIn(0, spreadCount - 1)
        }
        if (pagerState.currentPage != targetIdx) {
            pagerState.animateScrollToPage(
                page = targetIdx,
                animationSpec = tween(durationMillis = (500 / settings.scrollSpeed).toInt().coerceIn(200, 850))
            )
        }
    }

    LaunchedEffect(pagerState.currentPage, pages.size, isWideScreen) {
        if (pages.isEmpty()) return@LaunchedEffect
        val mappedIdx = if (isWideScreen && pages.size >= 2) pagerState.currentPage * 2 else pagerState.currentPage
        val pageNum = pages.getOrNull(mappedIdx)?.pageNumber ?: (mappedIdx + 1)
        if (pageNum != currentPageNumber && !(isWideScreen && currentPageNumber == pageNum + 1)) {
            onSelectPage(pageNum)
        }
    }

    val currentPage = pages.getOrNull(if (isWideScreen && pages.size >= 2) pagerState.currentPage * 2 else pagerState.currentPage)
    val useArabicHeader = settings.arabicPageHeadings
    val currentSurahNum = currentPage?.primarySurahNumber ?: 1
    val surahMap = remember(surahs) { surahs.associateBy { it.number } }
    val bookmarkedKeys = remember(bookmarks) { bookmarks.map { it.ayahKey }.toSet() }
    val notedKeys = remember(ayahNotes) { ayahNotes.map { it.ayahKey }.toSet() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(themeColors.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (settings.hideControlsWhileReading) {
                    controlsVisible = !controlsVisible
                } else {
                    controlsVisible = true
                }
            }
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { pageIdx ->
                if (isWideScreen && pages.size >= 2) {
                    val rightPage = pages.getOrNull(pageIdx * 2)
                    val leftPage = pages.getOrNull(pageIdx * 2 + 1)
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (rightPage != null) {
                                MushafPageContent(
                                    page = rightPage,
                                    surahMap = surahMap,
                                    bookmarkedKeys = bookmarkedKeys,
                                    notedKeys = notedKeys,
                                    controlsVisible = controlsVisible,
                                    settings = settings,
                                    themeColors = themeColors,
                                    strings = strings,
                                    activeWordGlobalIndex = activeWordGlobalIndex,
                                    missedWordIndices = missedWordIndices,
                                    revealedHifzIndices = revealedHifzIndices,
                                    onWordTapped = onWordTapped,
                                    isLandscape = isLandscape,
                                    isDualSpread = isWideScreen,
                                    onToggleDualSpread = { landscapeTwoPageSpread = it },
                                    onAyahLongPress = { ayah -> selectedAyahForTafsir = ayah },
                                    onUpdateSettings = onUpdateSettings
                                )
                            }
                        }
                        if (leftPage != null) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxSize()
                                    .background(themeColors.border)
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                MushafPageContent(
                                    page = leftPage,
                                    surahMap = surahMap,
                                    bookmarkedKeys = bookmarkedKeys,
                                    notedKeys = notedKeys,
                                    controlsVisible = controlsVisible,
                                    settings = settings,
                                    themeColors = themeColors,
                                    strings = strings,
                                    activeWordGlobalIndex = activeWordGlobalIndex,
                                    missedWordIndices = missedWordIndices,
                                    revealedHifzIndices = revealedHifzIndices,
                                    onWordTapped = onWordTapped,
                                    isLandscape = isLandscape,
                                    isDualSpread = isWideScreen,
                                    onToggleDualSpread = { landscapeTwoPageSpread = it },
                                    onAyahLongPress = { ayah -> selectedAyahForTafsir = ayah },
                                    onUpdateSettings = onUpdateSettings
                                )
                            }
                        }
                    }
                } else {
                    val page = pages.getOrNull(pageIdx)
                    if (page != null) {
                        MushafPageContent(
                            page = page,
                            surahMap = surahMap,
                            bookmarkedKeys = bookmarkedKeys,
                            notedKeys = notedKeys,
                            controlsVisible = controlsVisible,
                            settings = settings,
                            themeColors = themeColors,
                            strings = strings,
                            activeWordGlobalIndex = activeWordGlobalIndex,
                            missedWordIndices = missedWordIndices,
                            revealedHifzIndices = revealedHifzIndices,
                            onWordTapped = onWordTapped,
                            isLandscape = isLandscape,
                            isDualSpread = isWideScreen,
                            onToggleDualSpread = { landscapeTwoPageSpread = it },
                            onAyahLongPress = { ayah -> selectedAyahForTafsir = ayah },
                            onUpdateSettings = onUpdateSettings
                        )
                    }
                }
            }
        }

        // Top Floating Header Pill (Index Trigger)
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp, start = 14.dp, end = 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = themeColors.surface.copy(alpha = 0.94f),
                shadowElevation = 5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, themeColors.border, RoundedCornerShape(24.dp))
                    .clickable { showQuickJumpSheet = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (useArabicHeader) {
                                    currentPage?.primarySurahNameAr ?: ""
                                } else {
                                    currentPage?.primarySurahNameEn ?: ""
                                },
                                color = themeColors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                painter = painterResource(R.drawable.ic_chevron_down),
                                contentDescription = null,
                                tint = themeColors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        val juzText = if (useArabicHeader) {
                            "${strings.juzLabel} ${ArabicNormalizer.toArabicIndicDigits(currentPage?.juzNumber ?: 1)}"
                        } else {
                            "Juz ${currentPage?.juzNumber ?: 1}"
                        }
                        Text(
                            text = juzText,
                            color = themeColors.textSecondary,
                            fontSize = 11.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isAutoLockedSurah && isListening) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = themeColors.accent.copy(alpha = 0.90f),
                                modifier = Modifier.clickable { onUnlockAutoSurah() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_lock),
                                        contentDescription = strings.unlockSurahHint,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = strings.surahLockedShort,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = QuraniFonts.uiArabic(context)
                                    )
                                }
                            }
                        }
                        val canPlaySurah = remember(currentSurahNum, settings.selectedReciterId, audioDownloadedTick) {
                            hasOfflineAudio(currentSurahNum)
                        }
                        val dlProg = downloadingProgress[currentSurahNum]
                        if (canPlaySurah) {
                            IconButton(
                                onClick = { onToggleSurahAudio(currentSurahNum) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (playingSurah == currentSurahNum) R.drawable.ic_stop else R.drawable.ic_practice
                                    ),
                                    contentDescription = strings.playSurahAudio,
                                    tint = themeColors.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else if (dlProg != null) {
                            IconButton(
                                onClick = { onCancelDownload(currentSurahNum) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                CircularProgressIndicator(
                                    progress = { dlProg },
                                    strokeWidth = 2.5.dp,
                                    color = themeColors.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { onDownloadSurah(currentSurahNum) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_download),
                                    contentDescription = strings.downloadSurah,
                                    tint = themeColors.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = themeColors.surfaceElevated
                        ) {
                            Text(
                                text = if (useArabicHeader) {
                                    ArabicNormalizer.toArabicIndicDigits(currentPage?.pageNumber ?: 1)
                                } else {
                                    "${currentPage?.pageNumber ?: 1}"
                                },
                                color = themeColors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = QuraniFonts.uiArabic(context),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Instant Mistake Alert Pill (Surah-locked correction banner)
        // Compact single-line floating Mistake Pill
        AnimatedVisibility(
            visible = mistakeAlert != null && settings.errorAlertEnabled,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = if (isLandscape) {
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 66.dp, end = 16.dp)
            } else {
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 156.dp, start = 24.dp, end = 24.dp)
            }
        ) {
            mistakeAlert?.let { alert ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF3A161C).copy(alpha = 0.94f),
                    shadowElevation = 6.dp,
                    modifier = Modifier.border(1.dp, Color(0xFFE05263).copy(alpha = 0.75f), RoundedCornerShape(50))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val alertText = if (alert.isHifzMasked) {
                            strings.mistakeHifzRetryMsg
                        } else {
                            "${strings.mistakeExpectedPrefix} «${alert.expectedWord}»"
                        }
                        Text(
                            text = alertText,
                            color = Color(0xFFFFD6DC),
                            fontSize = if (alert.isHifzMasked) 12.sp else 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            fontFamily = if (alert.isHifzMasked) QuraniFonts.uiArabic(context) else QuraniFonts.mushaf(context, settings.fontStyle)
                        )
                        IconButton(onClick = onDismissMistakeAlert, modifier = Modifier.size(20.dp)) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = null,
                                tint = Color(0xFFFFD6DC),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        // Active Hifz Range Chip & Completion Dialog
        if (hifzRangeSession != null && !hifzRangeSession.completed) {
            val sName = if (settings.language == AppLanguage.AR) hifzRangeSession.surahNameAr else hifzRangeSession.surahNameEn
            Surface(
                shape = RoundedCornerShape(50),
                color = themeColors.surfaceElevated.copy(alpha = 0.94f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 104.dp)
                    .border(1.dp, themeColors.accent.copy(alpha = 0.5f), RoundedCornerShape(50))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "$sName (${hifzRangeSession.startAyah}-${hifzRangeSession.endAyah})",
                        color = themeColors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                    IconButton(onClick = onDismissHifzRange, modifier = Modifier.size(18.dp)) {
                        Icon(painterResource(R.drawable.ic_close), null, tint = themeColors.textSecondary, modifier = Modifier.size(12.dp))
                    }
                }
            }
        }

        if (hifzRangeSession != null && hifzRangeSession.completed) {
            val acc = (((hifzRangeSession.totalWords - hifzRangeSession.mistakesCount).coerceAtLeast(0).toFloat() /
                hifzRangeSession.totalWords.coerceAtLeast(1).toFloat()) * 100f).roundToInt().coerceIn(0, 100)
            val sName = if (settings.language == AppLanguage.AR) hifzRangeSession.surahNameAr else hifzRangeSession.surahNameEn
            AlertDialog(
                onDismissRequest = onDismissHifzRange,
                containerColor = themeColors.surface,
                title = {
                    Text(
                        text = strings.hifzRangeCompleteTitle,
                        color = themeColors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "$sName (${hifzRangeSession.startAyah}-${hifzRangeSession.endAyah})",
                            color = themeColors.textSecondary,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                        Text(
                            text = "${strings.hifzRangeAccuracyLabel}: $acc%",
                            color = themeColors.accent,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = onRepeatHifzRange) {
                        Text(strings.repeatRangeBtn, fontFamily = QuraniFonts.uiArabic(context))
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissHifzRange) {
                        Text(strings.cancelBtn, color = themeColors.textPrimary, fontFamily = QuraniFonts.uiArabic(context))
                    }
                }
            )
        }

        // Bottom Floating Recite / Hint / Search / Tune Pill
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = if (isLandscape) {
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 10.dp, end = 16.dp)
            } else {
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 98.dp, start = 16.dp, end = 16.dp)
            }
        ) {
            if (isListening) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(32.dp),
                        color = themeColors.surfaceElevated.copy(alpha = 0.96f),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .border(1.dp, themeColors.accent.copy(alpha = 0.55f), RoundedCornerShape(32.dp))
                            .clickable { onToggleRecite() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE05263)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_stop),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = strings.listening,
                                    color = themeColors.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                                if (lastHeardText.isNotBlank()) {
                                    val preview = lastHeardText.split(" ").takeLast(3).joinToString(" ")
                                    Text(
                                        text = preview,
                                        color = themeColors.accent,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontFamily = QuraniFonts.uiArabic(context)
                                    )
                                }
                            }
                        }
                    }

                    if (settings.hifzHideMode) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = themeColors.accent,
                            modifier = Modifier.clickable { onHintNextWord() }
                        ) {
                            val hintLabel = if (!hintFirstLetter.isNullOrBlank()) {
                                "${strings.hintNextWord} ($hintFirstLetter)"
                            } else {
                                strings.hintNextWord
                            }
                            Text(
                                text = hintLabel,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = QuraniFonts.uiArabic(context),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = themeColors.surface.copy(alpha = 0.95f),
                    shadowElevation = 8.dp,
                    modifier = Modifier.border(1.dp, themeColors.border, RoundedCornerShape(32.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(onClick = { showSearchSheet = true }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_search),
                                contentDescription = null,
                                tint = themeColors.textPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(onClick = { showDisplaySheet = true }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_tune),
                                contentDescription = null,
                                tint = themeColors.textPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        if (settings.hifzHideMode) {
                            TextButton(onClick = onHintNextWord) {
                                Text(
                                    text = strings.hintNextWord,
                                    color = themeColors.accent,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(24.dp))
                                .background(themeColors.accent.copy(alpha = 0.14f))
                                .clickable { onToggleRecite() }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_mic),
                                contentDescription = null,
                                tint = themeColors.accent,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = if (voiceState is VoiceEngineState.UnpackingModel) {
                                    strings.loadingModel
                                } else {
                                    strings.recite
                                },
                                color = themeColors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        }
                    }
                }
            }
        }

        // Tafsir Al-Muyassar + Bookmark + Note + Share Card Dialog on long-press
        selectedAyahForTafsir?.let { ayah ->
            val surah = surahs.firstOrNull { it.number == ayah.surahNumber }
            val ayahKey = "${ayah.surahNumber}:${ayah.numberInSurah}"
            val isBookmarked = bookmarks.any { it.ayahKey == ayahKey }
            val existingNote = ayahNotes.firstOrNull { it.ayahKey == ayahKey }?.noteText ?: ""
            var noteDraft by remember(ayahKey, existingNote) { mutableStateOf(existingNote) }

            AlertDialog(
                onDismissRequest = { selectedAyahForTafsir = null },
                containerColor = themeColors.surface,
                title = {
                    Text(
                        text = "${surah?.nameAr ?: ""} • ${strings.tafsirTitle} (${ArabicNormalizer.toArabicIndicDigits(ayah.numberInSurah)})",
                        color = themeColors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = ayah.textUthmani,
                            color = themeColors.textPrimary,
                            fontSize = 21.sp,
                            lineHeight = 36.sp,
                            fontFamily = QuraniFonts.mushaf(context, settings.fontStyle)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(
                                onClick = { onToggleBookmark(ayah) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (isBookmarked) strings.bookmarkRemove else strings.bookmarkAdd,
                                    color = themeColors.accent,
                                    fontSize = 12.sp,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                            TextButton(
                                onClick = {
                                    AyahShareHelper.shareAyahCard(
                                        context = context,
                                        ayah = ayah,
                                        surahNameAr = surah?.nameAr ?: "",
                                        fontStyle = settings.fontStyle,
                                        isDark = themeColors.isDark
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = strings.shareAyahCard,
                                    color = themeColors.accent,
                                    fontSize = 12.sp,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                        }
                        HorizontalDivider(color = themeColors.border)
                        Text(
                            text = ayah.tafsirAr.ifBlank { ayah.translationEn.ifBlank { "التفسير الميسر متاح بعد التحديث التلقائي." } },
                            color = themeColors.textSecondary,
                            fontSize = 14.sp,
                            lineHeight = 23.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                        HorizontalDivider(color = themeColors.border)
                        Text(
                            text = strings.noteLabel,
                            color = themeColors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                        OutlinedTextField(
                            value = noteDraft,
                            onValueChange = { noteDraft = it },
                            placeholder = {
                                Text(strings.notePlaceholder, fontSize = 12.sp, fontFamily = QuraniFonts.uiArabic(context))
                            },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        if (noteDraft != existingNote) {
                            onSaveAyahNote(ayah, noteDraft)
                        }
                        selectedAyahForTafsir = null
                    }) {
                        Text(if (noteDraft != existingNote) strings.saveBtn else strings.closeBtnSafe())
                    }
                }
            )
        }

        if (showDisplaySheet) {
            ModalBottomSheet(
                onDismissRequest = { showDisplaySheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = themeColors.surface
            ) {
                DisplayAndRecitationSheet(
                    settings = settings,
                    themeColors = themeColors,
                    strings = strings,
                    onUpdateSettings = onUpdateSettings,
                    onResetDefaults = onResetDefaults,
                    onClose = { showDisplaySheet = false }
                )
            }
        }

        if (showQuickJumpSheet) {
            ModalBottomSheet(
                onDismissRequest = { showQuickJumpSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = themeColors.surface
            ) {
                QuickJumpSheet(
                    pages = pages,
                    surahs = surahs,
                    currentPage = currentPage,
                    themeColors = themeColors,
                    strings = strings,
                    onSelectPage = {
                        onSelectPage(it)
                        showQuickJumpSheet = false
                    },
                    onSelectSurah = {
                        onSelectSurah(it)
                        showQuickJumpSheet = false
                    },
                    onSelectJuz = {
                        onSelectJuz(it)
                        showQuickJumpSheet = false
                    }
                )
            }
        }

        if (showSearchSheet) {
            ModalBottomSheet(
                onDismissRequest = { showSearchSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = themeColors.surface
            ) {
                SearchQuranSheet(
                    results = searchResults,
                    surahs = surahs,
                    themeColors = themeColors,
                    strings = strings,
                    onSearch = onSearch,
                    onSelectAyah = { ayah ->
                        onSelectPage(ayah.page)
                        ayah.words.firstOrNull()?.let { tok ->
                            onWordTapped(tok.globalIndex, ayah.page, ayah.surahNumber, ayah.numberInSurah)
                        }
                        showSearchSheet = false
                    }
                )
            }
        }
    }
}

private fun AppStrings.closeBtnSafe(): String = if (tabMushaf == "المصحف") "إغلاق" else "Close"

private sealed interface PageSegment {
    data class SurahHeader(val surahNumber: Int) : PageSegment
    data class AyahBlock(val ayahs: List<Ayah>) : PageSegment
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun MushafPageContent(
    page: QuranPage,
    surahMap: Map<Int, Surah>,
    bookmarkedKeys: Set<String>,
    notedKeys: Set<String>,
    controlsVisible: Boolean,
    settings: RecitationSettings,
    themeColors: ThemeColors,
    strings: AppStrings,
    activeWordGlobalIndex: Int,
    missedWordIndices: Set<Int>,
    revealedHifzIndices: Set<Int>,
    isLandscape: Boolean = false,
    isDualSpread: Boolean = false,
    onToggleDualSpread: (Boolean) -> Unit = {},
    onWordTapped: (Int, Int, Int, Int) -> Unit,
    onAyahLongPress: (Ayah) -> Unit,
    onUpdateSettings: ((RecitationSettings) -> RecitationSettings) -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val uthmanicFont = remember(settings.fontStyle) { QuraniFonts.mushaf(context, settings.fontStyle) }
    val uiFont = remember { QuraniFonts.uiArabic(context) }

    val activeAyahKey = remember(activeWordGlobalIndex, page) {
        page.ayahs.firstOrNull { ayah ->
            ayah.words.any { it.globalIndex == activeWordGlobalIndex }
        }?.let { it.surahNumber to it.numberInSurah }
    }

    val segments = remember(page) {
        val out = mutableListOf<PageSegment>()
        var currentAyahs = mutableListOf<Ayah>()
        page.ayahs.forEach { ayah ->
            if (ayah.numberInSurah == 1) {
                if (currentAyahs.isNotEmpty()) {
                    out.add(PageSegment.AyahBlock(currentAyahs))
                    currentAyahs = mutableListOf()
                }
                out.add(PageSegment.SurahHeader(ayah.surahNumber))
            }
            currentAyahs.add(ayah)
        }
        if (currentAyahs.isNotEmpty()) {
            out.add(PageSegment.AyahBlock(currentAyahs))
        }
        out
    }

    var activeLineCenterYInPage by remember(page.pageNumber) { mutableStateOf<Float?>(null) }

    LaunchedEffect(activeWordGlobalIndex, activeLineCenterYInPage) {
        val isPortraitFullFit = settings.fitMushaf15Lines && settings.readingMode == ReadingMode.READING && !isLandscape
        if (settings.autoScrollEnabled && activeWordGlobalIndex >= 0 && scrollState.maxValue > 0 && !isPortraitFullFit) {
            val lineY = activeLineCenterYInPage
            val targetY = if (lineY != null && scrollState.viewportSize > 0) {
                (lineY - scrollState.viewportSize * 0.42f).toInt().coerceIn(0, scrollState.maxValue)
            } else {
                val pageTokens = page.ayahs.flatMap { it.words }
                val localPos = pageTokens.indexOfFirst { it.globalIndex == activeWordGlobalIndex }
                if (localPos >= 0 && pageTokens.isNotEmpty()) {
                    val fraction = (localPos.toFloat() / pageTokens.size.toFloat()).coerceIn(0f, 1f)
                    (scrollState.maxValue * fraction).toInt()
                } else {
                    scrollState.value
                }
            }
            if (kotlin.math.abs(targetY - scrollState.value) > 18) {
                scrollState.animateScrollTo(
                    value = targetY,
                    animationSpec = tween(durationMillis = (420 / settings.scrollSpeed).toInt().coerceIn(180, 800))
                )
            }
        }
    }

    val topPad = if (controlsVisible) (if (isLandscape) 72.dp else 100.dp) else 26.dp
    val bottomPad = if (controlsVisible) (if (isLandscape) 74.dp else 160.dp) else 30.dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(settings.pinchToZoomEnabled, settings.arabicSizeSp, settings.fitMushaf15Lines) {
                if (!settings.pinchToZoomEnabled) return@pointerInput
                awaitEachGesture {
                    while (true) {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2) {
                            val zoom = event.calculateZoom()
                            if (isLandscape && zoom < 0.88f && !isDualSpread) {
                                onToggleDualSpread(true)
                                event.changes.forEach { it.consume() }
                            } else if (isLandscape && zoom > 1.12f && isDualSpread) {
                                onToggleDualSpread(false)
                                event.changes.forEach { it.consume() }
                            } else if (kotlin.math.abs(zoom - 1f) > 0.015f) {
                                val baseSize = if (settings.fitMushaf15Lines) 20f else settings.arabicSizeSp
                                val nextSize = (baseSize * zoom).coerceIn(14f, 42f)
                                onUpdateSettings {
                                    it.copy(
                                        fitMushaf15Lines = false,
                                        arabicSizeSp = nextSize
                                    )
                                }
                                event.changes.forEach { it.consume() }
                            }
                        }
                        if (pressedCount == 0) break
                    }
                }
            }
    ) {
        val headerCount = segments.count { it is PageSegment.SurahHeader }
        val totalChars = remember(page) { page.ayahs.sumOf { it.textUthmani.length } }
        val isFit15Mode = settings.fitMushaf15Lines && settings.readingMode == ReadingMode.READING
        val effectiveLineSpacing = if (isFit15Mode) 1.56f else settings.lineSpacingMultiplier
        val effectiveArabicSize = if (isFit15Mode) {
            val availH = (maxHeight.value - topPad.value - bottomPad.value - 28f - headerCount * 78f).coerceAtLeast(240f)
            val targetLines = if (page.pageNumber <= 2) 8.5f else 15.2f
            val lineH = (availH / targetLines).coerceIn(22f, 40f)
            val byHeight = lineH / effectiveLineSpacing
            val widthCharsScale = ((maxWidth.value - 44f) / 360f).coerceIn(0.85f, 1.35f)
            val densityScale = if (totalChars > 720) 0.94f else 1.0f
            (byHeight * widthCharsScale * densityScale).coerceIn(15.5f, 26f)
        } else {
            settings.arabicSizeSp
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(top = topPad, bottom = bottomPad, start = 10.dp, end = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        // Subtle Mushaf page frame
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, themeColors.accent.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (settings.readingMode == ReadingMode.READING) {
                segments.forEach { seg ->
                    when (seg) {
                        is PageSegment.SurahHeader -> {
                            val surah = surahMap[seg.surahNumber]
                            SurahOrnamentBanner(
                                surah = surah,
                                surahNumber = seg.surahNumber,
                                themeColors = themeColors,
                                strings = strings,
                                uthmanicFont = uthmanicFont,
                                uiFont = uiFont
                            )
                            if (seg.surahNumber != 1 && seg.surahNumber != 9) {
                                Text(
                                    text = strings.bismillah,
                                    color = themeColors.textPrimary,
                                    fontSize = (effectiveArabicSize * 0.92f).sp,
                                    fontFamily = uthmanicFont,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                )
                            }
                        }

                        is PageSegment.AyahBlock -> {
                            var blockTopY by remember { mutableFloatStateOf(0f) }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coords ->
                                        blockTopY = coords.positionInParent().y
                                    }
                            ) {
                                ContinuousMushafAyahBlock(
                                    ayahs = seg.ayahs,
                                    pageNumber = page.pageNumber,
                                    bookmarkedKeys = bookmarkedKeys,
                                    notedKeys = notedKeys,
                                    effectiveArabicSize = effectiveArabicSize,
                                    effectiveLineSpacing = effectiveLineSpacing,
                                    settings = settings,
                                    themeColors = themeColors,
                                    uthmanicFont = uthmanicFont,
                                    activeWordGlobalIndex = activeWordGlobalIndex,
                                    activeAyahKey = activeAyahKey,
                                    missedWordIndices = missedWordIndices,
                                    revealedHifzIndices = revealedHifzIndices,
                                    onActiveLineCenterY = { localY ->
                                        activeLineCenterYInPage = blockTopY + localY
                                    },
                                    onWordTapped = onWordTapped,
                                    onAyahLongPress = onAyahLongPress
                                )
                            }
                        }
                    }
                }
            } else {
                // Translation or Word-by-word mode
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    page.ayahs.forEach { ayah ->
                        if (ayah.numberInSurah == 1) {
                            val surah = surahMap[ayah.surahNumber]
                            SurahOrnamentBanner(
                                surah = surah,
                                surahNumber = ayah.surahNumber,
                                themeColors = themeColors,
                                strings = strings,
                                uthmanicFont = uthmanicFont,
                                uiFont = uiFont
                            )
                            if (ayah.surahNumber != 1 && ayah.surahNumber != 9) {
                                Text(
                                    text = strings.bismillah,
                                    color = themeColors.textPrimary,
                                    fontSize = (effectiveArabicSize * 0.9f).sp,
                                    fontFamily = uthmanicFont,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        val ayahDimmed = settings.spotlightMode && activeAyahKey != null &&
                            activeAyahKey != (ayah.surahNumber to ayah.numberInSurah)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (ayahDimmed) 0.42f else 1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(themeColors.surface.copy(alpha = 0.55f))
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = { onAyahLongPress(ayah) }
                                )
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ayah.words.forEach { token ->
                                    val isActive = token.globalIndex == activeWordGlobalIndex
                                    val isMissed = token.globalIndex in missedWordIndices
                                    val isHidden = settings.hifzHideMode && token.globalIndex !in revealedHifzIndices
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                when {
                                                    isActive -> themeColors.accent.copy(alpha = 0.25f)
                                                    isMissed -> Color(0xFFE05263).copy(alpha = 0.22f)
                                                    isHidden -> themeColors.textSecondary.copy(alpha = 0.22f)
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .clickable {
                                                onWordTapped(token.globalIndex, page.pageNumber, ayah.surahNumber, ayah.numberInSurah)
                                            }
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = TajweedHighlighter.applyTajweed(token.originalText, settings.tajweedColours),
                                            color = if (isHidden) Color.Transparent else themeColors.textPrimary,
                                            fontSize = effectiveArabicSize.sp,
                                            fontFamily = uthmanicFont
                                        )
                                        if (settings.readingMode == ReadingMode.WORDS) {
                                            Text(
                                                text = token.wordMeaning.ifBlank { token.normalizedText },
                                                color = themeColors.textSecondary,
                                                fontSize = (settings.meaningSizeSp * 0.85f).sp,
                                                fontFamily = uiFont
                                            )
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                        .size((effectiveArabicSize * 1.2f).dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AyahRosetteCanvas(
                                        number = ayah.numberInSurah,
                                        color = themeColors.accent,
                                        textColor = themeColors.textPrimary,
                                        dimmed = ayahDimmed
                                    )
                                }
                            }

                            if (settings.readingMode == ReadingMode.TRANSLATION && ayah.translationEn.isNotBlank()) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = "${ayah.surahNumber}:${ayah.numberInSurah} • ${ayah.translationEn}",
                                        color = themeColors.textSecondary,
                                        fontSize = settings.meaningSizeSp.sp,
                                        lineHeight = (settings.meaningSizeSp * 1.45f).sp,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Classic centered Mushaf page footer
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HorizontalDivider(
                    modifier = Modifier.width(36.dp),
                    color = themeColors.accent.copy(alpha = 0.35f)
                )
                Text(
                    text = ArabicNormalizer.toArabicIndicDigits(page.pageNumber),
                    color = themeColors.textSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = uiFont
                )
                HorizontalDivider(
                    modifier = Modifier.width(36.dp),
                    color = themeColors.accent.copy(alpha = 0.35f)
                )
            }
        }
    }
}

    }
@Composable
private fun ContinuousMushafAyahBlock(
    ayahs: List<Ayah>,
    pageNumber: Int,
    bookmarkedKeys: Set<String>,
    notedKeys: Set<String>,
    effectiveArabicSize: Float,
    effectiveLineSpacing: Float,
    settings: RecitationSettings,
    themeColors: ThemeColors,
    uthmanicFont: FontFamily,
    activeWordGlobalIndex: Int,
    activeAyahKey: Pair<Int, Int>?,
    missedWordIndices: Set<Int>,
    revealedHifzIndices: Set<Int>,
    onActiveLineCenterY: (Float) -> Unit = {},
    onWordTapped: (Int, Int, Int, Int) -> Unit,
    onAyahLongPress: (Ayah) -> Unit
) {
    val ayahLookup = remember(ayahs) {
        ayahs.associateBy { "${it.surahNumber}:${it.numberInSurah}" }
    }
    val tajweedCache = remember(ayahs, settings.tajweedColours) {
        if (!settings.tajweedColours) emptyMap()
        else buildMap {
            ayahs.forEach { ayah ->
                ayah.words.forEach { tok ->
                    put(tok.globalIndex, TajweedHighlighter.applyTajweed(tok.originalText, true))
                }
            }
        }
    }

    val wordRangesResult = remember(
        ayahs,
        activeWordGlobalIndex,
        activeAyahKey,
        missedWordIndices,
        revealedHifzIndices,
        settings.tajweedColours,
        settings.hifzHideMode,
        settings.spotlightMode,
        settings.cursorStyle,
        themeColors
    ) {
        var activeRange: IntRange? = null
        val missedRanges = mutableListOf<IntRange>()
        val text = buildAnnotatedString {
            ayahs.forEach { ayah ->
                val ayahDimmed = settings.spotlightMode && activeAyahKey != null &&
                    activeAyahKey != (ayah.surahNumber to ayah.numberInSurah)
                val ayahTag = "${ayah.surahNumber}:${ayah.numberInSurah}"

                pushStringAnnotation(tag = "AYAH", annotation = ayahTag)

                ayah.words.forEach { token ->
                    val isActive = token.globalIndex == activeWordGlobalIndex
                    val isMissed = token.globalIndex in missedWordIndices
                    val isHidden = settings.hifzHideMode && token.globalIndex !in revealedHifzIndices

                    pushStringAnnotation(
                        tag = "WORD",
                        annotation = "${token.globalIndex}|${ayah.surahNumber}|${ayah.numberInSurah}"
                    )

                    val startChar = length
                    val spanStyle = when {
                        isHidden -> SpanStyle(
                            color = Color.Transparent,
                            background = themeColors.textSecondary.copy(alpha = 0.18f)
                        )
                        isActive -> SpanStyle(
                            color = themeColors.accent,
                            fontWeight = FontWeight.Bold
                        )
                        isMissed -> SpanStyle(
                            color = Color(0xFFE56B78)
                        )
                        ayahDimmed -> SpanStyle(
                            color = themeColors.textPrimary.copy(alpha = 0.28f)
                        )
                        else -> SpanStyle(color = themeColors.textPrimary)
                    }

                    withStyle(spanStyle) {
                        if (settings.tajweedColours && !isHidden && !ayahDimmed) {
                            append(tajweedCache[token.globalIndex] ?: AnnotatedString(token.originalText))
                        } else {
                            append(token.originalText)
                        }
                    }
                    val endChar = length
                    if (endChar > startChar) {
                        if (isActive) activeRange = startChar until endChar
                        if (isMissed && !isHidden) missedRanges.add(startChar until endChar)
                    }

                    pop()
                    append(" ")
                }

                appendInlineContent(
                    id = "ayah_${ayah.surahNumber}_${ayah.numberInSurah}",
                    alternateText = " ﴿${ArabicNormalizer.toArabicIndicDigits(ayah.numberInSurah)}﴾ "
                )
                pop()
                append(" ")
            }
        }
        Triple(text, activeRange, missedRanges.toList())
    }
    val annotated = wordRangesResult.first
    val activeWordRange = wordRangesResult.second
    val missedWordRanges = wordRangesResult.third

    val rosetteSizeSp = (effectiveArabicSize * 1.28f).sp
    val inlineContent = remember(ayahs, effectiveArabicSize, themeColors, activeAyahKey, settings.spotlightMode) {
        ayahs.associate { ayah ->
            val ayahKey = "${ayah.surahNumber}:${ayah.numberInSurah}"
            val isMarked = ayahKey in bookmarkedKeys || ayahKey in notedKeys
            val ayahDimmed = settings.spotlightMode && activeAyahKey != null &&
                activeAyahKey != (ayah.surahNumber to ayah.numberInSurah)
            "ayah_${ayah.surahNumber}_${ayah.numberInSurah}" to InlineTextContent(
                Placeholder(
                    width = rosetteSizeSp,
                    height = rosetteSizeSp,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                )
            ) {
                AyahRosetteCanvas(
                    number = ayah.numberInSurah,
                    color = if (isMarked) Color(0xFFD4AF37) else themeColors.accent,
                    textColor = themeColors.textPrimary,
                    dimmed = ayahDimmed
                )
            }
        }
    }

    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val useCentered = settings.lineLockedMode || pageNumber <= 2 || pageNumber >= 585
    val density = androidx.compose.ui.platform.LocalDensity.current

    val targetActiveBox = remember(layoutResult, activeWordRange, annotated.length) {
        val res = layoutResult ?: return@remember null
        val range = activeWordRange ?: return@remember null
        val padX = with(density) { 5.dp.toPx() }
        val padY = with(density) { 2.5.dp.toPx() }
        val safeStart = range.first.coerceIn(0, (annotated.length - 1).coerceAtLeast(0))
        val safeEnd = range.last.coerceIn(safeStart, (annotated.length - 1).coerceAtLeast(safeStart))
        val line = res.getLineForOffset(safeStart)
        val lineEnd = res.getLineForOffset(safeEnd)
        val effectiveLast = if (line == lineEnd) safeEnd else (res.getLineEnd(line, visibleEnd = true) - 1).coerceAtLeast(safeStart)
        val bStart = res.getBoundingBox(safeStart)
        val bEnd = res.getBoundingBox(effectiveLast)
        val l = minOf(bStart.left, bEnd.left) - padX
        val r = maxOf(bStart.right, bEnd.right) + padX
        val t = res.getLineTop(line) + padY
        val b = res.getLineBottom(line) - padY
        if (r > l && b > t) listOf(l, t, r, b) else null
    }

    LaunchedEffect(targetActiveBox) {
        if (targetActiveBox != null) {
            onActiveLineCenterY((targetActiveBox[1] + targetActiveBox[3]) / 2f)
        }
    }

    val glideSpec = spring<Float>(dampingRatio = 0.86f, stiffness = 420f)
    val animLeft by animateFloatAsState(targetValue = targetActiveBox?.get(0) ?: 0f, animationSpec = glideSpec, label = "boxL")
    val animTop by animateFloatAsState(targetValue = targetActiveBox?.get(1) ?: 0f, animationSpec = glideSpec, label = "boxT")
    val animRight by animateFloatAsState(targetValue = targetActiveBox?.get(2) ?: 0f, animationSpec = glideSpec, label = "boxR")
    val animBottom by animateFloatAsState(targetValue = targetActiveBox?.get(3) ?: 0f, animationSpec = glideSpec, label = "boxB")
    val animBoxAlpha by animateFloatAsState(
        targetValue = if (targetActiveBox != null) 1f else 0f,
        animationSpec = tween(160),
        label = "boxA"
    )

    Text(
        text = annotated,
        inlineContent = inlineContent,
        fontSize = effectiveArabicSize.sp,
        lineHeight = (effectiveArabicSize * effectiveLineSpacing).sp,
        fontFamily = uthmanicFont,
        textAlign = if (useCentered) TextAlign.Center else TextAlign.Justify,
        onTextLayout = { layoutResult = it },
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val res = layoutResult ?: return@drawBehind
                val padX = 5.dp.toPx()
                val padY = 2.5.dp.toPx()
                val radius = CornerRadius(10.dp.toPx(), 10.dp.toPx())

                fun drawRangeSegments(range: IntRange, onSegment: (Float, Float, Float, Float) -> Unit) {
                    val safeStart = range.first.coerceIn(0, (annotated.length - 1).coerceAtLeast(0))
                    val safeEnd = range.last.coerceIn(safeStart, (annotated.length - 1).coerceAtLeast(safeStart))
                    val startLine = res.getLineForOffset(safeStart)
                    val endLine = res.getLineForOffset(safeEnd)
                    for (line in startLine..endLine) {
                        val lineFirst = if (line == startLine) safeStart else res.getLineStart(line)
                        val lineLast = if (line == endLine) safeEnd else (res.getLineEnd(line, visibleEnd = true) - 1).coerceAtLeast(lineFirst)
                        val bStart = res.getBoundingBox(lineFirst)
                        val bEnd = res.getBoundingBox(lineLast)
                        val left = minOf(bStart.left, bEnd.left) - padX
                        val right = maxOf(bStart.right, bEnd.right) + padX
                        val top = res.getLineTop(line) + padY
                        val bottom = res.getLineBottom(line) - padY
                        if (right > left && bottom > top) {
                            onSegment(left, top, right, bottom)
                        }
                    }
                }

                if (animBoxAlpha > 0.02f && animRight > animLeft && animBottom > animTop) {
                    val fillAlpha = (if (settings.cursorStyle == ReadingCursorStyle.GLOW) 0.20f else 0.13f) * animBoxAlpha
                    val strokeAlpha = 0.50f * animBoxAlpha
                    drawRoundRect(
                        color = themeColors.accent.copy(alpha = fillAlpha),
                        topLeft = Offset(animLeft, animTop),
                        size = Size(animRight - animLeft, animBottom - animTop),
                        cornerRadius = radius
                    )
                    drawRoundRect(
                        color = themeColors.accent.copy(alpha = strokeAlpha),
                        topLeft = Offset(animLeft, animTop),
                        size = Size(animRight - animLeft, animBottom - animTop),
                        cornerRadius = radius,
                        style = Stroke(width = 1.15.dp.toPx())
                    )
                }

                missedWordRanges.forEach { range ->
                    drawRangeSegments(range) { l, _, r, b ->
                        val y = b - 1.dp.toPx()
                        drawLine(
                            color = Color(0xFFE05263).copy(alpha = 0.85f),
                            start = Offset(l + 2.dp.toPx(), y),
                            end = Offset(r - 2.dp.toPx(), y),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f), 0f)
                        )
                    }
                }
            }
            .pointerInput(annotated) {
                detectTapGestures(
                    onTap = { pos ->
                        val res = layoutResult ?: return@detectTapGestures
                        val offset = res.getOffsetForPosition(pos)
                        val wordAnn = annotated.getStringAnnotations("WORD", offset, offset).firstOrNull()
                        if (wordAnn != null) {
                            val parts = wordAnn.item.split("|")
                            if (parts.size == 3) {
                                val gIdx = parts[0].toIntOrNull() ?: return@detectTapGestures
                                val sNum = parts[1].toIntOrNull() ?: return@detectTapGestures
                                val aNum = parts[2].toIntOrNull() ?: return@detectTapGestures
                                onWordTapped(gIdx, pageNumber, sNum, aNum)
                            }
                        }
                    },
                    onLongPress = { pos ->
                        val res = layoutResult ?: return@detectTapGestures
                        val offset = res.getOffsetForPosition(pos)
                        val ayahAnn = annotated.getStringAnnotations("AYAH", offset, offset).firstOrNull()
                        if (ayahAnn != null) {
                            ayahLookup[ayahAnn.item]?.let(onAyahLongPress)
                        }
                    }
                )
            }
    )
}

@Composable
private fun AyahRosetteCanvas(
    number: Int,
    color: Color,
    textColor: Color,
    dimmed: Boolean
) {
    val alpha = if (dimmed) 0.32f else 0.92f
    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(alpha),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val rOuter = size.minDimension * 0.46f
            val rInner = size.minDimension * 0.34f
            val path = Path()
            val points = 16
            for (i in 0 until points) {
                val angle = (i * 2.0 * Math.PI / points)
                val r = if (i % 2 == 0) rOuter else rInner
                val x = cx + (r * cos(angle)).toFloat()
                val y = cy + (r * sin(angle)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path = path, color = color.copy(alpha = 0.18f))
            drawPath(path = path, color = color, style = Stroke(width = 2.2f))
            drawCircle(color = color.copy(alpha = 0.65f), radius = rInner * 0.78f, style = Stroke(width = 1.2f))
        }
        val numText = ArabicNormalizer.toArabicIndicDigits(number)
        val numSize = when {
            number >= 100 -> 8.sp
            number >= 10 -> 9.5.sp
            else -> 11.sp
        }
        Text(
            text = numText,
            color = textColor,
            fontSize = numSize,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SurahOrnamentBanner(
    surah: Surah?,
    surahNumber: Int,
    themeColors: ThemeColors,
    strings: AppStrings,
    uthmanicFont: FontFamily,
    uiFont: FontFamily
) {
    val title = surah?.nameAr ?: "${strings.surahLabel} $surahNumber"
    val revLabel = if (surah?.revelationType?.equals("Medinan", ignoreCase = true) == true) {
        strings.madaniLabel
    } else {
        strings.makkiLabel
    }
    val ayahsText = "${ArabicNormalizer.toArabicIndicDigits(surah?.ayahs?.size ?: 0)} ${strings.ayahsCount}"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(themeColors.accent.copy(alpha = 0.11f))
            .border(1.5.dp, themeColors.accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = revLabel,
                color = themeColors.textSecondary,
                fontSize = 11.sp,
                fontFamily = uiFont
            )
            Text(
                text = title,
                color = themeColors.textPrimary,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = uthmanicFont,
                textAlign = TextAlign.Center
            )
            Text(
                text = ayahsText,
                color = themeColors.textSecondary,
                fontSize = 11.sp,
                fontFamily = uiFont
            )
        }
    }
}

@Composable
private fun DisplayAndRecitationSheet(
    settings: RecitationSettings,
    themeColors: ThemeColors,
    strings: AppStrings,
    onUpdateSettings: ((RecitationSettings) -> RecitationSettings) -> Unit,
    onResetDefaults: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var showRecitationSubpage by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!showRecitationSubpage) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(themeColors.surfaceElevated)
                        .padding(4.dp)
                ) {
                    listOf(
                        ReadingMode.READING to strings.readingTab,
                        ReadingMode.TRANSLATION to strings.translationTab,
                        ReadingMode.WORDS to strings.wordsTab
                    ).forEach { (mode, label) ->
                        val selected = settings.readingMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) themeColors.surface else Color.Transparent)
                                .clickable { onUpdateSettings { it.copy(readingMode = mode) } }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = themeColors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        }
                    }
                }
                IconButton(onClick = onClose) {
                    Icon(painterResource(R.drawable.ic_close), null, tint = themeColors.textPrimary)
                }
            }

            Text(
                text = strings.pageColour,
                color = themeColors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontFamily = QuraniFonts.uiArabic(context)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    Triple(PageTheme.NIGHT, strings.themeNight, Color(0xFF000000) to Color.White),
                    Triple(PageTheme.CHARCOAL, strings.themeCharcoal, Color(0xFF1F222A) to Color.White),
                    Triple(PageTheme.SEPIA, strings.themeSepia, Color(0xFFF5ECD8) to Color(0xFF2B2113)),
                    Triple(PageTheme.PAPER, strings.themePaper, Color(0xFFFFFFFF) to Color(0xFF161616))
                ).forEach { (theme, label, colors) ->
                    val selected = settings.pageTheme == theme
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.first)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) themeColors.accent else themeColors.border,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onUpdateSettings { it.copy(pageTheme = theme) } }
                            .padding(vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = strings.sampleArabicWord,
                            color = colors.second,
                            fontSize = 18.sp,
                            fontFamily = QuraniFonts.uthmanic(context)
                        )
                        Text(
                            text = label,
                            color = colors.second.copy(alpha = 0.8f),
                            fontSize = 11.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }
                }
            }

            Text(
                text = strings.textColour,
                color = themeColors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontFamily = QuraniFonts.uiArabic(context)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    TextTone.STANDARD to strings.toneStandard,
                    TextTone.SOFT to strings.toneSoft,
                    TextTone.WARM to strings.toneWarm
                ).forEach { (tone, label) ->
                    val selected = settings.textTone == tone
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(themeColors.surfaceElevated)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) themeColors.accent else themeColors.border,
                                shape = RoundedCornerShape(22.dp)
                            )
                            .clickable { onUpdateSettings { it.copy(textTone = tone) } }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = themeColors.textPrimary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }
                }
            }

            Text(
                text = strings.fontStyleLabel,
                color = themeColors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontFamily = QuraniFonts.uiArabic(context)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    MushafFontStyle.UTHMANIC_HAFS to strings.fontUthmanic,
                    MushafFontStyle.AMIRI_QURAN to strings.fontAmiri
                ).forEach { (style, label) ->
                    val selected = settings.fontStyle == style
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(themeColors.surfaceElevated)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) themeColors.accent else themeColors.border,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onUpdateSettings { it.copy(fontStyle = style) } }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = themeColors.textPrimary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp,
                            fontFamily = QuraniFonts.mushaf(context, style)
                        )
                    }
                }
            }

            SettingSwitchRow(
                title = strings.fitMushaf15Lines,
                subtitle = strings.fitMushaf15LinesDesc,
                checked = settings.fitMushaf15Lines,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(fitMushaf15Lines = c) } }
            )
            SettingSwitchRow(
                title = strings.pinchToZoom,
                subtitle = strings.pinchToZoomDesc,
                checked = settings.pinchToZoomEnabled,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(pinchToZoomEnabled = c) } }
            )
            SettingSliderRow(
                label = strings.arabicSize,
                valueText = "${settings.arabicSizeSp.roundToInt()}",
                value = settings.arabicSizeSp,
                range = 14f..42f,
                themeColors = themeColors,
                onValueChange = { v -> onUpdateSettings { it.copy(fitMushaf15Lines = false, arabicSizeSp = v) } }
            )
            SettingSliderRow(
                label = strings.meaningSize,
                valueText = "${settings.meaningSizeSp.roundToInt()}",
                value = settings.meaningSizeSp,
                range = 11f..22f,
                themeColors = themeColors,
                onValueChange = { v -> onUpdateSettings { it.copy(meaningSizeSp = v) } }
            )
            SettingSliderRow(
                label = strings.lineSpacing,
                valueText = "${(settings.lineSpacingMultiplier * 10).roundToInt() / 10f}x",
                value = settings.lineSpacingMultiplier,
                range = 1.25f..2.5f,
                themeColors = themeColors,
                onValueChange = { v -> onUpdateSettings { it.copy(lineSpacingMultiplier = v) } }
            )

            HorizontalDivider(color = themeColors.border)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showRecitationSubpage = true }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.recitationAndScreen,
                    color = themeColors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                Icon(
                    painter = painterResource(R.drawable.ic_back),
                    contentDescription = null,
                    tint = themeColors.textSecondary
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { showRecitationSubpage = false }) {
                    Icon(painterResource(R.drawable.ic_back), null, tint = themeColors.textPrimary)
                }
                Text(
                    text = strings.recitationAndScreen,
                    color = themeColors.textPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                IconButton(onClick = onClose) {
                    Icon(painterResource(R.drawable.ic_close), null, tint = themeColors.textPrimary)
                }
            }

            // 1. Voice Tracking & AI
            SettingsSectionHeader(title = strings.settingsSectionTracking, themeColors = themeColors)
            SettingSwitchRow(
                title = strings.followMyRecitation,
                subtitle = strings.followMyRecitationDesc,
                checked = settings.followRecitation,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(followRecitation = c) } }
            )
            SettingSwitchRow(
                title = strings.fastResponseLabel,
                subtitle = strings.fastResponseDesc,
                checked = settings.fastResponseMode,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(fastResponseMode = c) } }
            )
            SettingSwitchRow(
                title = strings.noiseSuppressionLabel,
                subtitle = strings.noiseSuppressionDesc,
                checked = settings.noiseSuppressionEnabled,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(noiseSuppressionEnabled = c) } }
            )
            SettingSwitchRow(
                title = strings.lockSurahNoJump,
                subtitle = strings.lockSurahNoJumpDesc,
                checked = settings.lockSurahNoJump,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(lockSurahNoJump = c) } }
            )
            SettingSwitchRow(
                title = strings.autoLockSurahLabel,
                subtitle = strings.autoLockSurahDesc,
                checked = settings.autoLockSurahEnabled,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(autoLockSurahEnabled = c) } }
            )
            SettingSliderRow(
                label = strings.sensitivity,
                valueText = "${(settings.trackingSensitivity * 100).roundToInt()}%",
                value = settings.trackingSensitivity,
                range = 0.45f..0.88f,
                themeColors = themeColors,
                onValueChange = { v -> onUpdateSettings { it.copy(trackingSensitivity = v) } }
            )

            HorizontalDivider(color = themeColors.border)

            // 2. Hifz & Tajweed
            SettingsSectionHeader(title = strings.settingsSectionHifz, themeColors = themeColors)
            SettingSwitchRow(
                title = strings.hifzHideMode,
                subtitle = strings.hifzHideModeDesc,
                checked = settings.hifzHideMode,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(hifzHideMode = c) } }
            )
            SettingSwitchRow(
                title = strings.strictHifzLabel,
                subtitle = strings.strictHifzDesc,
                checked = settings.strictHifzMode,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(strictHifzMode = c) } }
            )
            SettingSwitchRow(
                title = strings.errorAlertLabel,
                subtitle = strings.errorAlertDesc,
                checked = settings.errorAlertEnabled,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(errorAlertEnabled = c) } }
            )
            SettingSwitchRow(
                title = strings.showMistakes,
                subtitle = null,
                checked = settings.showMistakes,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(showMistakes = c) } }
            )
            SettingSwitchRow(
                title = strings.tajweedColours,
                subtitle = strings.tajweedColoursDesc,
                checked = settings.tajweedColours,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(tajweedColours = c) } }
            )

            HorizontalDivider(color = themeColors.border)

            // 3. Screen & Layout
            SettingsSectionHeader(title = strings.settingsSectionDisplayScreen, themeColors = themeColors)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.readingCursor,
                    color = themeColors.textPrimary,
                    fontSize = 15.sp,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(themeColors.surfaceElevated)
                        .padding(4.dp)
                ) {
                    listOf(
                        ReadingCursorStyle.GLOW to strings.cursorGlow,
                        ReadingCursorStyle.GLASS to strings.cursorGlass
                    ).forEach { (style, label) ->
                        val selected = settings.cursorStyle == style
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) themeColors.surface else Color.Transparent)
                                .clickable { onUpdateSettings { it.copy(cursorStyle = style) } }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = label,
                                color = themeColors.textPrimary,
                                fontSize = 13.sp,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        }
                    }
                }
            }
            SettingSwitchRow(
                title = strings.spotlightMode,
                subtitle = strings.spotlightModeDesc,
                checked = settings.spotlightMode,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(spotlightMode = c) } }
            )
            SettingSwitchRow(
                title = strings.lineLockedMode,
                subtitle = strings.lineLockedModeDesc,
                checked = settings.lineLockedMode,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(lineLockedMode = c) } }
            )
            SettingSwitchRow(
                title = strings.arabicPageHeadings,
                subtitle = strings.arabicPageHeadingsDesc,
                checked = settings.arabicPageHeadings,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(arabicPageHeadings = c) } }
            )
            SettingSwitchRow(
                title = strings.hideControls,
                subtitle = strings.hideControlsDesc,
                checked = settings.hideControlsWhileReading,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(hideControlsWhileReading = c) } }
            )
            SettingSwitchRow(
                title = strings.keepScreenOn,
                subtitle = null,
                checked = settings.keepScreenOn,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(keepScreenOn = c) } }
            )

            HorizontalDivider(color = themeColors.border)

            // 4. Audio & Scrolling
            SettingsSectionHeader(title = strings.settingsSectionAudioScroll, themeColors = themeColors)
            SettingSwitchRow(
                title = strings.autoScroll,
                subtitle = null,
                checked = settings.autoScrollEnabled,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(autoScrollEnabled = c) } }
            )
            SettingSliderRow(
                label = strings.scrollSpeed,
                valueText = "${(settings.scrollSpeed * 10).roundToInt() / 10f}x",
                value = settings.scrollSpeed,
                range = 0.5f..2.0f,
                themeColors = themeColors,
                onValueChange = { v -> onUpdateSettings { it.copy(scrollSpeed = v) } }
            )
            SettingSliderRow(
                label = strings.audioSpeedLabel,
                valueText = "${(settings.audioSpeed * 100).roundToInt() / 100f}x",
                value = settings.audioSpeed,
                range = 0.75f..1.5f,
                themeColors = themeColors,
                onValueChange = { v -> onUpdateSettings { it.copy(audioSpeed = v) } }
            )
            SettingSwitchRow(
                title = strings.audioLoopLabel,
                subtitle = null,
                checked = settings.audioLoop,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(audioLoop = c) } }
            )
            SettingSwitchRow(
                title = strings.wifiOnlyDownload,
                subtitle = null,
                checked = settings.downloadWifiOnly,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(downloadWifiOnly = c) } }
            )
            HorizontalDivider(color = themeColors.border)
            OutlinedButton(
                onClick = {
                    onResetDefaults()
                    onClose()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.resetToDefaults,
                    color = themeColors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SettingSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    themeColors: ThemeColors,
    onValueChange: (Float) -> Unit
) {
    val context = LocalContext.current
    var localValue by remember(value) { mutableFloatStateOf(value) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.width(105.dp)) {
            Text(
                text = label,
                color = themeColors.textPrimary,
                fontSize = 13.sp,
                fontFamily = QuraniFonts.uiArabic(context)
            )
            Text(
                text = valueText,
                color = themeColors.accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = QuraniFonts.uiArabic(context)
            )
        }
        Slider(
            value = localValue,
            onValueChange = {
                localValue = it
                onValueChange(it)
            },
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = themeColors.accent,
                activeTrackColor = themeColors.accent
            ),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    themeColors: ThemeColors,
    onCheckedChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                color = themeColors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = QuraniFonts.uiArabic(context)
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = themeColors.textSecondary,
                    fontSize = 12.sp,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun QuickJumpSheet(
    pages: List<QuranPage>,
    surahs: List<Surah>,
    currentPage: QuranPage?,
    themeColors: ThemeColors,
    strings: AppStrings,
    onSelectPage: (Int) -> Unit,
    onSelectSurah: (Int) -> Unit,
    onSelectJuz: (Int) -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(2) }
    var surahQuery by remember { mutableStateOf("") }

    val currentPageNum = currentPage?.pageNumber ?: 1
    val currentSurahNum = currentPage?.primarySurahNumber ?: 1
    val currentJuzNum = currentPage?.juzNumber ?: 1

    val surahListState = rememberLazyListState()
    val pageStripState = rememberLazyListState()

    val filteredSurahs = remember(surahs, surahQuery) {
        if (surahQuery.isBlank()) surahs
        else {
            val q = surahQuery.trim().lowercase()
            val normQ = ArabicNormalizer.normalizeForComparison(surahQuery)
            surahs.filter {
                it.number.toString() == q ||
                    it.nameEn.lowercase().contains(q) ||
                    it.nameAr.contains(surahQuery.trim()) ||
                    (normQ.isNotEmpty() && ArabicNormalizer.normalizeForComparison(it.nameAr).contains(normQ))
            }
        }
    }

    LaunchedEffect(activeTab, currentSurahNum, currentPageNum, pages.size) {
        if (activeTab == 2 && surahQuery.isBlank()) {
            val idx = filteredSurahs.indexOfFirst { it.number == currentSurahNum }
            if (idx >= 0) surahListState.scrollToItem(idx)
        } else if (activeTab == 1 && pages.isNotEmpty()) {
            val idx = pages.indexOfFirst { it.pageNumber == currentPageNum }
            if (idx >= 0) pageStripState.scrollToItem(idx)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 420.dp, max = 560.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 3 Clean Index Tabs: Juz | Pages | Surahs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(themeColors.surfaceElevated)
                .padding(4.dp)
        ) {
            listOf(
                Triple(2, R.drawable.ic_surah, strings.surahsTab),
                Triple(0, R.drawable.ic_juz, strings.juzsTab),
                Triple(1, R.drawable.ic_page, strings.pagesTab)
            ).forEach { (idx, iconRes, label) ->
                val selected = activeTab == idx
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) themeColors.surface else Color.Transparent)
                        .clickable { activeTab = idx }
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = if (selected) themeColors.accent else themeColors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        color = if (selected) themeColors.textPrimary else themeColors.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                }
            }
        }

        when (activeTab) {
            2 -> {
                OutlinedTextField(
                    value = surahQuery,
                    onValueChange = { surahQuery = it },
                    placeholder = {
                        Text(strings.searchSurahPlaceholder, fontFamily = QuraniFonts.uiArabic(context), fontSize = 13.sp)
                    },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_search), null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    state = surahListState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredSurahs, key = { it.number }) { surah ->
                        val isCurrent = surah.number == currentSurahNum
                        val startPage = surah.ayahs.firstOrNull()?.page ?: 1
                        val revText = if (surah.revelationType.equals("Medinan", true)) strings.madaniLabel else strings.makkiLabel
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isCurrent) themeColors.accent.copy(alpha = 0.14f) else themeColors.surfaceElevated)
                                .border(
                                    width = if (isCurrent) 1.5.dp else 1.dp,
                                    color = if (isCurrent) themeColors.accent else themeColors.border,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectSurah(surah.number) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (isCurrent) themeColors.accent else themeColors.surface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = ArabicNormalizer.toArabicIndicDigits(surah.number),
                                        color = if (isCurrent) Color.White else themeColors.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = QuraniFonts.uiArabic(context)
                                    )
                                }
                                Column {
                                    Text(
                                        text = surah.nameAr,
                                        color = themeColors.textPrimary,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = QuraniFonts.uthmanic(context)
                                    )
                                    Text(
                                        text = "${surah.nameEn} • $revText • ${surah.ayahs.size} ${strings.ayahsCount}",
                                        color = themeColors.textSecondary,
                                        fontSize = 11.sp,
                                        fontFamily = QuraniFonts.uiArabic(context)
                                    )
                                }
                            }
                            Text(
                                text = "${strings.pageLabel} ${ArabicNormalizer.toArabicIndicDigits(startPage)}",
                                color = themeColors.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        }
                    }
                }
            }

            0 -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items((1..30).toList()) { juz ->
                        val isCurrent = juz == currentJuzNum
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isCurrent) themeColors.accent.copy(alpha = 0.16f) else themeColors.surfaceElevated)
                                .border(
                                    width = if (isCurrent) 1.5.dp else 1.dp,
                                    color = if (isCurrent) themeColors.accent else themeColors.border,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectJuz(juz) }
                                .padding(vertical = 14.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${strings.juzLabel} ${ArabicNormalizer.toArabicIndicDigits(juz)}",
                                color = themeColors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                            Text(
                                text = "$juz / 30",
                                color = themeColors.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            else -> {
                val maxP = pages.size.coerceAtLeast(1)
                var sliderPage by remember(currentPageNum) { mutableFloatStateOf(currentPageNum.toFloat()) }
                val targetPageInt = sliderPage.roundToInt().coerceIn(1, maxP)
                val previewPage = pages.getOrNull(targetPageInt - 1)

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = themeColors.surfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${strings.pageLabel} ${ArabicNormalizer.toArabicIndicDigits(targetPageInt)} / ${ArabicNormalizer.toArabicIndicDigits(maxP)}",
                                    color = themeColors.textPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                                Text(
                                    text = previewPage?.primarySurahNameAr ?: "",
                                    color = themeColors.accent,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = QuraniFonts.uthmanic(context)
                                )
                            }
                            Slider(
                                value = sliderPage,
                                onValueChange = { sliderPage = it },
                                valueRange = 1f..maxP.toFloat().coerceAtLeast(1f),
                                colors = SliderDefaults.colors(
                                    thumbColor = themeColors.accent,
                                    activeTrackColor = themeColors.accent
                                )
                            )
                            Button(
                                onClick = { onSelectPage(targetPageInt) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${strings.jumpToPageBtn} ${ArabicNormalizer.toArabicIndicDigits(targetPageInt)}",
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                        }
                    }

                    LazyRow(
                        state = pageStripState,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        items(pages, key = { it.pageNumber }) { page ->
                            val isCurrent = page.pageNumber == currentPageNum
                            Column(
                                modifier = Modifier
                                    .width(92.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isCurrent) themeColors.accent.copy(alpha = 0.16f) else themeColors.surfaceElevated)
                                    .border(
                                        width = if (isCurrent) 2.dp else 1.dp,
                                        color = if (isCurrent) themeColors.accent else themeColors.border,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectPage(page.pageNumber) }
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = ArabicNormalizer.toArabicIndicDigits(page.pageNumber),
                                    color = themeColors.textPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                                Text(
                                    text = page.primarySurahNameAr,
                                    color = themeColors.textSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun SearchQuranSheet(
    results: List<Ayah>,
    surahs: List<Surah>,
    themeColors: ThemeColors,
    strings: AppStrings,
    onSearch: (String) -> Unit,
    onSelectAyah: (Ayah) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val surahMap = remember(surahs) { surahs.associateBy { it.number } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(480.dp)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                onSearch(it)
            },
            placeholder = { Text(strings.searchPlaceholder, fontFamily = QuraniFonts.uiArabic(context)) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (query.isNotBlank() && results.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(strings.noResults, color = themeColors.textSecondary)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(results) { ayah ->
                    val s = surahMap[ayah.surahNumber]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(themeColors.surfaceElevated)
                            .clickable { onSelectAyah(ayah) }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${s?.nameAr ?: ""} • ${ArabicNormalizer.toArabicIndicDigits(ayah.numberInSurah)}",
                            color = themeColors.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                        Text(
                            text = ayah.textUthmani,
                            color = themeColors.textPrimary,
                            fontSize = 18.sp,
                            fontFamily = QuraniFonts.uthmanic(context)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(
    title: String,
    themeColors: ThemeColors
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = themeColors.accent.copy(alpha = 0.12f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            color = themeColors.accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = QuraniFonts.uiArabic(context),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
