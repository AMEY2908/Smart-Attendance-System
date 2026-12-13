package com.example.smartattendance.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.smartattendance.data.network.CourseStatsDto
import com.example.smartattendance.data.network.CourseDto
import com.example.smartattendance.data.repository.ApiResult
import com.example.smartattendance.data.repository.SmartAttendanceRepository
import com.example.smartattendance.ui.components.staggeredEntrance
import com.example.smartattendance.utils.QRGenerator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseDetailsScreen(
    courseId: String,
    teacherId: String,
    onBack: () -> Unit
) {
    val repository = androidx.hilt.navigation.compose.hiltViewModel<RepositoryViewModel>().repository
    val scope = rememberCoroutineScope()
    val cId = courseId.toLongOrNull() ?: 0L
    val tId = teacherId.toLongOrNull() ?: 1L

    var course by remember { mutableStateOf<CourseDto?>(null) }
    var stats by remember(cId) { mutableStateOf<CourseStatsDto?>(null) }
    var statsError by remember(cId) { mutableStateOf<String?>(null) }
    var refresh by remember(cId) { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    var showQRDialog by remember { mutableStateOf(false) }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isGenerating by remember { mutableStateOf(false) }
    var isQRValid by remember { mutableStateOf(false) }
    var timeRemaining by remember { mutableIntStateOf(60) }
    var qrError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(cId) {
        isLoading = true
        when (val courseResult = repository.getCourse(cId)) {
            is ApiResult.Success -> { course = courseResult.data; loadError = null }
            is ApiResult.Error -> loadError = courseResult.message
        }
        isLoading = false
    }

    val qrViewModel: QrSessionViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val activeCourseId = cId
    LaunchedEffect(activeCourseId) {
        qrBitmap = null
        isQRValid = false
        val id = activeCourseId ?: return@LaunchedEffect
        when (val result = repository.activeQr(id)) {
            is ApiResult.Success -> result.data?.let { session ->
                qrViewModel.store(id, session.expiresInSeconds)
                qrBitmap = QRGenerator.generateQRCode(session.token, 512, 512)
                timeRemaining = qrViewModel.remaining(id)
                isQRValid = timeRemaining > 0
            }
            is ApiResult.Error -> qrError = result.message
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
            delay(250)
        }
    }

    LaunchedEffect(cId, refresh, isQRValid) {
        while (true) {
            when (val result = repository.getCourseStats(cId)) {
                is ApiResult.Success -> { stats = result.data; statsError = null }
                is ApiResult.Error -> statsError = result.message
            }
            delay(5000)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(course?.name ?: "Course") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        floatingActionButton = {
            if (course != null) {
                ExtendedFloatingActionButton(
                    onClick = { showQRDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(Icons.Default.QrCode, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate QR")
                }
            }
        }
    ) { paddingValues ->
        when {
            isLoading -> Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            course == null -> Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(loadError ?: "Course not found", color = MaterialTheme.colorScheme.error)
            }

            else -> {
                val c = course!!
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Course Info Card
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredEntrance(0),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(c.code, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(c.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))
                                HorizontalDivider()
                                Spacer(modifier = Modifier.height(16.dp))

                                InfoRow("Teacher", c.teacherName ?: "—")
                                Spacer(modifier = Modifier.height(10.dp))
                                InfoRow("Credits", c.credits?.let { "$it credits" } ?: "—")
                                Spacer(modifier = Modifier.height(10.dp))
                                InfoRow("Department", c.department ?: "—")
                            }
                        }
                    }

                    // Schedule Card
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredEntrance(1),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.MeetingRoom, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Schedule", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(12.dp))

                                if (c.dayOfWeek != null || c.startTime != null || c.roomNumber != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        ScheduleStat("Day", c.dayOfWeek ?: "—")
                                        ScheduleStat("Time", if (c.startTime != null) "${c.startTime}-${c.endTime}" else "—")
                                        ScheduleStat("Room", c.roomNumber ?: "—")
                                    }

                                    if (c.building != null) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        HorizontalDivider()
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text("Building: ${c.building}", style = MaterialTheme.typography.bodyMedium)
                                    }
                                } else {
                                    Text(
                                        "No schedule set for this course",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Attendance overview", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                    TextButton(onClick = { refresh++ }) { Text("Refresh") }
                                }
                                statsError?.let { Text("Refresh failed: $it", color = MaterialTheme.colorScheme.error) }
                                val st = stats
                                if (st == null) {
                                    Text(if (statsError == null) "Loading statistics…" else "Statistics unavailable")
                                } else {
                                    Text("Enrolled students: ${st.enrolledStudents}")
                                    Text("${st.date} • Latest lecture")
                                    if (st.sessionId == null) Text("No lecture today") else {
                                        Text(if (st.sessionOpen) "Session active or finalizing" else "Session closed")
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                            StatColumn(Icons.Default.School, "Present", st.present.toString(), true)
                                            StatColumn(Icons.Default.Groups, "Absent", st.absent.toString())
                                            StatColumn(Icons.Default.MeetingRoom, "Late", st.late.toString())
                                        }
                                        if (st.sessionOpen) Text("Not yet marked: ${st.unmarked}")
                                        Text("Attendance: ${st.percentage?.let { "$it%" } ?: "Pending / no records"}")
                                        st.percentage?.let { LinearProgressIndicator(progress = { (it / 100).toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth()) }
                                    }
                                    HorizontalDivider()
                                    Text("Last 7 days • Completed lectures", style = MaterialTheme.typography.titleSmall)
                                    st.weekly.forEach { day ->
                                        Text("${day.date}: ${day.percentage?.let { "$it% (${day.present}/${day.total})" } ?: "No records"}")
                                        day.percentage?.let { LinearProgressIndicator(progress = { (it / 100).toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth()) }
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(64.dp)) }
                }
            }
        }
    }

    if (showQRDialog) {
        AlertDialog(
            onDismissRequest = {
                showQRDialog = false
                qrError = null
            },
            title = { Text("Generate QR Code") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (qrBitmap != null && isQRValid) {
                        Image(
                            bitmap = qrBitmap!!.asImageBitmap(),
                            contentDescription = "QR Code",
                            modifier = Modifier.size(220.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Expires in ${timeRemaining}s", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Text("Generate a QR code for ${course?.name ?: "this course"} attendance?")
                    }
                    qrError?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            isGenerating = true
                            qrError = null
                            if (isQRValid) {
                                when (val result = repository.closeQr(cId)) {
                                    is ApiResult.Success -> { isQRValid = false; qrBitmap = null }
                                    is ApiResult.Error -> qrError = result.message
                                }
                                isGenerating = false
                                return@launch
                            }
                            when (val result = repository.generateQr(cId, tId)) {
                                is ApiResult.Success -> {
                                    qrViewModel.store(cId, result.data.expiresInSeconds)
                                    qrBitmap = QRGenerator.generateQRCode(result.data.token, 512, 512)
                                    timeRemaining = result.data.expiresInSeconds.toInt()
                                    isQRValid = true
                                }
                                is ApiResult.Error -> qrError = result.message
                            }
                            isGenerating = false
                        }
                    },
                    enabled = !isGenerating
                ) {
                    Text(if (qrBitmap != null && isQRValid) "End Attendance Session" else "Generate / View Active QR")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showQRDialog = false
                    qrError = null
                }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ScheduleStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun StatColumn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSecondaryContainer)
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
