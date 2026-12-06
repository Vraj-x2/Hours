package vraj_x2.android.hours.ui.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import java.time.LocalDate
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import vraj_x2.android.hours.data.preferences.UserSettings
import vraj_x2.android.hours.domain.formatHours
import vraj_x2.android.hours.domain.formatMoney
import vraj_x2.android.hours.geofence.WorkGeofence
import vraj_x2.android.hours.hoursApp
import vraj_x2.android.hours.notifications.Notifications
import vraj_x2.android.hours.ui.components.MAX_HOURS
import vraj_x2.android.hours.ui.components.MIN_HOURS
import vraj_x2.android.hours.ui.components.NumberDialog

private enum class NumberSetting { DefaultHours, HourlyRate, Vacation, Deductions }

@Composable
fun SettingsScreen(snackbar: SnackbarHostState, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val app = context.hoursApp
    val viewModel = viewModel { SettingsViewModel(app, app.preferences, app.repository) }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isLocating by viewModel.isLocating.collectAsStateWithLifecycle()

    var editing by remember { mutableStateOf<NumberSetting?>(null) }
    var notificationsAllowed by remember { mutableStateOf(Notifications.canPost(context)) }
    var showLocationRationale by remember { mutableStateOf(false) }
    var captureOnGrant by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { notificationsAllowed = Notifications.canPost(context) }
    LaunchedEffect(viewModel) { viewModel.messages.collect { snackbar.showSnackbar(it) } }

    val backgroundLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (WorkGeofence.hasBackgroundPermission(context)) {
            viewModel.enableLeaveAlert(captureOnGrant)
        } else {
            showLocationRationale = true
        }
    }
    val foregroundLocation = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        when {
            !WorkGeofence.hasForegroundPermission(context) -> showLocationRationale = true
            WorkGeofence.hasBackgroundPermission(context) -> viewModel.enableLeaveAlert(captureOnGrant)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                backgroundLocation.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }
    }
    val requestLeaveAlert = { capture: Boolean ->
        captureOnGrant = capture
        foregroundLocation.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let(viewModel::exportBackup)
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::restoreBackup)
    }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsAllowed = Notifications.canPost(context)
        if (!notificationsAllowed) context.startActivity(appSettingsIntent(context.packageName))
    }

    Column(
        modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp)
    ) {
        Text(
            "Settings",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
        )

        Section("Logging & pay")
        SettingRow("Default hours", "${settings.defaultHours.formatHours()} h") { editing = NumberSetting.DefaultHours }
        SettingRow("Hourly rate", settings.hourlyRate.formatMoney()) { editing = NumberSetting.HourlyRate }
        SettingRow("Vacation pay", "${(settings.vacationRate * 100).formatHours()}%") { editing = NumberSetting.Vacation }
        SettingRow("Tax & deductions (estimate)", "${(settings.deductionRate * 100).formatHours()}%") {
            editing = NumberSetting.Deductions
        }

        Section("Reminders")
        ListItem(
            headlineContent = { Text("Daily reminder") },
            supportingContent = {
                Text(if (notificationsAllowed) "10 PM, only if nothing is logged" else "Notifications are off")
            },
            trailingContent = {
                if (!notificationsAllowed) {
                    TextButton(onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            context.startActivity(appSettingsIntent(context.packageName))
                        }
                    }) { Text("Allow") }
                }
            },
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background)
        )
        ListItem(
            headlineContent = { Text("Leave-work alert") },
            supportingContent = {
                Text(
                    when {
                        settings.leaveAlertEnabled -> "Notifies you when you leave work"
                        else -> "Turn on while you're at work to save the spot"
                    }
                )
            },
            trailingContent = {
                if (isLocating) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Switch(
                        checked = settings.leaveAlertEnabled,
                        onCheckedChange = { on -> if (on) requestLeaveAlert(false) else viewModel.disableLeaveAlert() }
                    )
                }
            },
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background)
        )
        if (settings.leaveAlertEnabled) {
            TextButton(
                onClick = { requestLeaveAlert(true) },
                enabled = !isLocating,
                modifier = Modifier.padding(horizontal = 12.dp)
            ) { Text("I'm at work now — update location") }
        }

        Section("Backup")
        ActionRow("Back up hours", "Save a file to Drive or your phone") {
            exportLauncher.launch("hours-backup-${LocalDate.now()}.csv")
        }
        ActionRow("Restore from backup", "Adds entries you don't already have") {
            restoreLauncher.launch(arrayOf("text/*", "application/octet-stream"))
        }
    }

    editing?.let { setting ->
        SettingDialog(setting, settings, onDismiss = { editing = null }) { transform ->
            viewModel.update(transform)
            editing = null
        }
    }

    if (showLocationRationale) {
        AlertDialog(
            onDismissRequest = { showLocationRationale = false },
            title = { Text("Location access needed") },
            text = {
                Text(
                    "To notice when you leave work, Hours needs location set to \"Allow all the time\". " +
                        "Your location never leaves your phone."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showLocationRationale = false
                    context.startActivity(appSettingsIntent(context.packageName))
                }) { Text("Open settings") }
            },
            dismissButton = { TextButton(onClick = { showLocationRationale = false }) { Text("Not now") } }
        )
    }
}

@Composable
private fun SettingDialog(
    setting: NumberSetting,
    settings: UserSettings,
    onDismiss: () -> Unit,
    onSave: ((UserSettings) -> UserSettings) -> Unit
) {
    when (setting) {
        NumberSetting.DefaultHours -> NumberDialog(
            title = "Default hours",
            initial = settings.defaultHours.formatHours(),
            validate = { it in MIN_HOURS..MAX_HOURS },
            errorText = "Between ${MIN_HOURS.formatHours()} and ${MAX_HOURS.formatHours()}",
            suffix = "h",
            onDismiss = onDismiss,
            onConfirm = { v -> onSave { it.copy(defaultHours = v) } }
        )
        NumberSetting.HourlyRate -> NumberDialog(
            title = "Hourly rate",
            initial = "%.2f".format(settings.hourlyRate),
            validate = { it > 0 && it < MAX_RATE },
            errorText = "Enter a valid rate",
            suffix = "$/h",
            onDismiss = onDismiss,
            onConfirm = { v -> onSave { it.copy(hourlyRate = v) } }
        )
        NumberSetting.Vacation -> PercentDialog("Vacation pay", settings.vacationRate, onDismiss) { v ->
            onSave { it.copy(vacationRate = v) }
        }
        NumberSetting.Deductions -> PercentDialog("Tax & deductions", settings.deductionRate, onDismiss) { v ->
            onSave { it.copy(deductionRate = v) }
        }
    }
}

@Composable
private fun PercentDialog(title: String, rate: Double, onDismiss: () -> Unit, onConfirm: (Double) -> Unit) {
    NumberDialog(
        title = title,
        initial = (rate * 100).formatHours(),
        validate = { it in 0.0..PERCENT_MAX },
        errorText = "Between 0 and 100",
        suffix = "%",
        onDismiss = onDismiss,
        onConfirm = { onConfirm(it / 100) }
    )
}

@Composable
private fun Section(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 4.dp)
    )
}

@Composable
private fun SettingRow(label: String, value: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(label) },
        trailingContent = { Text(value, style = MaterialTheme.typography.titleMedium) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun ActionRow(label: String, description: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(label) },
        supportingContent = { Text(description) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
        modifier = Modifier.clickable(onClick = onClick)
    )
}

private fun appSettingsIntent(packageName: String) =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

private const val MAX_RATE = 1_000.0
private const val PERCENT_MAX = 100.0
