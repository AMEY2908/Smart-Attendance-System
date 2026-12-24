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
    LaunchedEffect(reload) {
        error=""
        summary=null
        try { summary=RetrofitClient.apiService.overview() }
        catch(e:Exception) { error=deskError(e) }
    }
    LazyColumn(Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item {
            CampusBanner("ADMINISTRATION","Campus overview","Directory, academic rules and identity services.")
            Spacer(Modifier.height(16.dp))
            AdminLinks { reload++ }
            AdminTools()
            PasswordPanel(true)
            Row {
                DeviceButton()
                TextButton(onClick={RetrofitClient.logout()}) { Text("Sign out") }
            }
            TextButton(onClick={reload++}) { Text("Refresh totals") }
            if(error.isNotEmpty()) Text(error) else if(summary==null) LinearProgressIndicator()
        }
        summary?.let { s ->
            val metrics=listOf("Students" to s.students,"Teachers" to s.teachers,
                "Courses" to s.courses,"Live lectures" to s.openLectures,
                "Pending requests" to s.pending,"Active sessions" to s.activeSessions,
                "Attendance records" to s.records)
            items(metrics.chunked(2)){pair->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    pair.forEach { metric->
                        ElevatedCard(Modifier.weight(1f)){
                            Column(Modifier.padding(16.dp)){
                                Text(metric.first,style=MaterialTheme.typography.labelLarge)
                                Text(metric.second.toString(),style=MaterialTheme.typography.headlineMedium,
                                    color=if(metric.first=="Pending requests" && metric.second>0)
                                        MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
