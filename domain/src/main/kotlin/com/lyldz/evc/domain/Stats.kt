package com.lyldz.evc.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.TemporalAdjusters

private const val KG_PER_LB = 0.45359237

fun convertWeight(weight: Double, from: WeightUnit, to: WeightUnit): Double = when {
    from == to -> weight
    from == WeightUnit.LB -> weight * KG_PER_LB
    else -> weight / KG_PER_LB
}

fun dayOf(timestamp: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()

/** [timestamp]'in saatini koruyup gününü tarih seçicinin verdiği (UTC gece yarısı) güne taşır. */
fun withDay(timestamp: Long, pickedUtcMillis: Long, zone: ZoneId): Long =
    Instant.ofEpochMilli(timestamp).atZone(zone)
        .with(dayOf(pickedUtcMillis, ZoneOffset.UTC))
        .toInstant().toEpochMilli()

data class DayBest(val day: LocalDate, val oneRepMax: Double)

/** Gün başına en iyi e1RM, eskiden yeniye; [unit] birimine çevrilmiş. */
fun oneRepMaxSeries(records: List<LiftRecord>, unit: WeightUnit, zone: ZoneId): List<DayBest> =
    records.groupBy { dayOf(it.date, zone) }
        .map { (day, list) -> DayBest(day, list.maxOf { convertWeight(it.oneRepMax, it.unit, unit) }) }
        .sortedBy { it.day }

data class PersonalBests(val oneRepMax: LiftRecord, val heaviest: LiftRecord)

fun personalBests(records: List<LiftRecord>): PersonalBests? {
    if (records.isEmpty()) return null
    fun kg(weight: Double, unit: WeightUnit) = convertWeight(weight, unit, WeightUnit.KG)
    return PersonalBests(
        oneRepMax = records.maxBy { kg(it.oneRepMax, it.unit) },
        heaviest = records.maxWith(compareBy<LiftRecord> { kg(it.weight, it.unit) }.thenBy { it.reps }),
    )
}

data class WeekVolume(val weekStart: LocalDate, val volume: Double)

/** Son [weeks] haftanın (pazartesi başlar) toplam hacmi: ağırlık × tekrar. Eskiden yeniye. */
fun weeklyVolume(
    records: List<LiftRecord>,
    unit: WeightUnit,
    today: LocalDate,
    zone: ZoneId,
    weeks: Int = 8,
): List<WeekVolume> {
    fun monday(day: LocalDate) = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val byWeek = records.groupBy { monday(dayOf(it.date, zone)) }
    return (weeks - 1 downTo 0).map { back ->
        val start = monday(today).minusWeeks(back.toLong())
        WeekVolume(start, byWeek[start].orEmpty().sumOf { convertWeight(it.weight, it.unit, unit) * it.reps })
    }
}
