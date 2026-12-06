package by.shimakser.babykeeper.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.time.Duration.Companion.hours
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderPlanTest {
    @Test
    fun shouldArmTheSoonerSleepStartAheadOfFeeding() {
        // Given:
        val now = utc(hour = 21, minute = 0)
        val state = BabyKeeperState(
            timerEnabled = true,
            feedingMode = FeedingMode.INTERVAL,
            feedingDueAt = utc(hour = 23, minute = 0),
            sleepEnabled = true,
            sleepPeriods = listOf(SleepPeriod(bedMinute = 22 * 60, wakeMinute = 7 * 60)),
        )

        // When:
        val armed = armedReminder(state, now, UTC)

        // Then:
        assertEquals(ReminderKind.SLEEP_START, armed?.kind)
        assertEquals(utc(hour = 22, minute = 0), armed?.atEpochMillis)
    }

    @Test
    fun shouldPreferFeedingWhenASleepBoundaryIsAtTheSameInstant() {
        // Given:
        val at = utc(hour = 10, minute = 0)
        val state = BabyKeeperState(
            timerEnabled = true,
            feedingMode = FeedingMode.INTERVAL,
            feedingDueAt = at,
            sleepEnabled = true,
            sleepPeriods = listOf(SleepPeriod(bedMinute = 10 * 60, wakeMinute = 11 * 60)),
        )

        // When:
        val armed = nearestReminder(state, utc(hour = 9, minute = 0), UTC)

        // Then:
        assertEquals(ReminderKind.FEEDING, armed?.kind)
        assertEquals(at, armed?.atEpochMillis)
    }

    @Test
    fun shouldPreferSleepStartWhenBedtimeAndWakeAreTheSameMinute() {
        // Given:
        val state = BabyKeeperState(
            timerEnabled = false,
            sleepEnabled = true,
            sleepPeriods = listOf(SleepPeriod(bedMinute = 10 * 60, wakeMinute = 10 * 60)),
        )

        // When:
        val armed = nearestReminder(state, utc(hour = 9, minute = 0), UTC)

        // Then:
        assertEquals(ReminderKind.SLEEP_START, armed?.kind)
        assertEquals(utc(hour = 10, minute = 0), armed?.atEpochMillis)
    }

    @Test
    fun shouldHoldAnOverdueMealInsteadOfJumpingToTheNextOne() {
        // Given:
        val due = utc(hour = 8, minute = 0)
        val state = BabyKeeperState(
            timerEnabled = true,
            feedingMode = FeedingMode.SCHEDULE,
            mealMinutes = listOf(8 * 60, 12 * 60),
            triggerAtEpochMillis = due,
            dueKind = ReminderKind.FEEDING,
        )

        // When:
        val armed = armedReminder(state, utc(hour = 10, minute = 0), UTC)

        // Then:
        assertEquals(ArmedReminder(ReminderKind.FEEDING, due), armed)
    }

    @Test
    fun shouldMoveAScheduleToTheNextMealAfterItIsAnswered() {
        // Given:
        val due = utc(hour = 8, minute = 0)
        val state = BabyKeeperState(
            timerEnabled = true,
            feedingMode = FeedingMode.SCHEDULE,
            mealMinutes = listOf(8 * 60, 12 * 60),
            triggerAtEpochMillis = due,
            dueKind = ReminderKind.FEEDING,
        )

        // When:
        val answered = stateAfterAnswer(state, utc(hour = 10, minute = 0), UTC)

        // Then:
        assertEquals(ReminderKind.FEEDING, answered.dueKind)
        assertEquals(utc(hour = 12, minute = 0), answered.triggerAtEpochMillis)
    }

    @Test
    fun shouldRepeatTheOnlyMealOnTheNextDay() {
        // Given:
        val due = utc(hour = 8, minute = 0)
        val state = BabyKeeperState(
            timerEnabled = true,
            feedingMode = FeedingMode.SCHEDULE,
            mealMinutes = listOf(8 * 60),
            triggerAtEpochMillis = due,
            dueKind = ReminderKind.FEEDING,
        )

        // When:
        val answered = stateAfterAnswer(state, utc(hour = 8, minute = 5), UTC)

        // Then:
        assertEquals(utc(day = 2, hour = 8, minute = 0), answered.triggerAtEpochMillis)
    }

    @Test
    fun shouldRestartTheFeedingIntervalFromTheAnswerAndKeepASoonerSleep() {
        // Given:
        val now = utc(hour = 21, minute = 30)
        val state = BabyKeeperState(
            interval = 2.hours,
            timerEnabled = true,
            feedingMode = FeedingMode.INTERVAL,
            feedingDueAt = now,
            triggerAtEpochMillis = now,
            dueKind = ReminderKind.FEEDING,
            sleepEnabled = true,
            sleepPeriods = listOf(SleepPeriod(bedMinute = 22 * 60, wakeMinute = 7 * 60)),
        )

        // When:
        val answered = stateAfterAnswer(state, now, UTC)

        // Then:
        assertEquals(now + 2.hours.inWholeMilliseconds, answered.feedingDueAt)
        assertEquals(ReminderKind.SLEEP_START, answered.dueKind)
        assertEquals(utc(hour = 22, minute = 0), answered.triggerAtEpochMillis)
    }

    @Test
    fun shouldWakeTomorrowWhenBedtimeWasEarlierToday() {
        // Given:
        val now = utc(hour = 23, minute = 30)
        val state = BabyKeeperState(
            timerEnabled = false,
            sleepEnabled = true,
            sleepPeriods = listOf(SleepPeriod(bedMinute = 22 * 60, wakeMinute = 7 * 60)),
        )

        // When:
        val armed = nearestReminder(state, now, UTC)

        // Then:
        assertEquals(ReminderKind.WAKE, armed?.kind)
        assertEquals(utc(day = 2, hour = 7, minute = 0), armed?.atEpochMillis)
    }

    @Test
    fun shouldIgnoreASecondAnswerAfterTheReminderAlreadyMovedOn() {
        // Given:
        val due = utc(hour = 8, minute = 0)
        val state = BabyKeeperState(
            timerEnabled = true,
            feedingMode = FeedingMode.SCHEDULE,
            mealMinutes = listOf(8 * 60, 12 * 60),
            triggerAtEpochMillis = due,
            dueKind = ReminderKind.FEEDING,
        )
        val once = stateAfterAnswer(state, utc(hour = 8, minute = 1), UTC)

        // When:
        val twice = stateAfterAnswer(once, utc(hour = 8, minute = 1), UTC)

        // Then:
        assertEquals(once, twice)
        assertFalse(canAnswer(once, utc(hour = 8, minute = 1)))
    }

    @Test
    fun shouldDropFeedingWhenItIsStoppedAndKeepSleep() {
        // Given:
        val state = BabyKeeperState(
            timerEnabled = false,
            feedingDueAt = utc(hour = 11, minute = 0),
            sleepEnabled = true,
            sleepPeriods = listOf(SleepPeriod(bedMinute = 13 * 60, wakeMinute = 15 * 60)),
        )

        // When:
        val armed = nearestReminder(state, utc(hour = 10, minute = 0), UTC)

        // Then:
        assertEquals(ReminderKind.SLEEP_START, armed?.kind)
        assertEquals(utc(hour = 13, minute = 0), armed?.atEpochMillis)
    }

    @Test
    fun shouldReturnNothingWhenBothTimersAreStopped() {
        // Given:
        val state = BabyKeeperState(
            timerEnabled = false,
            sleepEnabled = false,
            sleepPeriods = listOf(SleepPeriod(bedMinute = 22 * 60, wakeMinute = 7 * 60)),
            mealMinutes = listOf(8 * 60),
        )

        // When:
        val armed = armedReminder(state, utc(hour = 10, minute = 0), UTC)

        // Then:
        assertNull(armed)
    }

    @Test
    fun shouldDropMalformedClockValues() {
        // Given:
        val meals = "480,nope,1500,720,480"
        val periods = "1320-420,bad,10-20-30,-1-10,90-80"

        // When:
        val parsedMeals = parseMealMinutes(meals)
        val parsedPeriods = parseSleepPeriods(periods)

        // Then:
        assertEquals(listOf(480, 720), parsedMeals)
        assertEquals(listOf(SleepPeriod(1320, 420), SleepPeriod(90, 80)), parsedPeriods)
    }

    @Test
    fun shouldFillAMissingIntervalAnchorWithoutMovingAnExistingOne() {
        // Given:
        val now = utc(hour = 10, minute = 0)
        val existing = utc(hour = 12, minute = 0)
        val missing = BabyKeeperState(timerEnabled = true, feedingMode = FeedingMode.INTERVAL)
        val stored = missing.copy(feedingDueAt = existing)

        // When:
        val filled = missing.withIntervalAnchor(now)
        val kept = stored.withIntervalAnchor(now)

        // Then:
        assertEquals(now + 2.hours.inWholeMilliseconds, filled.feedingDueAt)
        assertEquals(existing, kept.feedingDueAt)
        assertTrue(canAnswer(stored.copy(triggerAtEpochMillis = existing, dueKind = ReminderKind.FEEDING), existing))
    }

    private companion object {
        val UTC: TimeZone = TimeZone.getTimeZone("UTC")

        fun utc(day: Int = 1, hour: Int, minute: Int): Long {
            val calendar = Calendar.getInstance(UTC)
            calendar.set(2026, Calendar.JANUARY, day, hour, minute, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            return calendar.timeInMillis
        }
    }
}
