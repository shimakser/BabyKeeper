package by.shimakser.babykeeper.ui.feeding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.data.FeedingMode
import by.shimakser.babykeeper.ui.settings.IntervalSelection
import by.shimakser.babykeeper.ui.settings.selectionFrom
import by.shimakser.babykeeper.ui.settings.shiftHours
import by.shimakser.babykeeper.ui.settings.shiftMinutes
import by.shimakser.babykeeper.ui.settings.toDuration
import by.shimakser.babykeeper.ui.settings.toEditorState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class FeedingEditorState(
    val ready: Boolean,
    val mode: FeedingMode,
    val hours: Int,
    val minutes: Int,
    val canDecreaseHours: Boolean,
    val canIncreaseHours: Boolean,
    val canDecreaseMinutes: Boolean,
    val canIncreaseMinutes: Boolean,
    val meals: List<Int>,
)

internal class FeedingTimerViewModel(
    private val repository: BabyKeeperRepository,
) : ViewModel() {
    private val selection = MutableStateFlow(IntervalSelection(hours = 2, minutes = 0))
    private val mode = MutableStateFlow(FeedingMode.INTERVAL)
    private val meals = MutableStateFlow<List<Int>>(emptyList())
    private val ready = MutableStateFlow(false)
    private var saving = false

    internal val editor: StateFlow<FeedingEditorState> = combine(
        selection,
        mode,
        meals,
        ready,
    ) { current, selectedMode, mealTimes, isReady ->
        val stepper = current.toEditorState(isReady)
        FeedingEditorState(
            ready = isReady,
            mode = selectedMode,
            hours = stepper.hours,
            minutes = stepper.minutes,
            canDecreaseHours = stepper.canDecreaseHours,
            canIncreaseHours = stepper.canIncreaseHours,
            canDecreaseMinutes = stepper.canDecreaseMinutes,
            canIncreaseMinutes = stepper.canIncreaseMinutes,
            meals = mealTimes,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FeedingEditorState(
            ready = false,
            mode = FeedingMode.INTERVAL,
            hours = 2,
            minutes = 0,
            canDecreaseHours = true,
            canIncreaseHours = true,
            canDecreaseMinutes = true,
            canIncreaseMinutes = true,
            meals = emptyList(),
        ),
    )

    internal val enabled: StateFlow<Boolean?> = repository.state
        .map { state -> state.timerEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    init {
        viewModelScope.launch {
            val state = repository.state.first()
            selection.value = selectionFrom(state.interval)
            mode.value = state.feedingMode
            meals.value = state.mealMinutes
            ready.value = true
        }
    }

    fun decreaseHours() = updateSelection { it.shiftHours(-1) }

    fun increaseHours() = updateSelection { it.shiftHours(1) }

    fun decreaseMinutes() = updateSelection { it.shiftMinutes(-1) }

    fun increaseMinutes() = updateSelection { it.shiftMinutes(1) }

    fun setMode(selected: FeedingMode) {
        if (!ready.value) return
        mode.value = selected
    }

    fun addMeal(minute: Int) {
        if (!ready.value) return
        meals.update { current -> (current + minute.coerceIn(0, LAST_MINUTE)).distinct().sorted() }
    }

    fun replaceMeal(previous: Int, minute: Int) {
        if (!ready.value) return
        meals.update { current ->
            current.map { stored -> if (stored == previous) minute.coerceIn(0, LAST_MINUTE) else stored }
                .distinct()
                .sorted()
        }
    }

    fun removeMeal(minute: Int) {
        if (!ready.value) return
        meals.update { current -> current.filter { stored -> stored != minute } }
    }

    fun setEnabled(running: Boolean) {
        viewModelScope.launch {
            repository.setFeedingEnabled(running)
        }
    }

    fun save() {
        if (!ready.value || saving) return
        saving = true
        viewModelScope.launch {
            try {
                repository.saveFeedingSetup(
                    mode = mode.value,
                    interval = selection.value.toDuration(),
                    mealMinutes = meals.value,
                )
            } finally {
                saving = false
            }
        }
    }

    private fun updateSelection(transform: (IntervalSelection) -> IntervalSelection) {
        if (!ready.value) return
        selection.update(transform)
    }

    private companion object {
        const val LAST_MINUTE = 23 * 60 + 59
    }
}
