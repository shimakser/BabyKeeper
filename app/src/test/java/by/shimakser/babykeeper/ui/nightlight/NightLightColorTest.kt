package by.shimakser.babykeeper.ui.nightlight

import org.junit.Assert.assertEquals
import org.junit.Test

class NightLightColorTest {
    @Test
    fun touchAngleStartsAtTheRightAndMovesClockwise() {
        assertEquals(0f, hueFromOffset(1f, 0f), 0.01f)
        assertEquals(90f, hueFromOffset(0f, 1f), 0.01f)
        assertEquals(180f, hueFromOffset(-1f, 0f), 0.01f)
        assertEquals(270f, hueFromOffset(0f, -1f), 0.01f)
        assertEquals(0f, hueFromOffset(0f, 0f), 0.01f)
    }

    @Test
    fun thumbSitsOnTheSameAngleAsTheTouch() {
        val right = thumbOffset(0f, 10f)
        val down = thumbOffset(90f, 10f)
        assertEquals(10f, right.first, 0.01f)
        assertEquals(0f, right.second, 0.01f)
        assertEquals(0f, down.first, 0.01f)
        assertEquals(10f, down.second, 0.01f)
    }

    @Test
    fun hueRoundTripsThroughOpaqueColor() {
        val argb = argbFromHue(120f)
        assertEquals(120f, hueFromArgb(argb), 0.5f)
        assertEquals(36f, hueFromArgb(0xFFFFCC80.toInt()), 1f)
    }

    @Test
    fun brightnessPercentStaysBetweenOneAndOneHundred() {
        assertEquals(1, brightnessPercent(0f))
        assertEquals(20, brightnessPercent(0.2f))
        assertEquals(100, brightnessPercent(1f))
        assertEquals(100, brightnessPercent(4f))
    }
}
