package vraj_x2.android.hours.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import vraj_x2.android.hours.data.preferences.UserPreferencesRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    notificationsEnabled: Boolean,
    onRequestNotifications: () -> Unit,
    onScheduleReminder: () -> Unit,
    preferences: UserPreferencesRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.factory(preferences)
    )
    val uiState = viewModel.uiState.collectAsStateWithLifecycle().value
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors()
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Daily reminder",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = if (notificationsEnabled) {
                    "Notifications are enabled."
                } else {
                    "Enable notifications to get a daily reminder to log hours."
                },
                style = MaterialTheme.typography.bodyMedium
            )
            Button(
                onClick = onRequestNotifications,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (notificationsEnabled) "Notifications on" else "Enable notifications")
            }
            Button(
                onClick = onScheduleReminder,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Schedule daily reminder")
            }

            Text(
                text = "Pay settings",
                style = MaterialTheme.typography.titleMedium
            )
            TextField(
                value = uiState.hourlyRateInput,
                onValueChange = viewModel::onHourlyRateChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Hourly rate") },
                singleLine = true
            )
            TextField(
                value = uiState.vacationRateInput,
                onValueChange = viewModel::onVacationRateChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Vacation rate (%)") },
                singleLine = true
            )
            Button(
                onClick = viewModel::save,
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isSaving
            ) {
                Text(if (uiState.isSaving) "Saving..." else "Save pay settings")
            }
        }
    }
}
