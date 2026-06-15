package com.example.smarttime.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.smarttime.data.datastore.UserSessionManager
import com.example.smarttime.data.local.SmartTimeDatabase
import com.example.smarttime.data.local.entity.Task
import com.example.smarttime.data.repository.TaskRepository
import com.example.smarttime.util.ReminderManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class TaskViewModel(application: Application) : AndroidViewModel(application) {
    private val taskDao = SmartTimeDatabase.getDatabase(application).taskDao()
    private val sessionManager = UserSessionManager(application)
    private val reminderManager = ReminderManager(application)

    val allTasks: StateFlow<List<Task>> = sessionManager.userId
        .flatMapLatest { userId ->
            if (userId != null) {
                taskDao.getAllTasks(userId)
            } else {
                flowOf(emptyList())
            }
        }
        .map { tasks -> tasks.filter { !it.isSystem } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory = _selectedCategory.asStateFlow()

    private val _selectedPriority = MutableStateFlow(0) // 0 for All, 1-Low, 2-Medium, 3-High
    val selectedPriority = _selectedPriority.asStateFlow()

    val categories: StateFlow<List<String>> = allTasks
        .map { tasks -> 
            val baseCategories = listOf("All")
            val taskCategories = tasks.map { it.category }.distinct().filter { it.isNotBlank() && it != "System" && it != "Rest" }.sorted()
            baseCategories + taskCategories
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("All"))

    val currentTasks: StateFlow<List<Task>> = combine(allTasks, _searchQuery, _selectedCategory, _selectedPriority) { tasks, query, category, priority ->
        tasks.filter { !it.isCompleted }
            .filter { it.title.contains(query, ignoreCase = true) || it.category.contains(query, ignoreCase = true) }
            .filter { if (category == "All") true else it.category == category }
            .filter { 
                when (priority) {
                    0 -> true
                    1 -> it.priority <= 1 // Treat 0 and 1 as Low
                    else -> it.priority == priority
                }
            }
            .sortedBy { it.deadline }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)
     .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val completedTasks: StateFlow<List<Task>> = combine(allTasks, _searchQuery, _selectedCategory, _selectedPriority) { tasks, query, category, priority ->
        tasks.filter { it.isCompleted }
            .filter { it.title.contains(query, ignoreCase = true) || it.category.contains(query, ignoreCase = true) }
            .filter { if (category == "All") true else it.category == category }
            .filter { 
                when (priority) {
                    0 -> true
                    1 -> it.priority <= 1
                    else -> it.priority == priority
                }
            }
            .sortedByDescending { it.deadline }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)
     .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setSelectedPriority(priority: Int) {
        _selectedPriority.value = priority
    }

    private suspend fun getRepository(): TaskRepository? {
        val userId = sessionManager.userId.firstOrNull()
        return if (userId != null) TaskRepository(taskDao, userId) else null
    }

    fun insertTask(task: Task) = viewModelScope.launch {
        val userId = sessionManager.userId.firstOrNull() ?: return@launch
        val taskWithUser = task.copy(userId = userId)
        val id = taskDao.insertTask(taskWithUser)
        reminderManager.scheduleReminder(taskWithUser.copy(id = id.toInt()))
    }

    fun updateTask(task: Task) = viewModelScope.launch {
        val userId = sessionManager.userId.firstOrNull() ?: return@launch
        val taskWithUser = task.copy(userId = userId)
        taskDao.updateTask(taskWithUser)
        if (taskWithUser.isCompleted) {
            reminderManager.cancelReminder(taskWithUser.id)
        } else {
            reminderManager.scheduleReminder(taskWithUser)
        }
    }

    fun deleteTask(task: Task) = viewModelScope.launch {
        taskDao.deleteTask(task)
        reminderManager.cancelReminder(task.id)
    }

    fun updateCompletionStatus(id: Int, isCompleted: Boolean) = viewModelScope.launch {
        val task = taskDao.getTaskById(id)
        if (task != null) {
            val updatedTask = task.copy(isCompleted = isCompleted)
            taskDao.updateTask(updatedTask)
            
            if (isCompleted) {
                reminderManager.cancelReminder(id)
            } else {
                reminderManager.scheduleReminder(updatedTask)
            }
        }
    }

    suspend fun getTaskById(id: Int): Task? {
        return taskDao.getTaskById(id)
    }
}
