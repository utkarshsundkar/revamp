package com.example.poseexercise.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.poseexercise.network.ApiError
import com.example.poseexercise.repository.AuthRepository
import kotlinx.coroutines.launch

class AuthViewModel(
    private val repo: AuthRepository = AuthRepository()
) : ViewModel() {

    sealed class UiState {
        object Idle : UiState()
        object Loading : UiState()
        data class OtpSent(val message: String) : UiState()
        data class Success(val message: String?, val user: com.example.poseexercise.network.dto.UserDto? = null) : UiState()
        data class Error(val message: String) : UiState()
    }

    private val _state = MutableLiveData<UiState>(UiState.Idle)
    val state: LiveData<UiState> = _state

    private val _emailExists = MutableLiveData<Boolean?>()
    val emailExists: LiveData<Boolean?> = _emailExists

    fun login(email: String, password: String) {
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                val user = repo.login(email.trim(), password)
                _state.value = UiState.Success("Logged in", user)
            } catch (e: ApiError) {
                _state.value = UiState.Error(e.message ?: "Login failed")
            } catch (e: Exception) {
                _state.value = UiState.Error(e.message ?: "Login failed")
            }
        }
    }

    fun register(username: String, email: String, password: String) {
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                val user = repo.register(username.trim(), email.trim(), password)
                _state.value = UiState.Success("Account created", user)
            } catch (e: ApiError) {
                _state.value = UiState.Error(e.message ?: "Registration failed")
            } catch (e: Exception) {
                _state.value = UiState.Error(e.message ?: "Registration failed")
            }
        }
    }

    fun requestOtp(email: String) {
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                val msg = repo.requestOtp(email.trim())
                _state.value = UiState.OtpSent(msg)
            } catch (e: ApiError) {
                _state.value = UiState.Error(e.message ?: "Failed to send OTP")
            } catch (e: Exception) {
                _state.value = UiState.Error(e.message ?: "Failed to send OTP")
            }
        }
    }

    fun mojoAuth(email: String, name: String?, mojoToken: String?) {
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                val user = repo.mojoAuth(email.trim(), name?.trim(), mojoToken)
                _state.value = UiState.Success("Authenticated", user)
            } catch (e: ApiError) {
                _state.value = UiState.Error(e.message ?: "OTP auth failed")
            } catch (e: Exception) {
                _state.value = UiState.Error(e.message ?: "OTP auth failed")
            }
        }
    }

    fun googleAuth(idToken: String, name: String? = null, email: String? = null) {
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                val user = repo.googleAuth(idToken, name, email)
                _state.value = UiState.Success("Google Authentication Successful", user)
            } catch (e: ApiError) {
                _state.value = UiState.Error(e.message ?: "Google Sign-In failed")
            } catch (e: Exception) {
                _state.value = UiState.Error(e.message ?: "Google Sign-In failed")
            }
        }
    }

    fun checkEmail(email: String) {
        viewModelScope.launch {
            try {
                _emailExists.value = repo.checkEmail(email.trim())?.exists
            } catch (_: Exception) {
                _emailExists.value = null
            }
        }
    }

    fun changePassword(email: String, newPassword: String) {
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                repo.changePassword(email.trim(), newPassword)
                _state.value = UiState.Success("Password updated")
            } catch (e: ApiError) {
                _state.value = UiState.Error(e.message ?: "Could not change password")
            } catch (e: Exception) {
                _state.value = UiState.Error(e.message ?: "Could not change password")
            }
        }
    }

    fun resetState() { _state.value = UiState.Idle }
}
