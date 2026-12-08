package com.example.ui

import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CalendarImageConfig
import com.example.data.CalendarImageExporter
import com.example.data.CalendarImagePreset
import com.example.data.DayDisplayMode
import com.example.data.ImageThemeChoice
import com.example.data.WeeklySummaryColumn
import com.example.model.PersistedAppState
import com.example.model.SimpleDate
import com.example.ui.theme.LocalScheduleColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShareScheduleBottomSheet(
    year: Int,
    month: Int,
    state: PersistedAppState,
    today: SimpleDate,
    monthTextPreview: String,
    onShareBitmap: (CalendarImageConfig) -> Unit,
    onSaveBitmap: (CalendarImageConfig) -> Unit,
    onShareText: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalScheduleColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Картинка, 1 = Текстом
    var config by remember {
        mutableStateOf(
            CalendarImageConfig(
                showHolidays = state.showHolidays,
                showSharedOff = state.secondSchedule.enabled,
            )
        )
    }

    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(year, month, state, today, config, colors) {
        val resolvedColors = CalendarImageExporter.resolveColorsForImage(
            choice = config.themeChoice,
            appColors = colors,
            state = state,
        )
        val rendered = withContext(Dispatchers.Default) {
            CalendarImageExporter.renderMonthBitmap(
                year = year,
                month = month,
                state = state,
                today = today,
                config = config,
                colors = resolvedColors,
                widthPx = 720,
            )
        }
        val old = previewBitmap
        previewBitmap = rendered
        if (old != null && old !== rendered && !old.isRecycled) {
            old.recycle()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            previewBitmap?.let { if (!it.isRecycled) it.recycle() }
            previewBitmap = null
        }
    }

    val sheetBg = when {
        colors.isAmoled -> Color(0xFF060709)
        colors.isLiquidGlass -> Color(0xFF151820)
        colors.isDark -> Color(0xFF16181E)
        else -> Color(0xFFFFFFFF)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = colors.text,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Поделиться графиком",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.text,
                    )
                    Text(
                        text = SimpleDate(year, month, 1).monthTitleRu(),
                        fontSize = 12.sp,
                        color = colors.muted,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.cardSub)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .clickable(onClick = onDismiss)
                        .testTag("share_sheet_close"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Закрыть",
                        tint = colors.muted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            SegmentedModeBar(
                options = listOf("Картинка", "Текстом"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (selectedTab == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Live PNG card preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.cardSub)
                            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                            .padding(8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val bmp = previewBitmap
                        if (bmp != null && !bmp.isRecycled) {
                            val ratio = (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.6f, 1.5f)
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Предпросмотр карточки графика",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 260.dp)
                                    .aspectRatio(ratio)
                                    .clip(RoundedCornerShape(12.dp))
                                    .testTag("share_image_preview"),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("Подготовка карточки…", fontSize = 13.sp, color = colors.muted)
                            }
                        }
                    }

                    // Quick 1-tap presets
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "ПРЕСЕТЫ",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.muted,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CalendarImagePreset.entries.forEach { preset ->
                                val active = config.preset == preset
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) colors.primary else colors.cardSub)
                                        .border(
                                            1.dp,
                                            if (active) colors.primary else colors.border,
                                            RoundedCornerShape(12.dp),
                                        )
                                        .springScaleClickable(pressedScale = 0.96f) {
                                            config = config.applyPreset(preset)
                                        }
                                        .testTag("share_preset_${preset.name.lowercase()}")
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = preset.labelRu,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) colors.onPrimary else colors.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        // Dedicated toggle right next to presets: show period hours
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.cardSub)
                                .border(
                                    1.dp,
                                    if (config.showPeriodHours) colors.primary.copy(alpha = 0.45f) else colors.border,
                                    RoundedCornerShape(12.dp),
                                )
                                .clickable {
                                    config = config.copy(showPeriodHours = !config.showPeriodHours)
                                }
                                .testTag("share_toggle_period_hours")
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Показывать число часов за период",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.text,
                                )
                                Text(
                                    text = "Итог часов, смен и сравнение с целью на карточке",
                                    fontSize = 11.sp,
                                    color = colors.muted,
                                )
                            }
                            Switch(
                                checked = config.showPeriodHours,
                                onCheckedChange = { config = config.copy(showPeriodHours = it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.onPrimary,
                                    checkedTrackColor = colors.primary,
                                ),
                            )
                        }
                    }

                    // Day display mode chips
                    OptionChipSection(
                        title = "ОТОБРАЖЕНИЕ ДНЕЙ",
                        items = DayDisplayMode.entries,
                        selected = config.dayMode,
                        labelOf = { it.labelRu },
                        onSelect = { mode ->
                            config = config.copy(
                                dayMode = mode,
                                showCellHours = if (mode == DayDisplayMode.ALL_SHIFTS) config.showCellHours else false,
                            )
                        },
                    )

                    // Weekly summary column chips
                    OptionChipSection(
                        title = "КОЛОНКА ПО НЕДЕЛЯМ",
                        items = WeeklySummaryColumn.entries,
                        selected = config.weeklyColumn,
                        labelOf = { it.labelRu },
                        onSelect = { col -> config = config.copy(weeklyColumn = col) },
                    )

                    // Image theme choice
                    OptionChipSection(
                        title = "ТЕМА КАРТИНКИ",
                        items = ImageThemeChoice.entries,
                        selected = config.themeChoice,
                        labelOf = { it.labelRu },
                        onSelect = { theme -> config = config.copy(themeChoice = theme) },
                    )

                    // Detail toggle chips
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "ДЕТАЛИ НА КАРТОЧКЕ",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.muted,
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            if (config.dayMode == DayDisplayMode.ALL_SHIFTS) {
                                FilterChipPill(
                                    label = "Часы в днях",
                                    checked = config.showCellHours,
                                    onClick = { config = config.copy(showCellHours = !config.showCellHours) },
                                )
                            }
                            FilterChipPill(
                                label = "Праздники РФ",
                                checked = config.showHolidays,
                                onClick = { config = config.copy(showHolidays = !config.showHolidays) },
                            )
                            if (state.secondSchedule.enabled) {
                                FilterChipPill(
                                    label = "Общие вых.",
                                    checked = config.showSharedOff,
                                    onClick = { config = config.copy(showSharedOff = !config.showSharedOff) },
                                )
                            }
                            FilterChipPill(
                                label = "Подпись приложения",
                                checked = config.showBranding,
                                onClick = { config = config.copy(showBranding = !config.showBranding) },
                            )
                        }
                    }

                    // Optional custom title
                    OutlinedTextField(
                        value = config.customTitle,
                        onValueChange = { if (it.length <= 36) config = config.copy(customTitle = it) },
                        label = { Text("Свой заголовок (необязательно)", fontSize = 12.sp) },
                        placeholder = { Text(SimpleDate(year, month, 1).monthTitleRu(), fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.border,
                            focusedContainerColor = colors.cardSub,
                            unfocusedContainerColor = colors.cardSub,
                            focusedTextColor = colors.text,
                            unfocusedTextColor = colors.text,
                            focusedLabelColor = colors.primary,
                            unfocusedLabelColor = colors.muted,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("share_custom_title_input"),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ActionPillButton(
                        text = "В галерею",
                        icon = Icons.Rounded.Download,
                        onClick = { onSaveBitmap(config) },
                        modifier = Modifier.weight(1f),
                        testTagName = "share_image_save",
                    )
                    ActionPillButton(
                        text = "Поделиться",
                        icon = Icons.Rounded.Share,
                        onClick = { onShareBitmap(config) },
                        isPrimary = true,
                        modifier = Modifier.weight(1.25f),
                        testTagName = "share_image_send",
                    )
                }
            } else {
                // Text share tab
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 320.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.cardSub)
                        .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                ) {
                    Text(
                        text = monthTextPreview,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = colors.text,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                ActionPillButton(
                    text = "Отправить текстом",
                    icon = Icons.Rounded.Share,
                    onClick = onShareText,
                    isPrimary = true,
                    modifier = Modifier.fillMaxWidth(),
                    testTagName = "share_text_send",
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> OptionChipSection(
    title: String,
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
) {
    val colors = LocalScheduleColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = colors.muted,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            items.forEach { item ->
                val isSelected = item == selected
                Box(
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) colors.primarySoft else colors.cardSub)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) colors.primary else colors.border,
                            shape = RoundedCornerShape(10.dp),
                        )
                        .clickable { onSelect(item) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = labelOf(item),
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) colors.primary else colors.text,
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    checked: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalScheduleColors.current
    Box(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (checked) colors.primarySoft else colors.cardSub)
            .border(
                width = if (checked) 1.5.dp else 1.dp,
                color = if (checked) colors.primary else colors.border,
                shape = RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (checked) "✓ $label" else label,
            fontSize = 12.sp,
            fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
            color = if (checked) colors.primary else colors.muted,
        )
    }
}
