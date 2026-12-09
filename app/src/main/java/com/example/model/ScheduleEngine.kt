package com.example.model

import androidx.compose.runtime.Immutable
import kotlin.math.abs
import kotlin.math.roundToLong

@Immutable
data class ResolvedDay(
    val date: SimpleDate,
    val baseType: ShiftType,
    val type: ShiftType,
    val hours: Double,
    val defaultHoursForType: Double,
    val timeRange: String?,
    val isCustomHours: Boolean,
    val isOverridden: Boolean,
    val note: String,
    val isNoteRead: Boolean,
    val isOtherMonth: Boolean,
    val isToday: Boolean,
    val holidayName: String?,
    val secondScheduleType: ShiftType?,
    val isSharedOff: Boolean,
    val customLabel: String = "",
    val customColorKey: String? = null,
) {
    val displayLabel: String
        get() = if (type == ShiftType.CUSTOM) customLabel.ifBlank { type.labelRu } else type.labelRu

    val displayShortLabel: String
        get() = if (type == ShiftType.CUSTOM) {
            val clean = customLabel.trim()
            when {
                clean.isEmpty() -> type.shortRu
                clean.length <= 6 -> clean
                else -> clean.take(5) + "…"
            }
        } else {
            type.shortRu
        }

    val isEffectiveWorking: Boolean
        get() = type.isWorking || (type == ShiftType.CUSTOM && hours > 0.0)
}

@Immutable
data class WeekRow(
    val index: Int,
    val startDate: SimpleDate,
    val endDate: SimpleDate,
    val days: List<ResolvedDay>,
    val totalHours: Double,
    val targetHours: Double,
    val workShifts: Int,
    val isCurrentWeek: Boolean,
) {
    val deltaHours: Double get() = totalHours - targetHours
}

@Immutable
data class MonthStats(
    val totalHours: Double,
    val normHours: Double,
    val rfNormHours: Double,
    val isCustomNorm: Boolean,
    val currentWeekHours: Double,
    val weeklyTargetHours: Double,
    val workShifts: Int,
    val dayShifts: Int,
    val nightShifts: Int,
    val fullShifts: Int,
    val extraShifts: Int,
    val holidayWorkShifts: Int,
    val offDays: Int,
    val vacationDays: Int,
    val sickDays: Int,
    val sharedOffDays: Int,
    val sharedOffDates: List<SimpleDate>,
) {
    val overtimeDelta: Double get() = totalHours - normHours
    val currentWeekDelta: Double get() = currentWeekHours - weeklyTargetHours
}

@Immutable
data class HalfMonthPayout(
    val hours: Double,
    val shifts: Int,
    val netAmount: Double,
)

@Immutable
data class SalaryBreakdown(
    val hasRate: Boolean,
    val basePay: Double,
    val nightBonusPay: Double,
    val extraPay: Double,
    val holidayBonusPay: Double,
    val bonusPay: Double,
    val grossTotal: Double,
    val ndflAmount: Double,
    val netTotal: Double,
    val totalHours: Double,
    val nightHours: Double,
    val extraHours: Double,
    val holidayHours: Double,
    val totalWorkShifts: Int,
    val advanceHalf: HalfMonthPayout,
    val finalHalf: HalfMonthPayout,
)

@Immutable
data class TodayStatusSummary(
    val todayDay: ResolvedDay,
    val tomorrowDay: ResolvedDay,
    val nextOffDaysAhead: Int?,
    val nextWorkDay: ResolvedDay?,
)

@Immutable
data class NoteEntry(
    val date: SimpleDate,
    val type: ShiftType,
    val hours: Double,
    val note: String,
    val isRead: Boolean,
    val isPast: Boolean,
    val isToday: Boolean,
    val customLabel: String = "",
    val customColorKey: String? = null,
) {
    val displayLabel: String
        get() = if (type == ShiftType.CUSTOM) customLabel.ifBlank { type.labelRu } else type.labelRu

    val displayShortLabel: String
        get() = if (type == ShiftType.CUSTOM) {
            val clean = customLabel.trim()
            if (clean.isEmpty()) type.shortRu else clean.take(10)
        } else {
            type.shortRu
        }
}

@Immutable
data class YearMonthSummary(
    val month: Int,
    val shortLabel: String,
    val totalHours: Double,
    val normHours: Double,
    val isCustomNorm: Boolean = false,
    val netSalary: Double,
    val workShifts: Int,
)

object ScheduleEngine {

    private val SHORT_MONTHS = listOf(
        "Янв", "Фев", "Мар", "Апр", "Май", "Июн",
        "Июл", "Авг", "Сен", "Окт", "Ноя", "Дек"
    )

    fun monthKey(year: Int, month: Int): String = "%04d-%02d".format(year, month)

    fun resolveMonthlyTarget(year: Int, month: Int, state: PersistedAppState): Pair<Double, Boolean> {
        val custom = state.customMonthlyTargets[monthKey(year, month)]
        return if (custom != null) {
            custom to true
        } else {
            RussianHolidays.monthlyNormHours(year, month) to false
        }
    }

    fun resolveBaseShift(date: SimpleDate, config: ScheduleConfig): ShiftType {
        return when (config.mode) {
            ScheduleMode.CYCLIC -> {
                val cycle = config.cycle
                if (cycle.isEmpty()) return ShiftType.OFF
                val diff = config.startDate.daysUntil(date)
                val idx = Math.floorMod(diff, cycle.size.toLong()).toInt()
                cycle[idx]
            }
            ScheduleMode.WEEKLY -> {
                val pattern = config.weeklyPattern
                if (pattern.size != 7) return ShiftType.OFF
                pattern[(date.dayOfWeek - 1).coerceIn(0, 6)]
            }
        }
    }

    fun resolveDay(
        date: SimpleDate,
        state: PersistedAppState,
        displayMonth: Int,
        today: SimpleDate,
    ): ResolvedDay {
        val baseType = resolveBaseShift(date, state.schedule)
        val override = state.overrides[date.toKey()]
        val resolvedType = override?.type ?: baseType
        val defaultForType = state.defaultHours.forType(resolvedType)
        val resolvedHours = override?.hours ?: defaultForType
        val isCustomHours = override?.hours != null &&
            resolvedType != ShiftType.CUSTOM &&
            abs(override.hours - defaultForType) > 0.001
        val isOverridden = override != null && (override.type != null || override.hours != null)

        val isEffectiveWorking = resolvedType.isWorking || (resolvedType == ShiftType.CUSTOM && resolvedHours > 0.0)
        val secondType = if (state.secondSchedule.enabled) {
            resolveBaseShift(date, state.secondSchedule.schedule)
        } else {
            null
        }
        val isSharedOff = secondType != null && !isEffectiveWorking && !secondType.isWorking
        val holiday = if (state.showHolidays) RussianHolidays.holidayName(date) else null

        val customLabel = if (resolvedType == ShiftType.CUSTOM) {
            override?.customLabel?.trim().orEmpty()
        } else ""
        val customColorKey = if (resolvedType == ShiftType.CUSTOM) {
            override?.customColorKey ?: CustomDayColor.AMETHYST.key
        } else null

        return ResolvedDay(
            date = date,
            baseType = baseType,
            type = resolvedType,
            hours = resolvedHours,
            defaultHoursForType = defaultForType,
            timeRange = state.shiftTimes.forType(resolvedType),
            isCustomHours = isCustomHours,
            isOverridden = isOverridden,
            note = override?.note?.trim().orEmpty(),
            isNoteRead = override?.noteRead == true,
            isOtherMonth = date.month != displayMonth,
            isToday = date == today,
            holidayName = holiday,
            secondScheduleType = secondType,
            isSharedOff = isSharedOff,
            customLabel = customLabel,
            customColorKey = customColorKey,
        )
    }

    fun buildMonthWeeks(
        year: Int,
        month: Int,
        state: PersistedAppState,
        today: SimpleDate,
    ): List<WeekRow> {
        val firstOfMonth = SimpleDate(year, month, 1)
        val lastOfMonth = SimpleDate(year, month, SimpleDate.daysInMonth(year, month))

        val gridStart = firstOfMonth.minusDays((firstOfMonth.dayOfWeek - 1).toLong())
        val gridEnd = lastOfMonth.plusDays((7 - lastOfMonth.dayOfWeek).toLong())

        val weeks = mutableListOf<WeekRow>()
        var cursor = gridStart
        var weekIdx = 0

        while (cursor <= gridEnd) {
            val days = (0L..6L).map { offset ->
                resolveDay(cursor.plusDays(offset), state, month, today)
            }
            val totalHours = days.sumOf { it.hours }
            val workShifts = days.count { it.isEffectiveWorking }
            val isCurrentWeek = days.any { it.date == today }

            weeks.add(
                WeekRow(
                    index = weekIdx,
                    startDate = days.first().date,
                    endDate = days.last().date,
                    days = days,
                    totalHours = totalHours,
                    targetHours = state.weeklyTargetHours,
                    workShifts = workShifts,
                    isCurrentWeek = isCurrentWeek,
                )
            )
            cursor = cursor.plusDays(7L)
            weekIdx++
        }
        return weeks
    }

    fun computeCurrentWeekHours(today: SimpleDate, state: PersistedAppState): Double {
        val monday = today.minusDays((today.dayOfWeek - 1).toLong())
        var sum = 0.0
        for (i in 0L..6L) {
            val day = resolveDay(monday.plusDays(i), state, today.month, today)
            sum += day.hours
        }
        return sum
    }

    fun computeTodayStatus(today: SimpleDate, state: PersistedAppState): TodayStatusSummary {
        val todayDay = resolveDay(today, state, today.month, today)
        val tomorrowDay = resolveDay(today.plusDays(1), state, today.month, today)

        var nextOffDaysAhead: Int? = null
        var nextWorkDay: ResolvedDay? = null

        for (offset in 1L..45L) {
            val probe = resolveDay(today.plusDays(offset), state, today.month, today)
            if (nextOffDaysAhead == null && !probe.isEffectiveWorking) {
                nextOffDaysAhead = offset.toInt()
            }
            if (nextWorkDay == null && probe.isEffectiveWorking) {
                nextWorkDay = probe
            }
            if (nextOffDaysAhead != null && nextWorkDay != null) break
        }

        return TodayStatusSummary(
            todayDay = todayDay,
            tomorrowDay = tomorrowDay,
            nextOffDaysAhead = nextOffDaysAhead,
            nextWorkDay = nextWorkDay,
        )
    }

    fun computeMonthStats(
        year: Int,
        month: Int,
        state: PersistedAppState,
        today: SimpleDate,
    ): MonthStats {
        val daysCount = SimpleDate.daysInMonth(year, month)
        var totalHours = 0.0
        var workShifts = 0
        var dayShifts = 0
        var nightShifts = 0
        var fullShifts = 0
        var extraShifts = 0
        var holidayWorkShifts = 0
        var offDays = 0
        var vacationDays = 0
        var sickDays = 0
        val sharedOffDates = mutableListOf<SimpleDate>()

        for (d in 1..daysCount) {
            val date = SimpleDate(year, month, d)
            val resolved = resolveDay(date, state, month, today)
            totalHours += resolved.hours
            if (resolved.isEffectiveWorking) {
                workShifts++
                if (RussianHolidays.isHoliday(date)) holidayWorkShifts++
            }
            when (resolved.type) {
                ShiftType.DAY -> dayShifts++
                ShiftType.NIGHT -> nightShifts++
                ShiftType.FULL -> fullShifts++
                ShiftType.EXTRA -> extraShifts++
                ShiftType.OFF, ShiftType.SLEEP, ShiftType.HOLIDAY -> offDays++
                ShiftType.VACATION -> vacationDays++
                ShiftType.SICK -> sickDays++
                ShiftType.CUSTOM -> if (!resolved.isEffectiveWorking) offDays++
            }
            if (resolved.isSharedOff) {
                sharedOffDates.add(date)
            }
        }

        val rfNorm = RussianHolidays.monthlyNormHours(year, month)
        val (activeTarget, isCustom) = resolveMonthlyTarget(year, month, state)

        return MonthStats(
            totalHours = totalHours,
            normHours = activeTarget,
            rfNormHours = rfNorm,
            isCustomNorm = isCustom,
            currentWeekHours = computeCurrentWeekHours(today, state),
            weeklyTargetHours = state.weeklyTargetHours,
            workShifts = workShifts,
            dayShifts = dayShifts,
            nightShifts = nightShifts,
            fullShifts = fullShifts,
            extraShifts = extraShifts,
            holidayWorkShifts = holidayWorkShifts,
            offDays = offDays,
            vacationDays = vacationDays,
            sickDays = sickDays,
            sharedOffDays = sharedOffDates.size,
            sharedOffDates = sharedOffDates,
        )
    }

    fun computeSalary(
        year: Int,
        month: Int,
        state: PersistedAppState,
        today: SimpleDate,
    ): SalaryBreakdown {
        val cfg = state.salary
        val daysCount = SimpleDate.daysInMonth(year, month)

        var regularHours = 0.0
        var nightHours = 0.0
        var extraHours = 0.0
        var holidayHours = 0.0
        var regularShifts = 0
        var nightShifts = 0
        var extraShifts = 0
        var holidayShifts = 0

        // Half-month counters (1..15 advance, 16..end final)
        var firstHalfHours = 0.0
        var firstHalfShifts = 0
        var firstHalfRegularHours = 0.0
        var firstHalfNightHours = 0.0
        var firstHalfExtraHours = 0.0
        var firstHalfHolidayHours = 0.0
        var firstHalfRegularShifts = 0
        var firstHalfNightShifts = 0
        var firstHalfExtraShifts = 0
        var firstHalfHolidayShifts = 0

        var secondHalfHours = 0.0
        var secondHalfShifts = 0

        for (d in 1..daysCount) {
            val date = SimpleDate(year, month, d)
            val resolved = resolveDay(date, state, month, today)
            val isFirstHalf = d <= 15
            val isHoliday = state.showHolidays && cfg.doubleHolidayPay && RussianHolidays.isHoliday(date)

            if (isFirstHalf) {
                firstHalfHours += resolved.hours
                if (resolved.isEffectiveWorking) firstHalfShifts++
            } else {
                secondHalfHours += resolved.hours
                if (resolved.isEffectiveWorking) secondHalfShifts++
            }

            when (resolved.type) {
                ShiftType.DAY, ShiftType.FULL -> {
                    regularHours += resolved.hours
                    regularShifts++
                    if (isFirstHalf) {
                        firstHalfRegularHours += resolved.hours
                        firstHalfRegularShifts++
                    }
                    if (isHoliday) {
                        holidayHours += resolved.hours
                        holidayShifts++
                        if (isFirstHalf) {
                            firstHalfHolidayHours += resolved.hours
                            firstHalfHolidayShifts++
                        }
                    }
                }
                ShiftType.NIGHT -> {
                    regularHours += resolved.hours
                    nightHours += resolved.hours
                    regularShifts++
                    nightShifts++
                    if (isFirstHalf) {
                        firstHalfRegularHours += resolved.hours
                        firstHalfNightHours += resolved.hours
                        firstHalfRegularShifts++
                        firstHalfNightShifts++
                    }
                    if (isHoliday) {
                        holidayHours += resolved.hours
                        holidayShifts++
                        if (isFirstHalf) {
                            firstHalfHolidayHours += resolved.hours
                            firstHalfHolidayShifts++
                        }
                    }
                }
                ShiftType.EXTRA -> {
                    extraHours += resolved.hours
                    extraShifts++
                    if (isFirstHalf) {
                        firstHalfExtraHours += resolved.hours
                        firstHalfExtraShifts++
                    }
                }
                ShiftType.CUSTOM -> {
                    if (resolved.hours > 0.0) {
                        regularHours += resolved.hours
                        regularShifts++
                        if (isFirstHalf) {
                            firstHalfRegularHours += resolved.hours
                            firstHalfRegularShifts++
                        }
                        if (isHoliday) {
                            holidayHours += resolved.hours
                            holidayShifts++
                            if (isFirstHalf) {
                                firstHalfHolidayHours += resolved.hours
                                firstHalfHolidayShifts++
                            }
                        }
                    }
                }
                else -> {
                    if (resolved.hours > 0.0) {
                        regularHours += resolved.hours
                        if (isFirstHalf) firstHalfRegularHours += resolved.hours
                    }
                }
            }
        }

        val totalHours = regularHours + extraHours
        val totalWorkShifts = regularShifts + extraShifts
        val hasRate = cfg.rate > 0.0 || cfg.bonusAmount > 0.0
        val taxFactor = if (cfg.deductNdfl) 0.87 else 1.0

        val basePay: Double
        val nightBonusPay: Double
        val extraPay: Double
        val holidayBonusPay: Double
        val firstHalfGross: Double

        when (cfg.payMode) {
            PayMode.HOURLY -> {
                basePay = regularHours * cfg.rate
                nightBonusPay = nightHours * cfg.rate * (cfg.nightBonusPercent / 100.0)
                extraPay = extraHours * cfg.rate * cfg.extraMultiplier
                holidayBonusPay = holidayHours * cfg.rate
                firstHalfGross = firstHalfRegularHours * cfg.rate +
                    firstHalfNightHours * cfg.rate * (cfg.nightBonusPercent / 100.0) +
                    firstHalfExtraHours * cfg.rate * cfg.extraMultiplier +
                    firstHalfHolidayHours * cfg.rate
            }
            PayMode.PER_SHIFT -> {
                basePay = regularShifts * cfg.rate
                nightBonusPay = nightShifts * cfg.rate * (cfg.nightBonusPercent / 100.0)
                extraPay = extraShifts * cfg.rate * cfg.extraMultiplier
                holidayBonusPay = holidayShifts * cfg.rate
                firstHalfGross = firstHalfRegularShifts * cfg.rate +
                    firstHalfNightShifts * cfg.rate * (cfg.nightBonusPercent / 100.0) +
                    firstHalfExtraShifts * cfg.rate * cfg.extraMultiplier +
                    firstHalfHolidayShifts * cfg.rate
            }
            PayMode.FIXED_SALARY -> {
                basePay = cfg.rate
                val impliedHourly = if (regularHours > 0.0) cfg.rate / regularHours else 0.0
                nightBonusPay = nightHours * impliedHourly * (cfg.nightBonusPercent / 100.0)
                extraPay = extraHours * impliedHourly * cfg.extraMultiplier
                holidayBonusPay = holidayHours * impliedHourly
                val firstRatio = if (regularHours > 0.0) firstHalfRegularHours / regularHours else 0.5
                firstHalfGross = cfg.rate * firstRatio +
                    firstHalfNightHours * impliedHourly * (cfg.nightBonusPercent / 100.0) +
                    firstHalfExtraHours * impliedHourly * cfg.extraMultiplier +
                    firstHalfHolidayHours * impliedHourly
            }
        }

        val bonusPay = cfg.bonusAmount.coerceAtLeast(0.0)
        val grossTotal = basePay + nightBonusPay + extraPay + holidayBonusPay + bonusPay
        val ndflAmount = if (cfg.deductNdfl) grossTotal * 0.13 else 0.0
        val netTotal = (grossTotal - ndflAmount).coerceAtLeast(0.0)

        val advanceNet = (firstHalfGross * taxFactor).coerceIn(0.0, netTotal)
        val finalNet = (netTotal - advanceNet).coerceAtLeast(0.0)

        return SalaryBreakdown(
            hasRate = hasRate,
            basePay = basePay,
            nightBonusPay = nightBonusPay,
            extraPay = extraPay,
            holidayBonusPay = holidayBonusPay,
            bonusPay = bonusPay,
            grossTotal = grossTotal,
            ndflAmount = ndflAmount,
            netTotal = netTotal,
            totalHours = totalHours,
            nightHours = nightHours,
            extraHours = extraHours,
            holidayHours = holidayHours,
            totalWorkShifts = totalWorkShifts,
            advanceHalf = HalfMonthPayout(firstHalfHours, firstHalfShifts, advanceNet),
            finalHalf = HalfMonthPayout(secondHalfHours, secondHalfShifts, finalNet),
        )
    }

    fun collectAllNotes(state: PersistedAppState, today: SimpleDate): List<NoteEntry> {
        return state.overrides.entries
            .mapNotNull { (key, override) ->
                val note = override.note.trim()
                if (note.isEmpty()) return@mapNotNull null
                val date = SimpleDate.fromKey(key) ?: return@mapNotNull null
                val resolved = resolveDay(date, state, date.month, today)
                NoteEntry(
                    date = date,
                    type = resolved.type,
                    hours = resolved.hours,
                    note = note,
                    isRead = override.noteRead,
                    isPast = date < today,
                    isToday = date == today,
                    customLabel = resolved.customLabel,
                    customColorKey = resolved.customColorKey,
                )
            }
            .sortedBy { it.date }
    }

    fun computeYearSummaries(
        year: Int,
        state: PersistedAppState,
        today: SimpleDate,
    ): List<YearMonthSummary> {
        return (1..12).map { month ->
            val stats = computeMonthStats(year, month, state, today)
            val salary = computeSalary(year, month, state, today)
            YearMonthSummary(
                month = month,
                shortLabel = SHORT_MONTHS[month - 1],
                totalHours = stats.totalHours,
                normHours = stats.normHours,
                isCustomNorm = stats.isCustomNorm,
                netSalary = salary.netTotal,
                workShifts = stats.workShifts,
            )
        }
    }

    fun formatHours(value: Double): String {
        val rounded = (value * 100.0).roundToLong() / 100.0
        return if (abs(rounded - rounded.toLong().toDouble()) < 0.001) {
            rounded.toLong().toString()
        } else {
            "%.2f".format(java.util.Locale.US, rounded)
                .trimEnd('0')
                .trimEnd('.')
        }
    }

    fun formatCurrency(value: Double): String {
        val rounded = value.roundToLong()
        val str = abs(rounded).toString()
        val sb = StringBuilder()
        val len = str.length
        for (i in str.indices) {
            sb.append(str[i])
            val remaining = len - 1 - i
            if (remaining > 0 && remaining % 3 == 0) {
                sb.append('\u00A0')
            }
        }
        val sign = if (rounded < 0) "−" else ""
        return "$sign$sb ₽"
    }
}
