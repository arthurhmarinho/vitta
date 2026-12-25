package com.vitta.app

import com.vitta.app.data.local.CachedExerciseEntity
import com.vitta.app.data.local.LocalSessionEntity
import com.vitta.app.data.local.LocalSetEntity
import com.vitta.app.data.local.SyncStatus
import com.vitta.app.util.ProgressCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class ProgressCalculatorTest {
    private val utc = ZoneOffset.UTC

    private fun session(id: String, startedAt: String, completedAt: String?): LocalSessionEntity {
        return LocalSessionEntity(
            id = id,
            workoutId = "w-1",
            title = "Inferiores A",
            startedAt = startedAt,
            completedAt = completedAt,
            notes = null,
            painFlag = false,
            painNote = null,
            syncStatus = if (completedAt == null) SyncStatus.IN_PROGRESS else SyncStatus.SYNCED
        )
    }

    private fun set(
        id: String,
        sessionId: String,
        exerciseId: String,
        setNumber: Int,
        loadKg: Double,
        reps: Int,
        rpe: Int?
    ): LocalSetEntity {
        return LocalSetEntity(
            id = id,
            sessionId = sessionId,
            exerciseId = exerciseId,
            setNumber = setNumber,
            loadKg = loadKg,
            reps = reps,
            rpe = rpe,
            notes = null,
            performedAt = "2026-12-21T10:10:00Z"
        )
    }

    private val squat = CachedExerciseEntity(id = "ex-1", name = "Agachamento livre", muscleGroup = "Pernas")

    @Test
    fun buildConsistencyGrid_returns28DaysAndIgnoresInProgress() {
        val today = LocalDate.of(2026, 12, 21)
        val grid = ProgressCalculator.buildConsistencyGrid(
            sessions = listOf(
                session("s1", "2026-12-21T10:00:00Z", "2026-12-21T10:45:00Z"),
                session("s2", "2026-12-19T10:00:00Z", "2026-12-19T10:40:00Z"),
                session("s3", "2026-12-18T10:00:00Z", null)
            ),
            weeklyGoal = 4,
            today = today,
            zoneId = utc
        )

        assertEquals(28, grid.days.size)
        assertEquals(LocalDate.of(2026, 11, 24), grid.days.first().date)
        assertEquals(today, grid.days.last().date)
        assertTrue(grid.days.last().done)
        assertFalse(grid.days[24].done)
        assertEquals(2, grid.completedSessions)
        assertEquals(16, grid.targetSessions)
    }

    private fun progress(
        sessions: List<LocalSessionEntity>,
        sets: List<LocalSetEntity>,
        titles: Map<String, String> = emptyMap(),
        names: List<CachedExerciseEntity> = listOf(squat)
    ) = ProgressCalculator.buildProgress(sessions, sets, names, titles)

    /** Como `build` do progress-metrics.test.ts: sessão N no dia N de setembro, série na ordem da lista. */
    private fun build(
        sessions: List<Triple<String, String, String?>>,
        sets: List<List<Any?>>,
        titles: Map<String, String> = emptyMap()
    ) = progress(
        sessions.mapIndexed { index, (id, title, workoutId) ->
            val day = "2026-12-%02dT12:00:00Z".format(index + 1)
            session(id, day, day).copy(title = title, workoutId = workoutId)
        },
        sets.mapIndexed { index, (sessionId, exerciseId, load, rpe) ->
            set("s$index", sessionId as String, exerciseId as String, index + 1, (load as Number).toDouble(), 8, rpe as Int?)
        },
        titles,
        emptyList()
    )

    private fun named(id: String, title: String = "Inferiores A", workoutId: String? = "w-1") =
        Triple(id, title, workoutId)

    @Test
    fun separaPorTreinoSemPartirAListaGeral() {
        val result = build(
            listOf(named("a", "Treino A"), named("b", "Treino B")),
            listOf(listOf("a", "ex-1", 60, 7), listOf("b", "ex-1", 62, 7))
        )
        assertEquals(listOf("Treino B", "Treino A"), result.workouts.map { it.title })
        assertEquals(1, result.exercises.size)
        assertEquals(2, result.summary.sessionsCount)
        assertEquals(1, result.workouts[0].exercises.single().sessionsCount)
    }

    @Test
    fun juntaTreinoRenomeadoESessaoImportadaDeMesmoTitulo() {
        val result = build(
            listOf(named("a", "Antigo", "w1"), named("b", "  pérnas ", null)),
            listOf(listOf("a", "ex-1", 60, null), listOf("b", "ex-1", 60, null)),
            mapOf("w1" to "Pernas")
        )
        assertEquals(1, result.workouts.size)
        assertEquals("pernas", result.workouts[0].key)
        assertEquals("  pérnas ", result.workouts[0].title)
        assertEquals(2, result.workouts[0].sessionsCount)
        assertNull(result.summary.avgRpe)
    }

    @Test
    fun progressoEhAMediaDasVariacoesEIgnoraCargaZeroOuSessaoUnica() {
        val result = build(
            listOf(named("a"), named("b")),
            listOf(
                listOf("a", "up", 100, 6), listOf("b", "up", 110, 8),
                listOf("a", "down", 100, 6), listOf("b", "down", 90, 6),
                listOf("a", "zero", 0, 6), listOf("b", "zero", 20, 6),
                listOf("b", "once", 50, 10)
            )
        )
        assertEquals(0.0, result.summary.progressPct!!, 0.0)
        assertEquals(0.0, result.workouts[0].progressPct!!, 0.0)
        // Por série: 48/7. Por sessão daria outro número.
        assertEquals(6.9, result.summary.avgRpe!!, 0.0)
    }

    @Test
    fun progressoNuloSemExercicioQueSirvaE8125Preservado() {
        val result = build(listOf(named("a")), listOf(listOf("a", "ex-1", 81.25, 8)))
        assertNull(result.summary.progressPct)
        assertEquals(81.25, result.exercises[0].latestLoadKg, 0.0)
        assertEquals(81.25, result.exercises[0].series[0].sets[0].loadKg, 0.0)
    }

    @Test
    fun ordenaPeloInstanteMisturandoZEOffset() {
        // Como texto, "…T09:00:00-03:00" viria antes de "…T10:00:00Z", mas acontece depois.
        val result = progress(
            listOf(
                session("depois", "2026-12-07T09:00:00-03:00", "x"),
                session("antes", "2026-12-07T10:00:00Z", "x"),
                session("meio", "2026-12-07T11:00:00+00:00", "x")
            ),
            listOf(
                set("a", "depois", "ex-1", 1, 70.0, 8, 8),
                set("b", "antes", "ex-1", 1, 60.0, 8, 8),
                set("c", "meio", "ex-1", 1, 65.0, 8, 8)
            )
        )
        val exercise = result.exercises.single()
        assertEquals(listOf("antes", "meio", "depois"), exercise.series.map { it.sessionId })
        assertEquals(10.0, exercise.deltaKg, 0.0)
        assertEquals("2026-12-07T09:00:00-03:00", result.workouts.single().lastSessionAt)
    }

    @Test
    fun ignoraSessaoEmAndamentoESemSerie() {
        val result = progress(
            listOf(
                session("a", "2026-12-07T10:00:00Z", "2026-12-07T10:45:00Z"),
                session("vazia", "2026-12-08T10:00:00Z", "2026-12-08T10:45:00Z").copy(title = "Outro", workoutId = null),
                session("aberta", "2026-12-09T10:00:00Z", null)
            ),
            listOf(set("a", "a", "ex-1", 1, 60.0, 10, 7), set("b", "aberta", "ex-1", 1, 90.0, 10, 7))
        )
        assertEquals(1, result.summary.sessionsCount)
        assertEquals(1, result.workouts.size)
        assertEquals(60.0, result.exercises.single().latestLoadKg, 0.0)
    }

    @Test
    fun exercicioSemNomeConhecidoEOrdemPorSessoesDepoisNome() {
        val result = progress(
            listOf(
                session("a", "2026-12-07T10:00:00Z", "x"),
                session("b", "2026-12-08T10:00:00Z", "x")
            ),
            listOf(
                set("1", "a", "z", 1, 10.0, 8, null),
                set("2", "a", "o", 2, 10.0, 8, null),
                set("3", "a", "sem", 3, 10.0, 8, null),
                set("4", "a", "ex-1", 4, 10.0, 8, null),
                set("5", "b", "ex-1", 1, 10.0, 8, null)
            ),
            names = listOf(
                squat,
                CachedExerciseEntity("z", "Zercher", "Pernas"),
                CachedExerciseEntity("o", "Óculos", "Ombros")
            )
        )
        assertEquals(
            listOf("Agachamento livre", "Exercício", "Óculos", "Zercher"),
            result.exercises.map { it.name }
        )
        assertEquals("", result.exercises[1].muscleGroup)
        assertNull(result.exercises[0].suggestedNextLoadKg)
    }

    @Test
    fun cargaMantem2CasasEPseMedioUsaAsSessoesArredondadas() {
        val sessions = listOf(
            session("s1", "2026-12-07T10:00:00Z", "2026-12-07T10:45:00Z"),
            session("s2", "2026-12-21T10:00:00Z", "2026-12-21T10:45:00Z")
        )
        val sets = listOf(
            set("a", "s1", "ex-1", 1, 80.0, 10, 7),
            set("b", "s2", "ex-1", 2, 81.25, 8, 8),
            set("c", "s2", "ex-1", 1, 81.25, 8, 7),
            set("d", "s2", "ex-1", 3, 81.25, 8, 8)
        )

        val exercise = progress(sessions, sets).exercises.single()
        assertEquals("Agachamento livre", exercise.name)
        assertEquals(80.0, exercise.firstLoadKg, 0.0)
        assertEquals(81.25, exercise.latestLoadKg, 0.0)
        assertEquals(1.25, exercise.deltaKg, 0.0)
        assertEquals(listOf(1, 2, 3), exercise.series.last().sets.map { it.setNumber })
        assertEquals(7.7, exercise.series.last().avgRpe!!, 0.0)
        // (7,0 + 7,7) / 2 = 7,35 → 7,4
        assertEquals(7.4, exercise.avgRpe!!, 0.0)
    }
}
