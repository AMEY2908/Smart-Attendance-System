package com.example.smartattendance.data.models


import java.util.UUID

data class User(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val email: String,
    val role: UserRole,
    val rollNumber: String? = null,  // For students
    val employeeId: String? = null,  // For teachers
    val profileImageUrl: String? = null,
    val phoneNumber: String? = null,
    val department: String? = null,
    val semester: Int? = null,  // For students
    val createdAt: Long = System.currentTimeMillis()
)

enum class UserRole {
    STUDENT,
    TEACHER,
    ADMIN
}

