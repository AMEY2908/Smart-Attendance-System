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
class CourseDetailsViewModel @Inject constructor(private val repository: SmartAttendanceRepository) : ViewModel() {
    var course by mutableStateOf<CourseDto?>(null)
    var stats by mutableStateOf<CourseStatsDto?>(null)
    var statsError by mutableStateOf<String?>(null)
    var isLoading by mutableStateOf(true)
    var loadError by mutableStateOf<String?>(null)
    suspend fun load(cId: Long) {
        isLoading = true
        when (val courseResult = repository.getCourse(cId)) {
            is ApiResult.Success -> { course = courseResult.data; loadError = null }
            is ApiResult.Error -> loadError = courseResult.message
        }
        isLoading = false
    }
    suspend fun poll(cId: Long) {
        while (true) {
            when (val result = repository.getCourseStats(cId)) {
                is ApiResult.Success -> { stats = result.data; statsError = null }
                is ApiResult.Error -> statsError = result.message
            }
            delay(5000)
        }
    }
    suspend fun activeQr(courseId: Long) = repository.activeQr(courseId)
    suspend fun closeQr(courseId: Long) = repository.closeQr(courseId)
    suspend fun generateQr(courseId: Long, teacherId: Long) = repository.generateQr(courseId, teacherId)
}
