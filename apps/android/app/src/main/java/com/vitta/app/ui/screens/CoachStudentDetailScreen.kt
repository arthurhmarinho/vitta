package com.vitta.app.ui.screens

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vitta.app.data.local.WeightUnit
import com.vitta.app.data.remote.ProgressData
import com.vitta.app.data.repository.CoachRepository
import com.vitta.app.ui.components.ProgressList
import com.vitta.app.ui.components.SegmentedSelector
import com.vitta.app.ui.components.allExercisesSection
import com.vitta.app.ui.components.progressDetail
import com.vitta.app.ui.components.progressOverview
import com.vitta.app.ui.components.rememberProgressNav
import com.vitta.app.ui.theme.VittaColors
import com.vitta.app.util.ProgressView
import com.vitta.app.util.resolveProgressView
import com.vitta.app.util.VittaFormatters
import com.vitta.app.util.studentWorkouts
import kotlinx.coroutines.launch

@Composable
fun CoachStudentDetailScreen(
    coachRepository: CoachRepository,
    studentId: String,
    weightUnit: WeightUnit,
    isDarkTheme: Boolean,
    model: CoachWorkoutsViewModel,
    openOnWorkouts: Boolean,
    savedWorkoutId: String?,
    onSavedShown: () -> Unit,
    onBack: () -> Unit,
    onBuildWorkout: (String) -> Unit,
    onEditWorkout: (String) -> Unit,
    onImport: (String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var progress by remember { mutableStateOf<ProgressData?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    val nav = rememberProgressNav()
    var tab by rememberSaveable { mutableStateOf(if (openOnWorkouts) StudentTab.WORKOUTS else StudentTab.PROGRESS) }
    var expanded by rememberSaveable { mutableStateOf(listOf<String>()) }
    val workoutsState = rememberLazyListState()

    var goalDraft by remember { mutableStateOf<Int?>(null) }
    var isSavingGoal by remember { mutableStateOf(false) }
    var goalError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun saveGoal(goal: Int) {
        isSavingGoal = true
        goalError = null
        scope.launch {
            coachRepository.updateWeeklyGoal(studentId, goal)
                .onSuccess {
                    progress = progress?.let { it.copy(student = it.student.copy(weeklyGoal = goal)) }
                    goalDraft = null
                    coachRepository.getStudentProgress(studentId = studentId, weeks = 520)
                        .onSuccess { progress = it }
                        .onFailure { goalError = "Salvo, mas não foi possível atualizar o progresso." }
                }
                .onFailure { goalError = it.message ?: "Não foi possível salvar a frequência." }
            isSavingGoal = false
        }
    }

    LaunchedEffect(studentId, attempt) {
        isLoading = true
        errorMessage = null
        coachRepository.getStudentProgress(studentId = studentId, weeks = 520)
            .onSuccess { progress = it }
            .onFailure { errorMessage = it.message ?: "Não foi possível carregar o progresso." }
        isLoading = false
    }

    LaunchedEffect(Unit) { model.load() }
    LaunchedEffect(savedWorkoutId) {
        if (savedWorkoutId != null) {
            model.focusId = savedWorkoutId
            onSavedShown()
        }
    }

    val data = progress
    val view = data?.let { resolveProgressView(it.workouts, it.exercises, nav.workoutKey, nav.exerciseId) }
        ?: ProgressView.Overview
    // Fora do nível Geral do progresso sobra só a trilha.
    val atTop = tab == StudentTab.WORKOUTS || view == ProgressView.Overview

    val workouts = model.workouts?.let { studentWorkouts(it, studentId) }
    val focused = workouts?.find { it.id == model.focusId }
    val focusIndex = workouts?.indexOfFirst { it.id == model.focusId } ?: -1
    LaunchedEffect(focused?.id, focusIndex, tab) {
        if (focused == null) return@LaunchedEffect
        tab = StudentTab.WORKOUTS
        if (focused.id !in expanded) expanded = expanded + focused.id
        // O item 0 da lista são os botões.
        workoutsState.scrollToItem(focusIndex + 1)
        model.focusId = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { if (atTop) onBack() else nav.up(view) }, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar",
                    tint = colorScheme.onBackground
                )
            }
            Text(
                text = "Aluno",
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onBackground
            )
        }

        val profile = model.students.find { it.studentId == studentId }?.profile
        val name = profile?.fullName ?: data?.student?.fullName
        val handle = profile?.handle ?: data?.student?.handle

        if (atTop) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (name != null) {
                    Text(name, style = MaterialTheme.typography.displaySmall, color = colorScheme.onBackground)
                }
                if (!handle.isNullOrBlank()) {
                    Text("@$handle", style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
                }
                SegmentedSelector(
                    options = listOf(StudentTab.PROGRESS to "Progresso", StudentTab.WORKOUTS to "Treinos"),
                    selected = tab,
                    onSelect = { tab = it }
                )
            }
        }

        if (tab == StudentTab.WORKOUTS) {
            if (workouts == null) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    val error = model.loadError
                    if (error != null) {
                        LoadFailure(error, model::load)
                    } else {
                        CircularProgressIndicator(color = colorScheme.secondary)
                    }
                }
                return@Column
            }
            LazyColumn(
                state = workoutsState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp)
            ) {
                item(key = "acoes") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        model.loadError?.let { LoadFailure(it, model::load) }
                        if (model.students.any { it.studentId == studentId }) {
                            Button(
                                onClick = { model.send = SendState(studentId = studentId, pickStudent = false) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colorScheme.secondary,
                                    contentColor = VittaColors.OnBrandLight
                                )
                            ) { Text("Enviar da biblioteca", fontWeight = FontWeight.SemiBold) }
                        }
                        listOf(
                            "Montar treino" to { onBuildWorkout(studentId) },
                            "Importar treinos" to { onImport(studentId) }
                        ).forEach { (label, action) ->
                            OutlinedButton(
                                onClick = action,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text(label, color = colorScheme.onSurface) }
                        }
                        if (workouts.isEmpty()) {
                            Text(
                                text = "Nenhum treino enviado ainda. Envie um da biblioteca ou monte um para o aluno.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                items(workouts, key = { it.id }) { workout ->
                    CoachBlock(
                        model = model,
                        workout = workout,
                        weightUnit = weightUnit,
                        expanded = workout.id in expanded,
                        onToggle = {
                            expanded = if (workout.id in expanded) expanded - workout.id else expanded + workout.id
                        },
                        onEdit = { onEditWorkout(workout.id) }
                    )
                }
            }
            return@Column
        }

        if (isLoading && data == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = colorScheme.secondary)
            }
            return@Column
        }

        if (data == null) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                LoadFailure(errorMessage ?: "Dados não encontrados.", { attempt++ })
            }
            return@Column
        }

        ProgressList(nav, view) {
            if (view != ProgressView.Overview) {
                progressDetail(view, data.workouts, nav, weightUnit, colorScheme.secondary, isDarkTheme)
                return@ProgressList
            }
            if (data.recentAlerts.isNotEmpty()) {
                item {
                    Text(
                        text = "Alertas de dor",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(data.recentAlerts, key = { "dor-${it.sessionId}" }) { alert ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorScheme.error.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "${alert.title} · ${VittaFormatters.formatDay(alert.startedAt)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = alert.painNote?.takeIf { it.isNotBlank() } ?: "Dor reportada na sessão",
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (data.exercises.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colorScheme.surface,
                        border = BorderStroke(1.dp, colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Nenhum treino concluído ainda.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                progressOverview(data.summary, data.workouts, nav)
                allExercisesSection(data.exercises, nav, weightUnit)
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surface,
                    border = BorderStroke(1.dp, colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Consistência (4 semanas)",
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${data.consistency.completedSessions} de ${data.consistency.targetSessions} treinos",
                                style = MaterialTheme.typography.titleLarge,
                                color = colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            item {
                WeeklyGoalCard(
                    goal = goalDraft ?: data.student.weeklyGoal,
                    changed = goalDraft != null && goalDraft != data.student.weeklyGoal,
                    isSaving = isSavingGoal,
                    errorMessage = goalError,
                    onChange = {
                        goalDraft = it
                        goalError = null
                    },
                    onSave = ::saveGoal
                )
            }

        }
    }

    CoachWorkoutOverlays(model)
}

private enum class StudentTab { PROGRESS, WORKOUTS }

@Composable
private fun WeeklyGoalCard(
    goal: Int,
    changed: Boolean,
    isSaving: Boolean,
    errorMessage: String?,
    onChange: (Int) -> Unit,
    onSave: (Int) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Frequência semanal",
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GoalStepButton("−", "Diminuir frequência", !isSaving && goal > 1) { onChange(goal - 1) }
                Text(
                    text = "$goal ${if (goal == 1) "treino" else "treinos"} por semana",
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface
                )
                GoalStepButton("+", "Aumentar frequência", !isSaving && goal < 7) { onChange(goal + 1) }
            }
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.error
                )
            }
            Button(
                onClick = { onSave(goal) },
                enabled = changed && !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.secondary,
                    contentColor = VittaColors.OnBrandLight
                )
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = colorScheme.secondary
                    )
                } else {
                    Text("Salvar", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun GoalStepButton(
    symbol: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .size(48.dp)
            .semantics { contentDescription = description }
    ) {
        Text(symbol, style = MaterialTheme.typography.titleLarge)
    }
}
