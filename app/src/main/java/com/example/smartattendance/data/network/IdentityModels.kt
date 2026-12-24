package com.example.smartattendance.data.network
class Portrait(val portrait:String?,val weekly_digest:Boolean)
class StudentCard(val id:Long,val name:String?,val roll_number:String?,val semester:Int?,val department:String?,
    val academic_year:String?,val section:String?,val photo:String?,val active:Boolean,val expiry:String?,val token:String?)
class Approval(val until:String?,val name:String?,val photoHash:String?)
class AuditEntry(val id:Long,val stamp:String,val actor:Long?,val name:String,val event:String,val detail:String)
class Trends(val daily:List<DaySummary>,val streaks:List<Streak>)
class DaySummary(val day:String,val code:String,val total:Long,val attended:Long)
class Streak(val code:String,val name:String,val roll_number:String?,val streak:Long)
