package com.example.smartattendance.data.models


import java.util.UUID

data class Notification(
    val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val title: String,
    val message: String,
    val type: NotificationType,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val relatedId: String? = null,  // attendanceId, courseId, etc.
    val actionRequired: Boolean = false
)

enum class NotificationType {
    ATTENDANCE_MARKED,
    ATTENDANCE_MISSED,
    QR_GENERATED,
    SESSION_EXPIRING,
    PARENT_ALERT,
    GENERAL
}