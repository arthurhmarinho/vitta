package com.vitta.app.ui.screens

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vitta.app.data.local.WeightUnit
import com.vitta.app.data.remote.ProgressData
import com.vitta.app.data.remote.ProgressExerciseDto
import com.vitta.app.data.repository.CoachRepository
import com.vitta.app.ui.components.LoadRpeLineChart
import com.vitta.app.ui.theme.VittaColors
import com.vitta.app.util.LoadRpePoint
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
    var selectedExerciseId by remember { mutableStateOf<String?>(null) }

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

    LaunchedEffect(studentId) {
        isLoading = true
        errorMessage = null
        coachRepository.getStudentProgress(studentId = studentId, weeks = 520)
            .onSuccess { progress = it }
            .onFailure { errorMessage = it.message ?: "Não foi possível carregar o progresso." }
        isLoading = false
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
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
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

        val data = progress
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
            }
            return@Column
        }

        val firstName = data.student.fullName.trim().substringBefore(" ").ifBlank { "aluno" }
        val selectedExercise = data.exercises.firstOrNull { it.exerciseId == selectedExerciseId }
            ?: data.exercises.firstOrNull()
        val chartPoints = remember(selectedExercise) {
            selectedExercise?.series?.map { p ->
                LoadRpePoint(
                    sessionId = p.sessionId,
                    dateLabel = p.dateLabel,
                    loadKg = p.maxLoadKg,
                    avgRpe = p.avgRpe
                )
            }.orEmpty()
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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

            if (data.exercises.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(data.exercises, key = { it.exerciseId }) { ex ->
                            val isSelected = ex.exerciseId == selectedExercise?.exerciseId
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isSelected) colorScheme.secondary else colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) colorScheme.secondary else colorScheme.outline
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { selectedExerciseId = ex.exerciseId }
                            ) {
                                Text(
                                    text = ex.name,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (isSelected) VittaColors.OnBrandLight else colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                if (selectedExercise != null && chartPoints.isNotEmpty()) {
                    item {
                        LoadRpeLineChart(
                            exerciseName = selectedExercise.name,
                            points = chartPoints,
                            weightUnit = weightUnit,
                            accentColor = colorScheme.secondary,
                            isDarkTheme = isDarkTheme
                        )
                    }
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
                items(data.recentAlerts, key = { it.sessionId }) { alert ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorScheme.error.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = alert.title,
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

            item {
                Text(
                    text = "Evolução por exercício",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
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
                items(data.exercises, key = { it.exerciseId }) { exercise ->
                    CoachExerciseProgressCard(
                        exercise = exercise,
                        weightUnit = weightUnit,
                        isDarkTheme = isDarkTheme
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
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

@Composable
private fun CoachExerciseProgressCard(
    exercise: ProgressExerciseDto,
    weightUnit: WeightUnit,
    isDarkTheme: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    val positiveFg = if (isDarkTheme) VittaColors.PositiveDark else VittaColors.Positive
    val positiveBg = if (isDarkTheme) VittaColors.PositiveBgDark else VittaColors.PositiveBgLight

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = "${VittaFormatters.formatLoadValue(exercise.firstLoadKg, weightUnit)} → ${
                            VittaFormatters.formatLoadWithUnit(exercise.latestLoadKg, weightUnit)
                        }",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (exercise.deltaKg > 0) positiveBg else colorScheme.surfaceVariant
                ) {
                    Text(
                        text = VittaFormatters.formatDeltaWithUnit(exercise.deltaKg, weightUnit),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (exercise.deltaKg > 0) positiveFg else colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (exercise.suggestedNextLoadKg != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Sugestão: ${VittaFormatters.formatLoadWithUnit(exercise.suggestedNextLoadKg, weightUnit)}" +
                        (exercise.suggestionReason?.let { " · $it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.secondary
                )
            }
        }
    }
}
