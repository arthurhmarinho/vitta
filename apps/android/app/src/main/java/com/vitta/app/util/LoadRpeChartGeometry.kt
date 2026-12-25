package com.vitta.app.util

import com.vitta.app.data.local.WeightUnit
import kotlin.math.abs
import kotlin.math.floor

data class LoadRpePoint(
    val sessionId: String,
    val dateLabel: String,
    val loadKg: Double,
    val avgRpe: Double?
)

data class ChartCoordinate(
    val x: Float,
    val y: Float
)

data class ChartBounds(
    val minLoad: Double,
    val maxLoad: Double,
    val minRpe: Double = 6.0,
    val maxRpe: Double = 10.0
)

object LoadRpeChartGeometry {
    fun computeBounds(points: List<LoadRpePoint>, unit: WeightUnit = WeightUnit.KG): ChartBounds {
        if (points.isEmpty()) {
            return ChartBounds(minLoad = 0.0, maxLoad = 10.0)
        }
        val values = points.map { VittaFormatters.convertFromKg(it.loadKg, unit) }
        val rawMin = values.minOrNull() ?: 0.0
        val rawMax = values.maxOrNull() ?: 10.0
        val span = (rawMax - rawMin).coerceAtLeast(if (rawMax > 0) rawMax * 0.2 else 10.0)
        val padding = span * 0.18
        val minLoad = (rawMin - padding).coerceAtLeast(0.0)
        val maxLoad = rawMax + padding
        return ChartBounds(
            minLoad = minLoad,
            maxLoad = if (maxLoad <= minLoad) minLoad + 10.0 else maxLoad,
            // Mesma regra da web: PSE baixo não pode ser desenhado como 6.
            minRpe = minOf(6.0, points.mapNotNull { it.avgRpe }.minOfOrNull { floor(it / 2) * 2 } ?: 6.0),
            maxRpe = 10.0
        )
    }

    fun xForIndex(
        index: Int,
        total: Int,
        left: Float,
        right: Float
    ): Float {
        if (total <= 1) return (left + right) / 2f
        val fraction = index.coerceIn(0, total - 1).toFloat() / (total - 1).toFloat()
        return left + (right - left) * fraction
    }

    fun mapLoadCoordinates(
        points: List<LoadRpePoint>,
        unit: WeightUnit,
        left: Float,
        right: Float,
        top: Float,
        bottom: Float,
        bounds: ChartBounds = computeBounds(points, unit)
    ): List<ChartCoordinate> {
        if (points.isEmpty()) return emptyList()
        val range = (bounds.maxLoad - bounds.minLoad).coerceAtLeast(0.001)
        return points.mapIndexed { index, point ->
            val value = VittaFormatters.convertFromKg(point.loadKg, unit)
            val norm = ((value - bounds.minLoad) / range).toFloat().coerceIn(0f, 1f)
            ChartCoordinate(
                x = xForIndex(index, points.size, left, right),
                y = bottom - (bottom - top) * norm
            )
        }
    }

    fun mapRpeCoordinates(
        points: List<LoadRpePoint>,
        left: Float,
        right: Float,
        top: Float,
        bottom: Float,
        bounds: ChartBounds = computeBounds(points, WeightUnit.KG)
    ): List<Pair<Int, ChartCoordinate>> {
        if (points.isEmpty()) return emptyList()
        val range = (bounds.maxRpe - bounds.minRpe).coerceAtLeast(0.001)
        return points.mapIndexedNotNull { index, point ->
            val rpe = point.avgRpe ?: return@mapIndexedNotNull null
            val norm = ((rpe - bounds.minRpe) / range).toFloat().coerceIn(0f, 1f)
            index to ChartCoordinate(
                x = xForIndex(index, points.size, left, right),
                y = bottom - (bottom - top) * norm
            )
        }
    }

    fun findNearestIndex(touchX: Float, xPositions: List<Float>): Int {
        if (xPositions.isEmpty()) return -1
        var bestIndex = 0
        var bestDistance = abs(touchX - xPositions[0])
        for (i in 1 until xPositions.size) {
            val distance = abs(touchX - xPositions[i])
            if (distance < bestDistance) {
                bestDistance = distance
                bestIndex = i
            }
        }
        return bestIndex
    }

    fun computeTotalDeltaKg(points: List<LoadRpePoint>): Double {
        if (points.size < 2) return 0.0
        return points.last().loadKg - points.first().loadKg
    }

    fun computeStepDeltaKg(points: List<LoadRpePoint>, index: Int): Double? {
        if (index <= 0 || index >= points.size) return null
        return points[index].loadKg - points[index - 1].loadKg
    }
}
