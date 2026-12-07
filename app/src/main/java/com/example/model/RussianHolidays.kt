package com.example.model

/**
 * Russian Federation official public holidays & production calendar working-hour norm helper.
 */
object RussianHolidays {

    private data class FixedHoliday(val month: Int, val day: Int, val name: String)

    private val fixedHolidays = listOf(
        FixedHoliday(1, 1, "Новогодние каникулы"),
        FixedHoliday(1, 2, "Новогодние каникулы"),
        FixedHoliday(1, 3, "Новогодние каникулы"),
        FixedHoliday(1, 4, "Новогодние каникулы"),
        FixedHoliday(1, 5, "Новогодние каникулы"),
        FixedHoliday(1, 6, "Новогодние каникулы"),
        FixedHoliday(1, 7, "Рождество Христово"),
        FixedHoliday(1, 8, "Новогодние каникулы"),
        FixedHoliday(2, 23, "День защитника Отечества"),
        FixedHoliday(3, 8, "Международный женский день"),
        FixedHoliday(5, 1, "Праздник Весны и Труда"),
        FixedHoliday(5, 9, "День Победы"),
        FixedHoliday(6, 12, "День России"),
        FixedHoliday(11, 4, "День народного единства"),
    )

    private val holidayMap: Map<Pair<Int, Int>, String> =
        fixedHolidays.associate { (it.month to it.day) to it.name }

    fun holidayName(date: SimpleDate): String? = holidayMap[date.month to date.day]

    fun isHoliday(date: SimpleDate): Boolean = holidayMap.containsKey(date.month to date.day)

    /**
     * Computes standard 40-hour-week monthly norm hours (RF production calendar approximation):
     * 8h per Mon–Fri non-holiday day, minus 1h for working days immediately preceding a holiday.
     */
    fun monthlyNormHours(year: Int, month: Int): Double {
        val daysCount = SimpleDate.daysInMonth(year, month)
        var norm = 0.0
        for (d in 1..daysCount) {
            val date = SimpleDate(year, month, d)
            val isWeekday = date.dayOfWeek in 1..5
            if (isWeekday && !isHoliday(date)) {
                val tomorrow = date.plusDays(1)
                val isPreHoliday = isHoliday(tomorrow)
                norm += if (isPreHoliday) 7.0 else 8.0
            }
        }
        return norm
    }
}
