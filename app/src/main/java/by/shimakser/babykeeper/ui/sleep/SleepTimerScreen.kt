package by.shimakser.babykeeper.ui.sleep

import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import by.shimakser.babykeeper.R
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.data.SleepPeriod
import by.shimakser.babykeeper.data.formatMinuteOfDay
import by.shimakser.babykeeper.ui.RoundIconButton
import by.shimakser.babykeeper.ui.theme.BottleMint
import by.shimakser.babykeeper.ui.theme.BottleOnMint
import by.shimakser.babykeeper.ui.theme.NightBackground
import by.shimakser.babykeeper.ui.theme.NightControl
import by.shimakser.babykeeper.ui.theme.NightOnBackground

@Composable
fun SleepTimerRoute(
    repository: BabyKeeperRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: SleepTimerViewModel = viewModel(
        factory = viewModelFactory {
            initializer { SleepTimerViewModel(repository) }
        },
    )
    val editor by viewModel.editor.collectAsStateWithLifecycle()
    val enabled by viewModel.enabled.collectAsStateWithLifecycle()
    val context = LocalContext.current
    SleepTimerScreen(
        state = editor,
        enabled = enabled,
        onBack = onBack,
        onAddPeriod = viewModel::addPeriod,
        onBedClick = { index, minute ->
            showTimePicker(context, minute) { picked -> viewModel.updateBed(index, picked) }
        },
        onWakeClick = { index, minute ->
            showTimePicker(context, minute) { picked -> viewModel.updateWake(index, picked) }
        },
        onRemove = viewModel::removePeriod,
        onToggle = { viewModel.setEnabled(enabled != true) },
        onSave = viewModel::save,
        modifier = modifier,
    )
}

@Composable
internal fun SleepTimerScreen(
    state: SleepEditorState,
    enabled: Boolean?,
    onBack: () -> Unit,
    onAddPeriod: () -> Unit,
    onBedClick: (Int, Int) -> Unit,
    onWakeClick: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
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
                    text = stringResource(R.string.screen_sleep),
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
                if (state.periods.isEmpty()) {
                    Text(
                        text = stringResource(R.string.sleep_empty),
                        color = NightOnBackground.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                state.periods.forEachIndexed { index, period ->
                    PeriodCard(
                        period = period,
                        onBedClick = { onBedClick(index, period.bedMinute) },
                        onWakeClick = { onWakeClick(index, period.wakeMinute) },
                        onRemove = { onRemove(index) },
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                WideButton(
                    text = stringResource(R.string.sleep_add_period),
                    enabled = state.ready,
                    container = NightControl,
                    content = NightOnBackground,
                    onClick = onAddPeriod,
                )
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
private fun PeriodCard(
    period: SleepPeriod,
    onBedClick: () -> Unit,
    onWakeClick: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(NightControl)
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Spacer(modifier = Modifier.weight(1f))
            RoundIconButton(
                icon = Icons.Filled.Close,
                contentDescription = stringResource(R.string.calendar_delete),
                onClick = onRemove,
            )
        }
        TimeLine(
            label = stringResource(R.string.sleep_bed),
            minute = period.bedMinute,
            onClick = onBedClick,
        )
        TimeLine(
            label = stringResource(R.string.sleep_wake),
            minute = period.wakeMinute,
            onClick = onWakeClick,
        )
    }
}

@Composable
private fun TimeLine(
    label: String,
    minute: Int,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = formatMinuteOfDay(minute),
            style = MaterialTheme.typography.headlineSmall,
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
