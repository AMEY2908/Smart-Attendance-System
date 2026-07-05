package com.example.smartattendance.data.models

import java.util.Date
import java.util.UUID

data class AttendanceRecord(
    val id: String = UUID.randomUUID().toString(),
    val studentId: String,
    val studentName: String,
    val courseId: String,
    val courseName: String,
    val teacherId: String,
    val teacherName: String,
    val timestamp: Long = System.currentTimeMillis(),
    val date: String,  // Format: yyyy-MM-dd
    val time: String,  // Format: HH:mm:ss
    val status: AttendanceStatus,
    val location: LocationData? = null,
    val qrCodeData: String? = null,  // The QR content that was scanned
    val markedBy: MarkedBy = MarkedBy.STUDENT
)

enum class AttendanceStatus {
    PRESENT,
    ABSENT,
    LATE,
    EXCUSED
}

enum class MarkedBy {
    STUDENT,
    TEACHER,  // For manual marking
    SYSTEM     // For auto-marking
}

data class LocationData(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float,
    val isWithinGeofence: Boolean
)

// For displaying in UI
data class AttendanceSummary(
    val courseName: String,
    val totalClasses: Int,
    val presentCount: Int,
    val absentCount: Int,
    val lateCount: Int,
    val attendancePercentage: Float
)

// For teacher dashboard
data class TodayAttendance(
    val courseId: String,
    val courseName: String,
    val totalStudents: Int,
    val presentCount: Int,
    val absentCount: Int,
    val attendanceList: List<AttendanceRecord>
)