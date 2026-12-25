package com.vitta.app.util

import com.vitta.app.data.local.WeightUnit
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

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

/** Faixas que a API aceita numa série. */
object SetLimits {
    const val MAX_LOAD_KG = 1000.0
    const val MAX_REPS = 200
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
        // Em lb, 1 casa: 45 lb voltaria do banco (2 casas em kg) como 45,01.
        val decimals = if (unit == WeightUnit.KG) 2 else 1
        return convertFromKg(loadKg, unit).toBigDecimal()
            .setScale(decimals, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
            .replace('.', ',')
    }

    private val loadInput = Regex("""[0-9]+([.,][0-9]{0,2})?|[.,][0-9]{1,2}""")

    /** Texto digitado na unidade da pessoa → kg; null se vazio, inválido ou acima do limite. */
    fun parseLoadInput(text: String, unit: WeightUnit): Double? {
        if (!loadInput.matches(text)) return null
        val kg = convertToKg(text.replace(',', '.').toDouble(), unit)
        return kg.takeIf { it <= SetLimits.MAX_LOAD_KG }
    }

    fun formatLoadKg(loadKg: Double): String = formatLoadValue(loadKg, WeightUnit.KG)

    fun formatLoadWithUnit(loadKg: Double, unit: WeightUnit = WeightUnit.KG): String {
        return "${formatLoadValue(loadKg, unit)} ${unit.label}"
    }

    fun formatDeltaWithUnit(deltaKg: Double, unit: WeightUnit = WeightUnit.KG): String {
        val prefix = if (deltaKg > 0.001) "+" else if (deltaKg < -0.001) "-" else ""
        return "$prefix${formatLoadWithUnit(abs(deltaKg), unit)}"
    }

    /** "+12,5%", "-3%", "0%" ou "—". */
    fun formatPct(value: Double?): String {
        if (value == null) return "—"
        val digits = DecimalFormat("#,##0.#", DecimalFormatSymbols(ptBr))
            .apply { roundingMode = RoundingMode.HALF_UP }
            .format(abs(value))
        val sign = if (digits == "0") "" else if (value > 0) "+" else "-"
        return "$sign$digits%"
    }

    /** PSE com 1 casa; nulo = "—". */
    fun formatRpe(value: Double?): String = if (value == null) "—" else String.format(ptBr, "%.1f", value)

    /** "23.12" no fuso do aparelho; com o ano ("23.12.25") quando não é o atual. */
    fun formatDay(
        iso: String,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val date = parseInstant(iso)?.atZone(zoneId)?.toLocalDate() ?: return iso.take(10)
        val pattern = if (date.year == today.year) "dd.MM" else "dd.MM.yy"
        return date.format(DateTimeFormatter.ofPattern(pattern, ptBr))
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
