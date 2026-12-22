package com.vitta.app

import com.vitta.app.util.SealGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SealGeometryTest {
    @Test
    fun generate_isDeterministicForSameSessionIdAndLoads() {
        val first = SealGeometry.generate("session-abc-123", listOf(40.0, 50.0, 60.0))
        val second = SealGeometry.generate("session-abc-123", listOf(40.0, 50.0, 60.0))
        assertEquals(first, second)
    }

    @Test
    fun generate_producesOneStrokePerSetAndHandlesEdgeCounts() {
        val empty = SealGeometry.generate("s-0", emptyList())
        assertEquals(0, empty.strokes.size)

        val single = SealGeometry.generate("s-1", listOf(0.0))
        assertEquals(1, single.strokes.size)
        assertTrue(single.strokes.first().outerRadiusRatio > single.strokes.first().innerRadiusRatio)

        val manyLoads = List(36) { idx -> (idx + 1) * 2.5 }
        val many = SealGeometry.generate("s-36", manyLoads)
        assertEquals(36, many.strokes.size)
        assertTrue(
            many.strokes.all { stroke ->
                stroke.innerRadiusRatio in 0.1f..0.9f &&
                    stroke.outerRadiusRatio in stroke.innerRadiusRatio..1.0f &&
                    stroke.angleRadians.isFinite()
            }
        )
    }
}
