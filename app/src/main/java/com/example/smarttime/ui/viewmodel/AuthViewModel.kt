package com.example.smarttime.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.smarttime.data.datastore.UserSessionManager
import com.example.smarttime.data.local.SmartTimeDatabase
import com.example.smarttime.data.repository.AuthRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: AuthRepository
    private val sessionManager: UserSessionManager
    
    val isLoggedIn: StateFlow<Boolean?>
    val selectedLanguage: StateFlow<String?>
    val rememberMe: StateFlow<Boolean>

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    init {
        val db = SmartTimeDatabase.getDatabase(application)
        sessionManager = UserSessionManager(application)
        repository = AuthRepository(db.userDao(), sessionManager)
        
        rememberMe = sessionManager.rememberMe.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = false
        )

        // Initial check for session persistence
        runBlocking {
            if (!sessionManager.rememberMe.first()) {
                repository.logout()
            }
        }

        isLoggedIn = repository.isLoggedIn.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null
        )

        selectedLanguage = sessionManager.language.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null
        )
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch {
            sessionManager.saveLanguage(lang)
        }
    }

    fun toggleRememberMe(remember: Boolean) {
        viewModelScope.launch {
            sessionManager.saveRememberMe(remember)
        }
    }

    fun register(username: String, password: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            val result = repository.register(username, password)
            if (result.isSuccess) {
                _authState.value = AuthState.Success
            } else {
                val errorResId = when (result.exceptionOrNull()?.message) {
                    "User with this username already exists" -> com.example.smarttime.R.string.error_user_exists
                    else -> com.example.smarttime.R.string.error_register_failed
                }
                _authState.value = AuthState.Error(errorResId)
            }
        }
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            val result = repository.login(username, password)
            if (result.isSuccess) {
                _authState.value = AuthState.Success
            } else {
                val errorMessage = result.exceptionOrNull()?.message
                val errorResId = when (errorMessage) {
                    "Invalid username or password" -> com.example.smarttime.R.string.error_login_failed
                    else -> com.example.smarttime.R.string.error_unknown
                }
                _authState.value = AuthState.Error(errorResId)
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
        }
    }

    fun resetState() {
        _authState.value = AuthState.Idle
    }

    sealed class AuthState {
        object Idle : AuthState()
        object Loading : AuthState()
        object Success : AuthState()
        data class Error(val messageResId: Int) : AuthState()
    }
}
