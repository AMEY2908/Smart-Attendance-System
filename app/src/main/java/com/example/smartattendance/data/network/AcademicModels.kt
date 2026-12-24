package com.example.smartattendance.data.network

class Programme(val year:String,val term:Int,val cohort:String,val section:String,val department:String)
class PolicyInput(val group:Programme,val minimum:Int,val late:Boolean,val medical:Boolean)
class Places(val ids:List<Long>,val group:Programme)
class HolidayInput(val day:String,val title:String)
class Meeting(val course:Long,val weekday:Int,val day:String?,val start:String,val end:String,val room:String,
              val replace:Long?,val original:String?)
class Intake(val name:String,val email:String,val roll:String)
class RosterInput(val course:Long,val rows:List<Intake>,val apply:Boolean)
class AcademicCourse(val id:Long,val code:String,val name:String,val archived:Boolean,val minimum:Int,
    val late_credit:Boolean,val excuse_medical:Boolean,val academic_year:String?,val term:Int?,
    val cohort:String?,val section:String?,val department:String?)
class AcademicStudent(val id:Long,val name:String,val roll_number:String?,val department:String?,val term:Int?,
    val cohort:String?,val section:String?,val academic_year:String?,val card_active:Boolean)
class Lesson(val id:Long,val course_id:Long,val code:String,val day:String?,val weekday:Int?,
    val starts:String,val ends:String,val room:String,val state:String?)
class Risk(val name:String,val code:String,val roll_number:String?,val total:Long,val attended:Long,val minimum:Int,val needed:Int)
class Academics(val courses:List<AcademicCourse>,val agenda:List<Lesson>,val slots:List<Lesson>?,
    val holidays:List<HolidayInput>,val shortage:List<Risk>,val students:List<AcademicStudent>?)
class PasswordReset(val email:String,val code:String,val password:String)
class PasswordChange(val current:String,val password:String)
