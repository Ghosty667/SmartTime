package com.example.smarttime.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.smarttime.data.local.entity.User

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun getUserByUsername(username: String): User?

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun getUserById(id: Int): User?

    @Query("SELECT * FROM users WHERE id = :id")
    fun getUserByIdFlow(id: Int): kotlinx.coroutines.flow.Flow<User?>

    @Insert
    suspend fun insertUser(user: User): Long

    @androidx.room.Update
    suspend fun updateUser(user: User)
}
