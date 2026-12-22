package com.vitta.app.util

import java.time.Duration
import java.time.Instant
import java.util.UUID

data class BuilderExerciseDraft(
    val exerciseId: String,
    val name: String,
    val targetSets: Int,
    val targetReps: Int,
    val targetLoadKg: Double?,
    val targetRpe: Int?,
    val draftId: String = UUID.randomUUID().toString()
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

        val lastInstant = runCatching { Instant.parse(lastSessionIso) }.getOrNull()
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
        exercises: List<BuilderExerciseDraft>
    ): String? {
        if (title.trim().length < 2) {
            return "Informe um título para o treino."
        }
        if (exercises.isEmpty()) {
            return "Adicione pelo menos um exercício."
        }
        for (item in exercises) {
            if (item.targetSets !in 1..20) {
                return "Séries de ${item.name} devem estar entre 1 e 20."
            }
            if (item.targetReps !in 1..100) {
                return "Reps de ${item.name} devem estar entre 1 e 100."
            }
            if (item.targetLoadKg != null && item.targetLoadKg < 0.0) {
                return "Carga de ${item.name} não pode ser negativa."
            }
            if (item.targetRpe != null && item.targetRpe !in 1..10) {
                return "PSE alvo de ${item.name} deve estar entre 1 e 10."
            }
        }
        return null
    }
}
