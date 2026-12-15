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
        val message = runCatching { org.json.JSONObject(errorBody.orEmpty()).optString("message") }.getOrNull()
        ApiResult.Error(message?.takeIf { it.isNotBlank() } ?: "Request failed (${e.code()})")
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        ApiResult.Error(e.message ?: "Network error. Check your connection.")
    }
}

/**
 * Single repository for all backend calls. Inject this (or split per-feature)
 * into ViewModels as the app grows.
 */
@javax.inject.Singleton
class SmartAttendanceRepository @javax.inject.Inject constructor(
    private val api: ApiService,
    private val locationRepository: LocationRepository
) {

    suspend fun login(email: String, password: String): ApiResult<LoginResponse> =
        safeCall { api.login(LoginRequest(email, password)) }

    suspend fun getUser(userId: Long): ApiResult<UserDto> =
        safeCall { api.getUser(userId) }

    suspend fun updateUser(userId: Long, name: String?, phoneNumber: String?, department: String? = null): ApiResult<UserDto> =
        safeCall { api.updateUser(userId, UpdateProfileRequest(name, phoneNumber, department)) }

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

    suspend fun activeQr(courseId: Long): ApiResult<GenerateQrResponse?> = safeCall {
        val response = api.activeQr(courseId)
        if (!response.isSuccessful) throw retrofit2.HttpException(response)
        response.body()
    }

    suspend fun closeQr(courseId: Long): ApiResult<Unit> = safeCall { api.closeQr(courseId) }

    suspend fun generateQr(courseId: Long, teacherId: Long): ApiResult<GenerateQrResponse> = safeCall {
        val location = locationRepository.currentLocation()
        try { api.generateQr(GenerateQrRequest(courseId, teacherId, location.latitude, location.longitude)) }
        catch (e: retrofit2.HttpException) {
            if (e.code() != 409) throw e
            val active = api.activeQr(courseId)
            if (!active.isSuccessful) throw retrofit2.HttpException(active)
            active.body() ?: throw e
        }
    }

    suspend fun scanQr(token: String, studentId: Long, lat: Double? = null, lng: Double? = null): ApiResult<ScanQrResponse> =
        safeCall { api.scanQr(ScanQrRequest(token, studentId, lat, lng)) }

    suspend fun getAttendanceHistory(studentId: Long): ApiResult<List<AttendanceRecordDto>> =
        safeCall { api.getAttendanceHistory(studentId) }

    suspend fun getAttendanceStats(studentId: Long): ApiResult<AttendanceStatsDto> =
        safeCall { api.getAttendanceStats(studentId) }

    suspend fun getCourseStats(courseId: Long): ApiResult<CourseStatsDto> = safeCall { api.getCourseStats(courseId) }

    suspend fun getCourseAttendance(courseId: Long): ApiResult<List<AttendanceRecordDto>> =
        safeCall { api.getCourseAttendance(courseId) }

    suspend fun getNotifications(userId: Long): ApiResult<List<NotificationDto>> =
        safeCall { api.getNotifications(userId) }

    suspend fun markAllNotificationsRead(userId: Long): ApiResult<Unit> =
        safeCall { api.markAllNotificationsRead(userId) }
}
