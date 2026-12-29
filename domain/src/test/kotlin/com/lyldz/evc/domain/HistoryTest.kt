package com.lyldz.evc.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryTest {

    private fun record(id: Long) = LiftRecord(id, 100.0, 5, 8.0, WeightUnit.KG, 123.0)

    @Test
    fun `her hareket ayri tutulur ve en yeni basta gelir`() {
        val history = History().add(Lift.SQUAT, record(1)).add(Lift.SQUAT, record(2)).add(Lift.BENCH, record(3))
        assertEquals(listOf(2L, 1L), history.of(Lift.SQUAT).map { it.id })
        assertEquals(listOf(3L), history.of(Lift.BENCH).map { it.id })
        assertTrue(history.of(Lift.OHP).isEmpty())
    }

    @Test
    fun `arsivde sinir yoktur ve tarihe gore siralanir`() {
        val history = (1L..12L).fold(History()) { h, id -> h.add(Lift.DEADLIFT, record(id)) }
            .add(Lift.SQUAT, record(13).copy(date = 0)) // geçmiş tarihli giriş
        assertEquals(12, history.of(Lift.DEADLIFT).size)
        assertEquals((12L downTo 1L).toList() + 13L, history.entries().map { it.second.id })
    }

    @Test
    fun `duzenlenen kayit hareket degisse de tek kalir`() {
        val history = History().add(Lift.SQUAT, record(1)).add(Lift.BENCH, record(1).copy(weight = 80.0))
        assertTrue(history.of(Lift.SQUAT).isEmpty())
        assertEquals(80.0, history.of(Lift.BENCH).single().weight, 0.0)
    }

    @Test
    fun `silinen kayit geri alininca yerine doner`() {
        val history = (1L..3L).fold(History()) { h, id -> h.add(Lift.OHP, record(id)) }
        val removed = history.remove(Lift.OHP, 2)
        assertEquals(listOf(3L, 1L), removed.of(Lift.OHP).map { it.id })
        assertEquals(history, removed.add(Lift.OHP, record(2)))
    }

    @Test
    fun `bos hareket anahtari birakilmaz`() {
        val removed = History().add(Lift.SQUAT, record(1)).remove(Lift.SQUAT, 1)
        assertTrue(removed.records.isEmpty())

        val moved = History().add(Lift.SQUAT, record(1)).add(Lift.BENCH, record(1).copy(weight = 80.0))
        assertEquals(setOf(Lift.BENCH), moved.records.keys)
    }
}
