package com.example.smartattendance.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.smartattendance.data.network.InsightDto
import com.example.smartattendance.ui.theme.Brand800
import com.example.smartattendance.ui.theme.Accent600

@Composable
internal fun CampusBanner(kicker:String,title:String,caption:String){
    Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Brand800,Accent600)),
        RoundedCornerShape(24.dp)).padding(22.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
        Text(kicker,style=MaterialTheme.typography.labelMedium,color=Color(0xFF95F4DB),fontWeight=FontWeight.Bold)
        Text(title,style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold,color=Color.White)
        Text(caption,style=MaterialTheme.typography.bodyMedium,color=Color(0xFFE3EDFF))
    }
}

@Composable
internal fun Distribution(rows:List<InsightDto>,period:String){
    val present=rows.sumOf{it.present}
    val late=rows.sumOf{it.late}
    val absent=rows.sumOf{it.absent}
    val total=present+late+absent
    val previous=rows.sumOf{it.previousTotal}
    val previousCount=rows.sumOf{it.previousAttended}
    if(total==0L){
        if(rows.isNotEmpty()) Text("No closed attendance records in this period.")
        return
    }
    val rate=rows.sumOf{it.credited()}*100.0/total
    val tones=listOf(Color(0xFF79E6CD),Color(0xFFFFD478),Color(0xFFFF9FA7))
    var drawn by remember(period,rows){mutableStateOf(false)}
    LaunchedEffect(period,rows){drawn=true}
    val sweep by animateFloatAsState(if(drawn)360f else 0f,tween(550),label="Attendance split")
    Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Brand800,Accent600)),
        RoundedCornerShape(24.dp)).padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Text("Last "+period+"  ·  "+total+" records",color=Color.White,style=MaterialTheme.typography.titleMedium)
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(20.dp)){
            Box(Modifier.size(106.dp),contentAlignment=Alignment.Center){
                Canvas(Modifier.fillMaxSize().padding(6.dp)){
                    var start=-90f
                    listOf(present,late,absent).forEachIndexed{i,count->
                        val angle=sweep*count.toFloat()/total.toFloat()
                        if(angle>0)drawArc(tones[i],start,angle,false,style=Stroke(10.dp.toPx()))
                        start+=angle
                    }
                }
                Text("%.1f%%".format(rate),color=Color.White,style=MaterialTheme.typography.titleMedium)
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)){
                listOf("Present" to present,"Late" to late,"Absent" to absent).forEachIndexed{i,item->
                    Text(item.first+"  "+item.second,color=tones[i],fontWeight=FontWeight.SemiBold)
                }
            }
        }
        Text(if(previous==0L)"No previous records" else "%+.1f percentage points vs previous period".format(
            rate-previousCount*100.0/previous),color=Color.White,style=MaterialTheme.typography.bodySmall)
    }
}
