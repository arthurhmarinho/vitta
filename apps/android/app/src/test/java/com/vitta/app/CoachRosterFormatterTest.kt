package com.vitta.app

import com.vitta.app.util.BuilderExerciseDraft
import com.vitta.app.util.CoachRosterFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
        val validExercise = BuilderExerciseDraft(
            exerciseId = "ex-1",
            name = "Agachamento livre",
            targetSets = 4,
            targetReps = 8,
            targetLoadKg = 80.0,
            targetRpe = 8
        )

        assertNotNull(CoachRosterFormatter.validateWorkoutDraft("A", listOf(validExercise)))
        assertNotNull(CoachRosterFormatter.validateWorkoutDraft("Inferiores A", emptyList()))
        assertNotNull(
            CoachRosterFormatter.validateWorkoutDraft(
                "Inferiores A",
                listOf(validExercise.copy(targetSets = 0))
            )
        )
        assertNotNull(
            CoachRosterFormatter.validateWorkoutDraft(
                "Inferiores A",
                listOf(validExercise.copy(targetReps = 120))
            )
        )
        assertNotNull(
            CoachRosterFormatter.validateWorkoutDraft(
                "Inferiores A",
                listOf(validExercise.copy(targetRpe = 11))
            )
        )
        assertNotNull(
            CoachRosterFormatter.validateWorkoutDraft(
                "Inferiores A",
                listOf(validExercise.copy(targetLoadKg = -5.0))
            )
        )
        assertNull(CoachRosterFormatter.validateWorkoutDraft("Inferiores A", listOf(validExercise)))
    }
}
