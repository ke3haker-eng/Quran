package com.qurani.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qurani.app.R
import com.qurani.app.data.local.ArabicNormalizer
import com.qurani.app.data.local.TajweedHighlighter
import com.qurani.app.data.model.Ayah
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
    settings: RecitationSettings,
    themeColors: ThemeColors,
    strings: AppStrings,
    voiceState: VoiceEngineState,
    searchResults: List<Ayah>,
    onSelectPage: (Int) -> Unit,
    onSelectSurah: (Int) -> Unit,
    onSelectJuz: (Int) -> Unit,
    onWordTapped: (Int, Int, Int, Int) -> Unit,
    onHintNextWord: () -> Unit,
    onToggleSurahAudio: (Int) -> Unit,
    onToggleRecite: () -> Unit,
    onSearch: (String) -> Unit,
    onUpdateSettings: ((RecitationSettings) -> RecitationSettings) -> Unit
) {
    val context = LocalContext.current
    var controlsVisible by remember { mutableStateOf(true) }
    var showDisplaySheet by remember { mutableStateOf(false) }
    var showQuickJumpSheet by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var selectedAyahForTafsir by remember { mutableStateOf<Ayah?>(null) }

    val isListening = voiceState is VoiceEngineState.Listening
    val pageCount = pages.size.coerceAtLeast(1)
    val pagerState = rememberPagerState(
        initialPage = (currentPageNumber - 1).coerceIn(0, pageCount - 1),
        pageCount = { pageCount }
    )

    LaunchedEffect(currentPageNumber, pageCount) {
        val targetIdx = (currentPageNumber - 1).coerceIn(0, pageCount - 1)
        if (pagerState.currentPage != targetIdx) {
            pagerState.animateScrollToPage(
                page = targetIdx,
                animationSpec = tween(durationMillis = (550 / settings.scrollSpeed).toInt().coerceIn(220, 900))
            )
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        val pageNum = pages.getOrNull(pagerState.currentPage)?.pageNumber ?: (pagerState.currentPage + 1)
        if (pageNum != currentPageNumber) {
            onSelectPage(pageNum)
        }
    }

    val currentPage = pages.getOrNull(pagerState.currentPage)
    val useArabicHeader = settings.arabicPageHeadings
    val currentSurahNum = currentPage?.primarySurahNumber ?: 1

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
                val page = pages.getOrNull(pageIdx)
                if (page != null) {
                    MushafPageContent(
                        page = page,
                        settings = settings,
                        themeColors = themeColors,
                        activeWordGlobalIndex = activeWordGlobalIndex,
                        missedWordIndices = missedWordIndices,
                        revealedHifzIndices = revealedHifzIndices,
                        onWordTapped = onWordTapped,
                        onAyahLongPress = { ayah -> selectedAyahForTafsir = ayah }
                    )
                }
            }
        }

        // Top Floating Header Pill
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 42.dp, start = 16.dp, end = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = themeColors.surface.copy(alpha = 0.92f),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, themeColors.border, RoundedCornerShape(28.dp))
                    .clickable { showQuickJumpSheet = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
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
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                painter = painterResource(R.drawable.ic_chevron_down),
                                contentDescription = null,
                                tint = themeColors.textSecondary,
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
                            fontSize = 12.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (hasOfflineAudio(currentSurahNum)) {
                            IconButton(
                                onClick = { onToggleSurahAudio(currentSurahNum) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (playingSurah == currentSurahNum) R.drawable.ic_stop else R.drawable.ic_practice
                                    ),
                                    contentDescription = strings.playSurahAudio,
                                    tint = themeColors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = if (useArabicHeader) {
                                ArabicNormalizer.toArabicIndicDigits(currentPage?.pageNumber ?: 1)
                            } else {
                                "${currentPage?.pageNumber ?: 1}"
                            },
                            color = themeColors.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }
                }
            }
        }

        // Bottom Floating Recite / Hint / Search / Tune Pill
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 104.dp)
        ) {
            if (isListening) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(32.dp),
                        color = themeColors.surfaceElevated.copy(alpha = 0.95f),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .border(1.dp, themeColors.accent.copy(alpha = 0.5f), RoundedCornerShape(32.dp))
                            .clickable { onToggleRecite() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE05263)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_stop),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = strings.listening,
                                color = themeColors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        }
                    }

                    if (settings.hifzHideMode) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = themeColors.accent,
                            modifier = Modifier.clickable { onHintNextWord() }
                        ) {
                            Text(
                                text = strings.hintNextWord,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = QuraniFonts.uiArabic(context),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = themeColors.surface.copy(alpha = 0.94f),
                    shadowElevation = 8.dp,
                    modifier = Modifier.border(1.dp, themeColors.border, RoundedCornerShape(32.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(onClick = { showSearchSheet = true }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_search),
                                contentDescription = null,
                                tint = themeColors.textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(onClick = { showDisplaySheet = true }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_tune),
                                contentDescription = null,
                                tint = themeColors.textPrimary,
                                modifier = Modifier.size(22.dp)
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
                                .clickable { onToggleRecite() }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_mic),
                                contentDescription = null,
                                tint = themeColors.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (voiceState is VoiceEngineState.UnpackingModel) {
                                    strings.loadingModel
                                } else {
                                    strings.recite
                                },
                                color = themeColors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        }
                    }
                }
            }
        }

        // Tafsir Al-Muyassar + Ayah Inspector Dialog on long-press
        selectedAyahForTafsir?.let { ayah ->
            val surah = surahs.firstOrNull { it.number == ayah.surahNumber }
            AlertDialog(
                onDismissRequest = { selectedAyahForTafsir = null },
                containerColor = themeColors.surface,
                title = {
                    Text(
                        text = "${surah?.nameAr ?: ""} • ${strings.tafsirTitle} (${ayah.numberInSurah})",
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
                            fontSize = 20.sp,
                            fontFamily = QuraniFonts.uthmanic(context)
                        )
                        HorizontalDivider(color = themeColors.border)
                        Text(
                            text = ayah.tafsirAr.ifBlank { ayah.translationEn.ifBlank { "التفسير الميسر متاح بعد التحديث التلقائي عبر GitHub Actions." } },
                            color = themeColors.textSecondary,
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = { selectedAyahForTafsir = null }) {
                        Text(strings.closeBtnSafe())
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun MushafPageContent(
    page: QuranPage,
    settings: RecitationSettings,
    themeColors: ThemeColors,
    activeWordGlobalIndex: Int,
    missedWordIndices: Set<Int>,
    revealedHifzIndices: Set<Int>,
    onWordTapped: (Int, Int, Int, Int) -> Unit,
    onAyahLongPress: (Ayah) -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val uthmanicFont = remember { QuraniFonts.uthmanic(context) }
    val effectiveArabicSize = if (settings.lineLockedMode) 24f else settings.arabicSizeSp

    val activeAyahNum = remember(activeWordGlobalIndex, page) {
        page.ayahs.firstOrNull { ayah ->
            ayah.words.any { it.globalIndex == activeWordGlobalIndex }
        }?.numberInSurah
    }

    LaunchedEffect(activeWordGlobalIndex) {
        if (settings.autoScrollEnabled && activeWordGlobalIndex >= 0) {
            val pageTokens = page.ayahs.flatMap { it.words }
            val localPos = pageTokens.indexOfFirst { it.globalIndex == activeWordGlobalIndex }
            if (localPos >= 0 && pageTokens.isNotEmpty() && scrollState.maxValue > 0) {
                val fraction = localPos.toFloat() / pageTokens.size.toFloat()
                val targetY = (scrollState.maxValue * fraction).toInt()
                scrollState.animateScrollTo(
                    value = targetY,
                    animationSpec = tween(durationMillis = (600 / settings.scrollSpeed).toInt().coerceIn(250, 1000))
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(top = 122.dp, bottom = 185.dp, start = 18.dp, end = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (settings.readingMode == ReadingMode.READING) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.spacedBy((10 * (settings.lineSpacingMultiplier / 1.5f)).dp)
            ) {
                page.ayahs.forEach { ayah ->
                    val ayahDimmed = settings.spotlightMode && activeAyahNum != null && activeAyahNum != ayah.numberInSurah
                    ayah.words.forEach { token ->
                        val isActive = token.globalIndex == activeWordGlobalIndex
                        val isMissed = token.globalIndex in missedWordIndices
                        val isHidden = settings.hifzHideMode && token.globalIndex !in revealedHifzIndices
                        WordChip(
                            text = token.originalText,
                            fontSizeSp = effectiveArabicSize,
                            isActive = isActive,
                            isMissed = isMissed,
                            isHidden = isHidden,
                            dimmed = ayahDimmed,
                            settings = settings,
                            themeColors = themeColors,
                            fontFamily = uthmanicFont,
                            onClick = {
                                onWordTapped(token.globalIndex, page.pageNumber, ayah.surahNumber, ayah.numberInSurah)
                            },
                            onLongClick = { onAyahLongPress(ayah) }
                        )
                    }
                    Text(
                        text = " ﴿${ArabicNormalizer.toArabicIndicDigits(ayah.numberInSurah)}﴾ ",
                        color = themeColors.accent.copy(alpha = if (ayahDimmed) 0.35f else 0.88f),
                        fontSize = (effectiveArabicSize * 0.82f).sp,
                        fontFamily = uthmanicFont,
                        modifier = Modifier
                            .combinedClickable(
                                onClick = {},
                                onLongClick = { onAyahLongPress(ayah) }
                            )
                            .padding(horizontal = 3.dp, vertical = 2.dp)
                    )
                }
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                page.ayahs.forEach { ayah ->
                    val ayahDimmed = settings.spotlightMode && activeAyahNum != null && activeAyahNum != ayah.numberInSurah
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (ayahDimmed) 0.45f else 1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(themeColors.surface.copy(alpha = 0.45f))
                            .combinedClickable(
                                onClick = {},
                                onLongClick = { onAyahLongPress(ayah) }
                            )
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ayah.words.forEach { token ->
                                val isActive = token.globalIndex == activeWordGlobalIndex
                                val isMissed = token.globalIndex in missedWordIndices
                                val isHidden = settings.hifzHideMode && token.globalIndex !in revealedHifzIndices
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                ) {
                                    WordChip(
                                        text = token.originalText,
                                        fontSizeSp = effectiveArabicSize,
                                        isActive = isActive,
                                        isMissed = isMissed,
                                        isHidden = isHidden,
                                        dimmed = false,
                                        settings = settings,
                                        themeColors = themeColors,
                                        fontFamily = uthmanicFont,
                                        onClick = {
                                            onWordTapped(token.globalIndex, page.pageNumber, ayah.surahNumber, ayah.numberInSurah)
                                        },
                                        onLongClick = { onAyahLongPress(ayah) }
                                    )
                                    if (settings.readingMode == ReadingMode.WORDS) {
                                        Text(
                                            text = token.wordMeaning.ifBlank { token.normalizedText },
                                            color = themeColors.textSecondary,
                                            fontSize = (settings.meaningSizeSp * 0.85f).sp,
                                            fontFamily = QuraniFonts.uiArabic(context)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = " ﴿${ArabicNormalizer.toArabicIndicDigits(ayah.numberInSurah)}﴾",
                                color = themeColors.accent,
                                fontSize = (effectiveArabicSize * 0.8f).sp,
                                fontFamily = uthmanicFont
                            )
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
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WordChip(
    text: String,
    fontSizeSp: Float,
    isActive: Boolean,
    isMissed: Boolean,
    isHidden: Boolean,
    dimmed: Boolean,
    settings: RecitationSettings,
    themeColors: ThemeColors,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isActive) 1.07f else 1f,
        animationSpec = tween(180),
        label = "wordScale"
    )
    val bgModifier = when {
        isHidden -> Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(themeColors.textSecondary.copy(alpha = 0.22f))
        isActive && settings.cursorStyle == ReadingCursorStyle.GLOW -> Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        themeColors.accent.copy(alpha = 0.42f),
                        themeColors.accent.copy(alpha = 0.14f)
                    )
                )
            )
            .shadow(elevation = 6.dp, shape = RoundedCornerShape(12.dp), ambientColor = themeColors.accent)
        isActive && settings.cursorStyle == ReadingCursorStyle.GLASS -> Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(themeColors.accent.copy(alpha = 0.24f))
            .border(1.dp, themeColors.accent.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
        isMissed -> Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFE05263).copy(alpha = 0.22f))
        else -> Modifier
    }

    val styledText = remember(text, settings.tajweedColours) {
        TajweedHighlighter.applyTajweed(text, settings.tajweedColours)
    }

    Box(
        modifier = bgModifier
            .alpha(if (dimmed) 0.35f else 1f)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Text(
            text = styledText,
            color = if (isHidden) Color.Transparent else themeColors.textPrimary,
            fontSize = (fontSizeSp * scale).sp,
            fontFamily = fontFamily,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DisplayAndRecitationSheet(
    settings: RecitationSettings,
    themeColors: ThemeColors,
    strings: AppStrings,
    onUpdateSettings: ((RecitationSettings) -> RecitationSettings) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var showRecitationSubpage by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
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
                    Triple(PageTheme.SEPIA, strings.themeSepia, Color(0xFFF3EBD8) to Color(0xFF2B2113)),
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
                                color = if (selected) themeColors.textPrimary else themeColors.border,
                                shape = RoundedCornerShape(22.dp)
                            )
                            .clickable { onUpdateSettings { it.copy(textTone = tone) } }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = themeColors.textPrimary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }
                }
            }

            SettingSliderRow(
                label = strings.arabicSize,
                value = settings.arabicSizeSp,
                range = 20f..44f,
                themeColors = themeColors,
                onValueChange = { v -> onUpdateSettings { it.copy(arabicSizeSp = v) } }
            )
            SettingSliderRow(
                label = strings.meaningSize,
                value = settings.meaningSizeSp,
                range = 11f..22f,
                themeColors = themeColors,
                onValueChange = { v -> onUpdateSettings { it.copy(meaningSizeSp = v) } }
            )
            SettingSliderRow(
                label = strings.lineSpacing,
                value = settings.lineSpacingMultiplier,
                range = 1.2f..2.4f,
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

            SettingSwitchRow(
                title = strings.followMyRecitation,
                subtitle = strings.followMyRecitationDesc,
                checked = settings.followRecitation,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(followRecitation = c) } }
            )
            SettingSwitchRow(
                title = strings.hifzHideMode,
                subtitle = strings.hifzHideModeDesc,
                checked = settings.hifzHideMode,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(hifzHideMode = c) } }
            )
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
                title = strings.autoScroll,
                subtitle = null,
                checked = settings.autoScrollEnabled,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(autoScrollEnabled = c) } }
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
            SettingSwitchRow(
                title = strings.arabicPageHeadings,
                subtitle = strings.arabicPageHeadingsDesc,
                checked = settings.arabicPageHeadings,
                themeColors = themeColors,
                onCheckedChange = { c -> onUpdateSettings { it.copy(arabicPageHeadings = c) } }
            )

            SettingSliderRow(
                label = strings.sensitivity,
                value = settings.trackingSensitivity,
                range = 0.50f..0.92f,
                themeColors = themeColors,
                onValueChange = { v -> onUpdateSettings { it.copy(trackingSensitivity = v) } }
            )
            SettingSliderRow(
                label = strings.scrollSpeed,
                value = settings.scrollSpeed,
                range = 0.5f..2.0f,
                themeColors = themeColors,
                onValueChange = { v -> onUpdateSettings { it.copy(scrollSpeed = v) } }
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SettingSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    themeColors: ThemeColors,
    onValueChange: (Float) -> Unit
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            color = themeColors.textPrimary,
            fontSize = 13.sp,
            modifier = Modifier.width(110.dp),
            fontFamily = QuraniFonts.uiArabic(context)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(themeColors.surfaceElevated)
                .padding(4.dp)
        ) {
            listOf(
                Triple(0, R.drawable.ic_juz, "${strings.juzLabel} ${currentPage?.juzNumber ?: 1}"),
                Triple(1, R.drawable.ic_page, "${strings.pageLabel} ${currentPage?.pageNumber ?: 1}"),
                Triple(2, R.drawable.ic_surah, currentPage?.primarySurahNameAr ?: strings.surahLabel)
            ).forEach { (idx, iconRes, label) ->
                val selected = activeTab == idx
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) themeColors.surface else Color.Transparent)
                        .clickable { activeTab = idx }
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(painterResource(iconRes), null, tint = themeColors.textPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        color = themeColors.textPrimary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                }
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 4.dp)
        ) {
            when (activeTab) {
                0 -> items((1..30).toList()) { juz ->
                    MiniPreviewCard(
                        title = "${strings.juzLabel} $juz",
                        subtitle = "",
                        themeColors = themeColors,
                        onClick = { onSelectJuz(juz) }
                    )
                }
                1 -> items(pages) { page ->
                    MiniPreviewCard(
                        title = "${page.pageNumber}",
                        subtitle = page.primarySurahNameAr,
                        themeColors = themeColors,
                        onClick = { onSelectPage(page.pageNumber) }
                    )
                }
                else -> items(surahs) { surah ->
                    MiniPreviewCard(
                        title = surah.nameAr,
                        subtitle = surah.nameEn,
                        themeColors = themeColors,
                        onClick = { onSelectSurah(surah.number) }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun MiniPreviewCard(
    title: String,
    subtitle: String,
    themeColors: ThemeColors,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .width(104.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(themeColors.surfaceElevated)
            .border(1.dp, themeColors.border, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(themeColors.background),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                color = themeColors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                fontFamily = QuraniFonts.uthmanic(context),
                modifier = Modifier.padding(4.dp)
            )
        }
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                color = themeColors.textSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                fontFamily = QuraniFonts.uiArabic(context)
            )
        }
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
                            text = "${s?.nameAr ?: ""} • ${ayah.numberInSurah}",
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
