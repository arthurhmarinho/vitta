package com.vitta.app

import com.vitta.app.data.local.CachedWorkoutEntity
import com.vitta.app.data.local.LocalSessionEntity
import com.vitta.app.data.local.SyncStatus
import com.vitta.app.util.WorkoutSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class WorkoutScheduleTest {
    // 2026-12-23 é uma quarta; a semana começa em 21.12.
    private val today = LocalDate.of(2026, 12, 23)
    private val zone = ZoneId.of("America/Sao_Paulo")
    private val abc = listOf("a", "b", "c").mapIndexed { i, id ->
        CachedWorkoutEntity(id, id, "Coach", null, null, i, "")
    }

    private fun done(workoutId: String?, completedAt: String) = LocalSessionEntity(
        "$workoutId-$completedAt", workoutId, "t", completedAt, completedAt, null, false, null, SyncStatus.SYNCED
    )

    private fun build(vararg sessions: LocalSessionEntity) =
        WorkoutSchedule.build(abc, sessions.toList(), today, zone)

    @Test
    fun `suggests the never done first, then the oldest`() {
        assertEquals("a", build().nextId)
        assertEquals("b", build(done("a", "2026-12-21T12:00:00Z")).nextId)
        val all = build(
            done("a", "2026-12-21T12:00:00+00:00"),
            done("b", "2026-12-22T12:00:00+00:00"),
            done("c", "2026-12-23T12:00:00Z")
        )
        assertEquals("a", all.nextId)
        assertTrue(all.trainedToday)
    }

    @Test
    fun `week starts on monday in the local zone`() {
        // 02:00Z de segunda ainda é domingo em São Paulo.
        val schedule = build(done("a", "2026-12-21T02:00:00Z"), done("b", "2026-12-21T04:00:00Z"))
        assertFalse(schedule.workouts[0].doneThisWeek)
        assertTrue(schedule.workouts[1].doneThisWeek)
        assertFalse(schedule.trainedToday)
    }

    @Test
    fun `session without workout or with invalid date does not mark a workout`() {
        val schedule = build(done(null, "2026-12-23T12:00:00Z"), done("a", "lixo"))
        assertNull(schedule.workouts[0].lastDone)
        assertEquals("a", schedule.nextId)
        assertTrue(schedule.trainedToday)
    }
}
