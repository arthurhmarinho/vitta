package com.vitta.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vitta.app.data.local.LocalSetEntity
import com.vitta.app.data.local.SyncStatus
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.ui.theme.VittaColors
import com.vitta.app.util.VittaFormatters
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WorkoutCompleteScreen(
    repository: WorkoutRepository,
    sessionId: String,
    onDone: () -> Unit
) {
    var workoutTitle by remember { mutableStateOf("Treino concluído") }
    var durationMinutes by remember { mutableStateOf(0) }
    var syncStatus by remember { mutableStateOf(SyncStatus.PENDING) }
    val sets by repository.observeSetsForSession(sessionId).collectAsState(initial = emptyList())
    val pendingCount by repository.observePendingCount().collectAsState(initial = 1)

    LaunchedEffect(sessionId, pendingCount) {
        val summary = repository.getSessionSummary(sessionId)
        if (summary != null) {
            workoutTitle = summary.session.title
            durationMinutes = VittaFormatters.formatDurationMinutes(
                summary.session.startedAt,
                summary.session.completedAt
            )
            syncStatus = summary.session.syncStatus
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VittaColors.Blue)
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = workoutTitle.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = VittaColors.Volt
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Esse é só seu.",
                style = MaterialTheme.typography.displaySmall,
                color = VittaColors.Paper,
                textAlign = TextAlign.Center
            )
        }

        // Selo radial generativo em Compose Canvas
        WorkoutSealCanvas(
            sets = sets,
            modifier = Modifier.size(260.dp)
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = VittaColors.Paper.copy(alpha = 0.14f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${sets.size} série${if (sets.size == 1) "" else "s"} · ${durationMinutes} min",
                        style = MaterialTheme.typography.titleLarge,
                        color = VittaColors.Paper
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (syncStatus == SyncStatus.SYNCED) {
                            "Sincronizado"
                        } else {
                            "Salvo offline — sincroniza ao reconectar"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = VittaColors.Volt,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onDone,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VittaColors.Volt,
                    contentColor = VittaColors.Ink
                )
            ) {
                Text(
                    text = "Voltar ao início",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun WorkoutSealCanvas(
    sets: List<LocalSetEntity>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxRadius = size.minDimension / 2f - 14f
        val innerRadius = maxRadius * 0.24f

        val count = sets.size.coerceAtLeast(1)
        val maxLoad = sets.maxOfOrNull { it.loadKg }?.takeIf { it > 0.0 } ?: 1.0

        drawCircle(
            color = VittaColors.Paper.copy(alpha = 0.14f),
            radius = maxRadius,
            center = center
        )

        if (sets.isNotEmpty()) {
            val angleStep = (2.0 * Math.PI) / count
            sets.forEachIndexed { index, set ->
                val angle = -Math.PI / 2.0 + index * angleStep
                val ratio = (set.loadKg / maxLoad).toFloat().coerceIn(0.25f, 1.0f)
                val length = (maxRadius - innerRadius) * ratio
                val start = Offset(
                    x = center.x + (innerRadius * cos(angle)).toFloat(),
                    y = center.y + (innerRadius * sin(angle)).toFloat()
                )
                val end = Offset(
                    x = center.x + ((innerRadius + length) * cos(angle)).toFloat(),
                    y = center.y + ((innerRadius + length) * sin(angle)).toFloat()
                )
                drawLine(
                    color = VittaColors.Volt,
                    start = start,
                    end = end,
                    strokeWidth = if (count > 24) 6f else 10f,
                    cap = StrokeCap.Round
                )
            }
        }

        drawCircle(
            color = VittaColors.Orange,
            radius = innerRadius * 0.8f,
            center = center
        )
    }
}
