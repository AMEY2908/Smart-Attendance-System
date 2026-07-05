package com.example.smartattendance.data.models

import org.json.JSONObject
import java.util.UUID

data class QRPayload(
    val courseId: String,
    val courseName: String,
    val teacherId: String,
    val teacherName: String,
    val timestamp: Long,
    val expiryTime: Long,
    val secret: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val sessionId: String = UUID.randomUUID().toString()
) {
    fun toJsonString(): String {
        return JSONObject().apply {
            put("courseId", courseId)
            put("courseName", courseName)
            put("teacherId", teacherId)
            put("teacherName", teacherName)
            put("timestamp", timestamp)
            put("expiryTime", expiryTime)
            put("secret", secret)
            put("latitude", latitude ?: JSONObject.NULL)
            put("longitude", longitude ?: JSONObject.NULL)
            put("sessionId", sessionId)
        }.toString()
    }

    companion object {
        fun fromJsonString(jsonString: String): QRPayload? {
            return try {
                val json = JSONObject(jsonString)
                QRPayload(
                    courseId = json.getString("courseId"),
                    courseName = json.getString("courseName"),
                    teacherId = json.getString("teacherId"),
                    teacherName = json.getString("teacherName"),
                    timestamp = json.getLong("timestamp"),
                    expiryTime = json.getLong("expiryTime"),
                    secret = json.getString("secret"),
                    latitude = if (json.has("latitude") && json.get("latitude") != JSONObject.NULL)
                        json.getDouble("latitude") else null,
                    longitude = if (json.has("longitude") && json.get("longitude") != JSONObject.NULL)
                        json.getDouble("longitude") else null,
                    sessionId = json.getString("sessionId")
                )
            } catch (e: Exception) {
                null
            }
        }

        fun createDemo(courseId: String = "course_001"): QRPayload {
            return QRPayload(
                courseId = courseId,
                courseName = "Android Development",
                teacherId = "teacher_001",
                teacherName = "Dr. Prof. Sharma",
                timestamp = System.currentTimeMillis(),
                expiryTime = System.currentTimeMillis() + 60000,
                secret = UUID.randomUUID().toString(),
                latitude = 28.6139,
                longitude = 77.2090
            )
        }

        // Fixed: This is a companion object method
        fun isValid(payload: QRPayload): Boolean {
            return payload.expiryTime > System.currentTimeMillis()
        }
    }
}