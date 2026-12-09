package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CustomDayPreset
import com.example.model.MonthStats
import com.example.model.ResolvedDay
import com.example.model.SalaryBreakdown
import com.example.model.ScheduleEngine
import com.example.model.ShiftType
import com.example.model.SimpleDate
import com.example.model.TodayStatusSummary
import com.example.model.WeekRow
import com.example.model.paletteFor
import com.example.ui.theme.LocalScheduleColors
import com.example.viewmodel.WorkScheduleUiState
import com.example.viewmodel.WorkScheduleViewModel
import kotlin.math.abs
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private const val PAGER_TOTAL_PAGES = 2400
private const val PAGER_ORIGIN_PAGE = 1200

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalendarTab(
    uiState: WorkScheduleUiState,
    viewModel: WorkScheduleViewModel,
    modifier: Modifier = Modifier,
) {
    val colors = LocalScheduleColors.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val originDate = remember(uiState.today.year, uiState.today.month) {
        SimpleDate(uiState.today.year, uiState.today.month, 1)
    }

    fun targetPageFor(year: Int, month: Int): Int {
        val diffMonths = (year - originDate.year) * 12 + (month - originDate.month)
        return (PAGER_ORIGIN_PAGE + diffMonths).coerceIn(0, PAGER_TOTAL_PAGES - 1)
    }

    val pagerState = rememberPagerState(
        initialPage = targetPageFor(uiState.displayYear, uiState.displayMonth),
        pageCount = { PAGER_TOTAL_PAGES },
    )

    // Sync pager swipe -> ViewModel
    LaunchedEffect(pagerState, originDate) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                val target = originDate.plusMonths(page - PAGER_ORIGIN_PAGE)
                viewModel.setDisplayMonth(target.year, target.month)
            }
    }

    // Sync external month changes (e.g. Today button or Analytics bar click) -> pager
    LaunchedEffect(uiState.displayYear, uiState.displayMonth) {
        val desired = targetPageFor(uiState.displayYear, uiState.displayMonth)
        if (pagerState.currentPage != desired) {
            if (abs(pagerState.currentPage - desired) <= 2) {
                pagerState.animateScrollToPage(desired)
            } else {
                pagerState.scrollToPage(desired)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Today Status Hero Banner
        TodayHeroBanner(
            summary = uiState.todayStatus,
            onClickToday = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.openDayEditor(uiState.today)
            },
        )

        // Batch Multi-Select Action Bar
        AnimatedVisibility(
            visible = uiState.selectionMode,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            BatchSelectionBar(
                selectedCount = uiState.selectedDates.size,
                canFillRange = uiState.selectedDates.size >= 2,
                recentCustomDays = uiState.persisted.recentCustomDays,
                onFillRange = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.fillRangeBetweenSelected()
                },
                onApplyShift = { shift ->
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.applyShiftToSelected(shift)
                },
                onApplyCustomPreset = { preset ->
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.applyShiftToSelected(
                        type = ShiftType.CUSTOM,
                        customLabel = preset.name,
                        customColorKey = preset.colorKey,
                        customHours = preset.defaultHours,
                    )
                },
                onResetSelected = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.resetSelectedOverrides()
                },
                onClose = viewModel::clearSelection,
            )
        }

        // Main Calendar Card with HorizontalPager
        AppCard {
            // Calendar Month Header
            val monthTitle = remember(uiState.displayYear, uiState.displayMonth) {
                SimpleDate(uiState.displayYear, uiState.displayMonth, 1).monthTitleRu()
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedContent(
                    targetState = monthTitle,
                    transitionSpec = {
                        (fadeIn(tween(190)) + slideInVertically(tween(210)) { it / 5 })
                            .togetherWith(fadeOut(tween(130)) + slideOutVertically(tween(150)) { -it / 5 })
                    },
                    label = "calendar_month_title_anim",
                    modifier = Modifier.weight(1f),
                ) { animatedMonth ->
                    Text(
                        text = animatedMonth,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("calendar_month_title"),
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SmallNavIconBtn(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.prev_month_desc),
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                            }
                        },
                        testTagName = "prev_month_button",
                    )
                    ActionPillButton(
                        text = stringResource(R.string.today_button),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch { pagerState.animateScrollToPage(PAGER_ORIGIN_PAGE) }
                            viewModel.goToToday()
                        },
                        testTagName = "today_button",
                    )
                    SmallNavIconBtn(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.next_month_desc),
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    (pagerState.currentPage + 1).coerceAtMost(PAGER_TOTAL_PAGES - 1)
                                )
                            }
                        },
                        testTagName = "next_month_button",
                    )
                }
            }

            // Weekday labels (Mon–Sun)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SimpleDate.WEEKDAYS_SHORT.forEachIndexed { idx, label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (idx >= 5) colors.danger.copy(alpha = 0.78f) else colors.muted,
                    )
                }
            }

            // Smooth HorizontalPager for month grid
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calendar_pager"),
            ) { page ->
                val pageDate = remember(originDate, page) {
                    originDate.plusMonths(page - PAGER_ORIGIN_PAGE)
                }
                val pageWeeks = remember(uiState.persisted, uiState.today, pageDate) {
                    viewModel.getCachedWeeks(pageDate.year, pageDate.month, uiState.persisted, uiState.today)
                }
                val activeHighlight = if (
                    pageDate.year == uiState.displayYear && pageDate.month == uiState.displayMonth
                ) uiState.highlightedWeekIndex else null

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    pageWeeks.forEach { week ->
                        val isWeekHighlighted = activeHighlight == week.index
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            week.days.forEach { day ->
                                val isSelected = uiState.selectionMode && day.date in uiState.selectedDates
                                val isFocusedForEdit = uiState.editingDay?.date == day.date
                                CalendarDayCell(
                                    day = day,
                                    isWeekHighlighted = isWeekHighlighted,
                                    isSelected = isSelected || isFocusedForEdit,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (uiState.selectionMode) {
                                            viewModel.toggleDateInSelection(day.date)
                                        } else {
                                            viewModel.openDayEditor(day.date)
                                        }
                                    },
                                    onLongClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        if (uiState.selectionMode) {
                                            viewModel.clearSelection()
                                        }
                                        viewModel.openDayEditor(day.date)
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            // Selection hint only when multi-select is active (keeps main screen uncluttered)
            AnimatedVisibility(visible = uiState.selectionMode) {
                Text(
                    text = "Нажимайте на дни или выберите начало и конец → «Диапазон»",
                    fontSize = 11.5.sp,
                    color = colors.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DotLegend(color = colors.noteDot, label = "Заметка")
                if (uiState.persisted.showHolidays) {
                    Spacer(modifier = Modifier.width(10.dp))
                    DotLegend(color = colors.danger, label = "Праздник")
                }
                if (uiState.persisted.secondSchedule.enabled) {
                    Spacer(modifier = Modifier.width(10.dp))
                    DotLegend(color = colors.sharedDot, label = "Общий вых.")
                }
            }
        }

        // Collapsible Summary & Weeks Card (collapsed by default to keep calendar clean)
        CollapsibleCalendarSummaryCard(
            stats = uiState.monthStats,
            salaryBreakdown = uiState.salaryBreakdown,
            weeks = uiState.weeks,
            highlightedWeekIndex = uiState.highlightedWeekIndex,
            secondScheduleEnabled = uiState.persisted.secondSchedule.enabled,
            expanded = uiState.isSummaryExpanded,
            onToggleExpanded = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.toggleCalendarSummaryExpanded()
            },
            onOpenNormEditor = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.openNormEditor()
            },
            onWeekClick = { idx ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.toggleHighlightWeek(idx)
            },
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun TodayHeroBanner(
    summary: TodayStatusSummary,
    onClickToday: () -> Unit,
) {
    val colors = LocalScheduleColors.current
    val todayDay = summary.todayDay
    val palette = colors.paletteFor(todayDay)

    val gradient = Brush.horizontalGradient(
        colors = listOf(
            palette.bg,
            colors.card,
        )
    )

    val bannerModifier = if (colors.isLiquidGlass) {
        Modifier
            .fillMaxWidth()
            .liquidGlassSurface(
                cornerRadius = 24.dp,
                tint = Color(0x36151822),
                highlightStrength = 1.05f,
                accentRim = palette.border,
            )
            .springScaleClickable(pressedScale = 0.975f, onClick = onClickToday)
            .testTag("today_hero_banner")
            .padding(horizontal = 16.dp, vertical = 13.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(gradient)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .springScaleClickable(pressedScale = 0.975f, onClick = onClickToday)
            .testTag("today_hero_banner")
            .padding(horizontal = 14.dp, vertical = 12.dp)
    }

    Row(
        modifier = bannerModifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.text.copy(alpha = 0.14f))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "СЕГОДНЯ",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.text,
                    )
                }
                Text(
                    text = todayDay.displayLabel,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (todayDay.hours > 0.0) {
                    Text(
                        text = "• ${ScheduleEngine.formatHours(todayDay.hours)} ч",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.text,
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            val statusSubtitle = buildString {
                todayDay.timeRange?.let { append("$it  •  ") }
                if (todayDay.isEffectiveWorking) {
                    val daysToOff = summary.nextOffDaysAhead
                    when (daysToOff) {
                        null -> append("Завтра: ${summary.tomorrowDay.displayLabel}")
                        1 -> append("Завтра выходной")
                        else -> append("До выходного: $daysToOff дн.")
                    }
                } else {
                    val nextWork = summary.nextWorkDay
                    if (nextWork != null) {
                        val wd = SimpleDate.WEEKDAYS_SHORT[nextWork.date.dayOfWeek - 1]
                        append("Следующая смена: $wd, ${nextWork.date.shortDateRu()} (${nextWork.displayShortLabel})")
                    } else {
                        append("Завтра: ${summary.tomorrowDay.displayLabel}")
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = colors.muted,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = statusSubtitle,
                    fontSize = 12.sp,
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun BatchSelectionBar(
    selectedCount: Int,
    canFillRange: Boolean,
    recentCustomDays: List<CustomDayPreset>,
    onFillRange: () -> Unit,
    onApplyShift: (ShiftType) -> Unit,
    onApplyCustomPreset: (CustomDayPreset) -> Unit,
    onResetSelected: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = LocalScheduleColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.primarySoft)
            .border(1.5.dp, colors.primary, RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Выбрано дней: $selectedCount",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = colors.primary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (canFillRange) {
                    ActionPillButton(
                        text = "Диапазон",
                        icon = Icons.Rounded.DateRange,
                        onClick = onFillRange,
                        isPrimary = true,
                        testTagName = "batch_fill_range",
                    )
                }
                if (selectedCount > 0) {
                    ActionPillButton(
                        text = "",
                        icon = Icons.Rounded.DeleteSweep,
                        onClick = onResetSelected,
                        isDanger = true,
                        testTagName = "batch_reset_selected",
                    )
                }
                ActionPillButton(
                    text = "",
                    icon = Icons.Rounded.Close,
                    onClick = onClose,
                    testTagName = "batch_close",
                )
            }
        }

        if (selectedCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val quickBatchOrder = listOf(
                    ShiftType.HOLIDAY,
                    ShiftType.VACATION,
                    ShiftType.SICK,
                    ShiftType.OFF,
                    ShiftType.DAY,
                    ShiftType.NIGHT,
                    ShiftType.FULL,
                    ShiftType.EXTRA,
                    ShiftType.SLEEP,
                )
                quickBatchOrder.forEach { shift ->
                    val palette = colors.paletteFor(shift)
                    val chipMod = if (colors.isLiquidGlass) {
                        Modifier
                            .mosaicGlassTile(
                                cornerRadius = 11.dp,
                                fillTint = palette.bg,
                                rimColor = palette.border,
                                highlightStrength = 0.85f,
                            )
                            .springScaleClickable(pressedScale = 0.94f) { onApplyShift(shift) }
                            .testTag("batch_apply_${shift.key}")
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    } else {
                        Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(palette.bg)
                            .border(1.dp, palette.border, RoundedCornerShape(9.dp))
                            .clickable { onApplyShift(shift) }
                            .testTag("batch_apply_${shift.key}")
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    }
                    Box(modifier = chipMod) {
                        Text(
                            text = shift.labelRu,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.text,
                        )
                    }
                }
                recentCustomDays.forEach { preset ->
                    val palette = colors.paletteFor(ShiftType.CUSTOM, preset.colorKey)
                    val chipMod = if (colors.isLiquidGlass) {
                        Modifier
                            .mosaicGlassTile(
                                cornerRadius = 11.dp,
                                fillTint = palette.bg,
                                rimColor = palette.border,
                                highlightStrength = 0.88f,
                            )
                            .springScaleClickable(pressedScale = 0.94f) { onApplyCustomPreset(preset) }
                            .testTag("batch_apply_custom_${preset.id}")
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    } else {
                        Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(palette.bg)
                            .border(1.dp, palette.border, RoundedCornerShape(9.dp))
                            .clickable { onApplyCustomPreset(preset) }
                            .testTag("batch_apply_custom_${preset.id}")
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    }
                    Box(modifier = chipMod) {
                        Text(
                            text = preset.name,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalendarDayCell(
    day: ResolvedDay,
    isWeekHighlighted: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalScheduleColors.current
    val palette = colors.paletteFor(day)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val borderWidth = when {
        isSelected -> 2.dp
        day.isToday || isWeekHighlighted -> 2.dp
        else -> 1.dp
    }
    val targetBorderColor = when {
        isSelected -> colors.primary
        day.isToday || isWeekHighlighted -> colors.primary
        else -> palette.border
    }
    val animatedBorderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(180),
        label = "cell_border",
    )
    val animatedBgColor by animateColorAsState(
        targetValue = if (isSelected) colors.primarySoft else palette.bg,
        animationSpec = tween(180),
        label = "cell_bg",
    )
    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 560f),
        label = "cell_press_progress",
    )
    val cellScale by animateFloatAsState(
        targetValue = when {
            isPressed && colors.isLiquidGlass -> 0.935f
            isPressed -> 0.96f
            isSelected -> 0.96f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 500f),
        label = "cell_scale",
    )
    val pressDepthY by animateDpAsState(
        targetValue = if (isPressed && colors.isLiquidGlass) 1.5.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 560f),
        label = "cell_press_depth",
    )
    val cellCorner = if (colors.isLiquidGlass) 13.dp else 10.dp

    val surfaceModifier = if (colors.isLiquidGlass) {
        modifier
            .graphicsLayer {
                scaleX = cellScale
                scaleY = cellScale
                translationY = pressDepthY.toPx()
            }
            .heightIn(min = 58.dp)
            .alpha(if (day.isOtherMonth) 0.38f else 1f)
            .mosaicGlassTile(
                cornerRadius = cellCorner,
                fillTint = animatedBgColor,
                rimColor = animatedBorderColor,
                pressProgress = pressProgress,
                highlightStrength = if (day.type == ShiftType.OFF && !isSelected && !day.isToday) 0.52f else 1.0f,
            )
            .then(
                if (isSelected || day.isToday || isWeekHighlighted) {
                    Modifier.border(borderWidth, animatedBorderColor, RoundedCornerShape(cellCorner))
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .testTag("day_cell_${day.date.toKey()}")
            .padding(horizontal = 3.5.dp, vertical = 5.dp)
    } else {
        modifier
            .graphicsLayer {
                scaleX = cellScale
                scaleY = cellScale
            }
            .heightIn(min = 58.dp)
            .alpha(if (day.isOtherMonth) 0.38f else 1f)
            .clip(RoundedCornerShape(cellCorner))
            .background(animatedBgColor)
            .border(borderWidth, animatedBorderColor, RoundedCornerShape(cellCorner))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .testTag("day_cell_${day.date.toKey()}")
            .padding(horizontal = 3.5.dp, vertical = 5.dp)
    }

    Box(modifier = surfaceModifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val isCustomHoliday = day.type == ShiftType.HOLIDAY
                    Text(
                        text = day.date.day.toString(),
                        color = if (isCustomHoliday) {
                            palette.text
                        } else if (day.holidayName != null && !day.isOtherMonth) {
                            colors.danger
                        } else {
                            palette.text
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        lineHeight = 14.sp,
                        maxLines = 1,
                        softWrap = false,
                    )
                    if (!isCustomHoliday && day.holidayName != null && !day.isOtherMonth) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(colors.danger)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(2.dp))
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Выбрано",
                        tint = colors.primary,
                        modifier = Modifier.size(13.dp),
                    )
                } else if (day.hours > 0.0) {
                    Text(
                        text = "${ScheduleEngine.formatHours(day.hours)}ч",
                        color = if (day.isCustomHours) colors.customHr else palette.text.copy(alpha = 0.85f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = (-0.4).sp,
                        lineHeight = 11.sp,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = day.displayShortLabel,
                    color = palette.text,
                    fontSize = 9.5.sp,
                    letterSpacing = (-0.2).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (day.note.isNotEmpty() || day.isSharedOff) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (day.note.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(5.5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (day.isNoteRead) colors.sharedDot.copy(alpha = 0.65f)
                                        else colors.noteDot
                                    )
                            )
                        }
                        if (day.isSharedOff) {
                            Box(
                                modifier = Modifier
                                    .size(5.5.dp)
                                    .clip(CircleShape)
                                    .background(colors.sharedDot)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallNavIconBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTagName: String,
) {
    val colors = LocalScheduleColors.current
    val btnMod = if (colors.isLiquidGlass) {
        Modifier
            .size(40.dp)
            .liquidGlassSurface(
                cornerRadius = 20.dp,
                tint = Color(0x2E192232),
                highlightStrength = 0.9f,
            )
            .springScaleClickable(pressedScale = 0.9f, onClick = onClick)
            .testTag(testTagName)
    } else {
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
            .springScaleClickable(pressedScale = 0.9f, onClick = onClick)
            .testTag(testTagName)
    }
    Box(
        modifier = btnMod,
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.text,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun DotLegend(color: Color, label: String) {
    val colors = LocalScheduleColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = colors.muted,
        )
    }
}

@Composable
private fun CollapsibleCalendarSummaryCard(
    stats: MonthStats,
    salaryBreakdown: SalaryBreakdown,
    weeks: List<WeekRow>,
    highlightedWeekIndex: Int?,
    secondScheduleEnabled: Boolean,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onOpenNormEditor: () -> Unit,
    onWeekClick: (Int) -> Unit,
) {
    val colors = LocalScheduleColors.current
    val delta = stats.overtimeDelta
    val deltaBadgeText = when {
        delta > 0.05 -> "+${ScheduleEngine.formatHours(delta)} ч"
        delta < -0.05 -> "−${ScheduleEngine.formatHours(abs(delta))} ч"
        else -> "Норма"
    }
    val deltaColor = when {
        delta > 0.05 -> colors.noteDot
        delta < -0.05 -> colors.muted
        else -> colors.sharedDot
    }
    val progress = if (stats.normHours > 0.0) {
        (stats.totalHours / stats.normHours).toFloat().coerceIn(0f, 1f)
    } else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 260f),
        label = "cal_summary_progress",
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "cal_summary_chevron",
    )

    AppCard {
        // Compact header strip — always visible
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleExpanded)
                .testTag("calendar_summary_toggle")
                .padding(vertical = 2.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${ScheduleEngine.formatHours(stats.totalHours)} / ${ScheduleEngine.formatHours(stats.normHours)} ч",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.text,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (stats.isCustomNorm) colors.primarySoft else colors.cardSub
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = if (stats.isCustomNorm) "Личная цель" else "Норма РФ",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (stats.isCustomNorm) colors.primary else colors.muted,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (expanded) {
                            "Свернуть статистику и недели"
                        } else {
                            "Статистика и недели (${stats.workShifts} см.)"
                        },
                        fontSize = 11.5.sp,
                        color = colors.muted,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(deltaColor.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = deltaBadgeText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = deltaColor,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (expanded) "Свернуть итоги" else "Развернуть итоги",
                        tint = colors.muted,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer { rotationZ = chevronRotation },
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = when {
                    delta > 0.05 -> colors.noteDot
                    delta >= -0.05 -> colors.sharedDot
                    else -> colors.primary
                },
                trackColor = colors.cardSub,
            )
        }

        // Collapsible detailed stats & weeks breakdown
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 360f)) + fadeIn(tween(200)),
            exit = shrinkVertically(spring(dampingRatio = 0.85f, stiffness = 380f)) + fadeOut(tween(150)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    color = colors.border,
                    modifier = Modifier.padding(vertical = 12.dp),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (stats.isCustomNorm) {
                            "Цель месяца: ${ScheduleEngine.formatHours(stats.normHours)} ч (РФ: ${ScheduleEngine.formatHours(stats.rfNormHours)} ч)"
                        } else {
                            "По норме РФ: ${ScheduleEngine.formatHours(stats.normHours)} ч"
                        },
                        fontSize = 11.5.sp,
                        color = colors.muted,
                        modifier = Modifier.weight(1f),
                    )
                    ActionPillButton(
                        text = "Цель",
                        icon = Icons.Rounded.Tune,
                        onClick = onOpenNormEditor,
                        testTagName = "calendar_edit_norm_button",
                    )
                }

                CalendarStatsGrid(
                    stats = stats,
                    salaryBreakdown = salaryBreakdown,
                    secondScheduleEnabled = secondScheduleEnabled,
                )

                HorizontalDivider(
                    color = colors.border,
                    modifier = Modifier.padding(vertical = 12.dp),
                )

                WeeksBreakdownSection(
                    weeks = weeks,
                    weeklyTargetHours = stats.weeklyTargetHours,
                    highlightedWeekIndex = highlightedWeekIndex,
                    onWeekClick = onWeekClick,
                )
            }
        }
    }
}

@Composable
private fun CalendarStatsGrid(
    stats: MonthStats,
    salaryBreakdown: SalaryBreakdown,
    secondScheduleEnabled: Boolean,
) {
    val colors = LocalScheduleColors.current
    val delta = stats.overtimeDelta
    val deltaStr = when {
        delta > 0.05 -> "+${ScheduleEngine.formatHours(delta)}ч к цели"
        delta < -0.05 -> "−${ScheduleEngine.formatHours(abs(delta))}ч до цели"
        else -> "ровно по цели"
    }
    val weekDelta = stats.currentWeekDelta
    val weekSub = if (stats.weeklyTargetHours > 0.0) {
        val sign = when {
            weekDelta > 0.05 -> "+${ScheduleEngine.formatHours(weekDelta)}ч"
            weekDelta < -0.05 -> "−${ScheduleEngine.formatHours(abs(weekDelta))}ч"
            else -> "норма"
        }
        "Неделя (цель ${ScheduleEngine.formatHours(stats.weeklyTargetHours)}ч • $sign)"
    } else {
        "Текущая неделя"
    }

    val boxes = listOf(
        QuadStat(
            value = "${ScheduleEngine.formatHours(stats.totalHours)} ч",
            label = "Месяц ($deltaStr)",
            accent = colors.primary,
        ),
        QuadStat(
            value = "${ScheduleEngine.formatHours(stats.currentWeekHours)} ч",
            label = weekSub,
        ),
        QuadStat(
            value = "${stats.workShifts} см.",
            label = "${if (stats.isCustomNorm) "Цель" else "Норма"} ${ScheduleEngine.formatHours(stats.normHours)} ч",
        ),
        if (secondScheduleEnabled) {
            QuadStat(
                value = "${stats.sharedOffDays} / ${stats.offDays}",
                label = "Общих / Выходных",
                accent = if (stats.sharedOffDays > 0) colors.sharedDot else null,
            )
        } else {
            QuadStat(
                value = stats.offDays.toString(),
                label = "Выходных",
            )
        },
    )

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cols = if (maxWidth >= 500.dp) 4 else 2
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            boxes.chunked(cols).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { box ->
                        val bg = if (box.accent != null) {
                            box.accent.copy(alpha = if (colors.isDark) 0.18f else 0.12f)
                        } else {
                            colors.cardSub
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(bg)
                                .border(
                                    1.dp,
                                    if (box.accent != null) Color.Transparent else colors.border,
                                    RoundedCornerShape(12.dp),
                                )
                                .padding(10.dp),
                        ) {
                            Text(
                                text = box.value,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = box.accent ?: colors.text,
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = box.label,
                                fontSize = 11.sp,
                                color = colors.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (salaryBreakdown.hasRate) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.primarySoft)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = if (salaryBreakdown.ndflAmount > 0.0) "Зарплата на руки" else "Расчёт за месяц",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.text,
                        )
                        Text(
                            text = "Аванс ${ScheduleEngine.formatCurrency(salaryBreakdown.advanceHalf.netAmount)} • Расчёт ${ScheduleEngine.formatCurrency(salaryBreakdown.finalHalf.netAmount)}",
                            fontSize = 11.sp,
                            color = colors.muted,
                        )
                    }
                    Text(
                        text = ScheduleEngine.formatCurrency(salaryBreakdown.netTotal),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                    )
                }
            }
        }
    }
}

private data class QuadStat(
    val value: String,
    val label: String,
    val accent: Color? = null,
)

@Composable
private fun WeeksBreakdownSection(
    weeks: List<WeekRow>,
    weeklyTargetHours: Double,
    highlightedWeekIndex: Int?,
    onWeekClick: (Int) -> Unit,
) {
    val colors = LocalScheduleColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "НЕДЕЛИ (ЦЕЛЬ ${ScheduleEngine.formatHours(weeklyTargetHours)} Ч)",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                color = colors.muted,
            )
            if (highlightedWeekIndex != null) {
                Text(
                    text = "Нажмите ещё раз для снятия",
                    fontSize = 11.sp,
                    color = colors.primary,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            weeks.forEach { week ->
                val isSelected = highlightedWeekIndex == week.index
                val targetBg = when {
                    isSelected -> colors.primarySoft
                    week.isCurrentWeek -> colors.primary.copy(alpha = if (colors.isDark) 0.10f else 0.06f)
                    else -> colors.cardSub
                }
                val targetBorder = when {
                    isSelected -> colors.primary
                    week.isCurrentWeek -> colors.primary.copy(alpha = 0.45f)
                    else -> colors.border
                }
                val bg by animateColorAsState(targetBg, tween(200), label = "week_bg_${week.index}")
                val border by animateColorAsState(targetBorder, tween(200), label = "week_border_${week.index}")
                val rowCorner = if (colors.isLiquidGlass) 14.dp else 10.dp

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(rowCorner))
                        .background(bg)
                        .border(if (isSelected) 1.5.dp else 1.dp, border, RoundedCornerShape(rowCorner))
                        .springScaleClickable(pressedScale = 0.985f) { onWeekClick(week.index) }
                        .testTag("week_row_${week.index}")
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = week.startDate.rangeRu(week.endDate),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.text,
                        )
                        if (week.isCurrentWeek) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(colors.primary)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Текущая",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onPrimary,
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Text(
                            text = "${week.workShifts} см.",
                            fontSize = 11.5.sp,
                            color = colors.muted,
                        )
                        Text(
                            text = "${ScheduleEngine.formatHours(week.totalHours)} ч",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected || week.isCurrentWeek) colors.primary else colors.text,
                        )
                        if (week.targetHours > 0.0) {
                            val wd = week.deltaHours
                            val wdText = when {
                                wd > 0.05 -> "+${ScheduleEngine.formatHours(wd)}"
                                wd < -0.05 -> "−${ScheduleEngine.formatHours(abs(wd))}"
                                else -> "✓"
                            }
                            val wdColor = when {
                                wd > 0.05 -> colors.noteDot
                                wd < -0.05 -> colors.muted
                                else -> colors.sharedDot
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(wdColor.copy(alpha = 0.15f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = wdText,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = wdColor,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
