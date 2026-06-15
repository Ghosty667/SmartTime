package com.example.smarttime.ui.screens.analytics

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.example.smarttime.ui.theme.SmartTimeTheme
import com.example.smarttime.ui.viewmodel.TimeRange
import com.example.smarttime.R
import com.example.smarttime.ui.viewmodel.AnalyticsViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.analyticsState.collectAsState()
    val selectedTimeRange by viewModel.selectedTimeRange.collectAsState()
    val customDateRange by viewModel.customDateRange.collectAsState()

    var showTimeRangeMenu by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    if (showDatePicker) {
        CustomDateRangePicker(
            initialStartDate = customDateRange?.first,
            initialEndDate = customDateRange?.second,
            onRangeSelected = { start, end ->
                viewModel.setCustomDateRange(start, end)
                viewModel.setSelectedTimeRange(TimeRange.CUSTOM)
                showDatePicker = false
            },
            onDismissRequest = { showDatePicker = false }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 16.dp)
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // Header
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack, 
                        contentDescription = stringResource(R.string.back_button_desc),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.analytics_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Filters Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    selected = true,
                    onClick = { showTimeRangeMenu = true },
                    label = {
                        Text(
                            when (selectedTimeRange) {
                                TimeRange.WEEK -> stringResource(R.string.analytics_period_week)
                                TimeRange.MONTH -> stringResource(R.string.analytics_period_month)
                                TimeRange.YEAR -> stringResource(R.string.analytics_period_year)
                                TimeRange.CUSTOM -> stringResource(R.string.analytics_period_custom)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.titleMedium
                        )
                    },
                    trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = true,
                        selectedBorderColor = MaterialTheme.colorScheme.primary,
                        selectedBorderWidth = 1.dp
                    )
                )

                if (selectedTimeRange == TimeRange.CUSTOM && customDateRange != null) {
                    val sdf = remember { java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale.getDefault()) }
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                        shape = CircleShape,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = "${sdf.format(java.util.Date(customDateRange!!.first))} — ${sdf.format(java.util.Date(customDateRange!!.second))}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Box {
                    DropdownMenu(
                        expanded = showTimeRangeMenu,
                        onDismissRequest = { showTimeRangeMenu = false },
                        modifier = Modifier.fillMaxWidth(0.9f)
                    ) {
                        TimeRange.entries.forEach { range ->
                            DropdownMenuItem(
                                text = {
                                    Text(when (range) {
                                        TimeRange.WEEK -> stringResource(R.string.analytics_period_week)
                                        TimeRange.MONTH -> stringResource(R.string.analytics_period_month)
                                        TimeRange.YEAR -> stringResource(R.string.analytics_period_year)
                                        TimeRange.CUSTOM -> stringResource(R.string.analytics_period_custom)
                                    })
                                },
                                onClick = {
                                    if (range == TimeRange.CUSTOM) {
                                        showDatePicker = true
                                    } else {
                                        viewModel.setSelectedTimeRange(range)
                                    }
                                    showTimeRangeMenu = false
                                }
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                item { SummaryCards(state) }
                item { CompletionProgress(state.completionRate) }
                item { TimeByCategory(state.focusTimeByCategory, state.totalFocusTimeSeconds) }
                
                if (state.totalBreakTimeSeconds > 0) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.analytics_total_break_time), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(formatAnalyticsTime(state.totalBreakTimeSeconds), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SummaryCards(state: AnalyticsViewModel.AnalyticsState) {
    val focusTimeAnimated by animateFloatAsState(
        targetValue = state.totalFocusTimeSeconds.toFloat(),
        animationSpec = tween(400),
        label = "Focus Time"
    )
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.stat_focus_time), style = MaterialTheme.typography.labelMedium)
                Text(
                    formatAnalyticsTime(focusTimeAnimated.toLong()),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.stat_tasks_done), style = MaterialTheme.typography.labelMedium)
                Text(
                    "${state.completedTasks}/${state.totalTasks}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun CompletionProgress(rate: Float) {
    val animatedRate by animateFloatAsState(
        targetValue = rate,
        animationSpec = tween(
            durationMillis = 800,
            easing = FastOutSlowInEasing
        ),
        label = "Completion Rate"
    )
    
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(R.string.stat_completion_rate), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                CircularProgressIndicator(
                    progress = { animatedRate / 100f },
                    modifier = Modifier.size(120.dp),
                    strokeWidth = 12.dp,
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Text(
                    "${animatedRate.toInt()}%",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun TimeByCategory(categories: Map<String, Long>, totalTime: Long) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(R.string.stat_focus_by_category), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            
            if (categories.isEmpty() || totalTime == 0L) {
                Text(stringResource(R.string.no_data), style = MaterialTheme.typography.bodyMedium)
            } else {
                categories.forEach { (category, time) ->
                    CategoryRow(category, time, totalTime)
                }
            }
        }
    }
}

@Composable
fun CategoryRow(name: String, time: Long, totalTime: Long) {
    val percentage = if (totalTime > 0) (time.toFloat() / totalTime) * 100 else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = time.toFloat() / totalTime.coerceAtLeast(1L),
        animationSpec = tween(400),
        label = "Category Progress"
    )
    
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                name.ifBlank { stringResource(R.string.uncategorized) },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            Text(
                "${formatAnalyticsTime(time)} (${String.format(java.util.Locale.getDefault(), "%.1f%%", percentage)})",
                style = MaterialTheme.typography.bodySmall, 
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
            color = MaterialTheme.colorScheme.secondary
        )
    }
}

fun formatAnalyticsTime(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) {
        String.format(java.util.Locale.getDefault(), "%02d:%02d:%02d", h, m, s)
    } else {
        String.format(java.util.Locale.getDefault(), "%02d:%02d", m, s)
    }
}

@Composable
fun CustomDateRangePicker(
    initialStartDate: Long?,
    initialEndDate: Long?,
    onRangeSelected: (Long, Long) -> Unit,
    onDismissRequest: () -> Unit
) {
    var startDate by remember { mutableStateOf(initialStartDate) }
    var endDate by remember { mutableStateOf(initialEndDate) }
    
    val calendar = remember { Calendar.getInstance() }
    val initialMonth = remember {
        (calendar.clone() as Calendar).apply {
            timeInMillis = startDate ?: System.currentTimeMillis()
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    var currentMonth by remember { mutableStateOf(initialMonth) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(
                onClick = {
                    if (startDate != null && endDate != null) {
                        onRangeSelected(startDate!!, endDate!!)
                    }
                },
                enabled = startDate != null && endDate != null
            ) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.cancel_button))
            }
        },
        title = {
            Text(
                stringResource(R.string.analytics_select_period),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        },
        text = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        val newMonth = (currentMonth.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                        currentMonth = newMonth
                    }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                    }
                    Text(
                        text = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(currentMonth.time),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = {
                        val newMonth = (currentMonth.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
                        currentMonth = newMonth
                    }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    val days = listOf("M", "T", "W", "T", "F", "S", "S")
                    days.forEach { day ->
                        Text(
                            text = day,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val daysInMonth = currentMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
                val firstDayOfMonth = (currentMonth.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
                val firstDayOfWeek = (firstDayOfMonth.get(Calendar.DAY_OF_WEEK) + 5) % 7
                
                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    modifier = Modifier.height(280.dp),
                    userScrollEnabled = false
                ) {
                    items(42) { index ->
                        val dayNum = index - firstDayOfWeek + 1
                        if (dayNum in 1..daysInMonth) {
                            val date = (currentMonth.clone() as Calendar).apply {
                                set(Calendar.DAY_OF_MONTH, dayNum)
                                set(Calendar.HOUR_OF_DAY, 0)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            val millis = date.timeInMillis
                            
                            val isStart = startDate != null && normalizeDate(startDate!!) == millis
                            val isEnd = endDate != null && normalizeDate(endDate!!) == millis
                            val isInRange = startDate != null && endDate != null && 
                                           millis > normalizeDate(startDate!!) && millis < normalizeDate(endDate!!)
                            
                            val backgroundColor = when {
                                isStart || isEnd -> MaterialTheme.colorScheme.primary
                                isInRange -> MaterialTheme.colorScheme.primaryContainer
                                else -> Color.Transparent
                            }
                            val textColor = when {
                                isStart || isEnd -> MaterialTheme.colorScheme.onPrimary
                                isInRange -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }

                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(backgroundColor)
                                    .clickable {
                                        if (startDate == null || (startDate != null && endDate != null)) {
                                            startDate = millis
                                            endDate = null
                                        } else {
                                            if (millis < startDate!!) {
                                                endDate = startDate
                                                startDate = millis
                                            } else if (millis > startDate!!) {
                                                endDate = millis
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = textColor,
                                    fontWeight = if (isStart || isEnd) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }
    )
}

private fun normalizeDate(millis: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

@Preview(showBackground = true)
@Composable
fun AnalyticsScreenPreview() {
    SmartTimeTheme {
        AnalyticsScreen(
            viewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
            onNavigateBack = {}
        )
    }
}
