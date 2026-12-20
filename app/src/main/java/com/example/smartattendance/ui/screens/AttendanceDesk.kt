package com.example.smartattendance.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.smartattendance.data.network.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun DeskButton(teacher:Boolean) {
    var open by remember { mutableStateOf(false) }
    TextButton(onClick={ open=true }) { Text(if(teacher) "Requests" else "Calendar") }
    if(open) DeskWindow(if(teacher) "Review requests" else "Attendance", { open=false }) {
        AttendanceDesk(teacher)
    }
}

@Composable
fun DeskWindow(title:String, close:()->Unit, content:@Composable ()->Unit) {
    Dialog(onDismissRequest=close,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().imePadding().padding(horizontal=16.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(title, Modifier.weight(1f),style=MaterialTheme.typography.headlineSmall)
                    TextButton(onClick=close) { Text("Close") }
                }
                content()
            }
        }
    }
}

internal fun deskError(e:Exception):String {
    if(e is CancellationException) throw e
    return when((e as? retrofit2.HttpException)?.code()) {
        403 -> "You no longer have access."
        409 -> "Request or record changed. Refresh before continuing."
        429 -> "Please wait a minute and retry."
        400 -> "Check your selection and try again."
        else -> "Could not confirm with the server. Refresh to check."
    }
}

@Composable
private fun AttendanceDesk(teacher:Boolean) {
    val api=RetrofitClient.apiService
    var days by remember { mutableStateOf(emptyList<DayDto>()) }
    var loadedAt by remember { mutableLongStateOf(0L) }
    var tickets by remember { mutableStateOf(emptyList<TicketDto>()) }
    var inbox by remember { mutableStateOf(teacher) }
    var selected by remember { mutableStateOf(LocalDate.now()) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    val scope=rememberCoroutineScope()
    fun sync(action:(suspend ()->Unit)?=null) {
        if(busy) return
        busy=true
        notice=""
        scope.launch {
            try {
                action?.invoke()
                if(action!=null) inbox=true
                tickets=api.tickets()
                if(!teacher) { days=api.days(); loadedAt=System.currentTimeMillis() }
                if(action!=null) notice="Saved"
            } catch(e:Exception) { notice=deskError(e) }
            finally { busy=false }
        }
    }
    LaunchedEffect(Unit) { sync() }
    Row(verticalAlignment=Alignment.CenterVertically) {
        if(!teacher) FilterChip(!inbox,{ inbox=false },{ Text("Month") })
        Spacer(Modifier.width(8.dp))
        FilterChip(inbox,{ inbox=true },{ Text("Requests · "+tickets.count { it.state=="PENDING" }) })
        Spacer(Modifier.weight(1f))
        TextButton(onClick={ sync() },enabled=!busy) { Text("Refresh") }
    }
    if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    if(notice.isNotEmpty()) Text(notice,Modifier.padding(vertical=8.dp))
    if(inbox) {
        LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp)) {
            if(tickets.isEmpty() && !busy) item { Text("No requests yet") }
            items(tickets,key={it.id}) { t ->
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                        Text(t.course,style=MaterialTheme.typography.titleMedium)
                        Text(t.student+" · "+t.day+" · #"+t.recordId)
                        Text(if(t.kind=="MEDICAL") "Medical leave" else t.original+" → "+t.target)
                        Text(t.reason)
                        Text(t.state,color=MaterialTheme.colorScheme.primary)
                        if(t.reply.isNotBlank()) Text("Teacher feedback · "+t.reply)
                        if(teacher && t.state=="PENDING") {
                            var reply by remember { mutableStateOf("") }
                            NoteField(reply,"Decision note") { reply=it }
                            Row {
                                listOf(true,false).forEach { approve ->
                                    TextButton(enabled=!busy && reply.isNotBlank(),onClick={
                                        val body=DecisionRequest(approve,reply)
                                        sync { api.decideTicket(t.id,body) }
                                    }) { Text(if(approve) "Approve" else "Reject") }
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        val records=remember(days) { days.groupBy { it.day } }
        val today=records[selected.toString()].orEmpty()
        SnapshotSave(days,!busy && notice.isEmpty(),loadedAt)
        LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) {
            item { MonthGrid(selected,records) { selected=it } }
            item { Text(selected.format(DateTimeFormatter.ofPattern("EEE, d MMM"))+" · "+today.size+" lectures",
                style=MaterialTheme.typography.titleMedium) }
            items(today,key={it.id}) { d ->
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                        Text(d.course+" · "+d.time,style=MaterialTheme.typography.titleMedium)
                        Text(d.status+" · #"+d.id+if(d.medical) " · Medical leave approved" else "")
                        when {
                            !d.closed -> Text("Requests open after class closes")
                            tickets.any { it.recordId==d.id && it.state=="PENDING" } -> Text("Pending review")
                            else -> RequestForm(d,busy) { body -> sync { api.submitTicket(body) } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteField(value:String,title:String,change:(String)->Unit) {
    OutlinedTextField(value,{ change(it.take(400)) },label={ Text(title) },modifier=Modifier.fillMaxWidth(),maxLines=4)
}

@Composable
private fun RequestForm(day:DayDto,busy:Boolean,send:(TicketRequest)->Unit) {
    var choice by remember(day) { mutableStateOf("") }
    var reason by remember(day) { mutableStateOf("") }
    Text("Request a correction or leave",style=MaterialTheme.typography.labelMedium)
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        val options=listOf("PRESENT","LATE","ABSENT")-day.status
        (options+if(day.status=="ABSENT" && !day.medical) listOf("MEDICAL") else emptyList()).forEach { option ->
            FilterChip(choice==option,{ choice=option },{ Text(if(option=="MEDICAL") "Medical leave" else option.lowercase()) })
        }
    }
    if(choice.isNotEmpty()) {
        val leave=choice=="MEDICAL"
        if(leave) Text("Leave documents the absence. Your percentage stays unchanged.")
        NoteField(reason,"Reason • omit private medical details") { reason=it }
        Button(enabled=!busy && reason.isNotBlank(),onClick={
            send(TicketRequest(day.id,if(leave) "MEDICAL" else "CORRECTION",if(leave) day.status else choice,reason))
        }) { Text("Send for review") }
    }
}

@Composable
internal fun MonthGrid(selected:LocalDate,records:Map<String,List<DayDto>>,pick:(LocalDate)->Unit) {
    val first=selected.withDayOfMonth(1)
    val scheme=MaterialTheme.colorScheme
    Column {
        Row(verticalAlignment=Alignment.CenterVertically) {
            TextButton(onClick={pick(first.minusMonths(1))}) { Text("Prev") }
            Text(selected.format(DateTimeFormatter.ofPattern("MMMM yyyy")),Modifier.weight(1f),textAlign=TextAlign.Center)
            TextButton(onClick={pick(first.plusMonths(1))}) { Text("Next") }
        }
        Row { "MTWTFSS".forEach { Text(it.toString(),Modifier.weight(1f),textAlign=TextAlign.Center) } }
        val offset=first.dayOfWeek.value-1
        repeat((offset+first.lengthOfMonth()+6)/7) { week ->
            Row {
                repeat(7) { col ->
                    val n=week*7+col-offset+1
                    val cell=Modifier.weight(1f).height(50.dp).padding(1.dp)
                    if(n !in 1..first.lengthOfMonth()) Spacer(cell)
                    else {
                        val date=first.withDayOfMonth(n)
                        val statuses=records[date.toString()].orEmpty().map { it.status.take(1) }.distinct()
                        val active=selected==date
                        Surface(onClick={pick(date)},modifier=cell,shape=MaterialTheme.shapes.small,
                            color=when { active->scheme.primary; "A" in statuses->scheme.errorContainer
                                statuses.isNotEmpty()->scheme.secondaryContainer; else->scheme.surface }) {
                            Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                                Text(n.toString())
                                if(statuses.isNotEmpty()) Text(statuses.joinToString(""),style=MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
        Text("P  Present    A  Absent    L  Late",style=MaterialTheme.typography.labelMedium)
        TextButton(onClick={pick(LocalDate.now())}) { Text("Today") }
    }
}
