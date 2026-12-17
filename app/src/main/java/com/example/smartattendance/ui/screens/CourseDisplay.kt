package com.example.smartattendance.ui.screens

import com.example.smartattendance.data.network.CourseDto

internal fun CourseDto.scheduleLabel(): String {
    val start = startTime?.takeIf { it.isNotBlank() }
    val end = endTime?.takeIf { it.isNotBlank() }
    val time = when {
        start != null && end != null -> "$start – $end"
        start != null -> "Starts $start"
        end != null -> "Ends $end"
        else -> null
    }
    return listOfNotNull(dayOfWeek?.takeIf { it.isNotBlank() }, time)
        .joinToString(" · ").ifBlank { "Schedule pending" }
}

internal fun qrProgress(remaining: Int, initial: Int): Float =
    if (initial <= 0) 0f else (remaining.toFloat() / initial).coerceIn(0f, 1f)
