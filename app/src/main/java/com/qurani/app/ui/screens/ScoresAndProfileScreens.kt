package com.qurani.app.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qurani.app.R
import com.qurani.app.data.local.RecitationSessionEntity
import com.qurani.app.data.model.AppLanguage
import com.qurani.app.data.model.RecitationSettings
import com.qurani.app.data.model.ThemeColors
import com.qurani.app.ui.i18n.AppStrings
import com.qurani.app.ui.theme.QuraniFonts

@Composable
fun ScoresScreen(
    sessions: List<RecitationSessionEntity>,
    themeColors: ThemeColors,
    strings: AppStrings
) {
    val context = LocalContext.current
    val totalXp = sessions.sumOf { it.xpEarned }
    val totalAyat = sessions.sumOf { it.ayahCount }
    val totalMinutes = (sessions.sumOf { it.durationSeconds } / 60)
    val totalSessions = sessions.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (themeColors.isDark) {
                        listOf(Color(0xFF172252), Color(0xFF0D1330), themeColors.background)
                    } else {
                        listOf(Color(0xFFE7EEFF), themeColors.background)
                    }
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(top = 56.dp, start = 20.dp, end = 20.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_scores),
            contentDescription = null,
            tint = Color(0xFF9BB4FF),
            modifier = Modifier.size(44.dp)
        )
        Text(
            text = strings.scoresTitle,
            color = themeColors.textPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = QuraniFonts.uiArabic(context)
        )

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = themeColors.surface.copy(alpha = 0.85f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, themeColors.border, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ScoreRow(strings.totalXp, "$totalXp", themeColors)
                ScoreRow(strings.totalAyat, "$totalAyat", themeColors)
                ScoreRow(strings.totalMinutes, "$totalMinutes", themeColors)
                ScoreRow(strings.totalSessions, "$totalSessions", themeColors)
            }
        }
    }
}

@Composable
private fun ScoreRow(label: String, value: String, themeColors: ThemeColors) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = themeColors.textPrimary,
            fontSize = 15.sp,
            fontFamily = QuraniFonts.uiArabic(context)
        )
        Text(
            text = value,
            color = themeColors.accent,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = QuraniFonts.uiArabic(context)
        )
    }
}

@Composable
fun ProfileScreen(
    settings: RecitationSettings,
    themeColors: ThemeColors,
    strings: AppStrings,
    onLanguageChange: (AppLanguage) -> Unit,
    onDailyReminderChange: (Boolean) -> Unit,
    onNameChange: (String) -> Unit,
    onResetDefaults: () -> Unit
) {
    val context = LocalContext.current
    var nameInput by remember(settings.userName) { mutableStateOf(settings.userName) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var resetNotice by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(themeColors.background)
            .verticalScroll(rememberScrollState())
            .padding(top = 54.dp, start = 20.dp, end = 20.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.app_icon_512),
                contentDescription = strings.appName,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
            )
            Column {
                Text(
                    text = settings.userName,
                    color = themeColors.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                Text(
                    text = strings.appName,
                    color = themeColors.textSecondary,
                    fontSize = 13.sp,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
            }
        }

        // User Name Input
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = themeColors.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, themeColors.border, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.userNameLabel,
                    color = themeColors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = {
                        nameInput = it
                        onNameChange(it)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = themeColors.textPrimary,
                        unfocusedTextColor = themeColors.textPrimary,
                        focusedBorderColor = themeColors.accent,
                        unfocusedBorderColor = themeColors.border,
                        cursorColor = themeColors.accent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Language Switcher (Arabic RTL / English LTR)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = themeColors.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, themeColors.border, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(painterResource(R.drawable.ic_language), null, tint = themeColors.accent)
                    Text(
                        text = strings.languageSetting,
                        color = themeColors.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(themeColors.surfaceElevated)
                        .padding(4.dp)
                ) {
                    listOf(
                        AppLanguage.AR to "العربية",
                        AppLanguage.EN to "English"
                    ).forEach { (lang, label) ->
                        val selected = settings.language == lang
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) themeColors.surface else Color.Transparent)
                                .clickable { onLanguageChange(lang) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = themeColors.textPrimary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                fontFamily = QuraniFonts.uiArabic(context)
                            )
                        }
                    }
                }
            }
        }

        // Daily Reminders
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = themeColors.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, themeColors.border, RoundedCornerShape(22.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(painterResource(R.drawable.ic_bell), null, tint = themeColors.textPrimary)
                    Column {
                        Text(
                            text = strings.dailyReminders,
                            color = themeColors.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                        Text(
                            text = strings.dailyRemindersDesc,
                            color = themeColors.textSecondary,
                            fontSize = 12.sp,
                            fontFamily = QuraniFonts.uiArabic(context)
                        )
                    }
                }
                Switch(
                    checked = settings.dailyReminderEnabled,
                    onCheckedChange = onDailyReminderChange
                )
            }
        }

        // Reset to Default Settings Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = themeColors.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, themeColors.border, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.resetToDefaults,
                    color = themeColors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                Text(
                    text = strings.resetToDefaultsDesc,
                    color = themeColors.textSecondary,
                    fontSize = 12.sp,
                    fontFamily = QuraniFonts.uiArabic(context)
                )
                OutlinedButton(
                    onClick = { showResetConfirm = true },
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
                if (resetNotice) {
                    Text(
                        text = strings.resetDoneMsg,
                        color = themeColors.accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                }
            }
        }

        if (showResetConfirm) {
            AlertDialog(
                onDismissRequest = { showResetConfirm = false },
                containerColor = themeColors.surface,
                title = {
                    Text(
                        text = strings.resetConfirmTitle,
                        color = themeColors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                },
                text = {
                    Text(
                        text = strings.resetConfirmBody,
                        color = themeColors.textSecondary,
                        fontFamily = QuraniFonts.uiArabic(context)
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        showResetConfirm = false
                        onResetDefaults()
                        resetNotice = true
                    }) {
                        Text(strings.resetConfirmBtn, fontFamily = QuraniFonts.uiArabic(context))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetConfirm = false }) {
                        Text(strings.cancelBtn, color = themeColors.textPrimary, fontFamily = QuraniFonts.uiArabic(context))
                    }
                }
            )
        }
    }
}
