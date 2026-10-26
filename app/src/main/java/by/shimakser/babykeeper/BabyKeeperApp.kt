package by.shimakser.babykeeper

import android.app.Application
import by.shimakser.babykeeper.alarm.alarmScope
import by.shimakser.babykeeper.alarm.syncFeedingAlarm
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.data.babyKeeperDataStore
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class BabyKeeperApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val repository = BabyKeeperRepository(babyKeeperDataStore)
        alarmScope.launch {
            repository.state
                .map { state -> state.triggerAtEpochMillis }
                .distinctUntilChanged()
                .collect { triggerAt ->
                    syncFeedingAlarm(this@BabyKeeperApp, triggerAt)
                }
        }
    }
}
