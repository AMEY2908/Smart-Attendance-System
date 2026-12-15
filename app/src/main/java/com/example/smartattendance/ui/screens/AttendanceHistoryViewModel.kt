package com.example.smartattendance.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartattendance.data.network.AttendanceRecordDto
import com.example.smartattendance.data.repository.ApiResult
import com.example.smartattendance.data.repository.SmartAttendanceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AttendanceHistoryState(val records: List<AttendanceRecordDto> = emptyList(), val loading: Boolean = true, val error: String? = null)

@HiltViewModel
class AttendanceHistoryViewModel @Inject constructor(private val repository: SmartAttendanceRepository) : ViewModel() {
    private val _state = MutableStateFlow(AttendanceHistoryState())
    val state = _state.asStateFlow()
    private var job: Job? = null
    fun load(userId: Long?) {
        job?.cancel()
        _state.value = AttendanceHistoryState()
        if (userId == null) { _state.value = AttendanceHistoryState(loading = false, error = "Invalid user session"); return }
        job = viewModelScope.launch {
            _state.value = when (val result = repository.getAttendanceHistory(userId)) {
                is ApiResult.Success -> AttendanceHistoryState(result.data, false)
                is ApiResult.Error -> AttendanceHistoryState(loading = false, error = result.message)
            }
        }
    }
}
