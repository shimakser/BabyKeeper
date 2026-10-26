package by.shimakser.babykeeper.timer

import by.shimakser.babykeeper.data.BabyKeeperState
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

data class HomeTimerUi(
    val countdown: String,
    val intervalLabel: String,
)

internal fun BabyKeeperState.toHomeTimerUi(nowEpochMillis: Long): HomeTimerUi {
    val remaining = triggerAtEpochMillis?.let { (it - nowEpochMillis).milliseconds } ?: interval
    return HomeTimerUi(
        countdown = formatCountdown(remaining),
        intervalLabel = sentenceCase(formatIntervalLabel(interval)),
    )
}

internal fun formatCountdown(remaining: Duration): String {
    val millis = remaining.coerceAtLeast(Duration.ZERO).inWholeMilliseconds
    val totalSeconds = (millis + 999) / 1000
    val hours = totalSeconds / 3_600
    val minutes = (totalSeconds % 3_600) / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d:%02d".format(hours, minutes, seconds)
}

internal fun formatIntervalLabel(interval: Duration): String {
    val safe = interval.coerceAtLeast(Duration.ZERO)
    val hours = safe.inWholeHours
    val minutes = safe.inWholeMinutes - hours * 60
    val parts = buildList {
        if (hours > 0) add(russianAccusativeHours(hours))
        if (minutes > 0 || hours == 0L) add(russianAccusativeMinutes(minutes))
    }
    return "через " + parts.joinToString(" ")
}

internal fun sentenceCase(text: String): String =
    text.replaceFirstChar { char ->
        if (char.isLowerCase()) char.titlecase(Locale.forLanguageTag("ru")) else char.toString()
    }

private fun russianAccusativeHours(count: Long): String {
    val word = when {
        count % 100 in 11L..14L -> "часов"
        count % 10 == 1L -> "час"
        count % 10 in 2L..4L -> "часа"
        else -> "часов"
    }
    return "$count $word"
}

private fun russianAccusativeMinutes(count: Long): String {
    val word = when {
        count % 100 in 11L..14L -> "минут"
        count % 10 == 1L -> "минуту"
        count % 10 in 2L..4L -> "минуты"
        else -> "минут"
    }
    return "$count $word"
}
