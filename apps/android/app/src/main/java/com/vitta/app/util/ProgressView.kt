package com.vitta.app.util

import com.vitta.app.data.remote.ProgressExerciseDto
import com.vitta.app.data.remote.ProgressSetDto
import com.vitta.app.data.remote.ProgressWorkoutDto
import java.time.Instant

/** Nível da tela de progresso: Geral → Treino → Exercício. */
sealed interface ProgressView {
    data object Overview : ProgressView
    data class Workout(val workout: ProgressWorkoutDto) : ProgressView

    /** `workout` nulo = exercício somando todos os treinos. */
    data class Exercise(val workout: ProgressWorkoutDto?, val exercise: ProgressExerciseDto) : ProgressView
}

/** O que não for encontrado volta ao nível acima. */
fun resolveProgressView(
    workouts: List<ProgressWorkoutDto>,
    exercises: List<ProgressExerciseDto>,
    workoutKey: String?,
    exerciseId: String?
): ProgressView {
    val workout = workoutKey?.let { key -> workouts.firstOrNull { it.key == key } }
    if (workoutKey != null && workout == null) return ProgressView.Overview
    val exercise = (workout?.exercises ?: exercises).firstOrNull { it.exerciseId == exerciseId }
    return when {
        exercise != null -> ProgressView.Exercise(workout, exercise)
        workout != null -> ProgressView.Workout(workout)
        else -> ProgressView.Overview
    }
}

data class WorkoutSession(
    val sessionId: String,
    val startedAt: String,
    val painFlag: Boolean,
    val exercises: List<SessionExercise>
)

data class SessionExercise(val exerciseId: String, val name: String, val sets: List<ProgressSetDto>)

/** Sessões do treino, da mais recente para a mais antiga; exercícios na ordem de `workout.exercises`. */
fun buildWorkoutSessions(workout: ProgressWorkoutDto): List<WorkoutSession> = workout.exercises
    .flatMap { exercise -> exercise.series.map { exercise to it } }
    .groupBy { (_, point) -> point.sessionId }
    .map { (sessionId, entries) ->
        val point = entries.first().second
        WorkoutSession(
            sessionId = sessionId,
            startedAt = point.startedAt,
            painFlag = point.painFlag,
            exercises = entries.map { (exercise, p) -> SessionExercise(exercise.exerciseId, exercise.name, p.sets) }
        )
    }
    .sortedByDescending { VittaFormatters.parseInstant(it.startedAt) ?: Instant.EPOCH }

/** Carga da primeira série na primeira e na última sessão (primeira to última). */
fun firstSetChange(exercise: ProgressExerciseDto): Pair<Double, Double>? {
    val first = exercise.series.firstOrNull()?.sets?.firstOrNull() ?: return null
    val latest = exercise.series.last().sets.firstOrNull() ?: return null
    return first.loadKg to latest.loadKg
}
