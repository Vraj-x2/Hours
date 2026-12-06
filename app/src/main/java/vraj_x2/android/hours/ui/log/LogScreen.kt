package vraj_x2.android.hours.ui.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import vraj_x2.android.hours.data.model.HoursEntry
import vraj_x2.android.hours.domain.formatHours
import vraj_x2.android.hours.hoursApp
import vraj_x2.android.hours.ui.components.HoursStepper
import vraj_x2.android.hours.ui.components.LocationPicker
import vraj_x2.android.hours.ui.components.PastDatePickerDialog
import vraj_x2.android.hours.ui.components.friendlyDay
import vraj_x2.android.hours.ui.theme.tabular

@Composable
fun LogScreen(snackbar: SnackbarHostState, modifier: Modifier = Modifier) {
    val app = LocalContext.current.hoursApp
    val viewModel = viewModel { LogViewModel(app.repository, app.preferences) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var pickingDate by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is LogEvent.Saved -> {
                    val result = snackbar.showSnackbar(
                        message = "Logged ${event.hours.formatHours()} h",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.undo(event.id)
                }
                is LogEvent.Failed -> snackbar.showSnackbar(event.message)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        TextButton(onClick = { pickingDate = true }, modifier = Modifier.offset(x = (-12).dp)) {
            Text(state.date.friendlyDay(), style = MaterialTheme.typography.headlineMedium)
            Icon(Icons.Rounded.ExpandMore, contentDescription = "Change date")
        }

        HoursStepper(
            hours = state.hours,
            onHoursChange = viewModel::setHours,
            modifier = Modifier.padding(vertical = 16.dp)
        )

        LocationPicker(selected = state.location, onSelect = viewModel::setLocation)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Stat holiday", style = MaterialTheme.typography.titleMedium)
                Text(
                    state.holidayName?.let { "$it · paid at 1.5×" } ?: "Paid at 1.5×",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = state.isStat, onCheckedChange = viewModel::setStat)
        }

        Button(
            onClick = viewModel::save,
            enabled = !state.isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text("Log ${state.hours.formatHours()} hours", style = MaterialTheme.typography.titleMedium)
        }

        if (state.dayEntries.isNotEmpty()) {
            AlreadyLogged(state.dayEntries)
        }
    }

    if (pickingDate) {
        PastDatePickerDialog(
            initial = state.date,
            onDismiss = { pickingDate = false },
            onConfirm = { viewModel.setDate(it); pickingDate = false }
        )
    }
}

@Composable
private fun AlreadyLogged(entries: List<HoursEntry>) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row {
                Text(
                    "Already logged",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${entries.sumOf { it.hours }.formatHours()} h",
                    style = MaterialTheme.typography.labelLarge.tabular
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            entries.forEach { entry ->
                Row {
                    Text(
                        entry.location.label + if (entry.isStat) " · stat" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text("${entry.hours.formatHours()} h", style = MaterialTheme.typography.bodyMedium.tabular)
                }
            }
        }
    }
}
