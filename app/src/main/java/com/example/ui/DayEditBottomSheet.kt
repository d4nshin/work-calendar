package com.example.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.ui.graphics.Color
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
import com.example.model.DefaultHours
import com.example.model.ResolvedDay
import com.example.model.ScheduleEngine
import com.example.model.ShiftTimes
import com.example.model.ShiftType
import com.example.model.paletteFor
import com.example.ui.theme.LocalScheduleColors
import kotlin.math.abs

private val QuickHourPresets = listOf(0.0, 4.0, 8.0, 10.0, 11.0, 11.5, 12.0, 16.0, 24.0)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DayEditBottomSheet(
    day: ResolvedDay,
    defaultHours: DefaultHours,
    shiftTimes: ShiftTimes,
    secondScheduleName: String,
    onDismiss: () -> Unit,
    onSave: (type: ShiftType, hours: Double, note: String) -> Unit,
    onReset: () -> Unit,
) {
    val colors = LocalScheduleColors.current
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedType by remember(day.date) { mutableStateOf(day.type) }
    var hoursValue by remember(day.date) { mutableDoubleStateOf(day.hours) }
    var hoursText by remember(day.date) { mutableStateOf(ScheduleEngine.formatHours(day.hours)) }
    var noteText by remember(day.date) { mutableStateOf(day.note) }

    fun setHours(newHours: Double) {
        val clamped = newHours.coerceIn(0.0, 24.0)
        hoursValue = clamped
        hoursText = ScheduleEngine.formatHours(clamped)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (colors.isLiquidGlass) Color(0xF20F1B33) else colors.card,
        contentColor = colors.text,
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
                        color = colors.text,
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
                        color = colors.muted,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("day_modal_close"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Закрыть",
                        tint = colors.muted,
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
                                .background(colors.danger.copy(alpha = 0.12f))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Celebration,
                                contentDescription = null,
                                tint = colors.danger,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Праздник РФ: ${day.holidayName}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.danger,
                            )
                        }
                    }

                    if (activeTimeRange != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.cardSub)
                                .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Время смены: $activeTimeRange",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.text,
                            )
                        }
                    }

                    if (day.secondScheduleType != null) {
                        val sharedNow = !selectedType.isWorking && !day.secondScheduleType.isWorking
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (sharedNow) colors.sharedDot.copy(alpha = 0.14f)
                                    else colors.cardSub
                                )
                                .border(
                                    1.dp,
                                    if (sharedNow) colors.sharedDot.copy(alpha = 0.4f) else colors.border,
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
                                    .background(if (sharedNow) colors.sharedDot else colors.muted)
                            )
                            Text(
                                text = buildString {
                                    append("$secondScheduleName: ${day.secondScheduleType.labelRu}")
                                    if (sharedNow) append(" • Общий выходной!")
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (sharedNow) colors.sharedDot else colors.muted,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                color = colors.border,
                modifier = Modifier.padding(vertical = 12.dp),
            )

            // Shift Type Grid (all 8 types)
            Text(
                text = "ТИП ДНЯ",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = colors.muted,
                modifier = Modifier.padding(bottom = 8.dp),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ShiftType.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        pair.forEach { shift ->
                            val palette = colors.paletteFor(shift)
                            val isSelected = selectedType == shift
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.bg)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) colors.primary else palette.border,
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
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hours Counter
            val defaultForSelected = defaultHours.forType(selectedType)
            val isHoursCustom = abs(hoursValue - defaultForSelected) > 0.001

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "ЧАСЫ",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.muted,
                )
                if (isHoursCustom) {
                    Text(
                        text = "Изменено (по ум. ${ScheduleEngine.formatHours(defaultForSelected)}ч)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.customHr,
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
                        color = if (isHoursCustom) colors.customHr else colors.text,
                    ),
                    suffix = { Text("ч", color = colors.muted, fontWeight = FontWeight.SemiBold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.border,
                        focusedContainerColor = colors.cardSub,
                        unfocusedContainerColor = colors.cardSub,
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
                            .background(if (active) colors.primary else colors.cardSub)
                            .border(
                                1.dp,
                                if (active) colors.primary else colors.border,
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
                            color = if (active) Color.White else colors.text,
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
                color = colors.muted,
                modifier = Modifier.padding(bottom = 6.dp),
            )

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                placeholder = {
                    Text(
                        "Например: подмена, совещание, дежурство...",
                        fontSize = 13.sp,
                        color = colors.muted,
                    )
                },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.border,
                    focusedContainerColor = colors.cardSub,
                    unfocusedContainerColor = colors.cardSub,
                    focusedTextColor = colors.text,
                    unfocusedTextColor = colors.text,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("day_note_input"),
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionPillButton(
                    text = "Сбросить",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onReset()
                    },
                    isDanger = true,
                    modifier = Modifier.weight(1f),
                    testTagName = "day_modal_reset",
                )
                ActionPillButton(
                    text = "Сохранить",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(selectedType, hoursValue, noteText)
                    },
                    isPrimary = true,
                    modifier = Modifier.weight(1.4f),
                    testTagName = "day_modal_save",
                )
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
    val colors = LocalScheduleColors.current
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.cardSub)
            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTagName),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.text,
            modifier = Modifier.size(22.dp),
        )
    }
}
