package by.shimakser.babykeeper.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.data.babyKeeperDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class FeedingAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_FIRE -> {
                val pending = goAsync()
                alarmScope.launch {
                    try {
                        val triggerAt = BabyKeeperRepository(context.applicationContext.babyKeeperDataStore)
                            .state
                            .first()
                            .triggerAtEpochMillis
                        syncFeedingAlarm(context, triggerAt)
                    } finally {
                        pending.finish()
                    }
                }
            }
            ACTION_ACKNOWLEDGE -> {
                val pending = goAsync()
                alarmScope.launch {
                    try {
                        acknowledgeFeedingAlarm(context)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        alarmScope.launch {
            try {
                val triggerAt = BabyKeeperRepository(context.applicationContext.babyKeeperDataStore)
                    .state
                    .first()
                    .triggerAtEpochMillis
                syncFeedingAlarm(context, triggerAt)
            } finally {
                pending.finish()
            }
        }
    }
}
