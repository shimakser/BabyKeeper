package by.shimakser.babykeeper

import android.app.Application
import by.shimakser.babykeeper.alarm.alarmScope
import by.shimakser.babykeeper.alarm.syncFeedingAlarm
import by.shimakser.babykeeper.data.AlertStyle
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.data.ReminderKind
import by.shimakser.babykeeper.data.babyKeeperDataStore
import by.shimakser.babykeeper.sound.AmbientSoundService
import by.shimakser.babykeeper.sound.soundScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class BabyKeeperApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val repository = BabyKeeperRepository(babyKeeperDataStore)
        alarmScope.launch {
            repository.state
                .map { state ->
                    ReminderSyncKey(
                        triggerAtEpochMillis = state.triggerAtEpochMillis,
                        dueKind = state.dueKind,
                        alertStyle = state.alertStyle,
                    )
                }
                .distinctUntilChanged()
                .collect {
                    repository.ensureReminders()
                    syncFeedingAlarm(this@BabyKeeperApp, repository.state.first())
                }
        }
        soundScope.launch {
            repository.state
                .map { state -> state.sound }
                .distinctUntilChanged()
                .collect { sound ->
                    if (sound != null) {
                        AmbientSoundService.start(this@BabyKeeperApp)
                    }
                }
        }
    }
}

private data class ReminderSyncKey(
    val triggerAtEpochMillis: Long?,
    val dueKind: ReminderKind?,
    val alertStyle: AlertStyle,
)
