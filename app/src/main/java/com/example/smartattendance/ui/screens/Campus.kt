package com.example.smartattendance.ui.screens

import androidx.compose.material.icons.filled.DateRange
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.smartattendance.data.network.*
import java.time.LocalDate
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException

private val api get()=RetrofitClient.apiService
private val weekdays=listOf("Monday","Tuesday","Wednesday","Thursday","Friday","Saturday","Sunday")
private fun message(e:Exception):String {
    if(e is CancellationException) throw e
    return when((e as? HttpException)?.code()) {
        400->"Check your entries and time range."
        403->"Access denied."
        409->"Check for a duplicate, a schedule conflict or an open attendance session."
        429->"Too many changes. Try again in a minute."
        else->"Could not confirm. Refresh before retrying."
    }
}

@Composable
fun CampusMenu(teacher:Boolean) {
    var show by remember { mutableStateOf(false) }
    DeskButton(teacher)
    IconButton(onClick={show=true}) {
        Icon(androidx.compose.material.icons.Icons.Default.DateRange,contentDescription="Plan and reports")
    }
    if(show) DeskWindow("My courses",{show=false}) { Insights(false,if(teacher) "Teacher" else "Student") }
}

@Composable
fun AdminLinks(refresh:()->Unit) {
    var panel by remember { mutableStateOf("") }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        Button(onClick={panel="Directory"},Modifier.weight(1f)) { Text("Manage") }
        OutlinedButton(onClick={panel="Campus insights"},Modifier.weight(1f)) { Text("Insights") }
    }
    if(panel.isNotEmpty()) DeskWindow(panel,{panel="";refresh()}) {
        if(panel=="Directory") Directory() else Insights(true)
    }
}

@Composable
private fun Choices(options:List<String>,selected:String,select:(String)->Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        options.forEach { value-> FilterChip(selected==value,{select(value)},{Text(value)}) }
    }
}

@Composable
private fun Field(title:String,value:String,set:(String)->Unit) {
    OutlinedTextField(value,set,Modifier.fillMaxWidth(),label={Text(title)},singleLine=true)
}

@Composable
private fun Directory(){
    var data by remember { mutableStateOf(DirectoryDto(emptyList(),emptyList(),emptyList())) }
    var tab by remember { mutableStateOf("People") }
    var query by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var course by remember { mutableStateOf<Long?>(null) }
    var confirm by remember { mutableStateOf<Pair<String,suspend ()->Unit>?>(null) }
    val scope=rememberCoroutineScope()
    fun sync(action:(suspend ()->Unit)?=null) {
        if(busy) return
        busy=true
        status=""
        scope.launch {
            try {
                action?.invoke()
                data=api.directory()
                if(action!=null) status="Saved"
            } catch(e:Exception){status=message(e)}
            finally {busy=false}
        }
    }
    LaunchedEffect(Unit){sync()}
    Choices(listOf("People","Courses","Roster"),tab){tab=it; query=""}
    Row {
        TextButton(onClick={sync()},enabled=!busy){Text("Refresh")}
        if(busy) CircularProgressIndicator(Modifier.size(22.dp))
        Text(status,Modifier.padding(8.dp),color=MaterialTheme.colorScheme.primary)
    }
    val teachers=data.people.filter { it.role=="TEACHER" }
    val filtered=data.people.filter { (it.name+" "+it.email+" "+it.role).contains(query,true) }
    val members=data.roster.filter { it.courseId==course }.map { it.studentId }.toSet()
    LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(bottom=32.dp)){
        when(tab){
            "People"->{
                item("create-person"){ PersonForm(!busy) { body -> sync {api.addPerson(body)} } }
                item { Field("Search people or roles",query){query=it} }
                items(filtered,key={it.id}) { person ->
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)){
                            var editing by remember { mutableStateOf(false) }
                            var name by remember(person.name){mutableStateOf(person.name)}
                            Text(person.name,style=MaterialTheme.typography.titleMedium)
                            Text(person.role+" · "+person.email)
                            if(editing) Field("Name",name){name=it.take(80)}
                            Row {
                                TextButton(enabled=!busy && (!editing || name.isNotBlank()),onClick={
                                    if(editing) { val body=NameRequest(name.trim()); sync { api.rename(person.id,body) } }
                                    editing=!editing
                                }){Text(if(editing)"Save" else "Rename")}
                                TextButton(enabled=!busy,onClick={
                                    confirm=Pair("Sign "+person.email+" out of all sessions?",suspend {api.signOutPerson(person.id)})
                                }){Text("Sign out devices")}
                            }
                        }
                    }
                }
            }
            "Courses"->{
                item("new-course"){CourseForm(teachers,!busy){body->sync {api.createCourse(body)}}}
                items(data.courses,key={it.id}) { c ->
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(c.code+" · "+c.name,style=MaterialTheme.typography.titleMedium)
                            Text((teachers.find { it.id==c.teacherId }?.name?:"Unassigned")+" · "+data.roster.count{it.courseId==c.id}+" enrolled")
                            TextButton(onClick={course=c.id;tab="Roster";query=""}){Text("Manage enrollment")}
                        }
                    }
                }
            }
            else->{
                item {
                    Text("Choose a course")
                    Choices(data.courses.map{it.code},data.courses.find{it.id==course}?.code.orEmpty()){
                        chosen->course=data.courses.first{it.code==chosen}.id
                    }
                    Field("Search students",query){query=it}
                }
                val selected=data.courses.find{it.id==course}
                if(selected!=null) {
                    item { Text(selected.name+" · "+members.size+" enrolled") }
                    items(filtered.filter{it.role=="STUDENT"},key={it.id}){p->
                        val enrolled=p.id in members
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)){
                                Text(p.name+" · "+p.email)
                                TextButton(enabled=!busy,onClick={
                                    if(enrolled) confirm=Pair("Remove "+p.email+" from "+selected.code+"? Attendance history will be kept.",
                                        suspend {api.unenroll(selected.id,p.id)})
                                    else sync {api.enroll(selected.id,p.id)}
                                }){Text(if(enrolled)"Enrolled · Remove" else "Enroll")}
                            }
                        }
                    }
                }
            }
        }
    }
    confirm?.let { pair ->
        AlertDialog(onDismissRequest={confirm=null},title={Text(pair.first)},
            confirmButton={TextButton(onClick={confirm=null; sync(pair.second)}){Text("Confirm")}},
            dismissButton={TextButton(onClick={confirm=null}){Text("Cancel")}})
    }
}

@Composable
private fun PersonForm(enabled:Boolean,submit:(AccountRequest)->Unit) {
    var open by remember { mutableStateOf(false) }
    Button(onClick={open=!open}) { Text(if(open)"Cancel" else "New account") }
    if(!open) return
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("Student") }
    Choices(listOf("Student","Teacher"),role){role=it}
    Field("Full name",name){name=it.take(80)}
    Field("Email",email){email=it.trim().lowercase()}
    OutlinedTextField(password,{password=it},Modifier.fillMaxWidth(),label={Text("Password · 12+ characters")},
        singleLine=true,visualTransformation=PasswordVisualTransformation())
    Button(enabled=enabled && name.isNotBlank() && '@' in email && password.isNotBlank() &&
        password.length>=12 && password.toByteArray().size<=72,onClick={
        submit(AccountRequest(name.trim(),email,role.uppercase(),password))
        password=""
        open=false
    }){Text("Create account")}
}

@Composable
private fun CourseForm(teachers:List<PersonDto>,enabled:Boolean,submit:(CourseInputRequest)->Unit){
    var name by remember {mutableStateOf("")}
    var code by remember {mutableStateOf("")}
    var teacher by remember {mutableStateOf("")}
    Field("Course name",name){name=it.take(100)}
    Field("Course code",code){code=it.trim().uppercase().take(24)}
    Text(if(teachers.isEmpty())"Create a teacher account first" else "Assign a teacher")
    Choices(teachers.map{it.email},teacher){teacher=it}
    val selected=teachers.find{it.email==teacher}
    Button(enabled=enabled && selected!=null && name.isNotBlank() && code.matches(Regex("[A-Z0-9_-]{2,24}")),
        onClick={selected?.let{submit(CourseInputRequest(name.trim(),code,it.id))}}){Text("Create course")}
    Text("Set meeting times in Insights → Timetable.")
}

@Composable
private fun Insights(admin:Boolean, audience:String="Admin"){
    var mode by remember {mutableStateOf("Timetable")}
    var period by remember {mutableStateOf("30 days")}
    var day by remember {mutableStateOf(weekdays[LocalDate.now().dayOfWeek.value-1])}
    var rows by remember {mutableStateOf(emptyList<InsightDto>())}
    var refresh by remember {mutableIntStateOf(0)}
    var status by remember {mutableStateOf("")}
    var busy by remember {mutableStateOf(false)}
    val scope=rememberCoroutineScope()
    LaunchedEffect(refresh,period){
        busy=true
        rows=emptyList()
        status=""
        try {rows=api.insights(period.substringBefore(" ").toInt())}
        catch(e:Exception){status=message(e)}
        finally {busy=false}
    }
    Choices(listOf("Timetable","Analytics"),mode){mode=it}
    if(mode=="Timetable") Choices(listOf("All")+weekdays+"Unscheduled",day){day=it}
    else Choices(listOf("7 days","30 days","90 days"),period){if(!busy && period!=it){rows=emptyList();period=it}}
    TextButton(onClick={refresh++},enabled=!busy){Text("Refresh")}
    if(mode=="Analytics" && !busy && status.isEmpty())ReportButton(rows,period,audience)
    if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    if(status.isNotEmpty()) Text(status,color=MaterialTheme.colorScheme.error)
    LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(bottom=24.dp)){
        if(mode=="Timetable"){
            val slots=rows.filter {day=="All" || day.equals(it.day,true) || (day=="Unscheduled" && it.day.isBlank())}
                .sortedWith(compareBy({weekdays.indexOf(it.day)},{it.start}))
            if(slots.isEmpty() && !busy) item {Text("No classes here. Choose All to see every course.")}
            items(slots,key={it.id}){r->
                ElevatedCard(Modifier.fillMaxWidth()){
                    Column(Modifier.padding(16.dp)){
                        Text(r.code+" · "+r.name,style=MaterialTheme.typography.titleMedium)
                        Text(if(r.day.isBlank())"Unscheduled" else r.day+"   "+r.start+" – "+r.end+"   "+r.room)
                        if(admin) SlotForm(r,!busy){body->
                            busy=true
                            scope.launch {
                                try {api.schedule(r.id,body);day=body.day;refresh++}
                                catch(e:Exception){status=message(e)}
                                finally{busy=false}
                            }
                        }
                    }
                }
            }
        }else{
            item {
                Distribution(rows,period)
                Text("Rate includes late arrivals. Open lectures are excluded.",
                    Modifier.padding(vertical=8.dp),style=MaterialTheme.typography.bodySmall)
            }
            items(rows.sortedBy {if(it.total()==0L)2.0 else (it.present+it.late).toDouble()/it.total()},key={it.id}){r->
                ElevatedCard(Modifier.fillMaxWidth()){
                    Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                        Text(r.code+" · "+r.name,style=MaterialTheme.typography.titleMedium)
                        val count=r.present+r.late
                        Text(percent(count,r.total())+"   ·   Previous "+percent(r.previousAttended,r.previousTotal))
                        if(r.total()>0){
                            val rate=count.toFloat()/r.total()
                            LinearProgressIndicator(progress={rate},modifier=Modifier.fillMaxWidth())
                            Text("Present "+r.present+"   Late "+r.late+"   Absent "+r.absent)
                            if(rate<0.75f) Text("Below 75% this period",color=MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}
private fun percent(a:Long,b:Long)=if(b==0L)"No data" else "%.1f%%".format(100.0*a/b)

@Composable
private fun SlotForm(r:InsightDto,enabled:Boolean,save:(SlotRequest)->Unit){
    var open by remember {mutableStateOf(false)}
    TextButton(onClick={open=!open}){Text(if(open)"Cancel" else "Edit weekly slot")}
    if(!open)return
    var day by remember {mutableStateOf(r.day.ifBlank{"Monday"})}
    var start by remember {mutableStateOf(r.start)}
    var end by remember {mutableStateOf(r.end)}
    var room by remember {mutableStateOf(r.room)}
    Choices(weekdays,day){day=it}
    Field("Start • HH:mm",start){start=it.take(5)}
    Field("End • HH:mm",end){end=it.take(5)}
    Field("Room or building + room",room){room=it.take(40)}
    val time=Regex("([01][0-9]|2[0-3]):[0-5][0-9]")
    Button(enabled=enabled && start.matches(time) && end.matches(time) && start<end && room.isNotBlank(),
        onClick={save(SlotRequest(day,start,end,room.trim()))}){Text("Save schedule")}
}
