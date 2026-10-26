package by.shimakser.babykeeper.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import by.shimakser.babykeeper.R
import by.shimakser.babykeeper.ui.theme.BabyKeeperTheme

@Composable
fun HomeScreen(
    onOpenSounds: () -> Unit,
    onOpenNightLight: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.screen_home),
                style = MaterialTheme.typography.headlineMedium,
            )
            Button(onClick = onOpenSounds, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.screen_sounds))
            }
            Button(onClick = onOpenNightLight, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.screen_night_light))
            }
            Button(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.screen_settings))
            }
            OutlinedButton(onClick = onCloseApp, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_close))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    BabyKeeperTheme {
        HomeScreen(
            onOpenSounds = {},
            onOpenNightLight = {},
            onOpenSettings = {},
            onCloseApp = {},
        )
    }
}
