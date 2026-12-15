package com.example.smartattendance.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartattendance.data.repository.ApiResult
import com.example.smartattendance.data.repository.SmartAttendanceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

import com.example.smartattendance.data.network.NotificationDto

data class NotificationsState(val items: List<NotificationDto> = emptyList(), val loading: Boolean = true, val error: String? = null)
@HiltViewModel
class NotificationsViewModel @Inject constructor(private val repository: SmartAttendanceRepository) : ViewModel() {
    private val _state = MutableStateFlow(NotificationsState())
    val state = _state.asStateFlow()
    private var busy = false
    fun load(id: Long) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            _state.value = when (val result = repository.getNotifications(id)) {
                is ApiResult.Success -> NotificationsState(result.data, false)
                is ApiResult.Error -> NotificationsState(loading = false, error = result.message)
            }
            busy = false
        }
    }
    fun markRead(id: Long) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            when (val result = repository.markAllNotificationsRead(id)) {
                is ApiResult.Success -> _state.value = _state.value.copy(items = _state.value.items.map { it.copy(isRead = true) }, error = null)
                is ApiResult.Error -> _state.value = _state.value.copy(error = result.message)
            }
            busy = false
        }
    }
    fun markNotificationRead(index: Int) {
        _state.value = _state.value.copy(
            items = _state.value.items.mapIndexed { i, notification ->
                if (i == index) {
                    notification.copy(isRead = true)
                } else {
                    notification
                }
            }
        )
    }
}
