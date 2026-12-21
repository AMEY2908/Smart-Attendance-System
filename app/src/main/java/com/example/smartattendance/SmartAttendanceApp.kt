package com.example.smartattendance

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class SmartAttendanceApp : Application() {
    override fun onCreate() {
        super.onCreate()
        PushState.initialize(this)
    }
}
