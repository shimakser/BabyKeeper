package by.shimakser.babykeeper.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import by.shimakser.babykeeper.ui.home.HomeScreen
import by.shimakser.babykeeper.ui.nightlight.NightLightScreen
import by.shimakser.babykeeper.ui.settings.SettingsScreen
import by.shimakser.babykeeper.ui.sounds.SoundsScreen

@Composable
fun BabyKeeperNavHost(
    onCloseApp: () -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = BabyKeeperDestination.Home.route,
        modifier = modifier,
    ) {
        composable(BabyKeeperDestination.Home.route) {
            HomeScreen(
                onOpenSounds = { navController.open(BabyKeeperDestination.Sounds) },
                onOpenNightLight = { navController.open(BabyKeeperDestination.NightLight) },
                onOpenSettings = { navController.open(BabyKeeperDestination.Settings) },
                onCloseApp = onCloseApp,
            )
        }
        composable(BabyKeeperDestination.Sounds.route) {
            SoundsScreen(onBack = { navController.popBackStack() })
        }
        composable(BabyKeeperDestination.NightLight.route) {
            NightLightScreen(onBack = { navController.popBackStack() })
        }
        composable(BabyKeeperDestination.Settings.route) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
    }
}

private fun NavHostController.open(destination: BabyKeeperDestination) {
    navigate(destination.route) {
        launchSingleTop = true
    }
}
