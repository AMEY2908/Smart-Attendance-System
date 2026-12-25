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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.example.smartattendance.navigation.BottomNavigationBar
import com.example.smartattendance.navigation.StudentNavItems
import com.example.smartattendance.ui.components.staggeredEntrance
import com.example.smartattendance.ui.theme.Brand800
import com.example.smartattendance.ui.theme.Brand600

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
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val viewModel = androidx.hilt.navigation.compose.hiltViewModel<StudentDashboardViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val courses = state.courses
    val stats = state.stats
    val isLoadingCourses = state.loading
    val loadError = state.error
    val studentName = state.name
    LaunchedEffect(userId) { viewModel.load(userId.toLongOrNull()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(studentName?.let { "Hi, $it" } ?: "Student Dashboard", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Student workspace", style = MaterialTheme.typography.bodySmall)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    CampusMenu(false)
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
                    stats = if (state.statsError == null && !state.statsLoading) stats else null,
                    statsLoading = state.statsLoading,
                    onOpenStats = { selectedTab = StudentNavItems.items.indexOfFirst { it.route == "stats" }.coerceAtLeast(0) },
                    isLoading = isLoadingCourses,
                    errorMessage = loadError,
                    onRetry = { viewModel.load(userId.toLongOrNull()) },
                    onOpenScanner = { courseId -> onNavigateToScanner(courseId) },
                )
                else -> if (state.statsLoading && stats == null) {
                    Box(Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                } else if (state.statsError != null) {
                    Column(Modifier.fillMaxSize().padding(paddingValues).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.statsError ?: "Could not load attendance")
                        Button(onClick = { viewModel.load(userId.toLongOrNull()) }) { Text("Retry") }
                    }
                } else StatsTab(paddingValues = paddingValues, stats = stats)
            }
        }
    }
}

@Composable
private fun CoursesTab(
    paddingValues: PaddingValues,
    courses: List<CourseDto>,
    stats: AttendanceStatsDto?,
    statsLoading: Boolean,
    onOpenStats: () -> Unit,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onOpenScanner: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val shown = remember(courses, search) { courses.filter { it.matchesCourseSearch(search) } }
    if (isLoading) {
        Box(Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
            Box(Modifier.padding(18.dp)){LoadingTiles()}
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(paddingValues).consumeWindowInsets(paddingValues).imePadding(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { QuickTools(false) }
        if (errorMessage != null) {
            item {
                com.example.smartattendance.ui.components.EmptyState(
                    title = "Couldn’t load courses", message = errorMessage,
                    actionText = "Retry", onAction = onRetry
                )
            }
        } else if (courses.isEmpty()) {
            item {
                com.example.smartattendance.ui.components.EmptyState(
                    title = "No courses yet", message = "Your courses will appear here after enrollment."
                )
            }
        } else {
            item { AttendanceOverview(stats, statsLoading, onOpenStats, onRetry) }
            item {
                Text("Mark attendance", style = MaterialTheme.typography.titleLarge)
                Text("Choose a course to scan its QR code.", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                DashboardSearch(search, "Course, code or teacher") { search = it }
            }
            if (shown.isEmpty()) item { Text("No courses match your search.") }
        }
        items(if (errorMessage == null) shown.size else 0, key = { shown[it].id }) { index ->
            val course = shown[index]
            val colors = MaterialTheme.colorScheme
            Card(
                onClick = { onOpenScanner(course.id.toString()) },
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant),
                shape = MaterialTheme.shapes.large
            ) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(course.code, style = MaterialTheme.typography.labelMedium, color = colors.primary)
                        Text(course.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        course.teacherName?.takeIf { it.isNotBlank() }?.let { teacher ->
                            Text(teacher, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(course.scheduleLabel(), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(12.dp))
                    Surface(shape = MaterialTheme.shapes.medium, color = colors.primaryContainer) {
                        Icon(Icons.Default.QrCodeScanner, "Scan for ${course.name}", Modifier.padding(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsTab(paddingValues: PaddingValues, stats: AttendanceStatsDto?) {
    val sortedCourses = remember(stats) { stats?.perCourse.orEmpty().sortedByDescending { it.belowMinimum() } }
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
                        .background(Brush.linearGradient(listOf(Brand800, Brand600)))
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
                            Text(if ((stats?.totalSessions ?: 0L) > 0) "%.1f%%".format(overall*100) else "—", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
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
                StatTile("Credited", "${stats?.presentCount ?: 0}", Icons.Default.CheckCircle, MaterialTheme.colorScheme.onTertiaryContainer, MaterialTheme.colorScheme.tertiaryContainer, Modifier.weight(1f))
                StatTile("No credit", "${stats?.absentCount ?: 0}", Icons.Default.Cancel, MaterialTheme.colorScheme.onErrorContainer, MaterialTheme.colorScheme.errorContainer, Modifier.weight(1f))
                StatTile("Total", "${stats?.totalSessions ?: 0}", Icons.Default.CalendarMonth, MaterialTheme.colorScheme.onPrimaryContainer, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f))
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

        val perCourse = sortedCourses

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
                course.belowMinimum() -> MaterialTheme.colorScheme.error
                pct >= 0.85f -> MaterialTheme.colorScheme.tertiary
                pct >= 0.70f -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.secondary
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
                        Text(course.courseName, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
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
                    if (course.total > 0) {
                        Text("%.1f%% · ".format(course.percentage) + if (course.belowMinimum()) "Below minimum" else "On target",
                            color = barColor, style = MaterialTheme.typography.labelLarge)
                    }
                    key(course.courseName, course.total, course.attended) {
                        AttendancePlanner(course.attended, course.total, course.minimum.takeIf { it in 1..99 } ?: 75)
                    }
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

@Composable
internal fun DashboardSearch(value: String, hint: String, update: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = { update(it.take(80)) },
        label = { Text(hint) }, singleLine = true,
        modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (value.isNotEmpty()) IconButton(onClick = { update("") }) {
                Icon(Icons.Default.Close, contentDescription = "Clear search")
            }
        }
    )
}

@Composable
private fun AttendanceOverview(
    stats: AttendanceStatsDto?, loading: Boolean, open: () -> Unit, refresh: () -> Unit
) {
    val below = stats?.perCourse.orEmpty().filter { it.belowMinimum() }
    val count = stats?.totalSessions ?: 0L
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Brand800, Brand600))).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Overall attendance", Modifier.weight(1f), color = Color.White,
                style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = refresh, enabled = !loading) {
                Icon(Icons.Default.Refresh, "Refresh courses and attendance", tint = Color.White)
            }
        }
        when {
            loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            stats == null -> Text("Attendance unavailable. Tap refresh to retry.", color = Color.White)
            count == 0L -> Text("No counted lectures yet", color = Color.White)
            else -> {
                Text("%.1f%%".format(stats.overallPercentage), color = Color.White,
                    style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                Text("${stats.presentCount} of $count classes credited", color = Color.White)
                LinearProgressIndicator(
                    progress = { (stats.presentCount.toFloat() / count).coerceIn(0f, 1f) },
                    color = Color(0xFF95F4DB), trackColor = Color.White.copy(alpha = .22f),
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp))
                )
                val detail = when (below.size) {
                    0 -> "All courses with records meet their minimum."
                    1 -> "${below.first().courseName} is below its minimum."
                    else -> "${below.size} courses are below their minimum."
                }
                Text(detail, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                FilledTonalButton(onClick = open) { Text("View course targets") }
            }
        }
    }
}
