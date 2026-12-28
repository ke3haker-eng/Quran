package com.qurani.app.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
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
import com.qurani.app.data.local.AyahVideoExportHelper
import com.qurani.app.data.local.BookmarkEntity
import com.qurani.app.data.local.QcfFontPackState
import com.qurani.app.data.local.TajweedHighlighter
import com.qurani.app.data.local.SajdahData
import com.qurani.app.data.local.SessionReportCardHelper
import com.qurani.app.data.local.UthmaniTextSanitizer
import com.qurani.app.data.model.AppLanguage
import com.qurani.app.data.model.HifzErrorPolicy
import com.qurani.app.data.model.WordTrackingMode
import com.qurani.app.data.model.ReadingPreset
import com.qurani.app.data.model.HifzMaskStyle
import com.qurani.app.data.model.HifzRevealEffect
import com.qurani.app.data.model.Ayah
import com.qurani.app.data.model.AyahCardTheme
import com.qurani.app.data.model.HifzRangeSession
import com.qurani.app.data.model.MistakeAlert
import com.qurani.app.data.model.MushafFontStyle
import com.qurani.app.data.model.PageTransitionStyle
import com.qurani.app.data.model.PageTheme
import com.qurani.app.data.model.QuranPage
import com.qurani.app.data.model.ReadingCursorStyle
import com.qurani.app.data.model.ReadingMode
import com.qurani.app.data.model.RecitationPace
import com.qurani.app.data.model.VerificationLevel
import com.qurani.app.data.model.RecitationSettings
import com.qurani.app.data.model.Surah
import com.qurani.app.data.model.TextTone
import com.qurani.app.data.model.ThemeColors
import com.qurani.app.ui.i18n.AppStrings
import com.qurani.app.ui.theme.QuraniFonts
import com.qurani.app.voice.AVAILABLE_RECITERS
import com.qurani.app.voice.ReciterInfo
import com.qurani.app.voice.AVAILABLE_VOICE_PACKS
import com.qurani.app.voice.VoiceEngineState
import com.qurani.app.voice.VoicePackDownloadStatus
import com.qurani.app.voice.VoicePackProgress
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MushafScreen(
    pages: List<QuranPage>,
    surahs: List<Surah>,
    currentPageNumber: Int,
    activeWordGlobalIndex: Int,
    missedWordIndices: Set<Int>,
    revealedHifzIndices: Set<Int>,
    playingSurah: Int?,
    playingReciterId: String = "afs",
    audioIsPaused: Boolean = false,
    audioPositionMs: Long = 0L,
    audioDurationMs: Long = 0L,
    getAvailableRecitersForSurah: (Int) -> List<ReciterInfo> = { emptyList() },
    hasOfflineAudio: (Int) -> Boolean,
    downloadingProgress: Map<Int, Float> = emptyMap(),
    audioDownloadedTick: Int = 0,
    onDownloadSurah: (Int) -> Unit = {},
    onCancelDownload: (Int) -> Unit = {},
    voicePackStates: Map<String, VoicePackProgress> = emptyMap(),
    voicePackDownloadError: String? = null,
    voiceEngineDiagnostics: String = "",
    voiceEngineErrorDetail: String? = null,
    totalVoicePacksMb: Float = 0f,
    onDownloadOrResumeVoicePack: (String) -> Unit = {},
    onPauseVoicePackDownload: (String) -> Unit = {},
    onCancelVoicePackDownload: (String) -> Unit = {},
    onDeleteVoicePack: (String) -> Unit = {},
    onActivateVoicePack: (String) -> Unit = {},
    onClearVoicePackError: () -> Unit = {},
    onTestVoicePack: (String) -> Unit = {},
    qcfFontPackState: QcfFontPackState = QcfFontPackState(),
    onDownloadQcfFontPack: () -> Unit = {},
    onPauseQcfFontPackDownload: () -> Unit = {},
    onDeleteQcfFontPack: () -> Unit = {},
    onToggleHifzHideMode: () -> Unit = {},
    pendingScrollToSurah: Int? = null,
    onClearPendingScrollToSurah: () -> Unit = {},
    isVoiceSearchMode: Boolean = false,
    voiceSearchQuery: String = "",
    voiceSearchResults: List<Ayah> = emptyList(),
    onStartVoiceSearch: () -> Unit = {},
    onStopVoiceSearch: () -> Unit = {},
    onDismissVoiceSearch: () -> Unit = {},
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
    onToggleManualSurahLock: () -> Unit = {},
    onToggleAudioPauseResume: () -> Unit = {},
    onSeekAudioTo: (Long) -> Unit = {},
    onSeekAudioBy: (Long) -> Unit = {},
    onSwitchAudioReciter: (String) -> Unit = {},
    onStopAudio: () -> Unit = {},
    onControlsVisibilityChanged: (Boolean) -> Unit = {},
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
    var showVoiceErrorDialog by remember { mutableStateOf(false) }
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
            if (kotlin.math.abs(pagerState.currentPage - targetIdx) > 3) {
                pagerState.scrollToPage(targetIdx)
            } else {
                pagerState.animateScrollToPage(
                    page = targetIdx,
                    animationSpec = tween(durationMillis = (500 / settings.scrollSpeed).toInt().coerceIn(200, 850))
                )
            }
        }
    }

    LaunchedEffect(pagerState, pages.size, isWideScreen) {
        if (pages.isEmpty()) return@LaunchedEffect
        snapshotFlow { pagerState.settledPage }.collect { settledIdx ->
            val mappedIdx = if (isWideScreen && pages.size >= 2) settledIdx * 2 else settledIdx
            val pageNum = pages.getOrNull(mappedIdx)?.pageNumber ?: (mappedIdx + 1)
            if (pageNum != currentPageNumber && !(isWideScreen && currentPageNumber == pageNum + 1)) {
                onSelectPage(pageNum)
            }
        }
    }

    LaunchedEffect(controlsVisible) {
        onControlsVisibilityChanged(controlsVisible)
    }

    val currentPage = pages.getOrNull(if (isWideScreen && pages.size >= 2) pagerState.currentPage * 2 else pagerState.currentPage)
    val useArabicHeader = settings.arabicPageHeadings
    val pageSurahs = remember(currentPage) { currentPage?.ayahs?.map { it.surahNumber }?.distinct().orEmpty() }
    var selectedSurahOnPage by remember(currentPage?.pageNumber) {
        mutableIntStateOf(currentPage?.primarySurahNumber ?: 1)
    }
    LaunchedEffect(activeWordGlobalIndex, currentPage?.pageNumber) {
        if (activeWordGlobalIndex >= 0 && currentPage != null) {
            val activeAyah = currentPage.ayahs.firstOrNull { ay ->
                ay.words.any { it.globalIndex == activeWordGlobalIndex }
            }
            if (activeAyah != null) {
                selectedSurahOnPage = activeAyah.surahNumber
            }
        }
    }
    val currentSurahNum = if (selectedSurahOnPage in pageSurahs) selectedSurahOnPage else (currentPage?.primarySurahNumber ?: 1)
    val surahMap = remember(surahs) { surahs.associateBy { it.number } }
    val activeSurahObj = surahMap[currentSurahNum]
    val bookmarkedKeys = remember(bookmarks) { bookmarks.map { it.ayahKey }.toSet() }
    val notedKeys = remember(ayahNotes) { ayahNotes.map { it.ayahKey }.toSet() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(themeColors.background)
            .pointerInput(settings.doubleTapFullscreenEnabled, settings.hideControlsWhileReading) {
                detectTapGestures(
                    onDoubleTap = {
                        if (settings.doubleTapFullscreenEnabled) {
                            controlsVisible = !controlsVisible
                        }
                    },
                    onTap = {
                        if (settings.hideControlsWhileReading) {
                            controlsVisible = !controlsVisible
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                var totalDy = 0f
                var handled = false
                detectVerticalDragGestures(
                    onDragStart = {
                        totalDy = 0f
                        handled = false
                    },
                    onVerticalDrag = { _, dragAmount ->
                        totalDy += dragAmount
                        if (!handled && totalDy > 115f) {
                            handled = true
                            if (!controlsVisible) controlsVisible = true else showQuickJumpSheet = true
                        } else if (!handled && totalDy < -115f) {
                            handled = true
                            controlsVisible = true
                            showDisplaySheet = true
                        }
                    }
                )
            }
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 2,
                flingBehavior = PagerDefaults.flingBehavior(
                    state = pagerState,
                    snapAnimationSpec = spring(stiffness = 500f, dampingRatio = 0.90f)
                ),
                modifier = Modifier.fillMaxSize()
            ) { pageIdx ->
                val pageOffset = ((pagerState.currentPage - pageIdx) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
                val absOff = abs(pageOffset)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (absOff > 0.001f) {
                                when (settings.pageTransitionStyle) {
                                    PageTransitionStyle.BOOK_CURL -> {
                                        rotationY = pageOffset * 14f
                                        cameraDistance = 18f * density
                                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                                        alpha = (1f - absOff * 0.18f).coerceIn(0f, 1f)
                                    }
                                    PageTransitionStyle.DEPTH_FADE -> {
                                        alpha = (1f - absOff * 0.65f).coerceIn(0f, 1f)
                                        val sc = 1f - absOff * 0.08f
                                        scaleX = sc
                                        scaleY = sc
                                    }
                                    PageTransitionStyle.CARD_STACK -> {
                                        val sc = (1f - absOff * 0.09f).coerceAtLeast(0.88f)
                                        scaleX = sc
                                        scaleY = sc
                                        alpha = (1f - absOff * 0.35f).coerceIn(0f, 1f)
                                        rotationY = pageOffset * 8f
                                        cameraDistance = 14f * density
                                    }
                                    PageTransitionStyle.SNAPPY_SLIDE -> {
                                        // Pure snappy slide
                                    }
                                    PageTransitionStyle.INSTANT -> {
                                        alpha = if (absOff < 0.5f) 1f else 0f
                                    }
                                }
                            }
                        }
                ) {
                if (isWideScreen && pages.size >= 2) {
                    val rightPage = pages.getOrNull(pageIdx * 2)
                    val leftPage = pages.getOrNull(pageIdx * 2 + 1)
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (rightPage != null) {
                                MushafPageContent(
                                    qcfDownloadedPages = qcfFontPackState.downloadedPages,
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
                                    onWordTapped = { gIdx, pNum, sNum, aNum ->
                                        selectedSurahOnPage = sNum
                                        onWordTapped(gIdx, pNum, sNum, aNum)
                                    },
                                    onSurahBannerTapped = { sNum -> selectedSurahOnPage = sNum },
                                    onDoubleTapPage = { if (settings.doubleTapFullscreenEnabled) controlsVisible = !controlsVisible },
                                    isLandscape = isLandscape,
                                    isDualSpread = isWideScreen,
                                    onToggleDualSpread = { landscapeTwoPageSpread = it },
                                    pendingScrollToSurah = pendingScrollToSurah,
                                    onClearPendingScrollToSurah = onClearPendingScrollToSurah,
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
                                    qcfDownloadedPages = qcfFontPackState.downloadedPages,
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
                                    onWordTapped = { gIdx, pNum, sNum, aNum ->
                                        selectedSurahOnPage = sNum
                                        onWordTapped(gIdx, pNum, sNum, aNum)
                                    },
                                    onSurahBannerTapped = { sNum -> selectedSurahOnPage = sNum },
                                    onDoubleTapPage = { if (settings.doubleTapFullscreenEnabled) controlsVisible = !controlsVisible },
                                    isLandscape = isLandscape,
                                    isDualSpread = isWideScreen,
                                    onToggleDualSpread = { landscapeTwoPageSpread = it },
                                    pendingScrollToSurah = pendingScrollToSurah,
                                    onClearPendingScrollToSurah = onClearPendingScrollToSurah,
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
                                    qcfDownloadedPages = qcfFontPackState.downloadedPages,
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
                            onWordTapped = { gIdx, pNum, sNum, aNum ->
                                selectedSurahOnPage = sNum
                                onWordTapped(gIdx, pNum, sNum, aNum)
                            },
                            onSurahBannerTapped = { sNum -> selectedSurahOnPage = sNum },
                            onDoubleTapPage = { if (settings.doubleTapFullscreenEnabled) controlsVisible = !controlsVisible },
                            isLandscape = isLandscape,
                            isDualSpread = isWideScreen,
                            onToggleDualSpread = { landscapeTwoPageSpread = it },
                            pendingScrollToSurah = pendingScrollToSurah,
                            onClearPendingScrollToSurah = onClearPendingScrollToSurah,
                            onAyahLongPress = { ayah -> selectedAyahForTafsir = ayah },
                            onUpdateSettings = onUpdateSettings
                        )
                    }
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
                color = themeColors.surface.copy(alpha = 0.98f),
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
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (useArabicHeader) {
                                    activeSurahObj?.nameAr ?: (currentPage?.primarySurahNameAr ?: "")
                                } else {
                                    activeSurahObj?.nameEn ?: (currentPage?.primarySurahNameEn ?: "")
                                },
                                color = themeColors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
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
                        if (pageSurahs.size > 1) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(top = 3.dp)
                            ) {
                                pageSurahs.forEach { sNum ->
                                    val sObj = surahMap[sNum]
                                    val isSel = sNum == currentSurahNum
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSel) themeColors.accent else themeColors.surfaceElevated,
                                        modifier = Modifier.clickable { selectedSurahOnPage = sNum }
                                    ) {
                                        Text(
                                            text = if (useArabicHeader) (sObj?.nameAr ?: "$sNum") else (sObj?.nameEn ?: "$sNum"),
                                            color = if (isSel) Color.White else themeColors.textSecondary,
                                            fontSize = 10.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1,
                                            fontFamily = QuraniFonts.uiArabic(context),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        } else {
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
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isSurahLocked = settings.lockSurahNoJump || isAutoLockedSurah
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSurahLocked) themeColors.accent.copy(alpha = 0.92f) else themeColors.surfaceElevated,
                            modifier = Modifier.clickable { onToggleManualSurahLock() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_lock),
                                    contentDescription = strings.lockSurahBtnDesc,
                                    tint = if (isSurahLocked) Color.White else themeColors.textSecondary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (isSurahLocked) strings.surahLockedShort else strings.surahUnlockedShort,
                                    color = if (isSurahLocked) Color.White else themeColors.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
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

                if (settings.hifzHideMode && settings.showNextPageHintInHifz && currentPageNumber < pages.size) {
            val nextPageHint = remember(currentPageNumber, pages) {
                val np = pages.getOrNull(currentPageNumber) // 0-indexed next page
                np?.ayahs?.firstOrNull()?.words?.take(3)?.joinToString(" ") { it.originalText }.orEmpty()
            }
            if (nextPageHint.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = themeColors.surface.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 112.dp)
                        .border(1.dp, themeColors.border, RoundedCornerShape(14.dp))
                ) {
                    Text(
                        text = (if (settings.language == AppLanguage.AR) "الصفحة التالية: " else "Next page: ") + nextPageHint,
                        color = themeColors.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = QuraniFonts.uiArabic(context),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }
        if (settings.showSajdahMarks) {
            val pageSajdahAyah = remember(currentPageNumber, pages) {
                val curPage = pages.getOrNull((currentPageNumber - 1).coerceAtLeast(0))
                curPage?.ayahs?.firstOrNull { SajdahData.isSajdah(it.surahNumber, it.numberInSurah) }
            }
            if (pageSajdahAyah != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFD4AF37).copy(alpha = 0.20f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 56.dp, start = 14.dp)
                        .border(1.dp, Color(0xFFD4AF37).copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                ) {
                    Text(
                        text = if (settings.language == AppLanguage.AR) {
                            "۩ سجدة تلاوة • آية ${pageSajdahAyah.numberInSurah}"
                        } else {
                            "۩ Sajdah • Ayah ${pageSajdahAyah.numberInSurah}"
                        },
                        color = Color(0xFFB8860B),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = QuraniFonts.uiArabic(context),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
if (settings.showKhatmahTopProgressBar) {
            val pct = (currentPageNumber.coerceIn(1, 604) / 604f)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(themeColors.accent.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(pct)
                        .fillMaxHeight()
                        .background(themeColors.accent)
                )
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
                    val isArDialog = settings.language == AppLanguage.AR
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                        HorizontalDivider(color = themeColors.border)
                        Text(
                            text = strings.hifzMistakesReportTitle,
                            color = themeColors.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                        if (hifzRangeSession.mistakes.isEmpty()) {
                            Text(
                                text = strings.hifzNoMistakesMsg,
                                color = Color(0xFF2E9E6B),
                                fontSize = 12.sp,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        } else {
                            hifzRangeSession.mistakes.forEach { m ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = themeColors.surfaceElevated,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, Color(0xFFE05263).copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "${strings.surahLabel} ${m.surahNumber} • ${if (isArDialog) "آية" else "Ayah"} ${m.ayahNumber}",
                                            color = themeColors.accent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = QuraniFonts.uiArabic(context)
                                        )
                                        Text(
                                            text = "${strings.hifzExpectedLabel}: ${m.expectedWord}  |  ${strings.hifzSpokenLabel}: ${m.spokenWord}",
                                            color = themeColors.textPrimary,
                                            fontSize = 12.sp,
                                            fontFamily = QuraniFonts.uiArabic(context)
                                        )
                                        Text(
                                            text = "${strings.hifzReasonLabel}: ${if (isArDialog) m.reasonAr else m.reasonEn}",
                                            color = Color(0xFFE05263),
                                            fontSize = 11.sp,
                                            fontFamily = QuraniFonts.uiArabic(context)
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = {
                                val accVal = (((hifzRangeSession.totalWords - hifzRangeSession.mistakesCount).coerceAtLeast(0).toFloat() /
                                    hifzRangeSession.totalWords.coerceAtLeast(1).toFloat()) * 100f).roundToInt()
                                val repTitle = "${hifzRangeSession.surahNameAr} (${hifzRangeSession.startAyah}-${hifzRangeSession.endAyah})"
                                SessionReportCardHelper.shareSessionReport(
                                    context = context,
                                    title = repTitle,
                                    totalWords = hifzRangeSession.totalWords,
                                    mistakesCount = hifzRangeSession.mistakesCount,
                                    accuracyPercent = accVal
                                )
                            }
                        ) {
                            Text(
                                text = if (settings.language == AppLanguage.AR) "مشاركة التقرير" else "Share Report",
                                color = themeColors.accent,
                                fontWeight = FontWeight.Bold,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        }
                        Button(onClick = onRepeatHifzRange) {
                            Text(strings.repeatRangeBtn, fontFamily = QuraniFonts.uiArabic(context))
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissHifzRange) {
                        Text(strings.cancelBtn, color = themeColors.textPrimary, fontFamily = QuraniFonts.uiArabic(context))
                    }
                }
            )
        }

        // Floating Mini Audio Player Bar (Seekbar, +/-10s, Reciter Switcher)
        AnimatedVisibility(
            visible = playingSurah != null && controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (isLandscape) 64.dp else 156.dp, start = 16.dp, end = 16.dp)
        ) {
            val activeAudioSurah = playingSurah ?: 1
            val audioSurahObj = surahMap[activeAudioSurah]
            val availableReciters = remember(activeAudioSurah, audioDownloadedTick) {
                getAvailableRecitersForSurah(activeAudioSurah)
            }
            var showReciterMenu by remember { mutableStateOf(false) }
            val activeReciterObj = AVAILABLE_RECITERS.firstOrNull { it.id == playingReciterId }
            val durMs = audioDurationMs.coerceAtLeast(1L)
            val posMs = audioPositionMs.coerceIn(0L, durMs)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = themeColors.surface.copy(alpha = 0.96f),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, themeColors.accent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (useArabicHeader) (audioSurahObj?.nameAr ?: "") else (audioSurahObj?.nameEn ?: ""),
                                color = themeColors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = themeColors.surfaceElevated,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .clickable { showReciterMenu = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (useArabicHeader) (activeReciterObj?.nameAr ?: "") else (activeReciterObj?.nameEn ?: ""),
                                            color = themeColors.accent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = QuraniFonts.uiArabic(context)
                                        )
                                        if (availableReciters.size > 1) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_chevron_down),
                                                contentDescription = null,
                                                tint = themeColors.accent,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                                DropdownMenu(
                                    expanded = showReciterMenu,
                                    onDismissRequest = { showReciterMenu = false }
                                ) {
                                    (if (availableReciters.isNotEmpty()) availableReciters else AVAILABLE_RECITERS).forEach { rec ->
                                        val isCur = rec.id == playingReciterId
                                        val isAvail = availableReciters.any { it.id == rec.id }
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = (if (useArabicHeader) rec.nameAr else rec.nameEn) +
                                                        if (isAvail) "" else " (${strings.downloadSurah})",
                                                    fontWeight = if (isCur) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isCur) themeColors.accent else themeColors.textPrimary,
                                                    fontFamily = QuraniFonts.uiArabic(context)
                                                )
                                            },
                                            onClick = {
                                                showReciterMenu = false
                                                if (isAvail) {
                                                    onSwitchAudioReciter(rec.id)
                                                } else {
                                                    onUpdateSettings { it.copy(selectedReciterId = rec.id) }
                                                    onDownloadSurah(activeAudioSurah)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = themeColors.surfaceElevated,
                                modifier = Modifier.clickable { onSeekAudioBy(-10_000L) }
                            ) {
                                Text(
                                    text = "-10s",
                                    color = themeColors.textPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                            IconButton(onClick = onToggleAudioPauseResume, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    painter = painterResource(if (audioIsPaused) R.drawable.ic_practice else R.drawable.ic_stop),
                                    contentDescription = null,
                                    tint = themeColors.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = themeColors.surfaceElevated,
                                modifier = Modifier.clickable { onSeekAudioBy(10_000L) }
                            ) {
                                Text(
                                    text = "+10s",
                                    color = themeColors.textPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                            IconButton(onClick = onStopAudio, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_close),
                                    contentDescription = strings.stopAudio,
                                    tint = themeColors.textSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = formatAudioTimeMs(posMs),
                            color = themeColors.textSecondary,
                            fontSize = 10.sp
                        )
                        Slider(
                            value = posMs.toFloat(),
                            onValueChange = { onSeekAudioTo(it.toLong()) },
                            valueRange = 0f..durMs.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = themeColors.accent,
                                activeTrackColor = themeColors.accent
                            ),
                            modifier = Modifier.weight(1f).height(26.dp)
                        )
                        Text(
                            text = formatAudioTimeMs(durMs),
                            color = themeColors.textSecondary,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        // Floating Controls in Fullscreen mode (strictly bounded inside screen, smooth 2D drag even while listening)
        if (!controlsVisible && settings.floatingMicInFullscreen) {
            val fsDensity = androidx.compose.ui.platform.LocalDensity.current
            val screenWpx = with(fsDensity) { configuration.screenWidthDp.dp.toPx() }
            val screenHpx = with(fsDensity) { configuration.screenHeightDp.dp.toPx() }
            val marginPx = with(fsDensity) { 12.dp.toPx() }
            var ctrlW by remember { mutableFloatStateOf(with(fsDensity) { 64.dp.toPx() }) }
            var ctrlH by remember { mutableFloatStateOf(with(fsDensity) { 160.dp.toPx() }) }
            var isDraggingMic by remember { mutableStateOf(false) }
            val latestCtrlW by rememberUpdatedState(ctrlW)
            val latestCtrlH by rememberUpdatedState(ctrlH)
            var posX by remember(screenWpx) {
                mutableFloatStateOf((screenWpx - ctrlW - marginPx).coerceAtLeast(marginPx))
            }
            var posY by remember(screenHpx) {
                mutableFloatStateOf((screenHpx - ctrlH - marginPx * 3.5f).coerceAtLeast(marginPx))
            }
            val pulseTransition = rememberInfiniteTransition(label = "fsMicPulse")
            val pulseScale by pulseTransition.animateFloat(
                initialValue = 1f,
                targetValue = if (isListening) 1.08f else 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween<Float>(750),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "fsMicScale"
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .onSizeChanged { sz ->
                                ctrlW = sz.width.toFloat()
                                ctrlH = sz.height.toFloat()
                                posX = posX.coerceIn(marginPx, (screenWpx - ctrlW - marginPx).coerceAtLeast(marginPx))
                                posY = posY.coerceIn(marginPx, (screenHpx - ctrlH - marginPx).coerceAtLeast(marginPx))
                            }
                            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
                            .then(
                                if (settings.floatingMicDraggable) {
                                    Modifier.pointerInput(screenWpx, screenHpx, settings.floatingMicDraggable) {
                                        detectDragGestures(
                                            onDragStart = { isDraggingMic = true },
                                            onDragEnd = { isDraggingMic = false },
                                            onDragCancel = { isDraggingMic = false }
                                        ) { change, dragAmount ->
                                            change.consume()
                                            val maxX = (screenWpx - latestCtrlW - marginPx).coerceAtLeast(marginPx)
                                            val maxY = (screenHpx - latestCtrlH - marginPx).coerceAtLeast(marginPx)
                                            posX = (posX + dragAmount.x).coerceIn(marginPx, maxX)
                                            posY = (posY + dragAmount.y).coerceIn(marginPx, maxY)
                                        }
                                    }
                                } else Modifier
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Quick Night Focus (Spotlight) toggle in fullscreen
                        if (isListening) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .graphicsLayer { alpha = if (isDraggingMic) 0.95f else 0.34f }
                                    .clip(CircleShape)
                                    .background(
                                        if (settings.spotlightMode) Color(0xFF2B2410).copy(alpha = 0.90f)
                                        else themeColors.surfaceElevated.copy(alpha = 0.72f)
                                    )
                                    .border(
                                        1.dp,
                                        if (settings.spotlightMode) Color(0xFFFFD54F) else themeColors.border,
                                        CircleShape
                                    )
                                    .clickable { onUpdateSettings { it.copy(spotlightMode = !it.spotlightMode) } },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_moon),
                                    contentDescription = null,
                                    tint = if (settings.spotlightMode) Color(0xFFFFD54F) else themeColors.textPrimary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        // Top: Eye (Hifz hide/show toggle)
                        if (isListening) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .graphicsLayer { alpha = if (isDraggingMic) 0.95f else 0.34f }
                                    .background(
                                        if (settings.hifzHideMode) themeColors.accent.copy(alpha = 0.88f)
                                        else themeColors.surfaceElevated.copy(alpha = 0.72f)
                                    )
                                    .border(1.dp, themeColors.accent.copy(alpha = 0.65f), CircleShape)
                                    .clickable { onToggleHifzHideMode() },
                                contentAlignment = Alignment.Center
                            ) {
                                HifzEyeIcon(
                                    hidden = settings.hifzHideMode,
                                    tint = if (settings.hifzHideMode) Color.White else themeColors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Middle: Stop / Mic button (fixed layout box + GPU graphicsLayer pulse so drag never resets)
                        Box(
                            modifier = Modifier.size(54.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val micAlpha by animateFloatAsState(
                                targetValue = if (isListening && !isDraggingMic) 0.28f else 0.94f,
                                animationSpec = tween(260),
                                label = "fsMicAlpha"
                            )
                            val micScale by animateFloatAsState(
                                targetValue = if (isDraggingMic) 1.06f else if (isListening) 0.84f else 0.96f,
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
                                label = "fsMicScaleSmooth"
                            )
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .graphicsLayer {
                                        val s = if (isDraggingMic) micScale else micScale * pulseScale
                                        scaleX = s
                                        scaleY = s
                                        alpha = micAlpha
                                    }
                                    .clip(CircleShape)
                                    .background(
                                        if (isListening) Color(0xFFE05263).copy(alpha = 0.90f)
                                        else themeColors.surfaceElevated.copy(alpha = 0.86f)
                                    )
                                    .border(
                                        1.4.dp,
                                        if (isListening) Color.White.copy(alpha = 0.72f) else themeColors.accent.copy(alpha = 0.65f),
                                        CircleShape
                                    )
                                    .combinedClickable(
                                        onClick = {
                                            if (isVoiceSearchMode) onStopVoiceSearch() else onToggleRecite()
                                        },
                                        onLongClick = {
                                            if (isVoiceSearchMode) onStopVoiceSearch() else onStartVoiceSearch()
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(if (isListening) R.drawable.ic_stop else R.drawable.ic_mic),
                                    contentDescription = null,
                                    tint = if (isListening) Color.White else themeColors.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        // Bottom: Hint bulb (below Stop button)
                        if (settings.hifzHideMode) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(themeColors.surfaceElevated.copy(alpha = 0.72f))
                                        .border(1.dp, themeColors.accent.copy(alpha = 0.55f), CircleShape)
                                        .clickable { onHintNextWord() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    HintBulbIcon(
                                        tint = themeColors.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                if (!hintFirstLetter.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = themeColors.accent.copy(alpha = 0.90f)
                                    ) {
                                        Text(
                                            text = hintFirstLetter,
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = QuraniFonts.uiArabic(context),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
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
                    .padding(bottom = 96.dp, start = 16.dp, end = 16.dp)
            }
        ) {
            var previousLightTheme by remember {
                mutableStateOf(if (settings.pageTheme == PageTheme.NIGHT) PageTheme.SEPIA else settings.pageTheme)
            }
            AnimatedContent(
                targetState = isListening,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(220)) + scaleIn(
                        initialScale = 0.90f,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f)
                    )) togetherWith (fadeOut(animationSpec = tween(160)) + scaleOut(targetScale = 0.92f))
                },
                label = "micBarTransition"
            ) { listeningNow ->
            if (listeningNow) {
                val pulseTransition = rememberInfiniteTransition(label = "listenPulse")
                val pulseAlpha by pulseTransition.animateFloat(
                    initialValue = 0.72f,
                    targetValue = 1.0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween<Float>(700),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "listenAlpha"
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isVoiceSearchMode) {
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = themeColors.surfaceElevated.copy(alpha = 0.96f),
                            shadowElevation = 10.dp,
                            modifier = Modifier
                                .border(1.5.dp, themeColors.accent.copy(alpha = 0.75f), RoundedCornerShape(28.dp))
                                .clickable { onStopVoiceSearch() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(themeColors.accent.copy(alpha = pulseAlpha)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_mic),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = if (voiceSearchQuery.isNotBlank()) voiceSearchQuery else strings.voiceSearchHoldHint,
                                    color = themeColors.textPrimary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                        }
                    } else {
                        // Quick Night Focus (Spotlight) toggle during listening
                        Surface(
                            shape = CircleShape,
                            color = if (settings.spotlightMode) Color(0xFF2B2410) else themeColors.surface.copy(alpha = 0.94f),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(42.dp)
                                .border(
                                    1.dp,
                                    if (settings.spotlightMode) Color(0xFFFFD54F) else themeColors.border,
                                    CircleShape
                                )
                                .clickable { onUpdateSettings { it.copy(spotlightMode = !it.spotlightMode) } }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_moon),
                                    contentDescription = null,
                                    tint = if (settings.spotlightMode) Color(0xFFFFD54F) else themeColors.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        // Quick Hifz Eye toggle on the opposite side of Stop button during listening
                        Surface(
                            shape = CircleShape,
                            color = if (settings.hifzHideMode) themeColors.accent else themeColors.surface.copy(alpha = 0.94f),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(44.dp)
                                .border(
                                    1.dp,
                                    if (settings.hifzHideMode) themeColors.accent else themeColors.border,
                                    CircleShape
                                )
                                .clickable { onToggleHifzHideMode() }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                HifzEyeIcon(
                                    hidden = settings.hifzHideMode,
                                    tint = if (settings.hifzHideMode) Color.White else themeColors.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        // Minimalist pulsing Stop circle (no listening/transcript text)
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFE05263).copy(alpha = pulseAlpha),
                            shadowElevation = 10.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .border(2.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                .clickable { onToggleRecite() }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_stop),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    if (settings.hifzHideMode && !isVoiceSearchMode) {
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
                    shape = RoundedCornerShape(30.dp),
                    color = themeColors.surface.copy(alpha = 0.95f),
                    shadowElevation = 8.dp,
                    modifier = Modifier.border(1.dp, themeColors.border, RoundedCornerShape(30.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = { showSearchSheet = true },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_search),
                                contentDescription = null,
                                tint = themeColors.textPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = { showDisplaySheet = true },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_tune),
                                contentDescription = null,
                                tint = themeColors.textPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        // Quick Night Focus (Spotlight) Mode toggle
                        IconButton(
                            onClick = {
                                onUpdateSettings { it.copy(spotlightMode = !it.spotlightMode) }
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_moon),
                                contentDescription = null,
                                tint = if (settings.spotlightMode) Color(0xFFFFD54F) else themeColors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        // Quick Eye Toggle for Hifz Hide Mode
                        IconButton(
                            onClick = { onToggleHifzHideMode() },
                            modifier = Modifier.size(38.dp)
                        ) {
                            HifzEyeIcon(
                                hidden = settings.hifzHideMode,
                                tint = if (settings.hifzHideMode) themeColors.accent else themeColors.textPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        if (settings.hifzHideMode) {
                            TextButton(
                                onClick = onHintNextWord,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = strings.hintNextWord,
                                    color = themeColors.accent,
                                    fontSize = 12.sp,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                        }
                        val isEngineError = voiceState is VoiceEngineState.Error
                        val holdScope = rememberCoroutineScope()
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    if (isEngineError) Color(0xFFE05263).copy(alpha = 0.18f)
                                    else themeColors.accent.copy(alpha = 0.14f)
                                )
                                .pointerInput(isEngineError, voiceState) {
                                    awaitEachGesture {
                                        val down = awaitPointerEvent().changes.firstOrNull { it.pressed } ?: return@awaitEachGesture
                                        down.consume()
                                        var triggeredHold = false
                                        val holdJob = holdScope.launch {
                                            delay(380L)
                                            if (!isEngineError) {
                                                triggeredHold = true
                                                onStartVoiceSearch()
                                            }
                                        }
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            if (event.changes.none { it.pressed }) break
                                        }
                                        holdJob.cancel()
                                        if (triggeredHold) {
                                            onStopVoiceSearch()
                                        } else {
                                            if (isEngineError) showVoiceErrorDialog = true else onToggleRecite()
                                        }
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_mic),
                                contentDescription = null,
                                tint = if (isEngineError) Color(0xFFE05263) else themeColors.accent,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = when (voiceState) {
                                    is VoiceEngineState.UnpackingModel -> strings.loadingModel
                                    is VoiceEngineState.Error -> strings.voicePackErrorShort
                                    else -> strings.recite
                                },
                                color = if (isEngineError) Color(0xFFE05263) else themeColors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        }
                    }
                }
            }
            }
        }

        // Voice Search Candidates Dialog (Hold-to-Search results)
        if (voiceSearchResults.isNotEmpty()) {
            AlertDialog(
                onDismissRequest = onDismissVoiceSearch,
                containerColor = themeColors.surface,
                title = {
                    Text(
                        text = strings.voiceSearchResultsTitle,
                        color = themeColors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        voiceSearchResults.take(5).forEach { ayah ->
                            val sObj = surahMap[ayah.surahNumber]
                            val sName = if (settings.language == AppLanguage.AR) (sObj?.nameAr ?: "") else (sObj?.nameEn ?: "")
                            val ayahWord = if (settings.language == AppLanguage.AR) "آية" else "Ayah"
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = themeColors.surfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, themeColors.border, RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSelectPage(ayah.page)
                                        onDismissVoiceSearch()
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "$sName • $ayahWord ${ayah.numberInSurah} (${strings.pageLabel} ${ayah.page})",
                                        color = themeColors.accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = QuraniFonts.uiArabic(context)
                                    )
                                    Text(
                                        text = ayah.textUthmani,
                                        color = themeColors.textPrimary,
                                        fontSize = 15.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        fontFamily = QuraniFonts.mushaf(context, settings.fontStyle)
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = onDismissVoiceSearch) {
                        Text(strings.closeBtnSafe(), color = themeColors.accent, fontFamily = QuraniFonts.uiArabic(context))
                    }
                }
            )
        }

        // Tafsir Al-Muyassar + Bookmark + Note + Share Card Dialog on long-press
        selectedAyahForTafsir?.let { ayah ->
            val surah = surahs.firstOrNull { it.number == ayah.surahNumber }
            val ayahKey = "${ayah.surahNumber}:${ayah.numberInSurah}"
            val isBookmarked = bookmarks.any { it.ayahKey == ayahKey }
            val existingNote = ayahNotes.firstOrNull { it.ayahKey == ayahKey }?.noteText ?: ""
            var noteDraft by remember(ayahKey, existingNote) { mutableStateOf(existingNote) }
            var ayahDialogTab by remember(ayahKey) { mutableIntStateOf(0) }
            var playingWbwIdx by remember(ayahKey) { mutableIntStateOf(-1) }
            var loadingWbwIdx by remember(ayahKey) { mutableIntStateOf(-1) }
            val wbwScope = rememberCoroutineScope()
            var wbwPlayer by remember(ayahKey) { mutableStateOf<android.media.MediaPlayer?>(null) }
            DisposableEffect(ayahKey) {
                onDispose {
                    runCatching { wbwPlayer?.stop(); wbwPlayer?.release() }
                    wbwPlayer = null
                }
            }
            val sharedTafsirRange = remember(ayahKey, surah) {
                val t = ayah.tafsirAr.trim()
                if (t.isBlank() || surah == null) null
                else {
                    val sorted = surah.ayahs.sortedBy { it.numberInSurah }
                    val idx = sorted.indexOfFirst { it.numberInSurah == ayah.numberInSurah }
                    if (idx < 0) null
                    else {
                        var lo = idx
                        var hi = idx
                        while (lo > 0 && sorted[lo - 1].tafsirAr.trim() == t) lo--
                        while (hi < sorted.lastIndex && sorted[hi + 1].tafsirAr.trim() == t) hi++
                        if (lo < hi) sorted[lo].numberInSurah to sorted[hi].numberInSurah else null
                    }
                }
            }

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
                    val isArDlg = settings.language == AppLanguage.AR
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(themeColors.surfaceElevated)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                0 to (if (isArDlg) "الآية والتفسير" else "Ayah & Tafsir"),
                                1 to (if (isArDlg) "بطاقة ومشاركة" else "Card & Share")
                            ).forEach { (tabIdx, tabLabel) ->
                                val selectedTab = ayahDialogTab == tabIdx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (selectedTab) themeColors.accent else Color.Transparent)
                                        .clickable { ayahDialogTab = tabIdx }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tabLabel,
                                        color = if (selectedTab) Color.White else themeColors.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = if (selectedTab) FontWeight.Bold else FontWeight.Medium,
                                        fontFamily = QuraniFonts.uiArabic(context),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (ayahDialogTab == 0) {
                        val previewStripZero = settings.fontStyle == MushafFontStyle.UTHMANIC_HAFS ||
                            settings.fontStyle == MushafFontStyle.KFGQPC_HAFS_V30 ||
                            settings.fontStyle == MushafFontStyle.MADANI_15_QPC
                        if (settings.showSajdahMarks && SajdahData.isSajdah(ayah.surahNumber, ayah.numberInSurah)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF0E8A5F).copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = if (settings.language == AppLanguage.AR) "۩ موضع سجدة تلاوة" else "۩ Sajdah Tilawah",
                                    color = Color(0xFF4ADE80),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = QuraniFonts.uiArabic(context),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        val previewCleanText = remember(ayah.textUthmani, settings.uthmaniMarksFix, previewStripZero) {
                            UthmaniTextSanitizer.sanitizeAyahText(
                                ayahText = ayah.textUthmani,
                                fixMarks = settings.uthmaniMarksFix,
                                stripRoundedZero = previewStripZero
                            )
                        }
                        Text(
                            text = previewCleanText,
                            color = themeColors.textPrimary,
                            fontSize = 21.sp,
                            lineHeight = 36.sp,
                            style = androidx.compose.ui.text.TextStyle(
                                fontFamily = QuraniFonts.mushaf(context, settings.fontStyle),
                                fontFeatureSettings = if (settings.tashkeelFeatureFix) "kern, liga, mark, mkmk" else null
                            )
                        )
                        if (ayah.words.isNotEmpty()) {
                            var cachingWbwSurah by remember(ayahKey) { mutableStateOf(false) }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isArDlg) "اضغط على أي كلمة لسماع نطقها" else "Tap a word to hear pronunciation",
                                    color = themeColors.textSecondary,
                                    fontSize = 10.5.sp,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                                Text(
                                    text = if (cachingWbwSurah) (if (isArDlg) "جاري التحميل..." else "Caching...") else (if (isArDlg) "حفظ نطق الآية" else "Cache Ayah"),
                                    color = themeColors.accent,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = QuraniFonts.uiArabic(context),
                                    modifier = Modifier.clickable {
                                        if (cachingWbwSurah) return@clickable
                                        cachingWbwSurah = true
                                        wbwScope.launch {
                                            val saved = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                var okCount = 0
                                                val dir = java.io.File(context.cacheDir, "wbw")
                                                if (!dir.exists()) dir.mkdirs()
                                                ayah.words.forEachIndexed { idx, _ ->
                                                    runCatching {
                                                        val fn = String.format(java.util.Locale.US, "%03d_%03d_%03d.mp3", ayah.surahNumber, ayah.numberInSurah, idx + 1)
                                                        val f = java.io.File(dir, fn)
                                                        if (f.exists() && f.length() >= 500L) {
                                                            okCount++
                                                        } else {
                                                            val conn = java.net.URL("https://verses.quran.com/wbw/$fn").openConnection() as java.net.HttpURLConnection
                                                            conn.connectTimeout = 8000
                                                            conn.readTimeout = 8000
                                                            if (conn.responseCode == 200) {
                                                                conn.inputStream.use { inp -> f.outputStream().use { out -> inp.copyTo(out) } }
                                                                if (f.length() >= 500L) okCount++
                                                            }
                                                            conn.disconnect()
                                                        }
                                                    }
                                                }
                                                okCount
                                            }
                                            cachingWbwSurah = false
                                            android.widget.Toast.makeText(
                                                context,
                                                if (isArDlg) "تم حفظ $saved/${ayah.words.size} كلمة أوفلاين" else "Cached $saved/${ayah.words.size} words offline",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ayah.words.forEachIndexed { wIdx, wTok ->
                                    val isPlayingW = playingWbwIdx == wIdx
                                    val isLoadingW = loadingWbwIdx == wIdx
                                    val wbwCachedName = remember(ayah.surahNumber, ayah.numberInSurah, wIdx) {
                                        String.format(java.util.Locale.US, "%03d_%03d_%03d.mp3", ayah.surahNumber, ayah.numberInSurah, wIdx + 1)
                                    }
                                    val isWbwCached = remember(wbwCachedName, isPlayingW) {
                                        val cf = java.io.File(java.io.File(context.cacheDir, "wbw"), wbwCachedName)
                                        cf.exists() && cf.length() >= 500L
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = when {
                                            isPlayingW -> themeColors.accent
                                            isWbwCached -> Color(0xFF0E8A5F).copy(alpha = 0.14f)
                                            else -> themeColors.surfaceElevated
                                        },
                                        modifier = Modifier
                                            .border(
                                                1.dp,
                                                when {
                                                    isPlayingW -> themeColors.accent
                                                    isWbwCached -> Color(0xFF0E8A5F).copy(alpha = 0.55f)
                                                    else -> themeColors.border
                                                },
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                if (isLoadingW) return@clickable
                                                if (isPlayingW) {
                                                    runCatching { wbwPlayer?.stop(); wbwPlayer?.release() }
                                                    wbwPlayer = null
                                                    playingWbwIdx = -1
                                                    return@clickable
                                                }
                                                loadingWbwIdx = wIdx
                                                wbwScope.launch {
                                                    val audioFile = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                        runCatching {
                                                            val dir = java.io.File(context.cacheDir, "wbw")
                                                            if (!dir.exists()) dir.mkdirs()
                                                            val fname = String.format(java.util.Locale.US, "%03d_%03d_%03d.mp3", ayah.surahNumber, ayah.numberInSurah, wIdx + 1)
                                                            val f = java.io.File(dir, fname)
                                                            if (!f.exists() || f.length() < 500L) {
                                                                val url = java.net.URL("https://verses.quran.com/wbw/$fname")
                                                                val conn = url.openConnection() as java.net.HttpURLConnection
                                                                conn.connectTimeout = 8000
                                                                conn.readTimeout = 8000
                                                                if (conn.responseCode == 200) {
                                                                    conn.inputStream.use { input ->
                                                                        f.outputStream().use { out -> input.copyTo(out) }
                                                                    }
                                                                }
                                                                conn.disconnect()
                                                            }
                                                            if (f.exists() && f.length() >= 500L) f else null
                                                        }.getOrNull()
                                                    }
                                                    loadingWbwIdx = -1
                                                    if (audioFile != null) {
                                                        runCatching { wbwPlayer?.stop(); wbwPlayer?.release() }
                                                        runCatching {
                                                            val mp = android.media.MediaPlayer()
                                                            mp.setDataSource(audioFile.absolutePath)
                                                            mp.setOnCompletionListener {
                                                                playingWbwIdx = -1
                                                                runCatching { it.release() }
                                                                if (wbwPlayer === it) wbwPlayer = null
                                                            }
                                                            mp.prepare()
                                                            mp.start()
                                                            wbwPlayer = mp
                                                            playingWbwIdx = wIdx
                                                        }.onFailure {
                                                            playingWbwIdx = -1
                                                            android.widget.Toast.makeText(
                                                                context,
                                                                if (isArDlg) "تعذر تشغيل نطق الكلمة" else "Could not play word audio",
                                                                android.widget.Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                    } else {
                                                        android.widget.Toast.makeText(
                                                            context,
                                                            if (isArDlg) "تأكد من الاتصال بالإنترنت لتحميل نطق الكلمة" else "Connect to internet to load word audio",
                                                            android.widget.Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                }
                                            }
                                    ) {
                                        Text(
                                            text = if (isLoadingW) "..." else wTok.originalText,
                                            color = if (isPlayingW) Color.White else themeColors.textPrimary,
                                            fontSize = 14.sp,
                                            fontFamily = QuraniFonts.mushaf(context, settings.fontStyle),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (sharedTafsirRange != null) {
                            val rLo = ArabicNormalizer.toArabicIndicDigits(sharedTafsirRange.first)
                            val rHi = ArabicNormalizer.toArabicIndicDigits(sharedTafsirRange.second)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFD4AF37).copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = if (isArDlg) "تفسير مشترك مع الآيات المجاورة ($rLo–$rHi)" else "Shared tafsir with nearby ayahs (${sharedTafsirRange.first}-${sharedTafsirRange.second})",
                                    color = if (themeColors.isDark) Color(0xFFFDE68A) else Color(0xFF92400E),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = QuraniFonts.uiArabic(context),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = ayah.tafsirAr.ifBlank { ayah.translationEn.ifBlank { "التفسير الميسر متاح بعد التحديث التلقائي." } },
                            color = themeColors.textSecondary,
                            fontSize = 14.sp,
                            lineHeight = 23.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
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
                                onClick = { ayahDialogTab = 1 },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (isArDlg) "بطاقة ومشاركة ◄" else "Card & Share ►",
                                    color = themeColors.accent,
                                    fontSize = 12.sp,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                        }
                        HorizontalDivider(color = themeColors.border)
                        val isAr = settings.language == AppLanguage.AR
                        val clipboard = LocalClipboardManager.current
                        val surahNameLabel = surah?.nameAr ?: ""
                        val ayahNumAr = ArabicNormalizer.toArabicIndicDigits(ayah.numberInSurah)
                        val plainAyahText = remember(ayah.textUthmani) {
                            ayah.textUthmani.replace(Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]"), "").replace("ٱ", "ا").trim()
                        }
                        val copyOptions = listOf(
                            Triple(
                                if (isAr) "عثماني + مرجع" else "Uthmani + Ref",
                                "﴿${ayah.textUthmani}﴾ [$surahNameLabel: $ayahNumAr]",
                                "تم نسخ الآية بالرسم العثماني مع المرجع"
                            ),
                            Triple(
                                if (isAr) "عادي بدون تشكيل" else "Plain (No Tashkeel)",
                                "$plainAyahText ($surahNameLabel: $ayahNumAr)",
                                "تم نسخ الآية بدون تشكيل"
                            ),
                            Triple(
                                if (isAr) "نص الآية فقط" else "Ayah Text Only",
                                ayah.textUthmani,
                                "تم نسخ نص الآية فقط"
                            ),
                            Triple(
                                if (isAr) "منشور مع التفسير" else "Post + Tafsir",
                                buildString {
                                    appendLine("﴿${ayah.textUthmani}﴾")
                                    appendLine("[$surahNameLabel: $ayahNumAr]")
                                    if (ayah.tafsirAr.isNotBlank()) {
                                        appendLine()
                                        appendLine("التفسير الميسر: ${ayah.tafsirAr}")
                                    }
                                    append("— تطبيق قرآني")
                                },
                                "تم نسخ الآية بصيغة منشور جاهز"
                            )
                        )
                        Text(
                            text = if (isAr) "نسخ الآية احترافياً" else "Copy Ayah",
                            color = themeColors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            copyOptions.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    pair.forEach { (label, content, toastMsg) ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = themeColors.surfaceElevated,
                                            modifier = Modifier
                                                .weight(1f)
                                                .border(1.dp, themeColors.border, RoundedCornerShape(10.dp))
                                                .clickable {
                                                    clipboard.setText(AnnotatedString(content))
                                                    android.widget.Toast.makeText(
                                                        context,
                                                        toastMsg,
                                                        android.widget.Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                                            ) {
                                                Text(
                                                    text = label,
                                                    color = themeColors.accent,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFamily = QuraniFonts.uiArabic(context),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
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
                        } else {
                        run {
                            val maxAyahInSurah = surah?.ayahs?.size ?: ayah.numberInSurah
                            val isArCard = settings.language == AppLanguage.AR
                            var rangeFromUi by remember(ayahKey) { mutableIntStateOf(ayah.numberInSurah) }
                            var rangeToUi by remember(ayahKey) { mutableIntStateOf(ayah.numberInSurah) }
                            var selectedCardTheme by remember(ayahKey) {
                                mutableStateOf(if (themeColors.isDark) AyahCardTheme.DARK else AyahCardTheme.SEPIA)
                            }
                            var customCardFooter by remember(ayahKey) { mutableStateOf("") }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(themeColors.surfaceElevated)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = if (isArCard) "من:" else "From:",
                                        fontSize = 11.5.sp,
                                        color = themeColors.textSecondary,
                                        fontFamily = QuraniFonts.uiArabic(context)
                                    )
                                    Text(
                                        text = "−",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = themeColors.accent,
                                        modifier = Modifier.clickable {
                                            if (rangeFromUi > 1) rangeFromUi--
                                        }.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                    Text(
                                        text = ArabicNormalizer.toArabicIndicDigits(rangeFromUi),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = themeColors.textPrimary
                                    )
                                    Text(
                                        text = "+",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = themeColors.accent,
                                        modifier = Modifier.clickable {
                                            if (rangeFromUi < rangeToUi) rangeFromUi++
                                        }.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = if (isArCard) "إلى:" else "To:",
                                        fontSize = 11.5.sp,
                                        color = themeColors.textSecondary,
                                        fontFamily = QuraniFonts.uiArabic(context)
                                    )
                                    Text(
                                        text = "−",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = themeColors.accent,
                                        modifier = Modifier.clickable {
                                            if (rangeToUi > rangeFromUi) rangeToUi--
                                        }.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                    Text(
                                        text = ArabicNormalizer.toArabicIndicDigits(rangeToUi),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = themeColors.textPrimary
                                    )
                                    Text(
                                        text = "+",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = themeColors.accent,
                                        modifier = Modifier.clickable {
                                            if (rangeToUi < maxAyahInSurah) rangeToUi++
                                        }.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            // Customization toggles for the exported card
                            var cardShowTranslation by remember { mutableStateOf(false) }
                            var cardShowTafsir by remember { mutableStateOf(false) }
                            var cardShowBorder by remember { mutableStateOf(true) }
                            var cardShowHeader by remember { mutableStateOf(true) }
                            var cardShowPreview by remember { mutableStateOf(true) }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    Triple(cardShowHeader, if (isArCard) "المرجع" else "Header") { cardShowHeader = !cardShowHeader },
                                    Triple(cardShowBorder, if (isArCard) "الإطار" else "Border") { cardShowBorder = !cardShowBorder },
                                    Triple(cardShowTranslation, if (isArCard) "الترجمة" else "EN") { cardShowTranslation = !cardShowTranslation },
                                    Triple(cardShowTafsir, if (isArCard) "التفسير" else "Tafsir") { cardShowTafsir = !cardShowTafsir },
                                    Triple(cardShowPreview, if (isArCard) "معاينة" else "Preview") { cardShowPreview = !cardShowPreview }
                                ).forEach { (active, label, onToggle) ->
                                    Text(
                                        text = (if (active) "✓ " else "") + label,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                        color = if (active) Color.White else themeColors.textSecondary,
                                        fontFamily = QuraniFonts.uiArabic(context),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (active) themeColors.accent else themeColors.surfaceElevated)
                                            .clickable { onToggle() }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (cardShowPreview) {
                                val (pvBg, pvTxt, pvAcc, pvSub) = when (selectedCardTheme) {
                                    AyahCardTheme.DARK -> listOf(Color(0xFF162126), Color(0xFFF8FAFC), Color(0xFFD4AF37), Color(0xFFA0AAB4))
                                    AyahCardTheme.EMERALD -> listOf(Color(0xFF0D3B2C), Color(0xFFF8FAFC), Color(0xFFE0B85A), Color(0xFFB5DDD0))
                                    AyahCardTheme.LIGHT -> listOf(Color(0xFFFFFFFF), Color(0xFF141518), Color(0xFF0E8A5F), Color(0xFF5B636E))
                                    AyahCardTheme.SEPIA -> listOf(Color(0xFFFAF6EC), Color(0xFF141518), Color(0xFF9B7B3A), Color(0xFF6B707B))
                                }
                                val previewFrom = rangeFromUi.coerceIn(1, maxAyahInSurah)
                                val previewTo = rangeToUi.coerceIn(previewFrom, maxAyahInSurah)
                                val previewAyahs = surah?.ayahs
                                    ?.filter { it.numberInSurah in previewFrom..previewTo }
                                    ?.sortedBy { it.numberInSurah }
                                    .orEmpty()
                                    .ifEmpty { listOf(ayah) }
                                val previewText = remember(previewAyahs, settings.fontStyle) {
                                    val stripZ = settings.fontStyle == MushafFontStyle.UTHMANIC_HAFS ||
                                        settings.fontStyle == MushafFontStyle.KFGQPC_HAFS_V30 ||
                                        settings.fontStyle == MushafFontStyle.MADANI_15_QPC
                                    if (previewAyahs.size == 1) {
                                        UthmaniTextSanitizer.sanitizeAyahText(previewAyahs.first().textUthmani.trim(), fixMarks = true, stripRoundedZero = stripZ)
                                    } else {
                                        previewAyahs.joinToString(" ") { a ->
                                            val n = ArabicNormalizer.toArabicIndicDigits(a.numberInSurah)
                                            UthmaniTextSanitizer.sanitizeAyahText(a.textUthmani.trim(), fixMarks = true, stripRoundedZero = stripZ) + " ($n)"
                                        }
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(pvBg)
                                        .then(
                                            if (cardShowBorder) Modifier.border(1.5.dp, pvAcc, RoundedCornerShape(14.dp))
                                            else Modifier
                                        )
                                        .padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (cardShowHeader) {
                                        val pFirst = ArabicNormalizer.toArabicIndicDigits(previewAyahs.first().numberInSurah)
                                        val pLast = ArabicNormalizer.toArabicIndicDigits(previewAyahs.last().numberInSurah)
                                        val hdr = if (previewAyahs.size == 1) "${surah?.nameAr ?: ""} • آية $pFirst" else "${surah?.nameAr ?: ""} • الآيات $pFirst-$pLast"
                                        Text(
                                            text = hdr,
                                            color = pvAcc,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = QuraniFonts.mushaf(context, settings.fontStyle)
                                        )
                                    }
                                    Text(
                                        text = previewText,
                                        color = pvTxt,
                                        fontSize = 16.sp,
                                        lineHeight = 28.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 5,
                                        overflow = TextOverflow.Ellipsis,
                                        fontFamily = QuraniFonts.mushaf(context, settings.fontStyle)
                                    )
                                    if (cardShowTranslation && previewAyahs.size == 1 && ayah.translationEn.isNotBlank()) {
                                        Text(
                                            text = ayah.translationEn,
                                            color = pvSub,
                                            fontSize = 10.sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (cardShowTafsir && ayah.tafsirAr.isNotBlank()) {
                                        Text(
                                            text = ayah.tafsirAr,
                                            color = pvSub,
                                            fontSize = 10.sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            fontFamily = QuraniFonts.uiArabic(context)
                                        )
                                    }
                                    Text(
                                        text = customCardFooter.trim().ifBlank { "تطبيق قرآني — Qurani" },
                                        color = pvSub,
                                        fontSize = 9.5.sp,
                                        fontFamily = QuraniFonts.uiArabic(context)
                                    )
                                }
                            }

                            // Dedicated full-width 2-button export row (no squishing!)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(themeColors.accent)
                                        .clickable {
                                            val fromIdx = rangeFromUi.coerceIn(1, maxAyahInSurah)
                                            val toIdx = rangeToUi.coerceIn(fromIdx, maxAyahInSurah)
                                            val rangeList = surah?.ayahs
                                                ?.filter { it.numberInSurah in fromIdx..toIdx }
                                                ?.sortedBy { it.numberInSurah }
                                                .orEmpty()
                                            AyahShareHelper.shareAyahRangeCard(
                                                context = context,
                                                ayahs = if (rangeList.isNotEmpty()) rangeList else listOf(ayah),
                                                surahNameAr = surah?.nameAr ?: "",
                                                fontStyle = settings.fontStyle,
                                                isDark = themeColors.isDark,
                                                cardTheme = selectedCardTheme,
                                                customFooter = customCardFooter,
                                                showTranslation = cardShowTranslation,
                                                showTafsir = cardShowTafsir,
                                                tafsirText = ayah.tafsirAr,
                                                showBorder = cardShowBorder,
                                                showHeader = cardShowHeader,
                                                showFooter = true
                                            )
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isArCard) "استخراج صورة" else "Export Image",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        fontFamily = QuraniFonts.uiArabic(context)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(themeColors.surfaceElevated)
                                        .border(1.dp, Color(0xFFD4AF37).copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                        .clickable {
                                            val fromIdx = rangeFromUi.coerceIn(1, maxAyahInSurah)
                                            val toIdx = rangeToUi.coerceIn(fromIdx, maxAyahInSurah)
                                            val rangeList = surah?.ayahs
                                                ?.filter { it.numberInSurah in fromIdx..toIdx }
                                                ?.sortedBy { it.numberInSurah }
                                                .orEmpty()
                                            AyahVideoExportHelper.exportAyahRangeVideo(
                                                context = context,
                                                surahNameAr = surah?.nameAr ?: "",
                                                ayahs = if (rangeList.isNotEmpty()) rangeList else listOf(ayah),
                                                fontStyle = settings.fontStyle,
                                                cardTheme = selectedCardTheme,
                                                customFooter = customCardFooter,
                                                showTranslation = cardShowTranslation,
                                                showTafsir = cardShowTafsir,
                                                tafsirText = ayah.tafsirAr,
                                                showBorder = cardShowBorder,
                                                showHeader = cardShowHeader,
                                                showFooter = true
                                            )
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isArCard) "فيديو MP4" else "Export MP4",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFB8860B),
                                        fontFamily = QuraniFonts.uiArabic(context)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    AyahCardTheme.SEPIA to (if (isArCard) "ورق عتيق" else "Sepia"),
                                    AyahCardTheme.DARK to (if (isArCard) "داكن" else "Dark"),
                                    AyahCardTheme.EMERALD to (if (isArCard) "زمردي" else "Emerald"),
                                    AyahCardTheme.LIGHT to (if (isArCard) "أبيض" else "Light")
                                ).forEach { (th, lbl) ->
                                    val isSel = selectedCardTheme == th
                                    Text(
                                        text = lbl,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) Color.White else themeColors.textPrimary,
                                        fontFamily = QuraniFonts.uiArabic(context),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSel) themeColors.accent else themeColors.surfaceElevated)
                                            .clickable { selectedCardTheme = th }
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = customCardFooter,
                                onValueChange = { if (it.length <= 60) customCardFooter = it },
                                singleLine = true,
                                placeholder = {
                                    Text(
                                        text = if (isArCard) "سطر سفلي اختياري (دعاء أو اسمك)" else "Optional footer text",
                                        fontSize = 11.5.sp,
                                        fontFamily = QuraniFonts.uiArabic(context)
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        }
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

        if (showVoiceErrorDialog) {
            val clipboard = LocalClipboardManager.current
            val errMsg = voiceEngineErrorDetail
                ?: (voiceState as? VoiceEngineState.Error)?.message
                ?: voiceEngineDiagnostics
            AlertDialog(
                onDismissRequest = { showVoiceErrorDialog = false },
                containerColor = themeColors.surface,
                title = {
                    Text(
                        text = strings.voiceDiagnosticsTitle,
                        color = Color(0xFFE05263),
                        fontWeight = FontWeight.Bold,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFE05263).copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = errMsg,
                                color = themeColors.textPrimary,
                                fontSize = 12.sp,
                                fontFamily = QuraniFonts.uiArabic(context),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        if (voiceEngineDiagnostics.isNotBlank()) {
                            Text(
                                text = voiceEngineDiagnostics,
                                color = themeColors.textSecondary,
                                fontSize = 11.sp,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        }
                    }
                },
                confirmButton = {
                    if (settings.activeVoicePackId != "builtin") {
                        Button(onClick = {
                            onActivateVoicePack("builtin")
                            showVoiceErrorDialog = false
                        }) {
                            Text(strings.fallbackBuiltinBtn, fontFamily = QuraniFonts.uiArabic(context))
                        }
                    } else {
                        TextButton(onClick = { showVoiceErrorDialog = false }) {
                            Text(strings.closeBtnSafe(), color = themeColors.accent, fontFamily = QuraniFonts.uiArabic(context))
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        clipboard.setText(AnnotatedString("$errMsg\n$voiceEngineDiagnostics"))
                    }) {
                        Text(strings.copyErrorBtn, color = themeColors.accent, fontFamily = QuraniFonts.uiArabic(context))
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
                    qcfFontPackState = qcfFontPackState,
                    onDownloadQcfFontPack = onDownloadQcfFontPack,
                    onPauseQcfFontPackDownload = onPauseQcfFontPackDownload,
                    onDeleteQcfFontPack = onDeleteQcfFontPack,
                    themeColors = themeColors,
                    strings = strings,
                    voicePackStates = voicePackStates,
                    voicePackDownloadError = voicePackDownloadError,
                    voiceState = voiceState,
                    voiceEngineDiagnostics = voiceEngineDiagnostics,
                    voiceEngineErrorDetail = voiceEngineErrorDetail,
                    totalVoicePacksMb = totalVoicePacksMb,
                    onDownloadOrResumeVoicePack = onDownloadOrResumeVoicePack,
                    onPauseVoicePackDownload = onPauseVoicePackDownload,
                    onCancelVoicePackDownload = onCancelVoicePackDownload,
                    onDeleteVoicePack = onDeleteVoicePack,
                    onActivateVoicePack = onActivateVoicePack,
                    onClearVoicePackError = onClearVoicePackError,
                    onTestVoicePack = onTestVoicePack,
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
    qcfDownloadedPages: Int = 0,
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
    pendingScrollToSurah: Int? = null,
    onClearPendingScrollToSurah: () -> Unit = {},
    onWordTapped: (Int, Int, Int, Int) -> Unit,
    onSurahBannerTapped: (Int) -> Unit = {},
    onDoubleTapPage: () -> Unit = {},
    onAyahLongPress: (Ayah) -> Unit,
    onUpdateSettings: ((RecitationSettings) -> RecitationSettings) -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val uthmanicFont = remember(settings.fontStyle, page.pageNumber, qcfDownloadedPages) { QuraniFonts.mushaf(context, settings.fontStyle, page.pageNumber) }
    val uiFont = remember { QuraniFonts.uiArabic(context) }

    val pageWordOrder = remember(page) {
        page.ayahs.flatMap { it.words }.map { it.globalIndex }
    }
    val pageWordToAyahKey = remember(page) {
        buildMap<Int, Pair<Int, Int>> {
            for (ayah in page.ayahs) {
                val key = ayah.surahNumber to ayah.numberInSurah
                for (w in ayah.words) {
                    put(w.globalIndex, key)
                }
            }
        }
    }
    val activeAyahKey = remember(activeWordGlobalIndex, revealedHifzIndices, settings.hifzHideMode, pageWordOrder, pageWordToAyahKey) {
        val spotlightWordIndex = when {
            activeWordGlobalIndex < 0 ->
                if (settings.hifzHideMode && revealedHifzIndices.isNotEmpty())
                    pageWordOrder.firstOrNull { it !in revealedHifzIndices } ?: -1
                else -1
            settings.hifzHideMode ->
                pageWordOrder.firstOrNull { it > activeWordGlobalIndex && it !in revealedHifzIndices }
                    ?: pageWordOrder.firstOrNull { it !in revealedHifzIndices }
                    ?: activeWordGlobalIndex
            else ->
                pageWordOrder.firstOrNull { it > activeWordGlobalIndex } ?: activeWordGlobalIndex
        }
        if (spotlightWordIndex < 0) null else pageWordToAyahKey[spotlightWordIndex]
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
    val surahHeaderOffsets = remember(page.pageNumber) { mutableStateMapOf<Int, Float>() }

    LaunchedEffect(pendingScrollToSurah, surahHeaderOffsets[pendingScrollToSurah]) {
        val targetSurah = pendingScrollToSurah ?: return@LaunchedEffect
        val hasSurahStart = page.ayahs.any { it.surahNumber == targetSurah && it.numberInSurah == 1 }
        if (!hasSurahStart) return@LaunchedEffect
        val targetY = surahHeaderOffsets[targetSurah] ?: return@LaunchedEffect
        delay(60L)
        if (scrollState.maxValue > 0) {
            scrollState.animateScrollTo(
                value = (targetY - 10f).toInt().coerceIn(0, scrollState.maxValue),
                animationSpec = tween(durationMillis = 360)
            )
        }
        onClearPendingScrollToSurah()
    }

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

    var liveZoomScale by remember { mutableFloatStateOf(1f) }
    var latestFitMinSize by remember { mutableFloatStateOf(19.5f) }
    val latestArabicSizeSp by rememberUpdatedState(settings.arabicSizeSp)
    val latestFit15Lines by rememberUpdatedState(settings.fitMushaf15Lines)
    val latestIsLandscape by rememberUpdatedState(isLandscape)
    val latestIsDualSpread by rememberUpdatedState(isDualSpread)
    val maxArabicZoomSp = if (isLandscape) 68f else 72f

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(settings.pinchToZoomEnabled) {
                if (!settings.pinchToZoomEnabled) return@pointerInput
                awaitEachGesture {
                    while (true) {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2) {
                            val zoom = event.calculateZoom()
                            if (latestIsLandscape && zoom < 0.86f && !latestIsDualSpread && liveZoomScale <= 1.02f) {
                                onToggleDualSpread(true)
                                event.changes.forEach { it.consume() }
                            } else if (latestIsLandscape && zoom > 1.14f && latestIsDualSpread) {
                                onToggleDualSpread(false)
                                event.changes.forEach { it.consume() }
                            } else if (zoom != 1f) {
                                val fitMinSize = latestFitMinSize
                                val baseSize = if (latestFit15Lines) fitMinSize else latestArabicSizeSp
                                val maxSp = if (latestIsLandscape) 68f else 72f
                                val minLiveScale = (fitMinSize / baseSize).coerceIn(0.65f, 1.0f)
                                val maxLiveScale = (maxSp / baseSize).coerceIn(1.0f, 3.20f)
                                liveZoomScale = (liveZoomScale * zoom).coerceIn(minLiveScale, maxLiveScale)
                                event.changes.forEach { it.consume() }
                            }
                        }
                        if (pressedCount == 0) {
                            if (kotlin.math.abs(liveZoomScale - 1f) > 0.02f) {
                                val fitMinSize = latestFitMinSize
                                val baseSize = if (latestFit15Lines) fitMinSize else latestArabicSizeSp
                                val rawNext = baseSize * liveZoomScale
                                val maxSp = if (latestIsLandscape) 68f else 72f
                                val nextSize = rawNext.coerceIn(fitMinSize, maxSp)
                                val shouldFit15 = nextSize <= fitMinSize + 0.25f
                                liveZoomScale = 1f
                                onUpdateSettings {
                                    it.copy(
                                        fitMushaf15Lines = shouldFit15,
                                        arabicSizeSp = nextSize
                                    )
                                }
                            } else {
                                liveZoomScale = 1f
                            }
                            break
                        }
                    }
                }
            }
    ) {
        val headerCount = segments.count { it is PageSegment.SurahHeader }
        val totalChars = remember(page) { page.ayahs.sumOf { it.textUthmani.length } }
        val isFit15Mode = settings.fitMushaf15Lines && settings.readingMode == ReadingMode.READING
        val effectiveLineSpacing = if (isFit15Mode) 1.56f else settings.lineSpacingMultiplier
        val computedFit15Size = run {
            val availH = (maxHeight.value - topPad.value - bottomPad.value - 28f - headerCount * 78f).coerceAtLeast(240f)
            val targetLines = if (page.pageNumber <= 2) 8.5f else 15.2f
            val lineH = (availH / targetLines).coerceIn(22f, 40f)
            val byHeight = lineH / 1.56f
            val widthCharsScale = ((maxWidth.value - 44f) / 360f).coerceIn(0.85f, 1.35f)
            val densityScale = if (totalChars > 720) 0.94f else 1.0f
            (byHeight * widthCharsScale * densityScale).coerceIn(15.5f, 26f)
        }
        SideEffect { latestFitMinSize = computedFit15Size }
        val effectiveArabicSize = if (isFit15Mode) computedFit15Size else settings.arabicSizeSp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = liveZoomScale
                    scaleY = liveZoomScale
                    transformOrigin = TransformOrigin.Center
                }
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
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coords ->
                                        surahHeaderOffsets[seg.surahNumber] = coords.positionInParent().y
                                    }
                            ) {
                                SurahOrnamentBanner(
                                    surah = surah,
                                    surahNumber = seg.surahNumber,
                                    themeColors = themeColors,
                                    strings = strings,
                                    uthmanicFont = uthmanicFont,
                                    uiFont = uiFont
                                )
                            }
                            if (seg.surahNumber != 1 && seg.surahNumber != 9) {
                                Text(
                                    text = strings.bismillah,
                                    color = themeColors.textPrimary,
                                    fontSize = (effectiveArabicSize * 0.92f).sp,
                                    lineHeight = (effectiveArabicSize * 1.55f).sp,
                                    fontFamily = uthmanicFont,
                                    letterSpacing = 0.sp,
                                    style = LocalTextStyle.current.copy(
                                        fontFeatureSettings = if (settings.tashkeelFeatureFix) "kern, liga, mark, mkmk" else null
                                    ),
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
                                    onAyahLongPress = onAyahLongPress,
                                    onDoubleTapPage = onDoubleTapPage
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
                                    letterSpacing = 0.sp,
                                    style = LocalTextStyle.current.copy(
                                        fontFeatureSettings = if (settings.tashkeelFeatureFix) "kern, liga, mark, mkmk" else null
                                    ),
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
                                ayah.words.forEachIndexed { wIdx, token ->
                                    val nextWordRaw = ayah.words.getOrNull(wIdx + 1)?.originalText
                                    val displayTokenText = UthmaniTextSanitizer.sanitizeToken(
                                        tokenText = token.originalText,
                                        nextTokenText = nextWordRaw,
                                        fixMarks = settings.uthmaniMarksFix,
                                        isUthmanicHafsFont = settings.fontStyle != MushafFontStyle.AMIRI_QURAN
                                    )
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
                                            text = TajweedHighlighter.applyTajweed(displayTokenText, settings.tajweedColours),
                                            color = if (isHidden) Color.Transparent else themeColors.textPrimary,
                                            fontSize = effectiveArabicSize.sp,
                                            fontFamily = uthmanicFont,
                                            letterSpacing = 0.sp,
                                            style = LocalTextStyle.current.copy(
                                                fontFeatureSettings = if (settings.tashkeelFeatureFix) "kern, liga, mark, mkmk" else null
                                            )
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
    onAyahLongPress: (Ayah) -> Unit,
    onDoubleTapPage: () -> Unit = {}
) {
    val ayahLookup = remember(ayahs) {
        ayahs.associateBy { "${it.surahNumber}:${it.numberInSurah}" }
    }
    val useCentered = settings.lineLockedMode || pageNumber <= 2 || pageNumber >= 585
    val usePureTextAyahMarker = settings.justifyMushafLines && !useCentered
    val isUthmanicHafsFont = settings.fontStyle != MushafFontStyle.AMIRI_QURAN

    val sanitizedMap = remember(ayahs, settings.uthmaniMarksFix, isUthmanicHafsFont) {
        buildMap {
            ayahs.forEach { ayah ->
                ayah.words.forEachIndexed { idx, tok ->
                    val nextRaw = ayah.words.getOrNull(idx + 1)?.originalText
                    put(
                        tok.globalIndex,
                        UthmaniTextSanitizer.sanitizeToken(
                            tokenText = tok.originalText,
                            nextTokenText = nextRaw,
                            fixMarks = settings.uthmaniMarksFix,
                            isUthmanicHafsFont = isUthmanicHafsFont
                        )
                    )
                }
            }
        }
    }

    val tajweedCache = remember(ayahs, sanitizedMap, settings.tajweedColours) {
        if (!settings.tajweedColours) emptyMap()
        else buildMap {
            ayahs.forEach { ayah ->
                ayah.words.forEach { tok ->
                    val clean = sanitizedMap[tok.globalIndex] ?: tok.originalText
                    put(tok.globalIndex, TajweedHighlighter.applyTajweed(clean, true))
                }
            }
        }
    }

    // Build AnnotatedString ONCE per page (independent of activeWordGlobalIndex / revealedHifzIndices / missedWordIndices)
    val pageTextBuilt = remember(
        ayahs,
        sanitizedMap,
        activeAyahKey,
        settings.tajweedColours,
        settings.spotlightMode,
        usePureTextAyahMarker,
        effectiveArabicSize,
        bookmarkedKeys,
        notedKeys,
        themeColors
    ) {
        val wordRanges = LinkedHashMap<Int, IntRange>()
        val text = buildAnnotatedString {
            ayahs.forEach { ayah ->
                val ayahDimmed = settings.spotlightMode && activeAyahKey != null &&
                    activeAyahKey != (ayah.surahNumber to ayah.numberInSurah)
                val ayahTag = "${ayah.surahNumber}:${ayah.numberInSurah}"

                pushStringAnnotation(tag = "AYAH", annotation = ayahTag)

                ayah.words.forEach { token ->
                    pushStringAnnotation(
                        tag = "WORD",
                        annotation = "${token.globalIndex}|${ayah.surahNumber}|${ayah.numberInSurah}"
                    )

                    val startChar = length
                    val spanStyle = if (ayahDimmed) {
                        SpanStyle(color = themeColors.textPrimary.copy(alpha = 0.28f))
                    } else {
                        SpanStyle(color = themeColors.textPrimary)
                    }

                    val displayWord = sanitizedMap[token.globalIndex] ?: token.originalText
                    withStyle(spanStyle) {
                        if (settings.tajweedColours && !ayahDimmed) {
                            append(tajweedCache[token.globalIndex] ?: AnnotatedString(displayWord))
                        } else {
                            append(displayWord)
                        }
                    }
                    val endChar = length
                    if (endChar > startChar) {
                        wordRanges[token.globalIndex] = startChar until endChar
                    }

                    pop()
                    append(" ")
                }

                if (usePureTextAyahMarker) {
                    val isMarked = ayahTag in bookmarkedKeys || ayahTag in notedKeys
                    val markerColor = when {
                        ayahDimmed -> themeColors.textPrimary.copy(alpha = 0.25f)
                        isMarked -> Color(0xFFD4AF37)
                        else -> themeColors.accent
                    }
                    withStyle(
                        SpanStyle(
                            color = markerColor,
                            fontSize = (effectiveArabicSize * 0.84f).sp
                        )
                    ) {
                        append("﴿${ArabicNormalizer.toArabicIndicDigits(ayah.numberInSurah)}﴾")
                    }
                } else {
                    appendInlineContent(
                        id = "ayah_${ayah.surahNumber}_${ayah.numberInSurah}",
                        alternateText = " ﴿${ArabicNormalizer.toArabicIndicDigits(ayah.numberInSurah)}﴾ "
                    )
                }
                pop()
                append(" ")
            }
        }
        Pair(text, wordRanges)
    }
    val annotated = pageTextBuilt.first
    val wordCharRanges = pageTextBuilt.second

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

    if (settings.justifyMushafLines && !useCentered) {
        JustifiedMushafCanvasBlock(
            ayahs = ayahs,
            pageNumber = pageNumber,
            sanitizedMap = sanitizedMap,
            tajweedCache = tajweedCache,
            bookmarkedKeys = bookmarkedKeys,
            notedKeys = notedKeys,
            activeAyahKey = activeAyahKey,
            effectiveArabicSize = effectiveArabicSize,
            effectiveLineSpacing = effectiveLineSpacing,
            uthmanicFont = uthmanicFont,
            settings = settings,
            themeColors = themeColors,
            activeWordGlobalIndex = activeWordGlobalIndex,
            missedWordIndices = missedWordIndices,
            revealedHifzIndices = revealedHifzIndices,
            onActiveLineCenterY = onActiveLineCenterY,
            onWordTapped = onWordTapped,
            onAyahLongPress = onAyahLongPress,
            onDoubleTapPage = onDoubleTapPage
        )
        return
    }

    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val density = androidx.compose.ui.platform.LocalDensity.current

    // Cache bounding boxes ONCE per layoutResult so word reveals never re-layout or stutter
    val allWordBoxes = remember(layoutResult, wordCharRanges, density) {
        val res = layoutResult ?: return@remember emptyMap<Int, List<List<Float>>>()
        val padX = with(density) { 4.dp.toPx() }
        val padY = with(density) { 2.dp.toPx() }
        val maxOff = (annotated.length - 1).coerceAtLeast(0)
        val out = LinkedHashMap<Int, List<List<Float>>>(wordCharRanges.size)
        for ((gIdx, range) in wordCharRanges) {
            val safeStart = range.first.coerceIn(0, maxOff)
            val safeEnd = range.last.coerceIn(safeStart, maxOff)
            val startLine = res.getLineForOffset(safeStart)
            val endLine = res.getLineForOffset(safeEnd)
            val boxes = ArrayList<List<Float>>(endLine - startLine + 1)
            for (line in startLine..endLine) {
                val lineFirst = if (line == startLine) safeStart else res.getLineStart(line)
                val lineLast = if (line == endLine) safeEnd else (res.getLineEnd(line, visibleEnd = true) - 1).coerceAtLeast(lineFirst)
                val bStart = res.getBoundingBox(lineFirst)
                val bEnd = res.getBoundingBox(lineLast)
                val l = minOf(bStart.left, bEnd.left) - padX
                val r = maxOf(bStart.right, bEnd.right) + padX
                val fullTop = res.getLineTop(line)
                val fullBot = res.getLineBottom(line)
                val t = fullTop + padY
                val b = fullBot - padY
                if (r > l && b > t) boxes.add(listOf(l, t, r, b, fullTop, fullBot))
            }
            if (boxes.isNotEmpty()) out[gIdx] = boxes
        }
        out
    }

    val wordOrder = remember(ayahs) {
        ayahs.flatMap { ayah -> ayah.words.map { it.globalIndex } }
    }
    var lastTappedCursorIdx by remember { mutableStateOf(-1) }
    LaunchedEffect(activeWordGlobalIndex, settings.hifzHideMode) {
        if (!settings.hifzHideMode || activeWordGlobalIndex != lastTappedCursorIdx) {
            lastTappedCursorIdx = -1
        }
    }
    // In Hifz mode, pin the cursor on the word the user just tapped until recitation moves on;
    // otherwise place it on the NEXT unrevealed word to recite
    var prevActiveForBacktrack by remember { mutableIntStateOf(activeWordGlobalIndex) }
    var lastBacktrackedWordIdx by remember { mutableIntStateOf(-1) }
    if (activeWordGlobalIndex != prevActiveForBacktrack) {
        if (activeWordGlobalIndex >= 0 && prevActiveForBacktrack >= 0 && activeWordGlobalIndex < prevActiveForBacktrack) {
            lastBacktrackedWordIdx = activeWordGlobalIndex
        } else if (activeWordGlobalIndex > prevActiveForBacktrack) {
            lastBacktrackedWordIdx = -1
        }
        prevActiveForBacktrack = activeWordGlobalIndex
    }
    val cursorTargetWordIndex = remember(activeWordGlobalIndex, revealedHifzIndices, settings.hifzHideMode, wordOrder, lastTappedCursorIdx, lastBacktrackedWordIdx) {
        if (settings.hifzHideMode) {
            when {
                lastTappedCursorIdx >= 0 && lastTappedCursorIdx == activeWordGlobalIndex && lastTappedCursorIdx in wordOrder ->
                    lastTappedCursorIdx
                lastBacktrackedWordIdx >= 0 && lastBacktrackedWordIdx == activeWordGlobalIndex && lastBacktrackedWordIdx in wordOrder ->
                    lastBacktrackedWordIdx
                activeWordGlobalIndex >= 0 ->
                    wordOrder.firstOrNull { it > activeWordGlobalIndex && it !in revealedHifzIndices }
                        ?: wordOrder.firstOrNull { it !in revealedHifzIndices }
                        ?: activeWordGlobalIndex
                revealedHifzIndices.isNotEmpty() ->
                    wordOrder.firstOrNull { it !in revealedHifzIndices } ?: -1
                else -> -1
            }
        } else {
            when {
                lastTappedCursorIdx >= 0 && lastTappedCursorIdx == activeWordGlobalIndex && lastTappedCursorIdx in wordOrder ->
                    lastTappedCursorIdx
                lastBacktrackedWordIdx >= 0 && lastBacktrackedWordIdx == activeWordGlobalIndex && lastBacktrackedWordIdx in wordOrder ->
                    lastBacktrackedWordIdx
                activeWordGlobalIndex >= 0 ->
                    wordOrder.firstOrNull { it > activeWordGlobalIndex } ?: activeWordGlobalIndex
                else -> -1
            }
        }
    }

    val revealFadeMap = remember { mutableStateMapOf<Int, Float>() }
    val fadeAnimScope = rememberCoroutineScope()
    var prevRevealed by remember { mutableStateOf(revealedHifzIndices) }
    LaunchedEffect(revealedHifzIndices, settings.hifzRevealAnimationEnabled, settings.hifzHideMode, settings.hifzRevealEffect) {
        if (!settings.hifzHideMode || !settings.hifzRevealAnimationEnabled || settings.hifzRevealEffect == HifzRevealEffect.INSTANT) {
            revealFadeMap.clear()
            prevRevealed = revealedHifzIndices
            return@LaunchedEffect
        }
        val newlyRevealed = revealedHifzIndices - prevRevealed
        val reHidden = prevRevealed - revealedHifzIndices
        reHidden.forEach { revealFadeMap.remove(it) }
        prevRevealed = revealedHifzIndices
        val durationMs = when (settings.hifzRevealEffect) {
            HifzRevealEffect.FADE -> 190
            HifzRevealEffect.SOFT_GLOW -> 240
            HifzRevealEffect.SOFT_SLIDE -> 210
            HifzRevealEffect.INSTANT -> 0
        }
        // Cap simultaneous fade animations so rapid recitation never stutters the Canvas redraw
        if (revealFadeMap.size > 6) {
            val staleKeys = revealFadeMap.keys.filter { it !in newlyRevealed }
            staleKeys.forEach { revealFadeMap.remove(it) }
        }
        newlyRevealed.toList().takeLast(4).forEach { gIdx ->
            revealFadeMap[gIdx] = 1f
            fadeAnimScope.launch {
                try {
                    val anim = Animatable(1f)
                    anim.animateTo(
                        0f,
                        animationSpec = tween(
                            durationMillis = durationMs,
                            easing = androidx.compose.animation.core.FastOutSlowInEasing
                        )
                    ) {
                        revealFadeMap[gIdx] = value
                    }
                } finally {
                    revealFadeMap.remove(gIdx)
                }
            }
        }
    }

    val targetActiveBox = allWordBoxes[cursorTargetWordIndex]?.firstOrNull()

    LaunchedEffect(targetActiveBox) {
        if (targetActiveBox != null) {
            onActiveLineCenterY((targetActiveBox[1] + targetActiveBox[3]) / 2f)
        }
    }

    val glideSpec = spring<Float>(dampingRatio = 0.88f, stiffness = 520f)
    val animLeft by animateFloatAsState(targetValue = targetActiveBox?.get(0) ?: 0f, animationSpec = glideSpec, label = "boxL")
    val animTop by animateFloatAsState(targetValue = targetActiveBox?.get(1) ?: 0f, animationSpec = glideSpec, label = "boxT")
    val animRight by animateFloatAsState(targetValue = targetActiveBox?.get(2) ?: 0f, animationSpec = glideSpec, label = "boxR")
    val animBottom by animateFloatAsState(targetValue = targetActiveBox?.get(3) ?: 0f, animationSpec = glideSpec, label = "boxB")
    val animBoxAlpha by animateFloatAsState(
        targetValue = if (targetActiveBox != null) 1f else 0f,
        animationSpec = tween(65),
        label = "boxA"
    )

    Text(
        text = annotated,
        inlineContent = inlineContent,
        fontSize = effectiveArabicSize.sp,
        lineHeight = (effectiveArabicSize * effectiveLineSpacing).sp,
        fontFamily = uthmanicFont,
        letterSpacing = 0.sp,
        style = LocalTextStyle.current.copy(
            fontFeatureSettings = if (settings.tashkeelFeatureFix) "kern, liga, mark, mkmk" else null
        ),
        textAlign = if (useCentered) TextAlign.Center else TextAlign.Justify,
        onTextLayout = { layoutResult = it },
        modifier = Modifier
            .fillMaxWidth()
            .drawWithContent {
                val radius = CornerRadius(10.dp.toPx(), 10.dp.toPx())

                // 1. Active word cursor behind text (when not in Hifz hide mode)
                if (!settings.hifzHideMode && animBoxAlpha > 0.02f && animRight > animLeft && animBottom > animTop) {
                    val w = animRight - animLeft
                    val h = animBottom - animTop
                    val tl = Offset(animLeft, animTop)
                    val sz = Size(w, h)
                    when (settings.cursorStyle) {
                        ReadingCursorStyle.GLOW -> {
                            drawRoundRect(
                                color = themeColors.accent.copy(alpha = 0.14f * animBoxAlpha),
                                topLeft = Offset(animLeft - 3.dp.toPx(), animTop - 2.dp.toPx()),
                                size = Size(w + 6.dp.toPx(), h + 4.dp.toPx()),
                                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                            )
                            drawRoundRect(
                                color = themeColors.accent.copy(alpha = 0.26f * animBoxAlpha),
                                topLeft = tl,
                                size = sz,
                                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                            )
                        }
                        ReadingCursorStyle.GLASS -> {
                            drawRoundRect(
                                color = themeColors.surfaceElevated.copy(alpha = 0.62f * animBoxAlpha),
                                topLeft = tl,
                                size = sz,
                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                            )
                            drawLine(
                                color = Color.White.copy(alpha = 0.55f * animBoxAlpha),
                                start = Offset(animLeft + 6.dp.toPx(), animTop + 1.5.dp.toPx()),
                                end = Offset(animRight - 6.dp.toPx(), animTop + 1.5.dp.toPx()),
                                strokeWidth = 1.2.dp.toPx()
                            )
                            drawRoundRect(
                                color = themeColors.accent.copy(alpha = 0.45f * animBoxAlpha),
                                topLeft = tl,
                                size = sz,
                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                        ReadingCursorStyle.LIQUID_GLASS -> {
                            // Modeled after LiquidGlassBars: full pill radius, bevel rim (0.27), top specular sheen (0.45), crisp non-obscuring tint
                            val pillR = CornerRadius(h / 2f, h / 2f)
                            drawRoundRect(
                                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.24f * animBoxAlpha),
                                        themeColors.accent.copy(alpha = 0.14f * animBoxAlpha),
                                        Color.Black.copy(alpha = 0.08f * animBoxAlpha)
                                    ),
                                    startY = animTop,
                                    endY = animTop + h
                                ),
                                topLeft = tl,
                                size = sz,
                                cornerRadius = pillR
                            )
                            // Specular top curved gloss highlight (0.45)
                            drawLine(
                                brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.45f * animBoxAlpha),
                                        Color.Transparent
                                    ),
                                    startX = animLeft,
                                    endX = animRight
                                ),
                                start = Offset(animLeft + h * 0.35f, animTop + 1.4.dp.toPx()),
                                end = Offset(animRight - h * 0.35f, animTop + 1.4.dp.toPx()),
                                strokeWidth = 1.4.dp.toPx()
                            )
                            // Crisp bevel glass edge highlight (0.27)
                            drawRoundRect(
                                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.45f * animBoxAlpha),
                                        themeColors.accent.copy(alpha = 0.27f * animBoxAlpha),
                                        Color.White.copy(alpha = 0.22f * animBoxAlpha)
                                    ),
                                    startY = animTop,
                                    endY = animTop + h
                                ),
                                topLeft = tl,
                                size = sz,
                                cornerRadius = pillR,
                                style = Stroke(width = 1.15.dp.toPx())
                            )
                        }
                        ReadingCursorStyle.BUBBLE -> {
                            val pillR = CornerRadius(h / 2f, h / 2f)
                            drawRoundRect(
                                color = themeColors.accent.copy(alpha = 0.10f * animBoxAlpha),
                                topLeft = Offset(animLeft - 2.dp.toPx(), animTop + 1.5.dp.toPx()),
                                size = Size(w + 4.dp.toPx(), h),
                                cornerRadius = pillR
                            )
                            drawRoundRect(
                                color = themeColors.accent.copy(alpha = 0.22f * animBoxAlpha),
                                topLeft = Offset(animLeft - 2.dp.toPx(), animTop),
                                size = Size(w + 4.dp.toPx(), h),
                                cornerRadius = pillR
                            )
                            drawRoundRect(
                                color = themeColors.accent.copy(alpha = 0.60f * animBoxAlpha),
                                topLeft = Offset(animLeft - 2.dp.toPx(), animTop),
                                size = Size(w + 4.dp.toPx(), h),
                                cornerRadius = pillR,
                                style = Stroke(width = 1.3.dp.toPx())
                            )
                        }
                        ReadingCursorStyle.UNDERLINE -> {
                            val barH = 3.2.dp.toPx()
                            drawRoundRect(
                                color = themeColors.accent.copy(alpha = 0.85f * animBoxAlpha),
                                topLeft = Offset(animLeft + 2.dp.toPx(), animBottom - barH),
                                size = Size((w - 4.dp.toPx()).coerceAtLeast(4f), barH),
                                cornerRadius = CornerRadius(barH / 2f, barH / 2f)
                            )
                        }
                        ReadingCursorStyle.FRAME -> {
                            drawRoundRect(
                                color = Color(0xFFC59B38).copy(alpha = 0.90f * animBoxAlpha),
                                topLeft = tl,
                                size = sz,
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                        }
                    }
                }

                // 2. Render text glyphs once (zero re-layout on word reveal)
                drawContent()

                // 3. Draw Hifz masks over unrevealed words (with full-line zero-leak eraser + soft reveal fade)
                if (settings.hifzHideMode && allWordBoxes.isNotEmpty()) {
                    val coverRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    val dottedColor = themeColors.accent.copy(alpha = 0.52f)
                    val dottedStrokeW = 1.6.dp.toPx()
                    val pillFill = themeColors.surfaceElevated
                    val pillStroke = themeColors.accent.copy(alpha = 0.25f)
                    val pillStrokeObj = Stroke(width = 0.8.dp.toPx())
                    val insetX = 2.dp.toPx()
                    val insetY = 1.dp.toPx()
                    val erasePadX = 2.dp.toPx()

                    for ((gIdx, boxes) in allWordBoxes) {
                        val isHidden = gIdx !in revealedHifzIndices
                        val fadeAlpha = if (isHidden) 1f else (revealFadeMap[gIdx] ?: 0f)
                        if (fadeAlpha <= 0.01f) continue

                        for (box in boxes) {
                            // Full-bounds eraser prevents any diacritic/descender from peeking outside the pill
                            val fullTop = if (box.size >= 6) box[4] else box[1]
                            val fullBot = if (box.size >= 6) box[5] else box[3]
                            val eraseLeft = box[0] - erasePadX
                            val eraseW = (box[2] - box[0] + erasePadX * 2f).coerceAtLeast(1f)
                            val eraseH = (fullBot - fullTop).coerceAtLeast(1f)

                            val w = (box[2] - box[0] - insetX * 2f).coerceAtLeast(1f)
                            val h = (box[3] - box[1] - insetY * 2f).coerceAtLeast(1f)
                            val tl = Offset(box[0] + insetX, box[1] + insetY)

                            when (settings.hifzMaskStyle) {
                                HifzMaskStyle.DOTTED_LINE -> {
                                    drawRect(
                                        color = themeColors.background.copy(alpha = fadeAlpha),
                                        topLeft = Offset(eraseLeft, fullTop),
                                        size = Size(eraseW, eraseH)
                                    )
                                    val y = box[3] - 3.dp.toPx()
                                    drawLine(
                                        color = dottedColor.copy(alpha = dottedColor.alpha * fadeAlpha),
                                        start = Offset(box[0] + 4.dp.toPx(), y),
                                        end = Offset(box[2] - 4.dp.toPx(), y),
                                        strokeWidth = dottedStrokeW,
                                        pathEffect = dash
                                    )
                                }
                                HifzMaskStyle.SOFT_PILL -> {
                                    drawRect(
                                        color = themeColors.background.copy(alpha = fadeAlpha),
                                        topLeft = Offset(eraseLeft, fullTop),
                                        size = Size(eraseW, eraseH)
                                    )
                                    drawRoundRect(
                                        color = pillFill.copy(alpha = fadeAlpha),
                                        topLeft = tl,
                                        size = Size(w, h),
                                        cornerRadius = coverRadius
                                    )
                                    drawRoundRect(
                                        color = pillStroke.copy(alpha = pillStroke.alpha * fadeAlpha),
                                        topLeft = tl,
                                        size = Size(w, h),
                                        cornerRadius = coverRadius,
                                        style = pillStrokeObj
                                    )
                                }
                                HifzMaskStyle.FAINT_HINT -> {
                                    drawRect(
                                        color = themeColors.background.copy(alpha = 0.85f * fadeAlpha),
                                        topLeft = Offset(eraseLeft, fullTop),
                                        size = Size(eraseW, eraseH)
                                    )
                                }
                            }
                            if (!isHidden && fadeAlpha > 0.02f) {
                                // Gentle highlight glow as the word appears
                                when (settings.hifzRevealEffect) {
                                    HifzRevealEffect.SOFT_GLOW -> {
                                        drawRoundRect(
                                            color = themeColors.accent.copy(alpha = 0.52f * fadeAlpha),
                                            topLeft = tl,
                                            size = Size(w, h),
                                            cornerRadius = coverRadius
                                        )
                                        drawRoundRect(
                                            color = themeColors.accent.copy(alpha = 0.92f * fadeAlpha),
                                            topLeft = tl,
                                            size = Size(w, h),
                                            cornerRadius = coverRadius,
                                            style = Stroke(width = 2.dp.toPx())
                                        )
                                    }
                                    HifzRevealEffect.SOFT_SLIDE -> {
                                        val liftPx = (1f - fadeAlpha) * -10.dp.toPx()
                                        val curtainH = (h * fadeAlpha).coerceAtLeast(1f)
                                        drawRoundRect(
                                            color = themeColors.accent.copy(alpha = 0.36f * fadeAlpha),
                                            topLeft = Offset(tl.x, tl.y + liftPx),
                                            size = Size(w, curtainH),
                                            cornerRadius = coverRadius
                                        )
                                    }
                                    HifzRevealEffect.FADE -> {
                                        drawRoundRect(
                                            color = themeColors.accent.copy(alpha = 0.24f * fadeAlpha),
                                            topLeft = tl,
                                            size = Size(w, h),
                                            cornerRadius = coverRadius
                                        )
                                    }
                                    HifzRevealEffect.INSTANT -> Unit
                                }
                            }
                        }
                    }
                }

                // 4. Missed word dashed underlines
                if (missedWordIndices.isNotEmpty() && allWordBoxes.isNotEmpty()) {
                    val missDash = PathEffect.dashPathEffect(floatArrayOf(8f, 5f), 0f)
                    val missColor = Color(0xFFE05263).copy(alpha = 0.85f)
                    val missW = 2.dp.toPx()
                    val insetX = 2.dp.toPx()
                    val insetY = 1.dp.toPx()
                    for (mIdx in missedWordIndices) {
                        if (settings.hifzHideMode && mIdx == cursorTargetWordIndex) continue
                        val boxes = allWordBoxes[mIdx] ?: continue
                        for (box in boxes) {
                            val y = box[3] - insetY
                            drawLine(
                                color = missColor,
                                start = Offset(box[0] + insetX, y),
                                end = Offset(box[2] - insetX, y),
                                strokeWidth = missW,
                                pathEffect = missDash
                            )
                        }
                    }
                }

                // 5. In Hifz hide mode, draw active word cursor ON TOP of masks
                if (settings.hifzHideMode && animBoxAlpha > 0.02f && animRight > animLeft && animBottom > animTop) {
                    val fillAlpha = 0.24f * animBoxAlpha
                    val strokeAlpha = 0.88f * animBoxAlpha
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
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
            }
            .pointerInput(annotated) {
                detectTapGestures(
                    onDoubleTap = { onDoubleTapPage() },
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
                                lastTappedCursorIdx = gIdx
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

private data class JustifiedMushafToken(
    val isWord: Boolean,
    val globalIndex: Int,
    val ayah: Ayah,
    val measured: TextLayoutResult,
    val width: Float,
    val height: Float,
    val isMarked: Boolean
)

private data class PlacedJustifiedToken(
    val token: JustifiedMushafToken,
    val x: Float,
    val y: Float,
    val lineTop: Float,
    val lineBot: Float
)

@Composable
private fun JustifiedMushafCanvasBlock(
    ayahs: List<Ayah>,
    pageNumber: Int,
    sanitizedMap: Map<Int, String>,
    tajweedCache: Map<Int, AnnotatedString>,
    bookmarkedKeys: Set<String>,
    notedKeys: Set<String>,
    activeAyahKey: Pair<Int, Int>?,
    effectiveArabicSize: Float,
    effectiveLineSpacing: Float,
    uthmanicFont: FontFamily,
    settings: RecitationSettings,
    themeColors: ThemeColors,
    activeWordGlobalIndex: Int,
    missedWordIndices: Set<Int>,
    revealedHifzIndices: Set<Int>,
    onActiveLineCenterY: (Float) -> Unit,
    onWordTapped: (Int, Int, Int, Int) -> Unit,
    onAyahLongPress: (Ayah) -> Unit,
    onDoubleTapPage: () -> Unit
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val textMeasurer = rememberTextMeasurer(cacheSize = 256)

    val wordOrder = remember(ayahs) {
        ayahs.flatMap { ayah -> ayah.words.map { it.globalIndex } }
    }
    var lastTappedCursorIdx by remember { mutableStateOf(-1) }
    LaunchedEffect(activeWordGlobalIndex, settings.hifzHideMode) {
        if (!settings.hifzHideMode || activeWordGlobalIndex != lastTappedCursorIdx) {
            lastTappedCursorIdx = -1
        }
    }
    var prevActiveForBacktrack by remember { mutableIntStateOf(activeWordGlobalIndex) }
    var lastBacktrackedWordIdx by remember { mutableIntStateOf(-1) }
    if (activeWordGlobalIndex != prevActiveForBacktrack) {
        if (activeWordGlobalIndex >= 0 && prevActiveForBacktrack >= 0 && activeWordGlobalIndex < prevActiveForBacktrack) {
            lastBacktrackedWordIdx = activeWordGlobalIndex
        } else if (activeWordGlobalIndex > prevActiveForBacktrack) {
            lastBacktrackedWordIdx = -1
        }
        prevActiveForBacktrack = activeWordGlobalIndex
    }
    val cursorTargetWordIndex = remember(activeWordGlobalIndex, revealedHifzIndices, settings.hifzHideMode, wordOrder, lastTappedCursorIdx, lastBacktrackedWordIdx) {
        if (settings.hifzHideMode) {
            when {
                lastTappedCursorIdx >= 0 && lastTappedCursorIdx == activeWordGlobalIndex && lastTappedCursorIdx in wordOrder ->
                    lastTappedCursorIdx
                lastBacktrackedWordIdx >= 0 && lastBacktrackedWordIdx == activeWordGlobalIndex && lastBacktrackedWordIdx in wordOrder ->
                    lastBacktrackedWordIdx
                activeWordGlobalIndex >= 0 ->
                    wordOrder.firstOrNull { it > activeWordGlobalIndex && it !in revealedHifzIndices }
                        ?: wordOrder.firstOrNull { it !in revealedHifzIndices }
                        ?: activeWordGlobalIndex
                revealedHifzIndices.isNotEmpty() ->
                    wordOrder.firstOrNull { it !in revealedHifzIndices } ?: -1
                else -> -1
            }
        } else {
            when {
                lastTappedCursorIdx >= 0 && lastTappedCursorIdx == activeWordGlobalIndex && lastTappedCursorIdx in wordOrder ->
                    lastTappedCursorIdx
                lastBacktrackedWordIdx >= 0 && lastBacktrackedWordIdx == activeWordGlobalIndex && lastBacktrackedWordIdx in wordOrder ->
                    lastBacktrackedWordIdx
                activeWordGlobalIndex >= 0 ->
                    wordOrder.firstOrNull { it > activeWordGlobalIndex } ?: activeWordGlobalIndex
                else -> -1
            }
        }
    }

    val revealFadeMap = remember { mutableStateMapOf<Int, Float>() }
    val fadeAnimScope = rememberCoroutineScope()
    var prevRevealed by remember { mutableStateOf(revealedHifzIndices) }
    LaunchedEffect(revealedHifzIndices, settings.hifzRevealAnimationEnabled, settings.hifzHideMode, settings.hifzRevealEffect) {
        if (!settings.hifzHideMode || !settings.hifzRevealAnimationEnabled || settings.hifzRevealEffect == HifzRevealEffect.INSTANT) {
            revealFadeMap.clear()
            prevRevealed = revealedHifzIndices
            return@LaunchedEffect
        }
        val newlyRevealed = revealedHifzIndices - prevRevealed
        val reHidden = prevRevealed - revealedHifzIndices
        reHidden.forEach { revealFadeMap.remove(it) }
        prevRevealed = revealedHifzIndices
        val durationMs = when (settings.hifzRevealEffect) {
            HifzRevealEffect.FADE -> 550
            HifzRevealEffect.SOFT_GLOW -> 650
            HifzRevealEffect.SOFT_SLIDE -> 600
            HifzRevealEffect.INSTANT -> 0
        }
        newlyRevealed.forEach { gIdx ->
            revealFadeMap[gIdx] = 1f
            fadeAnimScope.launch {
                try {
                    val anim = Animatable(1f)
                    anim.animateTo(0f, animationSpec = tween(durationMs)) {
                        revealFadeMap[gIdx] = value
                    }
                } finally {
                    revealFadeMap.remove(gIdx)
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val maxWidthPx = constraints.maxWidth.toFloat()
        if (maxWidthPx <= 1f) return@BoxWithConstraints

        val layoutData = remember(
            ayahs,
            sanitizedMap,
            tajweedCache,
            settings.tajweedColours,
            settings.tashkeelFeatureFix,
            settings.fontStyle,
            effectiveArabicSize,
            effectiveLineSpacing,
            uthmanicFont,
            maxWidthPx,
            bookmarkedKeys,
            notedKeys,
            themeColors
        ) {
            val baseStyle = TextStyle(
                color = themeColors.textPrimary,
                fontSize = effectiveArabicSize.sp,
                fontFamily = uthmanicFont,
                letterSpacing = 0.sp,
                fontFeatureSettings = if (settings.tashkeelFeatureFix) "kern, liga, mark, mkmk" else null
            )
            val markerStyle = baseStyle.copy(fontSize = (effectiveArabicSize * 0.90f).sp)
            val minSpacePx = textMeasurer.measure(
                text = AnnotatedString(" "),
                style = baseStyle,
                softWrap = false,
                maxLines = 1
            ).size.width.toFloat().coerceAtLeast(with(density) { 4.dp.toPx() })

            val allTokens = ArrayList<JustifiedMushafToken>(ayahs.sumOf { it.words.size + 1 })
            ayahs.forEach { ayah ->
                val ayahTag = "${ayah.surahNumber}:${ayah.numberInSurah}"
                ayah.words.forEach { token ->
                    val displayWord = sanitizedMap[token.globalIndex] ?: token.originalText
                    val wordAnn = if (settings.tajweedColours) {
                        tajweedCache[token.globalIndex] ?: AnnotatedString(displayWord)
                    } else {
                        AnnotatedString(displayWord)
                    }
                    val res = textMeasurer.measure(
                        text = wordAnn,
                        style = baseStyle,
                        softWrap = false,
                        maxLines = 1,
                        constraints = Constraints(maxWidth = Int.MAX_VALUE)
                    )
                    allTokens.add(
                        JustifiedMushafToken(
                            isWord = true,
                            globalIndex = token.globalIndex,
                            ayah = ayah,
                            measured = res,
                            width = res.size.width.toFloat(),
                            height = res.size.height.toFloat(),
                            isMarked = false
                        )
                    )
                }
                val digitsText = ArabicNormalizer.toArabicIndicDigits(ayah.numberInSurah)
                val rosettePx = with(density) { (effectiveArabicSize * 1.18f).sp.toPx() }
                val digitSizeFactor = when {
                    digitsText.length >= 3 -> 0.44f
                    digitsText.length == 2 -> 0.50f
                    else -> 0.56f
                }
                val markerRes = textMeasurer.measure(
                    text = AnnotatedString(digitsText),
                    style = baseStyle.copy(
                        fontSize = (effectiveArabicSize * digitSizeFactor).sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold
                    ),
                    softWrap = false,
                    maxLines = 1,
                    constraints = Constraints(maxWidth = Int.MAX_VALUE)
                )
                allTokens.add(
                    JustifiedMushafToken(
                        isWord = false,
                        globalIndex = -1,
                        ayah = ayah,
                        measured = markerRes,
                        width = maxOf(rosettePx, markerRes.size.width.toFloat() + with(density) { 8.dp.toPx() }),
                        height = rosettePx,
                        isMarked = ayahTag in bookmarkedKeys || ayahTag in notedKeys
                    )
                )
            }

            // Greedy line wrapping
            val lines = ArrayList<List<JustifiedMushafToken>>()
            var currentLine = ArrayList<JustifiedMushafToken>()
            var currentW = 0f
            for (tok in allTokens) {
                val needed = if (currentLine.isEmpty()) tok.width else currentW + minSpacePx + tok.width
                if (currentLine.isNotEmpty() && needed > maxWidthPx) {
                    lines.add(currentLine)
                    currentLine = ArrayList()
                    currentLine.add(tok)
                    currentW = tok.width
                } else {
                    currentLine.add(tok)
                    currentW = needed
                }
            }
            if (currentLine.isNotEmpty()) lines.add(currentLine)

            val maxTokenH = allTokens.maxOfOrNull { it.height } ?: 0f
            val desiredStep = with(density) { (effectiveArabicSize * effectiveLineSpacing).sp.toPx() }
            val lineStepPx = maxOf(desiredStep, maxTokenH * 1.04f)
            val padX = with(density) { 4.dp.toPx() }
            val padY = with(density) { 2.dp.toPx() }

            val placed = ArrayList<PlacedJustifiedToken>(allTokens.size)
            val wordBoxes = LinkedHashMap<Int, List<List<Float>>>(allTokens.size)

            lines.forEachIndexed { lineIdx, line ->
                val lineTop = lineIdx * lineStepPx
                val lineBot = lineTop + lineStepPx
                val sumW = line.sumOf { it.width.toDouble() }.toFloat()
                val minTotalW = sumW + minSpacePx * (line.size - 1).coerceAtLeast(0)
                val maxComfortGapPx = minSpacePx * 2.4f
                val rawGap = if (line.size > 1) ((maxWidthPx - sumW) / (line.size - 1)).coerceAtLeast(0f) else 0f
                val isTooSparseForJustify = (line.size <= 2 && rawGap > minSpacePx * 1.9f) || (rawGap > maxComfortGapPx)
                val isLastShortLine = (lineIdx == lines.lastIndex) && (minTotalW < maxWidthPx * 0.68f)

                if (line.size == 1 || isLastShortLine || isTooSparseForJustify) {
                    val softSpacePx = if (isTooSparseForJustify && !isLastShortLine && line.size > 1) {
                        (minSpacePx * 1.35f).coerceAtMost(maxComfortGapPx)
                    } else {
                        minSpacePx
                    }
                    val softTotalW = sumW + softSpacePx * (line.size - 1).coerceAtLeast(0)
                    var cursorX = (maxWidthPx + softTotalW) / 2f
                    for (tok in line) {
                        val x = cursorX - tok.width
                        val y = lineTop + ((lineStepPx - tok.height) / 2f).coerceAtLeast(0f)
                        placed.add(PlacedJustifiedToken(tok, x, y, lineTop, lineBot))
                        if (tok.isWord) {
                            wordBoxes[tok.globalIndex] = listOf(
                                listOf(x - padX, y + padY, x + tok.width + padX, y + tok.height - padY, lineTop, lineBot)
                            )
                        }
                        cursorX = x - softSpacePx
                    }
                } else {
                    val gap = rawGap.coerceAtMost(maxComfortGapPx)
                    var cursorX = maxWidthPx
                    for (tok in line) {
                        val x = cursorX - tok.width
                        val y = lineTop + ((lineStepPx - tok.height) / 2f).coerceAtLeast(0f)
                        placed.add(PlacedJustifiedToken(tok, x, y, lineTop, lineBot))
                        if (tok.isWord) {
                            wordBoxes[tok.globalIndex] = listOf(
                                listOf(x - padX, y + padY, x + tok.width + padX, y + tok.height - padY, lineTop, lineBot)
                            )
                        }
                        cursorX = x - gap
                    }
                }
            }

            Triple(placed, wordBoxes, lines.size * lineStepPx)
        }

        val placedTokens = layoutData.first
        val allWordBoxes = layoutData.second
        val totalHeightPx = layoutData.third
        val totalHeightDp = with(density) { totalHeightPx.toDp().coerceAtLeast(1.dp) }

        val targetActiveBox = allWordBoxes[cursorTargetWordIndex]?.firstOrNull()
        LaunchedEffect(targetActiveBox) {
            if (targetActiveBox != null) {
                onActiveLineCenterY((targetActiveBox[1] + targetActiveBox[3]) / 2f)
            }
        }

        val glideSpec = spring<Float>(dampingRatio = 0.88f, stiffness = 520f)
        val animLeft by animateFloatAsState(targetValue = targetActiveBox?.get(0) ?: 0f, animationSpec = glideSpec, label = "jBoxL")
        val animTop by animateFloatAsState(targetValue = targetActiveBox?.get(1) ?: 0f, animationSpec = glideSpec, label = "jBoxT")
        val animRight by animateFloatAsState(targetValue = targetActiveBox?.get(2) ?: 0f, animationSpec = glideSpec, label = "jBoxR")
        val animBottom by animateFloatAsState(targetValue = targetActiveBox?.get(3) ?: 0f, animationSpec = glideSpec, label = "jBoxB")
        val animBoxAlpha by animateFloatAsState(
            targetValue = if (targetActiveBox != null) 1f else 0f,
            animationSpec = tween(65),
            label = "jBoxA"
        )

        val currentOnWordTapped by rememberUpdatedState(onWordTapped)
        val currentOnAyahLongPress by rememberUpdatedState(onAyahLongPress)
        val currentOnDoubleTap by rememberUpdatedState(onDoubleTapPage)

        // Pre-compute rosette Paths ONCE per layout (zero Path() allocations per frame)
        val prebuiltRosettes = remember(placedTokens) {
            placedTokens.mapNotNull { p ->
                if (p.token.isWord) null
                else {
                    val cx = p.x + p.token.width / 2f
                    val cy = p.lineTop + (p.lineBot - p.lineTop) / 2f
                    val minDim = minOf(p.token.width, p.token.height)
                    val rOuter = minDim * 0.44f
                    val rInner = minDim * 0.32f
                    val rosettePath = Path()
                    val points = 16
                    for (ptIdx in 0 until points) {
                        val angle = ptIdx * 2.0 * Math.PI / points
                        val r = if (ptIdx % 2 == 0) rOuter else rInner
                        val px = cx + (r * cos(angle)).toFloat()
                        val py = cy + (r * sin(angle)).toFloat()
                        if (ptIdx == 0) rosettePath.moveTo(px, py) else rosettePath.lineTo(px, py)
                    }
                    rosettePath.close()
                    val numX = cx - p.token.measured.size.width / 2f
                    val numY = cy - p.token.measured.size.height / 2f
                    Triple(p, rosettePath, Offset(numX, numY))
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeightDp)
                .pointerInput(placedTokens) {
                    detectTapGestures(
                        onDoubleTap = { currentOnDoubleTap() },
                        onTap = { pos ->
                            val hit = placedTokens.firstOrNull { p ->
                                p.token.isWord &&
                                    pos.y >= p.lineTop && pos.y <= p.lineBot &&
                                    pos.x >= p.x - 10f && pos.x <= p.x + p.token.width + 10f
                            }
                            if (hit != null) {
                                lastTappedCursorIdx = hit.token.globalIndex
                                    currentOnWordTapped(
                                    hit.token.globalIndex,
                                    pageNumber,
                                    hit.token.ayah.surahNumber,
                                    hit.token.ayah.numberInSurah
                                )
                            }
                        },
                        onLongPress = { pos ->
                            val hit = placedTokens.firstOrNull { p ->
                                pos.y >= p.lineTop && pos.y <= p.lineBot &&
                                    pos.x >= p.x - 12f && pos.x <= p.x + p.token.width + 12f
                            } ?: placedTokens.firstOrNull { p ->
                                pos.y >= p.lineTop && pos.y <= p.lineBot
                            }
                            if (hit != null) {
                                currentOnAyahLongPress(hit.token.ayah)
                            }
                        }
                    )
                }
        ) {
            // Layer 1: Cursor behind text (when not in Hifz hide mode) — only 2 drawRoundRects per frame!
            if (!settings.hifzHideMode) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (animBoxAlpha > 0.02f && animRight > animLeft && animBottom > animTop) {
                        val w = animRight - animLeft
                        val h = animBottom - animTop
                        val tl = Offset(animLeft, animTop)
                        val sz = Size(w, h)
                        when (settings.cursorStyle) {
                            ReadingCursorStyle.GLOW -> {
                                drawRoundRect(
                                    color = themeColors.accent.copy(alpha = 0.14f * animBoxAlpha),
                                    topLeft = Offset(animLeft - 3.dp.toPx(), animTop - 2.dp.toPx()),
                                    size = Size(w + 6.dp.toPx(), h + 4.dp.toPx()),
                                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                                )
                                drawRoundRect(
                                    color = themeColors.accent.copy(alpha = 0.26f * animBoxAlpha),
                                    topLeft = tl,
                                    size = sz,
                                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                                )
                            }
                            ReadingCursorStyle.GLASS -> {
                                drawRoundRect(
                                    color = themeColors.surfaceElevated.copy(alpha = 0.62f * animBoxAlpha),
                                    topLeft = tl,
                                    size = sz,
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                )
                                drawLine(
                                    color = Color.White.copy(alpha = 0.55f * animBoxAlpha),
                                    start = Offset(animLeft + 6.dp.toPx(), animTop + 1.5.dp.toPx()),
                                    end = Offset(animRight - 6.dp.toPx(), animTop + 1.5.dp.toPx()),
                                    strokeWidth = 1.2.dp.toPx()
                                )
                                drawRoundRect(
                                    color = themeColors.accent.copy(alpha = 0.45f * animBoxAlpha),
                                    topLeft = tl,
                                    size = sz,
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                                    style = Stroke(width = 1.dp.toPx())
                                )
                            }
                            ReadingCursorStyle.LIQUID_GLASS -> {
                                // Modeled after LiquidGlassBars: full pill radius, bevel rim (0.27), top specular sheen (0.45), crisp non-obscuring tint
                                val pillR = CornerRadius(h / 2f, h / 2f)
                                drawRoundRect(
                                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.24f * animBoxAlpha),
                                            themeColors.accent.copy(alpha = 0.14f * animBoxAlpha),
                                            Color.Black.copy(alpha = 0.08f * animBoxAlpha)
                                        ),
                                        startY = animTop,
                                        endY = animTop + h
                                    ),
                                    topLeft = tl,
                                    size = sz,
                                    cornerRadius = pillR
                                )
                                // Specular top curved gloss highlight (0.45)
                                drawLine(
                                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.45f * animBoxAlpha),
                                            Color.Transparent
                                        ),
                                        startX = animLeft,
                                        endX = animRight
                                    ),
                                    start = Offset(animLeft + h * 0.35f, animTop + 1.4.dp.toPx()),
                                    end = Offset(animRight - h * 0.35f, animTop + 1.4.dp.toPx()),
                                    strokeWidth = 1.4.dp.toPx()
                                )
                                // Crisp bevel glass edge highlight (0.27)
                                drawRoundRect(
                                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.45f * animBoxAlpha),
                                            themeColors.accent.copy(alpha = 0.27f * animBoxAlpha),
                                            Color.White.copy(alpha = 0.22f * animBoxAlpha)
                                        ),
                                        startY = animTop,
                                        endY = animTop + h
                                    ),
                                    topLeft = tl,
                                    size = sz,
                                    cornerRadius = pillR,
                                    style = Stroke(width = 1.15.dp.toPx())
                                )
                            }
                            ReadingCursorStyle.BUBBLE -> {
                                val pillR = CornerRadius(h / 2f, h / 2f)
                                drawRoundRect(
                                    color = themeColors.accent.copy(alpha = 0.10f * animBoxAlpha),
                                    topLeft = Offset(animLeft - 2.dp.toPx(), animTop + 1.5.dp.toPx()),
                                    size = Size(w + 4.dp.toPx(), h),
                                    cornerRadius = pillR
                                )
                                drawRoundRect(
                                    color = themeColors.accent.copy(alpha = 0.22f * animBoxAlpha),
                                    topLeft = Offset(animLeft - 2.dp.toPx(), animTop),
                                    size = Size(w + 4.dp.toPx(), h),
                                    cornerRadius = pillR
                                )
                                drawRoundRect(
                                    color = themeColors.accent.copy(alpha = 0.60f * animBoxAlpha),
                                    topLeft = Offset(animLeft - 2.dp.toPx(), animTop),
                                    size = Size(w + 4.dp.toPx(), h),
                                    cornerRadius = pillR,
                                    style = Stroke(width = 1.3.dp.toPx())
                                )
                            }
                            ReadingCursorStyle.UNDERLINE -> {
                                val barH = 3.2.dp.toPx()
                                drawRoundRect(
                                    color = themeColors.accent.copy(alpha = 0.85f * animBoxAlpha),
                                    topLeft = Offset(animLeft + 2.dp.toPx(), animBottom - barH),
                                    size = Size((w - 4.dp.toPx()).coerceAtLeast(4f), barH),
                                    cornerRadius = CornerRadius(barH / 2f, barH / 2f)
                                )
                            }
                            ReadingCursorStyle.FRAME -> {
                                drawRoundRect(
                                    color = Color(0xFFC59B38).copy(alpha = 0.90f * animBoxAlpha),
                                    topLeft = tl,
                                    size = sz,
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                    style = Stroke(width = 1.6.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }

            // Layer 2: GPU-cached static Quran words + prebuilt rosettes (NEVER redraws during cursor animation!)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { }
            ) {
                for (p in placedTokens) {
                    if (!p.token.isWord) continue
                    val ayahDimmed = settings.spotlightMode && activeAyahKey != null &&
                        activeAyahKey != (p.token.ayah.surahNumber to p.token.ayah.numberInSurah)
                    drawText(
                        textLayoutResult = p.token.measured,
                        color = if (settings.tajweedColours && !ayahDimmed) Color.Unspecified else themeColors.textPrimary,
                        topLeft = Offset(p.x, p.y),
                        alpha = if (ayahDimmed) 0.28f else 1f
                    )
                }
                val strokeW = 1.35.dp.toPx()
                for ((p, rosettePath, numOffset) in prebuiltRosettes) {
                    val ayahDimmed = settings.spotlightMode && activeAyahKey != null &&
                        activeAyahKey != (p.token.ayah.surahNumber to p.token.ayah.numberInSurah)
                    val rosetteColor = if (p.token.isMarked) Color(0xFFD4AF37) else themeColors.accent
                    val rAlpha = if (ayahDimmed) 0.30f else 0.92f
                    drawPath(path = rosettePath, color = rosetteColor.copy(alpha = 0.16f * rAlpha))
                    drawPath(
                        path = rosettePath,
                        color = rosetteColor.copy(alpha = rAlpha),
                        style = Stroke(width = strokeW)
                    )
                    drawText(
                        textLayoutResult = p.token.measured,
                        color = themeColors.textPrimary.copy(alpha = rAlpha),
                        topLeft = numOffset
                    )
                }
            }

            // Layer 3: Hifz masks + missed underlines + Hifz cursor on top
            if (settings.hifzHideMode || missedWordIndices.isNotEmpty()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    if (settings.hifzHideMode && allWordBoxes.isNotEmpty()) {
                        val coverRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        val dottedColor = themeColors.accent.copy(alpha = 0.52f)
                        val dottedStrokeW = 1.6.dp.toPx()
                        val pillFill = themeColors.surfaceElevated
                        val pillStroke = themeColors.accent.copy(alpha = 0.25f)
                        val pillStrokeObj = Stroke(width = 0.8.dp.toPx())
                        val insetX = 2.dp.toPx()
                        val insetY = 1.dp.toPx()
                        val erasePadX = 2.dp.toPx()

                        for ((gIdx, boxes) in allWordBoxes) {
                            val isHidden = gIdx !in revealedHifzIndices
                            val fadeAlpha = if (isHidden) 1f else (revealFadeMap[gIdx] ?: 0f)
                            if (fadeAlpha <= 0.01f) continue

                            for (box in boxes) {
                                val fullTop = if (box.size >= 6) box[4] else box[1]
                                val fullBot = if (box.size >= 6) box[5] else box[3]
                                val eraseLeft = box[0] - erasePadX
                                val eraseW = (box[2] - box[0] + erasePadX * 2f).coerceAtLeast(1f)
                                val eraseH = (fullBot - fullTop).coerceAtLeast(1f)
                                val w = (box[2] - box[0] - insetX * 2f).coerceAtLeast(1f)
                                val h = (box[3] - box[1] - insetY * 2f).coerceAtLeast(1f)
                                val tl = Offset(box[0] + insetX, box[1] + insetY)

                                when (settings.hifzMaskStyle) {
                                    HifzMaskStyle.DOTTED_LINE -> {
                                        drawRect(
                                            color = themeColors.background.copy(alpha = fadeAlpha),
                                            topLeft = Offset(eraseLeft, fullTop),
                                            size = Size(eraseW, eraseH)
                                        )
                                        val y = box[3] - 3.dp.toPx()
                                        drawLine(
                                            color = dottedColor.copy(alpha = dottedColor.alpha * fadeAlpha),
                                            start = Offset(box[0] + 4.dp.toPx(), y),
                                            end = Offset(box[2] - 4.dp.toPx(), y),
                                            strokeWidth = dottedStrokeW,
                                            pathEffect = dash
                                        )
                                    }
                                    HifzMaskStyle.SOFT_PILL -> {
                                        drawRect(
                                            color = themeColors.background.copy(alpha = fadeAlpha),
                                            topLeft = Offset(eraseLeft, fullTop),
                                            size = Size(eraseW, eraseH)
                                        )
                                        drawRoundRect(
                                            color = pillFill.copy(alpha = fadeAlpha),
                                            topLeft = tl,
                                            size = Size(w, h),
                                            cornerRadius = coverRadius
                                        )
                                        drawRoundRect(
                                            color = pillStroke.copy(alpha = pillStroke.alpha * fadeAlpha),
                                            topLeft = tl,
                                            size = Size(w, h),
                                            cornerRadius = coverRadius,
                                            style = pillStrokeObj
                                        )
                                    }
                                    HifzMaskStyle.FAINT_HINT -> {
                                        drawRect(
                                            color = themeColors.background.copy(alpha = 0.85f * fadeAlpha),
                                            topLeft = Offset(eraseLeft, fullTop),
                                            size = Size(eraseW, eraseH)
                                        )
                                    }
                                }
                                if (!isHidden && fadeAlpha > 0.02f) {
                                    drawRoundRect(
                                        color = themeColors.accent.copy(alpha = 0.22f * fadeAlpha),
                                        topLeft = tl,
                                        size = Size(w, h),
                                        cornerRadius = coverRadius
                                    )
                                }
                            }
                        }
                    }

                    if (missedWordIndices.isNotEmpty() && allWordBoxes.isNotEmpty()) {
                        val missDash = PathEffect.dashPathEffect(floatArrayOf(8f, 5f), 0f)
                        val missColor = Color(0xFFE05263).copy(alpha = 0.85f)
                        val missW = 2.dp.toPx()
                        val insetX = 2.dp.toPx()
                        val insetY = 1.dp.toPx()
                        for (mIdx in missedWordIndices) {
                            if (settings.hifzHideMode && mIdx == cursorTargetWordIndex) continue
                            val boxes = allWordBoxes[mIdx] ?: continue
                            for (box in boxes) {
                                val y = box[3] - insetY
                                drawLine(
                                    color = missColor,
                                    start = Offset(box[0] + insetX, y),
                                    end = Offset(box[2] - insetX, y),
                                    strokeWidth = missW,
                                    pathEffect = missDash
                                )
                            }
                        }
                    }

                    if (settings.hifzHideMode && animBoxAlpha > 0.02f && animRight > animLeft && animBottom > animTop) {
                        val fillAlpha = 0.24f * animBoxAlpha
                        val strokeAlpha = 0.88f * animBoxAlpha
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
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                    }
                }
            }
        }
    }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DisplayAndRecitationSheet(
    settings: RecitationSettings,
    qcfFontPackState: QcfFontPackState,
    onDownloadQcfFontPack: () -> Unit,
    onPauseQcfFontPackDownload: () -> Unit,
    onDeleteQcfFontPack: () -> Unit,
    themeColors: ThemeColors,
    strings: AppStrings,
    voicePackStates: Map<String, VoicePackProgress>,
    voicePackDownloadError: String?,
    voiceState: VoiceEngineState,
    voiceEngineDiagnostics: String,
    voiceEngineErrorDetail: String?,
    totalVoicePacksMb: Float,
    onDownloadOrResumeVoicePack: (String) -> Unit,
    onPauseVoicePackDownload: (String) -> Unit,
    onCancelVoicePackDownload: (String) -> Unit,
    onDeleteVoicePack: (String) -> Unit,
    onActivateVoicePack: (String) -> Unit,
    onClearVoicePackError: () -> Unit,
    onTestVoicePack: (String) -> Unit,
    onUpdateSettings: ((RecitationSettings) -> RecitationSettings) -> Unit,
    onResetDefaults: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var showRecitationSubpage by remember { mutableStateOf(false) }
    var showVoicePacksSubpage by remember { mutableStateOf(false) }
    var activeHelpInfo by remember { mutableStateOf<SettingHelpInfo?>(null) }
    val isAr = settings.language == AppLanguage.AR

    if (activeHelpInfo != null) {
        val info = activeHelpInfo!!
        AlertDialog(
            onDismissRequest = { activeHelpInfo = null },
            containerColor = themeColors.surface,
            title = {
                Text(
                    text = info.title,
                    color = themeColors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = info.description,
                        color = themeColors.textPrimary,
                        fontSize = 14.sp,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                    if (!info.impact.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = themeColors.surfaceElevated
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = strings.settingHelpImpactPrefix,
                                    color = themeColors.accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                                Text(
                                    text = info.impact,
                                    color = themeColors.textSecondary,
                                    fontSize = 12.sp,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeHelpInfo = null }) {
                    Text(strings.closeBtnSafe(), color = themeColors.accent, fontFamily = QuraniFonts.uiArabic(context))
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (showVoicePacksSubpage) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = { showVoicePacksSubpage = false }) {
                    Text(
                        text = (if (isAr) "رجوع" else "Back"),
                        color = themeColors.accent,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                }
                Text(
                    text = strings.voicePacksTitle,
                    color = themeColors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                IconButton(onClick = onClose) {
                    Icon(painterResource(R.drawable.ic_close), null, tint = themeColors.textPrimary)
                }
            }
            VoicePacksManagerSection(
                settings = settings,
                themeColors = themeColors,
                strings = strings,
                voicePackStates = voicePackStates,
                voicePackDownloadError = voicePackDownloadError,
                voiceState = voiceState,
                voiceEngineDiagnostics = voiceEngineDiagnostics,
                voiceEngineErrorDetail = voiceEngineErrorDetail,
                totalVoicePacksMb = totalVoicePacksMb,
                onDownloadOrResume = onDownloadOrResumeVoicePack,
                onPause = onPauseVoicePackDownload,
                onCancel = onCancelVoicePackDownload,
                onDelete = onDeleteVoicePack,
                onActivate = onActivateVoicePack,
                onClearError = onClearVoicePackError,
                onTestPack = onTestVoicePack
            )
        } else if (!showRecitationSubpage) {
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
                text = strings.accentColorLabel,
                color = themeColors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontFamily = QuraniFonts.uiArabic(context)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    0xFF2B6CB0L,
                    0xFF1E7E5CL,
                    0xFF0E7490L,
                    0xFF7C3AEDL,
                    0xFFB7791FL,
                    0xFFBE185DL
                ).forEach { argb ->
                    val selected = settings.highlightColorArgb == argb
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) themeColors.textPrimary else themeColors.border,
                                shape = CircleShape
                            )
                            .clickable { onUpdateSettings { it.copy(highlightColorArgb = argb) } }
                    )
                }
            }

            Text(
                text = strings.fontStyleLabel,
                color = themeColors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontFamily = QuraniFonts.uiArabic(context)
            )
            val fontRows = listOf(
                listOf(
                    MushafFontStyle.KFGQPC_HAFS_V30 to strings.fontKfgqpcHafsV30,
                    MushafFontStyle.UTHMANIC_HAFS to strings.fontUthmanic
                ),
                listOf(
                    MushafFontStyle.AMIRI_QURAN to strings.fontAmiri,
                    MushafFontStyle.MADANI_15_QPC to strings.fontMadani15Qpc
                ),
                listOf(
                    MushafFontStyle.MADANI_QCF_V2 to strings.fontMadaniQcfV2
                )
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                fontRows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { (style, label) ->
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
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = themeColors.textPrimary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                        }
                    }
                }
            }

            // Added directly under font selector for easy access to Uthmani & dagger-alif fixes
            SettingSwitchRow(
                title = if (isAr) "ضبط التشكيل المتقدم (OpenType)" else "OpenType Tashkeel Fix",
                subtitle = if (isAr) "يفعّل خصائص kern, liga, mark, mkmk لتحسين موقع الحركات والألف الخنجرية" else "Enables mark/mkmk shaping for accurate diacritics and dagger alif",
                checked = settings.tashkeelFeatureFix,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(tashkeelFeatureFix = c) } }
            )
            SettingSwitchRow(
                title = if (isAr) "تحسين العلامات العثمانية" else "Uthmani Marks Sanitizer",
                subtitle = if (isAr) "يعالج رسم الكلمات التي تتأثر بحذف الألف الخنجرية على أندرويد" else "Sanitizes Uthmani marks affected by HarfBuzz shaping on Android",
                checked = settings.uthmaniMarksFix,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(uthmaniMarksFix = c) } }
            )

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
            val fit15Active = settings.fitMushaf15Lines && settings.readingMode == ReadingMode.READING
            Column(modifier = Modifier.alpha(if (fit15Active) 0.45f else 1f)) {
                SettingSliderRow(
                    label = if (fit15Active) "${strings.arabicSize} (${strings.disabledInFit15Note})" else strings.arabicSize,
                    valueText = "${settings.arabicSizeSp.roundToInt()}",
                    value = settings.arabicSizeSp,
                    range = 14f..42f,
                    themeColors = themeColors,
                    onValueChange = { v ->
                        if (!fit15Active) onUpdateSettings { it.copy(arabicSizeSp = v) }
                    }
                )
            }
            SettingSliderRow(
                label = strings.meaningSize,
                valueText = "${settings.meaningSizeSp.roundToInt()}",
                value = settings.meaningSizeSp,
                range = 11f..22f,
                themeColors = themeColors,
                onValueChange = { v -> onUpdateSettings { it.copy(meaningSizeSp = v) } }
            )
            Column(modifier = Modifier.alpha(if (fit15Active) 0.45f else 1f)) {
                SettingSliderRow(
                    label = if (fit15Active) "${strings.lineSpacing} (${strings.disabledInFit15Note})" else strings.lineSpacing,
                    valueText = "${(settings.lineSpacingMultiplier * 10).roundToInt() / 10f}x",
                    value = settings.lineSpacingMultiplier,
                    range = 1.25f..2.5f,
                    themeColors = themeColors,
                    onValueChange = { v ->
                        if (!fit15Active) onUpdateSettings { it.copy(lineSpacingMultiplier = v) }
                    }
                )
            }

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

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = themeColors.surfaceElevated
            ) {
                Text(
                    text = strings.longPressHelpHint,
                    color = themeColors.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = QuraniFonts.uiArabic(context),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            var secTrackingExpanded by remember { mutableStateOf(true) }
            var secHifzExpanded by remember { mutableStateOf(false) }
            var secRecExpanded by remember { mutableStateOf(false) }
            var secDisplayExpanded by remember { mutableStateOf(false) }
            var secAudioExpanded by remember { mutableStateOf(false) }

            // 1. Voice Tracking & AI
            SettingsSectionHeader(
                title = strings.settingsSectionTracking,
                themeColors = themeColors,
                isExpanded = secTrackingExpanded,
                onToggleExpand = { secTrackingExpanded = !secTrackingExpanded }
            )
            if (secTrackingExpanded) {

            // Verification Level (Words Only / Balanced / Tajweed)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {},
                        onLongClick = {
                            activeHelpInfo = SettingHelpInfo(
                                title = strings.verificationLevelLabel,
                                description = if (isAr)
                                    "يحدد دقة مطابقة التلاوة: (ميسّر) يركز على صحة الكلمة فقط ويتساهل مع تقارب الحروف والأحكام؛ (متوازن) يجمع بين دقة الكلمة والتسامح في الإخفاء والإدغام؛ (أحكام ومخارج) يشدد المطابقة دون تساهل."
                                else
                                    "Controls speech matching strictness: Lenient focuses on word correctness only; Balanced tolerates Tajweed merges; Strict requires tight letter accuracy.",
                                impact = if (isAr)
                                    "يعدل تلقائياً حساسية المطابقة والتسامح الصوتي، ويعمل جنباً إلى جنب مع شريط الحساسية."
                                else
                                    "Automatically tunes matching threshold and phonetic tolerance alongside the Sensitivity slider."
                            )
                        }
                    ),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = strings.verificationLevelLabel,
                    color = themeColors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(themeColors.surfaceElevated)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        VerificationLevel.LENIENT_WORDS to strings.verificationLenient,
                        VerificationLevel.BALANCED to strings.verificationBalanced,
                        VerificationLevel.STRICT_TAJWEED to strings.verificationStrict
                    ).forEach { (lvl, lbl) ->
                        val sel = settings.verificationLevel == lvl
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) themeColors.accent else Color.Transparent)
                                .clickable { onUpdateSettings { it.copy(verificationLevel = lvl) } }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lbl,
                                color = if (sel) Color.White else themeColors.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        }
                    }
                }
            }

            // Recitation Pace (Fast Hadr / Balanced / Slow Tartil)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {},
                        onLongClick = {
                            activeHelpInfo = SettingHelpInfo(
                                title = strings.recitationPaceLabel,
                                description = if (isAr)
                                    "يضبط طول نافذة الاستماع وسرعة التحليل: (سريعة/حدر) يحدّث كل 190ms لملاحقة القراءة السريعة؛ (متوازنة) للقراءة العادية؛ (بطيئة/مدود) يمدد النافذة إلى 2.25 ثانية حتى لا تنقطع المدود الطويلة."
                                else
                                    "Tunes audio window size and decode cadence for Fast (Hadr), Balanced, or Slow (Tartil & long Madd) recitation.",
                                impact = if (isAr)
                                    "يعمل مع خيار «استجابة فائقة للكلام» لضبط سرعة التقاط الكلمات."
                                else
                                    "Works together with Ultra-Fast Speech Response to tune recognition cadence."
                            )
                        }
                    ),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = strings.recitationPaceLabel,
                    color = themeColors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(themeColors.surfaceElevated)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        RecitationPace.FAST_HADR to strings.paceFast,
                        RecitationPace.BALANCED to strings.paceBalanced,
                        RecitationPace.SLOW_TARTIL to strings.paceSlow
                    ).forEach { (pace, lbl) ->
                        val sel = settings.recitationPace == pace
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) themeColors.accent else Color.Transparent)
                                .clickable { onUpdateSettings { it.copy(recitationPace = pace) } }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lbl,
                                color = if (sel) Color.White else themeColors.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        }
                    }
                }
            }
            SettingSwitchRow(
                title = strings.followMyRecitation,
                subtitle = strings.followMyRecitationDesc,
                checked = settings.followRecitation,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(followRecitation = c) } },
                onLongPressHelp = {
                    activeHelpInfo = SettingHelpInfo(
                        title = strings.followMyRecitation,
                        description = if (isAr) "يقلب صفحات المصحف ويمرر النص تلقائياً أثناء قراءتك للبقاء على السطر النشط." else strings.followMyRecitationDesc,
                        impact = if (isAr) "يعتمد على تفعيل «التمرير التلقائي» في قسم الصوت والتمرير." else "Works with Auto-Scroll enabled in Audio & Scrolling."
                    )
                }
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
                onCheckedChange = { c -> onUpdateSettings { it.copy(lockSurahNoJump = c) } },
                onLongPressHelp = {
                    activeHelpInfo = SettingHelpInfo(
                        title = strings.lockSurahNoJump,
                        description = if (isAr) "يقفل التتبع الصوتي يدوياً داخل السورة الحالية فلا ينتقل لسورة أخرى أبداً عند تشابه الآيات." else strings.lockSurahNoJumpDesc,
                        impact = if (isAr) "يعطّل القفز بين السور ويتجاوز خيار «القفل التلقائي» أثناء التلاوة." else "Overrides Auto-Lock Surah and disables cross-surah jumps."
                    )
                }
            )
            SettingSwitchRow(
                title = strings.stayInAyahContextLabel,
                subtitle = strings.stayInAyahContextDesc,
                checked = settings.stayInAyahContext,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(stayInAyahContext = c) } },
                onLongPressHelp = {
                    activeHelpInfo = SettingHelpInfo(
                        title = strings.stayInAyahContextLabel,
                        description = strings.stayInAyahContextDesc,
                        impact = if (isAr) "يعمل في كل من التسميع الغيبي والقراءة العادية لمنع الانتقال المفاجئ عند تشابه الكلمات داخل الصفحة. أوقفه فقط إذا أردت القفز الحر لآية أخرى بالصوت." else "Keeps cursor strictly sequential in both Reading and Hifz modes. Turn off only if you want free voice jumping across ayahs on the page."
                    )
                }
            )
            SettingSwitchRow(
                title = if (isAr) "الرجوع التلقائي عند الإعادة" else "Smart Backtrack",
                subtitle = if (isAr) "يرجع المؤشر تلقائياً إذا عدت لتصحيح كلمة داخل نفس الآية دون احتساب خطأ" else "Rewinds cursor inside the same ayah when you repeat 2 words to self-correct",
                checked = settings.smartBacktrackEnabled,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(smartBacktrackEnabled = c) } },
                onLongPressHelp = {
                    activeHelpInfo = SettingHelpInfo(
                        title = if (isAr) "الرجوع التلقائي عند الإعادة" else "Smart Backtrack",
                        description = if (isAr) "يعمل فقط عند عدم تقدم المؤشر للأمام، ويشترط تطابق كلمتين متتاليتين داخل نفس الآية (بحد أقصى 10 كلمات للخلف) لضمان السرعة وعدم الرجوع بالغلط." else "Runs only when forward match does not advance; requires 2 consecutive words within 10 words back in the same ayah.",
                        impact = if (isAr) "يتوقف تلقائياً في وضع التسميع الصارم. أوقفه إذا كانت الآية تحتوي عبارات مكررة متشابهة جداً." else "Automatically paused in Strict Hifz mode. Turn off for ayahs with highly repeated phrases."
                    )
                }
            )
            Text(
                text = if (isAr) "تغيير هذا الخيار قد يسبب قفزات أثناء التلاوة إن لم يكن مناسباً لسرعتك." else "Changing this option may cause cursor jumps if it does not match your pace.",
                color = Color(0xFFB45309),
                fontSize = 11.sp,
                fontFamily = QuraniFonts.uiArabic(context),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isAr) "أوضاع قراءة جاهزة (بنقرة واحدة)" else "Quick Reading Presets",
                    color = themeColors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                val activePreset = remember(
                    settings.wordTrackingMode,
                    settings.verificationLevel,
                    settings.recitationPace,
                    settings.hifzErrorPolicy,
                    settings.strictHifzMode
                ) {
                    when {
                        settings.wordTrackingMode == WordTrackingMode.FORWARD_PRIORITY &&
                            settings.recitationPace == RecitationPace.FAST_HADR &&
                            settings.verificationLevel == VerificationLevel.LENIENT_WORDS &&
                            settings.hifzErrorPolicy == HifzErrorPolicy.FREE_FLOW -> ReadingPreset.FAST_HADR
                        settings.wordTrackingMode == WordTrackingMode.WORD_BY_WORD &&
                            settings.strictHifzMode &&
                            settings.hifzErrorPolicy == HifzErrorPolicy.STRICT_HOLD -> ReadingPreset.STRICT_HIFZ
                        settings.wordTrackingMode == WordTrackingMode.FREE &&
                            settings.hifzErrorPolicy == HifzErrorPolicy.AUTO_SKIP -> ReadingPreset.FREE_FOLLOW
                        settings.wordTrackingMode == WordTrackingMode.WORD_BY_WORD &&
                            settings.verificationLevel == VerificationLevel.LENIENT_WORDS &&
                            settings.hifzErrorPolicy == HifzErrorPolicy.STRICT_HOLD -> ReadingPreset.TEACHING
                        settings.wordTrackingMode == WordTrackingMode.FORWARD_PRIORITY &&
                            settings.recitationPace == RecitationPace.BALANCED &&
                            settings.verificationLevel == VerificationLevel.BALANCED &&
                            settings.hifzErrorPolicy == HifzErrorPolicy.ACCURATE_COUNT -> ReadingPreset.BALANCED
                        else -> null
                    }
                }
                val customPresetPrefs = remember { context.getSharedPreferences("qurani_custom_preset", android.content.Context.MODE_PRIVATE) }
                var customPresetTick by remember { mutableIntStateOf(0) }
                val hasCustomPreset = remember(customPresetTick) {
                    customPresetPrefs.getBoolean("saved", false)
                }
                val presets = buildList {
                    add(ReadingPreset.FAST_HADR to (if (isAr) "ورد سريع" else "Fast Hadr"))
                    add(ReadingPreset.BALANCED to (if (isAr) "تلاوة متوازنة" else "Balanced"))
                    add(ReadingPreset.STRICT_HIFZ to (if (isAr) "اختبار حفظ" else "Strict Hifz"))
                    add(ReadingPreset.FREE_FOLLOW to (if (isAr) "متابعة حرة" else "Free Follow"))
                    add(ReadingPreset.TEACHING to (if (isAr) "تلقين" else "Teaching"))
                    if (hasCustomPreset) {
                        add(ReadingPreset.CUSTOM to (if (isAr) "مخصص" else "Custom"))
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { (preset, label) ->
                        val selected = activePreset == preset
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) themeColors.accent else themeColors.surfaceElevated,
                            modifier = Modifier
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) themeColors.accent else themeColors.border,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    onUpdateSettings { s ->
                                        when (preset) {
                                            ReadingPreset.FAST_HADR -> s.copy(
                                                recitationPace = RecitationPace.FAST_HADR,
                                                wordTrackingMode = WordTrackingMode.FORWARD_PRIORITY,
                                                verificationLevel = VerificationLevel.LENIENT_WORDS,
                                                hifzErrorPolicy = HifzErrorPolicy.FREE_FLOW,
                                                trackingSensitivity = 0.55f,
                                                stayInAyahContext = true,
                                                prioritizeForwardProgress = true,
                                                autoSkipMinorMistakes = true,
                                                strictHifzMode = false
                                            )
                                            ReadingPreset.BALANCED -> s.copy(
                                                recitationPace = RecitationPace.BALANCED,
                                                wordTrackingMode = WordTrackingMode.FORWARD_PRIORITY,
                                                verificationLevel = VerificationLevel.BALANCED,
                                                hifzErrorPolicy = HifzErrorPolicy.ACCURATE_COUNT,
                                                trackingSensitivity = 0.62f,
                                                stayInAyahContext = true,
                                                prioritizeForwardProgress = true,
                                                autoSkipMinorMistakes = true,
                                                strictHifzMode = false
                                            )
                                            ReadingPreset.STRICT_HIFZ -> s.copy(
                                                recitationPace = RecitationPace.SLOW_TARTIL,
                                                wordTrackingMode = WordTrackingMode.WORD_BY_WORD,
                                                verificationLevel = VerificationLevel.STRICT_TAJWEED,
                                                hifzErrorPolicy = HifzErrorPolicy.STRICT_HOLD,
                                                trackingSensitivity = 0.70f,
                                                stayInAyahContext = true,
                                                prioritizeForwardProgress = true,
                                                autoSkipMinorMistakes = false,
                                                strictHifzMode = true,
                                                hifzHideMode = true
                                            )
                                            ReadingPreset.FREE_FOLLOW -> s.copy(
                                                recitationPace = RecitationPace.FAST_HADR,
                                                wordTrackingMode = WordTrackingMode.FREE,
                                                verificationLevel = VerificationLevel.LENIENT_WORDS,
                                                hifzErrorPolicy = HifzErrorPolicy.AUTO_SKIP,
                                                trackingSensitivity = 0.52f,
                                                stayInAyahContext = false,
                                                prioritizeForwardProgress = false,
                                                autoSkipMinorMistakes = true,
                                                strictHifzMode = false
                                            )
                                            ReadingPreset.CUSTOM -> s.copy(
                                                recitationPace = runCatching { RecitationPace.valueOf(customPresetPrefs.getString("pace", s.recitationPace.name) ?: s.recitationPace.name) }.getOrDefault(s.recitationPace),
                                                wordTrackingMode = runCatching { WordTrackingMode.valueOf(customPresetPrefs.getString("mode", s.wordTrackingMode.name) ?: s.wordTrackingMode.name) }.getOrDefault(s.wordTrackingMode),
                                                verificationLevel = runCatching { VerificationLevel.valueOf(customPresetPrefs.getString("ver", s.verificationLevel.name) ?: s.verificationLevel.name) }.getOrDefault(s.verificationLevel),
                                                hifzErrorPolicy = runCatching { HifzErrorPolicy.valueOf(customPresetPrefs.getString("policy", s.hifzErrorPolicy.name) ?: s.hifzErrorPolicy.name) }.getOrDefault(s.hifzErrorPolicy),
                                                strictHifzMode = customPresetPrefs.getBoolean("strict", s.strictHifzMode),
                                                hifzHideMode = customPresetPrefs.getBoolean("hide", s.hifzHideMode),
                                                followRecitation = customPresetPrefs.getBoolean("follow", s.followRecitation),
                                                errorAlertEnabled = customPresetPrefs.getBoolean("alert", s.errorAlertEnabled),
                                                errorHapticEnabled = customPresetPrefs.getBoolean("haptic", s.errorHapticEnabled),
                                                trackingSensitivity = customPresetPrefs.getFloat("sens", s.trackingSensitivity)
                                            )
                                            ReadingPreset.TEACHING -> s.copy(
                                                recitationPace = RecitationPace.SLOW_TARTIL,
                                                wordTrackingMode = WordTrackingMode.WORD_BY_WORD,
                                                verificationLevel = VerificationLevel.LENIENT_WORDS,
                                                hifzErrorPolicy = HifzErrorPolicy.STRICT_HOLD,
                                                trackingSensitivity = 0.58f,
                                                stayInAyahContext = true,
                                                prioritizeForwardProgress = true,
                                                autoSkipMinorMistakes = false,
                                                strictHifzMode = false
                                            )
                                        }
                                    }
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color.White else themeColors.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontFamily = QuraniFonts.uiArabic(context),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isAr) "حفظ الإعدادات الحالية كوضع مخصص" else "Save current as Custom Preset",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = themeColors.accent,
                        fontFamily = QuraniFonts.uiArabic(context),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(themeColors.accent.copy(alpha = 0.14f))
                            .clickable {
                                customPresetPrefs.edit()
                                    .putBoolean("saved", true)
                                    .putString("pace", settings.recitationPace.name)
                                    .putString("mode", settings.wordTrackingMode.name)
                                    .putString("ver", settings.verificationLevel.name)
                                    .putString("policy", settings.hifzErrorPolicy.name)
                                    .putBoolean("strict", settings.strictHifzMode)
                                    .putBoolean("hide", settings.hifzHideMode)
                                    .putBoolean("follow", settings.followRecitation)
                                    .putBoolean("alert", settings.errorAlertEnabled)
                                    .putBoolean("haptic", settings.errorHapticEnabled)
                                    .putFloat("sens", settings.trackingSensitivity)
                                    .apply()
                                customPresetTick += 1
                                android.widget.Toast.makeText(
                                    context,
                                    if (isAr) "تم حفظ وضع القراءة المخصص" else "Custom preset saved",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                    if (hasCustomPreset) {
                        Text(
                            text = if (isAr) "حذف المخصص" else "Delete",
                            fontSize = 11.sp,
                            color = Color(0xFFE05263),
                            fontFamily = QuraniFonts.uiArabic(context),
                            modifier = Modifier
                                .clickable {
                                    customPresetPrefs.edit().clear().apply()
                                    customPresetTick += 1
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isAr) "نمط تتبع الكلمات" else "Word Tracking Mode",
                    color = themeColors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val modes = listOf(
                        WordTrackingMode.WORD_BY_WORD to (if (isAr) "كلمة بكلمة" else "Word-by-word"),
                        WordTrackingMode.FORWARD_PRIORITY to (if (isAr) "أولوية التقدم" else "Forward"),
                        WordTrackingMode.FREE to (if (isAr) "إيقاف (حر)" else "Off (Free)")
                    )
                    modes.forEach { (mode, label) ->
                        val selected = settings.wordTrackingMode == mode
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) themeColors.accent else themeColors.surfaceElevated,
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) themeColors.accent else themeColors.border,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    onUpdateSettings {
                                        it.copy(
                                            wordTrackingMode = mode,
                                            prioritizeForwardProgress = mode != WordTrackingMode.FREE,
                                            stayInAyahContext = when (mode) {
                                                WordTrackingMode.WORD_BY_WORD -> true
                                                WordTrackingMode.FREE -> false
                                                WordTrackingMode.FORWARD_PRIORITY -> it.stayInAyahContext
                                            }
                                        )
                                    }
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color.White else themeColors.textPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontFamily = QuraniFonts.uiArabic(context),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            Column(modifier = Modifier.alpha(if (settings.lockSurahNoJump) 0.45f else 1f)) {
                SettingSwitchRow(
                    title = strings.autoLockSurahLabel,
                    subtitle = strings.autoLockSurahDesc,
                    checked = settings.autoLockSurahEnabled && !settings.lockSurahNoJump,
                    themeColors = themeColors,
                    onCheckedChange = { c ->
                        if (!settings.lockSurahNoJump) onUpdateSettings { it.copy(autoLockSurahEnabled = c) }
                    }
                )
                Text(
                    text = if (isAr) "إيقافه قد يسمح بانتقال مفاجئ لسورة أخرى عند تشابه الآيات." else "Disabling may allow unintended jumps to another surah on similar ayahs.",
                    color = Color(0xFFB45309),
                    fontSize = 11.sp,
                    fontFamily = QuraniFonts.uiArabic(context),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            SettingSwitchRow(
                title = strings.autoAdvanceSurahEndLabel,
                subtitle = strings.autoAdvanceSurahEndDesc,
                checked = settings.autoAdvanceOnSurahEnd,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(autoAdvanceOnSurahEnd = c) } }
            )
            SettingSliderRow(
                label = strings.sensitivity,
                valueText = "${(settings.trackingSensitivity * 100).roundToInt()}%",
                value = settings.trackingSensitivity,
                range = 0.45f..0.88f,
                themeColors = themeColors,
                onValueChange = { v -> onUpdateSettings { it.copy(trackingSensitivity = v) } }
            )
            Text(
                text = if (isAr) "رفعها أو خفضها كثيراً قد يسبب قفزات أو توقف التتبع. القيمة الموصى بها: 62%." else "Setting this too high or low may cause jumps or stalls. Recommended: 62%.",
                color = Color(0xFFB45309),
                fontSize = 11.sp,
                fontFamily = QuraniFonts.uiArabic(context),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            SettingSwitchRow(
                title = strings.maddHintsLabel,
                subtitle = strings.maddHintsDesc,
                checked = settings.maddDurationHintsEnabled,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(maddDurationHintsEnabled = c) } },
                onLongPressHelp = {
                    activeHelpInfo = SettingHelpInfo(
                        title = strings.maddHintsLabel,
                        description = strings.maddHintsDesc,
                        impact = if (isAr) "لا يستهلك بطارية أو معالج إضافي لأنه يقرأ التوقيت من نفس مخرجات المحرك." else "Reads CTC timestamps from the active recognizer with zero extra CPU cost."
                    )
                }
            )
            SettingSwitchRow(
                title = strings.floatingMicLabel,
                subtitle = strings.floatingMicDesc,
                checked = settings.floatingMicInFullscreen,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(floatingMicInFullscreen = c) } }
            )
            if (settings.floatingMicInFullscreen) {
                SettingSwitchRow(
                    title = strings.floatingMicDraggableLabel,
                    subtitle = strings.floatingMicDraggableDesc,
                    checked = settings.floatingMicDraggable,
                    themeColors = themeColors,
                    onCheckedChange = { c -> onUpdateSettings { it.copy(floatingMicDraggable = c) } }
                )
            }

            // Dedicated button to open Voice Packs Manager Subpage
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = themeColors.surfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, themeColors.accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    .clickable { showVoicePacksSubpage = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.manageVoicePacksBtn,
                            color = themeColors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                        Text(
                            text = strings.voicePacksSubtitle,
                            color = themeColors.textSecondary,
                            fontSize = 11.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }
                    Text(
                        text = if (isAr) "‹" else "›",
                        color = themeColors.accent,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            HorizontalDivider(color = themeColors.border)

            }
            // 2. Hifz & Tajweed
            SettingsSectionHeader(
                title = strings.settingsSectionHifz,
                themeColors = themeColors,
                isExpanded = secHifzExpanded,
                onToggleExpand = { secHifzExpanded = !secHifzExpanded }
            )
            if (secHifzExpanded) {
            SettingSwitchRow(
                title = strings.hifzHideMode,
                subtitle = strings.hifzHideModeDesc,
                checked = settings.hifzHideMode,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(hifzHideMode = c) } }
            )
            // Hifz Mask Style selector (3 styles)
            Text(
                text = strings.hifzMaskStyleLabel,
                color = themeColors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = QuraniFonts.uiArabic(context)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    HifzMaskStyle.DOTTED_LINE to strings.hifzMaskDotted,
                    HifzMaskStyle.SOFT_PILL to strings.hifzMaskPill,
                    HifzMaskStyle.FAINT_HINT to strings.hifzMaskFaint
                ).forEach { (style, label) ->
                    val selected = settings.hifzMaskStyle == style
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) themeColors.accent.copy(alpha = 0.16f) else themeColors.surfaceElevated)
                            .border(
                                width = if (selected) 1.6.dp else 1.dp,
                                color = if (selected) themeColors.accent else themeColors.border,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onUpdateSettings { it.copy(hifzMaskStyle = style) } }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) themeColors.accent else themeColors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }
                }
            }

            SettingSwitchRow(
                title = strings.hifzRevealAnimLabel,
                subtitle = strings.hifzRevealAnimDesc,
                checked = settings.hifzRevealAnimationEnabled,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(hifzRevealAnimationEnabled = c) } }
            )
            if (settings.hifzRevealAnimationEnabled) {
                val revealEffects = listOf(
                    HifzRevealEffect.FADE to (if (isAr) "تلاشي ناعم" else "Soft Fade"),
                    HifzRevealEffect.SOFT_GLOW to (if (isAr) "إشراقة لطيفة" else "Soft Glow"),
                    HifzRevealEffect.SOFT_SLIDE to (if (isAr) "انزلاق خفيف" else "Soft Slide"),
                    HifzRevealEffect.INSTANT to (if (isAr) "فوري" else "Instant")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    revealEffects.forEach { (eff, label) ->
                        val selected = settings.hifzRevealEffect == eff
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) themeColors.accent else themeColors.surfaceElevated,
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) themeColors.accent else themeColors.border,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    onUpdateSettings { it.copy(hifzRevealEffect = eff) }
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color.White else themeColors.textPrimary,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontFamily = QuraniFonts.uiArabic(context),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            SettingSwitchRow(
                title = if (isAr) "تلميح أول حرف فقط" else "First-Letter Hint Only",
                subtitle = if (isAr) "عند الضغط على «تلميح» بالتسميع الغيبي يظهر أول حرف فقط أولاً، وبالضغط الثاني تنكشف الكلمة كاملة" else "First tap shows only the first letter; second tap reveals the full word",
                checked = settings.hintFirstLetterOnly,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(hintFirstLetterOnly = c) } }
            )
            SettingSwitchRow(
                title = if (isAr) "حماية ضد المتشابهات (بدون قفل السورة)" else "Mutashabihat Guard",
                subtitle = if (isAr) "يشترط تطابق 3 كلمات متتالية قبل أي رجوع أو قفز لعبارة متشابهة حتى لو لم تكن السورة مقفلة" else "Requires 3 consecutive matching words before jumping or backtracking to a similar phrase",
                checked = settings.mutashabihatStrictGuard,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(mutashabihatStrictGuard = c) } }
            )
            SettingSwitchRow(
                title = if (isAr) "تلميح أول كلمة بالصفحة التالية" else "Next-Page First-Word Hint",
                subtitle = if (isAr) "يعرض تلميحاً خفيفاً بأول كلمة في الصفحة التالية أثناء التسميع الغيبي لتسهيل الربط" else "Shows a subtle hint of the next page's first word during Hifz recitation",
                checked = settings.showNextPageHintInHifz,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(showNextPageHintInHifz = c) } }
            )
            }
            HorizontalDivider(color = themeColors.border)
            SettingsSectionHeader(
                title = if (isAr) "التسجيل الصوتي والميزات الذكية" else "Recording & Smart Features",
                themeColors = themeColors,
                isExpanded = secRecExpanded,
                onToggleExpand = { secRecExpanded = !secRecExpanded }
            )
            if (secRecExpanded) {
            SettingSwitchRow(
                title = if (isAr) "تسجيل جلسات التسميع (AAC خفيف)" else "Record Recitation Sessions (AAC)",
                subtitle = if (isAr) "يحفظ صوت التسميع بجودة نقية وحجم صغير (~25MB/ساعة) مع ختم توقيت الأخطاء" else "Saves recitation audio (~25MB/hr) with mistake timestamps",
                checked = settings.recordRecitationAudioEnabled,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(recordRecitationAudioEnabled = c) } }
            )
            if (settings.recordRecitationAudioEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(7 to (if (isAr) "7 أيام" else "7d"), 14 to (if (isAr) "14 يوم" else "14d"), 30 to (if (isAr) "30 يوم" else "30d"), 0 to (if (isAr) "أبداً" else "Never")).forEach { (days, lbl) ->
                        val sel = settings.recordingAutoDeleteDays == days
                        Text(
                            text = lbl,
                            fontSize = 11.5.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            color = if (sel) Color.White else themeColors.textPrimary,
                            fontFamily = QuraniFonts.uiArabic(context),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) themeColors.accent else themeColors.surfaceElevated)
                                .clickable { onUpdateSettings { it.copy(recordingAutoDeleteDays = days) } }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            SettingSwitchRow(
                title = if (isAr) "علامات مواضع السجدة" else "Sajdah Tilawah Badges",
                subtitle = if (isAr) "يظهر شارة خفيفة على الآيات الـ15 التي فيها سجدة تلاوة" else "Shows a subtle badge on the 15 prostration ayahs",
                checked = settings.showSajdahMarks,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(showSajdahMarks = c) } }
            )
            SettingSwitchRow(
                title = if (isAr) "شريط تقدم الختمة الهادئ" else "Quiet Khatmah Progress Line",
                subtitle = if (isAr) "خط ذهبي رفيع أعلى المصحف يوضّح تقدمك في القرآن" else "Thin golden line at top of Mushaf showing progress",
                checked = settings.showKhatmahTopProgressBar,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(showKhatmahTopProgressBar = c) } }
            )
            SettingSwitchRow(
                title = if (isAr) "وضع القراءة الهادئة (صوت خفيف)" else "Quiet Voice Mode",
                subtitle = if (isAr) "يخفض عتبة الكلام ويشغّل رفع كسب خفيف (Soft AGC) لاستيعاب الصوت المنخفض" else "Lowers gate & applies gentle Soft AGC for soft recitation",
                checked = settings.quietVoiceModeEnabled,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(quietVoiceModeEnabled = c) } }
            )
            SettingSwitchRow(
                title = if (isAr) "فلتر الصوت البشري المتقدم (Silero VAD)" else "Advanced Human-Voice Filter (Silero VAD)",
                subtitle = if (isAr) "يمنع الهلوسة والمشي أثناء السكوت (يستخدم Silero ONNX عند توفره مع فلتر محلي ذكي)" else "Prevents silence hallucinations using Silero ONNX or local ZCR gate",
                checked = settings.sileroVadEnabled,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(sileroVadEnabled = c) } }
            )
            SettingSwitchRow(
                title = if (isAr) "معايرة تلقائية لحساسية الميكروفون" else "Auto-Calibrate Mic Sensitivity",
                subtitle = if (isAr) "يقيس ضوضاء المكان تلقائياً عند بدء التسميع لضبط الحساسية" else "Adapts mic sensitivity to ambient room noise",
                checked = settings.autoCalibrateMicSensitivity,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(autoCalibrateMicSensitivity = c) } }
            )
            SettingSwitchRow(
                title = if (isAr) "اهتزاز خفيف عند تنبيه الخطأ" else "Haptic Alert on Mistakes",
                subtitle = if (isAr) "اهتزاز لطيف متدرج للتنبيه عند التعثر أثناء التسميع الغيبي" else "Gentle vibration cue when a word mismatch occurs",
                checked = settings.errorHapticEnabled,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(errorHapticEnabled = c) } }
            )

            // 3-option Hifz Error Policy (Free Flow / Strict Hold / Auto-Skip)
            Text(
                text = strings.hifzErrorPolicyLabel,
                color = themeColors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = QuraniFonts.uiArabic(context)
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    listOf(
                        HifzErrorPolicy.FREE_FLOW to strings.hifzPolicyFreeFlow,
                        HifzErrorPolicy.ACCURATE_COUNT to strings.hifzPolicyAccurate
                    ),
                    listOf(
                        HifzErrorPolicy.STRICT_HOLD to strings.hifzPolicyStrict,
                        HifzErrorPolicy.AUTO_SKIP to strings.hifzPolicyAutoSkip
                    ),
                    listOf(
                        HifzErrorPolicy.STRICT_HOLD_BACKTRACK to (if (isAr) "صارم مع الرجوع التلقائي" else "Strict + Backtrack")
                    )
                ).forEach { pairRow ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pairRow.forEach { (policyOpt, label) ->
                            val selected = settings.hifzErrorPolicy == policyOpt
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) themeColors.accent else themeColors.surfaceElevated)
                                    .border(
                                        width = if (selected) 1.6.dp else 1.dp,
                                        color = if (selected) themeColors.accent else themeColors.border,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        onUpdateSettings {
                                            it.copy(
                                                hifzErrorPolicy = policyOpt,
                                                strictHifzMode = policyOpt == HifzErrorPolicy.STRICT_HOLD || policyOpt == HifzErrorPolicy.STRICT_HOLD_BACKTRACK,
                                                autoSkipMinorMistakes = policyOpt == HifzErrorPolicy.AUTO_SKIP
                                            )
                                        }
                                    }
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color.White else themeColors.textPrimary,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                        }
                    }
                }
            }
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

            }
            // 3. Screen & Layout
            SettingsSectionHeader(
                title = strings.settingsSectionDisplayScreen,
                themeColors = themeColors,
                isExpanded = secDisplayExpanded,
                onToggleExpand = { secDisplayExpanded = !secDisplayExpanded }
            )
            if (secDisplayExpanded) {
            Text(
                text = strings.pageTransitionLabel,
                color = themeColors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = QuraniFonts.uiArabic(context)
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    listOf(
                        PageTransitionStyle.BOOK_CURL to strings.transBookCurl,
                        PageTransitionStyle.DEPTH_FADE to strings.transDepthFade,
                        PageTransitionStyle.CARD_STACK to strings.transCardStack,
                        PageTransitionStyle.SNAPPY_SLIDE to strings.transSnappySlide,
                        PageTransitionStyle.INSTANT to strings.transInstant
                    )
                ) { (style, label) ->
                    val selected = settings.pageTransitionStyle == style
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) themeColors.accent.copy(alpha = 0.16f) else themeColors.surfaceElevated)
                            .border(
                                width = if (selected) 1.6.dp else 1.dp,
                                color = if (selected) themeColors.accent else themeColors.border,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onUpdateSettings { it.copy(pageTransitionStyle = style) } }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) themeColors.accent else themeColors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }
                }
            }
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
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .clip(RoundedCornerShape(14.dp))
                        .background(themeColors.surfaceElevated)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        ReadingCursorStyle.GLOW to strings.cursorGlow,
                        ReadingCursorStyle.GLASS to strings.cursorGlass,
                        ReadingCursorStyle.LIQUID_GLASS to (if (isAr) "زجاج سائل" else "Liquid Glass"),
                        ReadingCursorStyle.BUBBLE to (if (isAr) "فقاعة" else "Bubble"),
                        ReadingCursorStyle.UNDERLINE to (if (isAr) "خط سفلي" else "Underline"),
                        ReadingCursorStyle.FRAME to (if (isAr) "إطار ذهبي" else "Gold Frame")
                    ).forEach { (style, label) ->
                        val selected = settings.cursorStyle == style
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) themeColors.accent else Color.Transparent)
                                .clickable { onUpdateSettings { it.copy(cursorStyle = style) } }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (selected) Color.White else themeColors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontFamily = QuraniFonts.uiArabic(context),
                                maxLines = 1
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
                title = strings.arabicPageHeadings,
                subtitle = strings.arabicPageHeadingsDesc,
                checked = settings.arabicPageHeadings,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(arabicPageHeadings = c) } }
            )
            SettingSwitchRow(
                title = strings.doubleTapFullscreenLabel,
                subtitle = strings.doubleTapFullscreenDesc,
                checked = settings.doubleTapFullscreenEnabled,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(doubleTapFullscreenEnabled = c) } },
                onLongPressHelp = {
                    activeHelpInfo = SettingHelpInfo(
                        title = strings.doubleTapFullscreenLabel,
                        description = if (isAr) "يتيح لك الضغط مرتين سريعاً في أي مكان بالصفحة لإخفاء كل الأشرطة والأزرار والعودة إليها بضغطتين." else strings.doubleTapFullscreenDesc,
                        impact = null
                    )
                }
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

            }
            // 4. Audio & Scrolling
            SettingsSectionHeader(
                title = strings.settingsSectionAudioScroll,
                themeColors = themeColors,
                isExpanded = secAudioExpanded,
                onToggleExpand = { secAudioExpanded = !secAudioExpanded }
            )
            if (secAudioExpanded) {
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
            }
            HorizontalDivider(color = themeColors.border)
            var devTapCount by remember { mutableIntStateOf(0) }
            var showDevOptionsDialog by remember { mutableStateOf(false) }
            OutlinedButton(
                onClick = {
                    val nextTaps = devTapCount + 1
                    if (nextTaps >= 8) {
                        devTapCount = 0
                        showDevOptionsDialog = true
                    } else {
                        devTapCount = nextTaps
                        val remaining = 8 - nextTaps
                        android.widget.Toast.makeText(
                            context,
                            if (isAr) "تبقى $remaining ضغطات لفتح خيارات المطور" else "$remaining taps left to open Developer Options",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isAr) "خيارات المطور" else "Developer Options",
                    color = themeColors.textSecondary,
                    fontWeight = FontWeight.Medium,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
            }
            if (showDevOptionsDialog) {
                AlertDialog(
                    onDismissRequest = { showDevOptionsDialog = false },
                    title = {
                        Text(
                            text = if (isAr) "خيارات المطور" else "Developer Options",
                            fontWeight = FontWeight.Bold,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    },
                    text = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.verticalScroll(rememberScrollState())
                        ) {
                            Surface(
                                color = Color(0xFFFFF3CD),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isAr) "تنبيه: العبث في هذه الإعدادات قد يسبب مشاكل في التجربة العامة للتطبيق." else "Warning: Changing these settings may affect the overall app experience.",
                                    color = Color(0xFF856404),
                                    fontSize = 12.sp,
                                    fontFamily = QuraniFonts.uiArabic(context),
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            SettingSwitchRow(
                                title = if (isAr) "ضبط التشكيل OpenType" else "OpenType Tashkeel Fix",
                                subtitle = null,
                                checked = settings.tashkeelFeatureFix,
                                themeColors = themeColors,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(tashkeelFeatureFix = c) } }
                            )
                            SettingSwitchRow(
                                title = if (isAr) "ضبط العلامات العثمانية" else "Uthmani Marks Fix",
                                subtitle = null,
                                checked = settings.uthmaniMarksFix,
                                themeColors = themeColors,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(uthmaniMarksFix = c) } }
                            )
                            SettingSwitchRow(
                                title = if (isAr) "محاذاة أسطر المصحف" else "Justify Mushaf Lines",
                                subtitle = null,
                                checked = settings.justifyMushafLines,
                                themeColors = themeColors,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(justifyMushafLines = c) } }
                            )
                            SettingSwitchRow(
                                title = strings.lineLockedMode,
                                subtitle = strings.lineLockedModeDesc,
                                checked = settings.lineLockedMode,
                                themeColors = themeColors,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(lineLockedMode = c) } }
                            )
                            SettingSwitchRow(
                                title = if (isAr) "الاستجابة السريعة للميكروفون" else "Fast Mic Response",
                                subtitle = null,
                                checked = settings.fastResponseMode,
                                themeColors = themeColors,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(fastResponseMode = c) } }
                            )
                            HorizontalDivider(color = themeColors.border)
                            OutlinedButton(
                                onClick = {
                                    onUpdateSettings {
                                        it.copy(
                                            tashkeelFeatureFix = true,
                                            uthmaniMarksFix = true,
                                            justifyMushafLines = true,
                                            lineLockedMode = false,
                                            fastResponseMode = true
                                        )
                                    }
                                    android.widget.Toast.makeText(
                                        context,
                                        if (isAr) "تمت إعادة خيارات المطور للأصل" else "Developer options reset to defaults",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isAr) "إعادة خيارات المطور للأصل" else "Reset Developer Options",
                                    color = themeColors.textPrimary,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showDevOptionsDialog = false }) {
                            Text(
                                text = if (isAr) "إغلاق" else "Close",
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        }
                    }
                )
            }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SettingSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    themeColors: ThemeColors,
    onValueChange: (Float) -> Unit,
    onLongPressHelp: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var localValue by remember(value) { mutableFloatStateOf(value) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onLongPressHelp != null) {
                    Modifier.combinedClickable(onClick = {}, onLongClick = onLongPressHelp)
                } else Modifier
            ),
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    themeColors: ThemeColors,
    onCheckedChange: (Boolean) -> Unit,
    onLongPressHelp: (() -> Unit)? = null
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { onCheckedChange(!checked) },
                onLongClick = onLongPressHelp
            ),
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
    themeColors: ThemeColors,
    isExpanded: Boolean? = null,
    onToggleExpand: (() -> Unit)? = null
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = themeColors.accent.copy(alpha = 0.12f),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onToggleExpand != null) Modifier.clickable { onToggleExpand() } else Modifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = themeColors.accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = QuraniFonts.uiArabic(context)
            )
            if (isExpanded != null) {
                Text(
                    text = if (isExpanded) "▲" else "▼",
                    color = themeColors.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}


private data class SettingHelpInfo(
    val title: String,
    val description: String,
    val impact: String? = null
)

private fun formatAudioTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format("%02d:%02d", mins, secs)
}


@Composable
private fun VoicePacksManagerSection(
    settings: RecitationSettings,
    themeColors: ThemeColors,
    strings: AppStrings,
    voicePackStates: Map<String, VoicePackProgress>,
    voicePackDownloadError: String?,
    voiceState: VoiceEngineState,
    voiceEngineDiagnostics: String,
    voiceEngineErrorDetail: String?,
    totalVoicePacksMb: Float,
    onDownloadOrResume: (String) -> Unit,
    onPause: (String) -> Unit,
    onCancel: (String) -> Unit,
    onDelete: (String) -> Unit,
    onActivate: (String) -> Unit,
    onClearError: () -> Unit,
    onTestPack: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val isAr = settings.language == AppLanguage.AR

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(themeColors.surfaceElevated.copy(alpha = 0.65f))
            .border(1.dp, themeColors.border, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.voicePacksTitle,
                    color = themeColors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                Text(
                    text = strings.voicePacksSubtitle,
                    color = themeColors.textSecondary,
                    fontSize = 11.sp,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
            }
            if (totalVoicePacksMb > 0.1f) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = themeColors.accent.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = String.format("%.1f MB", totalVoicePacksMb),
                        color = themeColors.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = QuraniFonts.uiArabic(context),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        run {
            val clipboard = LocalClipboardManager.current
            val errDetail = voiceEngineErrorDetail ?: (voiceState as? VoiceEngineState.Error)?.message
            val hasErr = !errDetail.isNullOrBlank() || voiceState is VoiceEngineState.Error
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (hasErr) Color(0xFFE05263).copy(alpha = 0.13f) else themeColors.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = strings.voiceDiagnosticsTitle,
                        color = if (hasErr) Color(0xFFE05263) else themeColors.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                    if (!errDetail.isNullOrBlank()) {
                        Text(
                            text = errDetail,
                            color = Color(0xFFE05263),
                            fontSize = 11.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }
                    if (voiceEngineDiagnostics.isNotBlank()) {
                        Text(
                            text = voiceEngineDiagnostics,
                            color = themeColors.textSecondary,
                            fontSize = 10.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }
                    if (hasErr) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                clipboard.setText(AnnotatedString("${errDetail ?: ""}\n$voiceEngineDiagnostics"))
                            }) {
                                Text(
                                    text = strings.copyErrorBtn,
                                    color = themeColors.accent,
                                    fontSize = 11.sp,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                            if (settings.activeVoicePackId != "builtin") {
                                TextButton(onClick = { onActivate("builtin") }) {
                                    Text(
                                        text = strings.fallbackBuiltinBtn,
                                        color = Color(0xFFE05263),
                                        fontSize = 11.sp,
                                        fontFamily = QuraniFonts.uiArabic(context)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!voicePackDownloadError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFE05263).copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = voicePackDownloadError,
                        color = Color(0xFFE05263),
                        fontSize = 11.sp,
                        fontFamily = QuraniFonts.uiArabic(context),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onClearError) {
                        Text(
                            text = strings.cancelBtn,
                            color = Color(0xFFE05263),
                            fontSize = 11.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }
                }
            }
        }

        AVAILABLE_VOICE_PACKS.forEach { pack ->
            val st = voicePackStates[pack.id] ?: VoicePackProgress(
                status = if (pack.isBuiltIn) VoicePackDownloadStatus.DOWNLOADED else VoicePackDownloadStatus.NOT_DOWNLOADED
            )
            val isActive = settings.activeVoicePackId == pack.id
            val packName = if (isAr) pack.nameAr else pack.nameEn
            val packSummary = if (isAr) pack.summaryAr else pack.summaryEn
            val packEff = if (isAr) pack.effectivenessAr else pack.effectivenessEn
            val packDraw = if (isAr) pack.drawbacksAr else pack.drawbacksEn
            val ramNote = if (isAr) pack.ramNoteAr else pack.ramNoteEn

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(themeColors.surface)
                    .border(
                        width = if (isActive) 1.5.dp else 1.dp,
                        color = if (isActive) themeColors.accent else themeColors.border,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = packName,
                        color = themeColors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = QuraniFonts.uiArabic(context),
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = themeColors.surfaceElevated
                        ) {
                            Text(
                                text = if (pack.sizeMb == 0) "0 MB" else "~${pack.sizeMb} MB",
                                color = themeColors.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = QuraniFonts.uiArabic(context),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (isActive) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = themeColors.accent.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = strings.voicePackActiveBadge,
                                    color = themeColors.accent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = QuraniFonts.uiArabic(context),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "$packSummary • $ramNote",
                    color = themeColors.textSecondary,
                    fontSize = 11.sp,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                Text(
                    text = "${strings.voicePackEffectivenessLabel} $packEff",
                    color = Color(0xFF2ECC71),
                    fontSize = 11.sp,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                Text(
                    text = "${strings.voicePackDrawbacksLabel} $packDraw",
                    color = Color(0xFFE6A23C),
                    fontSize = 11.sp,
                    fontFamily = QuraniFonts.uiArabic(context)
                )

                if (st.status == VoicePackDownloadStatus.DOWNLOADING || st.status == VoicePackDownloadStatus.PAUSED) {
                    val pct = (st.progress * 100f).toInt().coerceIn(0, 100)
                    val dlMb = String.format("%.1f", st.downloadedBytes / (1024f * 1024f))
                    val totMb = String.format("%.1f", (st.totalBytes.coerceAtLeast(1L)) / (1024f * 1024f))
                    LinearProgressIndicator(
                        progress = { st.progress.coerceIn(0f, 1f) },
                        color = themeColors.accent,
                        trackColor = themeColors.surfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                    Text(
                        text = "$pct% • $dlMb / $totMb MB",
                        color = themeColors.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (st.status) {
                        VoicePackDownloadStatus.NOT_DOWNLOADED,
                        VoicePackDownloadStatus.ERROR -> {
                            Button(
                                onClick = { onDownloadOrResume(pack.id) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = strings.voicePackDownloadBtn,
                                    fontSize = 11.sp,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                        }

                        VoicePackDownloadStatus.DOWNLOADING -> {
                            OutlinedButton(
                                onClick = { onPause(pack.id) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = strings.voicePackPauseBtn,
                                    fontSize = 11.sp,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                            TextButton(onClick = { onCancel(pack.id) }) {
                                Text(
                                    text = strings.voicePackCancelBtn,
                                    color = Color(0xFFE05263),
                                    fontSize = 11.sp,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                        }

                        VoicePackDownloadStatus.PAUSED -> {
                            Button(
                                onClick = { onDownloadOrResume(pack.id) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = strings.voicePackResumeBtn,
                                    fontSize = 11.sp,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                            TextButton(onClick = { onCancel(pack.id) }) {
                                Text(
                                    text = strings.voicePackCancelBtn,
                                    color = Color(0xFFE05263),
                                    fontSize = 11.sp,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                        }

                        VoicePackDownloadStatus.DOWNLOADED -> {
                            if (!isActive) {
                                Button(
                                    onClick = { onActivate(pack.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = strings.voicePackActivateBtn,
                                        fontSize = 11.sp,
                                        fontFamily = QuraniFonts.uiArabic(context)
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { onTestPack(pack.id) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (isAr) "اختبار" else "Test",
                                    fontSize = 11.sp,
                                    fontFamily = QuraniFonts.uiArabic(context)
                                )
                            }
                            if (!pack.isBuiltIn) {
                                TextButton(onClick = { onDelete(pack.id) }) {
                                    Text(
                                        text = strings.voicePackDeleteBtn,
                                        color = Color(0xFFE05263),
                                        fontSize = 11.sp,
                                        fontFamily = QuraniFonts.uiArabic(context)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HifzEyeIcon(
    hidden: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.09f)
        val path = Path().apply {
            moveTo(w * 0.10f, h * 0.50f)
            cubicTo(w * 0.30f, h * 0.20f, w * 0.70f, h * 0.20f, w * 0.90f, h * 0.50f)
            cubicTo(w * 0.70f, h * 0.80f, w * 0.30f, h * 0.80f, w * 0.10f, h * 0.50f)
            close()
        }
        drawPath(path = path, color = tint, style = stroke)
        drawCircle(color = tint, radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.50f))
        if (hidden) {
            drawLine(
                color = tint,
                start = Offset(w * 0.16f, h * 0.84f),
                end = Offset(w * 0.84f, h * 0.16f),
                strokeWidth = w * 0.10f
            )
        }
    }
}

@Composable
private fun HintBulbIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.09f)
        drawCircle(
            color = tint,
            radius = w * 0.24f,
            center = Offset(w * 0.50f, h * 0.38f),
            style = stroke
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.39f, h * 0.72f),
            end = Offset(w * 0.61f, h * 0.72f),
            strokeWidth = w * 0.09f
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.42f, h * 0.84f),
            end = Offset(w * 0.58f, h * 0.84f),
            strokeWidth = w * 0.09f
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.06f),
            end = Offset(w * 0.50f, h * 0.12f),
            strokeWidth = w * 0.08f
        )
    }
}
