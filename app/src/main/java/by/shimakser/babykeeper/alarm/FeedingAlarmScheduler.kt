package by.shimakser.babykeeper.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import by.shimakser.babykeeper.MainActivity
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.data.babyKeeperDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal const val ACTION_FIRE = "by.shimakser.babykeeper.action.FEEDING_ALARM"
internal const val ACTION_ACKNOWLEDGE = "by.shimakser.babykeeper.action.ACKNOWLEDGE_FEEDING_ALARM"
internal const val EXTRA_TRIGGER_AT = "trigger_at"

internal val alarmScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

private const val REQUEST_FIRE = 100
private const val REQUEST_SHOW = 101
private const val TAG = "BabyKeeperAlarm"

internal fun syncFeedingAlarm(
    context: Context,
    triggerAtEpochMillis: Long?,
    nowEpochMillis: Long = System.currentTimeMillis(),
) {
    val appContext = context.applicationContext
    when (val action = alarmSyncAction(triggerAtEpochMillis, nowEpochMillis)) {
        AlarmSyncAction.Cancel -> {
            cancelFeedingAlarm(appContext)
            FeedingAlarmRinger.stop(appContext)
        }
        is AlarmSyncAction.Schedule -> {
            FeedingAlarmRinger.stop(appContext)
            scheduleFeedingAlarm(appContext, action.triggerAtEpochMillis)
        }
        is AlarmSyncAction.Ring -> {
            cancelFeedingAlarm(appContext)
            FeedingAlarmRinger.start(appContext, action.triggerAtEpochMillis)
        }
    }
}

internal suspend fun acknowledgeFeedingAlarm(context: Context) {
    val appContext = context.applicationContext
    val repository = BabyKeeperRepository(appContext.babyKeeperDataStore)
    val interval = repository.state.first().interval
    FeedingAlarmRinger.stop(appContext)
    repository.setIntervalAndRestart(interval)
}

private fun scheduleFeedingAlarm(context: Context, triggerAtEpochMillis: Long) {
    val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
        Log.w(TAG, "Exact alarm permission is not granted")
        return
    }
    try {
        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(triggerAtEpochMillis, showPendingIntent(context)),
            firePendingIntent(context, triggerAtEpochMillis),
        )
    } catch (error: SecurityException) {
        Log.w(TAG, "Could not schedule the feeding alarm", error)
    }
}

private fun cancelFeedingAlarm(context: Context) {
    val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
    alarmManager.cancel(firePendingIntent(context, triggerAtEpochMillis = 0))
}

private fun firePendingIntent(context: Context, triggerAtEpochMillis: Long): PendingIntent {
    val intent = Intent(context, FeedingAlarmReceiver::class.java).apply {
        action = ACTION_FIRE
        putExtra(EXTRA_TRIGGER_AT, triggerAtEpochMillis)
    }
    return PendingIntent.getBroadcast(
        context,
        REQUEST_FIRE,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

private fun showPendingIntent(context: Context): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    return PendingIntent.getActivity(
        context,
        REQUEST_SHOW,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

internal fun acknowledgeFeedingAlarmAsync(context: Context) {
    alarmScope.launch {
        acknowledgeFeedingAlarm(context)
    }
}
