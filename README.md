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
- MVVM Architecture
- Hilt Dependency Injection
- Kotlin Coroutines
- CameraX
- ML Kit Barcode Scanning
- Fused Location Provider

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

Android UI (Jetpack Compose)
-> ViewModel
-> Repository
-> Retrofit REST API
-> Spring Boot
-> PostgreSQL

Hilt is used for dependency injection across the Android application.

## Backend Repository

[Smart Attendance Backend](https://github.com/AMEY2908/Smart-Attendance-Backend)

---
## What's New — v1.2.0

### Architecture Improvements
- MVVM architecture across major application screens.
- Hilt dependency injection for repositories and ViewModels.
- Improved separation of UI, business logic and data layers.
- Centralized network and location management.
- Improved UI state management and lifecycle handling.

### Location-Based Attendance
- Dynamic GPS-based attendance verification.
- Attendance area determined by the teacher's location when generating a QR session.
- Configurable geofence radius, with a default of 100 meters.
- Location permission and GPS validation.
- User-friendly location-related error messages.

### QR Attendance Improvements
- Configurable QR session validity, with a default of 180 seconds.
- Improved QR scanning and duplicate submission prevention.
- Attendance confirmation feedback.
- Improved camera lifecycle management.
- Persistent QR session recovery and countdown.

### User Experience
- Improved teacher and student dashboards.
- Improved attendance history and status indicators.
- Better loading, error and retry handling.
- Expanded department selection with custom department support.
- Improved notification and profile management.

**Release Status:** Development milestone. Not intended for production deployment.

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
