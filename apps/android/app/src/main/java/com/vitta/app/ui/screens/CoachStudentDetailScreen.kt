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
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.vitta.app.ui.components.allExercisesSection
import com.vitta.app.ui.components.progressDetail
import com.vitta.app.ui.components.progressOverview
import com.vitta.app.ui.components.rememberProgressNav
import com.vitta.app.ui.theme.VittaColors
import com.vitta.app.util.ProgressView
import com.vitta.app.util.resolveProgressView
import com.vitta.app.util.VittaFormatters
import kotlinx.coroutines.launch

@Composable
fun CoachStudentDetailScreen(
    coachRepository: CoachRepository,
    studentId: String,
    weightUnit: WeightUnit,
    isDarkTheme: Boolean,
    onBack: () -> Unit,
    onBuildWorkout: (String) -> Unit,
    onImport: (String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var progress by remember { mutableStateOf<ProgressData?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    val nav = rememberProgressNav()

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

    val data = progress
    val view = data?.let { resolveProgressView(it.workouts, it.exercises, nav.workoutKey, nav.exerciseId) }
        ?: ProgressView.Overview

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
                onClick = { if (view == ProgressView.Overview) onBack() else nav.up(view) }, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar",
                    tint = colorScheme.onBackground
                )
            }
            Text(
                text = "Progresso do aluno",
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onBackground
            )
        }

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = colorScheme.secondary)
            }
            return@Column
        }

        if (data == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = errorMessage ?: "Dados não encontrados.",
                    color = colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
                TextButton(onClick = { attempt++ }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Tentar de novo", color = colorScheme.secondary)
                }
            }
            return@Column
        }

        val firstName = data.student.fullName.trim().substringBefore(" ").ifBlank { "aluno" }

        ProgressList(nav, view) {
            if (view != ProgressView.Overview) {
                progressDetail(view, data.workouts, nav, weightUnit, colorScheme.secondary, isDarkTheme)
                return@ProgressList
            }
            item {
                Column {
                    Text(
                        text = data.student.fullName,
                        style = MaterialTheme.typography.displaySmall,
                        color = colorScheme.onBackground
                    )
                    if (!data.student.handle.isNullOrBlank()) {
                        Text(
                            text = "@${data.student.handle}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = { onBuildWorkout(studentId) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.secondary,
                        contentColor = VittaColors.OnBrandLight
                    )
                ) {
                    Text("Montar treino para $firstName", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = { onImport(studentId) },
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Importar treinos", color = colorScheme.onSurface)
                }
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
}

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
