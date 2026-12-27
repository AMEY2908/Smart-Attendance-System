package com.example.smartattendance.ui.screens

import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.delay
import android.os.SystemClock
import android.location.Location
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

private const val FIX_REUSE_NANOS = 20_000_000_000L

/** A fix taken before scanning may be reused briefly. The server still checks its age and distance. */
internal fun reusableFix(ageNanos: Long): Boolean = ageNanos in 0L..FIX_REUSE_NANOS

@HiltViewModel
class QrScannerViewModel @Inject constructor(private val repository: SmartAttendanceRepository, private val locationRepository: LocationRepository) : ViewModel() {
    private val _state = MutableStateFlow(QrScanState())
    val state = _state.asStateFlow()
    private val _located = MutableStateFlow(false)
    val located = _located.asStateFlow()
    private val locating = Mutex()
    private var fix: Location? = null

    private fun age(value: Location) = SystemClock.elapsedRealtimeNanos() - value.elapsedRealtimeNanos
    private fun readyFix(): Location? = fix?.takeIf { reusableFix(age(it)) }

    // A scan uses a ready fix at once, even while a newer one is being fetched.
    private suspend fun locate(): Location = readyFix() ?: locating.withLock {
        readyFix() ?: locationRepository.currentLocation().also { fix = it }
    }
    private suspend fun renewFix() = locating.withLock {
        if (fix?.let { age(it) in 0L..FIX_REUSE_NANOS / 2 } != true) fix = locationRepository.currentLocation()
    }

    /** Runs only while the scanner is visible, so the QR can be sent before it rotates. */
    suspend fun keepLocationReady() {
        try {
            while (true) {
                _located.value = try { renewFix(); true } catch (e: CancellationException) { throw e } catch (_: Exception) { readyFix() != null }
                delay(3000)
            }
        } finally { _located.value = false }
    }

    fun scan(token: String, studentId: Long?, courseId: Long?) {
        val old = _state.value
        if (old.processing || old.message != null) return
        if (studentId == null || courseId == null) { _state.value = QrScanState(message = "Invalid student session. Please log in again."); return }
        _state.value = QrScanState(processing = true)
        viewModelScope.launch {
            val location = try { locate() } catch (e: CancellationException) { throw e } catch (e: Exception) {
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
