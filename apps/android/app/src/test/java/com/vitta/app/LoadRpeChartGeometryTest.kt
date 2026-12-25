package com.vitta.app

import com.vitta.app.data.local.WeightUnit
import com.vitta.app.util.LoadRpeChartGeometry
import com.vitta.app.util.LoadRpePoint
import com.vitta.app.util.VittaFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LoadRpeChartGeometryTest {

    private val samplePoints = listOf(
        LoadRpePoint("s1", "01.12", 80.0, 7.5),
        LoadRpePoint("s2", "08.12", 85.0, 8.0),
        LoadRpePoint("s3", "15.12", 90.0, 8.5)
    )

    @Test
    fun `computeBounds respects weight unit conversion`() {
        val kgBounds = LoadRpeChartGeometry.computeBounds(samplePoints, WeightUnit.KG)
        val lbBounds = LoadRpeChartGeometry.computeBounds(samplePoints, WeightUnit.LB)

        assertTrue(kgBounds.minLoad < 80.0)
        assertTrue(kgBounds.maxLoad > 90.0)
        assertTrue(lbBounds.minLoad > kgBounds.maxLoad)
        assertEquals(6.0, kgBounds.minRpe, 0.001)
        assertEquals(10.0, kgBounds.maxRpe, 0.001)
    }

    @Test
    fun `piso do PSE segue o menor valor`() {
        fun floorFor(rpe: Double?) =
            LoadRpeChartGeometry.computeBounds(listOf(LoadRpePoint("s", "01.12", 60.0, rpe))).minRpe
        assertEquals(6.0, floorFor(null), 0.0)
        assertEquals(6.0, floorFor(8.0), 0.0)
        assertEquals(4.0, floorFor(5.0), 0.0)
        assertEquals(4.0, floorFor(4.0), 0.0)
        assertEquals(2.0, floorFor(3.5), 0.0)
    }

    @Test
    fun `mapLoadCoordinates places higher loads closer to top`() {
        val coords = LoadRpeChartGeometry.mapLoadCoordinates(
            points = samplePoints,
            unit = WeightUnit.KG,
            left = 0f,
            right = 200f,
            top = 10f,
            bottom = 110f
        )

        assertEquals(3, coords.size)
        assertEquals(0f, coords[0].x, 0.01f)
        assertEquals(100f, coords[1].x, 0.01f)
        assertEquals(200f, coords[2].x, 0.01f)
        assertTrue(coords[2].y < coords[1].y)
        assertTrue(coords[1].y < coords[0].y)
    }

    @Test
    fun `mapRpeCoordinates skips null RPE points`() {
        val mixed = listOf(
            LoadRpePoint("s1", "01.12", 60.0, 7.0),
            LoadRpePoint("s2", "08.12", 62.5, null),
            LoadRpePoint("s3", "15.12", 65.0, 9.0)
        )
        val mapped = LoadRpeChartGeometry.mapRpeCoordinates(
            points = mixed,
            left = 0f,
            right = 100f,
            top = 0f,
            bottom = 100f
        )

        assertEquals(2, mapped.size)
        assertEquals(0, mapped[0].first)
        assertEquals(2, mapped[1].first)
        assertTrue(mapped[1].second.y < mapped[0].second.y)
    }

    @Test
    fun `xForIndex centers single point`() {
        assertEquals(50f, LoadRpeChartGeometry.xForIndex(0, 1, 0f, 100f), 0.01f)
    }

    @Test
    fun `findNearestIndex picks closest horizontal coordinate`() {
        val xs = listOf(0f, 50f, 100f, 150f)
        assertEquals(0, LoadRpeChartGeometry.findNearestIndex(-10f, xs))
        assertEquals(1, LoadRpeChartGeometry.findNearestIndex(62f, xs))
        assertEquals(2, LoadRpeChartGeometry.findNearestIndex(98f, xs))
        assertEquals(3, LoadRpeChartGeometry.findNearestIndex(220f, xs))
        assertEquals(-1, LoadRpeChartGeometry.findNearestIndex(10f, emptyList()))
    }

    @Test
    fun `delta calculations return expected values`() {
        assertEquals(10.0, LoadRpeChartGeometry.computeTotalDeltaKg(samplePoints), 0.001)
        assertNull(LoadRpeChartGeometry.computeStepDeltaKg(samplePoints, 0))
        assertEquals(5.0, LoadRpeChartGeometry.computeStepDeltaKg(samplePoints, 1)!!, 0.001)
        assertEquals(0.0, LoadRpeChartGeometry.computeTotalDeltaKg(samplePoints.take(1)), 0.001)
    }

    @Test
    fun `formatLoadWithUnit and convertToKg round-trip cleanly`() {
        assertEquals("80 kg", VittaFormatters.formatLoadWithUnit(80.0, WeightUnit.KG))
        assertEquals("176,4 lb", VittaFormatters.formatLoadWithUnit(80.0, WeightUnit.LB))
        assertEquals("+5 kg", VittaFormatters.formatDeltaWithUnit(5.0, WeightUnit.KG))
        assertEquals("-2,5 kg", VittaFormatters.formatDeltaWithUnit(-2.5, WeightUnit.KG))
        assertEquals(80.0, VittaFormatters.convertToKg(VittaFormatters.convertFromKg(80.0, WeightUnit.LB), WeightUnit.LB), 0.001)
    }
}
