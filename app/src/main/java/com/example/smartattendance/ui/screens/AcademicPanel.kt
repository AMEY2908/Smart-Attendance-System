package com.example.smartattendance.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.smartattendance.data.network.*
import java.time.LocalDate
import kotlinx.coroutines.*

private val service get()=RetrofitClient.apiService

private typealias Save = (suspend () -> Unit) -> Unit
private val week=listOf("Mon","Tue","Wed","Thu","Fri","Sat","Sun")
@Composable
internal fun Tile(content:@Composable ColumnScope.()->Unit){
    ElevatedCard(Modifier.fillMaxWidth()){
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
    }
}
@Composable
internal fun PasswordPanel(change:Boolean,initial:String=""){
    var open by remember {mutableStateOf(false)}
    val title=if(change)"Change password" else "Forgot password or activate account"
    TextButton({open=true}){Text(title)}
    if(!open)return
    DeskWindow(title,{open=false}){
        val scope=rememberCoroutineScope()
        var mail by remember {mutableStateOf(initial)}
        var old by remember {mutableStateOf("")}
        var password by remember {mutableStateOf("")}
        var repeat by remember {mutableStateOf("")}
        var status by remember {mutableStateOf("")}
        var wait by remember {mutableStateOf(false)}
        var complete by remember {mutableStateOf(false)}
        fun request(block:suspend ()->String){
            wait=true
            scope.launch{
                try{status=block()}catch(e:Exception){status=deskError(e)}
                finally{wait=false}
            }
        }
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
            if(!change && !complete){
                Field("Account email",mail){mail=it}
                OutlinedButton({val address=mail.trim()
                    request{service.requestCode(mapOf("email" to address))
                        "If registered, check your inbox for an 8-digit code. It expires in 10 minutes."}
                },enabled=!wait && '@' in mail){Text("Email verification code")}
            }
            if(!complete){
                val mask=androidx.compose.ui.text.input.PasswordVisualTransformation()
                OutlinedTextField(old,{old=it},Modifier.fillMaxWidth(),singleLine=true,visualTransformation=mask,
                    label={Text(if(change)"Current password" else "Verification code")})
                OutlinedTextField(password,{password=it},Modifier.fillMaxWidth(),singleLine=true,visualTransformation=mask,label={Text("New password · 12+ characters")})
                OutlinedTextField(repeat,{repeat=it},Modifier.fillMaxWidth(),singleLine=true,visualTransformation=mask,label={Text("Confirm password")})
                Text("Saving signs out all devices. Maximum 72 UTF-8 bytes.")
                Button({
                    val current=old;val next=password;val address=mail.trim()
                    request{
                        if(change){service.changePassword(PasswordChange(current,next));RetrofitClient.logout()}
                        else if(!service.recover(PasswordReset(address,current,next)))return@request "Invalid or expired code."
                        old="";password="";repeat="";complete=true
                        "Password saved. Close this window and sign in."
                    }
                },enabled=!wait && password.isNotBlank() && password.length>=12 && password.toByteArray().size<=72 &&
                    repeat==password && (if(change)old.isNotEmpty() else old.matches(Regex("[0-9]{8}")))){Text("Save password")}
            }
            if(wait)LinearProgressIndicator()
            Text(status)
        }
    }
}

@Composable
internal fun AcademicPanel(admin:Boolean){
    var data by remember {mutableStateOf<Academics?>(null)}
    var page by remember {mutableStateOf("Agenda")}
    var status by remember {mutableStateOf("")}
    var busy by remember {mutableStateOf(false)}
    var revision by remember {mutableIntStateOf(0)}
    val scope=rememberCoroutineScope()
    val save:Save={ task ->
        if(!busy){
            busy=true;status=""
            scope.launch {
                try {task();status="Saved";revision++}
                catch(e:Exception){status=deskError(e)}
                finally{busy=false}
            }
        }
    }
    LaunchedEffect(revision){
        busy=true
        try{data=service.academics()}
        catch(e:Exception){status=deskError(e)}
        finally{busy=false}
    }
    Choices(listOf("Agenda","Shortage","Archive")+if(admin)listOf("Slots","Holidays","Policy","Import","Students")else emptyList(),page){
        if(!busy){page=it;status=""}
    }
    Row(Modifier.fillMaxWidth()){
        TextButton({status="";revision++},enabled=!busy){Text("Refresh")}
        Text(status,Modifier.weight(1f),color=MaterialTheme.colorScheme.primary)
    }
    if(busy && data==null)LoadingTiles() else if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
    val d=data?:return
    val active=d.courses.filterNot{it.archived}
    var selected by remember {mutableStateOf("")}
    val course=active.firstOrNull{it.code==selected}?:active.firstOrNull()
    if(page in listOf("Policy","Import","Slots")){
        if(course==null){Text("Create an active course in Manage first.");return}
        Choices(active.map{it.code},course.code){if(!busy)selected=it}
    }
    val schedule = remember(d) { d.agenda.mapNotNull(::timedClass).sortedBy { it.start } }
    val now = if (page == "Agenda") agendaClock() else null
    var range by remember { mutableStateOf("28 days") }
    val start = now?.toLocalDate()
    val until = start?.plusDays(when (range) { "Today" -> 1L; "7 days" -> 7L; else -> 28L })
    val visible = remember(schedule, start, until) {
        if (start == null || until == null) emptyList()
        else schedule.filter { it.start.toLocalDate() >= start && it.start.toLocalDate() < until }
    }
    key(page,course?.id){
        LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(bottom=40.dp)){
            when(page){
                "Agenda"-> if (now != null && start != null && until != null) {
                    item {
                        Choices(listOf("Today","7 days","28 days"),range){range=it}
                        Text("Campus time · Match your phone to the campus time zone.",
                            style=MaterialTheme.typography.bodySmall)
                    }
                    item { SchedulePreview(visible, now) }
                    items(d.holidays.filter { it.day >= start.toString() && it.day < until.toString() }) {
                        Text(it.day+" · "+it.title,color=MaterialTheme.colorScheme.tertiary)
                    }
                    if(visible.isEmpty())item{Text("No scheduled classes in this period.")}
                    items(visible,key={it.lesson.id.toString()+"/"+it.lesson.day}){ entry -> Tile{
                        val slot = entry.lesson
                        LessonTitle(slot, entry.state(now))
                        if(admin && entry.state(now) == "Upcoming" && slot.state=="Upcoming"){
                            var move by remember(slot.id,slot.day){mutableStateOf(false)}
                            OutlinedButton({move=!move}){Text(if(move)"Keep class" else "Reschedule or cancel")}
                            if(move){
                                SlotEditor(slot.course_id,slot,save)
                                TextButton({save{service.removeMeeting(slot.id,slot.course_id,slot.day)}},enabled=!busy){Text("Cancel only this date")}
                            }
                        }
                    }}
                }
                "Slots"->course?.let{c->
                    item{Tile{Text("Add class · "+c.name);SlotEditor(c.id,null,save)}}
                    items(d.slots.orEmpty().filter{it.course_id==c.id},key={it.id}){slot->Tile{
                        LessonTitle(slot)
                        ConfirmAction("Remove "+(if(slot.day==null)"weekly series" else "one-time class"),"Remove from future agendas?"){
                            save{service.removeMeeting(slot.id,c.id,null)}
                        }
                    }}
                }
                "Holidays"->{
                    item{Tile{
                        var date by remember{mutableStateOf(LocalDate.now().toString())}
                        var name by remember{mutableStateOf("")}
                        Field("YYYY-MM-DD",date){date=it}
                        Field("Holiday name",name){name=it}
                        Button({save{service.holiday(HolidayInput(date,name))}},enabled=name.isNotBlank()&&!busy){Text("Save campus holiday")}
                    }}
                    items(d.holidays){h->Tile{
                        Text(h.day+" · "+h.title)
                        ConfirmAction("Remove holiday","Restore classes for this date?"){save{service.holiday(HolidayInput(h.day,""))}}
                    }}
                }
                "Policy"->course?.let{c->item{Tile{
                    var target by remember(c){mutableStateOf(c.minimum.toString())}
                    var late by remember(c){mutableStateOf(c.late_credit)}
                    var excused by remember(c){mutableStateOf(c.excuse_medical)}
                    Text(c.name,style=MaterialTheme.typography.titleLarge)
                    Field("Minimum % (1–99)",target){target=it}
                    Toggle("Count late arrivals",late){late=it}
                    Toggle("Exclude approved medical absences",excused){excused=it}
                    Text("These rules recalculate all closed lectures for this course.")
                    key(c){PlacementForm(c,"Save course settings",target.toIntOrNull() in 1..99){g->
                        val policy=PolicyInput(g,target.toInt(),late,excused)
                        save{service.policy(c.id,policy)}
                    }}
                    ConfirmAction("Archive course","Remove "+c.code+" from current reports and schedules? History stays available. This cannot be undone in the app."){
                        save{service.archive(c.id)}
                    }
                }}}
                "Import"->course?.let{c->item{Tile{CsvImport(c.id){revision++}}}}
                "Students"->item{StudentPlacement(d.students.orEmpty(),save)}
                "Shortage"->{
                    if(d.shortage.isEmpty())item{Text("No students below the minimum in recorded classes.")}
                    items(d.shortage){r->Tile{
                        Text(r.code+" · "+r.name+" "+r.roll_number.orEmpty(),style=MaterialTheme.typography.titleMedium)
                        Text("${r.attended}/${r.total} credited · Attend ${r.needed} more to reach ${r.minimum}%")
                    }}
                }
                "Archive"->{
                    if(d.courses.none{it.archived})item{Text("No archived courses.")}
                    items(d.courses.filter{it.archived}){c->Tile{
                        Text(c.code+" · "+c.name)
                        Text(listOfNotNull(c.academic_year,c.term?.let{"Semester $it"},c.cohort,c.section).joinToString(" · "))
                    }}
                }
            }
        }
    }
}

@Composable
internal fun ConfirmAction(title:String,question:String,confirm:()->Unit){
    var ask by remember(title,question){mutableStateOf(false)}
    OutlinedButton({ask=true}){Text(title)}
    if(ask)AlertDialog(onDismissRequest={ask=false},text={Text(question)},confirmButton={
        Button({ask=false;confirm()}){Text("Confirm")}
    },dismissButton={TextButton({ask=false}){Text("Cancel")}})
}
@Composable
private fun Toggle(label:String,value:Boolean,set:(Boolean)->Unit){
    Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
        Checkbox(value,set);Text(label)
    }
}
@Composable
private fun LessonTitle(s:Lesson, status:String = s.state.orEmpty()){
    val day=s.day?.let{LocalDate.parse(it).dayOfWeek.name.take(3)+" "+it}?:week[(s.weekday?:1)-1]
    Text(s.code+"  ·  "+day,style=MaterialTheme.typography.titleMedium)
    Text(s.starts.take(5)+" – "+s.ends.take(5)+"  ·  "+s.room+"  "+status)
}
@Composable
private fun SlotEditor(id:Long,previous:Lesson?,save:Save){
    var day by remember{mutableStateOf(if(previous==null)"Mon" else "Once")}
    var date by remember{mutableStateOf(previous?.day?:LocalDate.now().toString())}
    var from by remember{mutableStateOf(previous?.starts?.take(5)?:"09:00")}
    var to by remember{mutableStateOf(previous?.ends?.take(5)?:"10:00")}
    var room by remember{mutableStateOf(previous?.room.orEmpty())}
    if(previous==null)Choices(week+"Once",day){day=it}
    if(day=="Once") Field("Class date · YYYY-MM-DD",date){date=it}
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Box(Modifier.weight(1f)){Field("From · HH:mm",from){from=it}}
        Box(Modifier.weight(1f)){Field("To · HH:mm",to){to=it}}
    }
    Field("Room",room){room=it}
    Button({
        val value=Meeting(id,week.indexOf(day)+1,date.takeIf{day=="Once"},from,to,room,previous?.id,previous?.day)
        save{service.meeting(value)}
    },enabled=room.isNotBlank()){Text(if(previous==null)"Add to timetable" else "Move this date")}
}
@Composable
private fun PlacementForm(c:AcademicCourse?,title:String,enabled:Boolean,submit:(Programme)->Unit){
    val year=LocalDate.now().year
    var academic by remember{mutableStateOf(c?.academic_year?:"$year-${year+1}")}
    var term by remember{mutableStateOf(c?.term?.toString()?:"1")}
    var batch by remember{mutableStateOf(c?.cohort.orEmpty())}
    var section by remember{mutableStateOf(c?.section.orEmpty())}
    var department by remember{mutableStateOf(c?.department.orEmpty())}
    Field("Academic year · YYYY-YYYY",academic){academic=it}
    Field("Semester · 1–16",term){term=it}
    Field("Department",department){department=it}
    Field("Batch",batch){batch=it}
    Field("Section",section){section=it}
    Button({submit(Programme(academic,term.toInt(),batch,section,department))},
        enabled=enabled && term.toIntOrNull() in 1..16 && listOf(batch,section,department).all{it.isNotBlank()}){Text(title)}
}
@Composable
private fun StudentPlacement(students:List<AcademicStudent>,save:Save){
    var ids by remember(students){mutableStateOf(setOf<Long>())}
    var query by remember{mutableStateOf("")}
    Tile{
        Field("Search student, roll or batch",query){query=it}
        val matches=students.filter{(it.name+" "+it.roll_number.orEmpty()+" "+it.cohort.orEmpty()).contains(query,true)}
        TextButton({ids=matches.take(500).map{it.id}.toSet()}){Text("Select matching (up to 500)")}
        matches.take(500).forEach{s->
            Toggle(s.name+" · "+(s.roll_number?:"#"+s.id)+" · Sem "+(s.term?:"—"),s.id in ids){
                ids=if(it)ids+s.id else ids-s.id
            }
        }
        Text("Assign a semester and group. Previous course enrollments are preserved. Reissue IDs after changing placement.")
        PlacementForm(null,"Update ${ids.size} students",ids.size in 1..500){g->
            val selection=Places(ids.toList(),g)
            save{service.place(selection)}
        }
    }
}
