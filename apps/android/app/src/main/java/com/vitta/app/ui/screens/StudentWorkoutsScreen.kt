package com.vitta.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vitta.app.data.local.LocalSessionEntity
import com.vitta.app.data.local.WeightUnit
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.ui.components.ExerciseListCard
import com.vitta.app.ui.components.SegmentedSelector
import com.vitta.app.ui.components.TitleWithAvatar
import com.vitta.app.util.VittaFormatters
import com.vitta.app.util.WorkoutSchedule
import com.vitta.app.util.WorkoutStatus
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class WorkoutsSegment { SCHEDULED, DONE }

private val dayMonth = DateTimeFormatter.ofPattern("dd.MM")

private fun formatDayMonth(iso: String?): String? =
    VittaFormatters.parseInstant(iso)?.atZone(ZoneId.systemDefault())?.format(dayMonth)

@Composable
fun StudentWorkoutsScreen(
    repository: WorkoutRepository,
    weightUnit: WeightUnit,
    weeklyGoal: Int?,
    onStartSession: (String) -> Unit,
    onOpenSession: (String) -> Unit,
    onImport: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val workouts by repository.observeWorkouts().collectAsState(initial = null)
    val completed by repository.observeCompletedSessions().collectAsState(initial = null)
    val activeSession by repository.observeActiveSession().collectAsState(initial = null)
    val sets by repository.observeCompletedSets().collectAsState(initial = emptyList())
    // Mesma contagem da tela Hoje.
    val sinceIso = remember { VittaFormatters.startOfCurrentWeekIso() }
    val weeklyCompleted by repository.observeCompletedCountSince(sinceIso).collectAsState(initial = 0)

    var segment by rememberSaveable { mutableStateOf(WorkoutsSegment.SCHEDULED) }
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }

    val schedule = remember(workouts, completed) {
        WorkoutSchedule.build(workouts.orEmpty(), completed.orEmpty())
    }
    val setCounts = remember(sets) { sets.groupingBy { it.sessionId }.eachCount() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        TitleWithAvatar("Treinos", repository, onOpenProfile)
        Spacer(modifier = Modifier.height(12.dp))
        SegmentedSelector(
            options = listOf(WorkoutsSegment.SCHEDULED to "Programados", WorkoutsSegment.DONE to "Feitos"),
            selected = segment,
            onSelect = { segment = it }
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Room ainda carregando: não mostrar o estado vazio por engano.
        if (workouts == null || completed == null) return@Column

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            if (segment == WorkoutsSegment.SCHEDULED) {
                if (schedule.workouts.isEmpty()) {
                    item { EmptyText("Seu coach ainda não enviou treinos.") }
                } else {
                    item {
                        val goal = weeklyGoal?.coerceIn(1, 7)
                        Text(
                            text = when {
                                goal != null -> "$weeklyCompleted de $goal treinos nesta semana"
                                weeklyCompleted == 1 -> "1 treino nesta semana"
                                else -> "$weeklyCompleted treinos nesta semana"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                    items(schedule.workouts, key = { it.workout.id }) { status ->
                        val id = status.workout.id
                        ScheduledWorkoutCard(
                            repository = repository,
                            status = status,
                            isNext = id == schedule.nextId,
                            activeSession = activeSession,
                            expanded = expandedId == id,
                            weightUnit = weightUnit,
                            onToggle = { expandedId = if (expandedId == id) null else id },
                            onStart = {
                                scope.launch {
                                    onStartSession(repository.startOrResumeSession(status.workout).id)
                                }
                            }
                        )
                    }
                }
            } else {
                val sessions = completed.orEmpty()
                item {
                    OutlinedButton(
                        onClick = onImport,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Importar treinos") }
                }
                if (sessions.isEmpty()) {
                    item { EmptyText("Nenhum treino concluído ainda.") }
                }
                items(sessions, key = { it.id }) { session ->
                    DoneSessionCard(session, setCounts[session.id] ?: 0) { onOpenSession(session.id) }
                }
            }
        }
    }
}

@Composable
private fun EmptyText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun CardSurface(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        content = content
    )
}

@Composable
private fun ScheduledWorkoutCard(
    repository: WorkoutRepository,
    status: WorkoutStatus,
    isNext: Boolean,
    activeSession: LocalSessionEntity?,
    expanded: Boolean,
    weightUnit: WeightUnit,
    onToggle: () -> Unit,
    onStart: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val workout = status.workout
    val exercises by remember(workout.id) { repository.observeExercises(workout.id) }
        .collectAsState(initial = emptyList())
    val isActive = activeSession?.workoutId == workout.id
    // O estado é sempre escrito, não depende só da cor.
    val state = when {
        isActive -> "Em andamento"
        isNext -> "Próximo"
        status.doneThisWeek -> "Feito nesta semana"
        else -> "A fazer"
    }
    val count = exercises.size
    val details = listOfNotNull(
        "$count exercício${if (count == 1) "" else "s"}",
        workout.estimatedMinutes?.let { "$it min" },
        formatDayMonth(status.lastDone?.toString())?.let { "Último: $it" }
    ).joinToString(" · ")

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CardSurface {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClickLabel = if (expanded) "Recolher" else "Ver exercícios", onClick = onToggle)
                    .semantics { stateDescription = if (expanded) "Expandido" else "Recolhido" }
                    .padding(16.dp)
            ) {
                Text(
                    text = state,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isActive || state == "Próximo") colorScheme.primary else colorScheme.onSurfaceVariant
                )
                Text(
                    text = workout.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface
                )
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
        if (expanded) {
            ExerciseListCard(exercises, weightUnit)
            val blocked = activeSession != null && !isActive
            Button(
                onClick = onStart,
                enabled = !blocked,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    when {
                        blocked -> "Termine o treino em andamento primeiro"
                        isActive -> "Retomar treino"
                        else -> "Começar treino"
                    }
                )
            }
        }
    }
}

@Composable
private fun DoneSessionCard(session: LocalSessionEntity, setCount: Int, onClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val details = listOfNotNull(
        formatDayMonth(session.completedAt),
        VittaFormatters.formatDurationMinutes(session.startedAt, session.completedAt)
            .takeIf { it > 0 }?.let { "$it min" },
        "$setCount série${if (setCount == 1) "" else "s"}"
    ).joinToString(" · ")

    CardSurface {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .padding(16.dp)
        ) {
            Text(
                text = session.title,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface
            )
            Text(
                text = details,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
            if (session.painFlag) {
                Text(
                    text = "⚠ Dor relatada",
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.error
                )
            }
        }
    }
}
