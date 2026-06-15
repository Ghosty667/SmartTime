package com.example.smarttime.data.repository

import com.example.smarttime.data.datastore.UserSessionManager
import com.example.smarttime.data.local.dao.UserDao
import com.example.smarttime.data.local.entity.User
import kotlinx.coroutines.flow.Flow

class AuthRepository(
    private val userDao: UserDao,
    private val sessionManager: UserSessionManager
) {
    val isLoggedIn: Flow<Boolean> = sessionManager.isLoggedIn
    val currentUserId: Flow<Int?> = sessionManager.userId

    suspend fun register(username: String, password: String): Result<User> {
        val existingUser = userDao.getUserByUsername(username)
        if (existingUser != null) {
            return Result.failure(Exception("User with this username already exists"))
        }
        
        val newUser = User(
            username = username,
            passwordHash = password
        )
        val id = userDao.insertUser(newUser)
        val registeredUser = newUser.copy(id = id.toInt())
        sessionManager.saveSession(registeredUser.id)
        return Result.success(registeredUser)
    }

    suspend fun login(username: String, password: String): Result<User> {
        val user = userDao.getUserByUsername(username)
        if (user == null || user.passwordHash != password) {
            return Result.failure(Exception("Invalid username or password"))
        }
        
        sessionManager.saveSession(user.id)
        return Result.success(user)
    }

    suspend fun logout() {
        sessionManager.clearSession()
    }

    suspend fun getCurrentUser(id: Int): User? {
        return userDao.getUserById(id)
    }

    fun getCurrentUserFlow(id: Int): Flow<User?> {
        return userDao.getUserByIdFlow(id)
    }

    suspend fun updateUser(user: User) {
        userDao.updateUser(user)
    }
}
