package by.shimakser.babykeeper.ui.sounds

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import by.shimakser.babykeeper.data.AmbientSound
import by.shimakser.babykeeper.data.BabyKeeperDefaults
import by.shimakser.babykeeper.data.BabyKeeperRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class SoundsUi(
    val sound: AmbientSound?,
    val volume: Float,
)

internal class SoundsViewModel(
    private val repository: BabyKeeperRepository,
) : ViewModel() {
    val ui: StateFlow<SoundsUi> = repository.state
        .map { state -> SoundsUi(state.sound, state.volume) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SoundsUi(null, BabyKeeperDefaults.volume),
        )

    fun select(sound: AmbientSound) {
        if (ui.value.sound == sound) return
        viewModelScope.launch {
            repository.setSound(sound)
        }
    }

    fun setVolume(volume: Float) {
        viewModelScope.launch {
            repository.setVolume(volume)
        }
    }

    fun stop() {
        if (ui.value.sound == null) return
        viewModelScope.launch {
            repository.setSound(null)
        }
    }
}
