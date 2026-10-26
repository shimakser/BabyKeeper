package by.shimakser.babykeeper.ui.settings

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import by.shimakser.babykeeper.R
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.locale.AppLanguage
import by.shimakser.babykeeper.locale.applyAppLanguage
import by.shimakser.babykeeper.locale.currentAppLanguage
import by.shimakser.babykeeper.ui.RoundIconButton
import by.shimakser.babykeeper.ui.intervalTitle
import by.shimakser.babykeeper.ui.theme.BabyKeeperTheme
import by.shimakser.babykeeper.ui.theme.BottleMint
import by.shimakser.babykeeper.ui.theme.BottleOnMint
import by.shimakser.babykeeper.ui.theme.NightBackground
import by.shimakser.babykeeper.ui.theme.NightControl
import by.shimakser.babykeeper.ui.theme.NightOnBackground
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

@Composable
fun SettingsRoute(
    repository: BabyKeeperRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: SettingsViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                SettingsViewModel(repository)
            }
        },
    )
    val editor by viewModel.editor.collectAsStateWithLifecycle()
    val timerRunning by viewModel.timerRunning.collectAsStateWithLifecycle()
    SettingsScreen(
        state = editor,
        timerRunning = timerRunning,
        onBack = onBack,
        onDecreaseHours = viewModel::decreaseHours,
        onIncreaseHours = viewModel::increaseHours,
        onDecreaseMinutes = viewModel::decreaseMinutes,
        onIncreaseMinutes = viewModel::increaseMinutes,
        onToggleTimer = { viewModel.setTimerRunning(timerRunning != true) },
        onSave = { viewModel.save(onBack) },
        modifier = modifier,
    )
}

@Composable
internal fun SettingsScreen(
    state: SettingsEditorState,
    timerRunning: Boolean?,
    onBack: () -> Unit,
    onDecreaseHours: () -> Unit,
    onIncreaseHours: () -> Unit,
    onDecreaseMinutes: () -> Unit,
    onIncreaseMinutes: () -> Unit,
    onToggleTimer: () -> Unit,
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
                    text = stringResource(R.string.screen_settings),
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
                Text(
                    text = stringResource(R.string.settings_interval),
                    style = MaterialTheme.typography.titleMedium,
                    color = NightOnBackground.copy(alpha = 0.72f),
                )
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
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onToggleTimer,
                    enabled = state.ready && timerRunning != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NightControl,
                        contentColor = NightOnBackground,
                    ),
                ) {
                    Text(
                        stringResource(
                            if (timerRunning == true) R.string.timer_stop else R.string.timer_start,
                        ),
                    )
                }
                Spacer(modifier = Modifier.height(28.dp))
                LanguageSection()
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onSave,
                enabled = state.ready,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BottleMint,
                    contentColor = BottleOnMint,
                ),
            ) {
                Text(stringResource(R.string.settings_save))
            }
        }
    }
}

@Composable
private fun LanguageSection() {
    val selected = currentAppLanguage()
    Text(
        text = stringResource(R.string.settings_language),
        style = MaterialTheme.typography.titleMedium,
        color = NightOnBackground.copy(alpha = 0.72f),
    )
    Spacer(modifier = Modifier.height(12.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(NightControl)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        LanguageOption(
            label = stringResource(R.string.settings_language_system),
            selected = selected == AppLanguage.System,
            onClick = { applyAppLanguage(AppLanguage.System) },
        )
        LanguageOption(
            label = stringResource(R.string.settings_language_russian),
            selected = selected == AppLanguage.Russian,
            onClick = { applyAppLanguage(AppLanguage.Russian) },
        )
        LanguageOption(
            label = stringResource(R.string.settings_language_english),
            selected = selected == AppLanguage.English,
            onClick = { applyAppLanguage(AppLanguage.English) },
        )
    }
}

@Composable
private fun LanguageOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) BottleMint else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        color = if (selected) BottleOnMint else NightOnBackground,
        style = MaterialTheme.typography.titleMedium,
    )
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

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    BabyKeeperTheme {
        SettingsScreen(
            state = IntervalSelection(hours = 2, minutes = 30).toEditorState(ready = true),
            timerRunning = true,
            onBack = {},
            onDecreaseHours = {},
            onIncreaseHours = {},
            onDecreaseMinutes = {},
            onIncreaseMinutes = {},
            onToggleTimer = {},
            onSave = {},
        )
    }
}
