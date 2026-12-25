package com.example.smartattendance.ui.screens

import android.graphics.Bitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.smartattendance.data.network.AttendanceRecordDto
import com.example.smartattendance.data.network.CourseDto
import com.example.smartattendance.data.repository.ApiResult
import com.example.smartattendance.data.repository.SmartAttendanceRepository
import com.example.smartattendance.navigation.BottomNavigationBar
import com.example.smartattendance.navigation.TeacherNavItems
import com.example.smartattendance.ui.components.AttendanceCard
import com.example.smartattendance.ui.components.EmptyState
import com.example.smartattendance.ui.components.staggeredEntrance
import com.example.smartattendance.ui.theme.Accent600
import com.example.smartattendance.ui.theme.Brand600
import com.example.smartattendance.utils.QRGenerator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TeacherDashboard(
    userId: String = "teacher_001",
    onNavigateToCourseDetails: (String) -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val closeScope = rememberCoroutineScope()
    val teacherId = userId.toLongOrNull() ?: 1L

    var selectedTab by remember { mutableIntStateOf(0) }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isQRValid by remember { mutableStateOf(false) }
    var timeRemaining by remember { mutableIntStateOf(0) }
    var initialSeconds by remember { mutableIntStateOf(0) }
    val viewModel: TeacherDashboardViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val courses by viewModel::courses
    var selectedCourse by viewModel::selectedCourse
    val attendanceRecords by viewModel::attendanceRecords
    val isLoadingCourses by viewModel::isLoadingCourses
    var loadError by viewModel::loadError
    val attendanceLoading by viewModel::attendanceLoading
    val attendanceError by viewModel::attendanceError
    val lastRefresh by viewModel::lastRefresh
    val hasLocationOrRequest = rememberLocationPermission { loadError = it }
    LaunchedEffect(teacherId) { viewModel.load(teacherId) }

    var refreshRequest by remember { mutableIntStateOf(0) }

    val qrViewModel: QrSessionViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    var deadline by remember { mutableLongStateOf(0L) }
    var frameSeconds by remember { mutableIntStateOf(0) }
    fun frame(ms:Long){
        deadline=android.os.SystemClock.elapsedRealtime()+ms
        frameSeconds=((ms+999)/1000).toInt()
    }
    val activeCourseId = selectedCourse?.id
    var search by remember(activeCourseId) { mutableStateOf("") }
    var statusFilter by remember(activeCourseId) { mutableStateOf("ALL") }
    val shown = remember(attendanceRecords, search, statusFilter) {
        attendanceRecords.filter { it.matchesRecordSearch(statusFilter, search) }
    }
    val totals = remember(attendanceRecords) { attendanceRecords.groupingBy { it.status }.eachCount() }
    LaunchedEffect(activeCourseId) {
        qrBitmap = null
        isQRValid = false
        val id = activeCourseId ?: return@LaunchedEffect
        when (val result = viewModel.activeQr(id)) {
            is ApiResult.Success -> result.data?.let { session ->
                frame(session.rotatesInMs)
                qrViewModel.store(id, session.expiresInSeconds)
                qrBitmap = QRGenerator.generateQRCode(session.token, 512, 512)
                initialSeconds = session.expiresInSeconds.toInt()
                timeRemaining = qrViewModel.remaining(id)
                isQRValid = timeRemaining > 0
            }
            is ApiResult.Error -> loadError = result.message
        }
    }
    LaunchedEffect(isQRValid, activeCourseId) {
        val id = activeCourseId ?: return@LaunchedEffect
        while (isQRValid) {
            timeRemaining = qrViewModel.remaining(id)
            if (timeRemaining <= 0) {
                isQRValid = false
                qrBitmap = null
                break
            }
            val remaining=deadline-android.os.SystemClock.elapsedRealtime()
            frameSeconds=((remaining+999)/1000).coerceAtLeast(0).toInt()
            if(remaining<=0){
                qrBitmap=null
                when(val refreshed=viewModel.activeQr(id)){
                    is ApiResult.Success -> {
                        if(!isQRValid || selectedCourse?.id!=id) break
                        val next=refreshed.data
                        if(next==null || next.rotatesInMs<=0){isQRValid=false;break}
                        frame(next.rotatesInMs)
                        qrViewModel.store(id,next.expiresInSeconds)
                        qrBitmap=QRGenerator.generateQRCode(next.token,400,400)
                    }
                    is ApiResult.Error -> {loadError=refreshed.message;delay(1500)}
                }
            }
            delay(200)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, activeCourseId, refreshRequest, isQRValid) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.poll(activeCourseId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Teacher dashboard",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Class sessions",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    CampusMenu(true)
                    IconButton(onClick = onNavigateToNotifications) {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = "Notifications"
                        )
                    }
                    IconButton(onClick = onLogout) {
                        Icon(
                            Icons.AutoMirrored.Default.Logout,
                            contentDescription = "Logout"
                        )
                    }
                }
            )
        },
        bottomBar = {
            BottomNavigationBar(
                items = TeacherNavItems.items,
                currentIndex = selectedTab,
                onItemClick = { index, item ->
                    when (item.route) {
                        "profile" -> onNavigateToProfile()
                        "courses" -> {
                            val courseId = selectedCourse?.id ?: courses.firstOrNull()?.id
                            courseId?.let { onNavigateToCourseDetails(it.toString()) }
                        }
                        else -> selectedTab = index
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { QuickTools(true) }
            if (isLoadingCourses) {
                item { LoadingTiles() }
                return@LazyColumn
            }
            if (courses.isEmpty()) {
                item {
                    EmptyState(
                        title = if (loadError == null) "No courses assigned" else "Couldn’t load courses",
                        message = loadError ?: "Assigned courses will appear here.",
                        actionText = "Retry",
                        onAction = { closeScope.launch { viewModel.load(teacherId) } }
                    )
                }
                return@LazyColumn
            }
            // Course Selection
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(0),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Choose a course · ${courses.size}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            courses.forEach { course ->
                                FilterChip(
                                    selected = selectedCourse?.id == course.id,
                                    onClick = {
                                        if (selectedCourse?.id != course.id) {
                                            loadError = null
                                            isQRValid = false
                                            qrBitmap = null
                                            selectedCourse = course
                                        }
                                    },
                                    label = { Text(course.code) }
                                )
                            }
                        }
                        selectedCourse?.let {
                            Text(it.name, style = MaterialTheme.typography.titleLarge)
                            Text(it.scheduleLabel(), style = MaterialTheme.typography.bodySmall)
                            Text(if (isQRValid) "Attendance open" else "No active QR displayed",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary)
                        }
                        loadError?.let {
                            Spacer(Modifier.height(10.dp))
                            Text(it, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // QR Code Section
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
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Brand600,
                                        Accent600
                                    )
                                )
                            )
                            .padding(24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AnimatedVisibility(
                                visible = isQRValid,
                                enter = scaleIn(tween(300)) + fadeIn(
                                    tween(300)
                                ),
                                exit = scaleOut(tween(200)) + fadeOut(
                                    tween(200)
                                ),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = Color.White,
                                        shadowElevation = 4.dp,
                                    ) {
                                        qrBitmap?.let {
                                            Image(
                                                bitmap = it.asImageBitmap(),
                                                contentDescription = "QR Code",
                                                modifier = Modifier
                                                    .size(200.dp)
                                                    .padding(8.dp)
                                            )
                                        }
                                    }

                                    Spacer(
                                        modifier = Modifier.height(
                                            16.dp
                                        )
                                    )

                                    Text(if(qrBitmap==null)"Refreshing…" else "Code valid for ${frameSeconds}s", color=Color.White)
                                    val urgent = timeRemaining < 10
                                    Text(
                                        text = "Lecture closes in ${timeRemaining}s",
                                        color = if (urgent) Color(
                                            0xFFFFCDD2
                                        ) else Color.White,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(
                                        modifier = Modifier.height(
                                            8.dp
                                        )
                                    )
                                    LinearProgressIndicator(
                                        progress = { qrProgress(timeRemaining, initialSeconds) },
                                        modifier = Modifier
                                            .fillMaxWidth(0.8f)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = if (urgent) Color(
                                            0xFFFFCDD2
                                        ) else Color.White,
                                        trackColor = Color.White.copy(
                                            alpha = 0.25f
                                        ),
                                    )

                                    Spacer(
                                        modifier = Modifier.height(
                                            16.dp
                                        )
                                    )

                                    OutlinedButton(
                                        onClick = {
                                            val id = selectedCourse?.id ?: return@OutlinedButton
                                            closeScope.launch {
                                                when (val result = viewModel.closeQr(id)) {
                                                    is ApiResult.Success -> if (selectedCourse?.id == id) { isQRValid = false; qrBitmap = null }
                                                    is ApiResult.Error -> loadError = result.message
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = Color.White
                                        ),
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            Color.White.copy(alpha = 0.7f)
                                        )
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = null,
                                            modifier = Modifier.size(
                                                18.dp
                                            )
                                        )
                                        Spacer(
                                            modifier = Modifier.width(
                                                6.dp
                                            )
                                        )
                                        Text("End Attendance Session")
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = !isQRValid,
                                enter = fadeIn(tween(300)),
                                exit = fadeOut(tween(150)),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Default.QrCode2,
                                        contentDescription = null,
                                        modifier = Modifier.size(56.dp),
                                        tint = Color.White.copy(alpha = 0.85f)
                                    )
                                    Spacer(
                                        modifier = Modifier.height(
                                            8.dp
                                        )
                                    )
                                    Text(
                                        text = "Ready for attendance",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                    Spacer(
                                        modifier = Modifier.height(
                                            16.dp
                                        )
                                    )

                                    val scope =
                                        rememberCoroutineScope()
                                    var isGenerating by remember(activeCourseId) {
                                        mutableStateOf(
                                            false
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            val course =
                                                selectedCourse
                                                    ?: return@Button
                                            if (!hasLocationOrRequest()) return@Button
                                            loadError = null
                                            scope.launch {
                                                isGenerating = true
                                                when (val result =
                                                    viewModel.generateQr(
                                                        course.id,
                                                        teacherId
                                                    )) {
                                                    is ApiResult.Success -> {
                                                        if (selectedCourse?.id != course.id) {isGenerating=false;return@launch}
                                                        frame(result.data.rotatesInMs)
                                                        qrViewModel.store(course.id, result.data.expiresInSeconds)
                                                        qrBitmap =
                                                            QRGenerator.generateQRCode(
                                                                result.data.token,
                                                                400,
                                                                400
                                                            )
                                                        initialSeconds = result.data.expiresInSeconds.toInt()
                                                        timeRemaining = qrViewModel.remaining(course.id)
                                                        isQRValid = timeRemaining > 0
                                                    }

                                                    is ApiResult.Error -> {
                                                        loadError =
                                                            result.message
                                                    }
                                                }
                                                isGenerating = false
                                            }
                                        },
                                        enabled = selectedCourse != null && !isGenerating,
                                        shape = MaterialTheme.shapes.medium,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = Brand600
                                        )
                                    ) {
                                        if (isGenerating) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(
                                                    18.dp
                                                ),
                                                strokeWidth = 2.dp,
                                                color = Brand600
                                            )
                                        } else {
                                            Icon(
                                                Icons.Default.QrCode2,
                                                contentDescription = null,
                                                modifier = Modifier.size(
                                                    18.dp
                                                )
                                            )
                                        }
                                        Spacer(
                                            modifier = Modifier.width(
                                                6.dp
                                            )
                                        )
                                        Text("Start QR session")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Course history", style = MaterialTheme.typography.titleLarge)
                    lastRefresh?.let { Text("Updated at $it", style = MaterialTheme.typography.bodySmall) }
                    attendanceError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    if (attendanceRecords.isNotEmpty()) {
                        DashboardSearch(search, "Student name or date") { search = it }
                        Row(Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ALL", "PRESENT", "LATE", "ABSENT").forEach { state ->
                                val total = if (state == "ALL") attendanceRecords.size else totals[state] ?: 0
                                val label = state.lowercase().replaceFirstChar { it.uppercase() }
                                FilterChip(selected = statusFilter == state, onClick = { statusFilter = state },
                                    label = { Text("$label · $total") })
                            }
                        }
                        Text(if (shown.isEmpty()) "No matches. Change the filter or clear your search."
                            else "Showing ${shown.size} records. Tap a record to correct it.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else if (attendanceLoading) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                }
            }

            items(shown.size, key = { shown[it].id }) { idx ->
                val record = shown[idx]
                val rowScope = rememberCoroutineScope()
                var menuExpanded by remember(record.id) { mutableStateOf(false) }
                Box(modifier = Modifier.staggeredEntrance((idx + 3).coerceAtMost(7))) {
                    AttendanceCard(
                        studentName = record.studentName ?: "Unknown",
                        timestamp = "${record.date} • ${record.time}",
                        status = record.status,
                        modifier = Modifier.combinedClickable(
                            onClick = { menuExpanded = true },
                            onLongClick = { menuExpanded = true }
                        )
                    )
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        Text(
                            "Correct attendance",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        listOf("PRESENT", "ABSENT", "LATE").forEach { statusOption ->
                            DropdownMenuItem(
                                text = { Text("Mark ${statusOption.lowercase().replaceFirstChar { it.uppercase() }}") },
                                onClick = {
                                    menuExpanded = false
                                    rowScope.launch {
                                        when (val result = viewModel.updateAttendanceStatus(record.id, statusOption)) {
                                            is ApiResult.Success -> {
                                                if (selectedCourse?.id == activeCourseId) refreshRequest++
                                            }
                                            is ApiResult.Error -> loadError = result.message
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }

            if (attendanceRecords.isEmpty() && !attendanceLoading && attendanceError == null) {
                item {
                    EmptyState(
                        title = "No attendance yet",
                        message = "Share the QR code with students to start recording attendance.",
                        modifier = Modifier.staggeredEntrance(3)
                    )
                }
            }

            // Refresh Button
            item {
                OutlinedButton(
                    onClick = { refreshRequest++ },
                    enabled = selectedCourse != null && !attendanceLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(5),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (attendanceLoading) "Refreshing…" else "Refresh Attendance")
                }
            }

            // Export Button
            item {
                val exportScope = rememberCoroutineScope()
                val context = androidx.compose.ui.platform.LocalContext.current
                var isExporting by remember { mutableStateOf(false) }
                Button(
                    onClick = {
                        val course = selectedCourse ?: return@Button
                        exportScope.launch {
                            isExporting = true
                            when (val result = viewModel.exportAttendanceCsv(course.id)) {
                                is ApiResult.Success -> {
                                    try {
                                        val dir = java.io.File(context.cacheDir, "exports").apply { mkdirs() }
                                        val file = java.io.File(dir, "attendance_${course.code}.csv")
                                        file.writeBytes(result.data)
                                        val uri = androidx.core.content.FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            file
                                        )
                                        val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                            type = "text/csv"
                                            putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(
                                            android.content.Intent.createChooser(shareIntent, "Share attendance report")
                                        )
                                    } catch (e: Exception) {
                                        loadError = "Unable to share the report. Please retry."
                                    }
                                }
                                is ApiResult.Error -> loadError = result.message
                            }
                            isExporting = false
                        }
                    },
                    enabled = !isExporting && selectedCourse != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(6),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export entire course (CSV)")
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
internal fun rememberLocationPermission(onResult: (String?) -> Unit): () -> Boolean {
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        onResult(if (it[Manifest.permission.ACCESS_FINE_LOCATION] == true)
            "Precise location enabled. Tap again to start the session."
            else "Allow precise location to set the classroom attendance area.")
    }
    return {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) permission.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
        granted
    }
}
