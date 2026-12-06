package by.shimakser.babykeeper.alarm

import by.shimakser.babykeeper.R
import by.shimakser.babykeeper.data.ReminderKind

internal fun reminderTitleRes(kind: ReminderKind): Int = when (kind) {
    ReminderKind.FEEDING -> R.string.alarm_title
    ReminderKind.SLEEP_START -> R.string.alarm_sleep_title
    ReminderKind.WAKE -> R.string.alarm_wake_title
}

internal fun reminderConfirmRes(kind: ReminderKind): Int = when (kind) {
    ReminderKind.FEEDING -> R.string.alarm_feed
    ReminderKind.SLEEP_START -> R.string.alarm_sleep
    ReminderKind.WAKE -> R.string.alarm_wake
}
