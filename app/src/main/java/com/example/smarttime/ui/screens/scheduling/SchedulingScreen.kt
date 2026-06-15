package com.example.smarttime.ui.screens.scheduling

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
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
import androidx.compose.ui.unit.sp
import com.example.smarttime.R
import com.example.smarttime.data.local.entity.Task
import com.example.smarttime.ui.screens.task.TaskItem
import com.example.smarttime.ui.viewmodel.SchedulingViewModel
import com.example.smarttime.ui.viewmodel.TaskViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SchedulingScreen(
    schedulingViewModel: SchedulingViewModel,
    taskViewModel: TaskViewModel,
    onEditTask: (Int) -> Unit,
    onNavigateToAI: () -> Unit
) {
    val tasksByDate by schedulingViewModel.tasksByDate.collectAsState()
    val selectedDateMillis by schedulingViewModel.selectedDate.collectAsState()
    val currentMonth by schedulingViewModel.currentMonth.collectAsState()
    val searchQuery by schedulingViewModel.searchQuery.collectAsState()
    val selectedCategory by schedulingViewModel.selectedCategory.collectAsState()
    val selectedPriority by schedulingViewModel.selectedPriority.collectAsState()
    val categories by schedulingViewModel.categories.collectAsState()

    var showCategoryMenu by remember { mutableStateOf(false) }
    var showPriorityMenu by remember { mutableStateOf(false) }
    var isSearchExpanded by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToAI,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "AI Assistant"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 16.dp)
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            CalendarView(
                currentMonth = currentMonth,
                tasksByDate = tasksByDate,
                selectedDateMillis = selectedDateMillis,
                onDateSelected = { 
                    schedulingViewModel.selectDate(it)
                    // Reset filters when changing date if desired, 
                    // but keeping them might also be useful.
                },
                onPreviousMonth = { schedulingViewModel.previousMonth() },
                onNextMonth = { schedulingViewModel.nextMonth() },
                getDateKey = { schedulingViewModel.getDateKey(it) }
            )

            HorizontalDivider()

            val selectedKey = schedulingViewModel.getDateKey(selectedDateMillis)
            val tasksForSelectedDate = (tasksByDate[selectedKey] ?: emptyList()).filter { task ->
                val matchesSearch = task.title.contains(searchQuery, ignoreCase = true) ||
                        task.description.contains(searchQuery, ignoreCase = true)
                val matchesCategory = selectedCategory == null || task.category == selectedCategory
                val matchesPriority = selectedPriority == 0 || task.priority == selectedPriority
                matchesSearch && matchesCategory && matchesPriority
            }

            Column(
                modifier = Modifier
                    .weight(1f)
            ) {
                // Search and Filter Bar (like TaskListScreen)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconButton(
                            modifier = Modifier.size(48.dp),
                            onClick = { 
                                isSearchExpanded = !isSearchExpanded 
                                if (!isSearchExpanded) schedulingViewModel.setSearchQuery("")
                            }
                        ) {
                            Icon(
                                imageVector = if (isSearchExpanded) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = "Toggle Search",
                                tint = if (isSearchExpanded || searchQuery.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Category Filter
                        FilterChip(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            selected = selectedCategory != null,
                            onClick = { showCategoryMenu = true },
                            label = { 
                                Text(
                                    text = selectedCategory ?: stringResource(R.string.filter_category),
                                    maxLines = 1,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelLarge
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
                                selected = selectedCategory != null,
                                selectedBorderColor = MaterialTheme.colorScheme.primary,
                                selectedBorderWidth = 1.dp
                            )
                        )

                        // Priority Filter
                        FilterChip(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            selected = selectedPriority != 0,
                            onClick = { showPriorityMenu = true },
                            label = {
                                Text(
                                    text = when (selectedPriority) {
                                        3 -> stringResource(R.string.priority_high)
                                        2 -> stringResource(R.string.priority_medium)
                                        1 -> stringResource(R.string.priority_low)
                                        else -> stringResource(R.string.task_priority_label)
                                    },
                                    maxLines = 1,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelLarge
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
                                selected = selectedPriority != 0,
                                selectedBorderColor = MaterialTheme.colorScheme.primary,
                                selectedBorderWidth = 1.dp
                            )
                        )
                    }

                    // Dropdown Menus
                    Box {
                        DropdownMenu(
                            expanded = showCategoryMenu,
                            onDismissRequest = { showCategoryMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.all_categories)) },
                                onClick = {
                                    schedulingViewModel.setSelectedCategory(null)
                                    showCategoryMenu = false
                                }
                            )
                            categories.forEach { category ->
                                DropdownMenuItem(
                                    text = { Text(category) },
                                    onClick = {
                                        schedulingViewModel.setSelectedCategory(category)
                                        showCategoryMenu = false
                                    }
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showPriorityMenu,
                            onDismissRequest = { showPriorityMenu = false }
                        ) {
                            listOf(0, 3, 2, 1).forEach { p ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            when (p) {
                                                3 -> stringResource(R.string.priority_high)
                                                2 -> stringResource(R.string.priority_medium)
                                                1 -> stringResource(R.string.priority_low)
                                                else -> stringResource(R.string.all_categories)
                                            }
                                        )
                                    },
                                    onClick = {
                                        schedulingViewModel.setSelectedPriority(p)
                                        showPriorityMenu = false
                                    }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = isSearchExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { schedulingViewModel.setSearchQuery(it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            placeholder = { Text(stringResource(R.string.search_hint)) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = if (searchQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { schedulingViewModel.setSearchQuery("") }) {
                                        Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.clear))
                                    }
                                }
                            } else null,
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium
                        )
                    }
                }

                if (tasksForSelectedDate.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                        Text(
                            if (searchQuery.isEmpty() && selectedCategory == null && selectedPriority == 0) 
                                stringResource(R.string.scheduling_empty_state)
                            else 
                                stringResource(R.string.no_results),
                            color = MaterialTheme.colorScheme.outline,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 80.dp)
                    ) {
                        items(tasksForSelectedDate, key = { it.id }) { task ->
                            TaskItem(
                                modifier = Modifier.animateItem(
                                    fadeInSpec = tween(300),
                                    placementSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessLow
                                    ),
                                    fadeOutSpec = tween(200)
                                ),
                                task = task,
                                showDate = false,
                                onTaskClick = { onEditTask(task.id) },
                                onDeleteClick = { taskViewModel.deleteTask(task) },
                                onToggleComplete = { taskViewModel.updateCompletionStatus(task.id, !task.isCompleted) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarView(
    modifier: Modifier = Modifier,
    currentMonth: Calendar,
    tasksByDate: Map<String, List<Task>>,
    selectedDateMillis: Long,
    onDateSelected: (Long) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    getDateKey: (Long) -> String
) {
    val monthYearFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    val daysInMonth = currentMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
    
    val firstDayOfMonth = (currentMonth.clone() as Calendar).apply {
        set(Calendar.DAY_OF_MONTH, 1)
    }
    // Adjusting so Monday is the first day (0), Sunday is the last (6)
    val dayOfWeekOffset = (firstDayOfMonth.get(Calendar.DAY_OF_WEEK) + 5) % 7

    Column(modifier = modifier.padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPreviousMonth) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft, 
                    contentDescription = "Previous Month",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = monthYearFormat.format(currentMonth.time),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            IconButton(onClick = onNextMonth) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight, 
                    contentDescription = "Next Month",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Weekday labels
        Row(modifier = Modifier.fillMaxWidth()) {
            val weekdays = listOf("M", "T", "W", "T", "F", "S", "S")
            weekdays.forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Calendar Grid
        val totalCells = 42 
        val calendarCells = mutableListOf<Calendar?>()
        
        for (i in 0 until dayOfWeekOffset) {
            calendarCells.add(null)
        }
        for (i in 1..daysInMonth) {
            val date = (currentMonth.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, i)
            }
            calendarCells.add(date)
        }
        while (calendarCells.size < totalCells) {
            calendarCells.add(null)
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.height(320.dp),
            userScrollEnabled = false
        ) {
            items(calendarCells) { date ->
                if (date != null) {
                    val isSelected = getDateKey(date.timeInMillis) == getDateKey(selectedDateMillis)
                    val tasks = tasksByDate[getDateKey(date.timeInMillis)] ?: emptyList()
                    val taskCount = tasks.size
                    
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .padding(2.dp)
                            .clickable { onDateSelected(date.timeInMillis) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                            )
                        }

                        Text(
                            text = date.get(Calendar.DAY_OF_MONTH).toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary 
                                    else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                        
                        if (taskCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 2.dp, y = (-2).dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.onPrimary 
                                        else MaterialTheme.colorScheme.secondary
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = taskCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary 
                                            else MaterialTheme.colorScheme.onSecondary
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.aspectRatio(1f))
                }
            }
        }
    }
}
