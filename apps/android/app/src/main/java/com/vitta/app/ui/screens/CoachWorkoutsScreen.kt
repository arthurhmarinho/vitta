package com.vitta.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.vitta.app.data.local.WeightUnit
import com.vitta.app.data.remote.WorkoutDto
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.ui.components.SegmentedSelector
import com.vitta.app.ui.components.TitleWithAvatar
import com.vitta.app.ui.components.coachFieldColors
import com.vitta.app.ui.theme.VittaColors
import com.vitta.app.util.filterWorkouts
import com.vitta.app.util.groupByStudent
import com.vitta.app.util.libraryWorkouts

private enum class CoachSegment { LIBRARY, SENT }

@Composable
fun CoachWorkoutsScreen(
    model: CoachWorkoutsViewModel,
    repository: WorkoutRepository,
    weightUnit: WeightUnit,
    savedWorkoutId: String?,
    onSavedShown: () -> Unit,
    onNewWorkout: () -> Unit,
    onEditWorkout: (String) -> Unit,
    onOpenStudent: (String) -> Unit,
    onOpenProfile: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var segment by rememberSaveable { mutableStateOf(CoachSegment.LIBRARY) }
    var query by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf(listOf<String>()) }
    val libraryState = rememberLazyListState()
    val sentState = rememberLazyListState()

    LaunchedEffect(Unit) { model.load() }
    LaunchedEffect(savedWorkoutId) {
        if (savedWorkoutId != null) {
            model.focusId = savedWorkoutId
            onSavedShown()
        }
    }

    val workouts = model.workouts
    val focused = workouts?.find { it.id == model.focusId }
    LaunchedEffect(focused?.id) {
        if (focused == null) return@LaunchedEffect
        segment = if (focused.studentId == null) CoachSegment.LIBRARY else CoachSegment.SENT
        if (filterWorkouts(listOf(focused), query).isEmpty()) query = ""
        if (focused.id !in expanded) expanded = expanded + focused.id
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TitleWithAvatar("Treinos", repository, onOpenProfile, colorScheme.secondary)
        Button(
            onClick = onNewWorkout,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colorScheme.secondary,
                contentColor = VittaColors.OnBrandLight
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) { Text("Novo treino") }

        if (workouts == null) {
            val error = model.loadError
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (error != null) {
                    LoadFailure(error, model::load)
                } else {
                    CircularProgressIndicator(color = colorScheme.secondary)
                }
            }
            return@Column
        }

        val library = libraryWorkouts(workouts)
        SegmentedSelector(
            options = listOf(
                CoachSegment.LIBRARY to "Biblioteca (${library.size})",
                CoachSegment.SENT to "Enviados (${workouts.size - library.size})"
            ),
            selected = segment,
            onSelect = { segment = it }
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text("Treino, aluno ou exercício") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = coachFieldColors()
        )
        model.loadError?.let { LoadFailure(it, model::load) }

        val matches = filterWorkouts(workouts, query)
        val rows = mutableListOf<Pair<String, @Composable () -> Unit>>()
        fun message(text: String) = rows.add("aviso" to {
            Text(text, style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurfaceVariant)
        })
        fun block(workout: WorkoutDto, archived: Boolean = false) = rows.add(workout.id to {
            CoachBlock(
                model = model,
                workout = workout,
                weightUnit = weightUnit,
                expanded = workout.id in expanded,
                onToggle = {
                    expanded = if (workout.id in expanded) expanded - workout.id else expanded + workout.id
                },
                onEdit = { onEditWorkout(workout.id) },
                archived = archived
            )
        })

        val inSegment = matches.filter { (it.studentId == null) == (segment == CoachSegment.LIBRARY) }
        when {
            query.isNotBlank() && inSegment.isEmpty() -> message("Nenhum treino encontrado para \"${query.trim()}\".")
            segment == CoachSegment.LIBRARY -> {
                if (library.isEmpty()) {
                    message("A biblioteca guarda treinos prontos para você enviar a quantos alunos quiser.")
                }
                libraryWorkouts(matches).forEach { block(it) }
            }
            else -> {
                if (workouts.size == library.size) {
                    message("Nenhum treino enviado ainda. Envie um da biblioteca ou monte um para o aluno.")
                }
                val sent = groupByStudent(matches, model.students)
                // A contagem do aluno é a de todos os treinos, não só dos que a busca achou.
                val totals = workouts.groupingBy { it.studentId }.eachCount()
                sent.groups.forEach { (student, items) ->
                    rows.add("aluno-${student.studentId}" to {
                        val count = totals[student.studentId] ?: items.size
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = student.profile.fullName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colorScheme.onBackground,
                                    modifier = Modifier.semantics { heading() }
                                )
                                Text(
                                    text = listOfNotNull(
                                        student.profile.handle?.let { "@$it" },
                                        "$count ${if (count == 1) "treino" else "treinos"}"
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = { onOpenStudent(student.studentId) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Ver aluno", color = colorScheme.secondary) }
                        }
                    })
                    items.forEach { block(it) }
                }
                if (sent.archived.isNotEmpty()) {
                    rows.add("arquivados" to {
                        Text(
                            text = "Alunos arquivados",
                            style = MaterialTheme.typography.titleLarge,
                            color = colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() }
                        )
                    })
                    sent.archived.forEach { block(it, archived = true) }
                }
            }
        }

        val listState = if (segment == CoachSegment.LIBRARY) libraryState else sentState
        val focusRow = rows.indexOfFirst { it.first == model.focusId }
        // Só rola depois que a aba e o bloco aberto já estão na lista.
        LaunchedEffect(model.focusId, focusRow, expanded) {
            if (focusRow >= 0 && model.focusId in expanded) {
                listState.scrollToItem(focusRow)
                model.focusId = null
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(rows, key = { it.first }) { it.second() }
        }
    }

    CoachWorkoutOverlays(model)
}
