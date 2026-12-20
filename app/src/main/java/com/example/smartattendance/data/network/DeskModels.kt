package com.example.smartattendance.data.network

data class DayDto(val id:Long,val course:String,val day:String,val time:String,val status:String,val closed:Boolean,val medical:Boolean)
class TicketDto(val id:Long,val recordId:Long,val student:String,val course:String,val day:String,val kind:String,
    val original:String,val target:String,val reason:String,val state:String,val reply:String)
class TicketRequest(val recordId:Long,val kind:String,val target:String,val reason:String)
class DecisionRequest(val approve:Boolean,val reply:String)
