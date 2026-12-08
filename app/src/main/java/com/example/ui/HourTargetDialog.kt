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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RestartAlt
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MonthStats
import com.example.model.ScheduleEngine
import com.example.model.SimpleDate
import com.example.ui.theme.LocalScheduleColors
import kotlin.math.abs

private val MonthlyPresets = listOf(120.0, 144.0, 160.0, 176.0, 180.0, 200.0)
private val WeeklyPresets = listOf(20.0, 32.0, 36.0, 40.0, 48.0, 56.0)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HourTargetDialog(
    year: Int,
    month: Int,
    stats: MonthStats,
    onDismiss: () -> Unit,
    onSave: (customMonthTarget: Double?, weeklyTarget: Double) -> Unit,
) {
    val colors = LocalScheduleColors.current
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val monthTitle = remember(year, month) { SimpleDate(year, month, 1).monthTitleRu() }

    val sheetBg = if (colors.isDark) Color(0xFF090E1A) else colors.card
    val fieldBg = if (colors.isDark) Color(0xFF111829) else colors.cardSub
    val borderColor = if (colors.isDark) Color(0xFF23304A) else colors.border
    val textColor = if (colors.isDark) Color(0xFFF8FAFC) else colors.text
    val mutedColor = if (colors.isDark) Color(0xFF94A3B8) else colors.muted

    var useCustomMonth by remember(year, month, stats.isCustomNorm) { mutableStateOf(stats.isCustomNorm) }
    var monthInput by remember(year, month, stats.normHours) {
        mutableStateOf(ScheduleEngine.formatHours(stats.normHours))
    }
    var weekInput by remember(stats.weeklyTargetHours) {
        mutableStateOf(ScheduleEngine.formatHours(stats.weeklyTargetHours))
    }

    val parsedMonthTarget = if (useCustomMonth) {
        monthInput.toDoubleOrNull()?.coerceIn(0.0, 744.0) ?: stats.rfNormHours
    } else {
        stats.rfNormHours
    }
    val parsedWeekTarget = weekInput.toDoubleOrNull()?.coerceIn(0.0, 168.0) ?: stats.weeklyTargetHours

    val monthDelta = stats.totalHours - parsedMonthTarget
    val monthDeltaText = when {
        monthDelta > 0.05 -> "+${ScheduleEngine.formatHours(monthDelta)} ч сверх цели"
        monthDelta < -0.05 -> "осталось ${ScheduleEngine.formatHours(abs(monthDelta))} ч"
        else -> "ровно по цели"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = textColor,
        scrimColor = Color(0xBD020617),
        dragHandle = { BottomSheetDefaults.DragHandle(color = mutedColor.copy(alpha = 0.5f)) },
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
                        text = "Цели по часам",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                    )
                    Text(
                        text = "$monthTitle • индивидуальная норма",
                        fontSize = 12.sp,
                        color = mutedColor,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("norm_dialog_close"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Закрыть",
                        tint = mutedColor,
                    )
                }
            }

            HorizontalDivider(
                color = borderColor,
                modifier = Modifier.padding(vertical = 10.dp),
            )

            // Section 1: Per-month target
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "ЦЕЛЬ НА ${monthTitle.uppercase()}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = mutedColor,
                )
                if (useCustomMonth) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.primarySoft)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                useCustomMonth = false
                                monthInput = ScheduleEngine.formatHours(stats.rfNormHours)
                            }
                            .testTag("norm_reset_rf_button")
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "По норме РФ (${ScheduleEngine.formatHours(stats.rfNormHours)}ч)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                        )
                    }
                } else {
                    Text(
                        text = "Сейчас: норма РФ",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.sharedDot,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = monthInput,
                onValueChange = { raw ->
                    val clean = raw.replace(',', '.')
                    if (clean.isEmpty() || clean.matches(Regex("^\\d{0,3}(\\.\\d{0,2})?$"))) {
                        monthInput = clean
                        val v = clean.toDoubleOrNull()
                        useCustomMonth = v != null && abs(v - stats.rfNormHours) > 0.01
                    }
                },
                label = { Text("Сколько часов нужно за месяц", fontSize = 12.sp) },
                suffix = { Text("ч", color = mutedColor, fontWeight = FontWeight.SemiBold) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = borderColor,
                    focusedContainerColor = fieldBg,
                    unfocusedContainerColor = fieldBg,
                    focusedTextColor = textColor,
                    unfocusedTextColor = textColor,
                    focusedLabelColor = colors.primary,
                    unfocusedLabelColor = mutedColor,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("norm_month_input"),
            )

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MonthlyPresets.forEach { preset ->
                    val active = abs(parsedMonthTarget - preset) < 0.05
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) colors.primary else fieldBg)
                            .border(
                                1.dp,
                                if (active) colors.primary else borderColor,
                                RoundedCornerShape(8.dp),
                            )
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                monthInput = ScheduleEngine.formatHours(preset)
                                useCustomMonth = abs(preset - stats.rfNormHours) > 0.01
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "${ScheduleEngine.formatHours(preset)}ч",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) colors.onPrimary else textColor,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Live actual vs target preview for the month
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(fieldBg)
                    .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                    .padding(horizontal = 11.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Факт: ${ScheduleEngine.formatHours(stats.totalHours)} ч",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor,
                )
                Text(
                    text = monthDeltaText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        monthDelta > 0.05 -> colors.noteDot
                        monthDelta < -0.05 -> colors.primary
                        else -> colors.sharedDot
                    },
                )
            }

            HorizontalDivider(
                color = borderColor,
                modifier = Modifier.padding(vertical = 14.dp),
            )

            // Section 2: Weekly target
            Text(
                text = "ЦЕЛЬ НА НЕДЕЛЮ (ПН–ВС)",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = mutedColor,
                modifier = Modifier.padding(bottom = 8.dp),
            )

            OutlinedTextField(
                value = weekInput,
                onValueChange = { raw ->
                    val clean = raw.replace(',', '.')
                    if (clean.isEmpty() || clean.matches(Regex("^\\d{0,3}(\\.\\d{0,2})?$"))) {
                        weekInput = clean
                    }
                },
                label = { Text("Сколько часов нужно за неделю", fontSize = 12.sp) },
                suffix = { Text("ч", color = mutedColor, fontWeight = FontWeight.SemiBold) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = borderColor,
                    focusedContainerColor = fieldBg,
                    unfocusedContainerColor = fieldBg,
                    focusedTextColor = textColor,
                    unfocusedTextColor = textColor,
                    focusedLabelColor = colors.primary,
                    unfocusedLabelColor = mutedColor,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("norm_week_input"),
            )

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                WeeklyPresets.forEach { preset ->
                    val active = abs(parsedWeekTarget - preset) < 0.05
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) colors.primary else fieldBg)
                            .border(
                                1.dp,
                                if (active) colors.primary else borderColor,
                                RoundedCornerShape(8.dp),
                            )
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                weekInput = ScheduleEngine.formatHours(preset)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "${ScheduleEngine.formatHours(preset)}ч",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) colors.onPrimary else textColor,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(fieldBg)
                        .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                        .springScaleClickable(pressedScale = 0.96f, onClick = onDismiss)
                        .testTag("norm_dialog_cancel"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Отмена",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textColor,
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.primary)
                        .springScaleClickable(pressedScale = 0.96f) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            val finalMonthTarget = if (useCustomMonth) {
                                monthInput.toDoubleOrNull()?.coerceIn(0.0, 744.0)
                            } else {
                                null
                            }
                            onSave(finalMonthTarget, parsedWeekTarget)
                        }
                        .testTag("norm_dialog_save"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Сохранить цели",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimary,
                    )
                }
            }
        }
    }
}
