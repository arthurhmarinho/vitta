package com.vitta.app.util

import kotlin.math.abs

data class SealPalette(
    val backgroundHex: Long,
    val ringHex: Long,
    val strokeHex: Long,
    val coreHex: Long,
    val textHex: Long,
    val accentTextHex: Long
)

data class SealStroke(
    val angleRadians: Double,
    val innerRadiusRatio: Float,
    val outerRadiusRatio: Float,
    val strokeWidthFactor: Float
)

data class SealSpec(
    val palette: SealPalette,
    val strokes: List<SealStroke>
)

object SealGeometry {
    private val palettes = listOf(
        SealPalette(
            backgroundHex = 0xFF2B3BFF,
            ringHex = 0xFFF4EFE6,
            strokeHex = 0xFFD7FF3E,
            coreHex = 0xFFFF4D1F,
            textHex = 0xFFF4EFE6,
            accentTextHex = 0xFFD7FF3E
        ),
        SealPalette(
            backgroundHex = 0xFF14110F,
            ringHex = 0xFFF4EFE6,
            strokeHex = 0xFFFF4D1F,
            coreHex = 0xFFD7FF3E,
            textHex = 0xFFF4EFE6,
            accentTextHex = 0xFFD7FF3E
        ),
        SealPalette(
            backgroundHex = 0xFFFF4D1F,
            ringHex = 0xFFF4EFE6,
            strokeHex = 0xFF14110F,
            coreHex = 0xFFD7FF3E,
            textHex = 0xFFF4EFE6,
            accentTextHex = 0xFF14110F
        )
    )

    private fun seedFrom(sessionId: String): Long {
        var hash = 1125899906842597L
        for (ch in sessionId) {
            hash = 31L * hash + ch.code.toLong()
        }
        return abs(hash)
    }

    fun generate(sessionId: String, loadsKg: List<Double>): SealSpec {
        val seed = seedFrom(sessionId)
        val palette = palettes[(seed % palettes.size).toInt()]

        if (loadsKg.isEmpty()) {
            return SealSpec(palette = palette, strokes = emptyList())
        }

        val count = loadsKg.size
        val maxLoad = loadsKg.maxOrNull()?.takeIf { it > 0.0 } ?: 1.0
        val angleStep = (2.0 * Math.PI) / count
        val startOffset = ((seed % 360L) * Math.PI) / 180.0
        val baseInner = 0.24f
        val strokeWidthFactor = when {
            count > 24 -> 0.55f
            count > 12 -> 0.8f
            else -> 1.0f
        }

        val strokes = loadsKg.mapIndexed { index, load ->
            val sanitizedLoad = if (load.isFinite() && load > 0.0) load else 0.0
            val loadRatio = (sanitizedLoad / maxLoad).toFloat().coerceIn(0.22f, 1.0f)
            val jitter = (((seed / (index + 1L)) + index * 17L) % 9L - 4L) * 0.008
            val angle = -Math.PI / 2.0 + startOffset + index * angleStep + jitter
            val outer = (baseInner + (1.0f - baseInner) * loadRatio).coerceIn(baseInner + 0.14f, 1.0f)
            SealStroke(
                angleRadians = angle,
                innerRadiusRatio = baseInner,
                outerRadiusRatio = outer,
                strokeWidthFactor = strokeWidthFactor
            )
        }

        return SealSpec(palette = palette, strokes = strokes)
    }
}
