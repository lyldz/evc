package com.lyldz.evc.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlateThicknessTest {

    @Test
    fun `kalinlik agirlikla kesin azalir`() {
        val values = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 2.0, 1.0, 0.5).map { plateThickness(it, WeightUnit.KG) }
        assertTrue(values.zipWithNext().all { (heavier, lighter) -> heavier > lighter })
        assertEquals(1f, values.first(), 0f)
    }

    @Test
    fun `sinir disi ve lb degerleri araliga oturur`() {
        assertEquals(1f, plateThickness(50.0, WeightUnit.KG), 0f)
        assertTrue(plateThickness(45.0, WeightUnit.LB) in 0.88f..1f)
        assertTrue(plateThickness(0.25, WeightUnit.KG) > 0f)
    }
}
