package com.example.smartattendance.data.network

class PersonDto(val id:Long,val name:String,val email:String,val role:String)
class SubjectDto(val id:Long,val name:String,val code:String,val teacherId:Long)
class MembershipDto(val courseId:Long,val studentId:Long)
class DirectoryDto(val people:List<PersonDto>,val courses:List<SubjectDto>,val roster:List<MembershipDto>)
class AccountRequest(val name:String,val email:String,val role:String,val password:String)
class NameRequest(val name:String)
class CourseInputRequest(val name:String,val code:String,val teacherId:Long)
class SlotRequest(val day:String,val start:String,val end:String,val room:String)
class InsightDto(val id:Long,val code:String,val name:String,val day:String,val start:String,val end:String,
    val room:String,val present:Long,val late:Long,val absent:Long,val previousAttended:Long,val previousTotal:Long,
    val minimum:Int=75,val lateCredit:Boolean=true,val excuseMedical:Boolean=false) {
    fun credited()=present+(if(lateCredit)late else 0L)
    fun total()=present+absent+late
}
