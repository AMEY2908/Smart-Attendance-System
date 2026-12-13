package com.example.smartattendance.ui.screens

import androidx.lifecycle.ViewModel
import com.example.smartattendance.data.repository.SmartAttendanceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

// Transitional injection bridge for screens not yet migrated to feature state.
@HiltViewModel
class RepositoryViewModel @Inject constructor(val repository: SmartAttendanceRepository) : ViewModel()
