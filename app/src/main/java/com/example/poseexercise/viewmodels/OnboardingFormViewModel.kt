package com.example.poseexercise.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.poseexercise.network.ApiError
import com.example.poseexercise.network.dto.OnboardingDto
import com.example.poseexercise.network.dto.UpdateOnboardingRequest
import com.example.poseexercise.repository.OnboardingRepository
import kotlinx.coroutines.launch

class OnboardingFormViewModel(
    private val repo: OnboardingRepository = OnboardingRepository()
) : ViewModel() {

    sealed class UiState {
        object Idle : UiState()
        object Loading : UiState()
        data class Success(val message: String?) : UiState()
        data class Error(val message: String) : UiState()
    }

    private val _existing = MutableLiveData<OnboardingDto?>()
    val existing: LiveData<OnboardingDto?> = _existing

    private val _state = MutableLiveData<UiState>(UiState.Idle)
    val state: LiveData<UiState> = _state

    fun load() {
        viewModelScope.launch {
            try {
                _existing.value = repo.fetch()
            } catch (_: Exception) { /* leave null */ }
        }
    }

    fun save(body: UpdateOnboardingRequest) {
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                val updated = repo.update(body)
                _existing.value = updated
                _state.value = UiState.Success("Saved")
            } catch (e: ApiError) {
                _state.value = UiState.Error(e.message ?: "Save failed")
            } catch (e: Exception) {
                _state.value = UiState.Error(e.message ?: "Save failed")
            }
        }
    }

    fun complete() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                repo.complete()
                _state.value = UiState.Success("Onboarding completed")
            } catch (e: ApiError) {
                _state.value = UiState.Error(e.message ?: "Could not complete")
            } catch (e: Exception) {
                _state.value = UiState.Error(e.message ?: "Could not complete")
            }
        }
    }

    fun reset() { _state.value = UiState.Idle }
}
