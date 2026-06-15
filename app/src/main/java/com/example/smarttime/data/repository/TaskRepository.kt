package com.example.smarttime.data.repository

import com.example.smarttime.data.local.dao.TaskDao
import com.example.smarttime.data.local.entity.Task
import kotlinx.coroutines.flow.Flow

class TaskRepository(private val taskDao: TaskDao, private val userId: Int) {
    val allTasks: Flow<List<Task>> = taskDao.getAllTasks(userId)

    suspend fun getAllTasksSync(): List<Task> = taskDao.getAllTasksSync(userId)

    suspend fun getTaskById(id: Int): Task? = taskDao.getTaskById(id)

    suspend fun insertTask(task: Task): Long = taskDao.insertTask(task)

    suspend fun updateTask(task: Task) = taskDao.updateTask(task)

    suspend fun deleteTask(task: Task) = taskDao.deleteTask(task)

    suspend fun updateCompletionStatus(id: Int, isCompleted: Boolean) = 
        taskDao.updateCompletionStatus(id, isCompleted)

    suspend fun getSystemTask(category: String): Task? = taskDao.getSystemTask(userId, category)
}
