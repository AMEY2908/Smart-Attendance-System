package com.example.smartattendance.ui.screens

import com.example.smartattendance.data.network.AttendanceRecordDto
import com.example.smartattendance.data.network.CourseDto
import com.example.smartattendance.data.network.CourseAttendanceDto
import com.example.smartattendance.data.network.DayDto
import com.example.smartattendance.data.network.TicketDto

internal fun DayDto.requestOptions(): List<String> {
    if (!closed) return emptyList()
    val choices = listOf("PRESENT", "LATE", "ABSENT") - status
    return if (status == "ABSENT" && !medical) choices + "MEDICAL" else choices
}

internal fun TicketDto.matchesDeskFilter(stateFilter: String, query: String): Boolean {
    if (stateFilter != "ALL" && stateFilter != state) return false
    val term = query.trim()
    if (term.startsWith("#")) return recordId.toString() == term.drop(1).trim()
    return term.isBlank() || student.contains(term, true) || course.contains(term, true) ||
        recordId.toString() == term || day.contains(term) ||
        (if (kind == "MEDICAL") "Medical leave" else "Correction").contains(term, true)
}

internal fun CourseAttendanceDto.belowMinimum(): Boolean =
    total > 0 && attended * 100L < total * (minimum.takeIf { it in 1..99 } ?: 75)

internal fun CourseDto.matchesCourseSearch(text: String): Boolean {
    val term = text.trim()
    return name.contains(term, true) || code.contains(term, true) ||
        teacherName?.contains(term, true) == true
}

internal fun AttendanceRecordDto.matchesRecordSearch(
    statusFilter: String, text: String
): Boolean {
    val term = text.trim()
    return (statusFilter == "ALL" || statusFilter == status) &&
        (term.isEmpty() || studentName?.contains(term, true) == true || date.contains(term))
}
