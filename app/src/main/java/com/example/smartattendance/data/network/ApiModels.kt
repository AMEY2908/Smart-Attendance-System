package com.example.smartattendance.data.network

// ---- Auth ----
class RefreshRequest(val refreshToken: String)
class LoginRequest(
    val email: String,
    val password: String
)

class LoginResponse(
    val token: String,
    val refreshToken: String,
    val user: UserDto
)

data class UserDto(
    val id: Long,
    val email: String,
    val name: String,
    val role: String,
    val rollNumber: String? = null,
    val department: String? = null,
    val semester: Int? = null,
    val employeeId: String? = null,
    val phoneNumber: String? = null
)

// ---- Courses ----
data class CourseDto(
    val id: Long,
    val code: String,
    val name: String,
    val department: String? = null,
    val credits: Int? = null,
    val teacherName: String? = null,
    val dayOfWeek: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val roomNumber: String? = null,
    val building: String? = null
)

// ---- QR ----
class GenerateQrRequest(
    val accuracyMeters: Float,
    val capturedAtMs: Long,
    val courseId: Long,
    val teacherId: Long,
    val latitude: Double,
    val longitude: Double
)

class GenerateQrResponse(
    val token: String,
    val expiresInSeconds: Long,
    val expiresAt: String,
    val rotatesInMs:Long=0
)

class ScanQrRequest(
    val courseId: Long,
    val accuracyMeters: Float,
    val capturedAtMs: Long,
    val token: String,
    val studentId: Long,
    val latitude: Double? = null,
    val longitude: Double? = null
)

data class ScanQrResponse(
    val success: Boolean,
    val message: String,
    val courseName: String? = null,
    val status: String? = null,
    val markedAt: String? = null
)

// ---- Attendance ----
data class AttendanceRecordDto(
    val id: Long,
    val studentName: String? = null,
    val courseName: String,
    val courseCode: String,
    val status: String,
    val date: String,
    val time: String
)

data class AttendanceStatsDto(
    val totalSessions: Long,
    val presentCount: Long,
    val absentCount: Long,
    val overallPercentage: Double,
    val perCourse: List<CourseAttendanceDto>
)

data class CourseAttendanceDto(
    val courseName: String,
    val attended: Long,
    val total: Long,
    val percentage: Double,
    val minimum:Int=75
)

// ---- Manual attendance correction ----
data class ManualAttendanceRequest(
    val status: String
)

// ---- Profile update ----
data class UpdateProfileRequest(
    val name: String? = null,
    val phoneNumber: String? = null,
    val department: String? = null
)

// ---- Notifications ----
data class NotificationDto(
    val id: Long,
    val title: String,
    val message: String,
    val type: String,
    val timestamp: String,
    val isRead: Boolean
)

 data class CourseStatsDto(val enrolledStudents: Long, val date: String, val sessionId: Long?, val sessionOpen: Boolean, val present: Long, val absent: Long, val late: Long, val unmarked: Long, val percentage: Double?, val weekly: List<DayStatsDto>)
 data class DayStatsDto(val date: String, val present: Long, val total: Long, val percentage: Double?)
