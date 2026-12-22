package com.vitta.app.ui.components

import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vitta.app.data.local.WeightUnit
import com.vitta.app.ui.theme.VittaColors
import com.vitta.app.util.LoadRpeChartGeometry
import com.vitta.app.util.LoadRpePoint
import com.vitta.app.util.VittaFormatters
import kotlin.math.roundToInt

@Composable
fun LoadRpeLineChart(
    exerciseName: String,
    points: List<LoadRpePoint>,
    weightUnit: WeightUnit,
    accentColor: Color,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    var showRpe by remember { mutableStateOf(true) }
    var selectedIndex by remember(exerciseName, points.size) {
        mutableIntStateOf((points.size - 1).coerceAtLeast(0))
    }

    LaunchedEffect(points.size) {
        if (selectedIndex >= points.size) {
            selectedIndex = (points.size - 1).coerceAtLeast(0)
        }
    }

    val safeIndex = selectedIndex.coerceIn(0, (points.size - 1).coerceAtLeast(0))
    val selectedPoint = points.getOrNull(safeIndex)
    val firstLoadKg = points.firstOrNull()?.loadKg ?: 0.0
    val latestLoadKg = points.lastOrNull()?.loadKg ?: 0.0
    val totalDeltaKg = LoadRpeChartGeometry.computeTotalDeltaKg(points)
    val stepDeltaKg = LoadRpeChartGeometry.computeStepDeltaKg(points, safeIndex)

    val hasRpeData = remember(points) { points.any { it.avgRpe != null } }
    val positiveFg = if (isDarkTheme) VittaColors.PositiveDark else VittaColors.Positive
    val positiveBg = if (isDarkTheme) VittaColors.PositiveBgDark else VittaColors.PositiveBgLight

    val density = LocalDensity.current
    val labelTextSizePx = with(density) { 10.sp.toPx() }
    val leftPaddingPx = with(density) { 42.dp.toPx() }
    val rightPaddingPx = with(density) { 28.dp.toPx() }
    val topPaddingPx = with(density) { 14.dp.toPx() }
    val bottomPaddingPx = with(density) { 24.dp.toPx() }

    val lineColor = colorScheme.onSurface
    val gridColor = colorScheme.outline
    val labelColorArgb = colorScheme.onSurfaceVariant.toArgb()

    Surface(
        modifier = modifier.fillMaxWidth(),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exerciseName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (points.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val rangeText = if (points.size >= 2) {
                                "${VittaFormatters.formatLoadValue(firstLoadKg, weightUnit)} → ${
                                    VittaFormatters.formatLoadWithUnit(latestLoadKg, weightUnit)
                                }"
                            } else {
                                VittaFormatters.formatLoadWithUnit(latestLoadKg, weightUnit)
                            }
                            Text(
                                text = rangeText,
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onSurfaceVariant
                            )
                            if (points.size >= 2 && kotlin.math.abs(totalDeltaKg) > 0.01) {
                                val deltaColor = if (totalDeltaKg > 0) positiveFg else colorScheme.error
                                val deltaBg = if (totalDeltaKg > 0) positiveBg else colorScheme.error.copy(alpha = 0.12f)
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = deltaBg
                                ) {
                                    Text(
                                        text = VittaFormatters.formatDeltaWithUnit(totalDeltaKg, weightUnit),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = deltaColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (hasRpeData) {
                    Spacer(modifier = Modifier.size(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (showRpe) accentColor.copy(alpha = 0.14f) else colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (showRpe) accentColor.copy(alpha = 0.5f) else colorScheme.outline
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { showRpe = !showRpe }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (showRpe) accentColor else colorScheme.onSurfaceVariant)
                            )
                            Text(
                                text = "PSE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (showRpe) accentColor else colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (points.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sem registros suficientes para traçar a curva.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val bounds = remember(points, weightUnit) {
                    LoadRpeChartGeometry.computeBounds(points, weightUnit)
                }
                val leftPaint = remember(labelColorArgb, labelTextSizePx) {
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = labelColorArgb
                        textSize = labelTextSizePx
                        textAlign = Paint.Align.RIGHT
                        typeface = android.graphics.Typeface.MONOSPACE
                    }
                }
                val rightPaint = remember(labelColorArgb, labelTextSizePx) {
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = labelColorArgb
                        textSize = labelTextSizePx
                        textAlign = Paint.Align.LEFT
                        typeface = android.graphics.Typeface.MONOSPACE
                    }
                }
                val xPaint = remember(labelColorArgb, labelTextSizePx) {
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = labelColorArgb
                        textSize = labelTextSizePx
                        textAlign = Paint.Align.CENTER
                        typeface = android.graphics.Typeface.MONOSPACE
                    }
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                val right = size.width - rightPaddingPx
                                val xPositions = points.indices.map { idx ->
                                    LoadRpeChartGeometry.xForIndex(idx, points.size, leftPaddingPx, right)
                                }
                                val nearest = LoadRpeChartGeometry.findNearestIndex(offset.x, xPositions)
                                if (nearest >= 0) selectedIndex = nearest
                            }
                        }
                        .pointerInput(points) {
                            detectHorizontalDragGestures { change, _ ->
                                val right = size.width - rightPaddingPx
                                val xPositions = points.indices.map { idx ->
                                    LoadRpeChartGeometry.xForIndex(idx, points.size, leftPaddingPx, right)
                                }
                                val nearest = LoadRpeChartGeometry.findNearestIndex(change.position.x, xPositions)
                                if (nearest >= 0) selectedIndex = nearest
                            }
                        }
                ) {
                    val left = leftPaddingPx
                    val right = size.width - rightPaddingPx
                    val top = topPaddingPx
                    val bottom = size.height - bottomPaddingPx
                    val chartHeight = (bottom - top).coerceAtLeast(1f)

                    val loadCoords = LoadRpeChartGeometry.mapLoadCoordinates(
                        points = points,
                        unit = weightUnit,
                        left = left,
                        right = right,
                        top = top,
                        bottom = bottom,
                        bounds = bounds
                    )
                    val rpeCoords = if (showRpe && hasRpeData) {
                        LoadRpeChartGeometry.mapRpeCoordinates(
                            points = points,
                            left = left,
                            right = right,
                            top = top,
                            bottom = bottom,
                            bounds = bounds
                        )
                    } else {
                        emptyList()
                    }

                    // 3 horizontal gridlines + Y labels
                    val gridSteps = listOf(0f, 0.5f, 1f)
                    gridSteps.forEach { frac ->
                        val y = bottom - chartHeight * frac
                        drawLine(
                            color = gridColor,
                            start = Offset(left, y),
                            end = Offset(right, y),
                            strokeWidth = 1.dp.toPx()
                        )
                        val loadVal = bounds.minLoad + (bounds.maxLoad - bounds.minLoad) * frac
                        val loadLabel = if (loadVal % 1.0 == 0.0) {
                            loadVal.roundToInt().toString()
                        } else {
                            String.format(java.util.Locale("pt", "BR"), "%.0f", loadVal)
                        }
                        drawContext.canvas.nativeCanvas.drawText(
                            loadLabel,
                            left - 6.dp.toPx(),
                            y + labelTextSizePx * 0.35f,
                            leftPaint
                        )
                        if (showRpe && hasRpeData) {
                            val rpeVal = (bounds.minRpe + (bounds.maxRpe - bounds.minRpe) * frac).roundToInt()
                            drawContext.canvas.nativeCanvas.drawText(
                                rpeVal.toString(),
                                right + 6.dp.toPx(),
                                y + labelTextSizePx * 0.35f,
                                rightPaint
                            )
                        }
                    }

                    // X-axis date labels (at most 5 evenly spaced)
                    val labelIndices = when {
                        points.size <= 5 -> points.indices.toList()
                        else -> listOf(
                            0,
                            (points.size - 1) / 3,
                            ((points.size - 1) * 2) / 3,
                            points.size - 1
                        ).distinct()
                    }
                    labelIndices.forEach { idx ->
                        val x = loadCoords[idx].x
                        drawContext.canvas.nativeCanvas.drawText(
                            points[idx].dateLabel,
                            x,
                            size.height - 4.dp.toPx(),
                            xPaint
                        )
                    }

                    // Selected vertical dashed guide line
                    if (safeIndex in loadCoords.indices) {
                        val guideX = loadCoords[safeIndex].x
                        drawLine(
                            color = accentColor.copy(alpha = 0.45f),
                            start = Offset(guideX, top),
                            end = Offset(guideX, bottom),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                        )
                    }

                    // Load area fill
                    if (loadCoords.size >= 2) {
                        val areaPath = Path().apply {
                            moveTo(loadCoords.first().x, bottom)
                            loadCoords.forEach { lineTo(it.x, it.y) }
                            lineTo(loadCoords.last().x, bottom)
                            close()
                        }
                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    lineColor.copy(alpha = 0.09f),
                                    Color.Transparent
                                ),
                                startY = top,
                                endY = bottom
                            )
                        )
                    }

                    // Load continuous line
                    if (loadCoords.size >= 2) {
                        val loadPath = Path().apply {
                            moveTo(loadCoords.first().x, loadCoords.first().y)
                            loadCoords.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(
                            path = loadPath,
                            color = lineColor,
                            style = Stroke(
                                width = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // RPE dashed line
                    if (showRpe && rpeCoords.size >= 2) {
                        val rpePath = Path().apply {
                            moveTo(rpeCoords.first().second.x, rpeCoords.first().second.y)
                            rpeCoords.drop(1).forEach { (_, coord) -> lineTo(coord.x, coord.y) }
                        }
                        drawPath(
                            path = rpePath,
                            color = accentColor,
                            style = Stroke(
                                width = 1.8.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                            )
                        )
                    }

                    // RPE dots
                    if (showRpe) {
                        rpeCoords.forEach { (idx, coord) ->
                            val isSelected = idx == safeIndex
                            drawCircle(
                                color = accentColor,
                                radius = if (isSelected) 4.5.dp.toPx() else 2.8.dp.toPx(),
                                center = Offset(coord.x, coord.y)
                            )
                        }
                    }

                    // Load dots
                    loadCoords.forEachIndexed { idx, coord ->
                        val isSelected = idx == safeIndex
                        if (isSelected) {
                            drawCircle(
                                color = colorScheme.surface,
                                radius = 7.dp.toPx(),
                                center = Offset(coord.x, coord.y)
                            )
                            drawCircle(
                                color = accentColor,
                                radius = 5.dp.toPx(),
                                center = Offset(coord.x, coord.y)
                            )
                        } else {
                            drawCircle(
                                color = lineColor,
                                radius = 3.dp.toPx(),
                                center = Offset(coord.x, coord.y)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Readout bar
                if (selectedPoint != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    ) {
                        val deltaPart = stepDeltaKg?.takeIf { kotlin.math.abs(it) > 0.01 }?.let {
                            " (${VittaFormatters.formatDeltaWithUnit(it, weightUnit)})"
                        }.orEmpty()
                        val rpePart = selectedPoint.avgRpe?.let {
                            " · PSE ${VittaFormatters.formatLoadKg(it)}"
                        }.orEmpty()
                        Text(
                            text = "${selectedPoint.dateLabel} · ${
                                VittaFormatters.formatLoadWithUnit(selectedPoint.loadKg, weightUnit)
                            }$deltaPart$rpePart",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
