# Smart Attendance System

![Version](https://img.shields.io/badge/Version-2.0.0-blue)
![Android](https://img.shields.io/badge/Android-8.0%2B-green)
![Kotlin](https://img.shields.io/badge/Kotlin-Android-purple)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-blue)
![Spring Boot](https://img.shields.io/badge/Backend-Spring%20Boot-green)
![PostgreSQL](https://img.shields.io/badge/Database-PostgreSQL-336791)

A full-stack Android attendance management application built with Kotlin, Jetpack Compose, Spring Boot and PostgreSQL.

Smart Attendance combines rotating QR codes, GPS-based attendance verification, academic management, digital student identities and attendance analytics in a single platform for students, teachers and administrators.

## Screenshots

| <img src="docs/screenshots/student-dashboard.png" alt="Student dashboard" width="240"> | <img src="docs/screenshots/teacher-live-qr.png" alt="Live QR code, changes every 20 seconds" width="240"> | <img src="docs/screenshots/expired-code-refused.png" alt="An old code is refused" width="240"> |
|:---:|:---:|:---:|
| Student dashboard | Live QR code, changes every 20 seconds | An old code is refused |
| <img src="docs/screenshots/attendance-stats.png" alt="Attendance summary" width="240"> | <img src="docs/screenshots/attendance-calendar.png" alt="Attendance calendar" width="240"> | <img src="docs/screenshots/attendance-planner.png" alt="Forecast for upcoming classes" width="240"> |
| Attendance summary | Attendance calendar | Forecast for upcoming classes |
| <img src="docs/screenshots/attendance-trends.png" alt="Monthly heatmap" width="240"> | <img src="docs/screenshots/admin-timetable.png" alt="Admin timetable" width="240"> | <img src="docs/screenshots/dark-theme-history.png" alt="Attendance history in dark theme" width="240"> |
| Monthly heatmap | Admin timetable | Attendance history in dark theme |

Screenshots use demo accounts.

## Engineering Highlights

- **Attendance that resists sharing.** The QR code is an HMAC of the lecture and a 20-second time window. The server also checks enrollment, location accuracy, location age and distance from the teacher.
- **Safe under load.** Row locks and a database constraint allow one record per student and lecture, even when two scans arrive together.
- **Short-lived sessions.** Access tokens last 10 minutes. Refresh tokens rotate, and reusing an old one ends the login.
- **Faster scanning.** The app finds the location before the scan, so the code reaches the server before it changes.
- **Tested.** Automated tests cover access control, QR replay, simultaneous scans and database upgrades on PostgreSQL. The release app was scanned with MobSF.

The REST API is in [Smart Attendance Backend](https://github.com/AMEY2908/Smart-Attendance-Backend).

## Key Features

### Student Dashboard

- QR-based attendance marking
- GPS-based proximity verification
- Subject-wise attendance statistics
- Interactive attendance calendar
- Attendance planner with customizable targets
- Medical leave and attendance correction requests
- Digital student ID card
- Monthly attendance heatmaps
- Academic timetable and upcoming classes
- Offline attendance dashboard
- Push notifications and email alerts
- Weekly attendance summaries

### Teacher Dashboard

- Dynamic QR code generation
- Live attendance monitoring
- Manual attendance management
- Course-wise attendance reports
- Attendance correction and medical leave review
- Student ID verification
- CSV attendance export
- Attendance analytics and absence streaks

### Admin Dashboard

- Student and teacher account management
- Course creation and enrollment management
- Bulk student import using CSV
- Academic year and semester management
- Batch and section management
- Student promotion
- Timetable and holiday management
- Course-specific attendance policies
- Digital student ID approval
- Administrative audit history
- Account session management

## How Attendance Works

1. The teacher selects a course and generates an attendance QR code.
2. The application captures the teacher's location.
3. The QR code rotates every 20 seconds.
4. Students scan the current QR code.
5. The backend verifies enrollment, lecture validity, GPS accuracy and proximity.
6. PostgreSQL prevents duplicate attendance for the same student and lecture.
7. When the lecture closes, remaining enrolled students are marked absent.

| Configuration | Default |
|---|---|
| QR rotation interval | 20 seconds |
| Attendance window | 3 minutes |
| Geofence radius | 100 metres |
| Minimum attendance | 75% |
| Digital ID verification code | Up to 60 seconds |

Attendance QR codes support multiple enrolled students during a lecture. Digital ID verification codes are single-use.

Location checks and QR rotation reduce misuse, although they cannot completely eliminate location spoofing or live QR sharing.

## Technology Stack

| Category | Technologies |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Architecture | MVVM, Repository Pattern |
| Dependency Injection | Hilt |
| Networking | Retrofit, OkHttp |
| Asynchronous Programming | Coroutines, StateFlow |
| Navigation | Navigation Compose |
| QR Generation | ZXing |
| QR Scanning | CameraX, ML Kit |
| Location | Fused Location Provider |
| Notifications | Firebase Cloud Messaging |
| Local Security | Android Keystore, AES-GCM |
| Backend | Java, Spring Boot |
| Database | PostgreSQL |

## System Architecture

```text
Android Application
        |
Jetpack Compose UI
        |
ViewModels and Repositories
        |
Retrofit / OkHttp
        |
Spring Boot REST API
        |
PostgreSQL Database
```

The backend also integrates Firebase Cloud Messaging and SMTP email services.

## Security Features

- Short-lived JWT access tokens
- Refresh-token rotation and revocation
- Role-based access control
- Active device session management
- Server-side authorization
- Password recovery through email verification
- Mock location detection
- GPS accuracy and freshness validation
- Encrypted offline attendance storage
- Network Security Configuration
- HTTPS enforcement for release builds
- R8 code shrinking and obfuscation

## Installation

### Prerequisites

- Android Studio
- JDK 21
- Android SDK 35
- Android 8.0 or above
- Running Smart Attendance backend

### Clone the repository

```bash
git clone https://github.com/AMEY2908/Smart-Attendance-System.git
cd Smart-Attendance-System
```

Open the project in Android Studio and sync Gradle.

### Backend Setup

Configure and start the backend using the following repository.

[Smart Attendance Backend](https://github.com/AMEY2908/Smart-Attendance-Backend)

### Local Device Connection

Enable USB debugging or wireless debugging.

```bash
adb devices
adb reverse tcp:8080 tcp:8080
```

For multiple connected devices, replace the serial placeholders with the actual device serial numbers.

```bash
adb -s TEACHER_SERIAL reverse tcp:8080 tcp:8080
adb -s STUDENT_SERIAL reverse tcp:8080 tcp:8080
```

The debug build connects to `http://127.0.0.1:8080/`.

### Firebase Configuration

Firebase is optional for push notifications.

1. Create a Firebase project.
2. Register the Android application using `com.example.smartattendance`.
3. Download `google-services.json`.
4. Place it inside the `app/` directory.
5. Sync Gradle and run the application.
6. Enable push notifications from the profile screen.

Keep Firebase Admin SDK private keys outside the Android project.

### Release Configuration

Configure the Gradle property `ATTENDANCE_API_URL` with your deployed HTTPS backend URL.

```properties
ATTENDANCE_API_URL=https://api.example.com/
```

Replace the example URL with your backend address. It must use HTTPS and end with a slash.

Create a signed build with **Build > Generate Signed App Bundle or APK**. Keep the keystore and its passwords out of Git.

### Build Types

| Build type | Server | Purpose |
|---|---|---|
| debug | `http://127.0.0.1:8080/` | Development |
| staging | `http://127.0.0.1:8080/` | Test the shrunken release code on your own phones |
| release | `ATTENDANCE_API_URL` | Distribution |

Choose a build type in **Build > Select Build Variant**. Never distribute debug or staging builds.

## Testing

Run local unit tests on Windows.

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Build a debug APK.

```powershell
.\gradlew.bat :app:assembleDebug
```

Check the project with Android lint.

```powershell
.\gradlew.bat :app:lintDebug
```

## Version History

| Version | Major Updates |
|---|---|
| v1.0.0 | Core attendance management |
| v1.1.0 | Lecture sessions and attendance improvements |
| v1.2.0 | MVVM, Hilt and application reliability |
| v1.4.0 | Security hardening, attendance requests and offline dashboard |
| v1.5.0 | Campus management, analytics and Firebase notifications |
| v1.6.0 | Academic management, rotating QR codes, digital IDs and advanced analytics |
| v1.7.0 | Attendance forecasting, smart timetable and request management |
| v2.0.0 | Faster QR scanning, stable sign-in, smooth scrolling and release configuration |

## Project Status

Current version — **v2.0.0**

## Developer

**Amey Verma**

- [GitHub](https://github.com/AMEY2908)
- [Android Repository](https://github.com/AMEY2908/Smart-Attendance-System)
- [Backend Repository](https://github.com/AMEY2908/Smart-Attendance-Backend)
