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
                        val repository = BabyKeeperRepository(context.applicationContext.babyKeeperDataStore)
                        repository.ensureReminders()
                        syncFeedingAlarm(context, repository.state.first())
                    } finally {
                        pending.finish()
                    }
                }
            }
            ACTION_ACKNOWLEDGE -> answerAsync(context, confirm = true)
            ACTION_SKIP -> answerAsync(context, confirm = false)
        }
    }

    private fun answerAsync(context: Context, confirm: Boolean) {
        val pending = goAsync()
        alarmScope.launch {
            try {
                answerReminder(context, confirm)
            } finally {
                pending.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        alarmScope.launch {
            try {
                val repository = BabyKeeperRepository(context.applicationContext.babyKeeperDataStore)
                repository.ensureReminders()
                syncFeedingAlarm(context, repository.state.first())
            } finally {
                pending.finish()
            }
        }
    }
}
