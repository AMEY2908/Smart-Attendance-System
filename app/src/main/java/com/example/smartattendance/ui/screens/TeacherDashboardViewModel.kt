package com.example.smartattendance.ui.screens

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartattendance.data.network.*
import com.example.smartattendance.data.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

@HiltViewModel
class TeacherDashboardViewModel @Inject constructor(private val repository: SmartAttendanceRepository) : ViewModel() {
    var courses by mutableStateOf<List<CourseDto>>(emptyList())
    var selectedCourse by mutableStateOf<CourseDto?>(null)
    var attendanceRecords by mutableStateOf<List<AttendanceRecordDto>>(emptyList())
    var isLoadingCourses by mutableStateOf(true)
    var loadError by mutableStateOf<String?>(null)
    var attendanceLoading by mutableStateOf(false)
    var attendanceError by mutableStateOf<String?>(null)
    var lastRefresh by mutableStateOf<String?>(null)
    suspend fun load(teacherId: Long) {
        when (val result =
            repository.getCoursesForTeacher(teacherId)) {
            is ApiResult.Success -> {
                courses = result.data
                selectedCourse = result.data.firstOrNull()
                loadError = null
            }

            is ApiResult.Error -> loadError = result.message
        }
        isLoadingCourses = false
    }

    private var previousCourse: Long? = null
    suspend fun poll(id: Long?) {
        if (previousCourse != id) {
            attendanceRecords = emptyList()
            lastRefresh = null
            attendanceError = null
            previousCourse = id
        }
        if (id == null) return
        while (true) {
            attendanceLoading = true
            when (val result = repository.getCourseAttendance(id)) {
                is ApiResult.Success -> {
                    attendanceRecords = result.data
                    attendanceError = null
                    lastRefresh = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
                }
                is ApiResult.Error -> attendanceError = result.message
            }
            attendanceLoading = false
            delay(5000)
        }
    }

    suspend fun activeQr(courseId: Long) = repository.activeQr(courseId)
    suspend fun closeQr(courseId: Long) = repository.closeQr(courseId)
    suspend fun generateQr(courseId: Long, teacherId: Long) = repository.generateQr(courseId, teacherId)
    suspend fun updateAttendanceStatus(recordId: Long, status: String) = repository.updateAttendanceStatus(recordId, status)
    suspend fun exportAttendanceCsv(courseId: Long) = repository.exportAttendanceCsv(courseId)
}
