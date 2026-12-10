package com.lyldz.evc.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class StatsTest {

    private val zone = ZoneOffset.UTC

    private fun at(day: String) = LocalDate.parse(day).atTime(12, 0).toInstant(zone).toEpochMilli()

    private fun record(day: String, weight: Double, reps: Int, e1rm: Double, unit: WeightUnit = WeightUnit.KG) =
        LiftRecord(at(day), weight, reps, 8.0, unit, e1rm)

    @Test
    fun `gun basina en iyi e1RM eskiden yeniye`() {
        val series = oneRepMaxSeries(
            listOf(record("2026-12-09", 100.0, 5, 120.0), record("2026-12-01", 90.0, 5, 105.0), record("2026-12-09", 110.0, 1, 115.0)),
            WeightUnit.KG,
            zone,
        )
        assertEquals(listOf(105.0, 120.0), series.map { it.oneRepMax })
    }

    @Test
    fun `rekorlar birim farkini hesaba katar`() {
        val heavyKg = record("2026-12-01", 150.0, 1, 150.0)
        val lb = record("2026-12-02", 300.0, 8, 380.0, WeightUnit.LB) // 136 kg x 8, e1RM 172 kg
        val bests = personalBests(listOf(heavyKg, lb))!!
        assertEquals(lb, bests.oneRepMax)
        assertEquals(heavyKg, bests.heaviest)
        assertNull(personalBests(emptyList()))
    }

    @Test
    fun `haftalik hacim pazartesiden baslar bos haftalar sifirdir`() {
        val volume = weeklyVolume(
            listOf(record("2026-12-07", 100.0, 5, 0.0), record("2026-12-10", 50.0, 10, 0.0), record("2026-11-29", 60.0, 2, 0.0)),
            WeightUnit.KG,
            today = LocalDate.parse("2026-12-10"),
            zone = zone,
            weeks = 3,
        )
        assertEquals(listOf("2026-11-23", "2026-11-30", "2026-12-07"), volume.map { it.weekStart.toString() })
        assertEquals(listOf(120.0, 0.0, 1000.0), volume.map { it.volume })
    }

    @Test
    fun `tarih secince saat korunur gun degisir`() {
        val picked = LocalDate.parse("2026-12-01").atStartOfDay().toInstant(zone).toEpochMilli()
        assertEquals(at("2026-12-01"), withDay(at("2026-12-10"), picked, zone))
    }
}
