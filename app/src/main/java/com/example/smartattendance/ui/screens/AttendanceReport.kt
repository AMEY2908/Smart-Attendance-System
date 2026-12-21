package com.example.smartattendance.ui.screens

import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import android.text.TextUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.smartattendance.data.network.InsightDto
import java.io.OutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.*

private class Report(val data:List<InsightDto>,val period:String,val audience:String){
    private val now=LocalDateTime.now()
    private val ink=Color.rgb(17,35,66)
    private val ocean=Color.rgb(19,80,162)
    private val quiet=Color.rgb(68,89,119)
    private val mist=Color.rgb(238,244,252)
    private val pen=TextPaint(Paint.ANTI_ALIAS_FLAG)
    private fun Canvas.block(x:Int,y:Int,w:Int,h:Int,color:Int){
        pen.color=color
        drawRect(x.toFloat(),y.toFloat(),(x+w).toFloat(),(y+h).toFloat(),pen)
    }
    private fun Canvas.label(s:String,x:Int,y:Int,size:Int=10,color:Int=ink,bold:Boolean=false,width:Int=520){
        pen.color=color
        pen.textSize=size.toFloat()
        pen.typeface=if(bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        val clean=s.replace(Regex("[\\r\\n\\t]")," ")
        drawText(TextUtils.ellipsize(clean,pen,width.toFloat(),TextUtils.TruncateAt.END).toString(),x.toFloat(),y.toFloat(),pen)
    }
    private fun rate(n:Long,t:Long)=if(t==0L)"—" else String.format(Locale.US,"%.1f%%",100.0*n/t)
    fun write(out:OutputStream){
        val total=data.sumOf{it.total()}
        val attended=data.sumOf{it.present+it.late}
        val pages=data.chunked(13)
        val document=PdfDocument()
        try{
            pages.forEachIndexed{index,rows->
                val page=document.startPage(PdfDocument.PageInfo.Builder(595,842,index+1).create())
                try {
                    with(page.canvas){
                        block(0,0,595,126,ink)
                        label("SMART ATTENDANCE    /    "+audience.uppercase(),34,35,10,Color.WHITE,true)
                        label("Attendance report",34,73,26,Color.WHITE,true)
                        label("Last "+period+"   •   Generated "+now.format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm")),34,103,11,Color.WHITE)
                        block(34,145,527,65,mist)
                        listOf("Attendance" to rate(attended,total),"Attended" to attended.toString(),
                            "Absent" to (total-attended).toString(),"Courses" to data.size.toString()).forEachIndexed{i,p->
                            label(p.first,48+i*129,165,10,quiet)
                            label(p.second,48+i*129,193,18,ocean,true)
                        }
                        val xs=listOf(36,265,330,380,438,503)
                        listOf("Course","Present","Late","Absent","Rate","Previous").forEachIndexed{i,h->
                            label(h,xs[i],239,10,quiet,true)
                        }
                        rows.forEachIndexed{i,r->
                            val y=250+i*37
                            if(i%2==0)block(34,y,527,37,mist)
                            label(r.code,36,y+14,10,ink,true,219)
                            label(r.name,36,y+28,9,quiet,false,219)
                            listOf(r.present,r.late,r.absent).forEachIndexed{k,count->
                                label(count.toString(),xs[k+1],y+22,10,ink,false,47)
                            }
                            label(rate(r.present+r.late,r.total()),438,y+22,10,ocean,true,60)
                            label(rate(r.previousAttended,r.previousTotal),503,y+22,10,quiet,false,57)
                        }
                        label("Rate includes present and late records. Previous covers the preceding "+period+".",35,758,10,quiet)
                        label("Open lectures are excluded. A dash means no recorded attendance.",35,774,10,quiet)
                        block(35,791,525,1,mist)
                        label("Smart Attendance   /   Course summary",35,813,10,ocean,true)
                        label("Page "+(index+1)+" of "+pages.size,477,813,10,quiet,false,83)
                    }
                }finally{document.finishPage(page)}
            }
            document.writeTo(out)
        }finally{document.close()}
    }
}

@Composable
internal fun ReportButton(rows:List<InsightDto>,period:String,audience:String){
    val resolver=LocalContext.current.contentResolver
    val scope=rememberCoroutineScope()
    var pending by remember {mutableStateOf<Report?>(null)}
    var status by remember {mutableStateOf("")}
    val save=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")){uri->
        val report=pending
        if(uri==null || report==null){
            pending=null
            status=if(uri==null)"" else "Please export again."
        }else scope.launch{
            try{
                withContext(Dispatchers.IO){
                    val stream=resolver.openOutputStream(uri,"wt") ?: error("Missing output stream")
                    stream.use{report.write(it)}
                }
                status="PDF saved"
            }catch(e:CancellationException){throw e}
            catch(_:Exception){status="Could not save. Choose another folder."}
            finally{pending=null}
        }
    }
    Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
        FilledTonalButton(enabled=rows.isNotEmpty() && pending==null,onClick={
            pending=Report(rows.toList(),period,audience)
            status=""
            try{save.launch("Attendance-"+java.time.LocalDate.now()+"-"+period.substringBefore(" ")+"d.pdf")}
            catch(_:android.content.ActivityNotFoundException){pending=null;status="No file picker available"}
        }) { Text("Export PDF") }
        Text(status,Modifier.padding(start=10.dp),style=MaterialTheme.typography.labelMedium)
    }
}
