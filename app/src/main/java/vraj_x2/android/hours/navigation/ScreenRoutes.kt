package vraj_x2.android.hours.navigation

sealed class ScreenRoutes(val route: String) {
    data object AddHours : ScreenRoutes("add_hours")
    data object Summary : ScreenRoutes("summary")
    data object Settings : ScreenRoutes("settings")
    data object PaySummary : ScreenRoutes("pay_summary")
}
