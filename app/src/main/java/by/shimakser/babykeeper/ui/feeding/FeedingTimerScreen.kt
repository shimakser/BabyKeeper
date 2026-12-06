package by.shimakser.babykeeper.ui.feeding

import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import by.shimakser.babykeeper.R
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.data.FeedingMode
import by.shimakser.babykeeper.data.formatMinuteOfDay
import by.shimakser.babykeeper.ui.RoundIconButton
import by.shimakser.babykeeper.ui.intervalTitle
import by.shimakser.babykeeper.ui.theme.BottleMint
import by.shimakser.babykeeper.ui.theme.BottleOnMint
import by.shimakser.babykeeper.ui.theme.NightBackground
import by.shimakser.babykeeper.ui.theme.NightControl
import by.shimakser.babykeeper.ui.theme.NightOnBackground
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

@Composable
fun FeedingTimerRoute(
    repository: BabyKeeperRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: FeedingTimerViewModel = viewModel(
        factory = viewModelFactory {
            initializer { FeedingTimerViewModel(repository) }
        },
    )
    val editor by viewModel.editor.collectAsStateWithLifecycle()
    val enabled by viewModel.enabled.collectAsStateWithLifecycle()
    val context = LocalContext.current
    FeedingTimerScreen(
        state = editor,
        enabled = enabled,
        onBack = onBack,
        onMode = viewModel::setMode,
        onDecreaseHours = viewModel::decreaseHours,
        onIncreaseHours = viewModel::increaseHours,
        onDecreaseMinutes = viewModel::decreaseMinutes,
        onIncreaseMinutes = viewModel::increaseMinutes,
        onAddMeal = {
            showTimePicker(context, initialMinute = editor.meals.lastOrNull() ?: (8 * 60)) { minute ->
                viewModel.addMeal(minute)
            }
        },
        onMealClick = { minute ->
            showTimePicker(context, initialMinute = minute) { picked ->
                viewModel.replaceMeal(minute, picked)
            }
        },
        onRemoveMeal = viewModel::removeMeal,
        onToggle = { viewModel.setEnabled(enabled != true) },
        onSave = viewModel::save,
        modifier = modifier,
    )
}

@Composable
internal fun FeedingTimerScreen(
    state: FeedingEditorState,
    enabled: Boolean?,
    onBack: () -> Unit,
    onMode: (FeedingMode) -> Unit,
    onDecreaseHours: () -> Unit,
    onIncreaseHours: () -> Unit,
    onDecreaseMinutes: () -> Unit,
    onIncreaseMinutes: () -> Unit,
    onAddMeal: () -> Unit,
    onMealClick: (Int) -> Unit,
    onRemoveMeal: (Int) -> Unit,
    onToggle: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = NightBackground,
        contentColor = NightOnBackground,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onBack,
                )
                Text(
                    text = stringResource(R.string.screen_feeding),
                    modifier = Modifier.padding(start = 16.dp),
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            Spacer(modifier = Modifier.height(28.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                ModePicker(selected = state.mode, enabled = state.ready, onMode = onMode)
                Spacer(modifier = Modifier.height(24.dp))
                if (state.mode == FeedingMode.INTERVAL) {
                    val loadingLabel = stringResource(R.string.timer_interval_loading)
                    val formattedLabel = intervalTitle(state.hours.hours + state.minutes.minutes)
                    Text(
                        text = if (state.ready) formattedLabel else loadingLabel,
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    StepperRow(
                        label = stringResource(R.string.settings_hours),
                        value = state.hours,
                        canDecrease = state.ready && state.canDecreaseHours,
                        canIncrease = state.ready && state.canIncreaseHours,
                        onDecrease = onDecreaseHours,
                        onIncrease = onIncreaseHours,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    StepperRow(
                        label = stringResource(R.string.settings_minutes),
                        value = state.minutes,
                        canDecrease = state.ready && state.canDecreaseMinutes,
                        canIncrease = state.ready && state.canIncreaseMinutes,
                        onDecrease = onDecreaseMinutes,
                        onIncrease = onIncreaseMinutes,
                    )
                } else {
                    if (state.meals.isEmpty()) {
                        Text(
                            text = stringResource(R.string.feeding_schedule_empty),
                            color = NightOnBackground.copy(alpha = 0.72f),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    state.meals.forEach { minute ->
                        MealRow(
                            minute = minute,
                            onClick = { onMealClick(minute) },
                            onRemove = { onRemoveMeal(minute) },
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    WideButton(
                        text = stringResource(R.string.feeding_add_time),
                        enabled = state.ready,
                        container = NightControl,
                        content = NightOnBackground,
                        onClick = onAddMeal,
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                WideButton(
                    text = stringResource(if (enabled == true) R.string.timer_stop else R.string.timer_start),
                    enabled = state.ready && enabled != null,
                    container = NightControl,
                    content = NightOnBackground,
                    onClick = onToggle,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            WideButton(
                text = stringResource(R.string.settings_save),
                enabled = state.ready,
                container = BottleMint,
                content = BottleOnMint,
                onClick = onSave,
            )
        }
    }
}

@Composable
private fun ModePicker(
    selected: FeedingMode,
    enabled: Boolean,
    onMode: (FeedingMode) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(NightControl)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ModeOption(
            label = stringResource(R.string.feeding_mode_interval),
            selected = selected == FeedingMode.INTERVAL,
            enabled = enabled,
            onClick = { onMode(FeedingMode.INTERVAL) },
        )
        ModeOption(
            label = stringResource(R.string.feeding_mode_schedule),
            selected = selected == FeedingMode.SCHEDULE,
            enabled = enabled,
            onClick = { onMode(FeedingMode.SCHEDULE) },
        )
    }
}

@Composable
private fun ModeOption(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) BottleMint else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        color = if (selected) BottleOnMint else NightOnBackground,
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun MealRow(
    minute: Int,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(NightControl)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = formatMinuteOfDay(minute),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.headlineSmall,
        )
        RoundIconButton(
            icon = Icons.Filled.Close,
            contentDescription = stringResource(R.string.calendar_delete),
            onClick = onRemove,
        )
    }
}

@Composable
private fun WideButton(
    text: String,
    enabled: Boolean,
    container: Color,
    content: Color,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
        ),
    ) {
        Text(text)
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(NightControl)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
            style = MaterialTheme.typography.titleMedium,
        )
        RoundIconButton(
            icon = Icons.Filled.Remove,
            contentDescription = stringResource(R.string.action_decrease),
            onClick = onDecrease,
            enabled = canDecrease,
        )
        Text(
            text = value.toString(),
            modifier = Modifier.width(48.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineSmall,
        )
        RoundIconButton(
            icon = Icons.Filled.Add,
            contentDescription = stringResource(R.string.action_increase),
            onClick = onIncrease,
            enabled = canIncrease,
        )
    }
}

private fun showTimePicker(
    context: android.content.Context,
    initialMinute: Int,
    onPicked: (Int) -> Unit,
) {
    TimePickerDialog(
        context,
        { _, hour, minute -> onPicked(hour * 60 + minute) },
        initialMinute / 60,
        initialMinute % 60,
        DateFormat.is24HourFormat(context),
    ).show()
}
