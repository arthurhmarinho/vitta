package com.vitta.app.util

import com.vitta.app.data.local.CachedExerciseEntity
import com.vitta.app.data.local.LocalSessionEntity
import com.vitta.app.data.local.LocalSetEntity
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToLong

data class ConsistencyDay(
    val date: LocalDate,
    val done: Boolean
)

data class ConsistencyGrid(
    val days: List<ConsistencyDay>,
    val completedSessions: Int,
    val targetSessions: Int?
)

data class ExerciseGain(
    val exerciseId: String,
    val name: String,
    val muscleGroup: String,
    val firstLoadKg: Double,
    val latestLoadKg: Double,
    val deltaKg: Double,
    val sessionsCount: Int
)

data class NotebookSetSummary(
    val setNumber: Int,
    val loadKg: Double,
    val reps: Int,
    val rpe: Int?,
    val notes: String?
)

data class NotebookEntry(
    val sessionId: String,
    val dateLabel: String,
    val startedAt: String,
    val maxLoadKg: Double,
    val avgRpe: Double?,
    val sets: List<NotebookSetSummary>
)

data class ExerciseNotebook(
    val exerciseId: String,
    val name: String,
    val muscleGroup: String,
    val entries: List<NotebookEntry>
)

object ProgressCalculator {
    private val dateLabelFormatter = DateTimeFormatter.ofPattern("dd.MM")

    private fun round1(value: Double): Double = (value * 10.0).roundToLong() / 10.0

    private fun round2(value: Double): Double = (value * 100.0).roundToLong() / 100.0

    private fun parseLocalDate(iso: String, zoneId: ZoneId): LocalDate? {
        return runCatching {
            VittaFormatters.parseInstant(iso)?.atZone(zoneId)?.toLocalDate()
        }.getOrNull()
    }

    fun buildConsistencyGrid(
        sessions: List<LocalSessionEntity>,
        weeklyGoal: Int?,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ConsistencyGrid {
        val goal = weeklyGoal?.coerceIn(1, 7)
        val doneDates = sessions
            .asSequence()
            .filter { !it.completedAt.isNullOrBlank() }
            .mapNotNull { parseLocalDate(it.startedAt, zoneId) }
            .toSet()

        val days = (27 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            ConsistencyDay(date = date, done = date in doneDates)
        }

        return ConsistencyGrid(
            days = days,
            completedSessions = days.count { it.done },
            targetSessions = goal?.times(4)
        )
    }

    fun buildExerciseGains(
        sessions: List<LocalSessionEntity>,
        sets: List<LocalSetEntity>,
        cachedExercises: List<CachedExerciseEntity>
    ): List<ExerciseGain> {
        val notebooks = buildExerciseNotebooks(sessions, sets, cachedExercises)
        return notebooks.mapNotNull { notebook ->
            val chronological = notebook.entries.sortedBy { it.startedAt }
            if (chronological.isEmpty()) return@mapNotNull null
            val first = chronological.first().maxLoadKg
            val latest = chronological.last().maxLoadKg
            ExerciseGain(
                exerciseId = notebook.exerciseId,
                name = notebook.name,
                muscleGroup = notebook.muscleGroup,
                firstLoadKg = round2(first),
                latestLoadKg = round2(latest),
                deltaKg = round2(latest - first),
                sessionsCount = chronological.size
            )
        }.sortedWith(
            compareByDescending<ExerciseGain> { it.deltaKg }
                .thenByDescending { it.sessionsCount }
                .thenBy { it.name }
        )
    }

    fun buildExerciseNotebooks(
        sessions: List<LocalSessionEntity>,
        sets: List<LocalSetEntity>,
        cachedExercises: List<CachedExerciseEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<ExerciseNotebook> {
        val completedSessions = sessions
            .filter { !it.completedAt.isNullOrBlank() }
            .associateBy { it.id }

        val exerciseMeta = cachedExercises.associateBy { it.id }

        return sets
            .filter { it.sessionId in completedSessions }
            .groupBy { it.exerciseId }
            .mapNotNull { (exerciseId, exerciseSets) ->
                val meta = exerciseMeta[exerciseId]
                val entries = exerciseSets
                    .groupBy { it.sessionId }
                    .mapNotNull { (sessionId, sessionSets) ->
                        val session = completedSessions[sessionId] ?: return@mapNotNull null
                        val ordered = sessionSets.sortedBy { it.setNumber }
                        val maxLoad = ordered.maxOfOrNull { it.loadKg } ?: 0.0
                        val rpeList = ordered.mapNotNull { it.rpe }
                        val avgRpe = if (rpeList.isNotEmpty()) {
                            round1(rpeList.average())
                        } else {
                            null
                        }
                        val dateLabel = parseLocalDate(session.startedAt, zoneId)
                            ?.format(dateLabelFormatter)
                            ?: session.startedAt.take(10)

                        NotebookEntry(
                            sessionId = sessionId,
                            dateLabel = dateLabel,
                            startedAt = session.startedAt,
                            maxLoadKg = round2(maxLoad),
                            avgRpe = avgRpe,
                            sets = ordered.map { set ->
                                NotebookSetSummary(
                                    setNumber = set.setNumber,
                                    loadKg = round2(set.loadKg),
                                    reps = set.reps,
                                    rpe = set.rpe,
                                    notes = set.notes
                                )
                            }
                        )
                    }
                    .sortedByDescending { it.startedAt }

                if (entries.isEmpty()) return@mapNotNull null

                ExerciseNotebook(
                    exerciseId = exerciseId,
                    name = meta?.name ?: "Exercício",
                    muscleGroup = meta?.muscleGroup.orEmpty(),
                    entries = entries
                )
            }
            .sortedWith(
                compareByDescending<ExerciseNotebook> { it.entries.size }
                    .thenBy { it.name }
            )
    }
}
