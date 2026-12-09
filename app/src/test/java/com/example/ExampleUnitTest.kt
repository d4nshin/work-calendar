package com.example

import com.example.data.CalendarImageConfig
import com.example.data.CalendarImagePreset
import com.example.data.DayDisplayMode
import com.example.data.ScheduleExporter
import com.example.data.WeeklySummaryColumn
import com.example.model.AccentPalette
import com.example.model.DayOverride
import com.example.model.DefaultHours
import com.example.model.PayMode
import com.example.model.PersistedAppState
import com.example.model.RussianHolidays
import com.example.model.SalaryConfig
import com.example.model.ScheduleConfig
import com.example.model.ScheduleEngine
import com.example.model.ScheduleMode
import com.example.model.SecondScheduleConfig
import com.example.model.ShiftType
import com.example.model.SimpleDate
import com.example.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun simpleDate_roundTripAndDayOfWeek() {
        val d = SimpleDate(2026, 12, 6) // Sunday
        assertEquals(7, d.dayOfWeek)
        assertEquals(d, SimpleDate.fromEpochDay(d.toEpochDay()))
        assertEquals(SimpleDate(2026, 12, 7), d.plusDays(1))
        assertEquals(1, d.plusDays(1).dayOfWeek) // Monday
        assertEquals("2026-12-06", d.toKey())
        assertEquals(d, SimpleDate.fromKey("2026-12-06"))
    }

    @Test
    fun cyclicSchedule_handlesPositiveAndNegativeOffsets() {
        val anchor = SimpleDate(2026, 12, 1)
        val config = ScheduleConfig(
            mode = ScheduleMode.CYCLIC,
            startDate = anchor,
            cycle = listOf(ShiftType.DAY, ShiftType.NIGHT, ShiftType.SLEEP, ShiftType.OFF),
        )
        assertEquals(ShiftType.DAY, ScheduleEngine.resolveBaseShift(anchor, config))
        assertEquals(ShiftType.NIGHT, ScheduleEngine.resolveBaseShift(anchor.plusDays(1), config))
        assertEquals(ShiftType.SLEEP, ScheduleEngine.resolveBaseShift(anchor.plusDays(2), config))
        assertEquals(ShiftType.OFF, ScheduleEngine.resolveBaseShift(anchor.plusDays(3), config))
        assertEquals(ShiftType.OFF, ScheduleEngine.resolveBaseShift(anchor.minusDays(1), config))
        assertEquals(ShiftType.DAY, ScheduleEngine.resolveBaseShift(anchor.minusDays(4), config))
    }

    @Test
    fun holidays_normAndDoubleHolidayPayComputeCorrectly() {
        assertTrue(RussianHolidays.isHoliday(SimpleDate(2026, 5, 9)))
        assertNotNull(RussianHolidays.holidayName(SimpleDate(2026, 1, 1)))
        assertTrue(RussianHolidays.monthlyNormHours(2026, 12) > 160.0)

        val mayStart = SimpleDate(2026, 5, 1) // May 1 is public holiday
        val state = PersistedAppState(
            schedule = ScheduleConfig(
                mode = ScheduleMode.CYCLIC,
                startDate = mayStart,
                cycle = listOf(ShiftType.DAY, ShiftType.OFF),
            ),
            defaultHours = DefaultHours(day = 12.0),
            salary = SalaryConfig(
                payMode = PayMode.HOURLY,
                rate = 500.0,
                doubleHolidayPay = true,
                deductNdfl = false,
            ),
            showHolidays = true,
        )

        val salary = ScheduleEngine.computeSalary(2026, 5, state, mayStart)
        assertTrue(salary.holidayBonusPay > 0.0)
        assertEquals(salary.netTotal, salary.advanceHalf.netAmount + salary.finalHalf.netAmount, 0.01)
    }

    @Test
    fun overrides_icsAndYearlySummariesWork() {
        val start = SimpleDate(2026, 12, 1)
        val state = PersistedAppState(
            schedule = ScheduleConfig(mode = ScheduleMode.WEEKLY, startDate = start),
            defaultHours = DefaultHours(day = 8.0, night = 8.0, full = 24.0, extra = 6.0),
            overrides = mapOf(
                "2026-12-05" to DayOverride(type = ShiftType.EXTRA, hours = 10.0, note = "Подработка"),
            ),
            salary = SalaryConfig(payMode = PayMode.HOURLY, rate = 500.0, extraMultiplier = 1.5, deductNdfl = true),
            secondSchedule = SecondScheduleConfig(enabled = true, schedule = ScheduleConfig(mode = ScheduleMode.WEEKLY)),
        )

        val editedDay = ScheduleEngine.resolveDay(SimpleDate(2026, 12, 5), state, 12, start)
        assertEquals(ShiftType.EXTRA, editedDay.type)
        assertEquals(10.0, editedDay.hours, 0.001)
        assertTrue(editedDay.isCustomHours)

        val notes = ScheduleEngine.collectAllNotes(state, start)
        assertEquals(1, notes.size)
        assertEquals("Подработка", notes.first().note)

        val yearSummaries = ScheduleEngine.computeYearSummaries(2026, state, start)
        assertEquals(12, yearSummaries.size)

        val ics = ScheduleExporter.buildMonthIcs(2026, 12, state, start)
        assertTrue(ics.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("BEGIN:VEVENT"))
        assertTrue(ics.contains("Подработка"))
    }

    @Test
    fun customMonthlyAndWeeklyTargets_computeDeltasAndFallBackToRfNorm() {
        val anchor = SimpleDate(2026, 12, 1)
        val decKey = ScheduleEngine.monthKey(2026, 12)
        val state = PersistedAppState(
            schedule = ScheduleConfig(mode = ScheduleMode.WEEKLY, startDate = anchor),
            defaultHours = DefaultHours(day = 8.0, night = 8.0, full = 24.0, extra = 6.0),
            customMonthlyTargets = mapOf(decKey to 150.0),
            weeklyTargetHours = 36.0,
        )

        val decStats = ScheduleEngine.computeMonthStats(2026, 12, state, anchor)
        assertTrue(decStats.isCustomNorm)
        assertEquals(150.0, decStats.normHours, 0.001)
        assertEquals(decStats.totalHours - 150.0, decStats.overtimeDelta, 0.001)
        assertEquals(36.0, decStats.weeklyTargetHours, 0.001)
        assertEquals(decStats.currentWeekHours - 36.0, decStats.currentWeekDelta, 0.001)

        val weeks = ScheduleEngine.buildMonthWeeks(2026, 12, state, anchor)
        assertTrue(weeks.isNotEmpty())
        assertEquals(36.0, weeks.first().targetHours, 0.001)
        assertEquals(weeks.first().totalHours - 36.0, weeks.first().deltaHours, 0.001)

        val novStats = ScheduleEngine.computeMonthStats(2026, 11, state, anchor)
        assertTrue(!novStats.isCustomNorm)
        assertEquals(novStats.rfNormHours, novStats.normHours, 0.001)

        val yearSummaries = ScheduleEngine.computeYearSummaries(2026, state, anchor)
        assertTrue(yearSummaries[11].isCustomNorm)
        assertEquals(150.0, yearSummaries[11].normHours, 0.001)
        assertTrue(!yearSummaries[10].isCustomNorm)
    }

    @Test
    fun amoledAccentAndImagePresets_workCorrectly() {
        assertEquals(ThemeMode.AMOLED, ThemeMode.fromKey("amoled"))
        assertEquals(AccentPalette.GRAPHITE, AccentPalette.fromKey(null))
        assertEquals(AccentPalette.EMERALD, AccentPalette.fromKey("emerald"))
        assertEquals(AccentPalette.AMETHYST, AccentPalette.fromKey("amethyst"))
        assertEquals(AccentPalette.AMETHYST, AccentPalette.fromKey("teal"))
        assertEquals(6, AccentPalette.entries.size)
        assertEquals(8, com.example.model.CustomDayColor.entries.size)

        val base = CalendarImageConfig(showPeriodHours = false)
        val offOnly = base.applyPreset(CalendarImagePreset.OFF_ONLY)
        assertEquals(DayDisplayMode.OFF_ONLY, offOnly.dayMode)
        assertEquals(false, offOnly.showPeriodHours)
        assertEquals(false, offOnly.showCellHours)

        val weekly = offOnly.copy(showPeriodHours = true).applyPreset(CalendarImagePreset.WEEKLY)
        assertEquals(DayDisplayMode.ALL_SHIFTS, weekly.dayMode)
        assertEquals(WeeklySummaryColumn.BOTH, weekly.weeklyColumn)
        assertEquals(true, weekly.showPeriodHours)
    }

    @Test
    fun customDayType_resolvesLabelsHoursAndWorkingStatus() {
        val anchor = SimpleDate(2026, 12, 1)
        val state = PersistedAppState(
            schedule = ScheduleConfig(mode = ScheduleMode.WEEKLY, startDate = anchor),
            defaultHours = DefaultHours(day = 8.0),
            overrides = mapOf(
                "2026-12-02" to DayOverride(
                    type = ShiftType.CUSTOM,
                    hours = 6.0,
                    customLabel = "Обучение",
                    customColorKey = "amethyst",
                ),
                "2026-12-03" to DayOverride(
                    type = ShiftType.CUSTOM,
                    hours = 0.0,
                    customLabel = "Врач",
                    customColorKey = "ruby",
                ),
            ),
        )

        val training = ScheduleEngine.resolveDay(SimpleDate(2026, 12, 2), state, 12, anchor)
        assertEquals(ShiftType.CUSTOM, training.type)
        assertEquals("Обучение", training.displayLabel)
        assertEquals("Обуче…", training.displayShortLabel)
        assertEquals(6.0, training.hours, 0.001)
        assertTrue(training.isEffectiveWorking)

        val doctor = ScheduleEngine.resolveDay(SimpleDate(2026, 12, 3), state, 12, anchor)
        assertEquals(ShiftType.CUSTOM, doctor.type)
        assertEquals("Врач", doctor.displayLabel)
        assertEquals("Врач", doctor.displayShortLabel)
        assertEquals(0.0, doctor.hours, 0.001)
        assertTrue(!doctor.isEffectiveWorking)
    }
}
