package by.shimakser.babykeeper.ui.sounds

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import by.shimakser.babykeeper.R
import by.shimakser.babykeeper.data.AmbientSound
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.sound.titleRes
import by.shimakser.babykeeper.ui.RoundIconButton
import by.shimakser.babykeeper.ui.theme.BabyKeeperTheme
import by.shimakser.babykeeper.ui.theme.BottleMint
import by.shimakser.babykeeper.ui.theme.BottleOnMint
import by.shimakser.babykeeper.ui.theme.NightBackground
import by.shimakser.babykeeper.ui.theme.NightControl
import by.shimakser.babykeeper.ui.theme.NightOnBackground
import kotlin.math.roundToInt

@Composable
fun SoundsRoute(
    repository: BabyKeeperRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: SoundsViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                SoundsViewModel(repository)
            }
        },
    )
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    SoundsScreen(
        sound = ui.sound,
        volume = ui.volume,
        onSelect = viewModel::select,
        onVolume = viewModel::setVolume,
        onStop = viewModel::stop,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
internal fun SoundsScreen(
    sound: AmbientSound?,
    volume: Float,
    onSelect: (AmbientSound) -> Unit,
    onVolume: (Float) -> Unit,
    onStop: () -> Unit,
    onBack: () -> Unit,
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
                    text = stringResource(R.string.screen_sounds),
                    modifier = Modifier.padding(start = 16.dp),
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            Spacer(modifier = Modifier.height(28.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(NightControl)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AmbientSound.entries.forEach { option ->
                    SoundOption(
                        label = stringResource(option.titleRes()),
                        selected = sound == option,
                        onClick = { onSelect(option) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(28.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.sound_volume),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "${(volume * 100).roundToInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Slider(
                value = volume,
                onValueChange = onVolume,
                valueRange = 0f..1f,
            )
            Spacer(modifier = Modifier.weight(1f))
            Button(
                onClick = onStop,
                enabled = sound != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NightControl,
                    contentColor = NightOnBackground,
                ),
            ) {
                Text(stringResource(R.string.timer_stop))
            }
        }
    }
}

@Composable
private fun SoundOption(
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

@Preview(showBackground = true)
@Composable
private fun SoundsScreenPreview() {
    BabyKeeperTheme {
        SoundsScreen(
            sound = AmbientSound.RAIN,
            volume = 0.5f,
            onSelect = {},
            onVolume = {},
            onStop = {},
            onBack = {},
        )
    }
}
