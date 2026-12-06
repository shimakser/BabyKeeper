package by.shimakser.babykeeper.data

import java.util.Calendar
import java.util.TimeZone

internal const val REMINDER_ANSWER_WINDOW_MS = 5_000L

enum class FeedingMode {
    INTERVAL,
    SCHEDULE,
    ;

    companion object {
        fun fromStored(name: String?): FeedingMode =
            entries.firstOrNull { it.name == name } ?: INTERVAL
    }
}

enum class AlertStyle {
    ALARM,
    NOTIFICATION,
    ;

    companion object {
        fun fromStored(name: String?): AlertStyle =
            entries.firstOrNull { it.name == name } ?: ALARM
    }
}

enum class ReminderKind {
    FEEDING,
    SLEEP_START,
    WAKE,
    ;

    companion object {
        fun fromStored(name: String?): ReminderKind? =
            entries.firstOrNull { it.name == name }
    }
}

data class SleepPeriod(
    val bedMinute: Int,
    val wakeMinute: Int,
)

data class ArmedReminder(
    val kind: ReminderKind,
    val atEpochMillis: Long,
)

private val bySoonestThenKind = compareBy<ArmedReminder>({ it.atEpochMillis }, { it.kind.ordinal })

// One armed reminder is stored at a time: the soonest one. After it is answered,
// the next soonest is armed. A second reminder that also becomes due while this
// one is still waiting moves to its next future time.
internal fun armedReminder(
    state: BabyKeeperState,
    nowEpochMillis: Long,
    timeZone: TimeZone,
): ArmedReminder? = heldReminder(state, nowEpochMillis, timeZone)
    ?: nearestReminder(state, nowEpochMillis, timeZone)

internal fun nearestReminder(
    state: BabyKeeperState,
    nowEpochMillis: Long,
    timeZone: TimeZone,
): ArmedReminder? = reminderCandidates(state, nowEpochMillis, timeZone).minWithOrNull(bySoonestThenKind)

internal fun canAnswer(state: BabyKeeperState, nowEpochMillis: Long): Boolean {
    val triggerAt = state.triggerAtEpochMillis ?: return false
    if (state.dueKind == null) return false
    return triggerAt <= nowEpochMillis + REMINDER_ANSWER_WINDOW_MS
}

internal fun stateAfterAnswer(
    state: BabyKeeperState,
    nowEpochMillis: Long,
    timeZone: TimeZone,
): BabyKeeperState {
    if (!canAnswer(state, nowEpochMillis)) return state
    val kind = state.dueKind ?: return state
    val triggerAt = state.triggerAtEpochMillis ?: return state
    val feedingDueAt = if (
        kind == ReminderKind.FEEDING &&
        state.feedingMode == FeedingMode.INTERVAL &&
        state.timerEnabled
    ) {
        nowEpochMillis + state.interval.inWholeMilliseconds
    } else {
        state.feedingDueAt
    }
    val cleared = state.copy(
        feedingDueAt = feedingDueAt,
        triggerAtEpochMillis = null,
        dueKind = null,
    )
    val baseline = maxOf(nowEpochMillis, triggerAt)
    val next = nearestReminder(cleared, baseline, timeZone)
    return cleared.copy(
        triggerAtEpochMillis = next?.atEpochMillis,
        dueKind = next?.kind,
    )
}

internal fun BabyKeeperState.withIntervalAnchor(nowEpochMillis: Long): BabyKeeperState {
    if (!timerEnabled || feedingMode != FeedingMode.INTERVAL || feedingDueAt != null) return this
    return copy(feedingDueAt = nowEpochMillis + interval.inWholeMilliseconds)
}

internal fun nextMinuteOfDay(minuteOfDay: Int, nowEpochMillis: Long, timeZone: TimeZone): Long {
    val minute = minuteOfDay.coerceIn(0, LAST_MINUTE_OF_DAY)
    val calendar = Calendar.getInstance(timeZone)
    calendar.timeInMillis = nowEpochMillis
    calendar.set(Calendar.HOUR_OF_DAY, minute / 60)
    calendar.set(Calendar.MINUTE, minute % 60)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    if (calendar.timeInMillis <= nowEpochMillis) {
        calendar.add(Calendar.DAY_OF_YEAR, 1)
    }
    return calendar.timeInMillis
}

internal fun formatMinuteOfDay(minuteOfDay: Int): String {
    val minute = minuteOfDay.coerceIn(0, LAST_MINUTE_OF_DAY)
    return "%02d:%02d".format(minute / 60, minute % 60)
}

internal fun parseMealMinutes(stored: String?): List<Int> {
    if (stored.isNullOrBlank()) return emptyList()
    return sanitizeMealMinutes(stored.split(',').mapNotNull { token -> token.trim().toIntOrNull() })
}

internal fun encodeMealMinutes(minutes: List<Int>): String = sanitizeMealMinutes(minutes).joinToString(",")

internal fun parseSleepPeriods(stored: String?): List<SleepPeriod> {
    if (stored.isNullOrBlank()) return emptyList()
    return stored.split(',').mapNotNull { token -> parseSleepPeriod(token.trim()) }
}

internal fun encodeSleepPeriods(periods: List<SleepPeriod>): String =
    sanitizeSleepPeriods(periods).joinToString(",") { period ->
        "${period.bedMinute}-${period.wakeMinute}"
    }

private fun reminderCandidates(
    state: BabyKeeperState,
    nowEpochMillis: Long,
    timeZone: TimeZone,
): List<ArmedReminder> {
    val reminders = mutableListOf<ArmedReminder>()
    if (state.timerEnabled) {
        when (state.feedingMode) {
            FeedingMode.INTERVAL -> state.feedingDueAt?.let { dueAt ->
                reminders += ArmedReminder(ReminderKind.FEEDING, dueAt)
            }
            FeedingMode.SCHEDULE -> state.mealMinutes.forEach { minute ->
                reminders += ArmedReminder(
                    ReminderKind.FEEDING,
                    nextMinuteOfDay(minute, nowEpochMillis, timeZone),
                )
            }
        }
    }
    if (state.sleepEnabled) {
        state.sleepPeriods.forEach { period ->
            reminders += ArmedReminder(
                ReminderKind.SLEEP_START,
                nextMinuteOfDay(period.bedMinute, nowEpochMillis, timeZone),
            )
            reminders += ArmedReminder(
                ReminderKind.WAKE,
                nextMinuteOfDay(period.wakeMinute, nowEpochMillis, timeZone),
            )
        }
    }
    return reminders
}

private fun heldReminder(
    state: BabyKeeperState,
    nowEpochMillis: Long,
    timeZone: TimeZone,
): ArmedReminder? {
    val at = state.triggerAtEpochMillis ?: return null
    val kind = state.dueKind ?: return null
    if (at > nowEpochMillis) return null
    if (!reminderStillConfigured(state, kind, at, timeZone)) return null
    return ArmedReminder(kind, at)
}

private fun reminderStillConfigured(
    state: BabyKeeperState,
    kind: ReminderKind,
    atEpochMillis: Long,
    timeZone: TimeZone,
): Boolean = when (kind) {
    ReminderKind.FEEDING -> state.timerEnabled && when (state.feedingMode) {
        FeedingMode.INTERVAL -> state.feedingDueAt == atEpochMillis
        FeedingMode.SCHEDULE -> minuteOfDay(atEpochMillis, timeZone) in state.mealMinutes
    }
    ReminderKind.SLEEP_START -> state.sleepEnabled &&
        state.sleepPeriods.any { period -> period.bedMinute == minuteOfDay(atEpochMillis, timeZone) }
    ReminderKind.WAKE -> state.sleepEnabled &&
        state.sleepPeriods.any { period -> period.wakeMinute == minuteOfDay(atEpochMillis, timeZone) }
}

private fun minuteOfDay(epochMillis: Long, timeZone: TimeZone): Int {
    val calendar = Calendar.getInstance(timeZone)
    calendar.timeInMillis = epochMillis
    return calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
}

private fun parseSleepPeriod(token: String): SleepPeriod? {
    val parts = token.split('-')
    if (parts.size != 2) return null
    val bed = parts[0].toIntOrNull() ?: return null
    val wake = parts[1].toIntOrNull() ?: return null
    if (bed !in 0..LAST_MINUTE_OF_DAY || wake !in 0..LAST_MINUTE_OF_DAY) return null
    return SleepPeriod(bed, wake)
}

private fun sanitizeMealMinutes(minutes: List<Int>): List<Int> =
    minutes.filter { minute -> minute in 0..LAST_MINUTE_OF_DAY }.distinct().sorted()

private fun sanitizeSleepPeriods(periods: List<SleepPeriod>): List<SleepPeriod> =
    periods.filter { period ->
        period.bedMinute in 0..LAST_MINUTE_OF_DAY && period.wakeMinute in 0..LAST_MINUTE_OF_DAY
    }.distinct()

private const val LAST_MINUTE_OF_DAY = 23 * 60 + 59
