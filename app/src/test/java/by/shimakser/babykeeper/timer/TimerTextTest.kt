package by.shimakser.babykeeper.timer

import by.shimakser.babykeeper.data.BabyKeeperState
import by.shimakser.babykeeper.data.ReminderKind
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerTextTest {
    @Test
    fun intervalLabelUsesAccusativeWithHoursAndMinutes() {
        val cases = listOf(
            Duration.ZERO to "через 0 минут",
            1.minutes to "через 1 минуту",
            2.minutes to "через 2 минуты",
            4.minutes to "через 4 минуты",
            5.minutes to "через 5 минут",
            11.minutes to "через 11 минут",
            21.minutes to "через 21 минуту",
            22.minutes to "через 22 минуты",
            1.hours to "через 1 час",
            2.hours to "через 2 часа",
            5.hours to "через 5 часов",
            11.hours to "через 11 часов",
            21.hours to "через 21 час",
            22.hours to "через 22 часа",
            2.hours + 30.minutes to "через 2 часа 30 минут",
            1.hours + 1.minutes to "через 1 час 1 минуту",
            101.minutes to "через 1 час 41 минуту",
        )
        cases.forEach { (interval, expected) ->
            assertEquals(interval.toString(), expected, formatIntervalLabel(interval, IntervalLanguage.Russian))
        }
    }

    @Test
    fun englishIntervalLabelUsesSingularOnlyForOne() {
        val cases = listOf(
            Duration.ZERO to "in 0 minutes",
            1.minutes to "in 1 minute",
            2.minutes to "in 2 minutes",
            1.hours to "in 1 hour",
            2.hours to "in 2 hours",
            2.hours + 30.minutes to "in 2 hours 30 minutes",
            1.hours + 1.minutes to "in 1 hour 1 minute",
        )
        cases.forEach { (interval, expected) ->
            assertEquals(interval.toString(), expected, formatIntervalLabel(interval, IntervalLanguage.English))
        }
    }

    @Test
    fun countdownRoundsUpToTheNextSecondAndClampsAtZero() {
        val cases = listOf(
            Duration.ZERO to "00:00:00",
            (-1).seconds to "00:00:00",
            1.milliseconds to "00:00:01",
            1.seconds to "00:00:01",
            1_001.milliseconds to "00:00:02",
            3_661.seconds to "01:01:01",
            2.hours to "02:00:00",
            100.hours to "100:00:00",
        )
        cases.forEach { (remaining, expected) ->
            assertEquals(remaining.toString(), expected, formatCountdown(remaining))
        }
    }

    @Test
    fun homeTimerUsesTriggerForCountdownAndIntervalForLabel() {
        val now = 1_700_000_000_000
        val state = BabyKeeperState(
            interval = 2.hours,
            timerEnabled = true,
            triggerAtEpochMillis = now + 90.minutes.inWholeMilliseconds,
        )

        val ui = state.toHomeTimerUi(now)

        assertEquals("01:30:00", ui.countdown)
        assertEquals(2.hours, ui.interval)
        assertTrue(ui.running)
    }

    @Test
    fun missingTriggerShowsTheFullInterval() {
        val ui = BabyKeeperState(interval = 2.hours + 15.minutes, timerEnabled = true)
            .toHomeTimerUi(0)

        assertEquals("02:15:00", ui.countdown)
        assertEquals(2.hours + 15.minutes, ui.interval)
    }

    @Test
    fun expiredTriggerShowsZero() {
        val now = 5_000L
        val ui = BabyKeeperState(
            interval = 3.hours,
            timerEnabled = true,
            triggerAtEpochMillis = now - 1.seconds.inWholeMilliseconds,
        ).toHomeTimerUi(now)

        assertEquals("00:00:00", ui.countdown)
        assertEquals(3.hours, ui.interval)
    }

    @Test
    fun shouldShowTheWakeCountdownWhileFeedingIsAlsoEnabled() {
        // Given:
        val now = 1_700_000_000_000
        val state = BabyKeeperState(
            interval = 2.hours,
            timerEnabled = true,
            triggerAtEpochMillis = now + 30.minutes.inWholeMilliseconds,
            sleepEnabled = true,
            dueKind = ReminderKind.WAKE,
        )

        // When:
        val ui = state.toHomeTimerUi(now)

        // Then:
        assertEquals("00:30:00", ui.countdown)
        assertEquals(ReminderKind.WAKE, ui.headerKind)
        assertTrue(ui.running)
        assertTrue(ui.feedingEnabled)
        assertTrue(ui.sleepEnabled)
    }

    @Test
    fun stoppedTimerDoesNotCount() {
        val ui = BabyKeeperState(
            interval = 2.hours,
            timerEnabled = false,
            triggerAtEpochMillis = 50_000,
        ).toHomeTimerUi(0)

        assertFalse(ui.running)
    }
}
