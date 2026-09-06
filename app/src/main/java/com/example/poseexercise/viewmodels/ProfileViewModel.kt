package com.example.poseexercise.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.poseexercise.network.ApiError
import com.example.poseexercise.network.dto.ActivateTrialResponse
import com.example.poseexercise.network.dto.LeaderboardEntry
import com.example.poseexercise.network.dto.UserDto
import com.example.poseexercise.repository.UserRepository
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val repo: UserRepository = UserRepository()
) : ViewModel() {

    sealed class UiState {
        object Idle : UiState()
        object Loading : UiState()
        data class Success(val message: String?) : UiState()
        data class Error(val message: String) : UiState()
    }

    private val _user = MutableLiveData<UserDto?>()
    val user: LiveData<UserDto?> = _user

    private val _leaderboard = MutableLiveData<List<LeaderboardEntry>>(emptyList())
    val leaderboard: LiveData<List<LeaderboardEntry>> = _leaderboard

    private val _trial = MutableLiveData<ActivateTrialResponse?>()
    val trial: LiveData<ActivateTrialResponse?> = _trial

    private val _state = MutableLiveData<UiState>(UiState.Idle)
    val state: LiveData<UiState> = _state

    fun refresh() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                _user.value = repo.me()
                _leaderboard.value = repo.leaderboard().leaderboard
                _state.value = UiState.Success("Loaded")
            } catch (e: ApiError) {
                _state.value = UiState.Error(e.message ?: "Failed to load profile")
            } catch (e: Exception) {
                _state.value = UiState.Error(e.message ?: "Failed to load profile")
            }
        }
    }

    fun activateTrial() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                _trial.value = repo.activateFreeTrial()
                _state.value = UiState.Success("Trial activated")
            } catch (e: ApiError) {
                _state.value = UiState.Error(e.message ?: "Could not start trial")
            } catch (e: Exception) {
                _state.value = UiState.Error(e.message ?: "Could not start trial")
            }
        }
    }

    fun reset() { _state.value = UiState.Idle }
}
