package by.shimakser.babykeeper.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.data.BabyKeeperState
import by.shimakser.babykeeper.timer.HomeTimerUi
import by.shimakser.babykeeper.timer.toHomeTimerUi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: BabyKeeperRepository,
) : ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val ui: StateFlow<HomeTimerUi?> = repository.state
        .flatMapLatest(::ticker)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    init {
        viewModelScope.launch {
            repository.ensureReminders()
        }
    }

    private fun ticker(state: BabyKeeperState) = flow {
        while (true) {
            val now = System.currentTimeMillis()
            val ui = state.toHomeTimerUi(now)
            emit(ui)
            if (!ui.running || state.triggerAtEpochMillis == null) return@flow
            val waitMillis = 1_000 - (now % 1_000)
            delay(waitMillis)
        }
    }
}
