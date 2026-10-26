package by.shimakser.babykeeper.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import by.shimakser.babykeeper.data.BabyKeeperRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class SettingsViewModel(
    private val repository: BabyKeeperRepository,
) : ViewModel() {
    private val selection = MutableStateFlow(IntervalSelection(hours = 2, minutes = 0))
    private val ready = MutableStateFlow(false)
    private var saving = false

    internal val editor: StateFlow<SettingsEditorState> = combine(selection, ready) { current, isReady ->
        current.toEditorState(isReady)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = selection.value.toEditorState(ready = false),
    )

    internal val timerRunning: StateFlow<Boolean?> = repository.state
        .map { state -> state.timerEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    init {
        viewModelScope.launch {
            selection.value = selectionFrom(repository.state.first().interval)
            ready.value = true
        }
    }

    fun decreaseHours() = updateSelection { it.shiftHours(-1) }

    fun increaseHours() = updateSelection { it.shiftHours(1) }

    fun decreaseMinutes() = updateSelection { it.shiftMinutes(-1) }

    fun increaseMinutes() = updateSelection { it.shiftMinutes(1) }

    fun setTimerRunning(running: Boolean) {
        viewModelScope.launch {
            if (running) {
                repository.startTimer()
            } else {
                repository.stopTimer()
            }
        }
    }

    fun save(onSaved: () -> Unit) {
        if (!ready.value || saving) return
        saving = true
        viewModelScope.launch {
            repository.setIntervalAndRestart(selection.value.toDuration())
            onSaved()
        }
    }

    private fun updateSelection(transform: (IntervalSelection) -> IntervalSelection) {
        if (!ready.value) return
        selection.update(transform)
    }
}
