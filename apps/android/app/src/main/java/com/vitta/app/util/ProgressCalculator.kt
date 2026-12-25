package com.vitta.app.util

import com.vitta.app.data.local.CachedExerciseEntity
import com.vitta.app.data.local.LocalSessionEntity
import com.vitta.app.data.local.LocalSetEntity
import com.vitta.app.data.remote.ProgressExerciseDto
import com.vitta.app.data.remote.ProgressSeriesPointDto
import com.vitta.app.data.remote.ProgressSetDto
import com.vitta.app.data.remote.ProgressSummaryDto
import com.vitta.app.data.remote.ProgressWorkoutDto
import java.text.Collator
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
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

/** Os mesmos formatos que a API entrega ao coach, calculados no aparelho. */
data class StudentProgress(
    val summary: ProgressSummaryDto,
    val workouts: List<ProgressWorkoutDto>,
    val exercises: List<ProgressExerciseDto>
)

/** As regras de números daqui são as de `apps/web/src/lib/progress.ts`: mude nos dois. */
object ProgressCalculator {
    private val combiningMarks = Regex("[\\u0300-\\u036f]")
    private val spaces = Regex("[\\s\\p{Z}]+")

    private fun round1(value: Double): Double = (value * 10.0).roundToLong() / 10.0

    private fun round2(value: Double): Double = (value * 100.0).roundToLong() / 100.0

    private fun average1(values: List<Double>): Double? =
        if (values.isEmpty()) null else round1(values.sum() / values.size)

    fun titleKey(title: String): String = Normalizer.normalize(title, Normalizer.Form.NFD)
        .replace(combiningMarks, "")
        .lowercase(Locale.ROOT)
        .replace(spaces, " ")
        .trim()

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

    fun buildProgress(
        sessions: List<LocalSessionEntity>,
        sets: List<LocalSetEntity>,
        cachedExercises: List<CachedExerciseEntity>,
        workoutTitles: Map<String, String>
    ): StudentProgress {
        val setsBySession = sets.groupBy { it.sessionId }
        // Da mais antiga para a mais recente, pelo instante; só as concluídas com série.
        val counted = sessions
            .filter { !it.completedAt.isNullOrBlank() && it.id in setsBySession }
            .sortedBy { VittaFormatters.parseInstant(it.startedAt) ?: Instant.EPOCH }
        val meta = cachedExercises.associateBy { it.id }
        val exercises = buildExercises(counted, setsBySession, meta)

        val titles = counted.associate { it.id to (it.workoutId?.let(workoutTitles::get) ?: it.title) }
        val workouts = counted
            .groupBy { titleKey(titles.getValue(it.id)) }
            .map { (key, group) ->
                val groupExercises = buildExercises(group, setsBySession, meta)
                val summary = summarize(group.size, groupExercises)
                ProgressWorkoutDto(
                    key = key,
                    title = titles.getValue(group.last().id),
                    lastSessionAt = group.last().startedAt,
                    sessionsCount = summary.sessionsCount,
                    avgRpe = summary.avgRpe,
                    progressPct = summary.progressPct,
                    exercises = groupExercises
                )
            }
            .sortedByDescending { VittaFormatters.parseInstant(it.lastSessionAt) ?: Instant.EPOCH }

        return StudentProgress(summarize(counted.size, exercises), workouts, exercises)
    }

    /** `sessions` já vem em ordem cronológica. */
    private fun buildExercises(
        sessions: List<LocalSessionEntity>,
        setsBySession: Map<String, List<LocalSetEntity>>,
        meta: Map<String, CachedExerciseEntity>
    ): List<ProgressExerciseDto> {
        val series = LinkedHashMap<String, MutableList<ProgressSeriesPointDto>>()
        for (session in sessions) {
            val byExercise = setsBySession[session.id].orEmpty()
                .sortedBy { it.setNumber }
                .groupBy { it.exerciseId }
            for ((exerciseId, exerciseSets) in byExercise) {
                series.getOrPut(exerciseId) { mutableListOf() } += ProgressSeriesPointDto(
                    sessionId = session.id,
                    dateLabel = VittaFormatters.formatDay(session.startedAt),
                    startedAt = session.startedAt,
                    maxLoadKg = round2(exerciseSets.maxOf { it.loadKg }),
                    avgRpe = average1(exerciseSets.mapNotNull { it.rpe?.toDouble() }),
                    painFlag = session.painFlag,
                    sets = exerciseSets.map {
                        ProgressSetDto(it.setNumber, round2(it.loadKg), it.reps, it.rpe, it.notes)
                    }
                )
            }
        }

        val collator = Collator.getInstance(Locale("pt", "BR"))
        return series.map { (exerciseId, points) ->
            val first = points.first().maxLoadKg
            val latest = points.last().maxLoadKg
            ProgressExerciseDto(
                exerciseId = exerciseId,
                name = meta[exerciseId]?.name ?: "Exercício",
                muscleGroup = meta[exerciseId]?.muscleGroup.orEmpty(),
                sessionsCount = points.size,
                firstLoadKg = first,
                latestLoadKg = latest,
                deltaKg = round2(latest - first),
                avgRpe = average1(points.mapNotNull { it.avgRpe }),
                series = points
            )
        }.sortedWith(
            compareByDescending<ProgressExerciseDto> { it.sessionsCount }
                .thenComparator { a, b -> collator.compare(a.name, b.name) }
        )
    }

    private fun summarize(sessionsCount: Int, exercises: List<ProgressExerciseDto>): ProgressSummaryDto {
        val rpes = exercises.flatMap { exercise ->
            exercise.series.flatMap { point -> point.sets.mapNotNull { it.rpe?.toDouble() } }
        }
        val changes = exercises
            .filter { it.series.size >= 2 && it.firstLoadKg > 0 }
            .map { (it.latestLoadKg - it.firstLoadKg) / it.firstLoadKg * 100 }
        return ProgressSummaryDto(sessionsCount, average1(rpes), average1(changes))
    }
}
