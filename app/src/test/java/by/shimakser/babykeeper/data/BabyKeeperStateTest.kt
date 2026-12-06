package by.shimakser.babykeeper.data

import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BabyKeeperStateTest {
    @Test
    fun missingValuesUseDefaults() {
        val state = babyKeeperStateFromStored(
            intervalMillis = null,
            timerEnabled = null,
            triggerAtEpochMillis = null,
            soundName = null,
            volume = null,
            nightColorArgb = null,
            nightBrightness = null,
        )

        assertEquals(BabyKeeperDefaults.interval, state.interval)
        assertTrue(state.timerEnabled)
        assertNull(state.triggerAtEpochMillis)
        assertNull(state.sound)
        assertEquals(BabyKeeperDefaults.volume, state.volume)
        assertEquals(BabyKeeperDefaults.nightColorArgb, state.nightColorArgb)
        assertEquals(BabyKeeperDefaults.nightBrightness, state.nightBrightness)
    }

    @Test
    fun storedValuesAreRestored() {
        val triggerAt = 1_700_000_000_000
        val state = babyKeeperStateFromStored(
            intervalMillis = (2.hours + 30.minutes).inWholeMilliseconds,
            timerEnabled = false,
            triggerAtEpochMillis = triggerAt,
            soundName = AmbientSound.RAIN.name,
            volume = 0.25f,
            nightColorArgb = 0xFF112233.toInt(),
            nightBrightness = 0.4f,
        )

        assertEquals(2.hours + 30.minutes, state.interval)
        assertFalse(state.timerEnabled)
        assertEquals(triggerAt, state.triggerAtEpochMillis)
        assertEquals(AmbientSound.RAIN, state.sound)
        assertEquals(0.25f, state.volume)
        assertEquals(0xFF112233.toInt(), state.nightColorArgb)
        assertEquals(0.4f, state.nightBrightness)
    }

    @Test
    fun corruptValuesFallBackToSafeDefaults() {
        val state = babyKeeperStateFromStored(
            intervalMillis = 10.seconds.inWholeMilliseconds,
            timerEnabled = null,
            triggerAtEpochMillis = null,
            soundName = "thunder",
            volume = Float.NaN,
            nightColorArgb = null,
            nightBrightness = 4f,
        )

        assertEquals(BabyKeeperDefaults.minimumInterval, state.interval)
        assertNull(state.sound)
        assertEquals(BabyKeeperDefaults.volume, state.volume)
        assertEquals(1f, state.nightBrightness)
    }

    @Test
    fun zeroNightBrightnessIsRaisedToOnePercent() {
        assertEquals(BabyKeeperDefaults.minNightBrightness, storedNightBrightness(0f))
    }

    @Test
    fun shouldKeepTheExistingFeedingAlarmWhenNewReminderFieldsAreMissing() {
        // Given:
        val triggerAt = 1_700_000_000_000L

        // When:
        val state = babyKeeperStateFromStored(
            intervalMillis = null,
            timerEnabled = null,
            triggerAtEpochMillis = triggerAt,
            soundName = null,
            volume = null,
            nightColorArgb = null,
            nightBrightness = null,
        )

        // Then:
        assertEquals(FeedingMode.INTERVAL, state.feedingMode)
        assertEquals(AlertStyle.ALARM, state.alertStyle)
        assertEquals(ReminderKind.FEEDING, state.dueKind)
        assertEquals(triggerAt, state.feedingDueAt)
        assertFalse(state.sleepEnabled)
    }

    @Test
    fun shouldNotRestoreAClearedFeedingAlarmAfterThePlanIsStored() {
        // Given:
        val triggerAt = 1_700_000_000_000L

        // When:
        val state = babyKeeperStateFromStored(
            intervalMillis = null,
            timerEnabled = false,
            triggerAtEpochMillis = triggerAt,
            soundName = null,
            volume = null,
            nightColorArgb = null,
            nightBrightness = null,
            remindersReady = true,
        )

        // Then:
        assertNull(state.feedingDueAt)
        assertNull(state.dueKind)
    }
}
