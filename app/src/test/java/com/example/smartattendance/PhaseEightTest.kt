package com.example.smartattendance.ui.screens

import com.example.smartattendance.data.network.*
import org.junit.Assert.*
import org.junit.Test

class PhaseEightTest {
    private val absence = DayDto(7L, "Networks", "2026-12-02", "10:00", "ABSENT", true, false)
    private val ticket = TicketDto(4L, 7L, "Alex", "Networks", absence.day, "MEDICAL",
        "ABSENT", "ABSENT", "Private text", "PENDING", "")

    @Test fun closedAbsenceAllowsMedicalOnlyOnce() {
        assertEquals(listOf("PRESENT", "LATE", "MEDICAL"), absence.requestOptions())
        assertFalse("MEDICAL" in absence.copy(medical = true).requestOptions())
        assertFalse("MEDICAL" in absence.copy(status = "LATE").requestOptions())
        assertTrue(absence.copy(closed = false).requestOptions().isEmpty())
    }

    @Test fun inboxCombinesStatusWithSearch() {
        assertTrue(ticket.matchesDeskFilter("PENDING", "  alex "))
        assertTrue(ticket.matchesDeskFilter("ALL", "netwo"))
        assertTrue(ticket.matchesDeskFilter("ALL", "medical"))
        assertTrue(ticket.matchesDeskFilter("ALL", "#7"))
        assertFalse(ticket.matchesDeskFilter("APPROVED", "#7"))
        assertFalse(ticket.matchesDeskFilter("ALL", "#2"))
        assertFalse(ticket.matchesDeskFilter("ALL", "Private text"))
    }

    @Test fun exactThresholdAndEmptyCoursesAreNotShortages() {
        val course = CourseAttendanceDto("Networks", 3, 4, 75.0, 75)
        assertFalse(course.belowMinimum())
        assertTrue(course.copy(minimum = 80).belowMinimum())
        assertFalse(course.copy(total = 0, attended = 0).belowMinimum())
        assertTrue(course.copy(total = 10000, attended = 7499).belowMinimum())
    }

    @Test fun courseSearchIncludesTeacherAndCourseCode() {
        val course = CourseDto(4L, "CS201", "Networks", teacherName = "Alex")
        assertTrue(course.matchesCourseSearch("cs2"))
        assertTrue(course.matchesCourseSearch("alex"))
        assertFalse(course.copy(teacherName = null).matchesCourseSearch("alex"))
    }

    @Test fun recordSearchCombinesStatusAndDate() {
        val row = AttendanceRecordDto(10L, null, "Networks", "CS201", "LATE", "2026-12-02", "10:00")
        assertTrue(row.matchesRecordSearch("LATE", "12-02"))
        assertFalse(row.matchesRecordSearch("PRESENT", "12-02"))
        assertTrue(row.copy(studentName = "Alex").matchesRecordSearch("ALL", "ale"))
    }
}
