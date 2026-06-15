package com.example.smarttime.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users", indices = [androidx.room.Index(value = ["username"], unique = true)])
data class User(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val username: String,
    val passwordHash: String,
    val profilePictureUri: String? = null,
    val theme: String = "System", // System, Light, Dark
    val accentColor: Int = 0xFF6200EE.toInt(),
    val language: String = "en",
    val createdAt: Long = System.currentTimeMillis()
)
