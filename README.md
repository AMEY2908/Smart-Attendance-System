# Smart Attendance System

An Android application for managing student attendance using QR codes.
Teachers can generate attendance sessions, manage courses and monitor
attendance, while students can scan QR codes and track their attendance history.

## Tech Stack

### Android Development
- Kotlin
- Jetpack Compose
- Material 3
- ViewModel
- Retrofit
- Jetpack Navigation

### Backend
- Java
- Spring Boot
- Spring Security
- JWT Authentication
- Spring Data JPA
- PostgreSQL
- REST APIs

## Key Features

- Role-based student and teacher authentication.
- QR-based attendance marking.
- Course and lecture session management.
- Automatic attendance session expiration.
- Student attendance history.
- Course-wise attendance statistics.
- Low-attendance email alerts.
- Teacher and student profile management.

## System Architecture

Android Application → Retrofit REST API → Spring Boot → PostgreSQL

## Backend Repository

[Smart Attendance Backend](https://github.com/AMEY2908/Smart-Attendance-Backend)

---

## What's New — v1.1.0

### QR Attendance
- QR session persistence across screen navigation.
- Recovery of previously generated active QR sessions.
- Persistent QR expiration countdown.
- Option to manually end attendance sessions.
- Improved handling of duplicate attendance sessions.
- User-friendly QR error messages.

### Profile Management
- Teachers can update their department.
- Predefined department options with custom department support.
- Profile changes saved to the backend.

### Attendance Management
- Improved course-wise attendance statistics.
- Present and absent student counts.
- Attendance percentage calculation.
- Automatic attendance data refresh.
- Improved lecture session management.

### Networking
- Improved REST API integration.
- Reduced sensitive network logging.
- Local backend connectivity through ADB reverse.
