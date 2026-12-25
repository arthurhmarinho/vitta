package com.vitta.app.util

import com.vitta.app.data.local.WeightUnit
import com.vitta.app.data.remote.UpdateExerciseRequest
import com.vitta.app.data.remote.WorkoutExerciseDto

const val MAX_NOTES_LENGTH = 300

/** Os seis campos como a pessoa os digita. */
data class PrescriptionDraft(
    val sets: String = "3",
    val reps: String = "10",
    val load: String = "",
    val rpe: String = "8",
    val rest: String = "",
    val notes: String = ""
)

fun prescriptionDraft(item: WorkoutExerciseDto, unit: WeightUnit) = PrescriptionDraft(
    sets = item.targetSets.toString(),
    reps = item.targetReps.toString(),
    load = item.targetLoadKg?.let { VittaFormatters.formatLoadValue(it, unit) }.orEmpty(),
    rpe = item.targetRpe?.toString().orEmpty(),
    rest = item.restSeconds?.toString().orEmpty(),
    notes = item.notes.orEmpty()
)

/**
 * Limites da API. Texto inválido vira erro com o nome do campo, nunca "vazio".
 * [originalLoadKg] volta intacto se o texto da carga não mudou: reconverter lb alteraria o kg.
 */
fun parsePrescription(
    draft: PrescriptionDraft,
    unit: WeightUnit,
    originalLoadKg: Double? = null
): Result<UpdateExerciseRequest> = runCatching {
    fun whole(text: String, label: String, range: IntRange): Int? {
        val value = text.trim()
        if (value.isEmpty()) return null
        return requireNotNull(value.toIntOrNull()?.takeIf { it in range }) {
            "$label: informe um número inteiro de ${range.first} a ${range.last}."
        }
    }

    val loadText = draft.load.trim()
    val load = when {
        loadText.isEmpty() -> null
        originalLoadKg != null && loadText == VittaFormatters.formatLoadValue(originalLoadKg, unit) -> originalLoadKg
        else -> requireNotNull(VittaFormatters.parseLoadInput(loadText, unit)) {
            val max = VittaFormatters.formatLoadWithUnit(SetLimits.MAX_LOAD_KG, unit)
            "Carga: informe um número de 0 a $max, com até 2 casas."
        }
    }
    val notes = draft.notes.trim()
    require(notes.length <= MAX_NOTES_LENGTH) { "Instruções: use até $MAX_NOTES_LENGTH caracteres." }

    UpdateExerciseRequest(
        targetSets = requireNotNull(whole(draft.sets, "Séries", 1..30)) { "Séries: informe um número." },
        targetReps = requireNotNull(whole(draft.reps, "Repetições", 1..100)) { "Repetições: informe um número." },
        targetLoadKg = load,
        targetRpe = whole(draft.rpe, "PSE", 1..10),
        restSeconds = whole(draft.rest, "Descanso", 0..600),
        notes = notes.ifEmpty { null }
    )
}
