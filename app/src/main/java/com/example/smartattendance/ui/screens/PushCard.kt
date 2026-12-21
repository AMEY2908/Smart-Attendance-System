package com.example.smartattendance.ui.screens

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.smartattendance.PushState
import com.example.smartattendance.data.network.RetrofitClient
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.*
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Composable
fun PushCard(){
    val context=LocalContext.current
    val configured=remember {FirebaseApp.getApps(context).any { it.name==FirebaseApp.DEFAULT_APP_NAME }}
    val scope=rememberCoroutineScope()
    var busy by remember {mutableStateOf(false)}
    var status by remember {mutableStateOf("")}
    val on by PushState.enabled.collectAsState()
    fun applySetting(enable:Boolean) {
        busy=true
        status=""
        scope.launch {
            try {
                if(enable){
                    val manager=context.getSystemService(NotificationManager::class.java)
                    if(!manager.areNotificationsEnabled() || manager.getNotificationChannel(PushState.channel)?.importance==NotificationManager.IMPORTANCE_NONE){
                        status="Allow alerts in Android settings first."
                        return@launch
                    }
                    val token=suspendCancellableCoroutine<String>{continuation->
                        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                            if(continuation.isActive){
                                if(task.isSuccessful) continuation.resume(task.result)
                                else continuation.resumeWithException(IllegalStateException("Token unavailable"))
                            }
                        }
                    }
                    PushState.subscribe(token)
                }else{
                    PushState.reset()
                    RetrofitClient.apiService.disablePush()
                }
            }catch(e:CancellationException){throw e}
            catch(_:Exception){
                status=if(enable)"Could not enable alerts. Check Firebase and the server." else "Disabled locally. Server confirmation unavailable."
            }finally{busy=false}
        }
    }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){
        if(it)applySetting(true) else status="You can allow alerts in Android settings."
    }
    Card(Modifier.fillMaxWidth()){
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text("Push notifications",style=MaterialTheme.typography.titleMedium)
            Text(when {
                !configured -> "Firebase is not configured. In-app notifications still work."
                on -> "Enabled for this sign-in. Open the app to read details."
                else -> "Get private alerts for attendance and requests on this device."
            })
            if(configured) Row {
                TextButton(enabled=!busy,onClick={
                    if(on)applySetting(false)
                    else if(Build.VERSION.SDK_INT>=33)permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else applySetting(true)
                }){Text(if(on)"Turn off" else "Enable alerts")}
                TextButton(onClick={context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE,context.packageName))}){Text("Settings")}
            }
            if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if(status.isNotEmpty())Text(status)
        }
    }
}
