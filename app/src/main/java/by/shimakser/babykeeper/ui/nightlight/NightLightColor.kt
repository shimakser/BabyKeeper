package by.shimakser.babykeeper.ui.nightlight

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import by.shimakser.babykeeper.data.storedNightBrightness
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun hueFromOffset(dx: Float, dy: Float): Float {
    if (dx == 0f && dy == 0f) return 0f
    val degrees = atan2(dy, dx) * (180f / PI.toFloat())
    return (degrees + 360f) % 360f
}

internal fun thumbOffset(hue: Float, radius: Float): Pair<Float, Float> {
    val radians = hue.toDouble() * PI / 180.0
    return (cos(radians).toFloat() * radius) to (sin(radians).toFloat() * radius)
}

internal fun argbFromHue(hue: Float): Int = Color.hsv(hue.mod(360f), 1f, 1f).toArgb()

internal fun hueFromArgb(argb: Int): Float {
    val color = Color(argb)
    val red = color.red
    val green = color.green
    val blue = color.blue
    val max = maxOf(red, green, blue)
    val min = minOf(red, green, blue)
    val delta = max - min
    if (delta == 0f) return 0f
    val sector = when (max) {
        red -> ((green - blue) / delta).mod(6f)
        green -> (blue - red) / delta + 2f
        else -> (red - green) / delta + 4f
    }
    return sector * 60f
}

internal fun brightnessPercent(fraction: Float): Int =
    (storedNightBrightness(fraction) * 100f).roundToInt().coerceIn(1, 100)
