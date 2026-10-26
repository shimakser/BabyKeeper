package by.shimakser.babykeeper.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BabyKeeperColors = darkColorScheme(
    primary = BottleMint,
    onPrimary = BottleOnMint,
    secondary = TileGreen,
    onSecondary = NightOnBackground,
    background = NightBackground,
    onBackground = NightOnBackground,
    surface = NightBackground,
    onSurface = NightOnBackground,
)

@Composable
fun BabyKeeperTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BabyKeeperColors,
        typography = Typography,
        content = content,
    )
}
