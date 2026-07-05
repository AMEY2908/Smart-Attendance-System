package com.example.smartattendance.data.repository

import com.example.smartattendance.data.network.*

/** Simple result wrapper so the UI can show loading/error/success states. */
sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String) : ApiResult<Nothing>()
}

private suspend fun <T> safeCall(block: suspend () -> T): ApiResult<T> {
    return try {
        ApiResult.Success(block())
    } catch (e: retrofit2.HttpException) {
        val errorBody = e.response()?.errorBody()?.string()
        ApiResult.Error(errorBody ?: e.message())
    } catch (e: Exception) {
        ApiResult.Error(e.message ?: "Network error. Check your connection.")
    }
}

/**
 * Single repository for all backend calls. Inject this (or split per-feature)
 * into ViewModels as the app grows.
 */
class SmartAttendanceRepository(
    private val api: ApiService = RetrofitClient.apiService
) {

    suspend fun login(email: String, password: String): ApiResult<LoginResponse> =
        safeCall { api.login(LoginRequest(email, password)) }

    suspend fun getUser(userId: Long): ApiResult<UserDto> =
        safeCall { api.getUser(userId) }

    suspend fun updateUser(userId: Long, name: String?, phoneNumber: String?): ApiResult<UserDto> =
        safeCall { api.updateUser(userId, UpdateProfileRequest(name, phoneNumber)) }

    suspend fun getCourse(courseId: Long): ApiResult<CourseDto> =
        safeCall { api.getCourse(courseId) }

    suspend fun exportAttendanceCsv(courseId: Long): ApiResult<ByteArray> =
        safeCall { api.exportAttendanceCsv(courseId).bytes() }

    suspend fun updateAttendanceStatus(recordId: Long, status: String): ApiResult<AttendanceRecordDto> =
        safeCall { api.updateAttendanceStatus(recordId, ManualAttendanceRequest(status)) }

    suspend fun getCoursesForStudent(studentId: Long): ApiResult<List<CourseDto>> =
        safeCall { api.getCoursesForStudent(studentId) }

    suspend fun getCoursesForTeacher(teacherId: Long): ApiResult<List<CourseDto>> =
        safeCall { api.getCoursesForTeacher(teacherId) }

    suspend fun generateQr(courseId: Long, teacherId: Long): ApiResult<GenerateQrResponse> =
        safeCall { api.generateQr(GenerateQrRequest(courseId, teacherId)) }

    suspend fun scanQr(token: String, studentId: Long, lat: Double? = null, lng: Double? = null): ApiResult<ScanQrResponse> =
        safeCall { api.scanQr(ScanQrRequest(token, studentId, lat, lng)) }

    suspend fun getAttendanceHistory(studentId: Long): ApiResult<List<AttendanceRecordDto>> =
        safeCall { api.getAttendanceHistory(studentId) }

    suspend fun getAttendanceStats(studentId: Long): ApiResult<AttendanceStatsDto> =
        safeCall { api.getAttendanceStats(studentId) }

    suspend fun getCourseAttendance(courseId: Long): ApiResult<List<AttendanceRecordDto>> =
        safeCall { api.getCourseAttendance(courseId) }

    suspend fun getNotifications(userId: Long): ApiResult<List<NotificationDto>> =
        safeCall { api.getNotifications(userId) }

    suspend fun markAllNotificationsRead(userId: Long): ApiResult<Unit> =
        safeCall { api.markAllNotificationsRead(userId) }
}
