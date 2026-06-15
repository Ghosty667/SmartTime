package com.example.smarttime.data.local.dao

import androidx.room.*
import com.example.smarttime.data.local.entity.Task
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE userId = :userId ORDER BY deadline ASC")
    fun getAllTasks(userId: Int): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE userId = :userId ORDER BY deadline ASC")
    suspend fun getAllTasksSync(userId: Int): List<Task>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Int): Task?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task): Long

    @Update
    suspend fun updateTask(task: Task)

    @Delete
    suspend fun deleteTask(task: Task)

    @Query("UPDATE tasks SET isCompleted = :isCompleted WHERE id = :id")
    suspend fun updateCompletionStatus(id: Int, isCompleted: Boolean)

    @Query("SELECT * FROM tasks WHERE userId = :userId AND isSystem = 1 AND category = :category LIMIT 1")
    suspend fun getSystemTask(userId: Int, category: String): Task?
}
