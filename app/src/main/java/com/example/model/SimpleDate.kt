package com.example.model

import java.util.Calendar
import java.util.TimeZone

/**
 * Timezone-safe civil calendar date (API 24+ compatible without desugaring).
 * Uses Howard Hinnant's Gregorian civil-day algorithms for exact O(1) arithmetic.
 */
data class SimpleDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int,   // 1..31
) : Comparable<SimpleDate> {

    /** Days since 1970-01-01 (UTC epoch day). */
    fun toEpochDay(): Long {
        val y = year.toLong() - if (month <= 2) 1L else 0L
        val era = (if (y >= 0) y else y - 399L) / 400L
        val yoe = y - era * 400L
        val mAdj = month.toLong() + if (month > 2) -3L else 9L
        val doy = (153L * mAdj + 2L) / 5L + day.toLong() - 1L
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
        return era * 146097L + doe - 719468L
    }

    /** 1 = Monday .. 7 = Sunday. */
    val dayOfWeek: Int
        get() {
            // 1970-01-01 was Thursday (4).
            val mod = ((toEpochDay() + 3L) % 7L + 7L) % 7L
            return (mod + 1L).toInt()
        }

    fun plusDays(days: Long): SimpleDate = fromEpochDay(toEpochDay() + days)

    fun minusDays(days: Long): SimpleDate = fromEpochDay(toEpochDay() - days)

    fun daysUntil(other: SimpleDate): Long = other.toEpochDay() - toEpochDay()

    fun plusMonths(delta: Int): SimpleDate {
        val totalMonths = year * 12 + (month - 1) + delta
        val newYear = Math.floorDiv(totalMonths, 12)
        val newMonth = Math.floorMod(totalMonths, 12) + 1
        val clampedDay = day.coerceAtMost(daysInMonth(newYear, newMonth))
        return SimpleDate(newYear, newMonth, clampedDay)
    }

    fun toKey(): String =
        "%04d-%02d-%02d".format(year, month, day)

    fun toDisplayDate(): String =
        "%02d.%02d.%04d".format(day, month, year)

    fun toUtcMillis(): Long = toEpochDay() * MILLIS_PER_DAY

    fun monthTitleRu(): String = "${MONTHS_NOMINATIVE[month - 1]} $year"

    fun fullDateRu(): String {
        val weekday = WEEKDAYS_FULL[dayOfWeek - 1]
        val monthGen = MONTHS_GENITIVE[month - 1]
        return "$weekday, $day $monthGen $year"
    }

    fun shortDateRu(): String = "$day ${MONTHS_SHORT[month - 1]}"

    fun rangeRu(end: SimpleDate): String {
        return if (month == end.month && year == end.year) {
            "$day–${end.day} ${MONTHS_SHORT[month - 1]}"
        } else {
            "$day ${MONTHS_SHORT[month - 1]} – ${end.day} ${MONTHS_SHORT[end.month - 1]}"
        }
    }

    override fun compareTo(other: SimpleDate): Int =
        toEpochDay().compareTo(other.toEpochDay())

    companion object {
        private const val MILLIS_PER_DAY = 86_400_000L

        val WEEKDAYS_SHORT = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

        private val WEEKDAYS_FULL = listOf(
            "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"
        )

        private val MONTHS_NOMINATIVE = listOf(
            "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
            "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
        )

        private val MONTHS_GENITIVE = listOf(
            "января", "февраля", "марта", "апреля", "мая", "июня",
            "июля", "августа", "сентября", "октября", "ноября", "декабря"
        )

        private val MONTHS_SHORT = listOf(
            "янв", "фев", "мар", "апр", "май", "июн",
            "июл", "авг", "сен", "окт", "ноя", "дек"
        )

        fun today(): SimpleDate {
            val cal = Calendar.getInstance()
            return SimpleDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH),
            )
        }

        fun fromEpochDay(epochDay: Long): SimpleDate {
            val z = epochDay + 719468L
            val era = (if (z >= 0) z else z - 146096L) / 146097L
            val doe = z - era * 146097L
            val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
            val y = yoe + era * 400L
            val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
            val mp = (5L * doy + 2L) / 153L
            val d = doy - (153L * mp + 2L) / 5L + 1L
            val m = mp + if (mp < 10L) 3L else -9L
            val finalYear = y + if (m <= 2L) 1L else 0L
            return SimpleDate(finalYear.toInt(), m.toInt(), d.toInt())
        }

        fun fromUtcMillis(millis: Long): SimpleDate {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            cal.timeInMillis = millis
            return SimpleDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH),
            )
        }

        fun fromKey(key: String): SimpleDate? {
            val parts = key.split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            if (m !in 1..12) return null
            if (d !in 1..daysInMonth(y, m)) return null
            return SimpleDate(y, m, d)
        }

        fun isLeapYear(year: Int): Boolean =
            (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeapYear(year)) 29 else 28
            else -> 30
        }
    }
}
