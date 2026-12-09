package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MonthStats
import com.example.model.PayMode
import com.example.model.SalaryBreakdown
import com.example.model.SalaryConfig
import com.example.model.ScheduleEngine
import com.example.model.ShiftType
import com.example.model.SimpleDate
import com.example.model.YearMonthSummary
import com.example.model.paletteFor
import com.example.ui.theme.LocalScheduleColors
import com.example.viewmodel.WorkScheduleUiState
import com.example.viewmodel.WorkScheduleViewModel
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsTab(
    uiState: WorkScheduleUiState,
    viewModel: WorkScheduleViewModel,
    modifier: Modifier = Modifier,
) {
    val colors = LocalScheduleColors.current
    val monthTitle = remember(uiState.displayYear, uiState.displayMonth) {
        SimpleDate(uiState.displayYear, uiState.displayMonth, 1).monthTitleRu()
    }

    var expandedNorm by remember { mutableStateOf(true) }
    var expandedSalary by remember { mutableStateOf(false) }
    var expandedYearly by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Month Selector Pill
        AppCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(if (colors.isLiquidGlass) 20.dp else 10.dp))
                        .background(colors.cardSub)
                        .border(1.dp, colors.border, RoundedCornerShape(if (colors.isLiquidGlass) 20.dp else 10.dp))
                        .springScaleClickable(pressedScale = 0.9f, onClick = viewModel::prevMonth),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Предыдущий месяц",
                        tint = colors.text,
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AnimatedContent(
                        targetState = monthTitle,
                        transitionSpec = {
                            (fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 5 })
                                .togetherWith(fadeOut(tween(120)) + slideOutVertically(tween(140)) { -it / 5 })
                        },
                        label = "analytics_month_title",
                    ) { animatedTitle ->
                        Text(
                            text = animatedTitle,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.text,
                        )
                    }
                    Text(
                        text = if (uiState.monthStats.isCustomNorm) {
                            "Личная цель: ${ScheduleEngine.formatHours(uiState.monthStats.normHours)} ч"
                        } else {
                            "Норма РФ: ${ScheduleEngine.formatHours(uiState.monthStats.normHours)} ч"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = if (uiState.monthStats.isCustomNorm) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (uiState.monthStats.isCustomNorm) colors.primary else colors.muted,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(if (colors.isLiquidGlass) 20.dp else 10.dp))
                        .background(colors.cardSub)
                        .border(1.dp, colors.border, RoundedCornerShape(if (colors.isLiquidGlass) 20.dp else 10.dp))
                        .springScaleClickable(pressedScale = 0.9f, onClick = viewModel::nextMonth),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Следующий месяц",
                        tint = colors.text,
                    )
                }
            }
        }

        // Collapsible Norm Progress & Shift Distribution Card
        NormAndBreakdownCard(
            stats = uiState.monthStats,
            expanded = expandedNorm,
            onToggle = { expandedNorm = !expandedNorm },
            onOpenNormEditor = viewModel::openNormEditor,
        )

        // Collapsible Salary + Advance/Final Split Card
        SalaryFullCard(
            config = uiState.persisted.salary,
            breakdown = uiState.salaryBreakdown,
            expanded = expandedSalary,
            onToggle = { expandedSalary = !expandedSalary },
            onUpdateSalary = viewModel::updateSalary,
        )

        // Collapsible Yearly 12-Month Bar Chart Card
        YearlyChartCard(
            year = uiState.displayYear,
            selectedMonth = uiState.displayMonth,
            summaries = uiState.yearSummaries,
            hasRate = uiState.salaryBreakdown.hasRate,
            expanded = expandedYearly,
            onToggle = { expandedYearly = !expandedYearly },
            onSelectMonth = { m -> viewModel.setDisplayMonth(uiState.displayYear, m) },
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NormAndBreakdownCard(
    stats: MonthStats,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpenNormEditor: () -> Unit,
) {
    val colors = LocalScheduleColors.current
    val progress = if (stats.normHours > 0.0) {
        (stats.totalHours / stats.normHours).toFloat().coerceIn(0f, 1f)
    } else 0f
    val pct = if (stats.normHours > 0.0) {
        ((stats.totalHours / stats.normHours) * 100.0).roundToInt()
    } else 0
    val delta = stats.overtimeDelta
    val deltaShort = when {
        delta > 0.05 -> "+${ScheduleEngine.formatHours(delta)} ч"
        delta < -0.05 -> "−${ScheduleEngine.formatHours(abs(delta))} ч"
        else -> "0 ч"
    }
    val deltaLabel = when {
        delta > 0.05 -> "Переработка +${ScheduleEngine.formatHours(delta)} ч"
        delta < -0.05 -> if (stats.isCustomNorm) {
            "До цели −${ScheduleEngine.formatHours(abs(delta))} ч"
        } else {
            "До нормы −${ScheduleEngine.formatHours(abs(delta))} ч"
        }
        else -> if (stats.isCustomNorm) "Точно по цели" else "Точно по норме"
    }
    val deltaColor = when {
        delta > 0.05 -> colors.noteDot
        delta < -0.05 -> colors.muted
        else -> colors.sharedDot
    }

    val weekTarget = stats.weeklyTargetHours
    val weekProgress = if (weekTarget > 0.0) {
        (stats.currentWeekHours / weekTarget).toFloat().coerceIn(0f, 1f)
    } else 0f
    val weekDelta = stats.currentWeekDelta
    val weekDeltaLabel = when {
        weekDelta > 0.05 -> "Сверх цели +${ScheduleEngine.formatHours(weekDelta)} ч"
        weekDelta < -0.05 -> "Осталось −${ScheduleEngine.formatHours(abs(weekDelta))} ч"
        else -> "Цель недели выполнена"
    }
    val weekDeltaColor = when {
        weekDelta > 0.05 -> colors.noteDot
        weekDelta < -0.05 -> colors.muted
        else -> colors.sharedDot
    }

    CollapsibleSectionCard(
        icon = Icons.Rounded.Schedule,
        title = "План и факт часов",
        summary = "${ScheduleEngine.formatHours(stats.totalHours)} / ${ScheduleEngine.formatHours(stats.normHours)} ч • $deltaShort ($pct%)",
        expanded = expanded,
        onToggle = onToggle,
        headerTestTag = "analytics_section_norm",
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (stats.isCustomNorm) colors.primarySoft else colors.cardSub)
                    .border(
                        width = 1.dp,
                        color = if (stats.isCustomNorm) colors.primary.copy(alpha = 0.35f) else colors.border,
                        shape = RoundedCornerShape(6.dp),
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = if (stats.isCustomNorm) "Личная цель месяца" else "Норма РФ",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (stats.isCustomNorm) colors.primary else colors.muted,
                )
            }
            ActionPillButton(
                text = "Цель",
                icon = Icons.Rounded.Tune,
                onClick = onOpenNormEditor,
                testTagName = "analytics_edit_norm_button",
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 3-column Actual / Target / Delta comparison tiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NormMetricTile(
                label = "Факт",
                value = "${ScheduleEngine.formatHours(stats.totalHours)} ч",
                valueColor = colors.text,
                modifier = Modifier.weight(1f),
            )
            NormMetricTile(
                label = "Цель",
                value = "${ScheduleEngine.formatHours(stats.normHours)} ч",
                valueColor = colors.primary,
                modifier = Modifier.weight(1f),
            )
            NormMetricTile(
                label = "Разница",
                value = deltaShort,
                valueColor = deltaColor,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        val animatedProgress by animateFloatAsState(
            targetValue = progress,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = 260f),
            label = "norm_progress_anim",
        )

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = if (delta > 0.05) colors.noteDot else colors.primary,
            trackColor = colors.cardSub,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$deltaLabel • $pct%",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = deltaColor,
            )
            if (stats.isCustomNorm) {
                Text(
                    text = "Норма РФ: ${ScheduleEngine.formatHours(stats.rfNormHours)} ч",
                    fontSize = 11.sp,
                    color = colors.muted,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Weekly Target Comparison Box
        val animatedWeekProgress by animateFloatAsState(
            targetValue = weekProgress,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = 260f),
            label = "week_progress_anim",
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.cardSub)
                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenNormEditor)
                .testTag("analytics_weekly_target_card")
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Текущая неделя",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.text,
                )
                Text(
                    text = "${ScheduleEngine.formatHours(stats.currentWeekHours)} / ${ScheduleEngine.formatHours(weekTarget)} ч",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary,
                )
            }
            LinearProgressIndicator(
                progress = { animatedWeekProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (weekDelta > 0.05) colors.noteDot else colors.primary,
                trackColor = colors.card,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = weekDeltaLabel,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = weekDeltaColor,
                )
                Text(
                    text = "Нажать для правки",
                    fontSize = 10.5.sp,
                    color = colors.muted,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ShiftCountBadge(ShiftType.DAY, stats.dayShifts)
            ShiftCountBadge(ShiftType.NIGHT, stats.nightShifts)
            ShiftCountBadge(ShiftType.FULL, stats.fullShifts)
            ShiftCountBadge(ShiftType.EXTRA, stats.extraShifts)
            ShiftCountBadge(ShiftType.OFF, stats.offDays)
            if (stats.vacationDays > 0) ShiftCountBadge(ShiftType.VACATION, stats.vacationDays)
            if (stats.sickDays > 0) ShiftCountBadge(ShiftType.SICK, stats.sickDays)
            if (stats.holidayWorkShifts > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.danger.copy(alpha = 0.14f))
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "В праздники: ${stats.holidayWorkShifts}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.danger,
                    )
                }
            }
        }
    }
}

@Composable
private fun NormMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = LocalScheduleColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.cardSub)
            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = colors.muted,
            maxLines = 1,
        )
        Text(
            text = value,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ShiftCountBadge(type: ShiftType, count: Int) {
    if (count == 0 && type != ShiftType.DAY && type != ShiftType.OFF) return
    val colors = LocalScheduleColors.current
    val palette = colors.paletteFor(type)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(palette.bg)
            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp),
    ) {
        Text(
            text = "${type.labelRu}: $count",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = palette.text,
        )
    }
}

@Composable
private fun SalaryFullCard(
    config: SalaryConfig,
    breakdown: SalaryBreakdown,
    expanded: Boolean,
    onToggle: () -> Unit,
    onUpdateSalary: ((SalaryConfig) -> SalaryConfig) -> Unit,
) {
    val colors = LocalScheduleColors.current

    var rateText by remember { mutableStateOf(if (config.rate > 0) ScheduleEngine.formatHours(config.rate) else "") }
    var nightPctText by remember { mutableStateOf(ScheduleEngine.formatHours(config.nightBonusPercent)) }
    var extraMultText by remember { mutableStateOf(ScheduleEngine.formatHours(config.extraMultiplier)) }
    var bonusText by remember { mutableStateOf(if (config.bonusAmount > 0) ScheduleEngine.formatHours(config.bonusAmount) else "") }

    LaunchedEffect(config) {
        if ((rateText.toDoubleOrNull() ?: 0.0) != config.rate) {
            rateText = if (config.rate > 0) ScheduleEngine.formatHours(config.rate) else ""
        }
        if ((nightPctText.toDoubleOrNull() ?: 0.0) != config.nightBonusPercent) {
            nightPctText = ScheduleEngine.formatHours(config.nightBonusPercent)
        }
        if ((extraMultText.toDoubleOrNull() ?: 0.0) != config.extraMultiplier) {
            extraMultText = ScheduleEngine.formatHours(config.extraMultiplier)
        }
        if ((bonusText.toDoubleOrNull() ?: 0.0) != config.bonusAmount) {
            bonusText = if (config.bonusAmount > 0) ScheduleEngine.formatHours(config.bonusAmount) else ""
        }
    }

    val salarySummary = if (breakdown.hasRate) {
        "${ScheduleEngine.formatCurrency(breakdown.netTotal)} • Аванс ${ScheduleEngine.formatCurrency(breakdown.advanceHalf.netAmount)}"
    } else {
        "Укажите ставку, доплаты и премию"
    }

    CollapsibleSectionCard(
        icon = Icons.Rounded.AccountBalanceWallet,
        title = "Зарплата, аванс и расчёт",
        summary = salarySummary,
        expanded = expanded,
        onToggle = onToggle,
        headerTestTag = "analytics_section_salary",
    ) {

        SegmentedModeBar(
            options = PayMode.entries.map { it.labelRu },
            selectedIndex = PayMode.entries.indexOf(config.payMode),
            onSelect = { idx ->
                val mode = PayMode.entries[idx]
                onUpdateSalary { it.copy(payMode = mode) }
            },
        )

        Spacer(modifier = Modifier.height(10.dp))

        val rateLabel = when (config.payMode) {
            PayMode.HOURLY -> "Ставка за час"
            PayMode.PER_SHIFT -> "Ставка за смену"
            PayMode.FIXED_SALARY -> "Оклад за месяц"
        }
        val rateSuffix = when (config.payMode) {
            PayMode.HOURLY -> "₽/ч"
            PayMode.PER_SHIFT -> "₽/см"
            PayMode.FIXED_SALARY -> "₽"
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CompactNumberField(
                label = rateLabel,
                value = rateText,
                suffix = rateSuffix,
                onValueChange = { txt ->
                    rateText = txt
                    onUpdateSalary { it.copy(rate = txt.toDoubleOrNull() ?: 0.0) }
                },
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("salary_rate_input"),
            )
            CompactNumberField(
                label = "Премия",
                value = bonusText,
                suffix = "₽",
                onValueChange = { txt ->
                    bonusText = txt
                    onUpdateSalary { it.copy(bonusAmount = txt.toDoubleOrNull() ?: 0.0) }
                },
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CompactNumberField(
                label = "Доплата ночь",
                value = nightPctText,
                suffix = "%",
                onValueChange = { txt ->
                    nightPctText = txt
                    onUpdateSalary { it.copy(nightBonusPercent = (txt.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 300.0)) }
                },
                modifier = Modifier.weight(1f),
            )
            CompactNumberField(
                label = "Коэф. подработки",
                value = extraMultText,
                suffix = "×",
                onValueChange = { txt ->
                    extraMultText = txt
                    onUpdateSalary { it.copy(extraMultiplier = (txt.toDoubleOrNull() ?: 1.0).coerceIn(0.1, 10.0)) }
                },
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        ToggleSettingRow(
            title = "Вычесть НДФЛ 13%",
            checked = config.deductNdfl,
            onCheckedChange = { checked -> onUpdateSalary { it.copy(deductNdfl = checked) } },
        )

        Spacer(modifier = Modifier.height(6.dp))

        ToggleSettingRow(
            title = "Двойная оплата в праздники (×2)",
            checked = config.doubleHolidayPay,
            onCheckedChange = { checked -> onUpdateSalary { it.copy(doubleHolidayPay = checked) } },
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Advance (1-15) & Final (16-31) Half-Month Payouts
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HalfPayoutBox(
                title = "Аванс (1–15)",
                amount = ScheduleEngine.formatCurrency(breakdown.advanceHalf.netAmount),
                detail = "${ScheduleEngine.formatHours(breakdown.advanceHalf.hours)} ч • ${breakdown.advanceHalf.shifts} см.",
                modifier = Modifier.weight(1f),
            )
            HalfPayoutBox(
                title = "Расчёт (16–31)",
                amount = ScheduleEngine.formatCurrency(breakdown.finalHalf.netAmount),
                detail = "${ScheduleEngine.formatHours(breakdown.finalHalf.hours)} ч • ${breakdown.finalHalf.shifts} см.",
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Detailed Breakdown
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.cardSub)
                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SalaryLine("Основная (${ScheduleEngine.formatHours(breakdown.totalHours)} ч)", ScheduleEngine.formatCurrency(breakdown.basePay))
            if (breakdown.nightBonusPay > 0.0) {
                SalaryLine("Ночные (+${ScheduleEngine.formatHours(config.nightBonusPercent)}%)", "+${ScheduleEngine.formatCurrency(breakdown.nightBonusPay)}")
            }
            if (breakdown.holidayBonusPay > 0.0) {
                SalaryLine("Праздничные ×2 (${ScheduleEngine.formatHours(breakdown.holidayHours)} ч)", "+${ScheduleEngine.formatCurrency(breakdown.holidayBonusPay)}")
            }
            if (breakdown.extraPay > 0.0) {
                SalaryLine("Подработки (${ScheduleEngine.formatHours(breakdown.extraHours)} ч)", "+${ScheduleEngine.formatCurrency(breakdown.extraPay)}")
            }
            if (breakdown.bonusPay > 0.0) {
                SalaryLine("Премия / надбавка", "+${ScheduleEngine.formatCurrency(breakdown.bonusPay)}")
            }
            if (config.deductNdfl && breakdown.ndflAmount > 0.0) {
                SalaryLine("НДФЛ (13%)", "−${ScheduleEngine.formatCurrency(breakdown.ndflAmount)}", colors.danger)
            }

            HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (config.deductNdfl) "Итого на руки" else "Итого за месяц",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                )
                Text(
                    text = ScheduleEngine.formatCurrency(breakdown.netTotal),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary,
                    modifier = Modifier.testTag("salary_net_total"),
                )
            }
        }
    }
}

@Composable
private fun HalfPayoutBox(
    title: String,
    amount: String,
    detail: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalScheduleColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.primarySoft)
            .padding(10.dp),
    ) {
        Text(text = title, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = colors.muted)
        Spacer(modifier = Modifier.height(3.dp))
        Text(text = amount, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.primary, maxLines = 1)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = detail, fontSize = 11.sp, color = colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SalaryLine(label: String, value: String, valueColor: Color? = null) {
    val colors = LocalScheduleColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, fontSize = 12.sp, color = colors.muted, modifier = Modifier.weight(1f))
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = valueColor ?: colors.text)
    }
}

@Composable
private fun YearlyChartCard(
    year: Int,
    selectedMonth: Int,
    summaries: List<YearMonthSummary>,
    hasRate: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSelectMonth: (Int) -> Unit,
) {
    val colors = LocalScheduleColors.current
    var showSalaryMetric by remember { mutableStateOf(false) }
    val useSalary = showSalaryMetric && hasRate

    val totalYearHours = remember(summaries) { summaries.sumOf { it.totalHours } }
    val totalYearShifts = remember(summaries) { summaries.sumOf { it.workShifts } }
    val totalYearSalary = remember(summaries) { summaries.sumOf { it.netSalary } }

    val yearSummary = if (useSalary) {
        "Всего за год: ${ScheduleEngine.formatCurrency(totalYearSalary)}"
    } else {
        "${ScheduleEngine.formatHours(totalYearHours)} ч • $totalYearShifts см."
    }

    CollapsibleSectionCard(
        icon = Icons.Rounded.BarChart,
        title = "Статистика за $year год",
        summary = yearSummary,
        expanded = expanded,
        onToggle = onToggle,
        headerTestTag = "analytics_section_yearly",
    ) {
        if (hasRate) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                ActionPillButton(
                    text = if (useSalary) "Показать часы" else "Показать рубли",
                    onClick = { showSalaryMetric = !showSalaryMetric },
                    testTagName = "yearly_chart_metric_toggle",
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (summaries.size == 12) {
            val values = summaries.map { if (useSalary) it.netSalary else it.totalHours }
            val avgNorm = if (!useSalary) summaries.map { it.normHours }.average() else 0.0
            val maxVal = (values.maxOrNull() ?: 1.0).coerceAtLeast(avgNorm).coerceAtLeast(1.0)
            val animatedRatios = List(12) { idx ->
                val targetRatio = (values[idx] / maxVal).toFloat().coerceIn(0f, 1f)
                animateFloatAsState(
                    targetValue = targetRatio,
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 280f),
                    label = "year_bar_$idx",
                ).value
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .padding(horizontal = 4.dp)
            ) {
                val barCount = 12
                val slotWidth = size.width / barCount
                val barWidth = slotWidth * 0.58f
                val maxBarHeight = size.height - 8.dp.toPx()

                // Reference norm line for hours mode
                if (!useSalary && avgNorm > 0.0) {
                    val normY = size.height - ((avgNorm / maxVal).toFloat() * maxBarHeight)
                    drawLine(
                        color = colors.muted.copy(alpha = 0.45f),
                        start = Offset(0f, normY),
                        end = Offset(size.width, normY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                    )
                }

                summaries.forEachIndexed { idx, item ->
                    val barH = (animatedRatios[idx] * maxBarHeight).coerceAtLeast(4.dp.toPx())
                    val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                    val top = size.height - barH
                    val isSelected = item.month == selectedMonth

                    drawRoundRect(
                        color = if (isSelected) colors.primary else colors.primary.copy(alpha = 0.36f),
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Interactive 12-month tap row
            Row(modifier = Modifier.fillMaxWidth()) {
                summaries.forEach { item ->
                    val isSelected = item.month == selectedMonth
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSelected) colors.primarySoft else Color.Transparent)
                            .clickable { onSelectMonth(item.month) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = item.shortLabel.take(1) + item.shortLabel.drop(1).take(2).lowercase(),
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) colors.primary else colors.muted,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (item.isCustomNorm) colors.primary else Color.Transparent),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ToggleSettingRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    testTagName: String? = null,
) {
    val colors = LocalScheduleColors.current
    val base = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .background(colors.cardSub)
        .border(1.dp, colors.border, RoundedCornerShape(10.dp))
        .clickable { onCheckedChange(!checked) }
        .padding(horizontal = 12.dp, vertical = 6.dp)

    Row(
        modifier = if (testTagName != null) base.testTag(testTagName) else base,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.text,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = colors.muted,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.primary,
            ),
        )
    }
}
