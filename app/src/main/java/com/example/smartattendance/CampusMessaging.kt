package com.example.smartattendance

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import com.example.smartattendance.data.network.PushRequest
import com.example.smartattendance.data.network.RetrofitClient
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.UUID

object PushState {
    const val channel="attendance_updates"
    private const val noticeId=615
    private lateinit var app:Application
    private val prefs get()=app.getSharedPreferences("notification_settings",0)
    private val manager get()=app.getSystemService(NotificationManager::class.java)
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
    val enabled=MutableStateFlow(false)
    private var generation=0L

    fun initialize(application:Application){
        app=application
        enabled.value=prefs.contains("registration")
        manager.createNotificationChannel(NotificationChannel(channel,"Attendance updates",NotificationManager.IMPORTANCE_DEFAULT))
    }

    @Synchronized fun reset(){
        if(!::app.isInitialized) return
        generation++
        prefs.edit().clear().apply()
        enabled.value=false
        manager.cancel(noticeId)
    }

    suspend fun subscribe(token:String){
        val id=UUID.randomUUID().toString()
        val epoch=synchronized(this){generation}
        RetrofitClient.apiService.enablePush(PushRequest(token,id))
        synchronized(this){
            if(epoch==generation && RetrofitClient.authenticated.value){
                prefs.edit().putString("registration",id).apply()
                enabled.value=true
            }
        }
    }

    fun refresh(token:String){
        if(!enabled.value || !RetrofitClient.authenticated.value) return
        scope.launch {
            try { subscribe(token) }
            catch(e:CancellationException){throw e}
            catch(_:Exception){reset()}
        }
    }

    @Synchronized fun show(id:String){
        if(id!=prefs.getString("registration",null))return
        if(Build.VERSION.SDK_INT>=33 && app.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) return
        val open=Intent(app,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pending=PendingIntent.getActivity(app,noticeId,open,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notice=NotificationCompat.Builder(app,channel)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Smart Attendance")
            .setContentText("Open the app to check your notifications.")
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true).setContentIntent(pending).build()
        manager.notify(noticeId,notice)
    }
}

class CampusMessaging:FirebaseMessagingService(){
    override fun onNewToken(token:String){PushState.refresh(token)}
    override fun onMessageReceived(message:RemoteMessage){
        if(message.data["kind"]=="inbox") message.data["registration"]?.let(PushState::show)
    }
}
