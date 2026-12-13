package com.example.smartattendance.ui.screens

import android.os.SystemClock
import androidx.lifecycle.ViewModel

@dagger.hilt.android.lifecycle.HiltViewModel
class QrSessionViewModel @javax.inject.Inject constructor() : ViewModel() {
    private val deadlines = mutableMapOf<Long, Long>()
    fun store(courseId: Long, seconds: Long) {
        deadlines[courseId] = SystemClock.elapsedRealtime() + seconds * 1000
    }
    fun remaining(courseId: Long): Int =
        (((deadlines[courseId] ?: 0L) - SystemClock.elapsedRealtime() + 999) / 1000).coerceAtLeast(0).toInt()
}
