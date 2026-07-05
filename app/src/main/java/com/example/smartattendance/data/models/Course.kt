package com.example.smartattendance.data.models

import java.util.UUID

data class Course(
    val id: String = UUID.randomUUID().toString(),
    val code: String,  // e.g., CS501
    val name: String,  // e.g., Android Development
    val teacherId: String,
    val teacherName: String,
    val department: String,
    val semester: Int,
    val credits: Int,
    val schedule: Schedule? = null,
    val enrolledStudents: List<String> = emptyList(),  // List of student IDs
    val qrCodeSecret: String = UUID.randomUUID().toString(),  // For secure QR generation
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

data class Schedule(
    val dayOfWeek: String,  // Monday, Tuesday, etc.
    val startTime: String,  // 09:00
    val endTime: String,    // 10:30
    val roomNumber: String,
    val building: String,
    val latitude: Double? = null,  // For geofencing
    val longitude: Double? = null,
    val geofenceRadius: Float = 100f  // 100 meters default
)

// Demo courses
object DemoCourses {
    val courses = listOf(
        Course(
            id = "course_001",
            code = "CS501",
            name = "Android Development",
            teacherId = "teacher_001",
            teacherName = "Dr. Prof. Sharma",
            department = "Computer Science",
            semester = 5,
            credits = 4,
            schedule = Schedule(
                dayOfWeek = "Monday",
                startTime = "09:00",
                endTime = "10:30",
                roomNumber = "Room 201",
                building = "CS Building",
                latitude = 28.6139,
                longitude = 77.2090,
                geofenceRadius = 100f
            )
        ),
        Course(
            id = "course_002",
            code = "CS502",
            name = "Data Structures",
            teacherId = "teacher_001",
            teacherName = "Dr. Prof. Sharma",
            department = "Computer Science",
            semester = 5,
            credits = 4,
            schedule = Schedule(
                dayOfWeek = "Wednesday",
                startTime = "10:30",
                endTime = "12:00",
                roomNumber = "Room 201",
                building = "CS Building"
            )
        ),
        Course(
            id = "course_003",
            code = "CS503",
            name = "Web Development",
            teacherId = "teacher_002",
            teacherName = "Prof. Patel",
            department = "Computer Science",
            semester = 5,
            credits = 3,
            schedule = Schedule(
                dayOfWeek = "Friday",
                startTime = "14:00",
                endTime = "15:30",
                roomNumber = "Room 105",
                building = "IT Building"
            )
        )
    )

    fun getCoursesByTeacher(teacherId: String): List<Course> {
        return courses.filter { it.teacherId == teacherId }
    }

    fun getCoursesByStudent(studentId: String): List<Course> {
        // In real app, this would come from enrollment
        return courses
    }
}