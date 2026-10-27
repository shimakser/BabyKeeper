package by.shimakser.babykeeper.sound

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import by.shimakser.babykeeper.MainActivity
import by.shimakser.babykeeper.R
import by.shimakser.babykeeper.data.AmbientSound
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.data.babyKeeperDataStore
import by.shimakser.babykeeper.locale.withAppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal const val ACTION_STOP_AMBIENT = "by.shimakser.babykeeper.action.STOP_AMBIENT"

internal val soundScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

class AmbientSoundService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var player: AmbientPlayer
    private var playback: Job? = null
    private var startToken = 0

    override fun onCreate() {
        super.onCreate()
        player = AmbientPlayer(applicationContext)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startToken = startId
        if (!promote(notification(player.sound))) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (playback?.isActive != true) {
            playback = serviceScope.launch {
                observe()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        playback?.cancel()
        if (::player.isInitialized) {
            player.release()
        }
        super.onDestroy()
    }

    private suspend fun observe() {
        BabyKeeperRepository(babyKeeperDataStore).state
            .map { state -> state.sound to state.volume }
            .distinctUntilChanged()
            .collect { (sound, volume) ->
                when (val update = ambientUpdate(player.sound, sound, volume)) {
                    AmbientUpdate.Idle -> Unit
                    AmbientUpdate.Stop -> {
                        val token = startToken
                        player.release()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf(token)
                    }
                    is AmbientUpdate.Play -> {
                        val changed = player.sound != update.sound
                        player.play(update.sound, update.volume)
                        if (changed) {
                            promote(notification(update.sound))
                        }
                    }
                }
            }
    }

    private fun promote(notification: Notification): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        true
    } catch (error: IllegalStateException) {
        Log.w(TAG, "Could not keep the sound in the foreground", error)
        false
    } catch (error: SecurityException) {
        Log.w(TAG, "Could not post the sound notification", error)
        false
    }

    private fun notification(sound: AmbientSound?): Notification {
        val localized = withAppLanguage()
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager != null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                localized.getString(R.string.sound_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                setSound(null, null)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
        val title = sound?.let { localized.getString(it.titleRes()) }
            ?: localized.getString(R.string.screen_sounds)
        val open = PendingIntent.getActivity(
            this,
            REQUEST_OPEN,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getBroadcast(
            this,
            REQUEST_STOP,
            Intent(this, AmbientStopReceiver::class.java).setAction(ACTION_STOP_AMBIENT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setContentTitle(title)
            .setContentText(localized.getString(R.string.screen_sounds))
            .setOngoing(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(open)
            .addAction(0, localized.getString(R.string.timer_stop), stop)
            .build()
    }

    companion object {
        private const val TAG = "BabyKeeperSound"
        private const val CHANNEL_ID = "ambient_sound"
        private const val NOTIFICATION_ID = 43
        private const val REQUEST_OPEN = 201
        private const val REQUEST_STOP = 202

        fun start(context: Context) {
            val intent = Intent(context.applicationContext, AmbientSoundService::class.java)
            try {
                ContextCompat.startForegroundService(context.applicationContext, intent)
            } catch (error: IllegalStateException) {
                Log.w(TAG, "Ambient sound will start when the app is open", error)
            } catch (error: SecurityException) {
                Log.w(TAG, "Could not start ambient sound", error)
            }
        }
    }
}

internal fun AmbientSound.titleRes(): Int = when (this) {
    AmbientSound.RAIN -> R.string.sound_rain
    AmbientSound.WHITE_NOISE -> R.string.sound_white_noise
}
