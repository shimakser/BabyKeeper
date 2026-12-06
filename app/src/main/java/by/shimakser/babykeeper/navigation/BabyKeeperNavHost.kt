package by.shimakser.babykeeper.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.data.babyKeeperDataStore
import by.shimakser.babykeeper.ui.calendar.CalendarRoute
import by.shimakser.babykeeper.ui.feeding.FeedingTimerRoute
import by.shimakser.babykeeper.ui.home.HomeRoute
import by.shimakser.babykeeper.ui.nightlight.NightLightRoute
import by.shimakser.babykeeper.ui.settings.SettingsRoute
import by.shimakser.babykeeper.ui.sleep.SleepTimerRoute
import by.shimakser.babykeeper.ui.sounds.SoundsRoute

@Composable
fun BabyKeeperNavHost(
    onCloseApp: () -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val context = LocalContext.current.applicationContext
    val repository = remember(context) { BabyKeeperRepository(context.babyKeeperDataStore) }
    NavHost(
        navController = navController,
        startDestination = BabyKeeperDestination.Home.route,
        modifier = modifier,
    ) {
        composable(BabyKeeperDestination.Home.route) {
            HomeRoute(
                repository = repository,
                onOpenFeeding = { navController.open(BabyKeeperDestination.FeedingTimer) },
                onOpenSleep = { navController.open(BabyKeeperDestination.SleepTimer) },
                onOpenSounds = { navController.open(BabyKeeperDestination.Sounds) },
                onOpenNightLight = { navController.open(BabyKeeperDestination.NightLight) },
                onOpenCalendar = { navController.open(BabyKeeperDestination.Calendar) },
                onOpenSettings = { navController.open(BabyKeeperDestination.Settings) },
                onCloseApp = onCloseApp,
            )
        }
        composable(BabyKeeperDestination.Sounds.route) {
            SoundsRoute(
                repository = repository,
                onBack = { navController.popBackStack() },
            )
        }
        composable(BabyKeeperDestination.NightLight.route) {
            NightLightRoute(
                repository = repository,
                onBack = { navController.popBackStack() },
            )
        }
        composable(BabyKeeperDestination.Calendar.route) {
            CalendarRoute(
                repository = repository,
                onBack = { navController.popBackStack() },
            )
        }
        composable(BabyKeeperDestination.Settings.route) {
            SettingsRoute(
                repository = repository,
                onBack = { navController.popBackStack() },
            )
        }
        composable(BabyKeeperDestination.FeedingTimer.route) {
            FeedingTimerRoute(
                repository = repository,
                onBack = { navController.popBackStack() },
            )
        }
        composable(BabyKeeperDestination.SleepTimer.route) {
            SleepTimerRoute(
                repository = repository,
                onBack = { navController.popBackStack() },
            )
        }
    }
}

private fun NavHostController.open(destination: BabyKeeperDestination) {
    navigate(destination.route) {
        launchSingleTop = true
    }
}
