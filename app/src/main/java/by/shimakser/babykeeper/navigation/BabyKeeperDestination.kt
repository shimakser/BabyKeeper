package by.shimakser.babykeeper.navigation

sealed class BabyKeeperDestination(val route: String) {
    data object Home : BabyKeeperDestination("home")

    data object Sounds : BabyKeeperDestination("sounds")

    data object NightLight : BabyKeeperDestination("night_light")

    data object Calendar : BabyKeeperDestination("calendar")

    data object Settings : BabyKeeperDestination("settings")

    data object FeedingTimer : BabyKeeperDestination("feeding_timer")

    data object SleepTimer : BabyKeeperDestination("sleep_timer")
}
