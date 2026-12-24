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

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.smartattendance.utils.QRGenerator

private val service get()=RetrofitClient.apiService

@Composable
private fun PortraitView(photo:String?){
    if(photo.isNullOrBlank())return
    val image=remember(photo){
        val bytes=Base64.decode(photo,Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes,0,bytes.size)
    }
    if(image!=null)Image(image.asImageBitmap(),"Profile photograph",Modifier.size(100.dp).clip(RoundedCornerShape(18.dp)),
        contentScale=androidx.compose.ui.layout.ContentScale.Crop)
}

@Composable
internal fun PhotoPanel(student:Boolean){
    var row by remember{mutableStateOf<Portrait?>(null)}
    var status by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    val scope=rememberCoroutineScope()
    val resolver=LocalContext.current.contentResolver
    fun update(block:suspend ()->Unit){
        if(busy)return
        busy=true
        scope.launch{
            try{block();row=service.profilePhoto();status=""}
            catch(e:Exception){status=deskError(e)}
            finally{busy=false}
        }
    }
    LaunchedEffect(Unit){update{}}
    val chooser=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->
        if(uri!=null)update{
            val jpeg=withContext(Dispatchers.IO){
                val options=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                resolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,options)}
                require(options.outWidth in 1..16000 && options.outHeight in 1..16000)
                options.inJustDecodeBounds=false
                while(maxOf(options.outWidth,options.outHeight)/options.inSampleSize.coerceAtLeast(1)>768)
                    options.inSampleSize=options.inSampleSize.coerceAtLeast(1)*2
                val bmp=requireNotNull(resolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,options)})
                val side=minOf(bmp.width,bmp.height)
                val crop=Bitmap.createBitmap(bmp,(bmp.width-side)/2,(bmp.height-side)/2,side,side)
                val output=java.io.ByteArrayOutputStream()
                Bitmap.createScaledBitmap(crop,320,320,true).compress(Bitmap.CompressFormat.JPEG,84,output)
                Base64.encodeToString(output.toByteArray(),Base64.NO_WRAP)
            }
            service.uploadPhoto(mapOf("jpeg" to jpeg))
        }
    }
    Tile{
        PortraitView(row?.portrait)
        Text("Profile photo",style=MaterialTheme.typography.titleMedium)
        if(student)Text("An administrator reviews your photo before issuing an ID. Changing this photo leaves the issued card unchanged.")
        Row(Modifier.horizontalScroll(rememberScrollState())){
            OutlinedButton({chooser.launch("image/*")},enabled=!busy){Text("Upload photo")}
            if(row?.portrait!=null)TextButton({update{service.uploadPhoto(mapOf("jpeg" to ""))}},enabled=!busy){Text("Remove")}
        }
        if(student && row!=null){
            Row(verticalAlignment=Alignment.CenterVertically){
                Switch(row!!.weekly_digest,{update{service.digest(it)}},enabled=!busy)
                Text("  Weekly inbox and email summary")
            }
        }
        if(status.isNotEmpty())Text(status)
    }
}
@Composable
private fun IdentityFace(card:StudentCard,heading:String){
    Tile{
        CampusBanner(heading,card.name?:"Student",card.roll_number?:"Student #"+card.id)
        Row(horizontalArrangement=Arrangement.spacedBy(14.dp),verticalAlignment=Alignment.CenterVertically){
            PortraitView(card.photo)
            Column{
                Text(card.department?:"Department required")
                Text("Semester "+(card.semester?:"—")+" · "+card.section.orEmpty())
                Text(card.academic_year?:"Assign academic year")
                Text(if(card.active)"Valid through "+card.expiry else "Inactive or expired")
            }
        }
    }
}

@Composable
internal fun MyCard(){
    var card by remember{mutableStateOf<StudentCard?>(null)}
    var refresh by remember{mutableIntStateOf(0)}
    var seconds by remember{mutableIntStateOf(0)}
    var status by remember{mutableStateOf("")}
    LaunchedEffect(refresh){
        status="";card=null;seconds=0
        try{
            val until=android.os.SystemClock.elapsedRealtime()+59000
            card=service.idCard()
            if(card?.active==true)while(true){
                seconds=((until-android.os.SystemClock.elapsedRealtime())/1000).toInt().coerceAtLeast(0)
                if(seconds==0)break
                delay(500)
            }
        }catch(e:Exception){status=deskError(e)}
    }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp),
        horizontalAlignment=Alignment.CenterHorizontally){
        if(card==null && status.isEmpty())LoadingTiles()
        card?.let{c->
            IdentityFace(c,"STUDENT   /   DIGITAL ID")
            if(c.token!=null && seconds>0){
                val qr=remember(c.token){QRGenerator.generateQRCode(c.token,420,420)}
                Image(qr.asImageBitmap(),"One-time verification code",Modifier.size(206.dp).background(Color.White).padding(8.dp))
                Text("Single use · ${seconds}s remaining")
            }else Text(if(c.active)"Code expired" else "Ask an administrator to issue or renew your card.")
        }
        if(status.isNotEmpty())Text(status)
        OutlinedButton({refresh++}){Text("Refresh card")}
    }
}
@Composable
internal fun CheckCard(){
    var result by remember{mutableStateOf<StudentCard?>(null)}
    var status by remember{mutableStateOf("")}
    var scanning by remember{mutableStateOf(false)}
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    val camera=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){
        scanning=it
        if(!it)status="Camera permission is required to verify a card."
    }
    Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Text("Scan a student's live ID. Compare the returned portrait with the person. This does not mark attendance.")
        result?.let{IdentityFace(it,"VERIFIED   /   ONE USE")}
        if(scanning){
            Box(Modifier.height(300.dp).fillMaxWidth()){
                CameraPreview{code->
                    if(scanning && code.startsWith("SAID-")){
                        scanning=false;status="Checking card…"
                        scope.launch{
                            try{result=service.verifyCard(mapOf("token" to code));status="Verified by the server"}
                            catch(e:Exception){status=if((e as? retrofit2.HttpException)?.code()==400)"Invalid, expired or already used. Refresh the ID." else deskError(e)}
                        }
                    }
                }
            }
        }
        Text(status)
        Button({
            result=null;status=""
            if(scanning)scanning=false
            else if(context.checkSelfPermission(android.Manifest.permission.CAMERA)==android.content.pm.PackageManager.PERMISSION_GRANTED)scanning=true
            else camera.launch(android.Manifest.permission.CAMERA)
        },enabled=status!="Checking card…"){Text(if(scanning)"Stop scanner" else "Scan ID")}
    }
}
@Composable
internal fun IssuePanel(){
    var students by remember{mutableStateOf(emptyList<AcademicStudent>())}
    var selected by remember{mutableStateOf<AcademicStudent?>(null)}
    var query by remember{mutableStateOf("")}
    var status by remember{mutableStateOf("")}
    var until by remember{mutableStateOf(LocalDate.now().plusMonths(6).toString())}
    var review by remember{mutableStateOf<StudentCard?>(null)}
    var busy by remember{mutableStateOf(false)}
    val scope=rememberCoroutineScope()
    LaunchedEffect(Unit){
        try{students=service.academics().students.orEmpty()}catch(e:Exception){status=deskError(e)}
    }
    LaunchedEffect(selected){
        review=null
        selected?.let{student->try{review=service.review(student.id)}catch(e:Exception){status=deskError(e)}}
    }
    fun issue(card:StudentCard,date:String?){
        busy=true
        val hash=card.photo?.let{java.security.MessageDigest.getInstance("SHA-256").digest(it.toByteArray()).joinToString(""){b->"%02x".format(b)}}
        scope.launch{
            try{service.issue(card.id,Approval(date,card.name,hash));selected=null;status=if(date==null)"Card disabled" else "Card issued"}
            catch(e:Exception){status=deskError(e)}
            finally{busy=false}
        }
    }
    Text(status)
    if(selected==null){
        Field("Search name or roll",query){query=it}
        LazyColumn{
            items(students.filter{(it.name+" "+it.roll_number.orEmpty()).contains(query,true)}){s->
                TextButton({selected=s;status=""}){Text(s.name+" · "+(s.roll_number?:"#"+s.id))}
            }
        }
    }else Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
        TextButton({selected=null},enabled=!busy){Text("All students")}
        review?.let{r->
            IdentityFace(r,"REVIEW   /   CURRENT PROFILE")
            Text("Verify the student's name and photograph against official records. Assign a year and semester in Students before issuing.")
            Field("Valid through · YYYY-MM-DD",until){until=it}
            if(!busy){
                if(r.photo!=null && r.academic_year!=null && r.semester!=null && until.isNotBlank())
                    ConfirmAction("Issue ID","Approve this name and photo through $until?"){issue(r,until)}
                if(r.active)ConfirmAction("Disable ID","Revoke this student's ID?"){issue(r,null)}
            }
        }
    }
}
