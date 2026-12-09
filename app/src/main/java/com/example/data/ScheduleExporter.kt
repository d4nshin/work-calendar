package com.example.data

import com.example.model.PersistedAppState
import com.example.model.ScheduleEngine
import com.example.model.ShiftType
import com.example.model.SimpleDate

object ScheduleExporter {

    fun buildMonthShareText(
        year: Int,
        month: Int,
        state: PersistedAppState,
        today: SimpleDate,
    ): String {
        val monthTitle = SimpleDate(year, month, 1).monthTitleRu()
        val stats = ScheduleEngine.computeMonthStats(year, month, state, today)
        val daysCount = SimpleDate.daysInMonth(year, month)

        return buildString {
            appendLine("График работы — $monthTitle")
            appendLine(
                "Итого: ${ScheduleEngine.formatHours(stats.totalHours)} ч " +
                    "(норма ${ScheduleEngine.formatHours(stats.normHours)} ч) • " +
                    "${stats.workShifts} смен • ${stats.offDays} вых."
            )
            if (state.secondSchedule.enabled && stats.sharedOffDays > 0) {
                appendLine("Общих выходных (${state.secondSchedule.name}): ${stats.sharedOffDays}")
            }
            appendLine()

            for (d in 1..daysCount) {
                val date = SimpleDate(year, month, d)
                val day = ScheduleEngine.resolveDay(date, state, month, today)
                val wd = SimpleDate.WEEKDAYS_SHORT[date.dayOfWeek - 1]
                val hrStr = if (day.hours > 0.0) " (${ScheduleEngine.formatHours(day.hours)}ч)" else ""
                val timeStr = if (day.isEffectiveWorking && day.timeRange != null) " ${day.timeRange}" else ""
                val noteStr = if (day.note.isNotEmpty()) " — ${day.note}" else ""
                val sharedStr = if (day.isSharedOff) " [общий вых.]" else ""
                appendLine("%02d.%02d (%s): %s%s%s%s%s".format(d, month, wd, day.displayLabel, hrStr, timeStr, sharedStr, noteStr))
            }
        }.trimEnd()
    }

    fun buildMonthIcs(
        year: Int,
        month: Int,
        state: PersistedAppState,
        today: SimpleDate,
    ): String {
        val daysCount = SimpleDate.daysInMonth(year, month)
        val sb = StringBuilder()
        sb.append("BEGIN:VCALENDAR\r\n")
        sb.append("VERSION:2.0\r\n")
        sb.append("PRODID:-//WorkSchedule//GrafikRaboty//RU\r\n")
        sb.append("CALSCALE:GREGORIAN\r\n")

        for (d in 1..daysCount) {
            val date = SimpleDate(year, month, d)
            val day = ScheduleEngine.resolveDay(date, state, month, today)
            val includeEvent = day.isEffectiveWorking ||
                day.type == ShiftType.VACATION ||
                day.type == ShiftType.SICK ||
                day.type == ShiftType.HOLIDAY ||
                day.type == ShiftType.CUSTOM ||
                day.note.isNotEmpty()
            if (!includeEvent) continue

            val uid = "shift-${date.toKey()}@grafikraboty.app"
            val summary = buildString {
                append(day.displayLabel)
                if (day.hours > 0.0) {
                    append(" (${ScheduleEngine.formatHours(day.hours)} ч)")
                }
            }

            sb.append("BEGIN:VEVENT\r\n")
            sb.append("UID:$uid\r\n")
            sb.append("SUMMARY:${escapeIcs(summary)}\r\n")

            val parsedRange = if (day.isEffectiveWorking) parseTimeRange(day.timeRange) else null
            if (parsedRange != null) {
                val (startH, startM, endH, endM) = parsedRange
                val endDate = if (endH < startH || (endH == startH && endM <= startM)) {
                    date.plusDays(1)
                } else {
                    date
                }
                sb.append("DTSTART:%04d%02d%02dT%02d%02d00\r\n".format(date.year, date.month, date.day, startH, startM))
                sb.append("DTEND:%04d%02d%02dT%02d%02d00\r\n".format(endDate.year, endDate.month, endDate.day, endH, endM))
            } else {
                val nextDay = date.plusDays(1)
                sb.append("DTSTART;VALUE=DATE:%04d%02d%02d\r\n".format(date.year, date.month, date.day))
                sb.append("DTEND;VALUE=DATE:%04d%02d%02d\r\n".format(nextDay.year, nextDay.month, nextDay.day))
            }

            val descriptionParts = mutableListOf<String>()
            if (day.note.isNotEmpty()) descriptionParts.add(day.note)
            if (day.holidayName != null) descriptionParts.add("Праздник: ${day.holidayName}")
            if (descriptionParts.isNotEmpty()) {
                sb.append("DESCRIPTION:${escapeIcs(descriptionParts.joinToString(" | "))}\r\n")
            }
            sb.append("END:VEVENT\r\n")
        }

        sb.append("END:VCALENDAR\r\n")
        return sb.toString()
    }

    private data class TimeWindow(val sh: Int, val sm: Int, val eh: Int, val em: Int)

    private fun parseTimeRange(range: String?): TimeWindow? {
        if (range.isNullOrBlank()) return null
        val match = Regex("(\\d{1,2}):(\\d{2})\\s*[–\\-]\\s*(\\d{1,2}):(\\d{2})").find(range)
            ?: return null
        val sh = match.groupValues[1].toIntOrNull()?.takeIf { it in 0..23 } ?: return null
        val sm = match.groupValues[2].toIntOrNull()?.takeIf { it in 0..59 } ?: return null
        val eh = match.groupValues[3].toIntOrNull()?.takeIf { it in 0..23 } ?: return null
        val em = match.groupValues[4].toIntOrNull()?.takeIf { it in 0..59 } ?: return null
        return TimeWindow(sh, sm, eh, em)
    }

    private fun escapeIcs(text: String): String = text
        .replace("\\", "\\\\")
        .replace(",", "\\,")
        .replace(";", "\\;")
        .replace("\n", "\\n")
}
