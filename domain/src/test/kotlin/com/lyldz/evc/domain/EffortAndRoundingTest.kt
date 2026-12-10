package com.lyldz.evc.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class EffortAndRoundingTest {

    private val exact = 1e-9

    @Test
    fun `RIR 10 eksi RPE dir ve geri cevrilir`() {
        assertEquals(2.5, rirFromRpe(7.5), exact)
        assertEquals(7.5, rpeFromRir(2.5), exact)
    }

    @Test
    fun `arayuz RPE adimlari 5 ten 10 a yarimsar gider`() {
        assertEquals(11, RPE_STEPS.size)
        assertEquals(5.0, RPE_STEPS.first(), exact)
        assertEquals(5.5, RPE_STEPS[1], exact)
        assertEquals(10.0, RPE_STEPS.last(), exact)
    }

    @Test
    fun `en yakin adima yuvarlar`() {
        assertEquals(101.25, roundToIncrement(101.0, 1.25), exact)
        assertEquals(100.0, roundToIncrement(101.2, 2.5), exact)
        assertEquals(105.0, roundToIncrement(103.0, 5.0), exact)
    }

    @Test
    fun `tam ortadaki deger yukari yuvarlanir`() {
        assertEquals(102.5, roundToIncrement(101.25, 2.5), exact)
    }

    @Test
    fun `kg adimlari yarimsar varsayilan 1, lb varsayilan 5`() {
        assertEquals(1.0, defaultIncrement(WeightUnit.KG), exact)
        assertEquals(5.0, defaultIncrement(WeightUnit.LB), exact)
        assertEquals(listOf(0.5, 1.0, 1.5, 2.0, 2.5), roundingSteps(WeightUnit.KG))
        assertEquals(listOf(1.25, 2.5, 5.0), roundingSteps(WeightUnit.LB))
    }
}
