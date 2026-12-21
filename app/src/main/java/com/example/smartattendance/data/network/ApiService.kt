package com.example.smartattendance.data.network

import okhttp3.ResponseBody
import retrofit2.http.*

class PushRequest(val token:String,val registrationId:String)

interface ApiService {
    @PUT("api/account/push") suspend fun enablePush(@Body body:PushRequest):Unit
    @DELETE("api/account/push") suspend fun disablePush():Unit
    @GET("api/admin") suspend fun directory(): DirectoryDto
    @POST("api/admin/people") suspend fun addPerson(@Body body:AccountRequest):Unit
    @PUT("api/admin/people/{id}") suspend fun rename(@Path("id") id:Long,@Body body:NameRequest):Unit
    @POST("api/admin/people/{id}/signout") suspend fun signOutPerson(@Path("id") id:Long):Unit
    @POST("api/admin/courses") suspend fun createCourse(@Body body:CourseInputRequest):Unit
    @PUT("api/admin/courses/{course}/students/{student}") suspend fun enroll(@Path("course") course:Long,@Path("student") student:Long):Unit
    @DELETE("api/admin/courses/{course}/students/{student}") suspend fun unenroll(@Path("course") course:Long,@Path("student") student:Long):Unit
    @GET("api/insights") suspend fun insights(@Query("days") days:Int):List<InsightDto>
    @PUT("api/insights/{id}/slot") suspend fun schedule(@Path("id") id:Long,@Body body:SlotRequest):Unit
    @GET("api/account/devices") suspend fun devices(): List<DeviceDto>
    @DELETE("api/account/devices/{id}") suspend fun removeDevice(@Path("id") id:String): Unit
    @DELETE("api/account/devices") suspend fun removeOthers(): Unit
    @GET("api/account/overview") suspend fun overview(): OverviewDto
    @GET("api/desk/days") suspend fun days(): List<DayDto>
    @GET("api/desk/requests") suspend fun tickets(): List<TicketDto>
    @POST("api/desk/requests") suspend fun submitTicket(@Body body: TicketRequest): Unit
    @POST("api/desk/requests/{id}") suspend fun decideTicket(@Path("id") id: Long, @Body body: DecisionRequest): Unit

    // ---- Auth ----
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest, @Header("X-Device-Label") device:String = (android.os.Build.MANUFACTURER+" "+android.os.Build.MODEL).replace(Regex("[^a-zA-Z0-9 ._()-]"),"_").take(96)): LoginResponse

    @POST("api/auth/refresh")
    fun refresh(@Body body: RefreshRequest): retrofit2.Call<LoginResponse>

    @POST("api/auth/logout")
    fun logout(@Body body: RefreshRequest): retrofit2.Call<Void>

    // ---- Users ----
    @GET("api/users/{id}")
    suspend fun getUser(@Path("id") id: Long): UserDto

    @PUT("api/users/{id}")
    suspend fun updateUser(@Path("id") id: Long, @Body request: UpdateProfileRequest): UserDto

    // ---- Courses ----
    @GET("api/courses/student/{studentId}")
    suspend fun getCoursesForStudent(@Path("studentId") studentId: Long): List<CourseDto>

    @GET("api/courses/teacher/{teacherId}")
    suspend fun getCoursesForTeacher(@Path("teacherId") teacherId: Long): List<CourseDto>

    @GET("api/courses/{id}")
    suspend fun getCourse(@Path("id") id: Long): CourseDto

    // ---- QR ----
    @GET("api/qr/course/{courseId}/active")
    suspend fun activeQr(@Path("courseId") courseId: Long): retrofit2.Response<GenerateQrResponse>

    @POST("api/qr/course/{courseId}/close")
    suspend fun closeQr(@Path("courseId") courseId: Long)

    @POST("api/qr/generate")
    suspend fun generateQr(@Body request: GenerateQrRequest): GenerateQrResponse

    @POST("api/qr/scan")
    suspend fun scanQr(@Body request: ScanQrRequest): ScanQrResponse

    // ---- Attendance ----
    @GET("api/attendance/course/{courseId}/stats")
    suspend fun getCourseStats(@Path("courseId") courseId: Long): CourseStatsDto

    @GET("api/attendance/history/{studentId}")
    suspend fun getAttendanceHistory(@Path("studentId") studentId: Long): List<AttendanceRecordDto>

    @GET("api/attendance/course/{courseId}")
    suspend fun getCourseAttendance(@Path("courseId") courseId: Long): List<AttendanceRecordDto>

    @GET("api/attendance/stats/{studentId}")
    suspend fun getAttendanceStats(@Path("studentId") studentId: Long): AttendanceStatsDto

    @Streaming
    @GET("api/attendance/course/{courseId}/export")
    suspend fun exportAttendanceCsv(@Path("courseId") courseId: Long): ResponseBody

    @PATCH("api/attendance/{recordId}/status")
    suspend fun updateAttendanceStatus(
        @Path("recordId") recordId: Long,
        @Body request: ManualAttendanceRequest
    ): AttendanceRecordDto

    // ---- Notifications ----
    @GET("api/notifications/{userId}")
    suspend fun getNotifications(@Path("userId") userId: Long): List<NotificationDto>

    @PATCH("api/notifications/{userId}/read-all")
    suspend fun markAllNotificationsRead(@Path("userId") userId: Long)
}
