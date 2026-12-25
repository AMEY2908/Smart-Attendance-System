package com.example.smartattendance.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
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
    if (open) DeskWindow(
        title = if (teacher) "Review requests" else "Attendance",
        close = { open = false },
        fitKeyboard = true
    ) {
        AttendanceDesk(teacher)
    }
}

@Composable
fun DeskWindow(
    title: String,
    close: () -> Unit,
    fitKeyboard: Boolean = false,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = !fitKeyboard
        )
    ) {
        Surface(Modifier.fillMaxSize()) {
            // The request dialog draws edge to edge. safeDrawing includes the IME and system bars.
            val insets = if (fitKeyboard) Modifier.safeDrawingPadding()
                         else Modifier.safeDrawingPadding().imePadding()
            Column(insets.padding(horizontal = 16.dp)) {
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
        409 -> "This request or record has already changed."
        429 -> "Please wait a minute and retry."
        400 -> "Check your selection and try again."
        else -> "Could not confirm with the server. Refresh to check."
    }
}

private data class RequestDraft(val choice: String = "", val reason: String = "")

@Composable
private fun AttendanceDesk(teacher: Boolean) {
    val api = RetrofitClient.apiService
    var days by remember { mutableStateOf(emptyList<DayDto>()) }
    var loadedAt by remember { mutableLongStateOf(0L) }
    var tickets by remember { mutableStateOf(emptyList<TicketDto>()) }
    var inbox by remember { mutableStateOf(teacher) }
    var selected by remember { mutableStateOf(LocalDate.now()) }
    var busy by remember { mutableStateOf(false) }
    var needsRefresh by remember { mutableStateOf(true) }
    var notice by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") }
    var query by remember { mutableStateOf("") }
    val drafts = remember { mutableStateMapOf<Long, RequestDraft>() }
    val replies = remember { mutableStateMapOf<Long, String>() }
    val scope = rememberCoroutineScope()

    // Confirm a write independently of reloading the lists. Never retry a POST automatically.
    fun sync(success: String = "", action: (suspend () -> Unit)? = null) {
        if (busy || (action != null && needsRefresh)) return
        busy = true
        notice = ""
        scope.launch {
            var saved = false
            try {
                if (action != null) {
                    action()
                    saved = true
                    inbox = true
                    if (!teacher) {
                        filter = "ALL"
                        query = ""
                    }
                }
                val updated = api.tickets()
                val calendar = if (teacher) emptyList() else api.days()
                tickets = updated
                days = calendar
                loadedAt = System.currentTimeMillis()
                needsRefresh = false
                val pendingTickets = updated.filter { it.state == "PENDING" }
                val openIds = pendingTickets.map { it.id }.toSet()
                replies.keys.toList().filterNot { it in openIds }.forEach { replies.remove(it) }
                val pendingIds = pendingTickets.map { it.recordId }.toSet()
                drafts.keys.toList().filter { it in pendingIds }.forEach { drafts.remove(it) }
                notice = success
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                needsRefresh = true
                notice = when {
                    saved -> "$success Refresh to see the latest records."
                    action == null -> "Could not refresh attendance. Check your connection and retry."
                    else -> if (e is retrofit2.HttpException) deskError(e) + " Tap Refresh to continue." else deskError(e)
                }
            } finally {
                busy = false
            }
        }
    }
    LaunchedEffect(Unit) { sync() }
    val pending = remember(tickets) { tickets.count { it.state == "PENDING" } }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (teacher) {
                Text("$pending pending", style = MaterialTheme.typography.titleMedium)
            } else {
                FilterChip(!inbox, { inbox = false }, { Text("Month") })
                FilterChip(inbox, { inbox = true }, { Text("Requests · $pending") })
            }
        }
        TextButton(onClick = { sync() }, enabled = !busy) { Text("Refresh") }
    }
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (notice.isNotEmpty()) Text(
        notice, Modifier.padding(vertical = 6.dp),
        color = if (needsRefresh) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
        style = MaterialTheme.typography.bodyMedium
    )
    val locked = busy || needsRefresh
    if (inbox) {
        val visible = remember(tickets, filter, query) {
            tickets.filter { it.matchesDeskFilter(filter, query) }
        }
        val list = androidx.compose.foundation.lazy.rememberLazyListState()
        LaunchedEffect(filter, query) { list.scrollToItem(0) }
        LazyColumn(state = list, verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp)) {
            item {
                OutlinedTextField(
                    value = query, onValueChange = { query = it.take(80) },
                    label = { Text(if (teacher) "Student, course or record #" else "Course, date or record #") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        if (query.isNotEmpty()) TextButton(onClick = { query = "" }) { Text("Clear") }
                    }
                )
                Row(Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL", "PENDING", "APPROVED", "REJECTED").forEach { state ->
                        FilterChip(filter == state, { filter = state }, { Text(state.deskLabel()) })
                    }
                }
            }
            if (visible.isEmpty() && !locked) item {
                Text(when {
                    tickets.isNotEmpty() -> "No matches. Try another status or search term."
                    teacher -> "No requests from your students yet."
                    else -> "No requests yet. Choose a closed lecture in Month to submit one."
                })
            }
            items(visible, key = { it.id }) { ticket ->
                TicketCard(ticket, teacher, locked, replies[ticket.id].orEmpty(),
                    onReply = { replies[ticket.id] = it },
                    onDecide = { approve, note ->
                        sync(if (approve) "Request approved." else "Request rejected.") {
                            api.decideTicket(ticket.id, DecisionRequest(approve, note))
                            replies.remove(ticket.id)
                        }
                    })
            }
        }
    } else {
        val records = remember(days) { days.groupBy { it.day } }
        val today = records[selected.toString()].orEmpty()
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 12.dp)) {
            item { SnapshotSave(days, !locked, loadedAt) }
            item { MonthGrid(selected, records) { selected = it } }
            item {
                Text(selected.format(DateTimeFormatter.ofPattern("EEE, d MMM")) +
                    " · " + today.size + if (today.size == 1) " lecture" else " lectures",
                    style = MaterialTheme.typography.titleMedium)
            }
            if (today.isEmpty() && !locked) item { Text("No attendance records for this date.") }
            items(today, key = { it.id }) { day ->
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(day.course, style = MaterialTheme.typography.titleMedium)
                        Text(day.time + " · " + day.status.deskLabel() + " · #" + day.id,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (day.medical) Text("Medical leave approved")
                        when {
                            !day.closed -> Text("Requests open after class closes.")
                            tickets.any { it.recordId == day.id && it.state == "PENDING" } ->
                                TextButton(onClick = {
                                    filter = "PENDING"
                                    query = "#" + day.id
                                    inbox = true
                                }) { Text("Pending review · View request") }
                            else -> RequestForm(day, locked, drafts[day.id] ?: RequestDraft(),
                                onDraft = { drafts[day.id] = it },
                                send = { body ->
                                    sync("Request sent for review.") {
                                        api.submitTicket(body)
                                        drafts.remove(day.id)
                                    }
                                })
                        }
                    }
                }
            }
        }
    }
}

private fun String.deskLabel() = lowercase().replaceFirstChar { it.uppercase() }

@Composable
private fun TicketCard(
    ticket: TicketDto, teacher: Boolean, locked: Boolean, reply: String,
    onReply: (String) -> Unit, onDecide: (Boolean, String) -> Unit
) {
    var decision by remember(ticket.id, ticket.state) { mutableStateOf<Boolean?>(null) }
    val colors = MaterialTheme.colorScheme
    val badge = when (ticket.state) {
        "APPROVED" -> colors.secondaryContainer to colors.onSecondaryContainer
        "REJECTED" -> colors.errorContainer to colors.onErrorContainer
        else -> colors.primaryContainer to colors.onPrimaryContainer
    }
    val change = if (ticket.kind == "MEDICAL") "Medical leave"
        else ticket.original.deskLabel() + " → " + ticket.target.deskLabel()
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (teacher) ticket.student else ticket.course, Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium)
                Surface(shape = MaterialTheme.shapes.medium, color = badge.first, contentColor = badge.second) {
                    Text(ticket.state.deskLabel(), Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium)
                }
            }
            if (teacher) Text(ticket.course, style = MaterialTheme.typography.bodyMedium)
            Text(ticket.day + " · Record #" + ticket.recordId,
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            Text(change, style = MaterialTheme.typography.titleSmall, color = colors.primary)
            Text(ticket.reason)
            if (ticket.reply.isNotBlank()) {
                HorizontalDivider()
                Text("Teacher feedback", style = MaterialTheme.typography.labelLarge)
                Text(ticket.reply)
            }
            if (teacher && ticket.state == "PENDING") {
                NoteField(reply, "Feedback for the student", enabled = !locked, change = onReply)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { decision = false }, enabled = !locked && reply.isNotBlank()) {
                        Text("Reject")
                    }
                    Button(onClick = { decision = true }, enabled = !locked && reply.isNotBlank()) {
                        Text("Approve")
                    }
                }
            }
        }
    }
    decision?.let { approve ->
        val verb = if (approve) "Approve" else "Reject"
        AlertDialog(
            onDismissRequest = { decision = null },
            title = { Text("$verb request?") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(ticket.student + " · " + ticket.course)
                    Text(ticket.day + " · Record #" + ticket.recordId)
                    Text(change)
                    Text("Your feedback", style = MaterialTheme.typography.labelLarge)
                    Text(reply.trim())
                }
            },
            confirmButton = {
                TextButton(enabled = !locked && reply.isNotBlank(), onClick = {
                    decision = null
                    onDecide(approve, reply.trim())
                }) { Text(verb) }
            },
            dismissButton = { TextButton(onClick = { decision = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun NoteField(
    value: String,
    title: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    change: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { change(it.take(400)) },
        label = { Text(title) },
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        supportingText = { Text("${value.length}/400", Modifier.fillMaxWidth(), textAlign = TextAlign.End) },
        maxLines = 4
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RequestForm(
    day: DayDto, busy: Boolean, draft: RequestDraft,
    onDraft: (RequestDraft) -> Unit, send: (TicketRequest) -> Unit
) {
    val options = day.requestOptions()
    val choice = draft.choice.takeIf { it in options }.orEmpty()
    val reason = draft.reason
    Text("Request a correction or leave", style = MaterialTheme.typography.titleSmall)
    Text("Leave out private medical details.", style = MaterialTheme.typography.bodySmall)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { option ->
            FilterChip(selected = choice == option, enabled = !busy,
                onClick = { onDraft(draft.copy(choice = if (option == choice) "" else option)) },
                label = { Text(if (option == "MEDICAL") "Medical leave" else option.deskLabel()) })
        }
    }
    if (choice.isNotEmpty()) {
        val leave = choice == "MEDICAL"
        if (leave) Text("The absence stays on record. Your course policy determines whether it counts toward your percentage.",
            style = MaterialTheme.typography.bodySmall)
        val requester = remember { BringIntoViewRequester() }
        var focused by remember { mutableStateOf(false) }
        var formHeight by remember { mutableIntStateOf(0) }
        if (focused) {
            val keyboardHeight = WindowInsets.ime.getBottom(LocalDensity.current)
            LaunchedEffect(keyboardHeight, formHeight) {
                if (keyboardHeight > 0 && formHeight > 0) {
                    // Wait for the list to use the new viewport before scrolling.
                    withFrameNanos { }
                    requester.bringIntoView()
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth()
                .bringIntoViewRequester(requester)
                .onSizeChanged { formHeight = it.height },
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NoteField(
                value = reason,
                title = "Reason",
                enabled = !busy,
                modifier = Modifier.onFocusChanged { focused = it.hasFocus }
            ) { onDraft(draft.copy(reason = it)) }
            Button(enabled = !busy && reason.isNotBlank(), onClick = {
                send(TicketRequest(day.id, if (leave) "MEDICAL" else "CORRECTION", if (leave) day.status else choice, reason.trim()))
            }) { Text("Send for review") }
        }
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
