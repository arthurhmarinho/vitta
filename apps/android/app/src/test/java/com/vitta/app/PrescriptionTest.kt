package com.vitta.app

import com.vitta.app.data.local.WeightUnit
import com.vitta.app.data.remote.WorkoutExerciseDto
import com.vitta.app.util.PrescriptionDraft
import com.vitta.app.util.parsePrescription
import com.vitta.app.util.prescriptionDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrescriptionTest {
    private val item = WorkoutExerciseDto(
        id = "i", workoutId = "w", exerciseId = "e", targetSets = 4, targetReps = 8,
        targetLoadKg = 81.25, targetRpe = 7, restSeconds = 90, notes = "Aquecer\ncom 34 kg"
    )

    private fun parse(draft: PrescriptionDraft, unit: WeightUnit = WeightUnit.KG, original: Double? = null) =
        parsePrescription(draft, unit, original)

    private fun errorOf(draft: PrescriptionDraft) = parse(draft).exceptionOrNull()?.message.orEmpty()

    @Test
    fun `ida e volta dos seis campos`() {
        val draft = prescriptionDraft(item, WeightUnit.KG)
        assertEquals("81,25", draft.load)
        val value = parse(draft, original = item.targetLoadKg).getOrThrow()
        assertEquals(4, value.targetSets)
        assertEquals(8, value.targetReps)
        assertEquals(81.25, value.targetLoadKg!!, 0.0)
        assertEquals(7, value.targetRpe)
        assertEquals(90, value.restSeconds)
        assertEquals(item.notes, value.notes)
        assertEquals(81.25, parse(PrescriptionDraft(load = "81,25")).getOrThrow().targetLoadKg!!, 0.0)
    }

    @Test
    fun `opcionais vazios viram nulo`() {
        val value = parse(PrescriptionDraft(load = " ", rpe = "", rest = "", notes = "  ")).getOrThrow()
        assertNull(value.targetLoadKg)
        assertNull(value.targetRpe)
        assertNull(value.restSeconds)
        assertNull(value.notes)
    }

    @Test
    fun `texto inválido ou fora do limite erra no campo certo`() {
        val base = PrescriptionDraft()
        listOf(
            base.copy(load = "1.2.3") to "Carga",
            base.copy(load = "abc") to "Carga",
            base.copy(load = "1001") to "Carga",
            base.copy(sets = "") to "Séries",
            base.copy(sets = "31") to "Séries",
            base.copy(reps = "0") to "Repetições",
            base.copy(reps = "101") to "Repetições",
            base.copy(rpe = "11") to "PSE",
            base.copy(rpe = "7,5") to "PSE",
            base.copy(rest = "601") to "Descanso",
            base.copy(notes = "a".repeat(301)) to "Instruções"
        ).forEach { (draft, field) ->
            assertTrue("$draft: ${errorOf(draft)}", errorOf(draft).startsWith(field))
        }
        assertTrue(parse(base.copy(sets = "30", reps = "100", load = "1000", rpe = "10", rest = "600")).isSuccess)
    }

    @Test
    fun `carga em lb intacta devolve o kg original`() {
        val draft = prescriptionDraft(item.copy(targetLoadKg = 20.0), WeightUnit.LB)
        assertEquals("44,1", draft.load)
        assertEquals(20.0, parse(draft, WeightUnit.LB, 20.0).getOrThrow().targetLoadKg!!, 0.0)
        val changed = parse(draft.copy(load = "45"), WeightUnit.LB, 20.0).getOrThrow()
        assertEquals(20.41, changed.targetLoadKg!!, 0.01)
    }
}
