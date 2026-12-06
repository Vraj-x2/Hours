package vraj_x2.android.hours.ui.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vraj_x2.android.hours.data.model.HoursEntry
import vraj_x2.android.hours.ui.components.HoursStepper
import vraj_x2.android.hours.ui.components.LocationPicker
import vraj_x2.android.hours.ui.components.friendlyDay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditEntrySheet(
    entry: HoursEntry,
    onDismiss: () -> Unit,
    onSave: (HoursEntry) -> Unit,
    onDelete: () -> Unit
) {
    var draft by remember(entry.id) { mutableStateOf(entry) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(entry.date.friendlyDay(), style = MaterialTheme.typography.titleLarge)
            HoursStepper(
                hours = draft.hours,
                onHoursChange = { draft = draft.copy(hours = it) },
                textStyle = MaterialTheme.typography.displayMedium
            )
            LocationPicker(selected = draft.location, onSelect = { draft = draft.copy(location = it) })
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Stat holiday (1.5×)", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Switch(checked = draft.isStat, onCheckedChange = { draft = draft.copy(isStat = it) })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = { onSave(draft) },
                    enabled = draft != entry,
                    modifier = Modifier.weight(1f)
                ) { Text("Save") }
            }
        }
    }
}
