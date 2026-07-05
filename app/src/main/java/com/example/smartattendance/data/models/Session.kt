package com.example.smartattendance.data.models

import java.util.UUID

data class Session(
    val id: String = UUID.randomUUID().toString(),
    val courseId: String,
    val teacherId: String,
    val startTime: Long,
    val endTime: Long? = null,
    val qrPayload: QRPayload,
    val isActive: Boolean = true,
    val attendanceCount: Int = 0
) {
    fun isExpired(): Boolean {
        // Fix: Call isValid from QRPayload.Companion, not on instance
        return !QRPayload.isValid(qrPayload) || System.currentTimeMillis() > qrPayload.expiryTime
    }
}

data class SessionSummary(
    val sessionId: String,
    val courseName: String,
    val date: String,
    val startTime: String,
    val totalStudents: Int,
    val presentCount: Int,
    val attendancePercentage: Float
)