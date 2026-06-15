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
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
class SchedulingViewModel(application: Application) : AndroidViewModel(application) {
    private val taskDao = SmartTimeDatabase.getDatabase(application).taskDao()
    private val sessionManager = UserSessionManager(application)
    
    private val _selectedDate = MutableStateFlow(System.currentTimeMillis())
    val selectedDate: StateFlow<Long> = _selectedDate.asStateFlow()

    private val _currentMonth = MutableStateFlow(Calendar.getInstance())
    val currentMonth: StateFlow<Calendar> = _currentMonth.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val _selectedPriority = MutableStateFlow(0)
    val selectedPriority: StateFlow<Int> = _selectedPriority.asStateFlow()

    val tasksByDate: StateFlow<Map<String, List<Task>>> = combine(
        sessionManager.userId,
        _searchQuery,
        _selectedCategory,
        _selectedPriority
    ) { userId, query, category, priority ->
        userId to (Triple(query, category, priority))
    }.flatMapLatest { (userId, filters) ->
        if (userId != null) {
            taskDao.getAllTasks(userId).map { tasks ->
                tasks.filter { !it.isCompleted && !it.isSystem }
                    .filter { task ->
                        val matchesSearch = task.title.contains(filters.first, ignoreCase = true) ||
                                task.description.contains(filters.first, ignoreCase = true)
                        val matchesCategory = filters.second == null || task.category == filters.second
                        val matchesPriority = filters.third == 0 || task.priority == filters.third
                        matchesSearch && matchesCategory && matchesPriority
                    }
                    .groupBy { task -> getDateKey(task.deadline) }
            }
        } else {
            flowOf(emptyMap())
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

    val categories: StateFlow<List<String>> = sessionManager.userId
        .flatMapLatest { userId ->
            if (userId != null) {
                taskDao.getAllTasks(userId).map { tasks ->
                    tasks.filter { !it.isSystem }
                        .map { it.category }
                        .distinct()
                        .filter { it.isNotBlank() }
                }
            } else {
                flowOf(emptyList())
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: String?) {
        _selectedCategory.value = category
    }

    fun setSelectedPriority(priority: Int) {
        _selectedPriority.value = priority
    }

    fun selectDate(dateMillis: Long) {
        _selectedDate.value = dateMillis
    }

    fun nextMonth() {
        val next = (_currentMonth.value.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
        }
        _currentMonth.value = next
    }

    fun previousMonth() {
        val prev = (_currentMonth.value.clone() as Calendar).apply {
            add(Calendar.MONTH, -1)
        }
        _currentMonth.value = prev
    }

    fun getDateKey(millis: Long): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH)}-${cal.get(Calendar.DAY_OF_MONTH)}"
    }
}
