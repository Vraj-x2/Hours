package vraj_x2.android.hours.ui.summary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import vraj_x2.android.hours.data.model.HoursEntry
import vraj_x2.android.hours.data.model.WorkLocation
import vraj_x2.android.hours.data.repository.HoursRepository
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(
    repository: HoursRepository,
    onBack: () -> Unit,
    onNavigateToPaySummary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: SummaryViewModel = viewModel(
        factory = SummaryViewModel.factory(repository)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var dropdownExpanded by remember { mutableStateOf(false) }
    var chartRange by remember { mutableStateOf(ChartRange.Weekly) }
    var entryToDelete by remember { mutableStateOf<HoursEntry?>(null) }
    val pullToRefreshState = rememberPullToRefreshState()

    // Delete confirmation dialog
    entryToDelete?.let { entry ->
        DeleteConfirmationDialog(
            entry = entry,
            onConfirm = {
                viewModel.deleteEntry(entry)
                entryToDelete = null
            },
            onDismiss = { entryToDelete = null }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Summary") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh")
                    }
                    IconButton(onClick = onNavigateToPaySummary) {
                        Icon(Icons.Outlined.Assessment, contentDescription = "Pay summary")
                    }
                }
            )
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = uiState.isLoading,
            onRefresh = { viewModel.refresh() },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            state = pullToRefreshState
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    HoursChartCard(
                        weeklyPoints = uiState.weeklyChart,
                        biWeeklyPoints = uiState.biWeeklyChart,
                        selectedRange = chartRange,
                        onRangeChange = { chartRange = it },
                        isLoading = uiState.isChartLoading,
                        error = uiState.chartError
                    )
                }

                item {
                    PeriodSelector(
                        periods = uiState.periods,
                        selectedIndex = uiState.selectedIndex,
                        expanded = dropdownExpanded,
                        onExpandedChange = { dropdownExpanded = it },
                        onSelect = {
                            dropdownExpanded = false
                            viewModel.onPeriodSelected(it)
                        }
                    )
                }

                item {
                    SummaryHeader(
                        total = uiState.totalHours,
                        primary = uiState.totalPrimary,
                        secondary = uiState.totalSecondary
                    )
                }

                when {
                    uiState.isLoading -> {
                        item { LoadingSection() }
                    }
                    uiState.error != null -> {
                        item {
                            Text(
                                uiState.error!!,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    uiState.entries.isEmpty() -> {
                        item { EmptyEntriesState() }
                    }
                    else -> {
                        items(uiState.entries, key = { it.id }) { entry ->
                            EntryCard(
                                entry = entry,
                                onDelete = { entryToDelete = it }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeleteConfirmationDialog(
    entry: HoursEntry,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete entry?") },
        text = {
            Text(
                "Delete ${String.format("%.2f", entry.hours)} hours on ${entry.date.format(dateFormatter)}? This cannot be undone."
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp)
    )
}

@Composable
private fun LoadingSection() {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun EmptyEntriesState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            Icons.Outlined.CalendarMonth,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
        )
        Text(
            "No entries this period",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        )
        Text(
            "Hours you log will appear here",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodSelector(
    periods: List<PayPeriod>,
    selectedIndex: Int,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (Int) -> Unit
) {
    val selectedLabel = periods.getOrNull(selectedIndex)?.label.orEmpty()

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = onExpandedChange
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text("Pay period") },
            leadingIcon = { Icon(Icons.Outlined.CalendarMonth, null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) }
        ) {
            periods.forEachIndexed { index, period ->
                DropdownMenuItem(
                    text = { Text(period.label) },
                    onClick = { onSelect(index) }
                )
            }
        }
    }
}

@Composable
private fun HoursChartCard(
    weeklyPoints: List<DailyHoursPoint>,
    biWeeklyPoints: List<DailyHoursPoint>,
    selectedRange: ChartRange,
    onRangeChange: (ChartRange) -> Unit,
    isLoading: Boolean,
    error: String?
) {
    val points = if (selectedRange == ChartRange.Weekly) weeklyPoints else biWeeklyPoints
    val subtitle = if (selectedRange == ChartRange.Weekly) "Last 7 days" else "Last 14 days"
    val average = if (points.isNotEmpty()) points.sumOf { it.hours } / points.size else 0.0
    val peakDay = points.maxByOrNull { it.hours }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d") }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Weekly pulse", style = MaterialTheme.typography.titleMedium)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall)
                }
                ChartRangeSelector(
                    selected = selectedRange,
                    onSelect = onRangeChange
                )
            }

            when {
                isLoading -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                error != null -> Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error
                )
                points.isEmpty() -> Text("No hours logged yet.")
                else -> {
                    HoursBarChart(points = points)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Avg ${String.format("%.1f", average)} h/day",
                            style = MaterialTheme.typography.labelMedium
                        )
                        peakDay?.let {
                            Text(
                                text = "Peak ${String.format("%.1f", it.hours)} on ${it.date.format(dateFormatter)}",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartRangeSelector(
    selected: ChartRange,
    onSelect: (ChartRange) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChartRange.values().forEach { range ->
            FilterChip(
                selected = selected == range,
                onClick = { onSelect(range) },
                label = { Text(range.label) }
            )
        }
    }
}

@Composable
private fun HoursBarChart(points: List<DailyHoursPoint>) {
    val maxHours = points.maxOfOrNull { it.hours }?.coerceAtLeast(0.5) ?: 0.5
    val dayFormatter = remember { DateTimeFormatter.ofPattern("EEE") }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        points.forEach { point ->
            val ratio = (point.hours / maxHours).toFloat().coerceIn(0f, 1f)
            val barHeight = (140f * ratio).dp
            val visibleHeight = if (point.hours == 0.0) 6.dp else barHeight.coerceAtLeast(12.dp)

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(visibleHeight)
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                )
                            )
                        )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = dayFormatter.format(point.date),
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    text = String.format("%.1f", point.hours),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private enum class ChartRange {
    Weekly,
    BiWeekly;

    val label: String
        get() = when (this) {
            Weekly -> "Weekly"
            BiWeekly -> "Bi-weekly"
        }
}

@Composable
private fun SummaryHeader(total: Double, primary: Double, secondary: Double) {
    val gradient = Brush.linearGradient(
        listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.32f),
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
        )
    )
    val totalLabel = String.format("%.2f h", total)
    val primaryShare = if (total > 0) (primary / total).coerceIn(0.0, 1.0) else 0.0
    val secondaryShare = if (total > 0) (secondary / total).coerceIn(0.0, 1.0) else 0.0

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .background(gradient)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Total hours", style = MaterialTheme.typography.labelMedium)
                    Text(
                        totalLabel,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "This period",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Text(
                        text = String.format("%.2f h", primary + secondary),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            DistributionBar(primaryShare, secondaryShare)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatChip("59166", primary)
                StatChip("Other", secondary)
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: Double) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(label)
            Text(String.format("%.2f", value), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DistributionBar(primaryShare: Double, secondaryShare: Double) {
    val safePrimary = if (primaryShare <= 0.0) 0.02 else primaryShare
    val safeSecondary = if (secondaryShare <= 0.0) 0.02 else secondaryShare
    val total = (safePrimary + safeSecondary).coerceAtLeast(0.04)
    val normalizedPrimary = (safePrimary / total).toFloat()
    val normalizedSecondary = (safeSecondary / total).toFloat()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(normalizedPrimary)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.primary)
        )
        Box(
            modifier = Modifier
                .weight(normalizedSecondary)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.secondary)
        )
    }
}

@Composable
private fun EntryCard(
    entry: HoursEntry,
    onDelete: (HoursEntry) -> Unit
) {
    val zone = ZoneId.systemDefault()
    val start = entry.loggedAt.atZone(zone)
    val end = start.plusSeconds((entry.hours * 3600).toLong())
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d") }
    val gradient = Brush.horizontalGradient(
        listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
        )
    )
    val locationLabel = if (entry.location == WorkLocation.PRIMARY) "59166" else "Other"
    val locationColor = if (entry.location == WorkLocation.PRIMARY) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .width(54.dp)
                    .padding(end = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = dateFormatter.format(entry.date),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = locationColor)
                ) {
                    Text(
                        text = locationLabel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(74.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
            )

            Column(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = String.format("%.2f hrs", entry.hours),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (entry.hours > 8) androidx.compose.ui.graphics.Color(0xFFFFA726) else MaterialTheme.colorScheme.onSurface
                        )
                        if (entry.hours > 8) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = androidx.compose.ui.graphics.Color(0xFFFFA726).copy(alpha = 0.15f)
                                )
                            ) {
                                Text(
                                    text = "OT",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = androidx.compose.ui.graphics.Color(0xFFFFA726)
                                )
                            }
                        }
                    }
                    IconButton(onClick = { onDelete(entry) }) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                Text(
                    text = "${start.toLocalTime()} - ${end.toLocalTime()}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Logged ${start.toLocalDate()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
        }
    }
}
