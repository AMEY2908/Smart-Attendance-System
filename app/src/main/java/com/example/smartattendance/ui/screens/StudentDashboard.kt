package com.example.smartattendance.ui.screens

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.smartattendance.data.network.AttendanceStatsDto
import com.example.smartattendance.data.network.CourseDto
import com.example.smartattendance.data.repository.ApiResult
import com.example.smartattendance.data.repository.SmartAttendanceRepository
import com.example.smartattendance.navigation.BottomNavigationBar
import com.example.smartattendance.navigation.StudentNavItems
import com.example.smartattendance.ui.components.staggeredEntrance
import com.example.smartattendance.ui.theme.Accent600
import com.example.smartattendance.ui.theme.Amber600
import com.example.smartattendance.ui.theme.Brand400
import com.example.smartattendance.ui.theme.Brand600
import com.example.smartattendance.ui.theme.Green200
import com.example.smartattendance.ui.theme.Green600

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDashboard(
    userId: String = "student_001",
    onNavigateToHistory: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToScanner: (String) -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val repository = androidx.hilt.navigation.compose.hiltViewModel<RepositoryViewModel>().repository
    val studentId = userId.toLongOrNull() ?: 1L

    var courses by remember { mutableStateOf<List<CourseDto>>(emptyList()) }
    var stats by remember { mutableStateOf<AttendanceStatsDto?>(null) }
    var isLoadingCourses by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var studentName by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(studentId) {
        isLoadingCourses = true
        when (val result = repository.getCoursesForStudent(studentId)) {
            is ApiResult.Success -> { courses = result.data; loadError = null }
            is ApiResult.Error -> loadError = result.message
        }
        isLoadingCourses = false

        when (val statsResult = repository.getAttendanceStats(studentId)) {
            is ApiResult.Success -> stats = statsResult.data
            is ApiResult.Error -> { /* stats are optional, ignore silently */ }
        }

        when (val userResult = repository.getUser(studentId)) {
            is ApiResult.Success -> studentName = userResult.data.name.split(" ").firstOrNull()
            is ApiResult.Error -> { /* greeting falls back silently */ }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Hi, ${studentName ?: "there"} 👋", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Let's check today's classes", style = MaterialTheme.typography.bodySmall)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                actions = {
                    IconButton(onClick = onNavigateToNotifications) {
                        Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                    }
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Default.Logout, contentDescription = "Logout")
                    }
                }
            )
        },
        bottomBar = {
            BottomNavigationBar(
                items = StudentNavItems.items,
                currentIndex = selectedTab,
                onItemClick = { index, item ->
                    when (item.route) {
                        "history" -> onNavigateToHistory()
                        "profile" -> onNavigateToProfile()
                        else -> selectedTab = index
                    }
                }
            )
        }
    ) { paddingValues ->
        androidx.compose.animation.AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 8 }) togetherWith
                    (fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 8 })
            },
            label = "dashboard_tab"
        ) { tab ->
            when (tab) {
                0 -> CoursesTab(
                    paddingValues = paddingValues,
                    courses = courses,
                    isLoading = isLoadingCourses,
                    errorMessage = loadError,
                    onOpenScanner = { courseId -> onNavigateToScanner(courseId) },
                )
                else -> StatsTab(paddingValues = paddingValues, stats = stats)
            }
        }
    }
}

private val courseGradients = listOf(
    Brush.linearGradient(listOf(Brand600, Accent600)),
    Brush.linearGradient(listOf(Accent600, Color(0xFFEC4899))),
    Brush.linearGradient(listOf(Green600, Brand400)),
    Brush.linearGradient(listOf(Amber600, Color(0xFFEF4444))),
)

@Composable
private fun CoursesTab(
    paddingValues: PaddingValues,
    courses: List<CourseDto>,
    isLoading: Boolean,
    errorMessage: String?,
    onOpenScanner: (String) -> Unit,
) {
    if (isLoading) {
        Box(
            modifier = Modifier.fillMaxSize().padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (errorMessage != null) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(0),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.WifiOff, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Couldn't reach server", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                            Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(1),
                shape = MaterialTheme.shapes.large,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Brand600, Accent600)))
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark Attendance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Text("Tap a course below, then scan the QR shown by your teacher", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }
        }

        item {
            Text(
                "Your Courses",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .staggeredEntrance(2)
            )
        }

        if (courses.isEmpty()) {
            item {
                com.example.smartattendance.ui.components.EmptyState(
                    title = "No courses yet",
                    message = "You're not enrolled in any courses, or the server has no data.",
                    modifier = Modifier.staggeredEntrance(3)
                )
            }
        }

        items(courses.size) { idx ->
            val course = courses[idx]
            val gradient = courseGradients[idx % courseGradients.size]

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(idx + 3),
                shape = MaterialTheme.shapes.large,
                onClick = { onOpenScanner(course.id.toString()) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Colorful accent strip
                    Box(
                        modifier = Modifier
                            .width(8.dp)
                            .height(78.dp)
                            .background(gradient)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(gradient),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = Color.White)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(course.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text(course.code, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "${course.dayOfWeek ?: "Monday"} • ${course.startTime ?: "09:00"} - ${course.endTime ?: "10:30"}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun StatsTab(paddingValues: PaddingValues, stats: AttendanceStatsDto?) {
    val overall = ((stats?.overallPercentage ?: 0.0) / 100.0).toFloat()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(0),
                shape = MaterialTheme.shapes.large,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Brand600, Accent600, Color(0xFFEC4899))))
                        .padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Insights, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Attendance Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { overall },
                                modifier = Modifier.size(120.dp),
                                strokeWidth = 10.dp,
                                color = Color.White,
                                trackColor = Color.White.copy(alpha = 0.25f),
                            )
                            Text("${(overall * 100).toInt()}%", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(1),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTile("Present", "${stats?.presentCount ?: 0}", Icons.Default.CheckCircle, Green600, Green200, Modifier.weight(1f))
                StatTile("Absent", "${stats?.absentCount ?: 0}", Icons.Default.Cancel, MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.errorContainer, Modifier.weight(1f))
                StatTile("Total", "${stats?.totalSessions ?: 0}", Icons.Default.CalendarMonth, Brand600, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f))
            }
        }

        item {
            Text(
                "Per-Course Breakdown",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .staggeredEntrance(2)
            )
        }

        val perCourse = stats?.perCourse ?: emptyList()

        if (perCourse.isEmpty()) {
            item {
                com.example.smartattendance.ui.components.EmptyState(
                    title = "No attendance data yet",
                    message = "Scan a QR code in a course to start building your stats.",
                    modifier = Modifier.staggeredEntrance(3)
                )
            }
        }

        items(perCourse.size) { idx ->
            val course = perCourse[idx]
            val pct = (course.percentage / 100.0).toFloat()
            val barColor = when {
                pct >= 0.85f -> Green600
                pct >= 0.70f -> Brand600
                else -> Amber600
            }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(idx + 3),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(course.courseName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                        Text("${course.attended}/${course.total}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { pct },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = barColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    AttendancePlanner(course.attended, course.total)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
