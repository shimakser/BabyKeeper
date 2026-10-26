package by.shimakser.babykeeper.ui.settings

import by.shimakser.babykeeper.timer.formatIntervalLabel
import by.shimakser.babykeeper.timer.sentenceCase
import kotlin.math.abs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

internal const val MAX_INTERVAL_HOURS = 12

internal data class IntervalSelection(
    val hours: Int,
    val minutes: Int,
)

internal data class SettingsEditorState(
    val hours: Int,
    val minutes: Int,
    val intervalLabel: String,
    val canDecreaseHours: Boolean,
    val canIncreaseHours: Boolean,
    val canDecreaseMinutes: Boolean,
    val canIncreaseMinutes: Boolean,
    val ready: Boolean,
)

internal fun minuteSteps(hours: Int): List<Int> =
    if (hours == 0) {
        listOf(1, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55)
    } else {
        listOf(5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55)
    }

internal fun selectionFrom(interval: Duration): IntervalSelection {
    val wholeHours = interval.inWholeHours
    val hours = wholeHours.toInt().coerceIn(0, MAX_INTERVAL_HOURS)
    val rawMinutes = if (wholeHours > MAX_INTERVAL_HOURS) {
        0
    } else {
        (interval.inWholeMinutes - wholeHours * 60).toInt()
    }
    return IntervalSelection(hours, nearestMinute(rawMinutes, minuteSteps(hours)))
}

internal fun IntervalSelection.shiftHours(delta: Int): IntervalSelection {
    val hours = (hours + delta).coerceIn(0, MAX_INTERVAL_HOURS)
    val steps = minuteSteps(hours)
    val minutes = if (minutes in steps) minutes else steps.first()
    return IntervalSelection(hours, minutes)
}

internal fun IntervalSelection.shiftMinutes(delta: Int): IntervalSelection {
    val steps = minuteSteps(hours)
    val index = steps.indexOf(minutes).let { if (it < 0) 0 else it }
    val next = (index + delta).coerceIn(0, steps.lastIndex)
    return copy(minutes = steps[next])
}

internal fun IntervalSelection.toDuration(): Duration = hours.hours + minutes.minutes

internal fun IntervalSelection.toEditorState(ready: Boolean): SettingsEditorState {
    val steps = minuteSteps(hours)
    return SettingsEditorState(
        hours = hours,
        minutes = minutes,
        intervalLabel = sentenceCase(formatIntervalLabel(toDuration())),
        canDecreaseHours = hours > 0,
        canIncreaseHours = hours < MAX_INTERVAL_HOURS,
        canDecreaseMinutes = minutes != steps.first(),
        canIncreaseMinutes = minutes != steps.last(),
        ready = ready,
    )
}

private fun nearestMinute(raw: Int, steps: List<Int>): Int {
    var best = steps.first()
    var bestDistance = abs(best - raw)
    for (step in steps) {
        val distance = abs(step - raw)
        if (distance < bestDistance || (distance == bestDistance && step > best)) {
            best = step
            bestDistance = distance
        }
    }
    return best
}
