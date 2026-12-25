package com.vitta.app

import com.vitta.app.util.BuilderExerciseDraft
import com.vitta.app.util.CoachRosterFormatter
import com.vitta.app.util.PrescriptionDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class CoachRosterFormatterTest {
    private val now = Instant.parse("2026-12-21T15:00:00Z")

    @Test
    fun formatsTodayYesterdayAndDaysAgo() {
        assertEquals(
            "treinou hoje",
            CoachRosterFormatter.formatRelativeSession(
                now.minus(Duration.ofHours(3)).toString(),
                alertStatus = "ok",
                latestPainNote = null,
                now = now
            )
        )
        assertEquals(
            "treinou ontem",
            CoachRosterFormatter.formatRelativeSession(
                now.minus(Duration.ofHours(30)).toString(),
                alertStatus = "ok",
                latestPainNote = null,
                now = now
            )
        )
        assertEquals(
            "treinou há 2 dias",
            CoachRosterFormatter.formatRelativeSession(
                now.minus(Duration.ofDays(2)).toString(),
                alertStatus = "ok",
                latestPainNote = null,
                now = now
            )
        )
    }

    @Test
    fun formatsIdleAndPainStatuses() {
        assertEquals(
            "parado há 6 dias",
            CoachRosterFormatter.formatRelativeSession(
                now.minus(Duration.ofDays(6)).toString(),
                alertStatus = "idle",
                latestPainNote = null,
                now = now
            )
        )
        assertEquals(
            "Joelho esquerdo",
            CoachRosterFormatter.formatRelativeSession(
                now.minus(Duration.ofDays(1)).toString(),
                alertStatus = "pain",
                latestPainNote = "Joelho esquerdo",
                now = now
            )
        )
        assertEquals(
            "Dor reportada",
            CoachRosterFormatter.formatRelativeSession(
                now.minus(Duration.ofDays(1)).toString(),
                alertStatus = "pain",
                latestPainNote = "   ",
                now = now
            )
        )
    }

    @Test
    fun formatsServerOffsetDates() {
        assertEquals(
            "treinou ontem",
            CoachRosterFormatter.formatRelativeSession(
                "2026-12-20T10:00:00+00:00",
                alertStatus = "ok",
                latestPainNote = null,
                now = java.time.Instant.parse("2026-12-21T12:00:00Z")
            )
        )
    }

    @Test
    fun clampsWeeklyProgressToSafeBounds() {
        assertEquals(3 to 4, CoachRosterFormatter.clampedWeeklyProgress(3, 4))
        assertEquals(4 to 4, CoachRosterFormatter.clampedWeeklyProgress(9, 4))
        assertEquals(0 to 7, CoachRosterFormatter.clampedWeeklyProgress(-2, 10))
        assertEquals(1 to 1, CoachRosterFormatter.clampedWeeklyProgress(2, 0))
    }

    @Test
    fun validatesWorkoutBuilderDraft() {
        val valid = BuilderExerciseDraft(exerciseId = "ex-1", name = "Agachamento livre")
        fun check(
            title: String = "Inferiores A",
            exercises: List<BuilderExerciseDraft> = listOf(valid),
            note: String = "",
            minutes: String = ""
        ) = CoachRosterFormatter.validateWorkoutDraft(title, exercises, note, minutes)

        // Os limites da API: título de 1 a 120, recado até 500, 5 a 300 min, 1 a 30 exercícios.
        assertTrue(check(title = "A").isSuccess)
        assertTrue(check(title = "a".repeat(120), note = "n".repeat(500), minutes = "300").isSuccess)
        assertTrue(check(exercises = List(30) { valid }, minutes = "5").isSuccess)
        assertTrue(check(exercises = listOf(valid.copy(prescription = PrescriptionDraft(sets = "30")))).isSuccess)
        assertTrue(check(title = " ").isFailure)
        assertTrue(check(title = "a".repeat(121)).isFailure)
        assertTrue(check(note = "n".repeat(501)).isFailure)
        assertTrue(check(minutes = "4").isFailure)
        assertTrue(check(minutes = "301").isFailure)
        assertTrue(check(exercises = emptyList()).isFailure)
        assertTrue(check(exercises = List(31) { valid }).isFailure)

        val bad = check(exercises = listOf(valid.copy(prescription = PrescriptionDraft(load = "1.2.3"))))
        assertTrue(bad.exceptionOrNull()!!.message!!.startsWith("Agachamento livre · Carga"))
        assertNull(check().getOrThrow().estimatedMinutes)
    }
}
