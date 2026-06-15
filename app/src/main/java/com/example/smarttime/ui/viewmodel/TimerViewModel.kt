package com.example.smarttime.ui.viewmodel

import android.app.Application
import android.media.Ringtone
import android.media.RingtoneManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.smarttime.data.datastore.UserSessionManager
import com.example.smarttime.data.local.SmartTimeDatabase
import com.example.smarttime.data.local.entity.Task
import com.example.smarttime.data.repository.TaskRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class TimerViewModel(application: Application) : AndroidViewModel(application) {
    private val taskDao = SmartTimeDatabase.getDatabase(application).taskDao()
    private val sessionManager = UserSessionManager(application)
    
    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private var timerJob: Job? = null
    private var selectedTask: Task? = null
    private var currentRingtone: Ringtone? = null

    private suspend fun getRepository(): TaskRepository? {
        val userId = sessionManager.userId.firstOrNull()
        return if (userId != null) TaskRepository(taskDao, userId) else null
    }

    fun selectTask(task: Task) {
        selectedTask = task
        _timerState.update { it.copy(selectedTask = task) }
    }

    fun setTimerType(type: TimerType) {
        pauseTimer()
        _timerState.update { 
            it.copy(
                timerType = type,
                timeLeft = when(type) {
                    TimerType.FOCUS -> it.focusDuration
                    TimerType.SHORT_BREAK -> it.shortBreakDuration
                    TimerType.LONG_BREAK -> it.longBreakDuration
                }
            )
        }
    }

    fun updateCustomDurations(focus: Long? = null, shortBreak: Long? = null, longBreak: Long? = null) {
        _timerState.update { currentState ->
            currentState.copy(
                focusDuration = focus ?: currentState.focusDuration,
                shortBreakDuration = shortBreak ?: currentState.shortBreakDuration,
                longBreakDuration = longBreak ?: currentState.longBreakDuration,
                timeLeft = when(currentState.timerType) {
                    TimerType.FOCUS -> focus ?: currentState.timeLeft
                    TimerType.SHORT_BREAK -> shortBreak ?: currentState.timeLeft
                    TimerType.LONG_BREAK -> longBreak ?: currentState.timeLeft
                }
            )
        }
    }

    fun startTimer() {
        if (_timerState.value.isRunning) return
        
        _timerState.update { it.copy(isRunning = true) }
        timerJob = viewModelScope.launch {
            val repository = getRepository()
            val userId = sessionManager.userId.first()
            
            while (_timerState.value.timeLeft > 0 && userId != null) {
                delay(1000L)
                _timerState.update { it.copy(timeLeft = it.timeLeft - 1) }
                
                // Real-time statistics update
                val currentState = _timerState.value
                when (currentState.timerType) {
                    TimerType.FOCUS -> {
                        if (selectedTask != null) {
                            val updatedTask = selectedTask!!.copy(totalFocusTime = selectedTask!!.totalFocusTime + 1)
                            repository?.updateTask(updatedTask)
                            selectedTask = updatedTask
                            _timerState.update { it.copy(selectedTask = updatedTask) }
                        } else {
                            // Tracking "Other" focus time
                            var otherTask = repository?.getSystemTask("System")
                            if (otherTask == null) {
                                val newId = repository?.insertTask(Task(
                                    userId = userId,
                                    title = "Иное",
                                    description = "Автоматически созданная задача для неучтенного времени",
                                    deadline = 0,
                                    priority = 1,
                                    category = "System",
                                    isSystem = true
                                ))
                                otherTask = repository?.getTaskById(newId?.toInt() ?: 0)
                            }
                            if (otherTask != null) {
                                val updatedOther = otherTask.copy(totalFocusTime = otherTask.totalFocusTime + 1)
                                repository?.updateTask(updatedOther)
                            }
                        }
                    }
                    TimerType.SHORT_BREAK, TimerType.LONG_BREAK -> {
                        // All break times must be tracked under a dedicated "Rest" (Отдых) category
                        var restTask = repository?.getSystemTask("Rest")
                        if (restTask == null) {
                            val newId = repository?.insertTask(Task(
                                userId = userId,
                                title = "Отдых",
                                description = "Автоматически созданная задача для учета времени отдыха",
                                deadline = 0,
                                priority = 1,
                                category = "Rest",
                                isSystem = true
                            ))
                            restTask = repository?.getTaskById(newId?.toInt() ?: 0)
                        }
                        if (restTask != null) {
                            val updatedRest = restTask.copy(totalBreakTime = restTask.totalBreakTime + 1)
                            repository?.updateTask(updatedRest)
                            
                            // Also increment break time for the active task if one is selected
                            if (selectedTask != null) {
                                val updatedSelected = selectedTask!!.copy(totalBreakTime = selectedTask!!.totalBreakTime + 1)
                                repository?.updateTask(updatedSelected)
                                selectedTask = updatedSelected
                                _timerState.update { it.copy(selectedTask = updatedSelected) }
                            }
                        }
                    }
                }
            }
            onTimerFinished()
        }
    }

    fun pauseTimer() {
        timerJob?.cancel()
        _timerState.update { it.copy(isRunning = false) }
    }

    fun resetTimer() {
        pauseTimer()
        _timerState.update { 
            val duration = when(it.timerType) {
                TimerType.FOCUS -> it.focusDuration
                TimerType.SHORT_BREAK -> it.shortBreakDuration
                TimerType.LONG_BREAK -> it.longBreakDuration
            }
            it.copy(timeLeft = duration, isRunning = false)
        }
    }

    private fun onTimerFinished() {
        // Play alarm sound
        try {
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            
            currentRingtone = RingtoneManager.getRingtone(getApplication(), alarmUri).apply {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                    isLooping = true
                }
                play()
            }
            _timerState.update { it.copy(isAlarmPlaying = true) }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        viewModelScope.launch {
            // Stats are now updated in real-time in startTimer()
            pauseTimer()
        }
    }

    fun stopAlarm() {
        currentRingtone?.stop()
        currentRingtone = null
        _timerState.update { it.copy(isAlarmPlaying = false) }
    }

    override fun onCleared() {
        super.onCleared()
        stopAlarm()
    }

    enum class TimerType { FOCUS, SHORT_BREAK, LONG_BREAK }

    data class TimerState(
        val timeLeft: Long = 25 * 60L,
        val focusDuration: Long = 25 * 60L,
        val shortBreakDuration: Long = 5 * 60L,
        val longBreakDuration: Long = 15 * 60L,
        val timerType: TimerType = TimerType.FOCUS,
        val isRunning: Boolean = false,
        val isAlarmPlaying: Boolean = false,
        val selectedTask: Task? = null
    )
}
