package by.shimakser.babykeeper.ui.nightlight

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import by.shimakser.babykeeper.data.BabyKeeperDefaults
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.data.storedNightBrightness
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal class NightLightViewModel(
    private val repository: BabyKeeperRepository,
) : ViewModel() {
    var hue by mutableStateOf(hueFromArgb(BabyKeeperDefaults.nightColorArgb))
        private set
    var brightness by mutableStateOf(BabyKeeperDefaults.nightBrightness)
        private set
    var lit by mutableStateOf(false)
        private set
    var ready by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            val state = repository.state.first()
            hue = hueFromArgb(state.nightColorArgb)
            brightness = storedNightBrightness(state.nightBrightness)
            ready = true
        }
    }

    fun onHue(value: Float) {
        if (!ready) return
        hue = value.mod(360f)
    }

    fun onBrightness(value: Float) {
        if (!ready) return
        brightness = storedNightBrightness(value)
    }

    fun start() {
        if (!ready || lit) return
        val color = argbFromHue(hue)
        val level = storedNightBrightness(brightness)
        lit = true
        viewModelScope.launch {
            repository.setNightLight(color, level)
        }
    }

    fun turnOff() {
        lit = false
    }
}
