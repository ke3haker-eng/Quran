package com.qurani.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qurani.app.data.local.PrayerConfig
import com.qurani.app.data.local.PrayerDay
import com.qurani.app.data.local.PrayerKey
import com.qurani.app.data.local.PrayerTimesManager
import com.qurani.app.data.model.ThemeColors
import com.qurani.app.data.remote.AppUpdateInfo
import com.qurani.app.prayer.FridayKahfWorker
import com.qurani.app.prayer.PrayerMonthlySyncWorker
import com.qurani.app.prayer.PrayerNotificationHelper
import com.qurani.app.prayer.PrayerSoundPackManager
import com.qurani.app.ui.theme.QuraniFonts
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val EmeraldPrimary = Color(0xFF0F6A4A)
private val EmeraldDark = Color(0xFF0A4732)
private val EmeraldLight = Color(0xFF1A845E)
private val EmeraldSoft = Color(0xFFE7F4EE)

@Composable
fun AppUpdateDialog(
    updateInfo: AppUpdateInfo,
    isForced: Boolean,
    onDismiss: () -> Unit,
    onDownloadClick: (String) -> Unit
) {
    val context = LocalContext.current
    val uiFont = QuraniFonts.uiArabic(context)

    AlertDialog(
        onDismissRequest = { if (!isForced) onDismiss() },
        containerColor = Color.White,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(EmeraldPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "↓",
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    color = EmeraldSoft,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "v${updateInfo.latestVersionName}",
                        color = EmeraldPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = updateInfo.title,
                    color = Color(0xFF111827),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = uiFont,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = updateInfo.message,
                    color = Color(0xFF4B5563),
                    fontSize = 13.sp,
                    fontFamily = uiFont,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                if (updateInfo.changelog.isNotEmpty()) {
                    Surface(
                        color = Color(0xFFF3F8F5),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            updateInfo.changelog.forEach { item ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "•",
                                        color = EmeraldPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = item,
                                        color = Color(0xFF1F2937),
                                        fontSize = 12.5.sp,
                                        fontFamily = uiFont
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = { onDownloadClick(updateInfo.downloadUrl) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text(
                        text = "الانتقال لقناة التحديثات (تيليجرام)",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontFamily = uiFont,
                        fontSize = 14.sp
                    )
                }
                if (!isForced) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = "لاحقاً",
                            color = Color(0xFF6B7280),
                            fontFamily = uiFont,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    )
}

@Composable
fun PrayerTimesScreen(
    themeColors: ThemeColors,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiFont = QuraniFonts.uiArabic(context)

    var config by remember { mutableStateOf(PrayerTimesManager.loadConfig(context)) }
    var monthDays by remember { mutableStateOf(PrayerTimesManager.loadMonthlyCache(context)) }
    var isSyncing by remember { mutableStateOf(false) }
    var syncError by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Today, 1=Month, 2=Settings
    var showCityDialog by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }

    val soundPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "نغمة مخصصة"
            val updated = config.copy(
                customSoundUri = uri.toString(),
                customSoundName = displayName
            )
            config = updated
            PrayerTimesManager.saveConfig(context, updated)
            PrayerNotificationHelper.scheduleNextPrePrayerAlarm(context)
            Toast.makeText(context, "تم اختيار صوت التنبيه بنجاح", Toast.LENGTH_SHORT).show()
        }
    }

    fun applyConfig(next: PrayerConfig, resync: Boolean = false) {
        config = next
        PrayerTimesManager.saveConfig(context, next)
        PrayerNotificationHelper.showOrUpdateDailyNotification(context)
        PrayerNotificationHelper.scheduleNextPrePrayerAlarm(context)
        FridayKahfWorker.syncSchedule(context)
        if (resync) {
            scope.launch {
                isSyncing = true
                syncError = null
                val res = PrayerTimesManager.syncCurrentMonth(context, next)
                isSyncing = false
                if (res.isSuccess) {
                    monthDays = res.getOrDefault(emptyList())
                    PrayerNotificationHelper.showOrUpdateDailyNotification(context)
                    PrayerNotificationHelper.scheduleNextPrePrayerAlarm(context)
                    PrayerMonthlySyncWorker.schedule(context)
                    Toast.makeText(context, "تم تحديث جدول الشهر بنجاح", Toast.LENGTH_SHORT).show()
                } else {
                    val reason = res.exceptionOrNull()?.message?.take(60) ?: "خطأ غير معروف"
                    syncError = "تعذر التحديث الآن ($reason)"
                }
            }
        }
    }

    // Refresh countdown every 30 seconds
    LaunchedEffect(Unit) {
        if (monthDays.isEmpty() || !PrayerTimesManager.isCurrentMonthCached(context)) {
            isSyncing = true
            val res = PrayerTimesManager.syncCurrentMonth(context, config)
            isSyncing = false
            if (res.isSuccess) {
                monthDays = res.getOrDefault(emptyList())
                PrayerNotificationHelper.showOrUpdateDailyNotification(context)
                PrayerNotificationHelper.scheduleNextPrePrayerAlarm(context)
                PrayerMonthlySyncWorker.schedule(context)
            }
        } else {
            PrayerNotificationHelper.showOrUpdateDailyNotification(context)
            PrayerNotificationHelper.scheduleNextPrePrayerAlarm(context)
        }
        while (true) {
            delay(30_000L)
            tick++
        }
    }

    val today = remember(monthDays, tick) { PrayerTimesManager.getToday(context) }
    val nextPrayer = remember(monthDays, config, tick) { PrayerTimesManager.getNextPrayer(context, config) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(themeColors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = themeColors.surfaceElevated,
                modifier = Modifier
                    .size(40.dp)
                    .border(1.dp, themeColors.border, CircleShape)
                    .clickable { onBack() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "→",
                        color = themeColors.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "مواعيد الصلاة",
                    color = themeColors.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = uiFont
                )
                Text(
                    text = config.displayLocationAr,
                    color = themeColors.textSecondary,
                    fontSize = 11.5.sp,
                    fontFamily = uiFont
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = EmeraldSoft,
                modifier = Modifier.clickable { showCityDialog = true }
            ) {
                Text(
                    text = "تغيير",
                    color = EmeraldPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = uiFont,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        // Sub-tab switcher: اليوم | الشهر | الإعدادات
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(themeColors.surfaceElevated)
                .border(1.dp, themeColors.border, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val tabs = listOf("اليوم", "الشهر", "الإعدادات")
            tabs.forEachIndexed { idx, label ->
                val active = selectedTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) EmeraldPrimary else Color.Transparent)
                        .clickable { selectedTab = idx }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (active) Color.White else themeColors.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        fontFamily = uiFont
                    )
                }
            }
        }

        if (isSyncing) {
            LinearProgressIndicator(
                color = EmeraldPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        if (syncError != null) {
            Text(
                text = syncError ?: "",
                color = Color(0xFFB45309),
                fontSize = 12.sp,
                fontFamily = uiFont,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> TodayPrayerTab(
                    today = today,
                    nextPrayer = nextPrayer,
                    config = config,
                    themeColors = themeColors,
                    uiFont = uiFont,
                    isSyncing = isSyncing,
                    onRefresh = { applyConfig(config, resync = true) }
                )
                1 -> MonthlyPrayerTab(
                    monthDays = monthDays,
                    todayKey = today?.dateKey,
                    config = config,
                    themeColors = themeColors,
                    uiFont = uiFont,
                    onRefresh = { applyConfig(config, resync = true) }
                )
                2 -> PrayerSettingsTab(
                    config = config,
                    themeColors = themeColors,
                    uiFont = uiFont,
                    showAdvanced = showAdvanced,
                    onToggleAdvanced = { showAdvanced = !showAdvanced },
                    onPickCity = { showCityDialog = true },
                    onRefreshMonth = { applyConfig(config, resync = true) },
                    onPickSound = { soundPicker.launch(arrayOf("audio/*")) },
                    onResetSound = {
                        applyConfig(config.copy(customSoundUri = null, customSoundName = null))
                    },
                    onUpdateConfig = { next, resync -> applyConfig(next, resync = resync) }
                )
            }
            Spacer(modifier = Modifier.height(48.dp))
        }
    }

    if (showCityDialog) {
        AlertDialog(
            onDismissRequest = { showCityDialog = false },
            title = {
                Text(
                    text = "اختر المدينة والمنطقة الزمنية",
                    fontWeight = FontWeight.Bold,
                    fontFamily = uiFont
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PrayerTimesManager.PRESET_CITIES.forEach { preset ->
                        val selected = preset.city == config.city && preset.country == config.country
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) EmeraldSoft else themeColors.surfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    if (selected) EmeraldPrimary else themeColors.border,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    showCityDialog = false
                                    applyConfig(
                                        config.copy(
                                            city = preset.city,
                                            country = preset.country,
                                            displayLocationAr = preset.labelAr,
                                            calculationMethod = preset.defaultMethod
                                        ),
                                        resync = true
                                    )
                                }
                        ) {
                            Text(
                                text = preset.labelAr,
                                color = if (selected) EmeraldPrimary else themeColors.textPrimary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontFamily = uiFont,
                                fontSize = 13.5.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCityDialog = false }) {
                    Text(text = "إغلاق", fontFamily = uiFont)
                }
            }
        )
    }
}

@Composable
private fun TodayPrayerTab(
    today: PrayerDay?,
    nextPrayer: com.qurani.app.data.local.NextPrayerInfo?,
    config: PrayerConfig,
    themeColors: ThemeColors,
    uiFont: androidx.compose.ui.text.font.FontFamily,
    isSyncing: Boolean,
    onRefresh: () -> Unit
) {
    // Hero Next Prayer Card
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(listOf(EmeraldLight, EmeraldPrimary, EmeraldDark))
            )
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (today != null) {
                Text(
                    text = "${today.dayNameAr} • ${today.hijriLabel}",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    fontFamily = uiFont
                )
            }
            if (nextPrayer != null) {
                val h = nextPrayer.remainingMinutes / 60
                val m = nextPrayer.remainingMinutes % 60
                val countdown = if (h > 0) "بعد $h ساعة و $m دقيقة" else "بعد $m دقيقة"
                Text(
                    text = "الصلاة القادمة: ${nextPrayer.key.labelAr}",
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 14.sp,
                    fontFamily = uiFont
                )
                Text(
                    text = PrayerTimesManager.format12HourAr(nextPrayer.timeText),
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = countdown,
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = uiFont,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { nextPrayer.progressFraction },
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            } else {
                Text(
                    text = if (isSyncing) "جاري تحميل جدول الشهر..." else "اضغط لتحديث مواعيد الشهر (أوفلاين)",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontFamily = uiFont
                )
                if (!isSyncing) {
                    Button(
                        onClick = onRefresh,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "تحميل مواعيد الشهر",
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.Bold,
                            fontFamily = uiFont
                        )
                    }
                }
            }
        }
    }

    if (today != null) {
        Surface(
            color = themeColors.surfaceElevated,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, themeColors.border, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PrayerKey.entries.forEachIndexed { idx, key ->
                    val isNext = nextPrayer?.key == key
                    val formatted = PrayerTimesManager.format12HourAr(
                        PrayerTimesManager.getAdjustedTimeFor(today, key, config)
                    )
                    Surface(
                        color = if (isNext) EmeraldSoft else Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = key.labelAr,
                                color = if (isNext) EmeraldPrimary else themeColors.textPrimary,
                                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 15.sp,
                                fontFamily = uiFont
                            )
                            Text(
                                text = formatted,
                                color = if (isNext) EmeraldPrimary else themeColors.textPrimary,
                                fontWeight = if (isNext) FontWeight.Bold else FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                        }
                    }
                    if (idx == 0) {
                        val sunrise = PrayerTimesManager.format12HourAr(
                            PrayerTimesManager.getAdjustedSunrise(today, config)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "الشروق",
                                color = themeColors.textSecondary,
                                fontSize = 12.sp,
                                fontFamily = uiFont
                            )
                            Text(
                                text = sunrise,
                                color = themeColors.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    if (idx < PrayerKey.entries.lastIndex) {
                        HorizontalDivider(color = themeColors.border.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyPrayerTab(
    monthDays: List<PrayerDay>,
    todayKey: String?,
    config: PrayerConfig,
    themeColors: ThemeColors,
    uiFont: androidx.compose.ui.text.font.FontFamily,
    onRefresh: () -> Unit
) {
    Surface(
        color = EmeraldSoft,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (monthDays.isNotEmpty()) "محدّث أوفلاين (${monthDays.size} يوماً)" else "لا يوجد جدول محفوظ بعد",
                color = EmeraldPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = uiFont
            )
            Text(
                text = "تحديث الآن",
                color = EmeraldDark,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = uiFont,
                modifier = Modifier.clickable { onRefresh() }
            )
        }
    }

    if (monthDays.isEmpty()) return

    Surface(
        color = themeColors.surfaceElevated,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, themeColors.border, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("اليوم", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = themeColors.textSecondary, fontFamily = uiFont, modifier = Modifier.weight(1.3f))
                Text("فجر", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = themeColors.textSecondary, fontFamily = uiFont, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text("ظهر", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = themeColors.textSecondary, fontFamily = uiFont, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text("عصر", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = themeColors.textSecondary, fontFamily = uiFont, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text("مغرب", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = themeColors.textSecondary, fontFamily = uiFont, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text("عشاء", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = themeColors.textSecondary, fontFamily = uiFont, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            }
            HorizontalDivider(color = themeColors.border)
            monthDays.forEach { d ->
                val isToday = d.dateKey == todayKey
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isToday) EmeraldSoft else Color.Transparent)
                        .padding(vertical = 7.dp, horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${d.dayNumber} ${d.dayNameAr}",
                        fontSize = 11.sp,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                        color = if (isToday) EmeraldPrimary else themeColors.textPrimary,
                        fontFamily = uiFont,
                        modifier = Modifier.weight(1.3f)
                    )
                    Text(PrayerTimesManager.getAdjustedTimeFor(d, PrayerKey.FAJR, config), fontSize = 10.5.sp, color = themeColors.textPrimary, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Text(PrayerTimesManager.getAdjustedTimeFor(d, PrayerKey.DHUHR, config), fontSize = 10.5.sp, color = themeColors.textPrimary, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Text(PrayerTimesManager.getAdjustedTimeFor(d, PrayerKey.ASR, config), fontSize = 10.5.sp, color = themeColors.textPrimary, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Text(PrayerTimesManager.getAdjustedTimeFor(d, PrayerKey.MAGHRIB, config), fontSize = 10.5.sp, color = themeColors.textPrimary, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Text(PrayerTimesManager.getAdjustedTimeFor(d, PrayerKey.ISHA, config), fontSize = 10.5.sp, color = themeColors.textPrimary, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                }
                HorizontalDivider(color = themeColors.border.copy(alpha = 0.4f))
            }
        }
    }
}

@Composable
private fun PrayerSettingsTab(
    config: PrayerConfig,
    themeColors: ThemeColors,
    uiFont: androidx.compose.ui.text.font.FontFamily,
    showAdvanced: Boolean,
    onToggleAdvanced: () -> Unit,
    onPickCity: () -> Unit,
    onRefreshMonth: () -> Unit,
    onPickSound: () -> Unit,
    onResetSound: () -> Unit,
    onUpdateConfig: (PrayerConfig, Boolean) -> Unit
) {
    val context = LocalContext.current
    val lastSyncMs = remember { PrayerTimesManager.getLastSyncMillis(context) }
    val lastSyncLabel = remember(lastSyncMs) {
        if (lastSyncMs <= 0L) "لم يتم التحديث بعد"
        else SimpleDateFormat("dd/MM HH:mm", Locale.US).format(Date(lastSyncMs))
    }

    // Card 1: Location & Monthly Sync
    Surface(
        color = themeColors.surfaceElevated,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, themeColors.border, RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "الموقع والمنطقة الزمنية",
                color = themeColors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = uiFont
            )
            Surface(
                color = themeColors.background,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, themeColors.border, RoundedCornerShape(12.dp))
                    .clickable { onPickCity() }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = config.displayLocationAr,
                        color = themeColors.textPrimary,
                        fontSize = 13.5.sp,
                        fontFamily = uiFont
                    )
                    Text("تغيير", color = EmeraldPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = uiFont)
                }
            }
            OutlinedButton(
                onClick = onRefreshMonth,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "تحديث جدول الشهر (متصل أوفلاين)",
                    color = EmeraldPrimary,
                    fontWeight = FontWeight.Bold,
                    fontFamily = uiFont,
                    fontSize = 13.sp
                )
            }
            Text(
                text = "آخر تحديث: $lastSyncLabel",
                color = themeColors.textSecondary,
                fontSize = 11.5.sp,
                fontFamily = uiFont,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }

    // Card 2: Notifications & Sounds
    Surface(
        color = themeColors.surfaceElevated,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, themeColors.border, RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "التنبيهات والأصوات",
                color = themeColors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = uiFont
            )
            PrayerSwitchRow(
                title = "إشعار اليوم الموحّد الدائم",
                checked = config.persistentNotification,
                themeColors = themeColors,
                uiFont = uiFont,
                onCheckedChange = { onUpdateConfig(config.copy(persistentNotification = it), false) }
            )
            PrayerSwitchRow(
                title = "تنبيه ما قبل الصلاة",
                checked = config.preAlertEnabled,
                themeColors = themeColors,
                uiFont = uiFont,
                onCheckedChange = { onUpdateConfig(config.copy(preAlertEnabled = it), false) }
            )
            if (config.preAlertEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(5, 10, 15, 20, 30).forEach { mins ->
                        val active = config.preAlertMinutes == mins
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) EmeraldPrimary else themeColors.background,
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, if (active) EmeraldPrimary else themeColors.border, RoundedCornerShape(10.dp))
                                .clickable { onUpdateConfig(config.copy(preAlertMinutes = mins), false) }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 7.dp)) {
                                Text(
                                    text = "$mins د",
                                    color = if (active) Color.White else themeColors.textPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    fontFamily = uiFont
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = themeColors.border.copy(alpha = 0.5f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPickSound() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "صوت التنبيه المخصص",
                        color = themeColors.textPrimary,
                        fontSize = 13.5.sp,
                        fontFamily = uiFont
                    )
                    Text(
                        text = config.customSoundName ?: "نغمة النظام الافتراضية (اضغط لاختيار ملف)",
                        color = themeColors.textSecondary,
                        fontSize = 11.5.sp,
                        fontFamily = uiFont
                    )
                }
                if (config.customSoundUri != null) {
                    TextButton(onClick = onResetSound) {
                        Text("إلغاء", color = Color(0xFFB91C1C), fontSize = 12.sp, fontFamily = uiFont)
                    }
                } else {
                    Text("اختيار", color = EmeraldPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = uiFont)
                }
            }
            HorizontalDivider(color = themeColors.border.copy(alpha = 0.5f))
            PrayerSwitchRow(
                title = "تذكير سورة الكهف الجمعة",
                checked = config.fridayKahfReminder,
                themeColors = themeColors,
                uiFont = uiFont,
                onCheckedChange = { onUpdateConfig(config.copy(fridayKahfReminder = it), false) }
            )
            PrayerSwitchRow(
                title = "وضع الصامت وقت الصلاة (15 د)",
                checked = config.silentDuringPrayer,
                themeColors = themeColors,
                uiFont = uiFont,
                onCheckedChange = { enabled ->
                    if (enabled && !PrayerNotificationHelper.hasDndPermission(context)) {
                        Toast.makeText(
                            context,
                            "يرجى منح إذن عدم الإزعاج لتفعيل الصامت التلقائي وقت الصلاة",
                            Toast.LENGTH_LONG
                        ).show()
                        PrayerNotificationHelper.openDndSettings(context)
                    }
                    onUpdateConfig(config.copy(silentDuringPrayer = enabled), false)
                }
            )
        }
    }

    // Card 2b: Downloadable Adhan / Takbeer Alert Sounds (once, offline)
    var downloadingSoundId by remember { mutableStateOf<String?>(null) }
    var previewingSoundId by remember { mutableStateOf<String?>(null) }
    val soundScope = rememberCoroutineScope()
    Surface(
        color = themeColors.surfaceElevated,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, themeColors.border, RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "أصوات أذان وتكبير (تحميل مرة واحدة)",
                color = themeColors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = uiFont
            )
            PrayerSoundPackManager.PRESETS.forEach { preset ->
                val isDownloaded = remember(downloadingSoundId) { PrayerSoundPackManager.isDownloaded(context, preset.id) }
                val isSelected = config.customSoundName == preset.titleAr
                val isDownloading = downloadingSoundId == preset.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) EmeraldSoft else themeColors.background)
                        .border(1.dp, if (isSelected) EmeraldPrimary else themeColors.border, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = preset.titleAr,
                            color = if (isSelected) EmeraldPrimary else themeColors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = uiFont
                        )
                        Text(
                            text = if (isDownloaded) "محمّل أوفلاين • اضغط للتفعيل" else preset.subtitleAr,
                            color = themeColors.textSecondary,
                            fontSize = 11.sp,
                            fontFamily = uiFont
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (isDownloaded) {
                            TextButton(onClick = {
                                if (previewingSoundId == preset.id) {
                                    PrayerSoundPackManager.stopPreview()
                                    previewingSoundId = null
                                } else {
                                    if (PrayerSoundPackManager.togglePreview(context, preset.id)) {
                                        previewingSoundId = preset.id
                                    }
                                }
                            }) {
                                Text(
                                    text = if (previewingSoundId == preset.id) "إيقاف" else "سماع",
                                    color = EmeraldPrimary,
                                    fontSize = 11.5.sp,
                                    fontFamily = uiFont
                                )
                            }
                        }
                        if (isDownloading) {
                            CircularProgressIndicator(
                                color = EmeraldPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) EmeraldPrimary else EmeraldSoft,
                                modifier = Modifier.clickable {
                                    if (isDownloaded) {
                                        val uri = PrayerSoundPackManager.getContentUri(context, preset.id)
                                        if (uri != null) {
                                            onUpdateConfig(
                                                config.copy(customSoundUri = uri.toString(), customSoundName = preset.titleAr),
                                                false
                                            )
                                            Toast.makeText(context, "تم تفعيل ${preset.titleAr}", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        soundScope.launch {
                                            downloadingSoundId = preset.id
                                            val res = PrayerSoundPackManager.downloadOnce(context, preset)
                                            downloadingSoundId = null
                                            if (res.isSuccess) {
                                                val uri = res.getOrNull()
                                                if (uri != null) {
                                                    onUpdateConfig(
                                                        config.copy(customSoundUri = uri.toString(), customSoundName = preset.titleAr),
                                                        false
                                                    )
                                                }
                                                Toast.makeText(context, "تم التحميل والتفعيل بنجاح", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "تعذر تحميل الصوت الآن", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                }
                            ) {
                                Text(
                                    text = when {
                                        isSelected -> "مفعّل"
                                        isDownloaded -> "تفعيل"
                                        else -> "تحميل"
                                    },
                                    color = if (isSelected) Color.White else EmeraldPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = uiFont,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Card 3: Expandable Advanced Settings
    Surface(
        color = themeColors.surfaceElevated,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, themeColors.border, RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleAdvanced() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "إعدادات متقدمة",
                        color = themeColors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = uiFont
                    )
                    Text(
                        text = "طريقة الحساب • مذهب العصر • تعديل الدقائق",
                        color = themeColors.textSecondary,
                        fontSize = 11.5.sp,
                        fontFamily = uiFont
                    )
                }
                Text(
                    text = if (showAdvanced) "▲" else "▼",
                    color = themeColors.textSecondary,
                    fontSize = 12.sp
                )
            }
            AnimatedVisibility(visible = showAdvanced) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = themeColors.border.copy(alpha = 0.5f))
                    Text("طريقة الحساب", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = themeColors.textPrimary, fontFamily = uiFont)
                    PrayerTimesManager.CALCULATION_METHODS.forEach { (code, name) ->
                        val active = config.calculationMethod == code
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) EmeraldSoft else themeColors.background,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, if (active) EmeraldPrimary else themeColors.border, RoundedCornerShape(10.dp))
                                .clickable { onUpdateConfig(config.copy(calculationMethod = code), true) }
                        ) {
                            Text(
                                text = name,
                                color = if (active) EmeraldPrimary else themeColors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                fontFamily = uiFont,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                    Text("مذهب صلاة العصر", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = themeColors.textPrimary, fontFamily = uiFont)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(0 to "الجمهور (شافعي)", 1 to "الحنفي").forEach { (school, label) ->
                            val active = config.asrSchool == school
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) EmeraldPrimary else themeColors.background,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, if (active) EmeraldPrimary else themeColors.border, RoundedCornerShape(10.dp))
                                    .clickable { onUpdateConfig(config.copy(asrSchool = school), true) }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text(
                                        text = label,
                                        color = if (active) Color.White else themeColors.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                        fontFamily = uiFont
                                    )
                                }
                            }
                        }
                    }
                    PrayerSwitchRow(
                        title = "التوقيت الصيفي اليدوي (+1 ساعة)",
                        checked = config.dstOffsetHours == 1,
                        themeColors = themeColors,
                        uiFont = uiFont,
                        onCheckedChange = { onUpdateConfig(config.copy(dstOffsetHours = if (it) 1 else 0), false) }
                    )
                    Text("تعديل يدوي بالدقائق", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = themeColors.textPrimary, fontFamily = uiFont)
                    OffsetRow("الفجر", config.offsetFajr, themeColors, uiFont) { onUpdateConfig(config.copy(offsetFajr = it), false) }
                    OffsetRow("الظهر", config.offsetDhuhr, themeColors, uiFont) { onUpdateConfig(config.copy(offsetDhuhr = it), false) }
                    OffsetRow("العصر", config.offsetAsr, themeColors, uiFont) { onUpdateConfig(config.copy(offsetAsr = it), false) }
                    OffsetRow("المغرب", config.offsetMaghrib, themeColors, uiFont) { onUpdateConfig(config.copy(offsetMaghrib = it), false) }
                    OffsetRow("العشاء", config.offsetIsha, themeColors, uiFont) { onUpdateConfig(config.copy(offsetIsha = it), false) }
                }
            }
        }
    }
}

@Composable
private fun PrayerSwitchRow(
    title: String,
    checked: Boolean,
    themeColors: ThemeColors,
    uiFont: androidx.compose.ui.text.font.FontFamily,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = themeColors.textPrimary,
            fontSize = 13.5.sp,
            fontFamily = uiFont,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = EmeraldPrimary
            )
        )
    }
}

@Composable
private fun OffsetRow(
    label: String,
    value: Int,
    themeColors: ThemeColors,
    uiFont: androidx.compose.ui.text.font.FontFamily,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = themeColors.textPrimary, fontSize = 13.sp, fontFamily = uiFont)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = themeColors.background,
                modifier = Modifier
                    .size(28.dp)
                    .border(1.dp, themeColors.border, CircleShape)
                    .clickable { onChange((value - 1).coerceIn(-15, 15)) }
            ) {
                Box(contentAlignment = Alignment.Center) { Text("-", fontWeight = FontWeight.Bold, color = themeColors.textPrimary) }
            }
            Text(
                text = if (value > 0) "+$value د" else "$value د",
                color = EmeraldPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                modifier = Modifier.width(42.dp),
                textAlign = TextAlign.Center
            )
            Surface(
                shape = CircleShape,
                color = themeColors.background,
                modifier = Modifier
                    .size(28.dp)
                    .border(1.dp, themeColors.border, CircleShape)
                    .clickable { onChange((value + 1).coerceIn(-15, 15)) }
            ) {
                Box(contentAlignment = Alignment.Center) { Text("+", fontWeight = FontWeight.Bold, color = themeColors.textPrimary) }
            }
        }
    }
}


@Composable
fun PracticePrayerTimesCard(
    onOpenPrayerTimes: () -> Unit
) {
    val context = LocalContext.current
    val uiFont = QuraniFonts.uiArabic(context)
    var tick by remember { mutableIntStateOf(0) }
    val config = remember(tick) { PrayerTimesManager.loadConfig(context) }
    val today = remember(tick) { PrayerTimesManager.getToday(context) }
    val next = remember(config, today, tick) { PrayerTimesManager.getNextPrayer(context, config) }

    LaunchedEffect(Unit) {
        if (PrayerTimesManager.loadMonthlyCache(context).isEmpty()) {
            PrayerTimesManager.syncCurrentMonth(context, config)
            tick++
        }
        while (true) {
            kotlinx.coroutines.delay(1000L)
            tick++
        }
    }

    val remainingSeconds = remember(next, tick) {
        if (next == null) 0L else ((next.triggerMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
    }
    val hh = remainingSeconds / 3600L
    val mm = (remainingSeconds % 3600L) / 60L
    val ss = remainingSeconds % 60L
    val liveCountdown = String.format(Locale.US, "%d : %02d : %02d", hh, mm, ss)
    val limeGreen = Color(0xFF7CF03A)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0A2239), Color(0xFF0D2E2E), Color(0xFF0B3B2D))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
            .clickable { onOpenPrayerTimes() }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = config.displayLocationAr.substringBefore("،"),
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = uiFont
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = today?.let { "${it.dayNameAr} ${it.gregorianLabel}" } ?: "مواعيد الصلاة",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        fontFamily = uiFont
                    )
                    if (!today?.hijriLabel.isNullOrBlank()) {
                        Text(
                            text = today?.hijriLabel ?: "",
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = uiFont
                        )
                    }
                }
            }

            if (next != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${next.key.labelAr} بعد  ",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = uiFont
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = liveCountdown,
                            color = limeGreen,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            } else {
                Text(
                    text = "اضغط لعرض وتحديث مواعيد الصلاة",
                    color = limeGreen,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = uiFont,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            if (today != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val items = listOf(
                        Triple("الفجر", PrayerTimesManager.getAdjustedTimeFor(today, PrayerKey.FAJR, config), next?.key == PrayerKey.FAJR),
                        Triple("الشروق", PrayerTimesManager.getAdjustedSunrise(today, config), false),
                        Triple("الظهر", PrayerTimesManager.getAdjustedTimeFor(today, PrayerKey.DHUHR, config), next?.key == PrayerKey.DHUHR),
                        Triple("العصر", PrayerTimesManager.getAdjustedTimeFor(today, PrayerKey.ASR, config), next?.key == PrayerKey.ASR),
                        Triple("المغرب", PrayerTimesManager.getAdjustedTimeFor(today, PrayerKey.MAGHRIB, config), next?.key == PrayerKey.MAGHRIB),
                        Triple("العشاء", PrayerTimesManager.getAdjustedTimeFor(today, PrayerKey.ISHA, config), next?.key == PrayerKey.ISHA)
                    )
                    items.forEach { (label, timeText, isActive) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(
                                text = label,
                                color = if (isActive) limeGreen else Color.White.copy(alpha = 0.72f),
                                fontSize = 10.5.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                fontFamily = uiFont
                            )
                            Text(
                                text = timeText,
                                color = if (isActive) limeGreen else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
