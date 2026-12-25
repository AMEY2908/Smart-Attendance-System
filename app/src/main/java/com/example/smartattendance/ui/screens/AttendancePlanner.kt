package com.example.smartattendance.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

internal data class Projection(val rate: Double, val needed: Long, val buffer: Long)

internal fun forecast(credited: Long, counted: Long, target: Int, next: Int, earned: Int): Projection? {
    if (credited !in 0L..counted || target !in 1..99 || next !in 0..10 || earned !in 0..next) return null
    val total = counted + next
    if (total <= 0) return null
    val yes = credited + earned
    val deficit = target * total - 100L * yes
    val needed = if (deficit <= 0) 0L else (deficit + 99 - target) / (100 - target)
    return Projection(yes * 100.0 / total, needed, (-deficit / target).coerceAtLeast(0L))
}

@Composable
fun AttendancePlanner(attended: Long, total: Long, minimum: Int = 75) {
    var target by remember(minimum) { mutableIntStateOf(minimum) }
    var horizon by remember { mutableIntStateOf(5) }
    var wins by remember { mutableIntStateOf(5) }
    var expand by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Spacer(Modifier.height(12.dp))
    Text("Course minimum $minimum%", style = MaterialTheme.typography.titleSmall)
    if (total <= 0 || attended !in 0L..total) {
        Text("Your forecast appears after the first counted class.")
        return
    }
    val current = forecast(attended, total, minimum, 0, 0) ?: return
    val warning = when {
        current.needed > 0 -> "Below minimum. Earn credit in the next ${current.needed} classes to recover."
        current.buffer == 0L -> "One missed class would put you below the minimum."
        else -> "You can miss ${current.buffer} classes and still meet the minimum."
    }
    Text(warning, color = if (current.buffer == 0L) colors.error else colors.secondary,
        style = MaterialTheme.typography.bodyMedium)
    TextButton(onClick = { expand = !expand }) { Text(if (expand) "Hide forecast" else "Plan upcoming classes") }
    if (!expand) return
    Text("Personal target", style = MaterialTheme.typography.labelLarge)
    Choices(listOf(minimum,65,75,80,85,90).distinct().sorted().map { "$it%" }, "$target%") {
        target = it.dropLast(1).toInt()
    }
    Text("Next counted classes", style = MaterialTheme.typography.labelLarge)
    Choices(listOf("1","3","5","10"), horizon.toString()) {
        horizon = it.toInt()
        wins = horizon
    }
    Text("Earn credit in $wins of $horizon")
    Slider(value = wins.toFloat(), onValueChange = { wins = it.roundToInt().coerceIn(0, horizon) },
        valueRange = 0f..horizon.toFloat(), steps = horizon - 1)
    val result = forecast(attended,total,target,horizon,wins) ?: return
    Surface(shape = MaterialTheme.shapes.medium,
        color = if (result.needed > 0) colors.primaryContainer else colors.secondaryContainer) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Projected %.1f%%".format(result.rate), style = MaterialTheme.typography.titleLarge)
            Text(if (result.needed > 0) "After that, earn credit in ${result.needed} more consecutive classes to reach $target%."
                else "Target met. You could then miss ${result.buffer} more classes and keep $target%.")
            if (target < minimum) Text("The course still requires $minimum%.")
        }
    }
    Text("Estimates only. Exclude any classes excused by course policy.", style = MaterialTheme.typography.bodySmall)
}
