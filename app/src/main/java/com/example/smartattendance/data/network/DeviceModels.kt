package com.example.smartattendance.data.network

class DeviceDto(val id:String,val label:String,val seen:Long,val expires:Long,val current:Boolean)
class OverviewDto(val students:Long,val teachers:Long,val courses:Long,val openLectures:Long,
    val pending:Long,val activeSessions:Long,val records:Long)
