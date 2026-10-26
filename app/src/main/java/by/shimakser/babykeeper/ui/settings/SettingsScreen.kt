package by.shimakser.babykeeper.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import by.shimakser.babykeeper.R
import by.shimakser.babykeeper.ui.BackDestinationScreen
import by.shimakser.babykeeper.ui.theme.BabyKeeperTheme

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackDestinationScreen(
        title = stringResource(R.string.screen_settings),
        onBack = onBack,
        modifier = modifier,
    )
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    BabyKeeperTheme {
        SettingsScreen(onBack = {})
    }
}
