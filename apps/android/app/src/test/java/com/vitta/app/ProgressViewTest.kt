package com.vitta.app

import com.vitta.app.data.remote.ProgressExerciseDto
import com.vitta.app.data.remote.ProgressSeriesPointDto
import com.vitta.app.data.remote.ProgressSetDto
import com.vitta.app.data.remote.ProgressWorkoutDto
import com.vitta.app.util.ProgressView
import com.vitta.app.util.buildWorkoutSessions
import com.vitta.app.util.firstSetChange
import com.vitta.app.util.resolveProgressView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProgressViewTest {
    private fun point(sessionId: String, startedAt: String, vararg loads: Double) = ProgressSeriesPointDto(
        sessionId = sessionId,
        dateLabel = "",
        startedAt = startedAt,
        sets = loads.mapIndexed { index, load -> ProgressSetDto(index + 1, load, 8) }
    )

    private val squat = ProgressExerciseDto(
        exerciseId = "squat",
        name = "Agachamento",
        series = listOf(
            point("s1", "2026-12-01T10:00:00Z", 60.0, 70.0),
            point("s2", "2026-12-08T10:00:00+00:00", 65.0)
        )
    )
    private val press = ProgressExerciseDto(
        exerciseId = "press",
        name = "Leg press",
        series = listOf(point("s2", "2026-12-08T10:00:00+00:00", 100.0))
    )
    private val legs = ProgressWorkoutDto(key = "pernas", title = "Pernas", exercises = listOf(squat, press))
    private val full = ProgressWorkoutDto(key = "full", title = "Full", exercises = listOf(squat))
    private val workouts = listOf(legs, full)
    private val all = listOf(squat, press)

    private fun resolve(workoutKey: String?, exerciseId: String?) =
        resolveProgressView(workouts, all, workoutKey, exerciseId)

    @Test
    fun quatroNiveis() {
        assertEquals(ProgressView.Overview, resolve(null, null))
        assertEquals(ProgressView.Workout(legs), resolve("pernas", null))
        assertEquals(ProgressView.Exercise(legs, press), resolve("pernas", "press"))
        assertEquals(ProgressView.Exercise(null, press), resolve(null, "press"))
    }

    @Test
    fun selecaoInexistenteVoltaAoNivelAcima() {
        assertEquals(ProgressView.Overview, resolve("sumiu", "squat"))
        assertEquals(ProgressView.Overview, resolve(null, "sumiu"))
        assertEquals(ProgressView.Workout(full), resolve("full", "press"))
    }

    @Test
    fun exercicioEmDoisTreinos() {
        assertEquals(ProgressView.Exercise(legs, squat), resolve("pernas", "squat"))
        assertEquals(ProgressView.Exercise(full, squat), resolve("full", "squat"))
    }

    @Test
    fun sessoesDaMaisRecenteParaAMaisAntiga() {
        val sessions = buildWorkoutSessions(legs)
        assertEquals(listOf("s2", "s1"), sessions.map { it.sessionId })
        assertEquals(listOf("squat", "press"), sessions[0].exercises.map { it.exerciseId })
        assertEquals(2, sessions[1].exercises.single().sets.size)
    }

    @Test
    fun primeiraSerieDaPrimeiraEDaUltimaSessao() {
        assertEquals(60.0 to 65.0, firstSetChange(squat))
        assertNull(firstSetChange(ProgressExerciseDto(exerciseId = "x", name = "X")))
    }
}
