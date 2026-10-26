package by.shimakser.babykeeper.alarm

import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmSyncTest {
    @Test
    fun missingTriggerCancelsTheAlarm() {
        assertEquals(AlarmSyncAction.Cancel, alarmSyncAction(triggerAtEpochMillis = null, nowEpochMillis = 1_000))
    }

    @Test
    fun futureTriggerIsScheduled() {
        assertEquals(
            AlarmSyncAction.Schedule(5_000),
            alarmSyncAction(triggerAtEpochMillis = 5_000, nowEpochMillis = 1_000),
        )
    }

    @Test
    fun dueTriggerRings() {
        assertEquals(
            AlarmSyncAction.Ring(1_000),
            alarmSyncAction(triggerAtEpochMillis = 1_000, nowEpochMillis = 1_000),
        )
        assertEquals(
            AlarmSyncAction.Ring(500),
            alarmSyncAction(triggerAtEpochMillis = 500, nowEpochMillis = 1_000),
        )
    }
}
