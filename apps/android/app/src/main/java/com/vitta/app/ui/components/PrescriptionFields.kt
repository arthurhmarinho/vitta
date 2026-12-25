package com.vitta.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vitta.app.data.local.WeightUnit
import com.vitta.app.util.MAX_NOTES_LENGTH
import com.vitta.app.util.PrescriptionDraft

/** Os seis campos de um exercício, iguais na edição rápida e no montador. */
@Composable
fun PrescriptionFields(
    draft: PrescriptionDraft,
    weightUnit: WeightUnit,
    onChange: (PrescriptionDraft) -> Unit,
    enabled: Boolean = true
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Field("Séries", draft.sets, KeyboardType.Number, enabled, Modifier.weight(1f)) {
                onChange(draft.copy(sets = it))
            }
            Field("Repetições", draft.reps, KeyboardType.Number, enabled, Modifier.weight(1f)) {
                onChange(draft.copy(reps = it))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Field("Carga (${weightUnit.label})", draft.load, KeyboardType.Decimal, enabled, Modifier.weight(1f)) {
                onChange(draft.copy(load = it))
            }
            Field("PSE", draft.rpe, KeyboardType.Number, enabled, Modifier.weight(1f)) {
                onChange(draft.copy(rpe = it))
            }
        }
        Field("Descanso (s)", draft.rest, KeyboardType.Number, enabled, Modifier.fillMaxWidth()) {
            onChange(draft.copy(rest = it))
        }
        OutlinedTextField(
            value = draft.notes,
            onValueChange = { onChange(draft.copy(notes = it.take(MAX_NOTES_LENGTH))) },
            label = { Text("Instruções para o aluno") },
            placeholder = { Text("Ex.: comece com 34 kg de aquecimento antes das séries") },
            minLines = 2,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = coachFieldColors()
        )
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    keyboard: KeyboardType,
    enabled: Boolean,
    modifier: Modifier,
    onChange: (String) -> Unit
) {
    // Sem filtrar o que se digita: texto inválido é recusado ao salvar, com o nome do campo.
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = coachFieldColors()
    )
}

@Composable
fun coachFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
    focusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    focusedLabelColor = MaterialTheme.colorScheme.onSurface,
    cursorColor = MaterialTheme.colorScheme.secondary
)
