package com.example.smartattendance.ui.screens

import com.example.smartattendance.data.repository.LocationRepository
import kotlinx.coroutines.CancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartattendance.data.repository.ApiResult
import com.example.smartattendance.data.repository.SmartAttendanceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class QrScanState(val processing: Boolean = false, val message: String? = null, val success: Boolean = false, val progress: String = "Verifying location…")

@HiltViewModel
class QrScannerViewModel @Inject constructor(private val repository: SmartAttendanceRepository, private val locationRepository: LocationRepository) : ViewModel() {
    private val _state = MutableStateFlow(QrScanState())
    val state = _state.asStateFlow()
    fun scan(token: String, studentId: Long?, courseId: Long?) {
        val old = _state.value
        if (old.processing || old.message != null) return
        if (studentId == null || courseId == null) { _state.value = QrScanState(message = "Invalid student session. Please log in again."); return }
        _state.value = QrScanState(processing = true)
        viewModelScope.launch {
            val location = try { locationRepository.currentLocation() } catch (e: CancellationException) { throw e } catch (e: Exception) {
                _state.value = QrScanState(message = e.message ?: "Location unavailable. Please retry.")
                return@launch
            }
            _state.value = QrScanState(processing = true, progress = "Recording attendance…")
            _state.value = when (val result = repository.scanQr(token, studentId, courseId, location)) {
                is ApiResult.Success -> QrScanState(message = result.data.message + (result.data.courseName?.let { " — $it" } ?: ""), success = result.data.success)
                is ApiResult.Error -> QrScanState(message = result.message)
            }
        }
    }
    fun retry() { if (!_state.value.processing && !_state.value.success) _state.value = QrScanState() }
}
