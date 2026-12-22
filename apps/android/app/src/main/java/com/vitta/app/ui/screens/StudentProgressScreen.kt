package com.vitta.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vitta.app.data.local.WeightUnit
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.ui.components.TitleWithAvatar
import com.vitta.app.ui.components.LoadRpeLineChart
import com.vitta.app.ui.theme.VittaColors
import com.vitta.app.util.ConsistencyGrid
import com.vitta.app.util.LoadRpePoint
import com.vitta.app.util.ProgressCalculator
import com.vitta.app.util.VittaFormatters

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
    val sessions by repository.observeCompletedSessions().collectAsState(initial = emptyList())
    val sets by repository.observeCompletedSets().collectAsState(initial = emptyList())
    val cachedExercises by repository.observeAllCachedExercises().collectAsState(initial = emptyList())

    val consistency = remember(sessions, weeklyGoal) {
        ProgressCalculator.buildConsistencyGrid(sessions, weeklyGoal = weeklyGoal)
    }
    val notebooks = remember(sessions, sets, cachedExercises) {
        ProgressCalculator.buildExerciseNotebooks(sessions, sets, cachedExercises)
    }
    val gains = remember(sessions, sets, cachedExercises) {
        ProgressCalculator.buildExerciseGains(sessions, sets, cachedExercises)
    }

    var selectedExerciseId by remember { mutableStateOf<String?>(null) }
    val selectedNotebook = notebooks.firstOrNull { it.exerciseId == selectedExerciseId }
        ?: notebooks.firstOrNull()

    val chartPoints = remember(selectedNotebook) {
        selectedNotebook?.entries
            ?.sortedBy { it.startedAt }
            ?.map { entry ->
                LoadRpePoint(
                    sessionId = entry.sessionId,
                    dateLabel = entry.dateLabel,
                    loadKg = entry.maxLoadKg,
                    avgRpe = entry.avgRpe
                )
            }
            .orEmpty()
    }

    val positiveFg = if (isDarkTheme) VittaColors.PositiveDark else VittaColors.Positive

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TitleWithAvatar("Progresso", repository, onNavigateToProfile)

        if (notebooks.isEmpty()) {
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
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                items(notebooks, key = { it.exerciseId }) { notebook ->
                    val selected = notebook.exerciseId == selectedNotebook?.exerciseId
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) colorScheme.onSurface else colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) colorScheme.onSurface else colorScheme.outline
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { selectedExerciseId = notebook.exerciseId }
                    ) {
                        Text(
                            text = notebook.name,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (selected) colorScheme.surface else colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            if (selectedNotebook != null) {
                LoadRpeLineChart(
                    exerciseName = selectedNotebook.name,
                    points = chartPoints,
                    weightUnit = weightUnit,
                    accentColor = colorScheme.primary,
                    isDarkTheme = isDarkTheme
                )
            }
        }

        // Consistência (4 semanas) — card claro hairline
        ConsistencyCard(consistency = consistency)

        // Destaques de carga
        if (gains.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colorScheme.surface,
                border = BorderStroke(1.dp, colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = "Destaques de carga",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    gains.forEachIndexed { idx, gain ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = gain.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${VittaFormatters.formatLoadValue(gain.firstLoadKg, weightUnit)} → ${
                                        VittaFormatters.formatLoadWithUnit(gain.latestLoadKg, weightUnit)
                                    }",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                            val deltaLabel = VittaFormatters.formatDeltaWithUnit(gain.deltaKg, weightUnit)
                            val deltaColor = when {
                                gain.deltaKg > 0.01 -> positiveFg
                                gain.deltaKg < -0.01 -> colorScheme.error
                                else -> colorScheme.onSurfaceVariant
                            }
                            Text(
                                text = deltaLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = deltaColor
                            )
                        }
                        if (idx < gains.lastIndex) {
                            HorizontalDivider(
                                color = colorScheme.outline,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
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
