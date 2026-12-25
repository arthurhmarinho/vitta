package com.vitta.app

import com.vitta.app.data.local.WeightUnit
import com.vitta.app.util.RpeScale
import com.vitta.app.util.VittaFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class RpeScaleTest {
    @Test
    fun `labelFor returns description for all values 1 to 10`() {
        for (rpe in 1..10) {
            val label = RpeScale.labelFor(rpe)
            assertTrue("Expected '$rpe · ' prefix in '$label'", label.startsWith("$rpe · "))
            assertTrue(RpeScale.shortDescription(rpe).isNotBlank())
        }
    }

    @Test
    fun `labelFor returns fallback for null or out of range`() {
        val expected = "Selecione o esforço percebido"
        assertEquals(expected, RpeScale.labelFor(null))
        assertEquals(expected, RpeScale.labelFor(0))
        assertEquals(expected, RpeScale.labelFor(11))
    }

    @Test
    fun `formatLoadKg handles integers and decimals in pt-BR`() {
        assertEquals("40", VittaFormatters.formatLoadKg(40.0))
        assertEquals("42,5", VittaFormatters.formatLoadKg(42.5))
        assertEquals("0", VittaFormatters.formatLoadKg(0.0))
        assertEquals("100 kg", VittaFormatters.formatLoadWithUnit(100.0))
    }

    @Test
    fun `formato de carga guarda 2 casas em kg e 1 em lb`() {
        assertEquals("81,25", VittaFormatters.formatLoadKg(81.25))
        assertEquals("45", VittaFormatters.formatLoadValue(20.41, WeightUnit.LB))
        assertEquals("2204,6", VittaFormatters.formatLoadValue(1000.0, WeightUnit.LB))
    }

    @Test
    fun `formatPct e formatRpe`() {
        assertEquals("+12,5%", VittaFormatters.formatPct(12.5))
        assertEquals("-3%", VittaFormatters.formatPct(-3.0))
        assertEquals("0%", VittaFormatters.formatPct(0.0))
        assertEquals("0%", VittaFormatters.formatPct(-0.04))
        assertEquals("—", VittaFormatters.formatPct(null))
        assertEquals("7,0", VittaFormatters.formatRpe(7.0))
        assertEquals("—", VittaFormatters.formatRpe(null))
    }

    @Test
    fun `formatDay mostra o ano so quando nao e o atual`() {
        val today = LocalDate.of(2026, 12, 25)
        fun day(iso: String) = VittaFormatters.formatDay(iso, today, ZoneId.of("America/Sao_Paulo"))
        assertEquals("23.12", day("2026-12-23T12:00:00Z"))
        assertEquals("09.12", day("2026-12-10T00:30:00+00:00"))
        assertEquals("23.12.25", day("2025-12-23T12:00:00Z"))
        assertEquals("nada", day("nada"))
    }

    @Test
    fun `parseLoadInput devolve kg ou null`() {
        fun kg(text: String) = VittaFormatters.parseLoadInput(text, WeightUnit.KG)
        assertEquals(81.25, kg("81,25")!!, 0.0001)
        assertEquals(81.25, kg("81.25")!!, 0.0001)
        assertEquals(40.0, kg("40,")!!, 0.0001)
        assertEquals(1000.0, kg("1000")!!, 0.0001)
        listOf("", ",", "abc", "1.000", "-5", "1000,01").forEach { assertNull(it, kg(it)) }
        assertEquals(999.99, VittaFormatters.parseLoadInput("2204,6", WeightUnit.LB)!!, 0.01)
        assertNull(VittaFormatters.parseLoadInput("2204,7", WeightUnit.LB))
    }

    @Test
    fun `formatDurationMinutes computes elapsed minutes with minimum of 1`() {
        assertEquals(
            45,
            VittaFormatters.formatDurationMinutes(
                "2026-12-21T10:00:00Z",
                "2026-12-21T10:45:00Z"
            )
        )
        assertEquals(
            1,
            VittaFormatters.formatDurationMinutes(
                "2026-12-21T10:00:00Z",
                "2026-12-21T10:00:20Z"
            )
        )
        assertEquals(0, VittaFormatters.formatDurationMinutes("2026-12-21T10:00:00Z", null))
        assertEquals(
            0,
            VittaFormatters.formatDurationMinutes("2026-12-21T12:00:00Z", "2026-12-21T12:00:00+00:00")
        )
        assertEquals(
            30,
            VittaFormatters.formatDurationMinutes(
                "2026-12-21T10:00:00.123456+00:00",
                "2026-12-21T10:30:00.123456+00:00"
            )
        )
        assertEquals(0, VittaFormatters.formatDurationMinutes("x", "2026-12-21T10:00:00Z"))
    }
}
