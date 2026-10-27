package by.shimakser.babykeeper.ui.calendar

import by.shimakser.babykeeper.data.CareEvent
import by.shimakser.babykeeper.data.CareKind
import by.shimakser.babykeeper.data.applyAsleep
import by.shimakser.babykeeper.data.applyAwake
import by.shimakser.babykeeper.data.applyFed
import by.shimakser.babykeeper.data.applyFeedingEdit
import by.shimakser.babykeeper.data.decodeCareEvents
import by.shimakser.babykeeper.data.encodeCareEvents
import by.shimakser.babykeeper.data.withoutEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class CareLogTest {
    @Test
    fun feedingIsAFifteenMinuteMarkThatCanCrossMidnight() {
        val start = epochAt(CivilDay(2026, 10, 27), 23 * 60 + 50)
        val slices = eventSlices(feeding(start), start)

        assertEquals(2, slices.size)
        assertEquals(23 * 60 + 50, slices[0].startMinute)
        assertEquals(24 * 60, slices[0].endMinute)
        assertEquals(CivilDay(2026, 10, 28), slices[1].day)
        assertEquals(0, slices[1].startMinute)
        assertEquals(5, slices[1].endMinute)
    }

    @Test
    fun openSleepRunsUntilNowAndSplitsAtMidnight() {
        val start = epochAt(CivilDay(2026, 10, 27), 22 * 60)
        val now = epochAt(CivilDay(2026, 10, 28), 30)
        val slices = eventSlices(CareEvent(1, CareKind.SLEEP, start, null), now)

        assertEquals(CivilDay(2026, 10, 27), slices[0].day)
        assertEquals(22 * 60, slices[0].startMinute)
        assertEquals(24 * 60, slices[0].endMinute)
        assertEquals(0, slices[1].startMinute)
        assertEquals(30, slices[1].endMinute)
    }

    @Test
    fun asleepDoesNothingWhileASleepIsOpenAndAwakeClosesIt() {
        val asleep = applyAsleep(emptyList(), 1_000, 1)
        val again = applyAsleep(asleep, 2_000, 2)
        assertEquals(1, again.size)

        val closed = applyAwake(again, 5_000)
        assertEquals(5_000L, closed.single().endEpochMillis)
    }

    @Test
    fun awakeDoesNothingWithoutAnOpenSleep() {
        val events = applyFed(emptyList(), 1_000, 1)
        assertEquals(events, applyAwake(events, 2_000))
    }

    @Test
    fun awakeAtTheSameMomentStillLeavesAVisibleInterval() {
        val asleep = applyAsleep(emptyList(), 1_000, 1)
        val closed = applyAwake(asleep, 1_000)
        assertEquals(61_000L, closed.single().endEpochMillis)
    }

    @Test
    fun editingMovesAFeedingAndDeleteRemovesIt() {
        val events = applyFed(emptyList(), 1_000, 7)
        val moved = applyFeedingEdit(events, 7, 4_000, 8)
        assertEquals(4_000L, moved.single().startEpochMillis)
        assertEquals(emptyList<CareEvent>(), withoutEvent(moved, 7))
    }

    @Test
    fun storedEventsRoundTripAndSkipBrokenLines() {
        val events = listOf(
            CareEvent(3, CareKind.SLEEP, 20, null),
            CareEvent(2, CareKind.FEEDING, 10, null),
        )
        val decoded = decodeCareEvents(encodeCareEvents(events) + "\nbroken")
        assertEquals(listOf(events[1], events[0]), decoded)
    }

    private fun feeding(start: Long) = CareEvent(1, CareKind.FEEDING, start, null)
}
