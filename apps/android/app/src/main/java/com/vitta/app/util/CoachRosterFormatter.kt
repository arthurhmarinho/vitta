package com.vitta.app.util

import com.vitta.app.data.local.WeightUnit
import com.vitta.app.data.remote.WorkoutExerciseInputDto
import java.time.Duration
import java.time.Instant
import java.util.UUID

data class BuilderExerciseDraft(
    val exerciseId: String,
    val name: String,
    val prescription: PrescriptionDraft = PrescriptionDraft(),
    val originalLoadKg: Double? = null,
    val draftId: String = UUID.randomUUID().toString()
)

/** O treino do montador, já dentro dos limites da API. */
data class WorkoutForm(
    val title: String,
    val coachNote: String?,
    val estimatedMinutes: Int?,
    val exercises: List<WorkoutExerciseInputDto>
)

object CoachRosterFormatter {
    fun formatRelativeSession(
        lastSessionIso: String?,
        alertStatus: String,
        latestPainNote: String?,
        now: Instant = Instant.now()
    ): String {
        if (alertStatus == "pain") {
            return latestPainNote?.trim()?.takeIf { it.isNotEmpty() } ?: "Dor reportada"
        }

        if (lastSessionIso.isNullOrBlank()) {
            return if (alertStatus == "idle") "Sem treinos ainda" else "Recém-chegado"
        }

        val lastInstant = VittaFormatters.parseInstant(lastSessionIso)
            ?: return if (alertStatus == "idle") "Parado" else "Em dia"

        val days = Duration.between(lastInstant, now).toDays().coerceAtLeast(0)
        return when {
            alertStatus == "idle" -> "parado há $days ${if (days == 1L) "dia" else "dias"}"
            days == 0L -> "treinou hoje"
            days == 1L -> "treinou ontem"
            else -> "treinou há $days dias"
        }
    }

    fun clampedWeeklyProgress(sessionsThisWeek: Int, weeklyGoal: Int): Pair<Int, Int> {
        val safeGoal = weeklyGoal.coerceIn(1, 7)
        val safeDone = sessionsThisWeek.coerceIn(0, safeGoal)
        return safeDone to safeGoal
    }

    fun validateWorkoutDraft(
        title: String,
        exercises: List<BuilderExerciseDraft>,
        coachNote: String = "",
        minutes: String = "",
        unit: WeightUnit = WeightUnit.KG
    ): Result<WorkoutForm> = runCatching {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Informe um título para o treino." }
        require(cleanTitle.length <= 120) { "O título deve ter no máximo 120 caracteres." }
        val note = coachNote.trim()
        require(note.length <= 500) { "O recado deve ter no máximo 500 caracteres." }
        val estimated = minutes.trim().takeIf { it.isNotEmpty() }?.let { text ->
            requireNotNull(text.toIntOrNull()?.takeIf { it in 5..300 }) {
                "Duração: informe de 5 a 300 minutos, ou deixe vazio."
            }
        }
        require(exercises.isNotEmpty()) { "Adicione pelo menos um exercício." }
        require(exercises.size <= 30) { "Um treino tem no máximo 30 exercícios." }
        val items = exercises.map { item ->
            val value = parsePrescription(item.prescription, unit, item.originalLoadKg).getOrElse {
                throw IllegalArgumentException("${item.name} · ${it.message}")
            }
            WorkoutExerciseInputDto(
                exerciseId = item.exerciseId,
                targetSets = value.targetSets,
                targetReps = value.targetReps,
                targetLoadKg = value.targetLoadKg,
                targetRpe = value.targetRpe,
                restSeconds = value.restSeconds,
                notes = value.notes
            )
        }
        WorkoutForm(cleanTitle, note.ifEmpty { null }, estimated, items)
    }
}
