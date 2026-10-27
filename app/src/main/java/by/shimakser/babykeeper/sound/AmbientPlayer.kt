package by.shimakser.babykeeper.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import by.shimakser.babykeeper.R
import by.shimakser.babykeeper.data.AmbientSound

internal class AmbientPlayer(
    private val context: Context,
) {
    var sound: AmbientSound? = null
        private set

    private val mainHandler = Handler(Looper.getMainLooper())
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private var volume = 0.5f
    private var ducked = false
    private var pausedByFocus = false
    private var media: MediaPlayer? = null
    private var audioManager: AudioManager? = null
    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        onFocusChange(change)
    }
    private var focusRequest: AudioFocusRequest? = null
    private var wakeLock: PowerManager.WakeLock? = null

    fun play(next: AmbientSound, level: Float) {
        volume = level.coerceIn(0f, 1f)
        if (sound != next) {
            releaseSources()
            sound = next
            requestFocus()
            val rawRes = when (next) {
                AmbientSound.RAIN -> R.raw.rain
                AmbientSound.WHITE_NOISE -> R.raw.white_noise
            }
            startMedia(rawRes)
            acquireWakeLock()
        }
        applyVolume()
        if (!pausedByFocus) {
            resumePlayback()
        }
    }

    fun release() {
        releaseSources()
        abandonFocus()
        releaseWakeLock()
        sound = null
        pausedByFocus = false
        ducked = false
    }

    private fun startMedia(rawRes: Int) {
        val player = MediaPlayer()
        media = player
        try {
            player.setAudioAttributes(attributes)
            context.resources.openRawResourceFd(rawRes).use { descriptor ->
                player.setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
            }
            player.isLooping = true
            player.prepare()
            player.setVolume(currentLevel(), currentLevel())
            if (!pausedByFocus) {
                player.start()
            }
        } catch (error: RuntimeException) {
            player.release()
            media = null
        } catch (error: java.io.IOException) {
            player.release()
            media = null
        }
    }

    private fun resumePlayback() {
        media?.let { player ->
            runCatching {
                if (!player.isPlaying) player.start()
            }
        }
    }

    private fun pausePlayback() {
        media?.let { player -> runCatching { if (player.isPlaying) player.pause() } }
    }

    private fun applyVolume() {
        val level = currentLevel()
        media?.let { player -> runCatching { player.setVolume(level, level) } }
    }

    private fun currentLevel(): Float = if (ducked) volume * DUCK_LEVEL else volume

    private fun releaseSources() {
        media?.let { player ->
            runCatching { player.stop() }
            player.release()
        }
        media = null
    }

    private fun requestFocus() {
        if (audioManager != null) return
        val manager = context.getSystemService(AudioManager::class.java) ?: return
        audioManager = manager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attributes)
                .setOnAudioFocusChangeListener(focusListener, mainHandler)
                .build()
            focusRequest = request
            manager.requestAudioFocus(request)
        } else {
            @Suppress("DEPRECATION")
            manager.requestAudioFocus(
                focusListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN,
            )
        }
    }

    private fun onFocusChange(change: Int) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { onFocusChange(change) }
            return
        }
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                ducked = false
                pausedByFocus = false
                resumePlayback()
                applyVolume()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                ducked = true
                applyVolume()
            }
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            -> {
                pausedByFocus = true
                pausePlayback()
            }
        }
    }

    private fun abandonFocus() {
        val manager = audioManager ?: return
        val request = focusRequest
        if (request != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.abandonAudioFocusRequest(request)
        } else {
            @Suppress("DEPRECATION")
            manager.abandonAudioFocus(focusListener)
        }
        focusRequest = null
        audioManager = null
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val powerManager = context.getSystemService(PowerManager::class.java) ?: return
        val lock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "BabyKeeper:ambient-sound")
        lock.setReferenceCounted(false)
        lock.acquire()
        wakeLock = lock
    }

    private fun releaseWakeLock() {
        wakeLock?.let { lock ->
            if (lock.isHeld) lock.release()
        }
        wakeLock = null
    }

    private companion object {
        const val DUCK_LEVEL = 0.2f
    }
}
