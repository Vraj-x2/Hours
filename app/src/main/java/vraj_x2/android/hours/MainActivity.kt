package vraj_x2.android.hours

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import vraj_x2.android.hours.data.local.HoursDatabase
import vraj_x2.android.hours.data.repository.HoursRepository
import vraj_x2.android.hours.navigation.ScreenRoutes
import vraj_x2.android.hours.notifications.HoursReminderWorker
import vraj_x2.android.hours.ui.addhours.AddHoursScreen
import vraj_x2.android.hours.ui.paysummary.PaySummaryScreen
import vraj_x2.android.hours.ui.settings.SettingsScreen
import vraj_x2.android.hours.ui.summary.SummaryScreen
import vraj_x2.android.hours.ui.theme.HoursTheme
import vraj_x2.android.hours.data.preferences.UserPreferencesRepository
import vraj_x2.android.hours.data.preferences.userPrefsDataStore

class MainActivity : ComponentActivity() {

    private val notificationsEnabledState = mutableStateOf(false)

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsEnabledState.value = granted || isNotificationPermissionGranted()
        if (notificationsEnabledState.value) {
            HoursReminderWorker.scheduleDailyReminder(this@MainActivity)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        notificationsEnabledState.value = isNotificationPermissionGranted()
        if (notificationsEnabledState.value) {
            HoursReminderWorker.scheduleDailyReminder(this)
        }

        val startRoute = intent?.getStringExtra(HoursReminderWorker.EXTRA_TARGET_ROUTE)
            ?: ScreenRoutes.AddHours.route

        setContent {
            HoursTheme {
                val navController = rememberNavController()
                val database = remember { HoursDatabase.getInstance(applicationContext) }
                val repository = remember { HoursRepository(database.hoursEntryDao()) }
                val preferences = remember { UserPreferencesRepository(applicationContext.userPrefsDataStore) }
                val notificationsEnabled by notificationsEnabledState

                AppNavHost(
                    navController = navController,
                    repository = repository,
                    preferences = preferences,
                    startDestination = startRoute,
                    notificationsEnabled = notificationsEnabled,
                    onRequestNotificationPermission = { requestNotifications() },
                    onScheduleReminder = { HoursReminderWorker.scheduleDailyReminder(this@MainActivity) },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    private fun requestNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            notificationsEnabledState.value = true
            HoursReminderWorker.scheduleDailyReminder(this@MainActivity)
            return
        }

        if (isNotificationPermissionGranted()) {
            notificationsEnabledState.value = true
            HoursReminderWorker.scheduleDailyReminder(this@MainActivity)
        } else {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun isNotificationPermissionGranted(): Boolean {
        return if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            true
        } else {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
    }
}

private const val ANIM_DURATION = 300

@Composable
private fun AppNavHost(
    navController: NavHostController,
    repository: HoursRepository,
    preferences: UserPreferencesRepository,
    startDestination: String,
    notificationsEnabled: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onScheduleReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
        enterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Start,
                tween(ANIM_DURATION)
            ) + fadeIn(tween(ANIM_DURATION))
        },
        exitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.Start,
                tween(ANIM_DURATION)
            ) + fadeOut(tween(ANIM_DURATION))
        },
        popEnterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.End,
                tween(ANIM_DURATION)
            ) + fadeIn(tween(ANIM_DURATION))
        },
        popExitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.End,
                tween(ANIM_DURATION)
            ) + fadeOut(tween(ANIM_DURATION))
        }
    ) {
        composable(ScreenRoutes.AddHours.route) {
            AddHoursScreen(
                repository = repository,
                onNavigateToSummary = { navController.navigate(ScreenRoutes.Summary.route) },
                onNavigateToSettings = { navController.navigate(ScreenRoutes.Settings.route) }
            )
        }
        composable(ScreenRoutes.Summary.route) {
            SummaryScreen(
                repository = repository,
                onBack = { navController.popBackStack() },
                onNavigateToPaySummary = { navController.navigate(ScreenRoutes.PaySummary.route) }
            )
        }
        composable(ScreenRoutes.Settings.route) {
            SettingsScreen(
                notificationsEnabled = notificationsEnabled,
                onRequestNotifications = onRequestNotificationPermission,
                onScheduleReminder = onScheduleReminder,
                preferences = preferences,
                onBack = { navController.popBackStack() }
            )
        }
        composable(ScreenRoutes.PaySummary.route) {
            PaySummaryScreen(
                repository = repository,
                preferences = preferences,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
