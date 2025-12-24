package vraj_x2.android.hours.ui.addhours

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import vraj_x2.android.hours.data.model.WorkLocation
import vraj_x2.android.hours.data.repository.HoursRepository
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddHoursScreen(
    repository: HoursRepository,
    onNavigateToSummary: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: AddHoursViewModel = viewModel(
        factory = AddHoursViewModel.factory(repository)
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
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Add Hours") },
                actions = {
                    IconButton(onClick = onNavigateToSummary) {
                        Icon(
                            imageVector = Icons.Outlined.Assessment,
                            contentDescription = "Summary"
                        )
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings"
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors()
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DateSelector(
                date = uiState.date,
                onDateSelected = viewModel::onDateChange
            )

            TimeSelector(
                time = uiState.time,
                onTimeSelected = viewModel::onTimeChange
            )

            TextField(
                value = uiState.hoursInput,
                onValueChange = viewModel::onHoursChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Hours") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true
            )

            QuickHoursRow(
                onSelect = viewModel::onHoursChange
            )

            LocationChips(
                selected = uiState.location,
                onSelected = viewModel::onLocationChange
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = { viewModel.saveEntry(onSaved = onNavigateToSummary) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isSaving
            ) {
                Text(if (uiState.isSaving) "Saving..." else "Save hours")
            }

            TextButton(
                onClick = onNavigateToSummary,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Go to summary")
            }
        }
    }
}

@Composable
private fun DateSelector(
    date: LocalDate,
    onDateSelected: (LocalDate) -> Unit
) {
    val context = LocalContext.current
    val formatted = remember(date) {
        date.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy"))
    }

    fun showDatePicker() {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.YEAR, date.year)
            set(Calendar.MONTH, date.monthValue - 1)
            set(Calendar.DAY_OF_MONTH, date.dayOfMonth)
        }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                onDateSelected(LocalDate.of(year, month + 1, dayOfMonth))
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("Date", style = MaterialTheme.typography.labelMedium)
            Text(formatted, style = MaterialTheme.typography.titleMedium)
        }
        TextButton(onClick = { showDatePicker() }) {
            Text("Change")
        }
    }
}

@Composable
private fun TimeSelector(
    time: LocalTime,
    onTimeSelected: (LocalTime) -> Unit
) {
    val context = LocalContext.current
    val formatter = remember {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
    }
    val formatted = remember(time) { time.format(formatter) }

    fun showTimePicker() {
        val initialHour = time.hour
        val initialMinute = time.minute
        android.app.TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                onTimeSelected(LocalTime.of(hourOfDay, minute))
            },
            initialHour,
            initialMinute,
            false
        ).show()
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("Time", style = MaterialTheme.typography.labelMedium)
            Text(formatted, style = MaterialTheme.typography.titleMedium)
        }
        TextButton(onClick = { showTimePicker() }) {
            Text("Change")
        }
    }
}

@Composable
private fun LocationChips(
    selected: WorkLocation,
    onSelected: (WorkLocation) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WorkLocation.values().forEach { location ->
            FilterChip(
                selected = selected == location,
                onClick = { onSelected(location) },
                label = {
                    Text(
                        when (location) {
                            WorkLocation.PRIMARY -> "59166"
                            WorkLocation.SECONDARY -> "Other"
                        }
                    )
                }
            )
        }
    }
}

@Composable
private fun QuickHoursRow(
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Quick add",
            style = MaterialTheme.typography.labelMedium
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            listOf("8" to "8h", "8.5" to "8.5h").forEach { (value, label) ->
                AssistChip(
                    onClick = { onSelect(value) },
                    label = { Text(label) }
                )
            }
        }
    }
}
