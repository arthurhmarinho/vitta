package com.vitta.app

import com.vitta.app.data.local.CachedExerciseEntity
import com.vitta.app.data.local.LocalSessionEntity
import com.vitta.app.data.local.LocalSetEntity
import com.vitta.app.data.local.SyncStatus
import com.vitta.app.util.ProgressCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class ProgressCalculatorTest {
    private val utc = ZoneOffset.UTC

    private fun session(id: String, startedAt: String, completedAt: String?): LocalSessionEntity {
        return LocalSessionEntity(
            id = id,
            workoutId = "w-1",
            title = "Inferiores A",
            startedAt = startedAt,
            completedAt = completedAt,
            notes = null,
            painFlag = false,
            painNote = null,
            syncStatus = if (completedAt == null) SyncStatus.IN_PROGRESS else SyncStatus.SYNCED
        )
    }

    private fun set(
        id: String,
        sessionId: String,
        exerciseId: String,
        setNumber: Int,
        loadKg: Double,
        reps: Int,
        rpe: Int?
    ): LocalSetEntity {
        return LocalSetEntity(
            id = id,
            sessionId = sessionId,
            exerciseId = exerciseId,
            setNumber = setNumber,
            loadKg = loadKg,
            reps = reps,
            rpe = rpe,
            notes = null,
            performedAt = "2026-12-21T10:10:00Z"
        )
    }

    private val squat = CachedExerciseEntity(id = "ex-1", name = "Agachamento livre", muscleGroup = "Pernas")

    @Test
    fun buildConsistencyGrid_returns28DaysAndIgnoresInProgress() {
        val today = LocalDate.of(2026, 12, 21)
        val grid = ProgressCalculator.buildConsistencyGrid(
            sessions = listOf(
                session("s1", "2026-12-21T10:00:00Z", "2026-12-21T10:45:00Z"),
                session("s2", "2026-12-19T10:00:00Z", "2026-12-19T10:40:00Z"),
                session("s3", "2026-12-18T10:00:00Z", null)
            ),
            weeklyGoal = 4,
            today = today,
            zoneId = utc
        )

        assertEquals(28, grid.days.size)
        assertEquals(LocalDate.of(2026, 11, 24), grid.days.first().date)
        assertEquals(today, grid.days.last().date)
        assertTrue(grid.days.last().done)
        assertFalse(grid.days[24].done)
        assertEquals(2, grid.completedSessions)
        assertEquals(16, grid.targetSessions)
    }

    @Test
    fun acceptsServerOffsetFormat() {
        val notebooks = ProgressCalculator.buildExerciseNotebooks(
            listOf(session("s1", "2026-12-07T10:00:00+00:00", "2026-12-07T10:45:00+00:00")),
            listOf(set("a", "s1", "ex-1", 1, 60.0, 10, 7)),
            listOf(squat),
            utc
        )
        assertEquals("07.12", notebooks[0].entries.first().dateLabel)
    }

    @Test
    fun buildExerciseGains_calculatesDeltaAndChronologicalNotebook() {
        val sessions = listOf(
            session("s1", "2026-12-07T10:00:00Z", "2026-12-07T10:45:00Z"),
            session("s2", "2026-12-21T10:00:00Z", "2026-12-21T10:45:00Z")
        )
        val sets = listOf(
            set("a", "s1", "ex-1", 1, 60.0, 10, 7),
            set("b", "s2", "ex-1", 1, 65.0, 8, 8),
            set("c", "s2", "ex-1", 2, 67.5, 8, 9)
        )

        val gains = ProgressCalculator.buildExerciseGains(sessions, sets, listOf(squat))
        assertEquals(1, gains.size)
        assertEquals("Agachamento livre", gains[0].name)
        assertEquals(60.0, gains[0].firstLoadKg, 0.001)
        assertEquals(67.5, gains[0].latestLoadKg, 0.001)
        assertEquals(7.5, gains[0].deltaKg, 0.001)

        val notebooks = ProgressCalculator.buildExerciseNotebooks(sessions, sets, listOf(squat), utc)
        assertEquals(1, notebooks.size)
        assertEquals("21.12", notebooks[0].entries.first().dateLabel)
        assertEquals("07.12", notebooks[0].entries.last().dateLabel)
        assertEquals(8.5, notebooks[0].entries.first().avgRpe ?: 0.0, 0.001)
    }

    @Test
    fun cargaMantem2CasasEPseMedio1() {
        val sessions = listOf(
            session("s1", "2026-12-07T10:00:00Z", "2026-12-07T10:45:00Z"),
            session("s2", "2026-12-21T10:00:00Z", "2026-12-21T10:45:00Z")
        )
        val sets = listOf(
            set("a", "s1", "ex-1", 1, 80.0, 10, 7),
            set("b", "s2", "ex-1", 1, 81.25, 8, 7),
            set("c", "s2", "ex-1", 2, 81.25, 8, 8),
            set("d", "s2", "ex-1", 3, 81.25, 8, 8)
        )

        val gain = ProgressCalculator.buildExerciseGains(sessions, sets, listOf(squat)).single()
        assertEquals(81.25, gain.latestLoadKg, 0.0001)
        assertEquals(1.25, gain.deltaKg, 0.0001)

        val entry = ProgressCalculator.buildExerciseNotebooks(sessions, sets, listOf(squat), utc)[0].entries.first()
        assertEquals(81.25, entry.maxLoadKg, 0.0001)
        assertEquals(81.25, entry.sets.first().loadKg, 0.0001)
        assertEquals(7.7, entry.avgRpe!!, 0.0001)
    }
}
