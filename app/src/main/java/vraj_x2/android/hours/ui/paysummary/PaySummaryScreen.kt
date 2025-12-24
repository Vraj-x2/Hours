package vraj_x2.android.hours.ui.paysummary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import vraj_x2.android.hours.data.preferences.UserPreferencesRepository
import vraj_x2.android.hours.data.repository.HoursRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaySummaryScreen(
    repository: HoursRepository,
    preferences: UserPreferencesRepository,
    onBack: () -> Unit = {}
) {
    val hourlyRate by preferences.hourlyRateFlow.collectAsStateWithLifecycle(
        initialValue = UserPreferencesRepository.DEFAULT_HOURLY_RATE
    )
    val vacationRate by preferences.vacationRateFlow.collectAsStateWithLifecycle(
        initialValue = UserPreferencesRepository.DEFAULT_VACATION_RATE
    )

    val viewModel: PaySummaryViewModel = viewModel(
        factory = PaySummaryViewModel.factory(repository, hourlyRate, vacationRate)
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Pay Summary") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HeaderSection(
                title = state.payPeriodLabel.ifBlank { "Bi-weekly summary" },
                subtitle = "Bi-weekly summary"
            )

            when {
                state.isLoading -> LoadingRow()
                state.totalHours == 0.0 -> Text(
                    text = "No entries yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                else -> {
                    HoursCard(state)
                    EarningsCard(state)
                    VacationCard(state)
                }
            }
        }
    }
}

@Composable
private fun LoadingRow() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(strokeWidth = 3.dp)
        Text(
            text = "Loading...",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun HeaderSection(
    title: String,
    subtitle: String
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun HoursCard(state: PaySummaryUiState) {
    SectionCard(title = "Hours Breakdown") {
        StatRow(label = "Total hours", value = state.totalHours, accent = true)
        StatRow(label = "Regular hours", value = state.regularHours)
        StatRow(label = "Stat @ 1.0x", value = state.stat1xHours)
        StatRow(label = "Stat @ 1.5x", value = state.stat1_5xHours)
        StatRow(label = "59166", value = state.primaryLocationHours)
        StatRow(label = "Other", value = state.secondaryLocationHours)
    }
}

@Composable
private fun EarningsCard(state: PaySummaryUiState) {
    SectionCard(title = "Earnings Estimate") {
        StatRow(label = "Hourly rate", value = state.hourlyRate)
        StatRow(label = "Estimated gross pay", value = state.estimatedGrossPay, accent = true)
        Text(
            text = "Estimated - final payroll may vary",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun VacationCard(state: PaySummaryUiState) {
    SectionCard(title = "Vacation Accrual") {
        StatRow(label = "Vacation accrued", value = state.vacationAccrued, accent = true)
        // Placeholder for YTD: implement when backend supports YTD tracking.
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            content()
        }
    }
}

@Composable
private fun StatRow(
    label: String,
    value: Double,
    accent: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
        )
        Text(
            text = formatDouble(value),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = if (accent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun formatDouble(value: Double): String = String.format("%.2f", value)
