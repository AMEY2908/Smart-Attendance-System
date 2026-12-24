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
fun AttendancePlanner(attended: Long, total: Long, minimum:Int=75) {
    var target by remember(minimum) { mutableIntStateOf(minimum) }
    Spacer(Modifier.height(12.dp))
    Text("Planner · Course minimum $minimum%", style = MaterialTheme.typography.titleSmall)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(minimum,65,75,80,85).distinct().forEach { value ->
            FilterChip(selected = target == value, onClick = { target = value }, label = { Text("$value%") })
        }
    }
    if (total <= 0 || attended !in 0..total) { Text("No valid attendance data yet"); return }
    val needed = ceil((target * total.toDouble() - 100 * attended.toDouble()) / (100-target)).toLong().coerceAtLeast(0)
    val missed = floor((100 * attended.toDouble() - target * total.toDouble()) / target).toLong().coerceAtLeast(0)
    if(needed>0) Text("Attend the next $needed lectures to reach $target%") else Text("Target reached")
    Text("Can miss $missed lectures and maintain target")
    Text("Estimate assumes all conducted lectures are recorded.", style = MaterialTheme.typography.bodySmall)
}
