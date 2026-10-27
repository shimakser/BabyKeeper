package by.shimakser.babykeeper.ui.calendar

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal enum class CalendarMode {
    DAY,
    WEEK,
    MONTH,
}

internal data class CivilDay(
    val year: Int,
    val month: Int,
    val dayOfMonth: Int,
)

internal data class ClockReading(
    val today: CivilDay,
    val minutesOfDay: Int,
    val firstDayOfWeek: Int,
)

internal fun clockReading(timeMillis: Long, locale: Locale): ClockReading {
    val calendar = Calendar.getInstance(locale).apply { timeInMillis = timeMillis }
    return ClockReading(
        today = CivilDay(
            year = calendar.get(Calendar.YEAR),
            month = calendar.get(Calendar.MONTH) + 1,
            dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH),
        ),
        minutesOfDay = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE),
        firstDayOfWeek = calendar.firstDayOfWeek,
    )
}

internal fun epochAt(day: CivilDay, minuteOfDay: Int): Long {
    val minute = minuteOfDay.coerceIn(0, 23 * 60 + 59)
    return Calendar.getInstance().apply {
        set(Calendar.YEAR, day.year)
        set(Calendar.MONTH, day.month - 1)
        set(Calendar.DAY_OF_MONTH, day.dayOfMonth)
        set(Calendar.HOUR_OF_DAY, minute / 60)
        set(Calendar.MINUTE, minute % 60)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

internal fun civilDayOf(epochMillis: Long): CivilDay {
    val calendar = Calendar.getInstance().apply { timeInMillis = epochMillis }
    return CivilDay(
        year = calendar.get(Calendar.YEAR),
        month = calendar.get(Calendar.MONTH) + 1,
        dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH),
    )
}

internal fun minuteOfDay(epochMillis: Long): Int {
    val calendar = Calendar.getInstance().apply { timeInMillis = epochMillis }
    return calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
}

internal fun shiftEpochDays(epochMillis: Long, days: Int): Long =
    epochAt(shiftDays(civilDayOf(epochMillis), days), minuteOfDay(epochMillis))

internal fun withClock(epochMillis: Long, hour: Int, minute: Int): Long =
    epochAt(civilDayOf(epochMillis), hour.coerceIn(0, 23) * 60 + minute.coerceIn(0, 59))

internal fun formatClock(epochMillis: Long): String {
    val minute = minuteOfDay(epochMillis)
    return "%02d:%02d".format(minute / 60, minute % 60)
}

internal fun formatShortDay(epochMillis: Long, locale: Locale): String =
    SimpleDateFormat("d MMM", locale).format(Date(epochMillis)).removeSuffix(".").trim()

internal fun shiftMonths(day: CivilDay, months: Int): CivilDay {
    val calendar = calendarAt(CivilDay(day.year, day.month, 1))
    calendar.add(Calendar.MONTH, months)
    val maxDay = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    calendar.set(Calendar.DAY_OF_MONTH, day.dayOfMonth.coerceAtMost(maxDay))
    return civilDay(calendar)
}

internal fun shiftPeriod(day: CivilDay, mode: CalendarMode, steps: Int): CivilDay = when (mode) {
    CalendarMode.DAY -> shiftDays(day, steps)
    CalendarMode.WEEK -> shiftDays(day, steps * 7)
    CalendarMode.MONTH -> shiftMonths(day, steps)
}

internal fun shiftDays(day: CivilDay, days: Int): CivilDay {
    val calendar = calendarAt(day)
    calendar.add(Calendar.DAY_OF_MONTH, days)
    return civilDay(calendar)
}

internal fun weekContaining(day: CivilDay, firstDayOfWeek: Int): List<CivilDay> {
    val calendar = calendarAt(day)
    val current = calendar.get(Calendar.DAY_OF_WEEK)
    var back = current - firstDayOfWeek
    if (back < 0) back += 7
    val start = shiftDays(day, -back)
    return List(7) { shiftDays(start, it) }
}

internal fun monthCells(day: CivilDay, firstDayOfWeek: Int): List<CivilDay> {
    val firstOfMonth = CivilDay(day.year, day.month, 1)
    val start = weekContaining(firstOfMonth, firstDayOfWeek).first()
    val cells = List(42) { shiftDays(start, it) }
    val lastWeekInMonth = cells.takeLast(7).any { it.year == day.year && it.month == day.month }
    return if (lastWeekInMonth) cells else cells.dropLast(7)
}

internal fun periodTitle(mode: CalendarMode, today: CivilDay, firstDayOfWeek: Int, locale: Locale): String =
    when (mode) {
        CalendarMode.DAY -> dayTitle(today, locale)
        CalendarMode.WEEK -> weekTitle(weekContaining(today, firstDayOfWeek), locale)
        CalendarMode.MONTH -> monthTitle(today, locale)
    }

internal fun shortWeekday(day: CivilDay, locale: Locale): String =
    calendarAt(day)
        .getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, locale)
        .orEmpty()
        .removeSuffix(".")

internal fun weekdayLabels(firstDayOfWeek: Int, locale: Locale): List<String> {
    val calendar = Calendar.getInstance(locale)
    calendar.set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
    return List(7) {
        val label = calendar
            .getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, locale)
            .orEmpty()
            .removeSuffix(".")
        calendar.add(Calendar.DAY_OF_MONTH, 1)
        label
    }
}

private fun dayTitle(day: CivilDay, locale: Locale): String =
    capitalize(format(day, "EEEE, d MMMM", locale), locale)

private fun weekTitle(days: List<CivilDay>, locale: Locale): String {
    val start = format(days.first(), "d MMM", locale)
    val end = format(days.last(), "d MMM", locale)
    return "$start – $end"
}

private fun monthTitle(day: CivilDay, locale: Locale): String =
    capitalize(format(day, "LLLL yyyy", locale), locale)

private fun format(day: CivilDay, pattern: String, locale: Locale): String =
    SimpleDateFormat(pattern, locale).format(calendarAt(day).time).removeSuffix(".").trim()

private fun capitalize(text: String, locale: Locale): String =
    text.replaceFirstChar { letter ->
        if (letter.isLowerCase()) letter.titlecase(locale) else letter.toString()
    }

private fun calendarAt(day: CivilDay): Calendar =
    Calendar.getInstance().apply {
        set(Calendar.YEAR, day.year)
        set(Calendar.MONTH, day.month - 1)
        set(Calendar.DAY_OF_MONTH, day.dayOfMonth)
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

private fun civilDay(calendar: Calendar): CivilDay = CivilDay(
    year = calendar.get(Calendar.YEAR),
    month = calendar.get(Calendar.MONTH) + 1,
    dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH),
)
