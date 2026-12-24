package com.example.smartattendance

import com.example.smartattendance.data.network.InsightDto
import com.example.smartattendance.ui.screens.intakeRows
import org.junit.Assert.*
import org.junit.Test

class AcademicRulesTest {
    @Test fun creditIsCourseSpecific(){
        for(late in listOf(true,false)){
            val course=InsightDto(1,"CS","Course","","","","",3,2,1,0,0,80,late,false)
            assertEquals(6L,course.total())
            assertEquals(if(late)5L else 3L,course.credited())
        }
    }
    @Test fun csvPreview(){
        val rows=intakeRows("""name,email,roll
"Full, Name",s@example.org,001""")
        assertEquals("001",rows.single().roll)
        assertEquals("Full, Name",rows.single().name)
        assertTrue(runCatching{intakeRows("name,email,roll")}.isFailure)
        assertTrue(runCatching{intakeRows("name,email,roll\na,b,c,d")}.isFailure)
    }
}
