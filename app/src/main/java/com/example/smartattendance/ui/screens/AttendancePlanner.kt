package com.example.smartattendance.ui.screens
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.floor
@Composable
fun AttendancePlanner(attended: Long, total: Long) {
    var target by remember { mutableIntStateOf(75) }
    Spacer(Modifier.height(12.dp))
    Text("Attendance planner (recorded lectures)", style = MaterialTheme.typography.titleSmall)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(65,75,80,85).forEach { value ->
            FilterChip(selected = target == value, onClick = { target = value }, label = { Text("$value%") })
        }
    }
    if (total <= 0 || attended !in 0..total) { Text("No valid attendance data yet"); return }
    val needed = ceil((target * total.toDouble() - 100 * attended.toDouble()) / (100-target)).toLong().coerceAtLeast(0)
    val missed = floor((100 * attended.toDouble() - target * total.toDouble()) / target).toLong().coerceAtLeast(0)
    Text("Attend next $needed lectures to reach $target%")
    Text("Can miss $missed lectures and maintain target")
    Text("Estimate assumes all conducted lectures are recorded.", style = MaterialTheme.typography.bodySmall)
}
