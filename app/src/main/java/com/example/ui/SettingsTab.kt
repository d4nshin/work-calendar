package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AccentPalette
import com.example.model.DefaultHours
import com.example.model.ReminderConfig
import com.example.model.ScheduleEngine
import com.example.model.ScheduleMode
import com.example.model.SchedulePresets
import com.example.model.ShiftTimes
import com.example.model.ShiftType
import com.example.model.SimpleDate
import com.example.model.ThemeMode
import com.example.model.paletteFor
import com.example.system.CompactScheduleWidgetProvider
import com.example.system.ShiftReminderScheduler
import com.example.system.WorkScheduleWidgetProvider
import com.example.ui.theme.LocalScheduleColors
import com.example.ui.theme.accentSpecFor
import com.example.viewmodel.WorkScheduleUiState
import com.example.viewmodel.WorkScheduleViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsTab(
    uiState: WorkScheduleUiState,
    viewModel: WorkScheduleViewModel,
    onShareMonthText: () -> Unit,
    onExportIcs: () -> Unit,
    onExportJsonBackup: () -> Unit,
    onImportJsonBackup: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalScheduleColors.current
    val context = LocalContext.current
    var showResetConfirm by remember { mutableStateOf(false) }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingNotificationAction?.invoke()
        } else {
            onShowMessage("Разрешение на уведомления не выдано")
        }
        pendingNotificationAction = null
    }

    fun withNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ShiftReminderScheduler.hasNotificationPermission(context)
        ) {
            pendingNotificationAction = action
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    var expandedSchedule by remember { mutableStateOf(false) }
    var expandedHours by remember { mutableStateOf(false) }
    var expandedSecond by remember { mutableStateOf(false) }
    var expandedReminders by remember { mutableStateOf(false) }
    var expandedAppearance by remember { mutableStateOf(false) }
    var expandedExport by remember { mutableStateOf(false) }

    val scheduleSummary = remember(uiState.persisted.schedule) {
        val cfg = uiState.persisted.schedule
        if (cfg.mode == ScheduleMode.CYCLIC) {
            val workCnt = cfg.cycle.count { it.isWorking }
            val offCnt = cfg.cycle.size - workCnt
            "Цикличный • $workCnt/$offCnt (${cfg.cycle.size} дн.)"
        } else {
            val workCnt = cfg.weeklyPattern.count { it.isWorking }
            "По дням • $workCnt раб. / ${7 - workCnt} вых."
        }
    }
    val hoursSummary = remember(uiState.persisted.defaultHours, uiState.persisted.weeklyTargetHours, uiState.monthStats) {
        val dh = uiState.persisted.defaultHours
        "День ${ScheduleEngine.formatHours(dh.day)}ч • Ночь ${ScheduleEngine.formatHours(dh.night)}ч • Цель ${ScheduleEngine.formatHours(uiState.monthStats.normHours)}ч"
    }
    val secondSummary = remember(uiState.persisted.secondSchedule, uiState.monthStats.sharedOffDays) {
        val sec = uiState.persisted.secondSchedule
        if (!sec.enabled) "Выключен"
        else "${sec.name} • Общих вых.: ${uiState.monthStats.sharedOffDays}"
    }
    val reminderSummary = remember(uiState.persisted.reminders) {
        val rem = uiState.persisted.reminders
        if (!rem.enabled) "Выключены"
        else "Вкл • ${rem.formattedTime()}${if (rem.workDaysOnly) " (рабочие)" else ""}"
    }
    val appearanceSummary = remember(uiState.persisted.themeMode, uiState.persisted.accentPalette) {
        if (uiState.persisted.themeMode == ThemeMode.MATERIAL_YOU) {
            "${uiState.persisted.themeMode.labelRu} • Из обоев"
        } else {
            "${uiState.persisted.themeMode.labelRu} • ${uiState.persisted.accentPalette.labelRu}"
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 1. Primary Schedule Settings
        CollapsibleSectionCard(
            icon = Icons.Rounded.Tune,
            title = "Основной график",
            summary = scheduleSummary,
            expanded = expandedSchedule,
            onToggle = { expandedSchedule = !expandedSchedule },
            headerTestTag = "settings_section_schedule",
        ) {
            SegmentedModeBar(
                options = ScheduleMode.entries.map { it.labelRu },
                selectedIndex = ScheduleMode.entries.indexOf(uiState.persisted.schedule.mode),
                onSelect = { idx -> viewModel.setScheduleMode(ScheduleMode.entries[idx]) },
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (uiState.persisted.schedule.mode == ScheduleMode.CYCLIC) {
                CyclicSettingsBody(
                    cycle = uiState.persisted.schedule.cycle,
                    startDate = uiState.persisted.schedule.startDate,
                    onApplyPreset = viewModel::applyCyclicPreset,
                    onApplyCustomXY = viewModel::applyCustomXY,
                    onSetCycleDayType = viewModel::setCycleDayType,
                    onAddCycleDay = viewModel::addCycleDay,
                    onRemoveCycleDay = viewModel::removeCycleDay,
                    onSetStartDate = viewModel::setStartDate,
                )
            } else {
                WeeklySettingsBody(
                    weeklyPattern = uiState.persisted.schedule.weeklyPattern,
                    onApplyWeeklyPreset = viewModel::applyWeeklyPreset,
                    onSetWeeklyDayType = viewModel::setWeeklyDayType,
                )
            }
        }

        // 2. Default Hours, Shift Times & Holidays
        CollapsibleSectionCard(
            icon = Icons.Rounded.Schedule,
            title = "Часы, время смен и цели",
            summary = hoursSummary,
            expanded = expandedHours,
            onToggle = { expandedHours = !expandedHours },
            headerTestTag = "settings_section_hours",
        ) {
            DefaultHoursGrid(
                defaultHours = uiState.persisted.defaultHours,
                onUpdate = viewModel::updateDefaultHours,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "ВРЕМЯ СМЕН (ДЛЯ ЭКСПОРТА И УВЕДОМЛЕНИЙ)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.muted,
                modifier = Modifier.padding(bottom = 8.dp),
            )

            ShiftTimesGrid(
                shiftTimes = uiState.persisted.shiftTimes,
                onUpdate = viewModel::updateShiftTimes,
            )

            Spacer(modifier = Modifier.height(10.dp))

            ToggleSettingRow(
                title = "Праздники и норма часов РФ",
                subtitle = "Подсветка госпраздников и расчёт месячной нормы",
                checked = uiState.persisted.showHolidays,
                onCheckedChange = viewModel::setShowHolidays,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.cardSub)
                    .border(
                        width = 1.dp,
                        color = if (uiState.monthStats.isCustomNorm) colors.primary.copy(alpha = 0.45f) else colors.border,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .clickable(onClick = viewModel::openNormEditor)
                    .testTag("settings_edit_hour_targets")
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Личная цель часов (месяц и неделя)",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.text,
                    )
                    Text(
                        text = "Месяц: ${ScheduleEngine.formatHours(uiState.monthStats.normHours)} ч (${if (uiState.monthStats.isCustomNorm) "своя" else "РФ"}) • Неделя: ${ScheduleEngine.formatHours(uiState.persisted.weeklyTargetHours)} ч",
                        fontSize = 11.5.sp,
                        color = colors.muted,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Настроить личную цель часов",
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // 3. 2nd Schedule Comparison
        SecondScheduleSettingsCard(
            uiState = uiState,
            viewModel = viewModel,
            summary = secondSummary,
            expanded = expandedSecond,
            onToggle = { expandedSecond = !expandedSecond },
        )

        // 4. Evening Shift Reminders
        RemindersSettingsCard(
            config = uiState.persisted.reminders,
            summary = reminderSummary,
            expanded = expandedReminders,
            onToggle = { expandedReminders = !expandedReminders },
            onToggleEnabled = { enable ->
                if (enable) {
                    withNotificationPermission {
                        viewModel.updateReminders { it.copy(enabled = true) }
                        onShowMessage("Напоминание включено на ${uiState.persisted.reminders.formattedTime()}")
                    }
                } else {
                    viewModel.updateReminders { it.copy(enabled = false) }
                    onShowMessage("Напоминания отключены")
                }
            },
            onUpdateConfig = viewModel::updateReminders,
            onTestNotification = {
                withNotificationPermission {
                    val sent = viewModel.sendTestNotification()
                    onShowMessage(
                        if (sent) "Тестовое уведомление отправлено"
                        else "Не удалось отправить уведомление"
                    )
                }
            },
        )

        // 5. Export, Share & Backup
        CollapsibleSectionCard(
            icon = Icons.Rounded.Backup,
            title = "Экспорт и резервная копия",
            summary = "Картинка PNG, календарь .ics и JSON-бэкап",
            expanded = expandedExport,
            onToggle = { expandedExport = !expandedExport },
            headerTestTag = "settings_section_export",
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionPillButton(
                    text = "Поделиться",
                    icon = Icons.Rounded.Share,
                    onClick = onShareMonthText,
                    isPrimary = true,
                    modifier = Modifier.weight(1f),
                    testTagName = "settings_share_month",
                )
                ActionPillButton(
                    text = "Календарь .ics",
                    icon = Icons.Rounded.CalendarMonth,
                    onClick = onExportIcs,
                    modifier = Modifier.weight(1f),
                    testTagName = "settings_export_ics",
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionPillButton(
                    text = "Бэкап JSON",
                    icon = Icons.Rounded.Download,
                    onClick = onExportJsonBackup,
                    modifier = Modifier.weight(1f),
                    testTagName = "settings_export_json",
                )
                ActionPillButton(
                    text = "Восстановить",
                    icon = Icons.Rounded.UploadFile,
                    onClick = onImportJsonBackup,
                    modifier = Modifier.weight(1f),
                    testTagName = "settings_import_json",
                )
            }
        }

        // 6. Theme, Widgets & Data Reset
        CollapsibleSectionCard(
            icon = Icons.Rounded.Palette,
            title = "Оформление, виджеты и данные",
            summary = appearanceSummary,
            expanded = expandedAppearance,
            onToggle = { expandedAppearance = !expandedAppearance },
            headerTestTag = "settings_section_appearance",
        ) {

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    val selected = uiState.persisted.themeMode == mode
                    val icon = when (mode) {
                        ThemeMode.AUTO -> Icons.Rounded.BrightnessAuto
                        ThemeMode.LIGHT -> Icons.Rounded.LightMode
                        ThemeMode.DARK -> Icons.Rounded.DarkMode
                        ThemeMode.AMOLED -> Icons.Rounded.Contrast
                        ThemeMode.MATERIAL_YOU -> Icons.Rounded.Palette
                        ThemeMode.LIQUID_GLASS -> Icons.Rounded.AutoAwesome
                    }
                    Row(
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) colors.primary else colors.cardSub)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) colors.primary else colors.border,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .clickable { viewModel.setTheme(mode) }
                            .testTag("theme_option_${mode.key}")
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) colors.onPrimary else colors.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = mode.labelRu,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) colors.onPrimary else colors.text,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (uiState.persisted.themeMode == ThemeMode.MATERIAL_YOU) {
                    "АКЦЕНТ (БЕРЁТСЯ ИЗ ОБОЕВ ANDROID)"
                } else {
                    "АКЦЕНТНЫЙ ЦВЕТ"
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.muted,
                modifier = Modifier.padding(bottom = 8.dp),
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AccentPalette.entries.forEach { accent ->
                    val selected = uiState.persisted.accentPalette == accent
                    val spec = accentSpecFor(accent)
                    val dotColor = when {
                        colors.isLiquidGlass -> spec.glassPrimary
                        colors.isDark -> spec.darkPrimary
                        else -> spec.lightPrimary
                    }
                    val checkTint = when {
                        colors.isLiquidGlass -> spec.glassOnPrimary
                        colors.isDark -> spec.darkOnPrimary
                        else -> spec.lightOnPrimary
                    }
                    Row(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) colors.primarySoft else colors.cardSub)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) colors.primary else colors.border,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .clickable { viewModel.setAccentPalette(accent) }
                            .testTag("settings_accent_${accent.key}")
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                                .border(1.dp, colors.border, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = checkTint,
                                    modifier = Modifier.size(11.dp),
                                )
                            }
                        }
                        Text(
                            text = accent.labelRu,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = colors.text,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionPillButton(
                    text = "Виджет 4×2",
                    icon = Icons.Rounded.CalendarMonth,
                    onClick = {
                        val pinned = WorkScheduleWidgetProvider.requestPin(context)
                        if (!pinned) {
                            onShowMessage("Добавьте виджет «График работы (4×2)» через меню виджетов рабочего стола")
                        }
                    },
                    modifier = Modifier.weight(1f),
                    testTagName = "pin_widget_4x2_button",
                )
                ActionPillButton(
                    text = "Виджет 2×2",
                    icon = Icons.Rounded.CalendarMonth,
                    onClick = {
                        val pinned = CompactScheduleWidgetProvider.requestPin(context)
                        if (!pinned) {
                            onShowMessage("Добавьте виджет «График работы (2×2)» через меню виджетов рабочего стола")
                        }
                    },
                    modifier = Modifier.weight(1f),
                    testTagName = "pin_widget_2x2_button",
                )
            }

            HorizontalDivider(
                color = colors.border,
                modifier = Modifier.padding(vertical = 12.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionPillButton(
                    text = "Очистить месяц",
                    icon = Icons.Rounded.Refresh,
                    onClick = {
                        viewModel.clearCurrentMonthOverrides()
                        onShowMessage("Правки текущего месяца очищены")
                    },
                    modifier = Modifier.weight(1f),
                    testTagName = "clear_month_overrides_button",
                )
                ActionPillButton(
                    text = "Сбросить всё",
                    icon = Icons.Rounded.DeleteOutline,
                    onClick = { showResetConfirm = true },
                    isDanger = true,
                    modifier = Modifier.weight(1f),
                    testTagName = "reset_all_data_button",
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Сбросить все данные?") },
            text = { Text("Настройки графика, ручные правки часов, заметки, зарплата и 2-й график вернутся к исходным значениям.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        viewModel.resetAllData()
                        onShowMessage("Все данные сброшены")
                    }
                ) {
                    Text("Сбросить", color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Отмена") }
            },
        )
    }
}

@Composable
private fun SectionTitleRow(icon: ImageVector, title: String) {
    val colors = LocalScheduleColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
        Text(text = title, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = colors.text)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CyclicSettingsBody(
    cycle: List<ShiftType>,
    startDate: SimpleDate,
    onApplyPreset: (com.example.model.CyclicPreset) -> Unit,
    onApplyCustomXY: (Int, Int, ShiftType) -> Unit,
    onSetCycleDayType: (Int, ShiftType) -> Unit,
    onAddCycleDay: (ShiftType) -> Unit,
    onRemoveCycleDay: (Int) -> Unit,
    onSetStartDate: (SimpleDate) -> Unit,
) {
    val colors = LocalScheduleColors.current

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SchedulePresets.cyclicPresets.forEach { preset ->
            val active = cycle == preset.cycle
            Box(
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (active) colors.primary else colors.cardSub)
                    .border(1.dp, if (active) colors.primary else colors.border, RoundedCornerShape(9.dp))
                    .clickable { onApplyPreset(preset) }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = preset.title,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (active) colors.onPrimary else colors.text,
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Custom X/Y
    var xWork by remember { mutableIntStateOf(2) }
    var yOff by remember { mutableIntStateOf(2) }
    var xyType by remember { mutableStateOf(ShiftType.DAY) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.cardSub)
            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompactIntStepper("Рабочих (X)", xWork, { xWork = it.coerceIn(1, 31) }, Modifier.weight(1f))
            CompactIntStepper("Выходных (Y)", yOff, { yOff = it.coerceIn(0, 31) }, Modifier.weight(1f))
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(ShiftType.DAY, ShiftType.NIGHT, ShiftType.FULL).forEach { st ->
                val palette = colors.paletteFor(st)
                val selected = xyType == st
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) palette.bg else colors.card)
                        .border(if (selected) 1.5.dp else 1.dp, if (selected) colors.primary else colors.border, RoundedCornerShape(8.dp))
                        .clickable { xyType = st },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(st.labelRu, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (selected) palette.text else colors.muted)
                }
            }
            ActionPillButton("Задать $xWork/$yOff", { onApplyCustomXY(xWork, yOff, xyType) }, isPrimary = true)
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    Text(
        text = "КОНСТРУКТОР ЦИКЛА",
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = colors.muted,
        modifier = Modifier.padding(bottom = 6.dp),
    )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        cycle.forEachIndexed { idx, shift ->
            val palette = colors.paletteFor(shift)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(palette.bg)
                    .border(1.dp, palette.border, RoundedCornerShape(9.dp))
                    .clickable {
                        val opts = ShiftType.cycleOptions
                        onSetCycleDayType(idx, opts[(opts.indexOf(shift) + 1) % opts.size])
                    }
                    .padding(start = 9.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("${idx + 1}. ${shift.shortRu}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.text)
                if (cycle.size > 1) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onRemoveCycleDay(idx) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Close, "Удалить", tint = palette.text.copy(alpha = 0.75f), modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ShiftType.cycleOptions.forEach { shift ->
            val palette = colors.paletteFor(shift)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.cardSub)
                    .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                    .clickable { onAddCycleDay(shift) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(Icons.Rounded.Add, null, tint = palette.text, modifier = Modifier.size(14.dp))
                Text(shift.shortRu, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.text)
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    DatePickerFieldRow("ДАТА НАЧАЛА ЦИКЛА (ДЕНЬ 1)", startDate, onSetStartDate)
}

@Composable
private fun WeeklySettingsBody(
    weeklyPattern: List<ShiftType>,
    onApplyWeeklyPreset: (List<ShiftType>, Double?) -> Unit,
    onSetWeeklyDayType: (Int, ShiftType) -> Unit,
) {
    val colors = LocalScheduleColors.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ActionPillButton("5/2 (8ч)", { onApplyWeeklyPreset(SchedulePresets.weekly52, 8.0) }, Modifier.weight(1f))
        ActionPillButton("5/2 (12ч)", { onApplyWeeklyPreset(SchedulePresets.weekly52, 12.0) }, Modifier.weight(1f))
        ActionPillButton("6/1", { onApplyWeeklyPreset(SchedulePresets.weekly61, null) }, Modifier.weight(0.8f))
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        SimpleDate.WEEKDAYS_SHORT.forEachIndexed { idx, label ->
            val current = weeklyPattern.getOrElse(idx) { ShiftType.OFF }
            val palette = colors.paletteFor(current)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.bg)
                    .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                    .clickable {
                        val opts = ShiftType.cycleOptions
                        onSetWeeklyDayType(idx, opts[(opts.indexOf(current) + 1) % opts.size])
                    }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.text)
                Text(current.shortRu, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = palette.text)
            }
        }
    }
}

@Composable
private fun DefaultHoursGrid(
    defaultHours: DefaultHours,
    onUpdate: (Double?, Double?, Double?, Double?) -> Unit,
) {
    var dayT by remember { mutableStateOf(ScheduleEngine.formatHours(defaultHours.day)) }
    var nightT by remember { mutableStateOf(ScheduleEngine.formatHours(defaultHours.night)) }
    var fullT by remember { mutableStateOf(ScheduleEngine.formatHours(defaultHours.full)) }
    var extraT by remember { mutableStateOf(ScheduleEngine.formatHours(defaultHours.extra)) }

    LaunchedEffect(defaultHours) {
        if (dayT.toDoubleOrNull() != defaultHours.day) dayT = ScheduleEngine.formatHours(defaultHours.day)
        if (nightT.toDoubleOrNull() != defaultHours.night) nightT = ScheduleEngine.formatHours(defaultHours.night)
        if (fullT.toDoubleOrNull() != defaultHours.full) fullT = ScheduleEngine.formatHours(defaultHours.full)
        if (extraT.toDoubleOrNull() != defaultHours.extra) extraT = ScheduleEngine.formatHours(defaultHours.extra)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompactNumberField("День", dayT, { dayT = it; it.toDoubleOrNull()?.let { v -> onUpdate(v, null, null, null) } }, Modifier.weight(1f), "ч")
            CompactNumberField("Ночь", nightT, { nightT = it; it.toDoubleOrNull()?.let { v -> onUpdate(null, v, null, null) } }, Modifier.weight(1f), "ч")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompactNumberField("Сутки", fullT, { fullT = it; it.toDoubleOrNull()?.let { v -> onUpdate(null, null, v, null) } }, Modifier.weight(1f), "ч")
            CompactNumberField("Подработка", extraT, { extraT = it; it.toDoubleOrNull()?.let { v -> onUpdate(null, null, null, v) } }, Modifier.weight(1f), "ч")
        }
    }
}

@Composable
private fun ShiftTimesGrid(
    shiftTimes: ShiftTimes,
    onUpdate: ((ShiftTimes) -> ShiftTimes) -> Unit,
) {
    val colors = LocalScheduleColors.current
    val tfColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = colors.border,
        focusedContainerColor = colors.cardSub,
        unfocusedContainerColor = colors.cardSub,
        focusedTextColor = colors.text,
        unfocusedTextColor = colors.text,
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = shiftTimes.dayRange,
                onValueChange = { v -> onUpdate { it.copy(dayRange = v) } },
                label = { Text("День", fontSize = 11.sp) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = tfColors,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = shiftTimes.nightRange,
                onValueChange = { v -> onUpdate { it.copy(nightRange = v) } },
                label = { Text("Ночь", fontSize = 11.sp) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = tfColors,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = shiftTimes.fullRange,
                onValueChange = { v -> onUpdate { it.copy(fullRange = v) } },
                label = { Text("Сутки", fontSize = 11.sp) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = tfColors,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = shiftTimes.extraRange,
                onValueChange = { v -> onUpdate { it.copy(extraRange = v) } },
                label = { Text("Подработка", fontSize = 11.sp) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = tfColors,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SecondScheduleSettingsCard(
    uiState: WorkScheduleUiState,
    viewModel: WorkScheduleViewModel,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val colors = LocalScheduleColors.current
    val config = uiState.persisted.secondSchedule

    CollapsibleSectionCard(
        icon = Icons.Rounded.Group,
        title = "2-й график (общие выходные)",
        summary = summary,
        expanded = expanded,
        onToggle = onToggle,
        headerTestTag = "settings_section_second_schedule",
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(if (config.enabled) colors.sharedDot.copy(alpha = 0.12f) else colors.cardSub)
                .border(1.dp, if (config.enabled) colors.sharedDot.copy(alpha = 0.45f) else colors.border, RoundedCornerShape(10.dp))
                .clickable { viewModel.setSecondScheduleEnabled(!config.enabled) }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (config.enabled) colors.sharedDot else colors.muted))
                Text("Показывать общие выходные", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
            }
            Switch(
                checked = config.enabled,
                onCheckedChange = viewModel::setSecondScheduleEnabled,
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.sharedDot),
            )
        }

        if (config.enabled) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = config.name,
                onValueChange = viewModel::setSecondScheduleName,
                label = { Text("Имя / подпись", fontSize = 12.sp) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.border,
                    focusedContainerColor = colors.cardSub,
                    unfocusedContainerColor = colors.cardSub,
                    focusedTextColor = colors.text,
                    unfocusedTextColor = colors.text,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(10.dp))

            SegmentedModeBar(
                options = ScheduleMode.entries.map { it.labelRu },
                selectedIndex = ScheduleMode.entries.indexOf(config.schedule.mode),
                onSelect = { idx -> viewModel.updateSecondSchedule { it.copy(mode = ScheduleMode.entries[idx]) } },
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (config.schedule.mode == ScheduleMode.CYCLIC) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SchedulePresets.cyclicPresets.forEach { preset ->
                        val active = config.schedule.cycle == preset.cycle
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) colors.primary else colors.cardSub)
                                .border(1.dp, if (active) colors.primary else colors.border, RoundedCornerShape(8.dp))
                                .clickable { viewModel.updateSecondSchedule { it.copy(mode = ScheduleMode.CYCLIC, cycle = preset.cycle) } }
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                        ) {
                            Text(preset.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (active) colors.onPrimary else colors.text)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                var x2 by remember { mutableIntStateOf(2) }
                var y2 by remember { mutableIntStateOf(2) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                    CompactIntStepper("Раб (X)", x2, { x2 = it.coerceIn(1, 31) }, Modifier.weight(1f))
                    CompactIntStepper("Вых (Y)", y2, { y2 = it.coerceIn(0, 31) }, Modifier.weight(1f))
                    ActionPillButton("$x2/$y2", { viewModel.applySecondCustomXY(x2, y2, ShiftType.DAY) }, isPrimary = true)
                }
                Spacer(modifier = Modifier.height(10.dp))
                DatePickerFieldRow(
                    label = "ДАТА НАЧАЛА 2-ГО ГРАФИКА",
                    date = config.schedule.startDate,
                    onDateSelected = { d ->
                        viewModel.updateSecondSchedule { it.copy(startDate = d) }
                    },
                )
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    SimpleDate.WEEKDAYS_SHORT.forEachIndexed { idx, dayLabel ->
                        val current = config.schedule.weeklyPattern.getOrElse(idx) { ShiftType.OFF }
                        val palette = colors.paletteFor(current)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(palette.bg)
                                .border(1.dp, palette.border, RoundedCornerShape(9.dp))
                                .clickable {
                                    val next = if (current.isWorking) ShiftType.OFF else ShiftType.DAY
                                    viewModel.updateSecondSchedule { cfg ->
                                        val list = cfg.weeklyPattern.toMutableList()
                                        list[idx] = next
                                        cfg.copy(weeklyPattern = list)
                                    }
                                }
                                .padding(vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(dayLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.text)
                            Text(current.shortRu, fontSize = 10.sp, color = palette.text)
                        }
                    }
                }
            }

            if (uiState.monthStats.sharedOffDates.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Общие выходные (${uiState.monthStats.sharedOffDays}):",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.muted,
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    uiState.monthStats.sharedOffDates.forEach { d ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.sharedDot.copy(alpha = 0.16f))
                                .clickable { viewModel.openDayEditor(d) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "${d.shortDateRu()} (${SimpleDate.WEEKDAYS_SHORT[d.dayOfWeek - 1]})",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.sharedDot,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RemindersSettingsCard(
    config: ReminderConfig,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onUpdateConfig: ((ReminderConfig) -> ReminderConfig) -> Unit,
    onTestNotification: () -> Unit,
) {
    val colors = LocalScheduleColors.current
    CollapsibleSectionCard(
        icon = Icons.Rounded.NotificationsActive,
        title = "Напоминания о сменах",
        summary = summary,
        expanded = expanded,
        onToggle = onToggle,
        headerTestTag = "settings_section_reminders",
    ) {

        ToggleSettingRow(
            title = "Напоминать накануне вечером",
            subtitle = "Уведомление о завтрашней смене в ${config.formattedTime()}",
            checked = config.enabled,
            onCheckedChange = onToggleEnabled,
            testTagName = "reminders_enable_toggle",
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(19, 20, 21, 22).forEach { h ->
                val active = config.hour == h && config.minute == 0
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (active) colors.primary else colors.cardSub)
                        .border(1.dp, if (active) colors.primary else colors.border, RoundedCornerShape(9.dp))
                        .clickable { onUpdateConfig { it.copy(hour = h, minute = 0) } },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "%02d:00".format(h),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) colors.onPrimary else colors.text,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompactIntStepper(
                label = "Часы",
                value = config.hour,
                onChange = { h -> onUpdateConfig { it.copy(hour = Math.floorMod(h, 24)) } },
                modifier = Modifier.weight(1f),
            )
            CompactIntStepper(
                label = "Минуты",
                value = config.minute,
                onChange = { m -> onUpdateConfig { it.copy(minute = Math.floorMod(m, 60)) } },
                step = 5,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        ToggleSettingRow(
            title = "Только о рабочих сменах",
            checked = config.workDaysOnly,
            onCheckedChange = { v -> onUpdateConfig { it.copy(workDaysOnly = v) } },
        )

        Spacer(modifier = Modifier.height(10.dp))

        ActionPillButton(
            text = "Проверить уведомление сейчас",
            icon = Icons.Rounded.NotificationsActive,
            onClick = onTestNotification,
            modifier = Modifier.fillMaxWidth(),
            testTagName = "reminders_test_button",
        )
    }
}

@Composable
private fun CompactIntStepper(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    step: Int = 1,
) {
    val colors = LocalScheduleColors.current
    Column(modifier = modifier) {
        Text(text = label, fontSize = 11.sp, color = colors.muted, modifier = Modifier.padding(bottom = 4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 38.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.card)
                .border(1.dp, colors.border, RoundedCornerShape(8.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clickable { onChange(value - step) },
                contentAlignment = Alignment.Center,
            ) {
                Text("−", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.text)
            }
            Text(text = "%02d".format(value), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.text)
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clickable { onChange(value + step) },
                contentAlignment = Alignment.Center,
            ) {
                Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.text)
            }
        }
    }
}
