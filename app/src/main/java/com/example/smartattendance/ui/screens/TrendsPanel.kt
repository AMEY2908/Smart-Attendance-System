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

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.*
import androidx.compose.ui.Alignment
import androidx.compose.animation.core.*
import java.time.YearMonth
private val service get()=RetrofitClient.apiService

@Composable
internal fun LoadingTiles(){
    val transition=rememberInfiniteTransition(label="Loading")
    val alpha by transition.animateFloat(0.35f,0.8f,infiniteRepeatable(tween(860),RepeatMode.Reverse),label="Pulse")
    Column(Modifier.fillMaxWidth().semantics{contentDescription="Loading campus data"},verticalArrangement=Arrangement.spacedBy(10.dp)){
        repeat(3){
            Box(Modifier.fillMaxWidth().height(78.dp).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha=alpha),RoundedCornerShape(18.dp)))
        }
    }
}

@Composable
internal fun QuickTools(teacher:Boolean){
    var active by remember{mutableStateOf("")}
    val card=if(teacher)"Verify ID" else "My ID"
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        listOf("Agenda",card,"Trends").forEach{label->FilledTonalButton({active=label}){Text(label)}}
    }
    if(active.isNotEmpty())DeskWindow(active,{active=""}){
        when(active){
            "Agenda"->AcademicPanel(false)
            "Trends"->TrendsPanel()
            else->if(teacher)CheckCard() else MyCard()
        }
    }
}
@Composable
internal fun AdminTools(){
    var active by remember{mutableStateOf("")}
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        listOf("Academic year","Issue IDs","Audit","Trends","Verify ID").forEach{label->
            FilledTonalButton({active=label}){Text(label)}
        }
    }
    if(active.isNotEmpty())DeskWindow(active,{active=""}){
        when(active){
            "Trends"->TrendsPanel()
            "Audit"->AuditPanel()
            "Issue IDs"->IssuePanel()
            "Verify ID"->CheckCard()
            else->AcademicPanel(true)
        }
    }
}
@Composable
internal fun AuditPanel(){
    var query by remember{mutableStateOf("")}
    var rows by remember{mutableStateOf(listOf<AuditEntry>())}
    var filter by remember{mutableStateOf("")}
    var revision by remember{mutableIntStateOf(0)}
    var before by remember{mutableLongStateOf(0L)}
    var status by remember{mutableStateOf("")}
    LaunchedEffect(revision){
        status="Loading…"
        try{
            rows=service.audit(filter,before)
            status=if(rows.isEmpty())"No matching entries." else "Most recent first"
        }catch(e:Exception){status=deskError(e)}
    }
    Field("Actor, event, record or date",query){query=it}
    Row{
        Button({filter=query;before=0L;revision++}){Text("Search")}
        if(rows.size==50)TextButton({before=rows.last().id;revision++}){Text("Older entries")}
    }
    Text(status)
    key(revision){
        LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)){
            items(rows){r->Tile{
                Text(r.event,style=MaterialTheme.typography.titleMedium)
                Text(r.detail)
                Text(r.name+" #"+r.actor+" · "+r.stamp.take(19),style=MaterialTheme.typography.bodySmall)
            }}
        }
    }
}

private fun List<DaySummary>.rate():Double?{
    val n=sumOf{it.total}
    return if(n==0L)null else sumOf{it.attended}*100.0/n
}
private fun Double?.percent()=this?.let{"%.1f%%".format(it)}?:"No data"

@Composable
internal fun TrendsPanel(){
    var month by remember{mutableStateOf(YearMonth.now())}
    var data by remember(month){mutableStateOf<Trends?>(null)}
    var error by remember{mutableStateOf("")}
    var code by remember{mutableStateOf("All")}
    var reload by remember{mutableIntStateOf(0)}
    LaunchedEffect(month,reload){
        error="";code="All"
        try{data=service.trends(month.toString())}catch(e:Exception){error=deskError(e)}
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
        TextButton({month=month.minusMonths(1)},enabled=month.year>2000){Text("Earlier")}
        Text(month.toString(),style=MaterialTheme.typography.titleMedium)
        TextButton({month=month.plusMonths(1)},enabled=month<YearMonth.now()){Text("Later")}
    }
    if(error.isNotEmpty()){Text(error);Button({reload++}){Text("Retry")};return}
    val result=data?:run{LoadingTiles();return}
    val codes=(result.daily.map{it.code}+result.streaks.map{it.code}).distinct().sorted()
    Choices(listOf("All")+codes,code){code=it}
    val filtered=result.daily.filter{code=="All" || code==it.code}
    val daily=filtered.filter{it.day.startsWith(month.toString())}
    val current=daily.rate()
    val previous=filtered.filter{it.day.startsWith(month.minusMonths(1).toString())}.rate()
    val movement=if(current!=null && previous!=null)"%+.1f percentage points vs prior month".format(current-previous) else "No comparison available"
    val streaks=result.streaks.filter{code=="All" || code==it.code}
    key(month,code){
        LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(bottom=36.dp)){
            item{CampusBanner("MONTHLY CREDIT  /  "+code,current.percent(),movement)}
            item{Tile{
                Text("Daily attendance",style=MaterialTheme.typography.titleMedium)
                Text("Teal ≥ 90% · Blue 75–89% · Amber < 75% · Grey no data",style=MaterialTheme.typography.bodySmall)
                var selected by remember{mutableIntStateOf(0)}
                Row{listOf("M","T","W","T","F","S","S").forEach{Box(Modifier.weight(1f),contentAlignment=Alignment.Center){Text(it)}}}
                val offset=month.atDay(1).dayOfWeek.value-1
                val grid=daily.groupBy{it.day}
                repeat((month.lengthOfMonth()+offset+6)/7){week->
                    Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                        repeat(7){column->
                            val day=week*7+column-offset+1
                            if(day !in 1..month.lengthOfMonth())Spacer(Modifier.weight(1f))
                            else{
                                val rate=grid[month.atDay(day).toString()]?.rate()
                                val tone=when{rate==null->MaterialTheme.colorScheme.surfaceVariant
                                    rate>=90->Color(0xFF006A5D)
                                    rate>=75->Color(0xFF2255A2)
                                    else->Color(0xFF904200)}
                                Box(Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(8.dp)).background(tone)
                                    .clickable{selected=day}.semantics{contentDescription="Day $day, "+rate.percent()},
                                    contentAlignment=Alignment.Center){
                                    Text(day.toString(),color=if(rate==null)MaterialTheme.colorScheme.onSurfaceVariant else Color.White)
                                }
                            }
                        }
                    }
                }
                if(selected>0){
                    val day=month.atDay(selected).toString()
                    val rows=grid[day].orEmpty()
                    Text(day+" · "+rows.rate().percent()+" · "+rows.sumOf{it.attended}+"/"+rows.sumOf{it.total})
                }
            }}
            item{Text("Course trends · last three months",style=MaterialTheme.typography.titleMedium)}
            items(filtered.map{it.code}.distinct()){subject->Tile{
                Text(subject)
                for(i in 2 downTo 0){
                    val label=month.minusMonths(i.toLong()).toString()
                    val value=filtered.filter{it.code==subject && it.day.startsWith(label)}.rate()
                    Text(label+" · "+value.percent())
                    LinearProgressIndicator(progress={((value?:0.0)/100).toFloat()},modifier=Modifier.fillMaxWidth())
                }
            }}
            item{Text("Consecutive absences through selected month",style=MaterialTheme.typography.titleMedium)}
            if(streaks.isEmpty())item{Text("No streaks of two or more absences.")}
            items(streaks){s->Tile{Text(s.code+" · "+s.name+" "+s.roll_number.orEmpty()+" · "+s.streak+" missed")}}
        }
    }
}
