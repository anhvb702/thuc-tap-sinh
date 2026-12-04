package com.loitu.yourrefri.feature.settings.ui

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import com.loitu.yourrefri.ui.components.MAX_READING_WIDTH_DP
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loitu.yourrefri.feature.notice.logic.DEFAULT_WEEKDAY_REMINDER_TIME
import com.loitu.yourrefri.feature.notice.logic.MealPreferenceMode
import com.loitu.yourrefri.feature.notice.logic.MealReminderConfig
import com.loitu.yourrefri.feature.notice.logic.WeekendReminderDay
import com.loitu.yourrefri.feature.recipe.logic.DietGoal
import com.loitu.yourrefri.feature.recipe.logic.DietRestriction
import com.loitu.yourrefri.feature.recipe.logic.FamilyPreferenceTag
import com.loitu.yourrefri.feature.recipe.logic.FamilyTasteProfile
import com.loitu.yourrefri.ui.theme.AppIcons
import com.loitu.yourrefri.ui.theme.AppTheme
import com.loitu.yourrefri.ui.theme.ThemeMode
import kotlinx.datetime.LocalTime

internal data class WeekdayReminderSettings(
    val weekdayTime: LocalTime = DEFAULT_WEEKDAY_REMINDER_TIME,
    val onWeekdayTimeChange: (LocalTime) -> Unit = {},
)

internal val LocalWeekdayReminderSettings = compositionLocalOf { WeekdayReminderSettings() }

@Composable
private fun MealReminderBlock(config: MealReminderConfig, onChange: (MealReminderConfig) -> Unit) {
    val context = LocalContext.current
    val lunchTitle = "Bữa trưa"
    ChipRow(
        lunchTitle,
        mealReminderSubtitle(config.lunchEnabled, config.lunchHour, config.lunchMinute, config.lunchMode),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ValueChip(
                text = reminderTimeLabel(config.lunchHour, config.lunchMinute),
                description = "Đổi giờ $lunchTitle",
                onClick = {
                    TimePickerDialog(
                        context,
                        { _, hour, minute -> onChange(config.copy(lunchHour = hour, lunchMinute = minute)) },
                        config.lunchHour,
                        config.lunchMinute,
                        true,
                    ).show()
                },
            )
            ToggleChip(config.lunchEnabled, lunchTitle) { onChange(config.copy(lunchEnabled = it)) }
        }
    }
    AnimatedVisibility(visible = config.lunchEnabled) {
        MealModeChips(config.lunchMode) { onChange(config.copy(lunchMode = it)) }
    }
    val dinnerTitle = "Bữa tối"
    ChipRow(
        dinnerTitle,
        mealReminderSubtitle(config.dinnerEnabled, config.dinnerHour, config.dinnerMinute, config.dinnerMode),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ValueChip(
                text = reminderTimeLabel(config.dinnerHour, config.dinnerMinute),
                description = "Đổi giờ $dinnerTitle",
                onClick = {
                    TimePickerDialog(
                        context,
                        { _, hour, minute -> onChange(config.copy(dinnerHour = hour, dinnerMinute = minute)) },
                        config.dinnerHour,
                        config.dinnerMinute,
                        true,
                    ).show()
                },
            )
            ToggleChip(config.dinnerEnabled, dinnerTitle) { onChange(config.copy(dinnerEnabled = it)) }
        }
    }
    AnimatedVisibility(visible = config.dinnerEnabled) {
        MealModeChips(config.dinnerMode) { onChange(config.copy(dinnerMode = it)) }
    }
    val suggestTitle = "Đổi gió ăn ngoài"
    val suggestSubtitle = "Nhắc nhẹ đi ăn ngoài khi nấu ở nhà nhiều bữa liên tiếp"
    ChipRow(suggestTitle, suggestSubtitle) {
        ToggleChip(config.suggestEatOutEnabled, suggestTitle) { onChange(config.copy(suggestEatOutEnabled = it)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MealModeChips(selected: MealPreferenceMode, onSelect: (MealPreferenceMode) -> Unit) {
    FlowRow(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (mode in MealPreferenceMode.entries) {
            SelectChip(text = mealModeChipLabel(mode), selected = mode == selected, onClick = { onSelect(mode) })
        }
    }
}

private fun mealModeChipLabel(mode: MealPreferenceMode): String = when (mode) {
    MealPreferenceMode.COOK_AT_HOME -> "Nhắc nấu món"
    MealPreferenceMode.EAT_OUT -> "Nhắc tìm quán"
}

internal fun mealReminderSubtitle(enabled: Boolean, hour: Int, minute: Int, mode: MealPreferenceMode): String =
    when {
        !enabled -> "Đang tắt"
        mode == MealPreferenceMode.COOK_AT_HOME -> "Nhắc gợi ý món nấu lúc ${reminderTimeLabel(hour, minute)}"
        else -> "Nhắc tìm quán gần đây lúc ${reminderTimeLabel(hour, minute)}"
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    reminderEnabled: Boolean = false,
    onReminderChanged: (Boolean) -> Unit = {},
    onTestReminder: () -> Unit = {},
    backupStatus: String? = null,
    restoreConfirmationPending: Boolean = false,
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    onConfirmRestore: () -> Unit = {},
    onCancelRestore: () -> Unit = {},
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    weeklyGoal: DietGoal = DietGoal.BALANCED,
    onWeeklyGoalChange: (DietGoal) -> Unit = {},
    weeklyPreferences: Set<FamilyPreferenceTag> = emptySet(),
    onWeeklyPreferencesChange: (Set<FamilyPreferenceTag>) -> Unit = {},
    dietRestriction: DietRestriction = DietRestriction.NONE,
    onDietRestrictionChange: (DietRestriction) -> Unit = {},
    appVersionName: String = "",
    sundayTime: LocalTime = LocalTime(8, 0),
    onSundayTimeChange: (LocalTime) -> Unit = {},
    tasteProfile: FamilyTasteProfile = FamilyTasteProfile(),
    onTasteProfileChange: (FamilyTasteProfile) -> Unit = {},
    weekdayTime: LocalTime = LocalWeekdayReminderSettings.current.weekdayTime,
    onWeekdayTimeChange: (LocalTime) -> Unit = LocalWeekdayReminderSettings.current.onWeekdayTimeChange,
    weekendDay: WeekendReminderDay = WeekendReminderDay.SUNDAY,
    onWeekendDayChange: (WeekendReminderDay) -> Unit = {},
    weekdayEnabled: Boolean = false,
    onWeekdayEnabledChange: (Boolean) -> Unit = {},
    mealReminderConfig: MealReminderConfig = MealReminderConfig(),
    onMealReminderConfigChange: (MealReminderConfig) -> Unit = {},
) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    if (restoreConfirmationPending) {
        AlertDialog(
            onDismissRequest = onCancelRestore,
            containerColor = colors.surface,
            title = { Text(SettingsBackupCopy.restoreTitle, color = colors.text) },
            text = { Text(SettingsBackupCopy.restoreWarning, color = colors.muted) },
            confirmButton = {
                Button(onClick = onConfirmRestore, modifier = Modifier.heightIn(min = 48.dp), colors = ButtonDefaults.buttonColors(containerColor = colors.cta, contentColor = colors.onCta)) {
                    Text(SettingsBackupCopy.restoreLabel, color = colors.onCta)
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelRestore, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(SettingsBackupCopy.cancelRestoreLabel, color = colors.ctaText)
                }
            },
        )
    }

    var requestedSheet by rememberSaveable { mutableStateOf<SettingsSheetType?>(null) }
    LaunchedEffect(restoreConfirmationPending) {
        requestedSheet = nextRequestedSheet(requestedSheet, restoreConfirmationPending)
    }
    val activeSheet = resolveActiveSheet(requestedSheet, restoreConfirmationPending)
    val closeSheet: () -> Unit = { requestedSheet = null }
    if (activeSheet == SettingsSheetType.TASTE) SettingsTasteSheet(
        dietRestriction, onDietRestrictionChange, weeklyPreferences, onWeeklyPreferencesChange,
        weeklyGoal, onWeeklyGoalChange, tasteProfile, onTasteProfileChange, onDismiss = closeSheet,
    )
    if (activeSheet == SettingsSheetType.DATA) SettingsDataSheet(
        themeMode, onThemeModeChange, backupStatus, onExportBackup, onImportBackup,
        onTestReminder, appVersionName, onDismiss = closeSheet,
    )

    Box(modifier.fillMaxSize().background(colors.background), contentAlignment = Alignment.TopCenter) {
    Column(
        modifier = Modifier
            .widthIn(max = MAX_READING_WIDTH_DP)
            .fillMaxWidth()
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = com.loitu.yourrefri.ui.LocalFloatingBarInset.current + 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(SettingsPresentation.title, fontSize = 27.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
        SETTINGS_MAIN_CARDS.forEach { card ->
            SettingsCard {
                when (card) {
                    SettingsMainCard.REMINDER -> {
                        SectionTitle(SettingsPresentation.reminderGroupTitle, AppIcons.Bell)
                        MealReminderBlock(mealReminderConfig, onMealReminderConfigChange)
                        HorizontalDivider(color = colors.line)
                        val weekendTitle = "Nhắc đi chợ cuối tuần"
                        ChipRow(weekendTitle, ReminderCopy.weekendSummary(weekendDay, sundayTime)) {
                            ToggleChip(reminderEnabled, weekendTitle, onReminderChanged)
                        }
                        AnimatedVisibility(visible = shouldShowSundayTimeRow(reminderEnabled)) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                FlowRow(
                                    modifier = Modifier.selectableGroup(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    for (day in WeekendReminderDay.entries) {
                                        SelectChip(
                                            text = ReminderCopy.weekendDayLabel(day),
                                            selected = day == weekendDay,
                                            onClick = { onWeekendDayChange(day) },
                                        )
                                    }
                                }
                                ChipRow("Giờ nhắc đi chợ") {
                                    ValueChip(
                                        text = reminderTimeLabel(sundayTime.hour, sundayTime.minute),
                                        description = "Đổi giờ nhắc đi chợ",
                                        onClick = {
                                            TimePickerDialog(
                                                context,
                                                { _, hour, minute -> onSundayTimeChange(LocalTime(hour, minute)) },
                                                sundayTime.hour,
                                                sundayTime.minute,
                                                true,
                                            ).show()
                                        },
                                    )
                                }
                            }
                        }
                        if (shouldShowInlineReminderPreview()) {
                            SecondaryButton(SETTINGS_PREVIEW_REMINDER_LABEL, SETTINGS_PREVIEW_REMINDER_LABEL, onTestReminder, AppIcons.Bell)
                        }
                    }
                    SettingsMainCard.TASTE_HABIT -> SettingsNavRow(
                        SettingsPresentation.tasteGroupTitle,
                        settingsTasteHabitSummary(dietRestriction, weeklyPreferences, weeklyGoal, tasteProfile),
                        AppIcons.Heart,
                    ) { requestedSheet = SettingsSheetType.TASTE }
                    SettingsMainCard.DATA_APP -> SettingsNavRow(
                        SETTINGS_DATA_TITLE, settingsDataSummary(themeMode, backupStatus), AppIcons.Save,
                    ) { requestedSheet = SettingsSheetType.DATA }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().background(colors.primarySoft, RoundedCornerShape(20.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(AppIcons.Lock, null, tint = colors.accentText, modifier = Modifier.size(16.dp))
                Text(SettingsPresentation.onDeviceBadge, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
            }
            Text(SettingsPresentation.onDeviceLine, fontSize = 14.sp, color = colors.text)
        }
    }
    }
}
