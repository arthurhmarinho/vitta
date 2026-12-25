package com.vitta.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vitta.app.data.local.WeightUnit
import com.vitta.app.data.remote.WorkoutDto
import com.vitta.app.ui.components.CoachWorkoutBlock
import com.vitta.app.ui.components.ConfirmDialog
import com.vitta.app.ui.components.ExerciseEditDialog
import com.vitta.app.ui.components.PickAndSendSheet
import com.vitta.app.ui.components.PickOption
import com.vitta.app.ui.theme.VittaColors
import com.vitta.app.util.ProgressCalculator
import com.vitta.app.util.libraryWorkouts

/** Um bloco com as ações que cabem a ele, e o aviso da última ação. */
@Composable
internal fun CoachBlock(
    model: CoachWorkoutsViewModel,
    workout: WorkoutDto,
    weightUnit: WeightUnit,
    expanded: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    archived: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        model.notice?.takeIf { it.workoutId == workout.id }?.let {
            Text(
                text = it.text,
                style = MaterialTheme.typography.bodySmall,
                color = if (it.isError) MaterialTheme.colorScheme.error else VittaColors.Positive,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
        val fromLibrary = workout.studentId == null
        CoachWorkoutBlock(
            workout = workout,
            expanded = expanded,
            weightUnit = weightUnit,
            busy = workout.id in model.busy,
            onToggle = onToggle,
            onExerciseClick = if (archived) null else { item -> model.startEdit(item, weightUnit) },
            onSend = if (fromLibrary && model.students.isNotEmpty()) {
                { model.send = SendState(workoutId = workout.id, pickStudent = true) }
            } else {
                null
            },
            onSaveToLibrary = if (fromLibrary) null else { { model.saveToLibrary(workout) } },
            onEdit = if (archived) null else onEdit,
            onDelete = { model.deleting = workout }
        )
    }
}

/** Confirmação de exclusão, edição de exercício e envio. */
@Composable
internal fun CoachWorkoutOverlays(model: CoachWorkoutsViewModel) {
    model.deleting?.let { workout ->
        ConfirmDialog(
            title = "Excluir \"${workout.title}\"?",
            message = if (workout.studentId != null) {
                "O aluno deixa de ver este treino. As sessões já feitas continuam no progresso."
            } else {
                "As cópias já enviadas continuam com os alunos."
            },
            confirmLabel = "Excluir",
            onConfirm = {
                model.deleting = null
                model.delete(workout)
            },
            onDismiss = { model.deleting = null }
        )
    }

    model.edit?.let { edit ->
        val workout = model.workouts?.find { it.id == edit.item.workoutId }
        val studentName = workout?.studentId?.let { id ->
            model.students.find { it.studentId == id }?.profile?.fullName ?: workout.student?.fullName
        }
        ExerciseEditDialog(
            exerciseName = edit.item.exercise?.name ?: "Exercício",
            scopeHint = if (workout?.studentId != null) {
                "Só muda o treino de ${studentName ?: "este aluno"}."
            } else {
                "As cópias já enviadas não mudam."
            },
            draft = edit.draft,
            weightUnit = edit.unit,
            dirty = edit.draft != edit.initial,
            saving = edit.saving,
            error = edit.error,
            onChange = { model.edit = edit.copy(draft = it, error = null) },
            onSave = model::saveExercise,
            onReload = if (edit.stale) model::reloadStale else null,
            onClose = { model.edit = null }
        )
    }

    model.send?.let { send ->
        val all = model.workouts.orEmpty()
        val source = all.find { it.id == send.workoutId }
        val student = model.students.find { it.studentId == send.studentId }
        val duplicated = source != null && student != null && all.any {
            it.studentId == student.studentId &&
                ProgressCalculator.titleKey(it.title) == ProgressCalculator.titleKey(source.title)
        }
        val options = if (send.pickStudent) {
            model.students.map {
                PickOption(it.studentId, it.profile.fullName, it.profile.handle?.let { handle -> "@$handle" })
            }
        } else {
            libraryWorkouts(all).map {
                val count = it.exercises.size
                PickOption(it.id, it.title, "$count exercício${if (count == 1) "" else "s"}")
            }
        }
        PickAndSendSheet(
            title = if (send.pickStudent) "Enviar \"${source?.title.orEmpty()}\"" else "Enviar da biblioteca",
            options = options,
            emptyText = "A biblioteca está vazia. Salve um treino nela para enviar.",
            selectedId = if (send.pickStudent) send.studentId else send.workoutId,
            warning = if (duplicated) {
                "${student?.profile?.fullName} já tem um treino com este título. No progresso, os dois aparecem juntos."
            } else {
                null
            },
            error = send.error,
            sending = send.sending,
            onSelect = {
                model.send = if (send.pickStudent) {
                    send.copy(studentId = it, error = null)
                } else {
                    send.copy(workoutId = it, error = null)
                }
            },
            onConfirm = model::confirmSend,
            onDismiss = { if (model.send?.sending != true) model.send = null }
        )
    }
}

@Composable
internal fun LoadFailure(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = message,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium
        )
        TextButton(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Tentar de novo", color = MaterialTheme.colorScheme.secondary)
        }
    }
}
