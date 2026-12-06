package by.shimakser.babykeeper.timer

import by.shimakser.babykeeper.data.BabyKeeperState
import by.shimakser.babykeeper.data.FeedingMode
import by.shimakser.babykeeper.data.ReminderKind
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

data class HomeTimerUi(
    val countdown: String,
    val interval: Duration,
    val running: Boolean,
    val headerKind: ReminderKind?,
    val feedingEnabled: Boolean,
    val feedingMode: FeedingMode,
    val sleepEnabled: Boolean,
)

internal fun BabyKeeperState.toHomeTimerUi(nowEpochMillis: Long): HomeTimerUi {
    val activeKind = when {
        dueKind == ReminderKind.FEEDING && timerEnabled -> ReminderKind.FEEDING
        dueKind == ReminderKind.SLEEP_START && sleepEnabled -> ReminderKind.SLEEP_START
        dueKind == ReminderKind.WAKE && sleepEnabled -> ReminderKind.WAKE
        dueKind == null && timerEnabled && triggerAtEpochMillis != null -> ReminderKind.FEEDING
        else -> null
    }
    val idleFeeding = activeKind == null &&
        timerEnabled &&
        triggerAtEpochMillis == null &&
        feedingMode == FeedingMode.INTERVAL &&
        !sleepEnabled
    val running = activeKind != null || idleFeeding
    val remaining = when {
        activeKind != null && triggerAtEpochMillis != null ->
            (triggerAtEpochMillis - nowEpochMillis).milliseconds
        idleFeeding -> interval
        else -> Duration.ZERO
    }
    return HomeTimerUi(
        countdown = formatCountdown(remaining),
        interval = interval,
        running = running,
        headerKind = activeKind ?: if (idleFeeding) ReminderKind.FEEDING else null,
        feedingEnabled = timerEnabled,
        feedingMode = feedingMode,
        sleepEnabled = sleepEnabled,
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

internal enum class IntervalLanguage {
    Russian,
    English,
}

internal fun intervalLanguage(languageCode: String): IntervalLanguage =
    if (languageCode == "en") IntervalLanguage.English else IntervalLanguage.Russian

internal fun formatIntervalLabel(interval: Duration, language: IntervalLanguage): String {
    val safe = interval.coerceAtLeast(Duration.ZERO)
    val hours = safe.inWholeHours
    val minutes = safe.inWholeMinutes - hours * 60
    val parts = buildList {
        if (hours > 0) add(hoursPhrase(hours, language))
        if (minutes > 0 || hours == 0L) add(minutesPhrase(minutes, language))
    }
    val prefix = if (language == IntervalLanguage.English) "in" else "через"
    return "$prefix " + parts.joinToString(" ")
}

internal fun sentenceCase(text: String): String =
    text.replaceFirstChar { char ->
        if (char.isLowerCase()) char.titlecase(Locale.forLanguageTag("ru")) else char.toString()
    }

private fun hoursPhrase(count: Long, language: IntervalLanguage): String =
    when (language) {
        IntervalLanguage.English -> if (count == 1L) "$count hour" else "$count hours"
        IntervalLanguage.Russian -> "$count ${russianHoursWord(count)}"
    }

private fun minutesPhrase(count: Long, language: IntervalLanguage): String =
    when (language) {
        IntervalLanguage.English -> if (count == 1L) "$count minute" else "$count minutes"
        IntervalLanguage.Russian -> "$count ${russianMinutesWord(count)}"
    }

private fun russianHoursWord(count: Long): String = when {
    count % 100 in 11L..14L -> "часов"
    count % 10 == 1L -> "час"
    count % 10 in 2L..4L -> "часа"
    else -> "часов"
}

private fun russianMinutesWord(count: Long): String = when {
    count % 100 in 11L..14L -> "минут"
    count % 10 == 1L -> "минуту"
    count % 10 in 2L..4L -> "минуты"
    else -> "минут"
}
