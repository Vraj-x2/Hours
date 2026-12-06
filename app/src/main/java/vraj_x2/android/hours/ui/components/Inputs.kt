package vraj_x2.android.hours.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import vraj_x2.android.hours.data.model.WorkLocation
import vraj_x2.android.hours.domain.formatHours
import vraj_x2.android.hours.ui.theme.tabular

const val HOURS_STEP = 0.25
const val MIN_HOURS = 0.25
const val MAX_HOURS = 24.0

fun Double.clampHours(): Double = coerceIn(MIN_HOURS, MAX_HOURS)

/** Big hours value with -/+ buttons; tapping the number lets you type an exact value. */
@Composable
fun HoursStepper(
    hours: Double,
    onHoursChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.displayLarge
) {
    var editing by remember { mutableStateOf(false) }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilledTonalIconButton(
            onClick = { onHoursChange((hours - HOURS_STEP).clampHours()) },
            enabled = hours > MIN_HOURS,
            modifier = Modifier.size(56.dp)
        ) { Icon(Icons.Rounded.Remove, contentDescription = "Less") }

        Text(
            text = "${hours.formatHours()} h",
            style = textStyle.tabular,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .clickable { editing = true }
                .padding(horizontal = 8.dp)
                .semantics { contentDescription = "${hours.formatHours()} hours, tap to type" }
        )

        FilledTonalIconButton(
            onClick = { onHoursChange((hours + HOURS_STEP).clampHours()) },
            enabled = hours < MAX_HOURS,
            modifier = Modifier.size(56.dp)
        ) { Icon(Icons.Rounded.Add, contentDescription = "More") }
    }

    if (editing) {
        NumberDialog(
            title = "Hours",
            initial = hours.formatHours(),
            validate = { it in MIN_HOURS..MAX_HOURS },
            errorText = "Between ${MIN_HOURS.formatHours()} and ${MAX_HOURS.formatHours()}",
            onDismiss = { editing = false },
            onConfirm = { onHoursChange(it); editing = false }
        )
    }
}

@Composable
fun LocationPicker(
    selected: WorkLocation,
    onSelect: (WorkLocation) -> Unit,
    modifier: Modifier = Modifier
) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        WorkLocation.entries.forEachIndexed { index, location ->
            SegmentedButton(
                selected = selected == location,
                onClick = { onSelect(location) },
                shape = SegmentedButtonDefaults.itemShape(index, WorkLocation.entries.size)
            ) { Text(location.label) }
        }
    }
}

@Composable
fun NumberDialog(
    title: String,
    initial: String,
    validate: (Double) -> Boolean,
    errorText: String,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
    suffix: String? = null
) {
    var text by remember { mutableStateOf(initial) }
    val value = text.trim().toDoubleOrNull()
    val isValid = value != null && validate(value)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                isError = text.isNotBlank() && !isValid,
                supportingText = { if (text.isNotBlank() && !isValid) Text(errorText) },
                suffix = suffix?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
        },
        confirmButton = {
            TextButton(onClick = { value?.let(onConfirm) }, enabled = isValid) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
