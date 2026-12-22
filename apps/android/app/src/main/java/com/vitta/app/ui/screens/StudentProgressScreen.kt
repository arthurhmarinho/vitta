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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.ui.theme.VittaColors
import com.vitta.app.util.ConsistencyGrid
import com.vitta.app.util.ExerciseGain
import com.vitta.app.util.ProgressCalculator
import com.vitta.app.util.VittaFormatters

@Composable
fun StudentProgressScreen(
    repository: WorkoutRepository,
    modifier: Modifier = Modifier
) {
    val sessions by repository.observeCompletedSessions().collectAsState(initial = emptyList())
    val sets by repository.observeCompletedSets().collectAsState(initial = emptyList())
    val cachedExercises by repository.observeAllCachedExercises().collectAsState(initial = emptyList())

    val consistency = remember(sessions) {
        ProgressCalculator.buildConsistencyGrid(sessions, weeklyGoal = 4)
    }
    val gains = remember(sessions, sets, cachedExercises) {
        ProgressCalculator.buildExerciseGains(sessions, sets, cachedExercises)
    }
    val highlight = gains.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VittaColors.Paper)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            text = "Você está\nmais forte.",
            style = MaterialTheme.typography.displaySmall,
            color = VittaColors.Ink
        )
        Spacer(modifier = Modifier.height(18.dp))

        if (highlight == null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = VittaColors.SurfaceCard,
                border = BorderStroke(1.dp, VittaColors.MonoMuted)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        text = "Evolução em construção",
                        style = MaterialTheme.typography.titleMedium,
                        color = VittaColors.Ink
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Registre seus treinos no app para acompanhar comparativos de carga e consistência offline.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VittaColors.MutedText
                    )
                }
            }
        } else {
            HighlightGainCard(gain = highlight)
            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = VittaColors.SurfaceCard,
                border = BorderStroke(1.dp, VittaColors.MonoMuted)
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    gains.forEachIndexed { idx, gain ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = gain.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = VittaColors.Ink
                                )
                                Text(
                                    text = "${VittaFormatters.formatLoadWithUnit(gain.firstLoadKg)} → ${VittaFormatters.formatLoadWithUnit(gain.latestLoadKg)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VittaColors.MutedText
                                )
                            }
                            val deltaLabel = when {
                                gain.deltaKg > 0 -> "▲ ${VittaFormatters.formatLoadWithUnit(gain.deltaKg)}"
                                gain.deltaKg < 0 -> "▼ ${VittaFormatters.formatLoadWithUnit(-gain.deltaKg)}"
                                else -> "0 kg"
                            }
                            Text(
                                text = deltaLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (gain.deltaKg > 0) VittaColors.Orange else VittaColors.MutedText
                            )
                        }
                        if (idx < gains.lastIndex) {
                            HorizontalDivider(
                                color = VittaColors.MonoMuted.copy(alpha = 0.6f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        ConsistencyDarkCard(consistency = consistency)
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun HighlightGainCard(gain: ExerciseGain) {
    val maxLoad = maxOf(gain.firstLoadKg, gain.latestLoadKg, 1.0)
    val beforeFraction = (gain.firstLoadKg / maxLoad).toFloat().coerceIn(0.18f, 1f)
    val nowFraction = (gain.latestLoadKg / maxLoad).toFloat().coerceIn(0.18f, 1f)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = VittaColors.SurfaceCard,
        border = BorderStroke(1.dp, VittaColors.MonoMuted)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = gain.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = VittaColors.Ink
                )
                if (gain.deltaKg > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = VittaColors.Volt
                    ) {
                        Text(
                            text = "+${VittaFormatters.formatLoadWithUnit(gain.deltaKg)}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = VittaColors.Ink,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            BarComparisonRow(
                label = "ANTES",
                value = VittaFormatters.formatLoadWithUnit(gain.firstLoadKg),
                fraction = beforeFraction,
                barColor = VittaColors.MonoMuted
            )
            Spacer(modifier = Modifier.height(10.dp))
            BarComparisonRow(
                label = "AGORA",
                value = VittaFormatters.formatLoadWithUnit(gain.latestLoadKg),
                fraction = nowFraction,
                barColor = VittaColors.Orange
            )
        }
    }
}

@Composable
private fun BarComparisonRow(
    label: String,
    value: String,
    fraction: Float,
    barColor: androidx.compose.ui.graphics.Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = VittaColors.MutedText
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = VittaColors.Ink
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(VittaColors.Paper)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(12.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun ConsistencyDarkCard(consistency: ConsistencyGrid) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = VittaColors.Ink
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Consistência",
                    style = MaterialTheme.typography.titleMedium,
                    color = VittaColors.Paper
                )
                Text(
                    text = "${consistency.completedSessions} de ${consistency.targetSessions} treinos em 4 sem",
                    style = MaterialTheme.typography.labelMedium,
                    color = VittaColors.Volt
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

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
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(
                                        if (day.done) VittaColors.Volt
                                        else VittaColors.Paper.copy(alpha = 0.14f)
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}
