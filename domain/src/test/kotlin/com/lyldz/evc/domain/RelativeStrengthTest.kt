package com.lyldz.evc.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RelativeStrengthTest {

    private val exact = 1e-9

    @Test
    fun `dogum yilindan yas hesaplanir ve sinirlar disi null`() {
        assertEquals(30, ageFromBirthYear(1996, 2026))
        assertEquals(10, ageFromBirthYear(2016, 2026))
        assertEquals(100, ageFromBirthYear(1926, 2026))
        assertNull(ageFromBirthYear(2017, 2026)) // 9 yaş
        assertNull(ageFromBirthYear(1925, 2026)) // 101 yaş
    }

    @Test
    fun `yas katsayisi aralik sinirlarinda dogru`() {
        assertNull(relativeStrengthAgeFactor(9))
        assertEquals(0.85, relativeStrengthAgeFactor(10)!!, exact)
        assertEquals(0.85, relativeStrengthAgeFactor(17)!!, exact)
        assertEquals(1.0, relativeStrengthAgeFactor(18)!!, exact)
        assertEquals(1.0, relativeStrengthAgeFactor(29)!!, exact)
        assertEquals(0.95, relativeStrengthAgeFactor(30)!!, exact)
        assertEquals(0.88, relativeStrengthAgeFactor(40)!!, exact)
        assertEquals(0.78, relativeStrengthAgeFactor(50)!!, exact)
        assertEquals(0.68, relativeStrengthAgeFactor(60)!!, exact)
        assertEquals(0.58, relativeStrengthAgeFactor(70)!!, exact)
        assertEquals(0.58, relativeStrengthAgeFactor(100)!!, exact)
    }

    @Test
    fun `gorece guc en iyi 1RM nin vucut agirligina oranidir`() {
        assertEquals(1.5, relativeStrength(120.0, 80.0)!!, exact)
        assertNull(relativeStrength(0.0, 80.0))
        assertNull(relativeStrength(-100.0, 80.0))
        assertNull(relativeStrength(Double.NaN, 80.0))
        assertNull(relativeStrength(120.0, 0.0))
        assertNull(relativeStrength(120.0, 10.0)) // alt sınır 20 kg
        assertNull(relativeStrength(120.0, 501.0)) // üst sınır 500 kg
    }

    @Test
    fun `yas duzeltmeli oran katsayiya bolunur`() {
        assertEquals(1.5, ageAdjustedRelativeStrength(1.5, 25)!!, exact)
        assertEquals(1.5 / 0.78, ageAdjustedRelativeStrength(1.5, 55)!!, exact)
        assertNull(ageAdjustedRelativeStrength(0.0, 25))
        assertNull(ageAdjustedRelativeStrength(1.5, 5))
    }
}
