package com.qurani.app

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qurani.app.data.model.AppLanguage
import com.qurani.app.data.model.resolveThemeColors
import com.qurani.app.ui.i18n.stringsFor
import com.qurani.app.ui.screens.MicOnboardingDialog
import com.qurani.app.ui.screens.MushafScreen
import com.qurani.app.ui.screens.PracticeScreen
import com.qurani.app.ui.screens.ProfileScreen
import com.qurani.app.ui.screens.ScoresScreen
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.rememberCoroutineScope
import com.qurani.app.data.remote.AppUpdateChecker
import com.qurani.app.data.remote.AppUpdateInfo
import com.qurani.app.prayer.FridayKahfWorker
import com.qurani.app.prayer.PrayerMonthlySyncWorker
import com.qurani.app.prayer.PrayerNotificationHelper
import com.qurani.app.ui.screens.AppUpdateDialog
import com.qurani.app.ui.screens.PrayerTimesScreen
import com.qurani.app.ui.screens.SplashScreen
import kotlinx.coroutines.launch
import com.qurani.app.ui.theme.QuraniFonts
import com.qurani.app.viewmodel.QuraniViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: QuraniViewModel = viewModel()
            val settings by vm.settings.collectAsState()
            val strings = remember(settings.language) { stringsFor(settings.language) }
            val themeColors = remember(settings.pageTheme, settings.textTone, settings.highlightColorArgb) {
                resolveThemeColors(settings.pageTheme, settings.textTone, settings.highlightColorArgb)
            }
            val layoutDirection = if (settings.language == AppLanguage.AR) {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }

            LaunchedEffect(settings.keepScreenOn) {
                if (settings.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            var showSplash by rememberSaveable { mutableStateOf(true) }
            var selectedTab by rememberSaveable { mutableIntStateOf(1) }
            var showMicPrompt by remember { mutableStateOf(false) }
            var mushafControlsVisible by remember { mutableStateOf(true) }
            var showPrayerTimes by rememberSaveable { mutableStateOf(false) }
            var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
            val uiScope = rememberCoroutineScope()

            LaunchedEffect(Unit) {
                PrayerMonthlySyncWorker.schedule(this@MainActivity)
                FridayKahfWorker.syncSchedule(this@MainActivity)
                PrayerNotificationHelper.showOrUpdateDailyNotification(this@MainActivity)
                PrayerNotificationHelper.scheduleNextPrePrayerAlarm(this@MainActivity)
                val openSurah = intent?.getIntExtra(FridayKahfWorker.EXTRA_OPEN_SURAH, -1) ?: -1
                if (openSurah in 1..114) {
                    vm.jumpToSurah(openSurah)
                    selectedTab = 1
                }
                val info = AppUpdateChecker.checkForUpdate(this@MainActivity, forceManual = false)
                if (info != null) {
                    availableUpdate = info
                }
            }

            LaunchedEffect(selectedTab, mushafControlsVisible) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (selectedTab == 1 && !mushafControlsVisible) {
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
            }

            val micLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                vm.updateSettings { it.copy(micOnboardingCompleted = true) }
                showMicPrompt = false
                if (granted) {
                    vm.toggleRecitation()
                }
            }

            val hasMicPermission = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

            val dynamicColorScheme = if (themeColors.isDark) {
                darkColorScheme(
                    primary = themeColors.accent,
                    secondary = themeColors.accent,
                    surface = themeColors.surface,
                    background = themeColors.background
                )
            } else {
                lightColorScheme(
                    primary = themeColors.accent,
                    secondary = themeColors.accent,
                    surface = themeColors.surface,
                    background = themeColors.background
                )
            }

            MaterialTheme(colorScheme = dynamicColorScheme) {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                    if (showSplash) {
                        SplashScreen(strings = strings, onFinished = {
                            showSplash = false
                            if (!settings.micOnboardingCompleted && !hasMicPermission) {
                                showMicPrompt = true
                            }
                        })
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            when (selectedTab) {
                                0 -> PracticeTabHost(
                                    vm = vm,
                                    settings = settings,
                                    themeColors = themeColors,
                                    strings = strings,
                                    hasMicPermission = hasMicPermission,
                                    onShowMicPrompt = { showMicPrompt = true },
                                    onNavigateToMushaf = { selectedTab = 1 },
                                    onOpenPrayerTimes = { showPrayerTimes = true }
                                )
                                1 -> MushafTabHost(
                                    vm = vm,
                                    settings = settings,
                                    themeColors = themeColors,
                                    strings = strings,
                                    hasMicPermission = hasMicPermission,
                                    onShowMicPrompt = { showMicPrompt = true },
                                    onControlsVisibilityChanged = { mushafControlsVisible = it }
                                )
                                2 -> {
                                    val sessions by vm.sessions.collectAsState()
                                    ScoresScreen(
                                        sessions = sessions,
                                        themeColors = themeColors,
                                        strings = strings
                                    )
                                }
                                3 -> ProfileScreen(
                                    settings = settings,
                                    themeColors = themeColors,
                                    strings = strings,
                                    onLanguageChange = vm::setLanguage,
                                    onDailyReminderChange = vm::setDailyReminder,
                                    onNameChange = { name -> vm.updateSettings { it.copy(userName = name) } },
                                    onResetDefaults = vm::resetSettingsToDefaults,
                                    onOpenPrayerTimes = { showPrayerTimes = true },
                                    onCheckUpdates = {
                                        uiScope.launch {
                                            val info = AppUpdateChecker.checkForUpdate(this@MainActivity, forceManual = true)
                                            if (info != null) {
                                                availableUpdate = info
                                            } else {
                                                Toast.makeText(
                                                    this@MainActivity,
                                                    "أنت تستخدم أحدث إصدار حالياً (v${BuildConfig.VERSION_NAME})",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                )
                            }

                            val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
                            AnimatedVisibility(
                                visible = selectedTab != 1 || mushafControlsVisible,
                                enter = fadeIn(),
                                exit = fadeOut(),
                                modifier = if (isLandscape) {
                                    Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(start = 16.dp, bottom = 10.dp)
                                        .widthIn(max = 310.dp)
                                } else {
                                    Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(horizontal = 24.dp, vertical = 14.dp)
                                        .fillMaxWidth()
                                }
                            ) {
                                FloatingBottomBar(
                                    selectedTab = selectedTab,
                                    strings = strings,
                                    isDark = themeColors.isDark,
                                    isCompact = isLandscape,
                                    onSelectTab = { selectedTab = it }
                                )
                            }

                            if (showPrayerTimes) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    PrayerTimesScreen(
                                        themeColors = themeColors,
                                        onBack = { showPrayerTimes = false }
                                    )
                                }
                            }

                            availableUpdate?.let { info ->
                                AppUpdateDialog(
                                    updateInfo = info,
                                    isForced = BuildConfig.VERSION_CODE < info.minSupportedVersionCode,
                                    onDismiss = {
                                        AppUpdateChecker.dismissVersion(this@MainActivity, info.latestVersionCode)
                                        availableUpdate = null
                                    },
                                    onDownloadClick = { url ->
                                        runCatching {
                                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        }
                                    }
                                )
                            }

                            if (showMicPrompt) {
                                MicOnboardingDialog(
                                    strings = strings,
                                    onAllowClick = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                    onSkipClick = {
                                        vm.updateSettings { it.copy(micOnboardingCompleted = true) }
                                        showMicPrompt = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PracticeTabHost(
    vm: QuraniViewModel,
    settings: com.qurani.app.data.model.RecitationSettings,
    themeColors: com.qurani.app.data.model.ThemeColors,
    strings: com.qurani.app.ui.i18n.AppStrings,
    hasMicPermission: Boolean,
    onShowMicPrompt: () -> Unit,
    onNavigateToMushaf: () -> Unit,
    onOpenPrayerTimes: () -> Unit = {}
) {
    val surahs by vm.surahs.collectAsState()
    val sessions by vm.sessions.collectAsState()
    val weakAreas by vm.weakAreas.collectAsState()
    val bookmarks by vm.bookmarks.collectAsState()
    val ayahNotes by vm.ayahNotes.collectAsState()
    val customTexts by vm.customTexts.collectAsState()
    val playingSurah by vm.playingSurah.collectAsState()
    val downloadingProgress by vm.downloadingProgress.collectAsState()
    val audioDownloadedTick by vm.audioDownloadedTick.collectAsState()
    val audioDownloadError by vm.audioDownloadError.collectAsState()
    val voiceState by vm.voiceState.collectAsState()
    val recitationHistory by vm.recitationHistory.collectAsState()

    PracticeScreen(
        settings = settings,
        themeColors = themeColors,
        strings = strings,
        surahs = surahs,
        sessions = sessions,
        weakAreas = weakAreas,
        bookmarks = bookmarks,
        ayahNotes = ayahNotes,
        customTexts = customTexts,
        playingSurah = playingSurah,
        downloadingProgress = downloadingProgress,
        audioDownloadedTick = audioDownloadedTick,
        audioDownloadError = audioDownloadError,
        isSurahDownloaded = vm::isSurahDownloaded,
        isSurahBundled = vm::isSurahBundled,
        getSurahSizeMb = vm::getSurahAudioSizeMb,
        getTotalDownloadedMb = vm::getTotalDownloadedAudioMb,
        onDownloadSurah = { vm.downloadSurahAudio(it, strings.wifiRequiredError) },
        onDownloadMultipleSurahs = { list -> vm.downloadMultipleSurahAudio(list, strings.wifiRequiredError) },
        onCancelDownload = vm::cancelSurahDownload,
        onDeleteSurahAudio = vm::deleteSurahAudio,
        onUpdateSettings = vm::updateSettings,
        voiceState = voiceState,
        onContinueMushaf = onNavigateToMushaf,
        onOpenPrayerTimes = onOpenPrayerTimes,
        onOpenPage = { pageNum ->
            vm.selectPage(pageNum)
            onNavigateToMushaf()
        },
        onOpenSurah = { surahNum ->
            vm.jumpToSurah(surahNum)
            onNavigateToMushaf()
        },
        onStartHifzRangeDrill = { surahNum, startAyah, endAyah, maskWords ->
            vm.startHifzRangeDrill(surahNum, startAyah, endAyah, maskWords)
            onNavigateToMushaf()
        },
        onStartMultiHifzRangeDrill = { specs, maskWords ->
            vm.startMultiHifzRangeDrill(specs, maskWords)
            onNavigateToMushaf()
        },
        recitationHistory = recitationHistory,
        onClearRecitationHistory = vm::clearRecitationHistory,
        onUpdateKhatmahDailyPages = { pagesPerDay ->
            vm.updateSettings { it.copy(khatmahDailyPages = pagesPerDay) }
        },
        onToggleSurahAudio = vm::toggleSurahAudio,
        onMarkWeakMastered = vm::markWeakAreaMastered,
        onSaveCustomText = vm::saveCustomText,
        onDeleteCustomText = vm::deleteCustomText,
        onToggleRecite = {
            if (hasMicPermission) vm.toggleRecitation() else onShowMicPrompt()
        }
    )
}

@Composable
private fun MushafTabHost(
    vm: QuraniViewModel,
    settings: com.qurani.app.data.model.RecitationSettings,
    themeColors: com.qurani.app.data.model.ThemeColors,
    strings: com.qurani.app.ui.i18n.AppStrings,
    hasMicPermission: Boolean,
    onShowMicPrompt: () -> Unit,
    onControlsVisibilityChanged: (Boolean) -> Unit
) {
    val pages by vm.pages.collectAsState()
    val surahs by vm.surahs.collectAsState()
    val currentPage by vm.currentPageNumber.collectAsState()
    val activeWordIdx by vm.activeWordGlobalIndex.collectAsState()
    val missedWords by vm.missedWordIndices.collectAsState()
    val revealedHifz by vm.revealedHifzIndices.collectAsState()
    val playingSurah by vm.playingSurah.collectAsState()
    val playingReciterId by vm.playingReciterId.collectAsState()
    val audioIsPaused by vm.audioIsPaused.collectAsState()
    val audioPositionMs by vm.audioPositionMs.collectAsState()
    val audioDurationMs by vm.audioDurationMs.collectAsState()
    val downloadingProgress by vm.downloadingProgress.collectAsState()
    val audioDownloadedTick by vm.audioDownloadedTick.collectAsState()
    val voicePackStates by vm.voicePackStates.collectAsState()
    val voicePackInstalledTick by vm.voicePackInstalledTick.collectAsState()
    val voicePackDownloadError by vm.voicePackDownloadError.collectAsState()
    val voiceEngineDiagnostics by vm.voiceEngineDiagnostics.collectAsState()
    val voiceEngineErrorDetail by vm.voiceEngineErrorDetail.collectAsState()
    val qcfFontPackState by vm.qcfFontPackState.collectAsState()
    val pendingScrollToSurah by vm.pendingScrollToSurah.collectAsState()
    val isVoiceSearchMode by vm.isVoiceSearchMode.collectAsState()
    val voiceSearchQuery by vm.voiceSearchQuery.collectAsState()
    val voiceSearchResults by vm.voiceSearchResults.collectAsState()
    val voiceState by vm.voiceState.collectAsState()
    val lastHeardText by vm.lastHeardText.collectAsState()
    val mistakeAlert by vm.mistakeAlert.collectAsState()
    val hifzRangeSession by vm.hifzRangeSession.collectAsState()
    val isAutoLockedSurah by vm.isAutoLockedSurah.collectAsState()
    val hintFirstLetter by vm.hintFirstLetter.collectAsState()
    val bookmarks by vm.bookmarks.collectAsState()
    val ayahNotes by vm.ayahNotes.collectAsState()
    val searchResults by vm.searchResults.collectAsState()

    MushafScreen(
        pages = pages,
        surahs = surahs,
        currentPageNumber = currentPage,
        activeWordGlobalIndex = activeWordIdx,
        missedWordIndices = missedWords,
        revealedHifzIndices = revealedHifz,
        playingSurah = playingSurah,
        playingReciterId = playingReciterId,
        audioIsPaused = audioIsPaused,
        audioPositionMs = audioPositionMs,
        audioDurationMs = audioDurationMs,
        getAvailableRecitersForSurah = vm::getAvailableRecitersForSurah,
        hasOfflineAudio = vm::hasOfflineAudio,
        downloadingProgress = downloadingProgress,
        audioDownloadedTick = audioDownloadedTick,
        onDownloadSurah = { vm.downloadSurahAudio(it, strings.wifiRequiredError) },
        onCancelDownload = vm::cancelSurahDownload,
        voicePackStates = voicePackStates,
        voicePackDownloadError = voicePackDownloadError,
        voiceEngineDiagnostics = voiceEngineDiagnostics,
        voiceEngineErrorDetail = voiceEngineErrorDetail,
        totalVoicePacksMb = remember(voicePackInstalledTick) { vm.getTotalVoicePacksMb() },
        onDownloadOrResumeVoicePack = { vm.downloadOrResumeVoicePack(it, strings.wifiRequiredError) },
        onPauseVoicePackDownload = vm::pauseVoicePackDownload,
        onCancelVoicePackDownload = vm::cancelVoicePackDownload,
        onDeleteVoicePack = vm::deleteVoicePack,
        onActivateVoicePack = vm::activateVoicePack,
        onClearVoicePackError = vm::clearVoicePackError,
        onTestVoicePack = vm::testVoicePack,
        qcfFontPackState = qcfFontPackState,
        onDownloadQcfFontPack = { vm.downloadQcfFontPack(strings.wifiRequiredError) },
        onPauseQcfFontPackDownload = vm::pauseQcfFontPackDownload,
        onDeleteQcfFontPack = vm::deleteQcfFontPack,
        onToggleHifzHideMode = vm::toggleHifzHideMode,
        pendingScrollToSurah = pendingScrollToSurah,
        onClearPendingScrollToSurah = vm::clearPendingScrollToSurah,
        isVoiceSearchMode = isVoiceSearchMode,
        voiceSearchQuery = voiceSearchQuery,
        voiceSearchResults = voiceSearchResults,
        onStartVoiceSearch = {
            if (hasMicPermission) vm.startVoiceSearch() else onShowMicPrompt()
        },
        onStopVoiceSearch = vm::stopVoiceSearchAndResolve,
        onDismissVoiceSearch = vm::dismissVoiceSearchResults,
        settings = settings,
        themeColors = themeColors,
        strings = strings,
        voiceState = voiceState,
        lastHeardText = lastHeardText,
        mistakeAlert = mistakeAlert,
        hifzRangeSession = hifzRangeSession,
        isAutoLockedSurah = isAutoLockedSurah,
        hintFirstLetter = hintFirstLetter,
        bookmarks = bookmarks,
        ayahNotes = ayahNotes,
        searchResults = searchResults,
        onSelectPage = vm::selectPage,
        onSelectSurah = vm::jumpToSurah,
        onSelectJuz = vm::jumpToJuz,
        onWordTapped = vm::onWordTapped,
        onHintNextWord = vm::revealHintNextWord,
        onUnlockAutoSurah = vm::unlockAutoSurah,
        onToggleManualSurahLock = vm::toggleManualSurahLock,
        onToggleAudioPauseResume = vm::toggleAudioPauseResume,
        onSeekAudioTo = vm::seekAudioTo,
        onSeekAudioBy = vm::seekAudioBy,
        onSwitchAudioReciter = vm::switchAudioReciter,
        onStopAudio = vm::stopAudio,
        onControlsVisibilityChanged = onControlsVisibilityChanged,
        onDismissMistakeAlert = vm::dismissMistakeAlert,
        onToggleBookmark = vm::toggleBookmark,
        onSaveAyahNote = vm::saveAyahNote,
        onToggleSurahAudio = vm::toggleSurahAudio,
        onToggleRecite = {
            if (hasMicPermission) {
                vm.toggleRecitation()
            } else {
                onShowMicPrompt()
            }
        },
        onSearch = vm::searchQuran,
        onUpdateSettings = vm::updateSettings,
        onRepeatHifzRange = vm::repeatHifzRangeDrill,
        onDismissHifzRange = vm::dismissHifzRangeSession,
        onResetDefaults = vm::resetSettingsToDefaults
    )
}

@Composable
private fun FloatingBottomBar(
    selectedTab: Int,
    strings: com.qurani.app.ui.i18n.AppStrings,
    isDark: Boolean,
    isCompact: Boolean = false,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val barBg = if (isDark) Color(0xE622252E) else Color(0xEB2F333D)
    val itemVertPad = if (isCompact) 3.dp else 5.dp

    Surface(
        shape = RoundedCornerShape(34.dp),
        color = barBg,
        shadowElevation = 12.dp,
        modifier = modifier
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(34.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isCompact) 6.dp else 8.dp, vertical = if (isCompact) 2.dp else 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                Triple(0, R.drawable.ic_practice, strings.tabPractice),
                Triple(1, R.drawable.ic_mushaf, strings.tabMushaf),
                Triple(2, R.drawable.ic_scores, strings.tabScores)
            ).forEach { (idx, iconRes, label) ->
                val selected = selectedTab == idx
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(26.dp))
                        .background(if (selected) Color.White.copy(alpha = 0.18f) else Color.Transparent)
                        .clickable { onSelectTab(idx) }
                        .padding(vertical = itemVertPad),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = label,
                        tint = if (selected) Color.White else Color(0xFFB5BAC6),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = label,
                        color = if (selected) Color.White else Color(0xFFB5BAC6),
                        fontSize = 10.sp,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                }
            }

            val profileSelected = selectedTab == 3
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(if (profileSelected) Color.White.copy(alpha = 0.18f) else Color.Transparent)
                    .clickable { onSelectTab(3) }
                    .padding(vertical = itemVertPad),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.app_icon_512),
                    contentDescription = strings.tabProfile,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                )
                Text(
                    text = strings.tabProfile,
                    color = if (profileSelected) Color.White else Color(0xFFB5BAC6),
                    fontSize = 10.sp,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
            }
        }
    }
}
