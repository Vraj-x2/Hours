package vraj_x2.android.hours.ui.summary

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import vraj_x2.android.hours.data.model.HoursEntry
import vraj_x2.android.hours.domain.PayBreakdown
import vraj_x2.android.hours.domain.PayPeriod
import vraj_x2.android.hours.domain.buildHoursReport
import vraj_x2.android.hours.domain.formatHours
import vraj_x2.android.hours.domain.formatMoney
import vraj_x2.android.hours.hoursApp
import vraj_x2.android.hours.ui.components.friendlyDay
import vraj_x2.android.hours.ui.components.shortDate
import vraj_x2.android.hours.ui.theme.tabular

@Composable
fun SummaryScreen(snackbar: SnackbarHostState, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val app = context.hoursApp
    val viewModel = viewModel { SummaryViewModel(app.repository, app.preferences) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<HoursEntry?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is SummaryEvent.Deleted -> {
                    val result = snackbar.showSnackbar("Entry deleted", "Undo", duration = SnackbarDuration.Short)
                    if (result == SnackbarResult.ActionPerformed) viewModel.restore(event.entry)
                }
                is SummaryEvent.Failed -> snackbar.showSnackbar(event.message)
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            PeriodSwitcher(
                period = state.period,
                isCurrent = state.isCurrent,
                onPrevious = viewModel::previousPeriod,
                onNext = viewModel::nextPeriod,
                onShare = { shareText(context, buildHoursReport(state.period, state.entries)) }
            )
        }
        item { PayCard(state.pay, Modifier.padding(vertical = 12.dp)) }

        when {
            state.error != null -> item { Message(state.error!!) }
            !state.isLoading && state.entries.isEmpty() -> item { Message("No hours logged in this period.") }
            else -> items(state.entries, key = { it.id }) { entry ->
                EntryRow(entry, onClick = { editing = entry })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }

    editing?.let { entry ->
        EditEntrySheet(
            entry = entry,
            onDismiss = { editing = null },
            onSave = { viewModel.update(it); editing = null },
            onDelete = { viewModel.delete(entry); editing = null }
        )
    }
}

@Composable
private fun PeriodSwitcher(
    period: PayPeriod,
    isCurrent: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onShare: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous period")
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "${period.start.shortDate()} – ${period.end.dayOfMonth}",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                if (isCurrent) "This pay period" else period.start.year.toString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onNext, enabled = !isCurrent) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next period")
        }
        IconButton(onClick = onShare) {
            Icon(Icons.Outlined.Share, contentDescription = "Share hours")
        }
    }
}

@Composable
private fun PayCard(pay: PayBreakdown, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Column {
                Text("Estimated take-home", style = MaterialTheme.typography.labelLarge)
                Text(pay.estimatedNet.formatMoney(), style = MaterialTheme.typography.displayMedium.tabular)
            }
            Row {
                Stat("Hours", pay.totalHours.formatHours(), Modifier.weight(1f))
                Stat("Gross", pay.gross.formatMoney(), Modifier.weight(1f))
                Stat("Vacation", pay.vacation.formatMoney(), Modifier.weight(1f))
            }
            if (pay.statHours > 0) {
                Text(
                    "Includes ${pay.statHours.formatHours()} stat hours at 1.5×",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, style = MaterialTheme.typography.titleMedium.tabular)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun EntryRow(entry: HoursEntry, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Edit", onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(entry.date.friendlyDay(), style = MaterialTheme.typography.bodyLarge)
            Text(
                entry.location.label + if (entry.isStat) " · Stat 1.5×" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text("${entry.hours.formatHours()} h", style = MaterialTheme.typography.titleMedium.tabular)
    }
}

@Composable
private fun Message(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp)
    )
}

/** Opens the system share sheet (WhatsApp, email, SMS, ...) with the report text. */
private fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_SUBJECT, text.lineSequence().first())
        .putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, "Share hours"))
}
