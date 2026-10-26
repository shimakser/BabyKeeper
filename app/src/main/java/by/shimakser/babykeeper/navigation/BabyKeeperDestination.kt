package by.shimakser.babykeeper.navigation

sealed class BabyKeeperDestination(val route: String) {
    data object Home : BabyKeeperDestination("home")

    data object Sounds : BabyKeeperDestination("sounds")

    data object NightLight : BabyKeeperDestination("night_light")

    data object Settings : BabyKeeperDestination("settings")
}
