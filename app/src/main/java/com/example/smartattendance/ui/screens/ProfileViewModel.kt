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
class ProfileViewModel @Inject constructor(private val repository: SmartAttendanceRepository) : ViewModel() {
    var user by mutableStateOf<UserDto?>(null)
    var isLoading by mutableStateOf(true)
    var loadError by mutableStateOf<String?>(null)
    var isEditing by mutableStateOf(false)
    var editName by mutableStateOf("")
    var editDepartment by mutableStateOf("")
    var editPhone by mutableStateOf("")
    var isSaving by mutableStateOf(false)
    var saveError by mutableStateOf<String?>(null)
    suspend fun load(id: Long) {
        isLoading = true
        when (val result = repository.getUser(id)) {
            is ApiResult.Success -> {
                user = result.data
                editName = result.data.name
                editPhone = result.data.phoneNumber ?: ""
                editDepartment = result.data.department ?: ""
                loadError = null
            }
            is ApiResult.Error -> loadError = result.message
        }
        isLoading = false
    }
    fun save(id: Long, teacher: Boolean) {
        if (isSaving || editName.isBlank()) return
        viewModelScope.launch {
                                                isSaving = true
                                                when (val result = repository.updateUser(id, editName, editPhone, if (teacher) editDepartment.trim() else null)) {
                                                    is ApiResult.Success -> {
                                                        user = result.data
                                                        isEditing = false
                                                        saveError = null
                                                    }
                                                    is ApiResult.Error -> saveError = result.message
                                                }
                                                isSaving = false
        }
    }
}
