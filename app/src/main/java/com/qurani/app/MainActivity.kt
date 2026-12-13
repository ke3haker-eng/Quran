package com.qurani.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qurani.app.data.model.AppLanguage
import com.qurani.app.data.model.resolveThemeColors
import com.qurani.app.ui.i18n.stringsFor
import com.qurani.app.ui.screens.MicOnboardingDialog
import com.qurani.app.ui.screens.MushafScreen
import com.qurani.app.ui.screens.PracticeScreen
import com.qurani.app.ui.screens.ProfileScreen
import com.qurani.app.ui.screens.ScoresScreen
import com.qurani.app.ui.screens.SplashScreen
import com.qurani.app.ui.theme.QuraniFonts
import com.qurani.app.viewmodel.QuraniViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: QuraniViewModel = viewModel()
            val settings by vm.settings.collectAsState()
            val surahs by vm.surahs.collectAsState()
            val pages by vm.pages.collectAsState()
            val currentPage by vm.currentPageNumber.collectAsState()
            val activeWordIdx by vm.activeWordGlobalIndex.collectAsState()
            val missedWords by vm.missedWordIndices.collectAsState()
            val revealedHifz by vm.revealedHifzIndices.collectAsState()
            val playingSurah by vm.playingSurah.collectAsState()
            val searchResults by vm.searchResults.collectAsState()
            val customTexts by vm.customTexts.collectAsState()
            val sessions by vm.sessions.collectAsState()
            val weakAreas by vm.weakAreas.collectAsState()
            val voiceState by vm.voiceState.collectAsState()
            val lastHeardText by vm.lastHeardText.collectAsState()
            val mistakeAlert by vm.mistakeAlert.collectAsState()
            val bookmarks by vm.bookmarks.collectAsState()
            val ayahNotes by vm.ayahNotes.collectAsState()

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

            var showSplash by remember { mutableStateOf(true) }
            var selectedTab by remember { mutableIntStateOf(1) }
            var showMicPrompt by remember { mutableStateOf(false) }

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

            MaterialTheme {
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
                                0 -> PracticeScreen(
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
                                    voiceState = voiceState,
                                    onContinueMushaf = { selectedTab = 1 },
                                    onOpenPage = { pageNum ->
                                        vm.selectPage(pageNum)
                                        selectedTab = 1
                                    },
                                    onOpenSurah = { surahNum ->
                                        vm.jumpToSurah(surahNum)
                                        selectedTab = 1
                                    },
                                    onStartHifzRangeDrill = { surahNum, startAyah ->
                                        vm.startHifzRangeDrill(surahNum, startAyah)
                                        selectedTab = 1
                                    },
                                    onUpdateKhatmahDailyPages = { pagesPerDay ->
                                        vm.updateSettings { it.copy(khatmahDailyPages = pagesPerDay) }
                                    },
                                    onToggleSurahAudio = vm::toggleSurahAudio,
                                    onMarkWeakMastered = vm::markWeakAreaMastered,
                                    onSaveCustomText = vm::saveCustomText,
                                    onDeleteCustomText = vm::deleteCustomText,
                                    onToggleRecite = {
                                        if (hasMicPermission) vm.toggleRecitation() else showMicPrompt = true
                                    }
                                )
                                1 -> MushafScreen(
                                    pages = pages,
                                    surahs = surahs,
                                    currentPageNumber = currentPage,
                                    activeWordGlobalIndex = activeWordIdx,
                                    missedWordIndices = missedWords,
                                    revealedHifzIndices = revealedHifz,
                                    playingSurah = playingSurah,
                                    hasOfflineAudio = vm::hasOfflineAudio,
                                    settings = settings,
                                    themeColors = themeColors,
                                    strings = strings,
                                    voiceState = voiceState,
                                    lastHeardText = lastHeardText,
                                    mistakeAlert = mistakeAlert,
                                    bookmarks = bookmarks,
                                    ayahNotes = ayahNotes,
                                    searchResults = searchResults,
                                    onSelectPage = vm::selectPage,
                                    onSelectSurah = vm::jumpToSurah,
                                    onSelectJuz = vm::jumpToJuz,
                                    onWordTapped = vm::onWordTapped,
                                    onHintNextWord = vm::revealHintNextWord,
                                    onDismissMistakeAlert = vm::dismissMistakeAlert,
                                    onToggleBookmark = vm::toggleBookmark,
                                    onSaveAyahNote = vm::saveAyahNote,
                                    onToggleSurahAudio = vm::toggleSurahAudio,
                                    onToggleRecite = {
                                        if (hasMicPermission) {
                                            vm.toggleRecitation()
                                        } else {
                                            showMicPrompt = true
                                        }
                                    },
                                    onSearch = vm::searchQuran,
                                    onUpdateSettings = vm::updateSettings
                                )
                                2 -> ScoresScreen(
                                    sessions = sessions,
                                    themeColors = themeColors,
                                    strings = strings
                                )
                                3 -> ProfileScreen(
                                    settings = settings,
                                    themeColors = themeColors,
                                    strings = strings,
                                    onLanguageChange = vm::setLanguage,
                                    onDailyReminderChange = vm::setDailyReminder,
                                    onNameChange = { name -> vm.updateSettings { it.copy(userName = name) } }
                                )
                            }

                            FloatingBottomBar(
                                selectedTab = selectedTab,
                                strings = strings,
                                isDark = themeColors.isDark,
                                onSelectTab = { selectedTab = it },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 16.dp, vertical = 22.dp)
                            )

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
private fun FloatingBottomBar(
    selectedTab: Int,
    strings: com.qurani.app.ui.i18n.AppStrings,
    isDark: Boolean,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val barBg = if (isDark) Color(0xE622252E) else Color(0xEB2F333D)

    Surface(
        shape = RoundedCornerShape(34.dp),
        color = barBg,
        shadowElevation = 12.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(34.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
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
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = label,
                        tint = if (selected) Color.White else Color(0xFFB5BAC6),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = label,
                        color = if (selected) Color.White else Color(0xFFB5BAC6),
                        fontSize = 11.sp,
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
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.app_icon_512),
                    contentDescription = strings.tabProfile,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                )
                Text(
                    text = strings.tabProfile,
                    color = if (profileSelected) Color.White else Color(0xFFB5BAC6),
                    fontSize = 11.sp,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
            }
        }
    }
}
