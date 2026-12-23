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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vitta.app.data.local.SyncStatus
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.ui.components.DiscardWorkoutButton
import com.vitta.app.util.SealGeometry
import com.vitta.app.util.SealShareHelper
import com.vitta.app.util.SealSpec
import com.vitta.app.util.VittaFormatters
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WorkoutCompleteScreen(
    repository: WorkoutRepository,
    sessionId: String,
    onDone: () -> Unit,
    doneLabel: String = "Voltar ao início",
    fromHistory: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var canDiscard by remember { mutableStateOf(false) }
    var workoutTitle by remember { mutableStateOf("Treino concluído") }
    var durationMinutes by remember { mutableIntStateOf(0) }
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
            canDiscard = fromHistory && summary.sets.isEmpty() && syncStatus != SyncStatus.SYNCED
        }
    }

    val sealSpec = remember(sessionId, sets) {
        SealGeometry.generate(sessionId = sessionId, loadsKg = sets.map { it.loadKg })
    }
    val bgColor = Color(sealSpec.palette.backgroundHex)
    val textColor = Color(sealSpec.palette.textHex)
    val accentTextColor = Color(sealSpec.palette.accentTextHex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = workoutTitle.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = accentTextColor
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Esse é só seu.",
                style = MaterialTheme.typography.displaySmall,
                color = textColor,
                textAlign = TextAlign.Center
            )
        }

        WorkoutSealCanvas(
            spec = sealSpec,
            modifier = Modifier.size(260.dp)
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = textColor.copy(alpha = 0.14f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${sets.size} série${if (sets.size == 1) "" else "s"}" +
                            if (durationMinutes > 0) " · $durationMinutes min" else "",
                        style = MaterialTheme.typography.titleLarge,
                        color = textColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (syncStatus == SyncStatus.SYNCED) {
                            "Sincronizado"
                        } else {
                            "Salvo offline — sincroniza ao reconectar"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = accentTextColor,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            OutlinedButton(
                onClick = {
                    SealShareHelper.shareSeal(
                        context = context,
                        sessionId = sessionId,
                        spec = sealSpec,
                        workoutTitle = workoutTitle,
                        setsCount = sets.size,
                        durationMinutes = durationMinutes
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = textColor
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = "Compartilhar selo",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onDone,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(sealSpec.palette.coreHex),
                    contentColor = if (sealSpec.palette.coreHex == 0xFFD7FF3E) {
                        Color(0xFF14110F)
                    } else {
                        Color(0xFFF4EFE6)
                    }
                )
            ) {
                Text(
                    text = doneLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            if (canDiscard) {
                DiscardWorkoutButton(
                    onDiscard = {
                        scope.launch {
                            repository.discardSession(sessionId)
                            onDone()
                        }
                    },
                    color = textColor
                )
            }
        }
    }
}

@Composable
private fun WorkoutSealCanvas(
    spec: SealSpec,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxRadius = size.minDimension / 2f - 14f

        drawCircle(
            color = Color(spec.palette.ringHex).copy(alpha = 0.14f),
            radius = maxRadius,
            center = center
        )

        spec.strokes.forEach { stroke ->
            val start = Offset(
                x = center.x + (maxRadius * stroke.innerRadiusRatio * cos(stroke.angleRadians)).toFloat(),
                y = center.y + (maxRadius * stroke.innerRadiusRatio * sin(stroke.angleRadians)).toFloat()
            )
            val end = Offset(
                x = center.x + (maxRadius * stroke.outerRadiusRatio * cos(stroke.angleRadians)).toFloat(),
                y = center.y + (maxRadius * stroke.outerRadiusRatio * sin(stroke.angleRadians)).toFloat()
            )
            drawLine(
                color = Color(spec.palette.strokeHex),
                start = start,
                end = end,
                strokeWidth = 11f * stroke.strokeWidthFactor,
                cap = StrokeCap.Round
            )
        }

        drawCircle(
            color = Color(spec.palette.coreHex),
            radius = maxRadius * 0.19f,
            center = center
        )
    }
}
