package com.vitta.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.vitta.app.data.local.CachedWorkoutExerciseEntity
import com.vitta.app.data.local.WeightUnit
import com.vitta.app.util.VittaFormatters

/**
 * Lista de exercícios com índice mono 01, 02, igual para o aluno e para o coach.
 * Com [onExerciseClick] cada linha vira um botão de edição; sem ele, é só leitura.
 */
@Composable
fun ExerciseListCard(
    exercises: List<CachedWorkoutExerciseEntity>,
    weightUnit: WeightUnit,
    onExerciseClick: ((CachedWorkoutExerciseEntity) -> Unit)? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            exercises.forEachIndexed { idx, ex ->
                val click = if (onExerciseClick == null) {
                    Modifier
                } else {
                    Modifier
                        .clickable(onClickLabel = "Editar ${ex.exerciseName}", role = Role.Button) {
                            onExerciseClick(ex)
                        }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(click)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = (idx + 1).toString().padStart(2, '0'),
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(26.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ex.exerciseName,
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface
                        )
                        if (ex.muscleGroup.isNotBlank()) {
                            Text(
                                text = ex.muscleGroup,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = listOfNotNull(
                                "${ex.targetSets} × ${ex.targetReps}",
                                ex.targetLoadKg?.let { VittaFormatters.formatLoadWithUnit(it, weightUnit) },
                                ex.targetRpe?.let { "PSE $it" },
                                ex.restSeconds?.let { "$it s" }
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurface,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        ex.notes?.takeIf { it.isNotBlank() }?.let {
                            CoachInstructions(it, Modifier.padding(top = 8.dp))
                        }
                    }
                    if (onExerciseClick != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Editar ${ex.exerciseName}",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (idx < exercises.lastIndex) {
                    HorizontalDivider(
                        color = colorScheme.outline,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}
