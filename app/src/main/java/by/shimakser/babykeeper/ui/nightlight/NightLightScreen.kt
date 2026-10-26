package by.shimakser.babykeeper.ui.nightlight

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import by.shimakser.babykeeper.R
import by.shimakser.babykeeper.ui.BackDestinationScreen
import by.shimakser.babykeeper.ui.theme.BabyKeeperTheme

@Composable
fun NightLightScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackDestinationScreen(
        title = stringResource(R.string.screen_night_light),
        onBack = onBack,
        modifier = modifier,
    )
}

@Preview(showBackground = true)
@Composable
private fun NightLightScreenPreview() {
    BabyKeeperTheme {
        NightLightScreen(onBack = {})
    }
}
