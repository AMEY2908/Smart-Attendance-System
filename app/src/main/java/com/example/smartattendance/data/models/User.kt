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

data class UserCredential(
    val email: String,
    val password: String,  // In real app, this would be hashed
    val userId: String
)

// For demo purposes - hardcoded users
object DemoUsers {
    val students = listOf(
        User(
            id = "student_001",
            name = "John Doe",
            email = "student@college.edu",
            role = UserRole.STUDENT,
            rollNumber = "CS2024001",
            department = "Computer Science",
            semester = 5
        ),
        User(
            id = "student_002",
            name = "Jane Smith",
            email = "jane.smith@college.edu",
            role = UserRole.STUDENT,
            rollNumber = "CS2024002",
            department = "Computer Science",
            semester = 5
        )
    )

    val teachers = listOf(
        User(
            id = "teacher_001",
            name = "Dr. Prof. Sharma",
            email = "teacher@college.edu",
            role = UserRole.TEACHER,
            employeeId = "TCH001",
            department = "Computer Science"
        ),
        User(
            id = "teacher_002",
            name = "Prof. Patel",
            email = "patel@college.edu",
            role = UserRole.TEACHER,
            employeeId = "TCH002",
            department = "Computer Science"
        )
    )

    val credentials = mapOf(
        "student@college.edu" to UserCredential("student@college.edu", "1234", "student_001"),
        "teacher@college.edu" to UserCredential("teacher@college.edu", "1234", "teacher_001")
    )
}