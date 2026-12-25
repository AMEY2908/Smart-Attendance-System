package com.example.smartattendance.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.smartattendance.data.network.*
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.launch

internal fun stamp(value:Long):String = if(value<=0) "Unknown" else DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT).format(Date(value))

@Composable
fun DeviceButton() {
    var visible by remember { mutableStateOf(false) }
    OutlinedButton(onClick={visible=true}) { Text("Active devices") }
    if(visible) DeskWindow("Active devices",{visible=false}) { DeviceList() }
}

@Composable
private fun DeviceList() {
    val api=RetrofitClient.apiService
    val scope=rememberCoroutineScope()
    var rows by remember { mutableStateOf(emptyList<DeviceDto>()) }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var remove by remember { mutableStateOf<String?>(null) }
    fun load(id:String?=null) {
        if(busy) return
        busy=true
        error=""
        scope.launch {
            try {
                if(id=="all") api.removeOthers() else if(id!=null) api.removeDevice(id)
                rows=api.devices().sortedByDescending { it.current }
            } catch(e:Exception) { error=deskError(e) }
            finally { busy=false }
        }
    }
    LaunchedEffect(Unit) { load() }
    if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    Text("Each sign-in is listed separately. Signing out stops server access. Saved offline copies expire separately.")
    Row {
        TextButton(onClick={load()},enabled=!busy) { Text("Refresh") }
        TextButton(onClick={remove="all"},enabled=!busy && rows.any{!it.current}) { Text("Sign out all others") }
    }
    if(error.isNotEmpty()) Text(error)
    LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp)) {
        items(rows,key={it.id}) { d ->
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(d.label,style=MaterialTheme.typography.titleMedium)
                    Text("Last active · "+stamp(d.seen))
                    Text("Expires · "+stamp(d.expires))
                    if(d.current) Text("This session",color=MaterialTheme.colorScheme.primary)
                    else TextButton(onClick={remove=d.id},enabled=!busy) { Text("Sign out") }
                }
            }
        }
    }
    remove?.let { target ->
        AlertDialog(onDismissRequest={remove=null},title={Text(if(target=="all") "Sign out all other sessions?" else "Sign out this session?")},
            confirmButton={TextButton(onClick={remove=null;load(target)}) {Text("Sign out")}},
            dismissButton={TextButton(onClick={remove=null}) {Text("Cancel")}})
    }
}

@Composable
fun AdminOverview() {
    var summary by remember { mutableStateOf<OverviewDto?>(null) }
    var error by remember { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }
    var period by remember { mutableStateOf("30 days") }
    var rows by remember { mutableStateOf<List<InsightDto>?>(null) }
    var analyticsError by remember { mutableStateOf("") }
    var belowOnly by remember { mutableStateOf(false) }
    LaunchedEffect(reload) {
        error = ""
        summary = null
        try { summary = RetrofitClient.apiService.overview() }
        catch(e: Exception) { error = deskError(e) }
    }
    LaunchedEffect(period, reload) {
        analyticsError = ""
        rows = null
        try { rows = RetrofitClient.apiService.insights(period.substringBefore(" ").toInt()) }
        catch (e: Exception) { analyticsError = deskError(e) }
    }
    val ranked = remember(rows) { rankedCourses(rows.orEmpty()) }
    val below = remember(ranked) { ranked.filter { it.underCourseMinimum() } }
    val visible = if (belowOnly) below else ranked
    LazyColumn(Modifier.fillMaxSize().safeDrawingPadding(),
        contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            val pending = summary?.pending
            CampusBanner("ADMINISTRATION", "Campus overview", when (pending?.toLong()) {
                null -> if (error.isEmpty()) "Updating totals…" else "Totals unavailable"
                0L -> "No requests awaiting review"
                1L -> "1 request awaiting teacher review"
                else -> "$pending requests awaiting teacher review"
            })
            Spacer(Modifier.height(10.dp))
            AdminLinks { reload++ }
            AdminTools()
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = { reload++ }) { Text("Refresh") }
                TextButton(onClick = { RetrofitClient.logout() }) { Text("Sign out") }
            }
            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
            else if (summary == null) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        summary?.let { s ->
            val metrics = listOf("Students" to s.students, "Teachers" to s.teachers,
                "Courses" to s.courses, "Live lectures" to s.openLectures,
                "Active sessions" to s.activeSessions, "Attendance records" to s.records)
            items(metrics.chunked(2)) { pair ->
                Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { metric ->
                        OutlinedCard(Modifier.weight(1f)) {
                            Column(Modifier.padding(14.dp)) {
                                Text(metric.first,style = MaterialTheme.typography.labelLarge)
                                Text(metric.second.toString(),style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
        item { PasswordPanel(true); DeviceButton() }
        item {
            Text("Course performance", style = MaterialTheme.typography.titleLarge)
            Choices(listOf("7 days","30 days","90 days"),period) {
                if (period != it) { rows = null; period = it }
            }
            when {
                analyticsError.isNotEmpty() -> Text(analyticsError, color = MaterialTheme.colorScheme.error)
                rows == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
                ranked.isEmpty() -> Text("No counted records in this period.")
                else -> {
                    key(reload, period) { Distribution(rows.orEmpty(), period) }
                    Spacer(Modifier.height(12.dp))
                    Text("${below.size} of ${ranked.size} courses below minimum",
                        style = MaterialTheme.typography.titleMedium)
                    Text("Based on credited records in this period. Courses without records are excluded.",
                        style = MaterialTheme.typography.bodySmall)
                    FilterChip(belowOnly, { belowOnly = !belowOnly }, { Text("Below minimum only") })
                    if (visible.isEmpty()) Text("All measured courses meet their minimum.")
                }
            }
        }
        items(visible, key = { it.id }) { row ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(row.code + " · " + row.name, style = MaterialTheme.typography.titleMedium)
                    val rate = row.credited().toFloat() / row.total()
                    val low = row.underCourseMinimum()
                    val ink = if (low) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                    Text("%.1f%%".format(rate * 100) + " · Minimum ${row.minimum}% · " +
                        if (low) "Below minimum" else "On target", color = ink)
                    LinearProgressIndicator(progress = { rate }, modifier = Modifier.fillMaxWidth(), color = ink)
                    Text("${row.credited()} of ${row.total()} credited", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

internal fun InsightDto.underCourseMinimum() = total() > 0 && credited() * 100 < total() * minimum

internal fun rankedCourses(rows: List<InsightDto>) = rows.filter { it.total() > 0 }
    .sortedWith(compareBy<InsightDto> { it.credited() * 100.0 / it.total() - it.minimum }.thenBy { it.code })
