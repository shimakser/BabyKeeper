package by.shimakser.babykeeper.data

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

enum class AmbientSound {
    RAIN,
    DROPS,
    WHITE_NOISE,
    ;

    companion object {
        fun fromStored(name: String?): AmbientSound? =
            entries.firstOrNull { it.name == name }
    }
}

object BabyKeeperDefaults {
    val interval: Duration = 2.hours
    val minimumInterval: Duration = 1.minutes
    const val volume: Float = 0.5f
    val nightColorArgb: Int = 0xFFFFCC80.toInt()
    const val nightBrightness: Float = 0.2f
    const val minNightBrightness: Float = 0.01f
}

data class BabyKeeperState(
    val interval: Duration = BabyKeeperDefaults.interval,
    val timerEnabled: Boolean = true,
    val triggerAtEpochMillis: Long? = null,
    val sound: AmbientSound? = null,
    val volume: Float = BabyKeeperDefaults.volume,
    val nightColorArgb: Int = BabyKeeperDefaults.nightColorArgb,
    val nightBrightness: Float = BabyKeeperDefaults.nightBrightness,
)

internal fun babyKeeperStateFromStored(
    intervalMillis: Long?,
    timerEnabled: Boolean?,
    triggerAtEpochMillis: Long?,
    soundName: String?,
    volume: Float?,
    nightColorArgb: Int?,
    nightBrightness: Float?,
): BabyKeeperState = BabyKeeperState(
    interval = storedInterval(intervalMillis),
    timerEnabled = timerEnabled ?: true,
    triggerAtEpochMillis = triggerAtEpochMillis,
    sound = AmbientSound.fromStored(soundName),
    volume = sanitizeFraction(volume, BabyKeeperDefaults.volume),
    nightColorArgb = nightColorArgb ?: BabyKeeperDefaults.nightColorArgb,
    nightBrightness = storedNightBrightness(nightBrightness),
)

internal fun storedInterval(millis: Long?): Duration {
    val duration = millis?.milliseconds ?: return BabyKeeperDefaults.interval
    return duration.coerceAtLeast(BabyKeeperDefaults.minimumInterval)
}

internal fun storedNightBrightness(value: Float?): Float {
    val fraction = sanitizeFraction(value, BabyKeeperDefaults.nightBrightness)
    return fraction.coerceIn(BabyKeeperDefaults.minNightBrightness, 1f)
}

internal fun sanitizeFraction(value: Float?, fallback: Float): Float {
    if (value == null || value.isNaN()) return fallback
    return value.coerceIn(0f, 1f)
}
