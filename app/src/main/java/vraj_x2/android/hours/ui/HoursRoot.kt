package vraj_x2.android.hours.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import vraj_x2.android.hours.ui.log.LogScreen
import vraj_x2.android.hours.ui.settings.SettingsScreen
import vraj_x2.android.hours.ui.summary.SummaryScreen

private enum class Tab(val label: String, val icon: ImageVector) {
    Log("Log", Icons.Outlined.AddCircleOutline),
    Summary("Pay period", Icons.Outlined.CalendarMonth),
    Settings("Settings", Icons.Outlined.Settings)
}

@Composable
fun HoursRoot() {
    var tab by rememberSaveable { mutableStateOf(Tab.Log) }
    val snackbar = remember { SnackbarHostState() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                Tab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { Icon(item.icon, contentDescription = null) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (tab) {
            Tab.Log -> LogScreen(snackbar, modifier)
            Tab.Summary -> SummaryScreen(snackbar, modifier)
            Tab.Settings -> SettingsScreen(snackbar, modifier)
        }
    }
}
