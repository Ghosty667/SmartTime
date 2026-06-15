package com.example.smarttime.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: Int, // Link to the user who owns this task
    val title: String,
    val description: String,
    val deadline: Long, // Timestamp
    val reminderTime: Long? = null, // Timestamp for notification
    val priority: Int, // 1: Low, 2: Medium, 3: High
    val category: String,
    val isCompleted: Boolean = false,
    val totalFocusTime: Long = 0, // Total seconds spent in focus sessions
    val totalBreakTime: Long = 0, // Total seconds spent in break sessions
    val isSystem: Boolean = false, // If true, this is a system task for tracking "Other" time
    val createdAt: Long = System.currentTimeMillis()
)
