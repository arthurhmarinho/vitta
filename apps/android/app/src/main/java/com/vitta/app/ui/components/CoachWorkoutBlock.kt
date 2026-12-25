package com.vitta.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.vitta.app.data.local.WeightUnit
import com.vitta.app.data.remote.WorkoutDto
import com.vitta.app.data.remote.WorkoutExerciseDto
import com.vitta.app.data.repository.WorkoutRepository

/** Um treino na visão do coach. Ação ausente (nula) não aparece. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoachWorkoutBlock(
    workout: WorkoutDto,
    expanded: Boolean,
    weightUnit: WeightUnit,
    busy: Boolean,
    onToggle: () -> Unit,
    onExerciseClick: ((WorkoutExerciseDto) -> Unit)?,
    onSend: (() -> Unit)?,
    onSaveToLibrary: (() -> Unit)?,
    onEdit: (() -> Unit)?,
    onDelete: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val count = workout.exercises.size
    val details = listOfNotNull(
        "$count exercício${if (count == 1) "" else "s"}",
        workout.estimatedMinutes?.let { "$it min" },
        "Inativo".takeUnless { workout.isActive }
    ).joinToString(" · ")

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colorScheme.surface,
            border = BorderStroke(1.dp, colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClickLabel = if (expanded) "Recolher" else "Ver exercícios", onClick = onToggle)
                    .semantics { stateDescription = if (expanded) "Expandido" else "Recolhido" }
                    .padding(16.dp)
            ) {
                Text(workout.title, style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface)
                Text(details, style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
            }
        }
        if (!expanded) return@Column

        workout.coachNote?.takeIf { it.isNotBlank() }?.let {
            Text(
                text = "Recado: $it",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
        ExerciseListCard(
            exercises = workout.exercises.map { WorkoutRepository.toCachedExercise(it, workout.id) },
            weightUnit = weightUnit,
            onExerciseClick = onExerciseClick?.takeIf { !busy }?.let { click ->
                { row -> workout.exercises.firstOrNull { it.id == row.id }?.let(click) }
            }
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Enviar para aluno" to onSend,
                "Salvar na biblioteca" to onSaveToLibrary,
                "Editar treino" to onEdit
            ).forEach { (label, action) ->
                if (action != null) {
                    OutlinedButton(
                        onClick = action,
                        enabled = !busy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(label, color = colorScheme.onSurface) }
                }
            }
            TextButton(onClick = onDelete, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Excluir", color = colorScheme.error)
            }
        }
    }
}
