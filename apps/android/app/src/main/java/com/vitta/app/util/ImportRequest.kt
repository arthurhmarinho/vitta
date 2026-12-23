package com.vitta.app.util

import com.vitta.app.data.remote.ImportPreviewDto
import com.vitta.app.data.remote.ImportRequestDto
import com.vitta.app.data.remote.ImportSessionPayload
import com.vitta.app.data.remote.ImportSetPayload
import com.vitta.app.data.remote.NewExerciseDto

sealed interface ExerciseDecision {
    data class Existing(val exerciseId: String) : ExerciseDecision
    data class New(val id: String, val name: String, val muscleGroup: String) : ExerciseDecision
    data object Ignore : ExerciseDecision
}

val MUSCLE_GROUPS = listOf("Pernas", "Peito", "Costas", "Ombros", "Braços", "Core")

/** `missing` lista o que ainda falta decidir nos treinos marcados. */
data class BuiltImport(val body: ImportRequestDto, val missing: List<String>)

fun buildImportRequest(
    preview: ImportPreviewDto,
    selected: Set<String>,
    decisions: Map<String, ExerciseDecision>,
    studentId: String? = null
): BuiltImport {
    val matches = preview.exercises.associate { it.key to it.matchId }
    val missing = linkedSetOf<String>()
    val created = linkedMapOf<String, NewExerciseDto>()
    val sessions = preview.sessions.filter { it.id in selected }.mapNotNull { session ->
        val sets = session.exercises.flatMap { exercise ->
            val decision = decisions[exercise.key]
                ?: matches[exercise.key]?.let { ExerciseDecision.Existing(it) }
            val exerciseId = when (decision) {
                is ExerciseDecision.Existing -> decision.exerciseId
                is ExerciseDecision.New ->
                    if (decision.name.trim().length < 2 || decision.muscleGroup.isBlank()) {
                        missing += exercise.rawName
                        null
                    } else {
                        created[decision.id] =
                            NewExerciseDto(decision.id, decision.name.trim(), decision.muscleGroup)
                        decision.id
                    }
                ExerciseDecision.Ignore -> null
                null -> {
                    missing += exercise.rawName
                    null
                }
            }
            if (exerciseId == null) {
                emptyList()
            } else {
                exercise.sets.map { ImportSetPayload(exerciseId, it.loadKg, it.reps, it.rpe, it.notes) }
            }
        }
        if (sets.isEmpty()) {
            null
        } else {
            ImportSessionPayload(session.id, session.date, session.title, session.workoutId, sets)
        }
    }
    return BuiltImport(
        ImportRequestDto(preview.importId, studentId, created.values.toList(), sessions),
        missing.toList()
    )
}
