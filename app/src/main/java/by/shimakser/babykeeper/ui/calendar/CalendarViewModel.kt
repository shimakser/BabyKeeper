package by.shimakser.babykeeper.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.data.CareEvent
import by.shimakser.babykeeper.data.CareKind
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal class CalendarViewModel(
    private val repository: BabyKeeperRepository,
) : ViewModel() {
    val events: StateFlow<List<CareEvent>> = repository.events
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun fed() {
        viewModelScope.launch { repository.markFed() }
    }

    fun asleep() {
        viewModelScope.launch { repository.markAsleep() }
    }

    fun awake() {
        viewModelScope.launch { repository.markAwake() }
    }

    fun save(draft: CareEditorState) {
        viewModelScope.launch {
            if (draft.kind == CareKind.FEEDING) {
                repository.saveFeeding(draft.id, draft.startEpochMillis)
            } else {
                repository.saveSleep(draft.id, draft.startEpochMillis, draft.endEpochMillis)
            }
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.deleteEvent(id) }
    }
}
