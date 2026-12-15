package com.example.smartattendance.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartattendance.data.network.RetrofitClient
import com.example.smartattendance.data.repository.ApiResult
import com.example.smartattendance.data.repository.SmartAttendanceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LoginUiState(val loading: Boolean = false, val error: String? = null, val destination: Pair<String, String>? = null)

@HiltViewModel
class LoginViewModel @Inject constructor(private val repository: SmartAttendanceRepository) : ViewModel() {
    private val _state = MutableStateFlow(LoginUiState())
    val state = _state.asStateFlow()
    fun clearError() { _state.value = _state.value.copy(error = null) }
    fun consumeDestination() { _state.value = _state.value.copy(destination = null) }
    fun login(email: String, password: String) {
        if (_state.value.loading || _state.value.destination != null) return
        if (email.isBlank() || password.isBlank()) {
            _state.value = LoginUiState(error = "Please fill in all fields.")
            return
        }
        _state.value = LoginUiState(loading = true)
        viewModelScope.launch {
            _state.value = when (val result = repository.login(email.trim(), password)) {
                is ApiResult.Success -> {
                    RetrofitClient.authToken = result.data.token
                    LoginUiState(destination = result.data.user.role.lowercase() to result.data.user.id.toString())
                }
                is ApiResult.Error -> LoginUiState(error = result.message)
            }
        }
    }
}
