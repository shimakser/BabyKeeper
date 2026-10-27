package by.shimakser.babykeeper.sound

import by.shimakser.babykeeper.data.AmbientSound
import org.junit.Assert.assertEquals
import org.junit.Test

class AmbientPlaybackTest {
    @Test
    fun stoppedPlayerStaysIdleUntilASoundIsChosen() {
        assertEquals(AmbientUpdate.Idle, ambientUpdate(null, null, 0.5f))
    }

    @Test
    fun choosingASoundStartsItAndSwitchingReplacesIt() {
        val started = ambientUpdate(null, AmbientSound.RAIN, 0.4f)
        val switched = ambientUpdate(AmbientSound.RAIN, AmbientSound.WHITE_NOISE, 0.4f)

        assertEquals(AmbientUpdate.Play(AmbientSound.RAIN, 0.4f), started)
        assertEquals(AmbientUpdate.Play(AmbientSound.WHITE_NOISE, 0.4f), switched)
    }

    @Test
    fun sameSoundOnlyKeepsTheLatestVolume() {
        assertEquals(
            AmbientUpdate.Play(AmbientSound.RAIN, 0.2f),
            ambientUpdate(AmbientSound.RAIN, AmbientSound.RAIN, 0.2f),
        )
    }

    @Test
    fun clearingTheSoundStopsPlayback() {
        assertEquals(AmbientUpdate.Stop, ambientUpdate(AmbientSound.RAIN, null, 0.5f))
    }
}
