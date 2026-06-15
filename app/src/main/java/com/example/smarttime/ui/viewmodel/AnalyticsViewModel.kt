package com.example.smarttime.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.smarttime.data.datastore.UserSessionManager
import com.example.smarttime.data.local.SmartTimeDatabase
import com.example.smarttime.data.local.entity.Task
import com.example.smarttime.data.repository.TaskRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class TimeRange {
    WEEK, MONTH, YEAR, CUSTOM
}

@OptIn(ExperimentalCoroutinesApi::class)
class AnalyticsViewModel(application: Application) : AndroidViewModel(application) {
    private val taskDao = SmartTimeDatabase.getDatabase(application).taskDao()
    private val sessionManager = UserSessionManager(application)

    private val _selectedTimeRange = MutableStateFlow(TimeRange.WEEK)
    val selectedTimeRange: StateFlow<TimeRange> = _selectedTimeRange.asStateFlow()

    private val _customDateRange = MutableStateFlow<Pair<Long, Long>?>(null)
    val customDateRange: StateFlow<Pair<Long, Long>?> = _customDateRange.asStateFlow()

    val analyticsState: StateFlow<AnalyticsState> = combine(
        sessionManager.userId,
        _selectedTimeRange,
        _customDateRange
    ) { userId, timeRange, customRange ->
        val now = System.currentTimeMillis()
        val startTime = when (timeRange) {
            TimeRange.WEEK -> now - (7L * 24 * 60 * 60 * 1000)
            TimeRange.MONTH -> now - (30L * 24 * 60 * 60 * 1000)
            TimeRange.YEAR -> now - (365L * 24 * 60 * 60 * 1000)
            TimeRange.CUSTOM -> customRange?.first ?: 0L
        }
        val endTime = when (timeRange) {
            TimeRange.CUSTOM -> customRange?.second?.let { it + (24L * 60 * 60 * 1000) - 1 } ?: Long.MAX_VALUE
            else -> Long.MAX_VALUE
        }
        
        userId to (Filters(startTime, endTime))
    }.flatMapLatest { (userId, filters) ->
        if (userId != null) {
            taskDao.getAllTasks(userId).map { tasks ->
                val filteredTasks = tasks.filter { task ->
                    task.createdAt in filters.startTime..filters.endTime
                }
                calculateStats(filteredTasks)
            }
        } else {
            flowOf(AnalyticsState())
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AnalyticsState()
    )

    private data class Filters(
        val startTime: Long,
        val endTime: Long
    )

    fun setSelectedTimeRange(range: TimeRange) { _selectedTimeRange.value = range }
    fun setCustomDateRange(start: Long, end: Long) { _customDateRange.value = start to end }

    fun refresh() {
    }

    private fun calculateStats(filteredTasks: List<Task>): AnalyticsState {
        val totalTasks = filteredTasks.count { !it.isSystem }
        val completedTasks = filteredTasks.count { it.isCompleted && !it.isSystem }
        val completionRate = if (totalTasks > 0) (completedTasks.toFloat() / totalTasks) * 100 else 0f
        
        val totalFocusTimeSeconds = filteredTasks.sumOf { it.totalFocusTime }
        
        val otherCategoryName = getApplication<Application>().getString(com.example.smarttime.R.string.analytics_category_other)
        val focusTimeByCategory = filteredTasks
            .filter { it.totalFocusTime > 0 }
            .groupBy { if (it.isSystem && it.category == "System") otherCategoryName else it.category }
            .mapValues { entry -> entry.value.sumOf { it.totalFocusTime } }

        val totalBreakTimeSeconds = filteredTasks.sumOf { it.totalBreakTime }

        return AnalyticsState(
            totalTasks = totalTasks,
            completedTasks = completedTasks,
            completionRate = completionRate,
            totalFocusTimeSeconds = totalFocusTimeSeconds,
            totalBreakTimeSeconds = totalBreakTimeSeconds,
            focusTimeByCategory = focusTimeByCategory
        )
    }

    data class AnalyticsState(
        val totalTasks: Int = 0,
        val completedTasks: Int = 0,
        val completionRate: Float = 0f,
        val totalFocusTimeSeconds: Long = 0,
        val totalBreakTimeSeconds: Long = 0,
        val focusTimeByCategory: Map<String, Long> = emptyMap()
    )
}
