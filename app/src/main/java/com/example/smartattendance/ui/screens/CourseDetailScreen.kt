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
import com.example.smartattendance.data.network.AttendanceRecordDto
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
    val repository = remember { SmartAttendanceRepository() }
    val scope = rememberCoroutineScope()
    val cId = courseId.toLongOrNull() ?: 0L
    val tId = teacherId.toLongOrNull() ?: 1L

    var course by remember { mutableStateOf<CourseDto?>(null) }
    var records by remember { mutableStateOf<List<AttendanceRecordDto>>(emptyList()) }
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
        when (val recordsResult = repository.getCourseAttendance(cId)) {
            is ApiResult.Success -> records = recordsResult.data
            is ApiResult.Error -> { /* keep stats empty if this fails */ }
        }
        isLoading = false
    }

    LaunchedEffect(isQRValid) {
        while (isQRValid && timeRemaining > 0) {
            delay(1000)
            timeRemaining--
        }
        if (timeRemaining == 0) {
            isQRValid = false
            qrBitmap = null
        }
    }

    val today = remember { LocalDate.now().toString() }
    val presentToday = records.count { it.date == today && it.status.equals("PRESENT", ignoreCase = true) }
    val presentCount = records.count { it.status.equals("PRESENT", ignoreCase = true) }
    val attendancePercent = if (records.isNotEmpty()) (presentCount * 100 / records.size) else 0
    val uniqueStudents = records.mapNotNull { it.studentName }.distinct().size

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

                    // Stats Card — computed from real attendance records
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredEntrance(2),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                StatColumn(Icons.Default.Groups, "Students Marked", uniqueStudents.toString())
                                StatColumn(Icons.Default.School, "Present Today", presentToday.toString(), highlight = true)
                                StatColumn(Icons.Default.Percent, "Attendance", "$attendancePercent%")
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
                            when (val result = repository.generateQr(cId, tId)) {
                                is ApiResult.Success -> {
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
                    Text(if (qrBitmap != null && isQRValid) "Regenerate" else "Generate")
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
