package com.example.smartattendance.ui.screens

import android.app.Activity
import android.app.KeyguardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.smartattendance.OfflineStore
import com.example.smartattendance.data.network.DayDto
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
@Suppress("DEPRECATION")
private fun LockedAction(label:String,enabled:Boolean=true,action:suspend ()->String) {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    var message by remember { mutableStateOf("") }
    val latest by rememberUpdatedState(action)
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if(result.resultCode==Activity.RESULT_OK) scope.launch {
            message=try { latest() } catch(e:Exception) {
                if(e is kotlinx.coroutines.CancellationException) throw e
                "Offline copy unavailable or expired. Sign in and save again."
            }
        }
    }
    TextButton(enabled=enabled,onClick={
        val intent=context.getSystemService(KeyguardManager::class.java)?.createConfirmDeviceCredentialIntent(
            "Offline attendance","Anyone who can unlock this phone can view the copy for 24 hours.")
        if(intent==null) message="Set up a secure screen lock first." else launcher.launch(intent)
    }) { Text(label) }
    if(message.isNotEmpty()) Text(message,style=MaterialTheme.typography.bodySmall)
}

@Composable
fun SnapshotSave(days:List<DayDto>,enabled:Boolean,loadedAt:Long) {
    val version=remember { OfflineStore.version() }
    LockedAction("Save offline · 24 hours",enabled && days.isNotEmpty()) {
        withContext(Dispatchers.IO) { OfflineStore.save(days,loadedAt,version) }
        "Saved. Open from the sign-in screen. Signing out deletes this copy."
    }
}

@Composable
fun OfflineAccess() {
    var available by remember { mutableStateOf(OfflineStore.exists()) }
    var snapshot by remember { mutableStateOf<Pair<Long,List<DayDto>>?>(null) }
    if(!available) return
    LockedAction("Open offline attendance") {
        snapshot=withContext(Dispatchers.IO) { OfflineStore.read() }
        ""
    }
    snapshot?.let { (stampValue,rows) ->
        LaunchedEffect(stampValue) {
            kotlinx.coroutines.delay((stampValue+86400000L-System.currentTimeMillis()).coerceAtLeast(0L))
            snapshot=null
            OfflineStore.clear()
            available=false
        }
        DeskWindow("Offline dashboard",{snapshot=null}) {
            var date by remember { mutableStateOf(LocalDate.now()) }
            val byDay=remember(rows) { rows.groupBy { it.day } }
            LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                item {
                    Text("Read only • Updated "+stamp(stampValue))
                    Text("Present "+rows.count{it.status=="PRESENT"}+"   Late "+rows.count{it.status=="LATE"}+"   Absent "+rows.count{it.status=="ABSENT"})
                    MonthGrid(date,byDay) {date=it}
                    Text(date.toString(),style=MaterialTheme.typography.titleMedium)
                }
                val selected=byDay[date.toString()].orEmpty()
                if(selected.isEmpty()) item { Text("No saved lectures for this date") }
                items(selected) { Text(it.time+" · "+it.course+" · "+it.status) }
                item {
                    Text("By course",style=MaterialTheme.typography.titleMedium)
                    rows.groupBy { it.course }.forEach { (course,entries) ->
                        Text(course+" · "+entries.count { it.status=="PRESENT" }+" present / "+entries.size)
                    }
                    TextButton(onClick={OfflineStore.clear();snapshot=null;available=false}) { Text("Delete offline copy") }
                }
            }
        }
    }
}
