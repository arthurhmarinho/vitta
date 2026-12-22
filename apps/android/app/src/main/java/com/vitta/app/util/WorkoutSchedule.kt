package com.vitta.app.util

import com.vitta.app.data.local.CachedWorkoutEntity
import com.vitta.app.data.local.LocalSessionEntity
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class WorkoutStatus(
    val workout: CachedWorkoutEntity,
    val lastDone: Instant?,
    val doneThisWeek: Boolean
)

data class Schedule(
    /** Na ordem do coach. */
    val workouts: List<WorkoutStatus>,
    /** O há mais tempo sem fazer; nunca feito primeiro; empate segue a ordem do coach. */
    val nextId: String?,
    val trainedToday: Boolean
)

object WorkoutSchedule {
    /** [completed] são sessões concluídas; [workouts] já vem na ordem do coach. */
    fun build(
        workouts: List<CachedWorkoutEntity>,
        completed: List<LocalSessionEntity>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Schedule {
        val done = completed.mapNotNull { session ->
            VittaFormatters.parseInstant(session.completedAt)?.let { session.workoutId to it }
        }
        val weekStart = today.with(DayOfWeek.MONDAY).atStartOfDay(zoneId).toInstant()
        val statuses = workouts.map { workout ->
            val last = done.filter { it.first == workout.id }.maxOfOrNull { it.second }
            WorkoutStatus(workout, last, last != null && last >= weekStart)
        }
        return Schedule(
            workouts = statuses,
            nextId = statuses.minByOrNull { it.lastDone ?: Instant.MIN }?.workout?.id,
            trainedToday = done.any { it.second.atZone(zoneId).toLocalDate() == today }
        )
    }
}
