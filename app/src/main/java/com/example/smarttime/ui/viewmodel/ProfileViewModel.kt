package com.example.smarttime.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.smarttime.data.datastore.UserSessionManager
import com.example.smarttime.data.local.SmartTimeDatabase
import com.example.smarttime.data.local.entity.User
import com.example.smarttime.data.repository.AuthRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: AuthRepository
    private val sessionManager: UserSessionManager = UserSessionManager(application)
    
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    init {
        val db = SmartTimeDatabase.getDatabase(application)
        repository = AuthRepository(db.userDao(), sessionManager)
        
        sessionManager.userId
            .flatMapLatest { id ->
                if (id != null) {
                    repository.getCurrentUserFlow(id)
                } else {
                    flowOf(null)
                }
            }
            .onEach { _currentUser.value = it }
            .launchIn(viewModelScope)
    }

    fun updateAvatar(uriString: String) {
        viewModelScope.launch {
            val user = _currentUser.value ?: return@launch
            
            val savedUri = try {
                val context = getApplication<Application>().applicationContext
                val contentUri = Uri.parse(uriString)
                
                // Удаляем старые аватары этого пользователя
                context.filesDir.listFiles { _, name -> 
                    name.startsWith("profile_picture_${user.id}") 
                }?.forEach { it.delete() }
                
                // Создаем уникальное имя файла для предотвращения кэширования старого изображения
                val filename = "profile_picture_${user.id}_${System.currentTimeMillis()}.jpg"
                val file = File(context.filesDir, filename)
                
                context.contentResolver.openInputStream(contentUri)?.use { input ->
                    file.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                Uri.fromFile(file).toString()
            } catch (e: Exception) {
                e.printStackTrace()
                uriString
            }

            val updatedUser = user.copy(profilePictureUri = savedUri)
            repository.updateUser(updatedUser)
        }
    }

    fun updateUsername(newUsername: String) {
        viewModelScope.launch {
            val user = _currentUser.value ?: return@launch
            repository.updateUser(user.copy(username = newUsername))
        }
    }

    fun updatePassword(newPassword: String) {
        viewModelScope.launch {
            val user = _currentUser.value ?: return@launch
            repository.updateUser(user.copy(passwordHash = newPassword))
        }
    }

    fun updateTheme(newTheme: String) {
        viewModelScope.launch {
            val user = _currentUser.value ?: return@launch
            repository.updateUser(user.copy(theme = newTheme))
        }
    }

    fun updateLanguage(newLanguage: String) {
        viewModelScope.launch {
            val user = _currentUser.value ?: return@launch
            repository.updateUser(user.copy(language = newLanguage))
            sessionManager.saveLanguage(newLanguage)
        }
    }

    fun updateAccentColor(color: Int) {
        viewModelScope.launch {
            val user = _currentUser.value ?: return@launch
            repository.updateUser(user.copy(accentColor = color))
        }
    }
}
