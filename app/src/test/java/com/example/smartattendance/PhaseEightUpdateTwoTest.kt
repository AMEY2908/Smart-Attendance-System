package com.example.smartattendance.ui.screens

import com.example.smartattendance.data.network.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime

class PhaseEightUpdateTwoTest {
    @Test fun exactTargetAndRecovery() {
        assertEquals(0L, forecast(3, 4, 75, 0, 0)!!.buffer)
        assertEquals(3L, forecast(3, 4, 75, 1, 0)!!.needed)
        assertEquals(1L, forecast(3, 3, 75, 0, 0)!!.buffer)
        assertEquals(80.0, forecast(3, 4, 75, 1, 1)!!.rate, 0.001)
        assertNull(forecast(0, 0, 75, 0, 0))
        assertNull(forecast(1, 2, 75, 1, 2))
    }

    @Test fun clockBoundaries() {
        val slot = Lesson(1, 2, "CS", "2026-12-29", null, "09:00:00", "10:00", "A", "Upcoming")
        val s = timedClass(slot)!!
        val start = LocalDateTime.parse("2026-12-29T09:00")
        assertEquals("Starts in 1 min", s.countdown(start.minusSeconds(5)))
        assertEquals("Live", s.state(start))
        assertEquals("Ends in 1h 0m", s.countdown(start))
        assertEquals("Finished", s.state(start.plusHours(1)))
    }

    @Test fun rankingUsesCoursePolicy() {
        fun row(id: Long, late: Long, credit: Boolean) = InsightDto(id,"CS","Course","","","","",
            0,late,0,0,0,75,credit,false)
        val result = rankedCourses(listOf(row(1,1,true), row(2,1,false), row(3,0,false)))
        assertEquals(listOf(2L,1L),result.map { it.id })
        assertTrue(result.first().underCourseMinimum())
        assertFalse(result.last().underCourseMinimum())
    }
}
