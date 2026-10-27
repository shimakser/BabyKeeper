package by.shimakser.babykeeper.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import by.shimakser.babykeeper.R
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.ui.RoundIconButton
import by.shimakser.babykeeper.ui.intervalTitle
import by.shimakser.babykeeper.ui.theme.BabyKeeperTheme
import by.shimakser.babykeeper.ui.theme.BottleMint
import by.shimakser.babykeeper.ui.theme.BottleOnMint
import by.shimakser.babykeeper.ui.theme.NightBackground
import by.shimakser.babykeeper.ui.theme.NightOnBackground
import by.shimakser.babykeeper.ui.theme.TileGreen
import kotlin.time.Duration.Companion.hours

private val CalendarButtonHeight = 76.dp

@Composable
fun HomeRoute(
    repository: BabyKeeperRepository,
    onOpenSounds: () -> Unit,
    onOpenNightLight: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: HomeViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                HomeViewModel(repository)
            }
        },
    )
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val loadingLabel = stringResource(R.string.timer_interval_loading)
    val stoppedLabel = stringResource(R.string.timer_stopped)
    val formattedLabel = intervalTitle(ui?.interval ?: 2.hours)
    val running = ui?.running == true
    HomeScreen(
        countdown = when {
            ui == null -> stringResource(R.string.timer_countdown_loading)
            running -> ui?.countdown.orEmpty()
            else -> stoppedLabel
        },
        intervalLabel = if (ui == null) loadingLabel else formattedLabel,
        timerRunning = running,
        onOpenSounds = onOpenSounds,
        onOpenNightLight = onOpenNightLight,
        onOpenCalendar = onOpenCalendar,
        onOpenSettings = onOpenSettings,
        onCloseApp = onCloseApp,
        modifier = modifier,
    )
}

@Composable
fun HomeScreen(
    countdown: String,
    intervalLabel: String,
    timerRunning: Boolean,
    onOpenSounds: () -> Unit,
    onOpenNightLight: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseApp: () -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(
                    icon = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.action_close),
                    onClick = onCloseApp,
                )
                Text(
                    text = countdown,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    style = (
                        if (!timerRunning && countdown != stringResource(R.string.timer_countdown_loading)) {
                            MaterialTheme.typography.headlineSmall
                        } else {
                            MaterialTheme.typography.headlineLarge
                        }
                        ).copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Medium,
                    ),
                )
                RoundIconButton(
                    icon = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.screen_settings),
                    onClick = onOpenSettings,
                )
            }
            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                val gap = 16.dp
                val flexible = (maxHeight - gap * 2 - CalendarButtonHeight).coerceAtLeast(0.dp)
                val unit = flexible / 2.15f
                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    BottleCard(
                        label = intervalLabel,
                        running = timerRunning,
                        modifier = Modifier
                            .height(unit * 1.15f)
                            .fillMaxWidth(),
                    )
                    CalendarButton(
                        onClick = onOpenCalendar,
                        modifier = Modifier.height(CalendarButtonHeight + unit * 0.2f),
                    )
                    Row(
                        modifier = Modifier
                            .height(unit * 0.8f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        HomeTile(
                            label = stringResource(R.string.screen_sounds),
                            icon = Icons.Filled.GraphicEq,
                            onClick = onOpenSounds,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        HomeTile(
                            label = stringResource(R.string.screen_night_light),
                            icon = Icons.Filled.DarkMode,
                            onClick = onOpenNightLight,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BottleCard(
    label: String,
    running: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(BottleMint)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "🍼",
            modifier = Modifier.alpha(if (running) 1f else 0.45f),
            fontSize = 72.sp,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = label,
            modifier = Modifier.alpha(if (running) 1f else 0.45f),
            color = BottleOnMint,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineSmall,
        )
    }
}

@Composable
private fun CalendarButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .clip(RoundedCornerShape(28.dp))
            .background(TileGreen)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.CalendarMonth,
            contentDescription = null,
            tint = NightOnBackground,
            modifier = Modifier.size(28.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.screen_calendar),
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

@Composable
private fun HomeTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(TileGreen)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = NightOnBackground,
            modifier = Modifier.size(40.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    BabyKeeperTheme {
        HomeScreen(
            countdown = "00:49:02",
            intervalLabel = "Через 2 часа",
            timerRunning = true,
            onOpenSounds = {},
            onOpenNightLight = {},
            onOpenCalendar = {},
            onOpenSettings = {},
            onCloseApp = {},
        )
    }
}
