package com.example.smartattendance.ui.screens

import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.smartattendance.data.network.Lesson
import java.time.LocalDateTime
import java.time.Duration
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

internal data class TimedClass(val lesson: Lesson, val start: LocalDateTime, val end: LocalDateTime) {
    fun state(now: LocalDateTime) = when {
        now < start -> "Upcoming"
        now < end -> "Live"
        else -> "Finished"
    }
}

internal fun timedClass(slot: Lesson): TimedClass? {
    val date = slot.day ?: return null
    return runCatching {
        val start = LocalDateTime.parse(date + "T" + slot.starts)
        val end = LocalDateTime.parse(date + "T" + slot.ends)
        TimedClass(slot, start, end).takeIf { end > start }
    }.getOrNull()
}

internal fun TimedClass.countdown(now: LocalDateTime): String {
    if (now >= end) return "Finished"
    val live = now >= start
    val mins = (Duration.between(now, if (live) end else start).toMillis() + 59999) / 60000
    val time = when {
        mins >= 1440 -> "${mins / 1440}d ${mins % 1440 / 60}h"
        mins >= 60 -> "${mins / 60}h ${mins % 60}m"
        else -> "${mins.coerceAtLeast(1)} min"
    }
    return if (live) "Ends in $time" else "Starts in $time"
}

@Composable
internal fun agendaClock(): LocalDateTime {
    val owner = LocalLifecycleOwner.current
    val now by produceState(LocalDateTime.now(), owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = LocalDateTime.now()
                delay(60000L - System.currentTimeMillis() % 60000L)
            }
        }
    }
    return now
}

@Composable
internal fun SchedulePreview(schedule: List<TimedClass>, now: LocalDateTime) {
    val first = schedule.firstOrNull { it.end > now }
    if (first != null) {
        val date = first.start.format(DateTimeFormatter.ofPattern("EEE, d MMM · HH:mm"))
        CampusBanner(if (first.start <= now) "IN PROGRESS" else "UP NEXT",
            first.lesson.code + " · " + first.countdown(now),
            date + " · " + first.lesson.room)
    }
}
