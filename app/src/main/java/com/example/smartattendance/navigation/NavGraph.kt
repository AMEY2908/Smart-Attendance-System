package com.example.smartattendance.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.smartattendance.data.network.RetrofitClient
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.smartattendance.ui.theme.ThemeState
import androidx.compose.runtime.setValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.smartattendance.ui.screens.AttendanceHistoryScreen
import com.example.smartattendance.ui.screens.CourseDetailsScreen
import com.example.smartattendance.ui.screens.LoginScreen
import com.example.smartattendance.ui.screens.NotificationsScreen
import com.example.smartattendance.ui.screens.ProfileScreen
import com.example.smartattendance.ui.screens.QrScannerScreen
import com.example.smartattendance.ui.screens.SplashScreen
import com.example.smartattendance.ui.screens.StudentDashboard
import com.example.smartattendance.ui.screens.TeacherDashboard

private const val ANIM_DURATION = 320

sealed class Screen(val route: String) {
    object Splash            : Screen("splash")
    object Login             : Screen("login")
    object StudentDashboard  : Screen("student_dashboard")
    object TeacherDashboard  : Screen("teacher_dashboard")
    object Notifications     : Screen("notifications/{userId}") {
        fun passArgs(userId: String) = "notifications/$userId"
    }
    object AttendanceHistory : Screen("attendance_history/{userId}") {
        fun passArgs(userId: String) = "attendance_history/$userId"
    }
    object CourseDetails     : Screen("course_details/{courseId}/{teacherId}") {
        fun passArgs(courseId: String, teacherId: String) = "course_details/$courseId/$teacherId"
    }
    object Profile           : Screen("profile/{userId}") {
        fun passArgs(userId: String) = "profile/$userId"
    }
    object QrScanner         : Screen("qr_scanner/{courseId}/{studentId}") {
        fun passArgs(courseId: String, studentId: String) = "qr_scanner/$courseId/$studentId"
    }
}

// Push / pop helpers
private fun enterPush(): EnterTransition =
    slideInHorizontally(tween(ANIM_DURATION, easing = EaseInOut)) { it } +
    fadeIn(tween(ANIM_DURATION))

private fun exitPush(): ExitTransition =
    slideOutHorizontally(tween(ANIM_DURATION, easing = EaseInOut)) { -it / 3 } +
    fadeOut(tween(ANIM_DURATION))

private fun enterPop(): EnterTransition =
    slideInHorizontally(tween(ANIM_DURATION, easing = EaseInOut)) { -it / 3 } +
    fadeIn(tween(ANIM_DURATION))

private fun exitPop(): ExitTransition =
    slideOutHorizontally(tween(ANIM_DURATION, easing = EaseInOut)) { it } +
    fadeOut(tween(ANIM_DURATION))

// Root-level transitions (fade only — no directional hierarchy)
private fun enterRoot(): EnterTransition = fadeIn(tween(400))
private fun exitRoot(): ExitTransition  = fadeOut(tween(300))

@Composable
fun NavGraph(theme: ThemeState) {
    val navController = rememberNavController()
    var userId   by rememberSaveable { mutableStateOf<String?>(null) }

    val signedIn by RetrofitClient.authenticated.collectAsStateWithLifecycle()
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    LaunchedEffect(signedIn, route) {
        if (!signedIn && route != null && route != Screen.Login.route && route != Screen.Splash.route) {
            userId = null
            navController.navigate(Screen.Login.route) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController   = navController,
        startDestination = Screen.Splash.route,
        enterTransition  = { enterPush() },
        exitTransition   = { exitPush() },
        popEnterTransition = { enterPop() },
        popExitTransition  = { exitPop() },
    ) {

        // ── Splash ──────────────────────────────────────────────────────────
        composable(
            Screen.Splash.route,
            enterTransition   = { fadeIn(tween(600)) },
            exitTransition    = { fadeOut(tween(400)) },
            popEnterTransition = { fadeIn(tween(600)) },
            popExitTransition  = { fadeOut(tween(400)) },
        ) {
            SplashScreen(
                onTimeout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        // ── Login ───────────────────────────────────────────────────────────
        composable(
            Screen.Login.route,
            enterTransition   = { enterRoot() },
            exitTransition    = { exitRoot() },
            popEnterTransition = { enterRoot() },
            popExitTransition  = { exitRoot() },
        ) {
            LoginScreen(
                onLoginSuccess = { role, id ->
                    userId   = id
                    val dest = if (role == "admin") "admin_overview" else if (role == "student")
                        Screen.StudentDashboard.route
                    else
                        Screen.TeacherDashboard.route
                    navController.navigate(dest) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        composable("admin_overview") { com.example.smartattendance.ui.screens.AdminOverview() }
        // ── Student Dashboard ────────────────────────────────────────────────
        composable(
            Screen.StudentDashboard.route,
            enterTransition   = { enterRoot() },
            exitTransition    = { exitRoot() },
            popEnterTransition = { enterRoot() },
            popExitTransition  = { exitRoot() },
        ) {
            val uid = userId ?: return@composable
            StudentDashboard(
                userId               = uid,
                onNavigateToHistory  = { navController.navigate(Screen.AttendanceHistory.passArgs(uid)) },
                onNavigateToProfile  = { navController.navigate(Screen.Profile.passArgs(uid)) },
                onNavigateToScanner  = { courseId -> navController.navigate(Screen.QrScanner.passArgs(courseId, uid)) },
                onNavigateToNotifications = { navController.navigate(Screen.Notifications.passArgs(uid)) },
                onLogout = RetrofitClient::logout
            )
        }

        // ── Teacher Dashboard ────────────────────────────────────────────────
        composable(
            Screen.TeacherDashboard.route,
            enterTransition   = { enterRoot() },
            exitTransition    = { exitRoot() },
            popEnterTransition = { enterRoot() },
            popExitTransition  = { exitRoot() },
        ) {
            val uid = userId ?: return@composable
            TeacherDashboard(
                userId                    = uid,
                onNavigateToCourseDetails = { courseId -> navController.navigate(Screen.CourseDetails.passArgs(courseId, uid)) },
                onNavigateToProfile       = { navController.navigate(Screen.Profile.passArgs(uid)) },
                onNavigateToNotifications = { navController.navigate(Screen.Notifications.passArgs(uid)) },
                onLogout = RetrofitClient::logout
            )
        }

        // ── Notifications ────────────────────────────────────────────────────
        composable(
            Screen.Notifications.route,
            arguments = listOf(navArgument("userId") { type = NavType.StringType })
        ) { back ->
            NotificationsScreen(
                userId = back.arguments?.getString("userId") ?: "",
                onBack = { navController.popBackStack() }
            )
        }

        // ── Attendance History ───────────────────────────────────────────────
        composable(
            Screen.AttendanceHistory.route,
            arguments = listOf(navArgument("userId") { type = NavType.StringType })
        ) { back ->
            AttendanceHistoryScreen(
                userId = back.arguments?.getString("userId") ?: "",
                onBack = { navController.popBackStack() }
            )
        }

        // ── Course Details ───────────────────────────────────────────────────
        composable(
            Screen.CourseDetails.route,
            arguments = listOf(
                navArgument("courseId") { type = NavType.StringType },
                navArgument("teacherId") { type = NavType.StringType }
            )
        ) { back ->
            CourseDetailsScreen(
                courseId  = back.arguments?.getString("courseId") ?: "",
                teacherId = back.arguments?.getString("teacherId") ?: "",
                onBack    = { navController.popBackStack() }
            )
        }

        // ── Profile ──────────────────────────────────────────────────────────
        composable(
            Screen.Profile.route,
            arguments = listOf(navArgument("userId") { type = NavType.StringType })
        ) { back ->
            ProfileScreen(
                theme = theme,
                userId = back.arguments?.getString("userId") ?: "",
                onBack = { navController.popBackStack() }
            )
        }

        // ── QR Scanner ───────────────────────────────────────────────────────
        composable(
            Screen.QrScanner.route,
            arguments = listOf(
                navArgument("courseId") { type = NavType.StringType },
                navArgument("studentId") { type = NavType.StringType }
            )
        ) { back ->
            QrScannerScreen(
                courseId       = back.arguments?.getString("courseId") ?: "",
                studentId      = back.arguments?.getString("studentId") ?: "",
                onScanComplete = { navController.popBackStack() },
                onBack         = { navController.popBackStack() }
            )
        }
    }
}
