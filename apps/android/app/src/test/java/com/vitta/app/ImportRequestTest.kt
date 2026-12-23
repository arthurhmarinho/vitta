package com.vitta.app

import com.vitta.app.data.remote.ImportMatchDto
import com.vitta.app.data.remote.ImportPreviewDto
import com.vitta.app.data.remote.ImportPreviewExerciseDto
import com.vitta.app.data.remote.ImportPreviewSessionDto
import com.vitta.app.data.remote.ImportSetDto
import com.vitta.app.util.ExerciseDecision
import com.vitta.app.util.buildImportRequest
import org.junit.Assert.assertEquals
import org.junit.Test

class ImportRequestTest {
    private val set = ImportSetDto(loadKg = 40.0, reps = 10, rpe = 8)
    private val preview = ImportPreviewDto(
        importId = "i",
        exercises = listOf(
            ImportMatchDto(key = "a", rawName = "Supino", matchId = "e1"),
            ImportMatchDto(key = "b", rawName = "Invento")
        ),
        sessions = listOf(
            ImportPreviewSessionDto(
                id = "s",
                date = "2025-11-12",
                title = "A",
                exercises = listOf(
                    ImportPreviewExerciseDto("a", "Supino", listOf(set)),
                    ImportPreviewExerciseDto("b", "Invento", listOf(set))
                )
            )
        )
    )

    @Test
    fun `aponta o que falta decidir`() {
        assertEquals(listOf("Invento"), buildImportRequest(preview, setOf("s"), emptyMap()).missing)
        val semGrupo = mapOf("b" to ExerciseDecision.New("n", "Invento", ""))
        assertEquals(listOf("Invento"), buildImportRequest(preview, setOf("s"), semGrupo).missing)
    }

    @Test
    fun `monta o corpo com novo, ignorado e desmarcado`() {
        val novo = buildImportRequest(
            preview, setOf("s"), mapOf("b" to ExerciseDecision.New("n", " Invento ", "Core"))
        ).body
        assertEquals("Invento", novo.newExercises.single().name)
        assertEquals(listOf("e1", "n"), novo.sessions.single().sets.map { it.exerciseId })

        val ignorado = mapOf("a" to ExerciseDecision.Ignore, "b" to ExerciseDecision.Ignore)
        assertEquals(0, buildImportRequest(preview, setOf("s"), ignorado).body.sessions.size)
        assertEquals(0, buildImportRequest(preview, emptySet(), emptyMap()).body.sessions.size)
    }
}
