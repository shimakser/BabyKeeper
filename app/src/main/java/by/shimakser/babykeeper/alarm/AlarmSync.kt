package by.shimakser.babykeeper.alarm

internal sealed interface AlarmSyncAction {
    data object Cancel : AlarmSyncAction

    data class Schedule(val triggerAtEpochMillis: Long) : AlarmSyncAction

    data class Ring(val triggerAtEpochMillis: Long) : AlarmSyncAction
}

internal fun alarmSyncAction(triggerAtEpochMillis: Long?, nowEpochMillis: Long): AlarmSyncAction =
    when {
        triggerAtEpochMillis == null -> AlarmSyncAction.Cancel
        triggerAtEpochMillis <= nowEpochMillis -> AlarmSyncAction.Ring(triggerAtEpochMillis)
        else -> AlarmSyncAction.Schedule(triggerAtEpochMillis)
    }
