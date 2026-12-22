package com.vitta.app.util

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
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

    fun formatLoadKg(loadKg: Double): String {
        val rounded = (loadKg * 100.0).roundToLong() / 100.0
        return if (abs(rounded % 1.0) < 0.001) {
            rounded.toLong().toString()
        } else {
            String.format(ptBr, "%.1f", rounded).replace(".", ",")
        }
    }

    fun formatLoadWithUnit(loadKg: Double): String = "${formatLoadKg(loadKg)} kg"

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
        if (completedAtIso.isNullOrBlank()) return 0
        return runCatching {
            val start = Instant.parse(startedAtIso)
            val end = Instant.parse(completedAtIso)
            val minutes = Duration.between(start, end).toMinutes()
            minutes.coerceAtLeast(1).toInt()
        }.getOrDefault(0)
    }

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
