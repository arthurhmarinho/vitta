package com.vitta.app.util

import com.vitta.app.data.local.WeightUnit
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object RpeScale {
    private val descriptions = mapOf(
        1 to "muito leve: esforço mínimo",
        2 to "leve: aquecimento tranquilo",
        3 to "leve+: poderia fazer muitas reps",
        4 to "moderado-: ritmo bem controlado",
        5 to "moderado: sobravam 5 reps",
        6 to "firme: sobravam 4 reps",
        7 to "difícil: sobravam 3 reps",
        8 to "bem difícil: sobravam 2 reps",
        9 to "quase máximo: sobrava 1 rep",
        10 to "máximo: sem reps na reserva"
    )

    fun labelFor(rpe: Int?): String {
        if (rpe == null || rpe !in 1..10) return "Selecione o esforço percebido"
        return "$rpe · ${descriptions[rpe]}"
    }

    fun shortDescription(rpe: Int): String = descriptions[rpe] ?: ""
}

object VittaFormatters {
    private val ptBr = Locale("pt", "BR")
    private val dayHeaderFormatter = DateTimeFormatter.ofPattern("EEE dd.MM", ptBr)

    fun convertFromKg(loadKg: Double, unit: WeightUnit = WeightUnit.KG): Double {
        return loadKg * unit.factorFromKg
    }

    fun convertToKg(value: Double, unit: WeightUnit = WeightUnit.KG): Double {
        return if (unit == WeightUnit.KG) value else value / unit.factorFromKg
    }

    fun formatLoadValue(loadKg: Double, unit: WeightUnit = WeightUnit.KG): String {
        val converted = convertFromKg(loadKg, unit)
        val rounded = (converted * 100.0).roundToLong() / 100.0
        return if (abs(rounded % 1.0) < 0.001) {
            rounded.toLong().toString()
        } else {
            String.format(ptBr, "%.1f", rounded).replace(".", ",")
        }
    }

    fun formatLoadKg(loadKg: Double): String = formatLoadValue(loadKg, WeightUnit.KG)

    fun formatLoadWithUnit(loadKg: Double, unit: WeightUnit = WeightUnit.KG): String {
        return "${formatLoadValue(loadKg, unit)} ${unit.label}"
    }

    fun formatDeltaWithUnit(deltaKg: Double, unit: WeightUnit = WeightUnit.KG): String {
        val prefix = if (deltaKg > 0.001) "+" else if (deltaKg < -0.001) "-" else ""
        return "$prefix${formatLoadWithUnit(abs(deltaKg), unit)}"
    }

    fun formatShortDate(date: LocalDate = LocalDate.now()): String {
        return date.format(dayHeaderFormatter).replace(".", "").let {
            val parts = it.split(" ")
            if (parts.size == 2 && parts[1].length == 4) {
                "${parts[0]} ${parts[1].substring(0, 2)}.${parts[1].substring(2, 4)}"
            } else {
                date.format(dayHeaderFormatter)
            }
        }
    }

    fun formatDurationMinutes(startedAtIso: String, completedAtIso: String?): Int {
        val start = parseInstant(startedAtIso) ?: return 0
        val end = parseInstant(completedAtIso) ?: return 0
        if (!end.isAfter(start)) return 0 // importado: não há duração
        return Duration.between(start, end).toMinutes().coerceAtLeast(1).toInt()
    }

    /** O app grava "Z" e o servidor "+00:00", que Instant.parse recusa em Androids antigos. */
    fun parseInstant(iso: String?): Instant? =
        iso?.let { runCatching { OffsetDateTime.parse(it).toInstant() }.getOrNull() }

    fun startOfLast7DaysIso(now: Instant = Instant.now()): String {
        return now.minus(Duration.ofDays(7)).toString()
    }

    fun startOfCurrentWeekIso(
        now: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val monday = now.with(DayOfWeek.MONDAY)
        return monday.atStartOfDay(zoneId).toInstant().toString()
    }
}
