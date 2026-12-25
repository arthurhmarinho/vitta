package com.vitta.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vitta.app.data.local.WeightUnit
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.ui.components.TitleWithAvatar
import com.vitta.app.ui.components.ProgressList
import com.vitta.app.ui.components.allExercisesSection
import com.vitta.app.ui.components.progressDetail
import com.vitta.app.ui.components.progressOverview
import com.vitta.app.ui.components.rememberProgressNav
import com.vitta.app.ui.components.rememberStudentProgress
import com.vitta.app.util.ConsistencyGrid
import com.vitta.app.util.ProgressCalculator
import com.vitta.app.util.ProgressView
import com.vitta.app.util.resolveProgressView

@Composable
fun StudentProgressScreen(
    repository: WorkoutRepository,
    weightUnit: WeightUnit,
    weeklyGoal: Int?,
    isDarkTheme: Boolean,
    onGoToToday: () -> Unit,
    onNavigateToProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val data = rememberStudentProgress(repository)
    val nav = rememberProgressNav()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .statusBarsPadding()
    ) {
        Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp)) {
            TitleWithAvatar("Progresso", repository, onNavigateToProfile)
        }
        // Enquanto o Room não respondeu, nada de estado vazio.
        if (data == null) return@Column

        val progress = data.progress
        val view = resolveProgressView(progress.workouts, progress.exercises, nav.workoutKey, nav.exerciseId)
        val consistency = remember(data.sessions, weeklyGoal) {
            ProgressCalculator.buildConsistencyGrid(data.sessions, weeklyGoal = weeklyGoal)
        }

        ProgressList(nav, view) {
            if (view != ProgressView.Overview) {
                progressDetail(view, progress.workouts, nav, weightUnit, colorScheme.primary, isDarkTheme)
                return@ProgressList
            }
            if (progress.exercises.isEmpty()) {
                item(key = "vazio") { EmptyProgressCard(onGoToToday) }
            } else {
                progressOverview(progress.summary, progress.workouts, nav)
            }
            item(key = "consistencia") { ConsistencyCard(consistency = consistency) }
            allExercisesSection(progress.exercises, nav, weightUnit)
        }
    }
}

@Composable
private fun EmptyProgressCard(onGoToToday: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Evolução em construção",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colorScheme.onSurface
            )
            Text(
                text = "Registre seus treinos para acompanhar a curva de carga, PSE médio e consistência.",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Button(
                onClick = onGoToToday,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Ir para o treino de hoje", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ConsistencyCard(consistency: ConsistencyGrid) {
    val colorScheme = MaterialTheme.colorScheme
    val weekHeaders = listOf("S", "T", "Q", "Q", "S", "S", "D")

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Consistência (4 semanas)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurface
                )
                val done = consistency.completedSessions
                Text(
                    text = when {
                        consistency.targetSessions != null -> "$done de ${consistency.targetSessions} treinos"
                        done == 1 -> "1 treino"
                        else -> "$done treinos"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
            if (consistency.targetSessions != null) {
                Text(
                    text = "Definido pelo seu coach",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                weekHeaders.forEach { dayLabel ->
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            val rows = consistency.days.chunked(7)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        week.forEach { day ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.35f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (day.done) colorScheme.primary
                                        else colorScheme.surfaceVariant
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}
