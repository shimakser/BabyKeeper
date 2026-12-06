package by.shimakser.babykeeper.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import by.shimakser.babykeeper.MainActivity
import by.shimakser.babykeeper.data.AlertStyle
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.data.BabyKeeperState
import by.shimakser.babykeeper.data.ReminderKind
import by.shimakser.babykeeper.data.babyKeeperDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

internal const val ACTION_FIRE = "by.shimakser.babykeeper.action.FEEDING_ALARM"
internal const val ACTION_ACKNOWLEDGE = "by.shimakser.babykeeper.action.ACKNOWLEDGE_FEEDING_ALARM"
internal const val ACTION_SKIP = "by.shimakser.babykeeper.action.SKIP_REMINDER"
internal const val EXTRA_TRIGGER_AT = "trigger_at"

internal val alarmScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

private const val REQUEST_FIRE = 100
private const val REQUEST_SHOW = 101
private const val TAG = "BabyKeeperAlarm"

internal fun syncFeedingAlarm(
    context: Context,
    state: BabyKeeperState,
    nowEpochMillis: Long = System.currentTimeMillis(),
) {
    val appContext = context.applicationContext
    val kind = state.dueKind ?: ReminderKind.FEEDING
    when (val action = alarmSyncAction(state.triggerAtEpochMillis, nowEpochMillis)) {
        AlarmSyncAction.Cancel -> {
            cancelFeedingAlarm(appContext)
            FeedingAlarmRinger.stop(appContext)
        }
        is AlarmSyncAction.Schedule -> {
            FeedingAlarmRinger.stop(appContext)
            scheduleReminder(appContext, action.triggerAtEpochMillis, state.alertStyle)
        }
        is AlarmSyncAction.Ring -> {
            cancelFeedingAlarm(appContext)
            FeedingAlarmRinger.present(appContext, action.triggerAtEpochMillis, kind, state.alertStyle)
        }
    }
}

internal suspend fun answerReminder(context: Context, confirm: Boolean) {
    val appContext = context.applicationContext
    val repository = BabyKeeperRepository(appContext.babyKeeperDataStore)
    val now = System.currentTimeMillis()
    FeedingAlarmRinger.stop(appContext)
    val kind = repository.advanceReminder(now)
    if (!confirm || kind == null) return
    when (kind) {
        ReminderKind.FEEDING -> repository.markFed(now)
        ReminderKind.SLEEP_START -> repository.markAsleep(now)
        ReminderKind.WAKE -> repository.markAwake(now)
    }
}

internal fun answerReminderAsync(context: Context, confirm: Boolean) {
    alarmScope.launch {
        answerReminder(context, confirm)
    }
}

private fun scheduleReminder(context: Context, triggerAtEpochMillis: Long, style: AlertStyle) {
    val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
        Log.w(TAG, "Exact alarm permission is not granted")
        return
    }
    val fire = firePendingIntent(context, triggerAtEpochMillis)
    alarmManager.cancel(fire)
    try {
        if (style == AlertStyle.ALARM) {
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAtEpochMillis, showPendingIntent(context)),
                fire,
            )
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtEpochMillis, fire)
        }
    } catch (error: SecurityException) {
        Log.w(TAG, "Could not schedule the reminder", error)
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
