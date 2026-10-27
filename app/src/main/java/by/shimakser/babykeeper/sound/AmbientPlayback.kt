package by.shimakser.babykeeper.sound

import by.shimakser.babykeeper.data.AmbientSound

internal sealed interface AmbientUpdate {
    data object Idle : AmbientUpdate

    data object Stop : AmbientUpdate

    data class Play(
        val sound: AmbientSound,
        val volume: Float,
    ) : AmbientUpdate
}

internal fun ambientUpdate(
    current: AmbientSound?,
    requested: AmbientSound?,
    volume: Float,
): AmbientUpdate = when {
    requested == null && current == null -> AmbientUpdate.Idle
    requested == null -> AmbientUpdate.Stop
    else -> AmbientUpdate.Play(requested, volume)
}
