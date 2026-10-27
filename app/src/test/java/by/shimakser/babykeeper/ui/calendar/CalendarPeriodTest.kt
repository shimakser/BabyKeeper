package by.shimakser.babykeeper.ui.calendar

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class CalendarPeriodTest {
    @Test
    fun weekStartsOnMondayWhenThatIsTheFirstDay() {
        val week = weekContaining(CivilDay(2026, 10, 27), Calendar.MONDAY)

        assertEquals(CivilDay(2026, 10, 26), week.first())
        assertEquals(CivilDay(2026, 11, 1), week.last())
        assertEquals(7, week.size)
    }

    @Test
    fun weekStartsOnSundayWhenThatIsTheFirstDay() {
        val week = weekContaining(CivilDay(2026, 10, 27), Calendar.SUNDAY)

        assertEquals(CivilDay(2026, 10, 25), week.first())
        assertEquals(CivilDay(2026, 10, 31), week.last())
    }

    @Test
    fun weekCrossesTheNewYear() {
        val week = weekContaining(CivilDay(2026, 12, 31), Calendar.MONDAY)

        assertEquals(CivilDay(2026, 12, 28), week.first())
        assertEquals(CivilDay(2027, 1, 3), week.last())
    }

    @Test
    fun shiftMonthsClampsTheDayWhenTheNextMonthIsShorter() {
        assertEquals(CivilDay(2026, 2, 28), shiftMonths(CivilDay(2026, 1, 31), 1))
        assertEquals(CivilDay(2026, 2, 28), shiftMonths(CivilDay(2026, 3, 31), -1))
        assertEquals(CivilDay(2026, 11, 27), shiftMonths(CivilDay(2026, 10, 27), 1))
    }

    @Test
    fun shiftPeriodStepsByDayWeekOrMonth() {
        val day = CivilDay(2026, 10, 27)
        assertEquals(CivilDay(2026, 10, 28), shiftPeriod(day, CalendarMode.DAY, 1))
        assertEquals(CivilDay(2026, 11, 3), shiftPeriod(day, CalendarMode.WEEK, 1))
        assertEquals(CivilDay(2026, 9, 27), shiftPeriod(day, CalendarMode.MONTH, -1))
    }

    @Test
    fun shiftDaysCrossesMonthLengths() {
        assertEquals(CivilDay(2026, 2, 1), shiftDays(CivilDay(2026, 1, 31), 1))
        assertEquals(CivilDay(2026, 2, 28), shiftDays(CivilDay(2026, 3, 1), -1))
    }

    @Test
    fun octoberMondayGridKeepsOnlyWeeksThatContainTheMonth() {
        val cells = monthCells(CivilDay(2026, 10, 27), Calendar.MONDAY)

        assertEquals(35, cells.size)
        assertEquals(CivilDay(2026, 9, 28), cells.first())
        assertEquals(CivilDay(2026, 11, 1), cells.last())
        assertEquals(true, cells.contains(CivilDay(2026, 10, 1)))
        assertEquals(true, cells.contains(CivilDay(2026, 10, 31)))
    }

    @Test
    fun octoberSundayGridEndsOnTheLastDayOfTheMonth() {
        val cells = monthCells(CivilDay(2026, 10, 27), Calendar.SUNDAY)

        assertEquals(35, cells.size)
        assertEquals(CivilDay(2026, 9, 27), cells.first())
        assertEquals(CivilDay(2026, 10, 31), cells.last())
    }
}
