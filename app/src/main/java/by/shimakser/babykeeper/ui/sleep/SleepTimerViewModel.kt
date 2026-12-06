package by.shimakser.babykeeper.ui.sleep

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.data.SleepPeriod
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class SleepEditorState(
    val ready: Boolean,
    val periods: List<SleepPeriod>,
)

internal class SleepTimerViewModel(
    private val repository: BabyKeeperRepository,
) : ViewModel() {
    private val periods = MutableStateFlow<List<SleepPeriod>>(emptyList())
    private val ready = MutableStateFlow(false)
    private var saving = false

    internal val editor: StateFlow<SleepEditorState> = combine(periods, ready) { current, isReady ->
        SleepEditorState(ready = isReady, periods = current)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SleepEditorState(ready = false, periods = emptyList()),
    )

    internal val enabled: StateFlow<Boolean?> = repository.state
        .map { state -> state.sleepEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    init {
        viewModelScope.launch {
            periods.value = repository.state.first().sleepPeriods
            ready.value = true
        }
    }

    fun addPeriod() {
        if (!ready.value) return
        periods.update { current ->
            val next = if (current.isEmpty()) {
                SleepPeriod(bedMinute = 22 * 60, wakeMinute = 7 * 60)
            } else {
                SleepPeriod(bedMinute = 13 * 60, wakeMinute = 15 * 60)
            }
            current + next
        }
    }

    fun updateBed(index: Int, minute: Int) = updatePeriod(index) { period ->
        period.copy(bedMinute = minute.coerceIn(0, LAST_MINUTE))
    }

    fun updateWake(index: Int, minute: Int) = updatePeriod(index) { period ->
        period.copy(wakeMinute = minute.coerceIn(0, LAST_MINUTE))
    }

    fun removePeriod(index: Int) {
        if (!ready.value) return
        periods.update { current -> current.filterIndexed { itemIndex, _ -> itemIndex != index } }
    }

    fun setEnabled(running: Boolean) {
        viewModelScope.launch {
            repository.setSleepEnabled(running)
        }
    }

    fun save() {
        if (!ready.value || saving) return
        saving = true
        viewModelScope.launch {
            try {
                repository.saveSleepPeriods(periods.value)
            } finally {
                saving = false
            }
        }
    }

    private fun updatePeriod(index: Int, transform: (SleepPeriod) -> SleepPeriod) {
        if (!ready.value) return
        periods.update { current ->
            current.mapIndexed { itemIndex, period ->
                if (itemIndex == index) transform(period) else period
            }
        }
    }

    private companion object {
        const val LAST_MINUTE = 23 * 60 + 59
    }
}
