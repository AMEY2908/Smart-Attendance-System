package com.example.smartattendance

import com.example.smartattendance.data.network.CourseDto
import com.example.smartattendance.data.network.ScanQrRequest
import com.example.smartattendance.ui.screens.qrProgress
import com.example.smartattendance.ui.screens.scheduleLabel
import com.example.smartattendance.ui.theme.ThemeMode
import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test

class PhaseFiveTest {
    @Test fun themeFallsBackAndFollowsSystem() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromPreference(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromPreference("invalid"))
        assertTrue(ThemeMode.SYSTEM.isDark(true))
        assertFalse(ThemeMode.SYSTEM.isDark(false))
        assertFalse(ThemeMode.LIGHT.isDark(true))
        assertTrue(ThemeMode.fromPreference("DARK").isDark(false))
    }

    @Test fun qrCountdownUsesActualWindow() {
        assertEquals(0.5f, qrProgress(90, 180), 0f)
        assertEquals(0f, qrProgress(-1, 60), 0f)
        assertEquals(0f, qrProgress(1, 0), 0f)
        assertEquals(1f, qrProgress(60, 30), 0f)
    }

    @Test fun noInventedClassTimes() {
        val course = CourseDto(7, "M", "Math")
        assertEquals("Schedule pending", course.scheduleLabel())
        assertEquals("Starts 10:00", course.copy(startTime = "10:00").scheduleLabel())
    }

    @Test fun scanContractIncludesCourseAndFixMetadata() {
        val body = ScanQrRequest(7, 15f, 123L, "sample", 8, 15.0, 75.0)
        val fields = Gson().toJsonTree(body).asJsonObject
        assertEquals(7, fields["courseId"].asInt)
        assertEquals(123L, fields["capturedAtMs"].asLong)
        assertEquals(15, fields["accuracyMeters"].asInt)
        assertFalse(body.toString().contains("sample"))
    }
}
