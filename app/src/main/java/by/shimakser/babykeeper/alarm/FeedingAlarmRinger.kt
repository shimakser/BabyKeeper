package by.shimakser.babykeeper.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import by.shimakser.babykeeper.R
import by.shimakser.babykeeper.data.AlertStyle
import by.shimakser.babykeeper.data.ReminderKind
import by.shimakser.babykeeper.locale.withAppLanguage

private const val ALARM_CHANNEL_ID = "feeding_alarm"
private const val APP_CHANNEL_ID = "care_notification"
private const val NOTIFICATION_ID = 42
private const val REQUEST_OPEN = 103
private const val REQUEST_CONFIRM = 104
private const val REQUEST_SKIP = 105
private const val MAX_RING_MS = 10 * 60 * 1000L

internal object FeedingAlarmRinger {
    private val lock = Any()
    private var player: MediaPlayer? = null
    private var ringingTriggerAt: Long? = null
    private var vibrator: Vibrator? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var wakeLock: PowerManager.WakeLock? = null

    var activityVisible: Boolean = false

    fun present(
        context: Context,
        triggerAtEpochMillis: Long,
        kind: ReminderKind,
        style: AlertStyle,
    ) {
        if (style == AlertStyle.NOTIFICATION) {
            showAppNotification(context, kind)
        } else {
            start(context, triggerAtEpochMillis, kind)
        }
    }

    fun start(context: Context, triggerAtEpochMillis: Long, kind: ReminderKind) {
        val appContext = context.applicationContext
        synchronized(lock) {
            val alreadyPlaying = ringingTriggerAt == triggerAtEpochMillis && player?.isPlaying == true
            if (!alreadyPlaying) {
                releasePlayerLocked()
                ringingTriggerAt = triggerAtEpochMillis
                acquireWakeLock(appContext)
                player = createPlayer(appContext)
                vibrate(appContext)
            }
        }
        notify(appContext, kind, fullScreen = true)
        if (!activityVisible) {
            appContext.startActivity(alarmActivityIntent(appContext))
        }
    }

    fun showAppNotification(context: Context, kind: ReminderKind) {
        val appContext = context.applicationContext
        synchronized(lock) {
            releasePlayerLocked()
            ringingTriggerAt = null
        }
        notify(appContext, kind, fullScreen = false)
    }

    fun stop(context: Context) {
        synchronized(lock) {
            releasePlayerLocked()
            ringingTriggerAt = null
        }
        val manager = context.applicationContext.getSystemService(NotificationManager::class.java)
        manager?.cancel(NOTIFICATION_ID)
    }

    private fun releasePlayerLocked() {
        player?.run {
            runCatching { stop() }
            release()
        }
        player = null
        vibrator?.cancel()
        vibrator = null
        val request = focusRequest
        if (request != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioManager?.abandonAudioFocusRequest(request)
        }
        focusRequest = null
        audioManager = null
        wakeLock?.let { lock ->
            if (lock.isHeld) lock.release()
        }
        wakeLock = null
    }

    private fun acquireWakeLock(context: Context) {
        val powerManager = context.getSystemService(PowerManager::class.java) ?: return
        val lock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "BabyKeeper:feeding-alarm")
        lock.setReferenceCounted(false)
        lock.acquire(MAX_RING_MS)
        wakeLock = lock
    }

    private fun createPlayer(context: Context): MediaPlayer? {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: return null
        val attributes = alarmAttributes()
        return try {
            requestAudioFocus(context, attributes)
            MediaPlayer().apply {
                setAudioAttributes(attributes)
                setDataSource(context, uri)
                isLooping = true
                prepare()
                start()
            }
        } catch (error: RuntimeException) {
            null
        } catch (error: java.io.IOException) {
            null
        }
    }

    private fun requestAudioFocus(context: Context, attributes: AudioAttributes) {
        val manager = context.getSystemService(AudioManager::class.java) ?: return
        audioManager = manager
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            .setAudioAttributes(attributes)
            .build()
        focusRequest = request
        manager.requestAudioFocus(request)
    }

    private fun vibrate(context: Context) {
        val deviceVibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        } ?: return
        vibrator = deviceVibrator
        val pattern = longArrayOf(0, 400, 400, 400, 800)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            deviceVibrator.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            deviceVibrator.vibrate(pattern, 0)
        }
    }

    private fun notify(context: Context, kind: ReminderKind, fullScreen: Boolean) {
        val localized = context.withAppLanguage()
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channelId = if (fullScreen) ALARM_CHANNEL_ID else APP_CHANNEL_ID
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = if (fullScreen) {
                NotificationChannel(
                    ALARM_CHANNEL_ID,
                    localized.getString(R.string.alarm_channel_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = localized.getString(R.string.alarm_title)
                    setSound(null, null)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }
            } else {
                NotificationChannel(
                    APP_CHANNEL_ID,
                    localized.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }
            }
            manager.createNotificationChannel(channel)
        }
        val open = PendingIntent.getActivity(
            context,
            REQUEST_OPEN,
            alarmActivityIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title = localized.getString(reminderTitleRes(kind))
        val confirm = localized.getString(reminderConfirmRes(kind))
        val skip = localized.getString(R.string.alarm_skip)
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(
                if (fullScreen) {
                    android.R.drawable.ic_lock_idle_alarm
                } else {
                    android.R.drawable.ic_popup_reminder
                },
            )
            .setContentTitle(title)
            .setContentText(confirm)
            .setCategory(
                if (fullScreen) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER,
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(open)
            .addAction(0, skip, actionPendingIntent(context, ACTION_SKIP, REQUEST_SKIP))
            .addAction(0, confirm, actionPendingIntent(context, ACTION_ACKNOWLEDGE, REQUEST_CONFIRM))
            .apply {
                if (fullScreen) setFullScreenIntent(open, true)
            }
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }
}

private fun actionPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent =
    PendingIntent.getBroadcast(
        context,
        requestCode,
        Intent(context, FeedingAlarmReceiver::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

private fun alarmAttributes(): AudioAttributes =
    AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

internal fun alarmActivityIntent(context: Context): Intent =
    Intent(context, AlarmActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
