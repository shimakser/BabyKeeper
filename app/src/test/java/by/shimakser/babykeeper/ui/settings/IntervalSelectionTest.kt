package by.shimakser.babykeeper.ui.settings

import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IntervalSelectionTest {
    @Test
    fun selectionSnapsToFiveMinuteStepsAndKeepsOneMinute() {
        assertEquals(IntervalSelection(2, 5), selectionFrom(2.hours))
        assertEquals(IntervalSelection(2, 30), selectionFrom(2.hours + 30.minutes))
        assertEquals(IntervalSelection(2, 10), selectionFrom(2.hours + 10.minutes))
        assertEquals(IntervalSelection(0, 1), selectionFrom(1.minutes))
        assertEquals(IntervalSelection(0, 5), selectionFrom(7.minutes))
        assertEquals(IntervalSelection(0, 10), selectionFrom(8.minutes))
        assertEquals(IntervalSelection(12, 5), selectionFrom(15.hours))
    }

    @Test
    fun hourChangeKeepsTheOneMinuteTestStepOnlyAtZeroHours() {
        assertEquals(IntervalSelection(1, 5), IntervalSelection(0, 1).shiftHours(1))
        assertEquals(IntervalSelection(0, 1), IntervalSelection(1, 0).shiftHours(-1))
        assertEquals(IntervalSelection(12, 30), IntervalSelection(12, 30).shiftHours(1))
        assertEquals(IntervalSelection(0, 1), IntervalSelection(0, 1).shiftHours(-1))
    }

    @Test
    fun minuteChangeStaysInsideTheAllowedSteps() {
        assertEquals(IntervalSelection(2, 10), IntervalSelection(2, 0).shiftMinutes(1))
        assertEquals(IntervalSelection(2, 5), IntervalSelection(2, 0).shiftMinutes(-1))
        assertEquals(IntervalSelection(0, 5), IntervalSelection(0, 1).shiftMinutes(1))
        assertEquals(IntervalSelection(0, 1), IntervalSelection(0, 1).shiftMinutes(-1))
        assertEquals(IntervalSelection(0, 50), IntervalSelection(0, 45).shiftMinutes(1))
        assertEquals(IntervalSelection(0, 55), IntervalSelection(0, 55).shiftMinutes(1))
    }

    @Test
    fun editorStateDescribesTheBoundsAndTheHomeLabel() {
        val state = IntervalSelection(0, 1).toEditorState(ready = true)

        assertEquals(0, state.hours)
        assertEquals(1, state.minutes)
        assertFalse(state.canDecreaseHours)
        assertTrue(state.canIncreaseHours)
        assertFalse(state.canDecreaseMinutes)
        assertTrue(state.canIncreaseMinutes)
        assertTrue(state.ready)
        assertEquals(1.minutes, IntervalSelection(0, 1).toDuration())
    }
}
