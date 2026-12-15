package com.example.smartattendance.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartattendance.data.network.AttendanceStatsDto
import com.example.smartattendance.data.network.CourseDto
import com.example.smartattendance.data.repository.ApiResult
import com.example.smartattendance.data.repository.SmartAttendanceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class StudentDashboardState(val courses: List<CourseDto> = emptyList(), val stats: AttendanceStatsDto? = null, val loading: Boolean = true, val error: String? = null, val name: String? = null, val statsLoading: Boolean = true, val statsError: String? = null)

@HiltViewModel
class StudentDashboardViewModel @Inject constructor(private val repository: SmartAttendanceRepository) : ViewModel() {
    private val _state = MutableStateFlow(StudentDashboardState())
    val state = _state.asStateFlow()
    private var job: Job? = null
    private var loadedId: Long? = null
    fun load(id: Long?) {
        job?.cancel()
        if (loadedId != id) _state.value = StudentDashboardState()
        loadedId = id
        _state.value = _state.value.copy(loading = true, statsLoading = true, error = null, statsError = null)
        if (id == null) { _state.value = StudentDashboardState(loading = false, statsLoading = false, error = "Invalid user session", statsError = "Invalid user session"); return }
        job = viewModelScope.launch {
            when (val result = repository.getCoursesForStudent(id)) {
                is ApiResult.Success -> _state.value = _state.value.copy(courses = result.data, loading = false)
                is ApiResult.Error -> _state.value = _state.value.copy(error = result.message, loading = false)
            }
            when (val result = repository.getAttendanceStats(id)) {
                is ApiResult.Success -> _state.value = _state.value.copy(stats = result.data, statsLoading = false)
                is ApiResult.Error -> _state.value = _state.value.copy(statsLoading = false, statsError = result.message)
            }
            when (val result = repository.getUser(id)) {
                is ApiResult.Success -> _state.value = _state.value.copy(name = result.data.name.split(" ").firstOrNull())
                is ApiResult.Error -> Unit
            }
        }
    }
}
