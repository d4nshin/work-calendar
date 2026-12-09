package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AccentPalette
import com.example.model.CustomDayColor
import com.example.model.CustomDayPreset
import com.example.model.DefaultHours
import com.example.model.ResolvedDay
import com.example.model.ScheduleEngine
import com.example.model.ShiftTimes
import com.example.model.ShiftType
import com.example.model.paletteFor
import com.example.ui.theme.DarkScheduleColors
import com.example.ui.theme.customDayPalette
import com.example.ui.theme.customDaySwatch
import com.example.ui.theme.withAccent
import kotlin.math.abs

private val QuickHourPresets = listOf(0.0, 4.0, 8.0, 10.0, 11.0, 11.5, 12.0, 16.0, 24.0)

// Deeper obsidian-dark surface palette for the day menu modal
private val SheetBgDark = Color(0xFF070B14)
private val SheetFieldDark = Color(0xFF0E1525)
private val SheetBorderDark = Color(0xFF1F2B44)
private val SheetTextDark = Color(0xFFF8FAFC)
private val SheetMutedDark = Color(0xFF8B9BB8)
private val SheetScrimDark = Color(0xCC02050E)

private val HolidayRedStart = Color(0xFFFF2442)
private val HolidayRedEnd = Color(0xFFD90429)
private val HolidayRedBorder = Color(0xFFFF758F)

private val NoteOrangeStart = Color(0xFFFF8C1A)
private val NoteOrangeEnd = Color(0xFFEA580C)
private val NoteOrangeBorder = Color(0xFFFDBA74)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DayEditBottomSheet(
    day: ResolvedDay,
    accentPalette: AccentPalette,
    defaultHours: DefaultHours,
    shiftTimes: ShiftTimes,
    secondScheduleName: String,
    recentCustomDays: List<CustomDayPreset>,
    onDismiss: () -> Unit,
    onSave: (type: ShiftType, hours: Double, note: String, customLabel: String, customColorKey: String?) -> Unit,
    onUpdateCustomPreset: (id: String, name: String, colorKey: String) -> Unit,
    onDeleteCustomPreset: (id: String) -> Unit,
    onReset: () -> Unit,
) {
    // Rich darker obsidian theme adapted to user's selected accent
    val darkPalette = remember(accentPalette) { DarkScheduleColors.withAccent(accentPalette) }
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val noteFocusRequester = remember { FocusRequester() }

    var selectedType by remember(day.date) { mutableStateOf(day.type) }
    var hoursValue by remember(day.date) { mutableDoubleStateOf(day.hours) }
    var hoursText by remember(day.date) { mutableStateOf(ScheduleEngine.formatHours(day.hours)) }
    var noteText by remember(day.date) { mutableStateOf(day.note) }

    // Custom day type state
    var customName by remember(day.date) { mutableStateOf(day.customLabel) }
    var customColor by remember(day.date) {
        mutableStateOf(CustomDayColor.fromKey(day.customColorKey ?: recentCustomDays.firstOrNull()?.colorKey))
    }
    var recentsExpanded by remember(day.date) { mutableStateOf(false) }
    var editingPresetId by remember { mutableStateOf<String?>(null) }
    var editPresetName by remember { mutableStateOf("") }
    var editPresetColor by remember { mutableStateOf(CustomDayColor.AMETHYST) }

    fun setHours(newHours: Double) {
        val clamped = newHours.coerceIn(0.0, 24.0)
        hoursValue = clamped
        hoursText = ScheduleEngine.formatHours(clamped)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetBgDark,
        contentColor = SheetTextDark,
        scrimColor = SheetScrimDark,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = Color(0xFF3A4966))
        },
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = day.date.fullDateRu(),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = SheetTextDark,
                    )
                    val baseHours = defaultHours.forType(day.baseType)
                    val baseInfo = if (baseHours > 0) {
                        "По графику: ${day.baseType.labelRu} (${ScheduleEngine.formatHours(baseHours)} ч)"
                    } else {
                        "По графику: ${day.baseType.labelRu}"
                    }
                    Text(
                        text = baseInfo,
                        fontSize = 12.sp,
                        color = SheetMutedDark,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("day_modal_close"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Закрыть",
                        tint = SheetMutedDark,
                    )
                }
            }

            // Contextual pills: Holiday, Shift Time Window, 2nd Schedule
            val activeTimeRange = shiftTimes.forType(selectedType)
            if (day.holidayName != null || activeTimeRange != null || day.secondScheduleType != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (day.holidayName != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x28FF2442))
                                .border(1.dp, Color(0x55FF2442), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Celebration,
                                contentDescription = null,
                                tint = Color(0xFFFF6B81),
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Праздник РФ: ${day.holidayName}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFF8595),
                            )
                        }
                    }

                    if (activeTimeRange != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(SheetFieldDark)
                                .border(1.dp, SheetBorderDark, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = darkPalette.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Время смены: $activeTimeRange",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SheetTextDark,
                            )
                        }
                    }

                    if (day.secondScheduleType != null) {
                        val effectiveWorkingNow = selectedType.isWorking ||
                            (selectedType == ShiftType.CUSTOM && hoursValue > 0.0)
                        val sharedNow = !effectiveWorkingNow && !day.secondScheduleType.isWorking
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (sharedNow) darkPalette.sharedDot.copy(alpha = 0.14f)
                                    else SheetFieldDark
                                )
                                .border(
                                    1.dp,
                                    if (sharedNow) darkPalette.sharedDot.copy(alpha = 0.45f) else SheetBorderDark,
                                    RoundedCornerShape(10.dp),
                                )
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (sharedNow) darkPalette.sharedDot else SheetMutedDark)
                            )
                            Text(
                                text = buildString {
                                    append("$secondScheduleName: ${day.secondScheduleType.labelRu}")
                                    if (sharedNow) append(" • Общий выходной!")
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (sharedNow) darkPalette.sharedDot else SheetMutedDark,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                color = SheetBorderDark,
                modifier = Modifier.padding(vertical = 12.dp),
            )

            // Shift Type Grid (8 regular types in 2 columns)
            Text(
                text = "ТИП ДНЯ",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = SheetMutedDark,
                modifier = Modifier.padding(bottom = 8.dp),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ShiftType.gridOptions.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        pair.forEach { shift ->
                            val palette = darkPalette.paletteFor(shift)
                            val isSelected = selectedType == shift
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.bg)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) darkPalette.primary else palette.border,
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedType = shift
                                        setHours(defaultHours.forType(shift))
                                    }
                                    .testTag("shift_type_${shift.key}")
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = shift.labelRu,
                                    color = palette.text,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val defH = defaultHours.forType(shift)
                                if (defH > 0.0) {
                                    Text(
                                        text = "${ScheduleEngine.formatHours(defH)}ч",
                                        color = palette.text.copy(alpha = 0.8f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }

                // Row with bright-red "Праздник" + "Свой" right beside it
                val isHolidaySelected = selectedType == ShiftType.HOLIDAY
                val isCustomSelected = selectedType == ShiftType.CUSTOM
                val customPreviewPalette = customDayPalette(customColor, darkPalette)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(HolidayRedStart, HolidayRedEnd),
                                )
                            )
                            .border(
                                width = if (isHolidaySelected) 2.dp else 1.dp,
                                color = if (isHolidaySelected) Color.White else HolidayRedBorder,
                                shape = RoundedCornerShape(11.dp),
                            )
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedType = ShiftType.HOLIDAY
                                setHours(0.0)
                            }
                            .testTag("shift_type_holiday")
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isHolidaySelected) Icons.Rounded.CheckCircle else Icons.Rounded.Celebration,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = ShiftType.HOLIDAY.labelRu,
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (isCustomSelected) customPreviewPalette.bg else SheetFieldDark)
                            .border(
                                width = if (isCustomSelected) 2.dp else 1.dp,
                                color = if (isCustomSelected) customDaySwatch(customColor) else SheetBorderDark,
                                shape = RoundedCornerShape(11.dp),
                            )
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedType = ShiftType.CUSTOM
                                if (customName.isBlank() && recentCustomDays.isNotEmpty()) {
                                    // Keep blank so user can type or pick from recents
                                }
                            }
                            .testTag("shift_type_custom")
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(customDaySwatch(customColor)),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = if (isCustomSelected) Icons.Rounded.CheckCircle else Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = if (isCustomSelected) customPreviewPalette.text else SheetTextDark,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isCustomSelected && customName.isNotBlank()) customName else "Свой",
                            color = if (isCustomSelected) customPreviewPalette.text else SheetTextDark,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Expandable Custom Day Editor (Name + 8 Colors + "Последние пользовательские" with Pencil Edit)
            AnimatedVisibility(
                visible = selectedType == ShiftType.CUSTOM,
                enter = expandVertically(spring(stiffness = 420f)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = 440f)) + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SheetFieldDark)
                        .border(
                            1.dp,
                            customDaySwatch(customColor).copy(alpha = 0.55f),
                            RoundedCornerShape(14.dp),
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "СВОЙ ТИП ДНЯ",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SheetMutedDark,
                        )
                        Text(
                            text = "Цвет: ${customColor.labelRu}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = customDaySwatch(customColor),
                        )
                    }

                    OutlinedTextField(
                        value = customName,
                        onValueChange = { if (it.length <= 20) customName = it },
                        placeholder = {
                            Text(
                                "Например: Учёба, Дежурство, Отгул...",
                                fontSize = 13.sp,
                                color = SheetMutedDark,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = customDaySwatch(customColor),
                            unfocusedBorderColor = SheetBorderDark,
                            focusedContainerColor = SheetBgDark,
                            unfocusedContainerColor = SheetBgDark,
                            focusedTextColor = SheetTextDark,
                            unfocusedTextColor = SheetTextDark,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_day_name_input"),
                    )

                    // 8 Standard Color Swatches
                    CustomColorSwatchRow(
                        selected = customColor,
                        onSelect = { color ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            customColor = color
                        },
                    )

                    // Expandable "Последние пользовательские" with pencil edit
                    val recentsChevron by animateFloatAsState(
                        targetValue = if (recentsExpanded) 180f else 0f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                        label = "recents_chevron",
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(SheetBgDark)
                            .border(1.dp, SheetBorderDark, RoundedCornerShape(11.dp)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    recentsExpanded = !recentsExpanded
                                }
                                .testTag("custom_day_recents_toggle")
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = SheetMutedDark,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (recentCustomDays.isNotEmpty()) {
                                        "Последние пользовательские (${recentCustomDays.size})"
                                    } else {
                                        "Последние пользовательские"
                                    },
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SheetTextDark,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = if (recentsExpanded) "Свернуть" else "Развернуть",
                                tint = SheetMutedDark,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { rotationZ = recentsChevron },
                            )
                        }

                        AnimatedVisibility(
                            visible = recentsExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                HorizontalDivider(color = SheetBorderDark)
                                if (recentCustomDays.isEmpty()) {
                                    Text(
                                        text = "Сохранённых типов пока нет. Введите название и сохраните день — он появится здесь.",
                                        fontSize = 11.5.sp,
                                        color = SheetMutedDark,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                    )
                                } else {
                                    recentCustomDays.forEach { preset ->
                                        val presetColor = CustomDayColor.fromKey(preset.colorKey)
                                        val presetSwatch = customDaySwatch(presetColor)
                                        val isEditingThis = editingPresetId == preset.id

                                        if (isEditingThis) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(SheetFieldDark)
                                                    .border(
                                                        1.dp,
                                                        customDaySwatch(editPresetColor).copy(alpha = 0.65f),
                                                        RoundedCornerShape(10.dp),
                                                    )
                                                    .padding(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                OutlinedTextField(
                                                    value = editPresetName,
                                                    onValueChange = { if (it.length <= 20) editPresetName = it },
                                                    singleLine = true,
                                                    placeholder = {
                                                        Text("Название", fontSize = 12.sp, color = SheetMutedDark)
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedBorderColor = customDaySwatch(editPresetColor),
                                                        unfocusedBorderColor = SheetBorderDark,
                                                        focusedContainerColor = SheetBgDark,
                                                        unfocusedContainerColor = SheetBgDark,
                                                        focusedTextColor = SheetTextDark,
                                                        unfocusedTextColor = SheetTextDark,
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("edit_custom_preset_input"),
                                                )
                                                CustomColorSwatchRow(
                                                    selected = editPresetColor,
                                                    onSelect = { editPresetColor = it },
                                                    compact = true,
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(SheetBgDark)
                                                            .border(1.dp, darkPalette.danger.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                                            .clickable {
                                                                onDeleteCustomPreset(preset.id)
                                                                editingPresetId = null
                                                            }
                                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.DeleteOutline,
                                                            contentDescription = "Удалить шаблон",
                                                            tint = darkPalette.danger,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(SheetBgDark)
                                                            .border(1.dp, SheetBorderDark, RoundedCornerShape(8.dp))
                                                            .clickable { editingPresetId = null }
                                                            .padding(vertical = 7.dp),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Text(
                                                            text = "Отмена",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = SheetMutedDark,
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(customDaySwatch(editPresetColor))
                                                            .clickable {
                                                                val trimmed = editPresetName.trim()
                                                                if (trimmed.isNotEmpty()) {
                                                                    onUpdateCustomPreset(preset.id, trimmed, editPresetColor.key)
                                                                    if (customName.equals(preset.name, ignoreCase = true)) {
                                                                        customName = trimmed
                                                                        customColor = editPresetColor
                                                                    }
                                                                    editingPresetId = null
                                                                }
                                                            }
                                                            .testTag("save_custom_preset_edit")
                                                            .padding(vertical = 7.dp),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Text(
                                                            text = "Готово",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White,
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(SheetFieldDark)
                                                    .border(
                                                        1.dp,
                                                        if (customName.equals(preset.name, ignoreCase = true)) {
                                                            presetSwatch
                                                        } else SheetBorderDark,
                                                        RoundedCornerShape(9.dp),
                                                    )
                                                    .clickable {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        customName = preset.name
                                                        customColor = presetColor
                                                        setHours(preset.defaultHours)
                                                    }
                                                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(12.dp)
                                                            .clip(CircleShape)
                                                            .background(presetSwatch),
                                                    )
                                                    Text(
                                                        text = preset.name,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = SheetTextDark,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false),
                                                    )
                                                    if (preset.defaultHours > 0.0) {
                                                        Text(
                                                            text = "${ScheduleEngine.formatHours(preset.defaultHours)}ч",
                                                            fontSize = 11.sp,
                                                            color = SheetMutedDark,
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = {
                                                        editingPresetId = preset.id
                                                        editPresetName = preset.name
                                                        editPresetColor = presetColor
                                                    },
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .testTag("edit_custom_preset_${preset.id}"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Edit,
                                                        contentDescription = "Редактировать тип дня",
                                                        tint = SheetMutedDark,
                                                        modifier = Modifier.size(16.dp),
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
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hours Counter
            val defaultForSelected = defaultHours.forType(selectedType)
            val isHoursCustom = selectedType != ShiftType.CUSTOM && abs(hoursValue - defaultForSelected) > 0.001

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (selectedType == ShiftType.CUSTOM) "ЧАСЫ (0 = ВЫХОДНОЙ)" else "ЧАСЫ",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = SheetMutedDark,
                )
                if (isHoursCustom) {
                    Text(
                        text = "Изменено (по ум. ${ScheduleEngine.formatHours(defaultForSelected)}ч)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = darkPalette.customHr,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SheetStepperButton(
                    icon = Icons.Rounded.Remove,
                    contentDescription = "Уменьшить часы",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        setHours(hoursValue - 1.0)
                    },
                    testTagName = "hours_minus_button",
                )

                OutlinedTextField(
                    value = hoursText,
                    onValueChange = { raw ->
                        val clean = raw.replace(',', '.')
                        if (clean.isEmpty() || clean.matches(Regex("^\\d{0,2}(\\.\\d{0,2})?$"))) {
                            hoursText = clean
                            val parsed = clean.toDoubleOrNull()
                            if (parsed != null) {
                                hoursValue = parsed.coerceIn(0.0, 24.0)
                            } else if (clean.isEmpty()) {
                                hoursValue = 0.0
                            }
                        }
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        textAlign = TextAlign.Center,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isHoursCustom) darkPalette.customHr else SheetTextDark,
                    ),
                    suffix = { Text("ч", color = SheetMutedDark, fontWeight = FontWeight.SemiBold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = darkPalette.primary,
                        unfocusedBorderColor = SheetBorderDark,
                        focusedContainerColor = SheetFieldDark,
                        unfocusedContainerColor = SheetFieldDark,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hours_input"),
                )

                SheetStepperButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Увеличить часы",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        setHours(hoursValue + 1.0)
                    },
                    testTagName = "hours_plus_button",
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QuickHourPresets.forEach { preset ->
                    val active = abs(hoursValue - preset) < 0.001
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) darkPalette.primary else SheetFieldDark)
                            .border(
                                1.dp,
                                if (active) darkPalette.primary else SheetBorderDark,
                                RoundedCornerShape(8.dp),
                            )
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                setHours(preset)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "${ScheduleEngine.formatHours(preset)}ч",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) darkPalette.onPrimary else SheetTextDark,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Note Field
            Text(
                text = "ЗАМЕТКА",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = SheetMutedDark,
                modifier = Modifier.padding(bottom = 6.dp),
            )

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                placeholder = {
                    Text(
                        "Например: подмена, совещание, дежурство...",
                        fontSize = 13.sp,
                        color = SheetMutedDark,
                    )
                },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NoteOrangeStart,
                    unfocusedBorderColor = SheetBorderDark,
                    focusedContainerColor = SheetFieldDark,
                    unfocusedContainerColor = SheetFieldDark,
                    focusedTextColor = SheetTextDark,
                    unfocusedTextColor = SheetTextDark,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(noteFocusRequester)
                    .testTag("day_note_input"),
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Orange "Добавить заметку" button directly below the note input
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(NoteOrangeStart, NoteOrangeEnd),
                        )
                    )
                    .border(1.dp, NoteOrangeBorder.copy(alpha = 0.7f), RoundedCornerShape(11.dp))
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (noteText.isNotBlank()) {
                            onSave(
                                selectedType,
                                hoursValue,
                                noteText,
                                customName,
                                if (selectedType == ShiftType.CUSTOM) customColor.key else null,
                            )
                        } else {
                            noteFocusRequester.requestFocus()
                        }
                    }
                    .testTag("day_modal_add_note")
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.EditNote,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = "Добавить заметку",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons (Reset / Save)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 46.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(SheetFieldDark)
                        .border(1.dp, darkPalette.danger.copy(alpha = 0.55f), RoundedCornerShape(11.dp))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onReset()
                        }
                        .testTag("day_modal_reset")
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Сбросить",
                        color = darkPalette.danger,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 46.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(darkPalette.primary)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSave(
                                selectedType,
                                hoursValue,
                                noteText,
                                customName,
                                if (selectedType == ShiftType.CUSTOM) customColor.key else null,
                            )
                        }
                        .testTag("day_modal_save")
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Сохранить",
                        color = darkPalette.onPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomColorSwatchRow(
    selected: CustomDayColor,
    onSelect: (CustomDayColor) -> Unit,
    compact: Boolean = false,
) {
    val swatchSize = if (compact) 28.dp else 32.dp
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CustomDayColor.entries.forEach { colorOption ->
            val swatch = customDaySwatch(colorOption)
            val active = colorOption == selected
            Box(
                modifier = Modifier
                    .size(swatchSize)
                    .clip(CircleShape)
                    .background(swatch)
                    .border(
                        width = if (active) 2.5.dp else 1.dp,
                        color = if (active) Color.White else Color.White.copy(alpha = 0.25f),
                        shape = CircleShape,
                    )
                    .clickable { onSelect(colorOption) }
                    .testTag("custom_color_${colorOption.key}"),
                contentAlignment = Alignment.Center,
            ) {
                if (active) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = colorOption.labelRu,
                        tint = Color.White,
                        modifier = Modifier.size(if (compact) 15.dp else 17.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetStepperButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTagName: String,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(SheetFieldDark)
            .border(1.dp, SheetBorderDark, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTagName),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = SheetTextDark,
            modifier = Modifier.size(22.dp),
        )
    }
}
