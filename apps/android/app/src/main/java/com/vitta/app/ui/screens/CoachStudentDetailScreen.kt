package com.vitta.app.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vitta.app.data.remote.ProgressData
import com.vitta.app.data.remote.ProgressExerciseDto
import com.vitta.app.data.repository.CoachRepository
import com.vitta.app.ui.theme.VittaColors
import java.util.Locale

@Composable
fun CoachStudentDetailScreen(
    coachRepository: CoachRepository,
    studentId: String,
    onBack: () -> Unit,
    onBuildWorkout: (String) -> Unit
) {
    var progress by remember { mutableStateOf<ProgressData?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(studentId) {
        isLoading = true
        errorMessage = null
        coachRepository.getStudentProgress(studentId = studentId, weeks = 8)
            .onSuccess { progress = it }
            .onFailure { errorMessage = it.message ?: "Não foi possível carregar o progresso." }
        isLoading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VittaColors.Paper)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar",
                    tint = VittaColors.Ink
                )
            }
            Text(
                text = "Progresso do aluno",
                style = MaterialTheme.typography.titleLarge,
                color = VittaColors.Ink
            )
        }

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = VittaColors.Ink)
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
                    color = VittaColors.Error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            return@Column
        }

        val firstName = data.student.fullName.trim().substringBefore(" ").ifBlank { "aluno" }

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
                        color = VittaColors.Ink
                    )
                    if (!data.student.handle.isNullOrBlank()) {
                        Text(
                            text = "@${data.student.handle}",
                            style = MaterialTheme.typography.labelMedium,
                            color = VittaColors.MutedText
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = VittaColors.Ink,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Consistência (4 semanas)",
                            style = MaterialTheme.typography.labelMedium,
                            color = VittaColors.MonoMuted
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${data.consistency.completedSessions} de ${data.consistency.targetSessions} treinos",
                            style = MaterialTheme.typography.headlineMedium,
                            color = VittaColors.Paper
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = { onBuildWorkout(studentId) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VittaColors.Blue,
                        contentColor = VittaColors.Paper
                    )
                ) {
                    Text("Montar treino para $firstName", fontWeight = FontWeight.Bold)
                }
            }

            if (data.recentAlerts.isNotEmpty()) {
                item {
                    Text(
                        text = "Alertas de dor",
                        style = MaterialTheme.typography.titleMedium,
                        color = VittaColors.Ink,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(data.recentAlerts, key = { it.sessionId }) { alert ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = VittaColors.Volt,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = alert.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = VittaColors.Ink
                            )
                            Text(
                                text = alert.painNote?.takeIf { it.isNotBlank() } ?: "Dor reportada na sessão",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VittaColors.Ink.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Evolução por exercício",
                    style = MaterialTheme.typography.titleMedium,
                    color = VittaColors.Ink,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (data.exercises.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = VittaColors.SurfaceCard,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Nenhum treino concluído ainda nas últimas 8 semanas.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VittaColors.MutedText,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(data.exercises, key = { it.exerciseId }) { exercise ->
                    CoachExerciseProgressCard(exercise = exercise)
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun CoachExerciseProgressCard(exercise: ProgressExerciseDto) {
    val deltaPrefix = if (exercise.deltaKg > 0) "+" else ""
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = VittaColors.SurfaceCard,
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
                        style = MaterialTheme.typography.titleMedium,
                        color = VittaColors.Ink
                    )
                    Text(
                        text = "${formatKg(exercise.firstLoadKg)} → ${formatKg(exercise.latestLoadKg)} kg",
                        style = MaterialTheme.typography.labelMedium,
                        color = VittaColors.MutedText
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (exercise.deltaKg > 0) VittaColors.Volt else VittaColors.Paper
                ) {
                    Text(
                        text = "$deltaPrefix${formatKg(exercise.deltaKg)} kg",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        ),
                        color = VittaColors.Ink,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (exercise.suggestedNextLoadKg != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Sugestão: ${formatKg(exercise.suggestedNextLoadKg)} kg" +
                        (exercise.suggestionReason?.let { " · $it" } ?: ""),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VittaColors.Blue
                )
            }
        }
    }
}

private fun formatKg(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)
}
