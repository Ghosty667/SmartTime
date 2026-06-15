package com.example.smarttime.ui.screens.timer

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.example.smarttime.R
import com.example.smarttime.data.local.entity.Task
import com.example.smarttime.ui.viewmodel.TaskViewModel
import com.example.smarttime.ui.viewmodel.TimerViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TimerScreen(
    timerViewModel: TimerViewModel,
    taskViewModel: TaskViewModel
) {
    val timerState by timerViewModel.timerState.collectAsState()
    val tasks by taskViewModel.allTasks.collectAsState()
    var showSettings by remember { mutableStateOf(false) }

    val totalDuration = when (timerState.timerType) {
        TimerViewModel.TimerType.FOCUS -> timerState.focusDuration
        TimerViewModel.TimerType.SHORT_BREAK -> timerState.shortBreakDuration
        TimerViewModel.TimerType.LONG_BREAK -> timerState.longBreakDuration
    }

    val progress by animateFloatAsState(
        targetValue = if (totalDuration > 0) timerState.timeLeft.toFloat() / totalDuration else 0f,
        animationSpec = if (timerState.isRunning) {
            tween(durationMillis = 1000, easing = LinearEasing)
        } else {
            spring(stiffness = Spring.StiffnessLow)
        },
        label = "Timer Progress"
    )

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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Верхняя панель: Название сессии и Настройки
                Box(
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when(timerState.timerType) {
                            TimerViewModel.TimerType.FOCUS -> stringResource(R.string.timer_session_focus)
                            else -> stringResource(R.string.timer_session_break)
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (timerState.timerType == TimerViewModel.TimerType.FOCUS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    )
                    IconButton(
                        onClick = { showSettings = true },
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        Icon(
                            Icons.Default.Settings, 
                            contentDescription = stringResource(R.string.timer_settings_title),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Таймер: Умеренный размер (65% ширины)
                BoxWithConstraints(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth(0.65f) 
                        .aspectRatio(1f)
                ) {
                    val size = minOf(maxWidth, maxHeight)
                    Box(modifier = Modifier.size(size)) {
                        CircularProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxSize(),
                            strokeWidth = (size.value * 0.06).dp,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Text(
                                text = formatTime(timerState.timeLeft),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = (size.value * 0.22).sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height((size.value * 0.02).dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy((size.value * 0.06).dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { timerViewModel.resetTimer() },
                                    modifier = Modifier.size((size.value * 0.16).dp)
                                ) {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = stringResource(R.string.btn_reset),
                                        modifier = Modifier.size((size.value * 0.09).dp)
                                    )
                                }

                                FloatingActionButton(
                                    onClick = {
                                        if (timerState.isRunning) timerViewModel.pauseTimer() else timerViewModel.startTimer()
                                    },
                                    containerColor = if (timerState.isRunning) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primary,
                                    contentColor = if (timerState.isRunning) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size((size.value * 0.20).dp),
                                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp)
                                ) {
                                    Icon(
                                        if (timerState.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = stringResource(if (timerState.isRunning) R.string.btn_stop else R.string.btn_start),
                                        modifier = Modifier.size((size.value * 0.12).dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(40.dp))

                // Выбор типа таймера: Снизу, по центру и крупнее
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 4.dp)
                ) {
                    TimerViewModel.TimerType.entries.forEachIndexed { index, type ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = TimerViewModel.TimerType.entries.size),
                            onClick = { timerViewModel.setTimerType(type) },
                            selected = timerState.timerType == type,
                            label = {
                                Text(
                                    text = when(type) {
                                        TimerViewModel.TimerType.FOCUS -> stringResource(R.string.timer_tab_focus)
                                        TimerViewModel.TimerType.SHORT_BREAK -> stringResource(R.string.timer_tab_short)
                                        TimerViewModel.TimerType.LONG_BREAK -> stringResource(R.string.timer_tab_long)
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            },
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                inactiveContainerColor = MaterialTheme.colorScheme.surface,
                                inactiveBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = stringResource(R.string.timer_select_task),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.Start)
                        .padding(bottom = 8.dp)
                )

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(
                        items = tasks.filter { !it.isCompleted },
                        key = { it.id },
                        contentType = { "task_selection" }
                    ) { task ->
                        TaskSelectionItem(
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(250),
                                placementSpec = spring(stiffness = Spring.StiffnessLow),
                                fadeOutSpec = tween(250)
                            ),
                            task = task,
                            isSelected = timerState.selectedTask?.id == task.id,
                            onClick = { timerViewModel.selectTask(task) }
                        )
                    }
                }
            }
        }
    }

    if (showSettings) {
        CustomTimerDialog(
            currentFocus = timerState.focusDuration / 60,
            currentShort = timerState.shortBreakDuration / 60,
            currentLong = timerState.longBreakDuration / 60,
            onDismiss = { showSettings = false },
            onSave = { focus, short, long ->
                timerViewModel.updateCustomDurations(
                    focus = focus * 60,
                    shortBreak = short * 60,
                    longBreak = long * 60
                )
                showSettings = false
            }
        )
    }

    if (timerState.isAlarmPlaying) {
        AlertDialog(
            onDismissRequest = { /* Не позволяем закрыть просто так */ },
            title = { Text(stringResource(R.string.timer_session_finished_title)) },
            text = { Text(stringResource(R.string.timer_alarm_playing_desc)) },
            confirmButton = {
                Button(
                    onClick = { timerViewModel.stopAlarm() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.timer_stop_alarm_btn))
                }
            }
        )
    }
}

@Composable
fun CustomTimerDialog(
    currentFocus: Long,
    currentShort: Long,
    currentLong: Long,
    onDismiss: () -> Unit,
    onSave: (Long, Long, Long) -> Unit
) {
    var focus by remember { mutableStateOf(currentFocus.toString()) }
    var short by remember { mutableStateOf(currentShort.toString()) }
    var long by remember { mutableStateOf(currentLong.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.timer_settings_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = focus, onValueChange = { focus = it }, label = { Text(stringResource(R.string.timer_focus_label)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = short, onValueChange = { short = it }, label = { Text(stringResource(R.string.timer_short_break_label)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = long, onValueChange = { long = it }, label = { Text(stringResource(R.string.timer_long_break_label)) }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(focus.toLongOrNull() ?: 25, short.toLongOrNull() ?: 5, long.toLongOrNull() ?: 15)
            }) { Text(stringResource(R.string.save_button)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_button)) }
        }
    )
}

@Composable
fun TaskSelectionItem(
    modifier: Modifier = Modifier,
    task: Task,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        ),
        border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(task.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = task.category,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary
                )
            }
            if (task.totalFocusTime > 0) {
                Text(
                    text = "${task.totalFocusTime / 60}m focus",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

fun formatTime(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remainingSeconds = seconds % 60
    return if (hours > 0) {
        String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, remainingSeconds)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", minutes, remainingSeconds)
    }
}
