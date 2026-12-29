package com.lyldz.evc.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
    fun `asiri uc yillarda int tasmasi olmadan null doner`() {
        assertNull(ageFromBirthYear(2147483600, -2147483600))
        assertNull(ageFromBirthYear(2147483638, Int.MIN_VALUE))
        assertNull(ageFromBirthYear(Int.MIN_VALUE, Int.MAX_VALUE))
        assertNull(ageFromBirthYear(Int.MAX_VALUE, -2147483639)) // Int wrap 10 sanilirdi
    }

    @Test
    fun `yas katsayisi aralik sinirlarinda ve ara yaslarda dogru`() {
        assertNull(relativeStrengthAgeFactor(9, Gender.MALE))
        assertEquals(0.50, relativeStrengthAgeFactor(10, Gender.MALE)!!, exact)
        assertEquals(0.88, relativeStrengthAgeFactor(17, Gender.MALE)!!, exact)
        assertEquals(1.0, relativeStrengthAgeFactor(18, Gender.MALE)!!, exact)
        assertEquals(1.0, relativeStrengthAgeFactor(29, Gender.FEMALE)!!, exact)
        assertEquals(0.97, relativeStrengthAgeFactor(30, Gender.MALE)!!, exact)
        assertEquals(0.88, relativeStrengthAgeFactor(40, Gender.MALE)!!, exact)
        assertEquals(0.83, relativeStrengthAgeFactor(45, Gender.MALE)!!, exact)
        assertEquals(0.818, relativeStrengthAgeFactor(46, Gender.MALE)!!, exact)
        assertEquals(0.85, relativeStrengthAgeFactor(45, Gender.FEMALE)!!, exact)
        assertEquals(0.84, relativeStrengthAgeFactor(46, Gender.FEMALE)!!, exact)
        assertEquals(0.785, relativeStrengthAgeFactor(50, null)!!, exact)
        assertEquals(0.235, relativeStrengthAgeFactor(100, null)!!, exact)
        assertNull(relativeStrengthAgeFactor(101, Gender.FEMALE))
        // 10-100 arası her yaş hesaplanabilmeli; özellikle 45 ve 46 boşluk olmamalı.
        for (age in MIN_AGE..MAX_AGE) {
            for (gender in listOf(Gender.MALE, Gender.FEMALE, null)) {
                val factor = relativeStrengthAgeFactor(age, gender)
                assertNotNull("yaş $age cinsiyet $gender", factor)
                assertEquals(true, factor!! > 0.0)
            }
        }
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
        assertEquals(1.5, ageAdjustedRelativeStrength(1.5, 25, Gender.MALE)!!, exact)
        assertEquals(1.5 / 0.818, ageAdjustedRelativeStrength(1.5, 46, Gender.MALE)!!, exact)
        assertEquals(1.5 / 0.785, ageAdjustedRelativeStrength(1.5, 50, null)!!, exact)
        assertNull(ageAdjustedRelativeStrength(0.0, 25, Gender.MALE))
        assertNull(ageAdjustedRelativeStrength(1.5, 5, Gender.MALE))
    }

    @Test
    fun `guc skalasi cinsiyet ve yasa gore seviye verir`() {
        // 46 yaş erkek 1.0× bench: yaş katsayısı 0.818 -> 1.222 -> Orta (>=1.00, <1.35).
        assertEquals(
            StrengthLevel.INTERMEDIATE,
            strengthLevel(1.0, StrengthLift.BENCH, 46, Gender.MALE),
        )
        // Aynı oran genç erkekte de Orta sınırında; 45-46 arasında seviye kaybolmaz.
        assertNotNull(strengthLevel(1.0, StrengthLift.BENCH, 45, Gender.MALE))
        // Kadın eşikleri farklı: 0.65× bench 46 yaşında Orta.
        assertEquals(
            StrengthLevel.INTERMEDIATE,
            strengthLevel(0.65, StrengthLift.BENCH, 46, Gender.FEMALE),
        )
        // 4.7× toplam 46 yaş erkekte yaş düzeltmesiyle İleri seviyeye geçer.
        assertEquals(
            StrengthLevel.ADVANCED,
            strengthLevel(4.7, StrengthLift.TOTAL, 46, Gender.MALE),
        )
        // İlk eşiğin altı en düşük seviye sayılır.
        assertEquals(
            StrengthLevel.BEGINNER,
            strengthLevel(0.1, StrengthLift.SQUAT, 25, Gender.MALE),
        )
        assertNull(strengthLevel(0.0, StrengthLift.BENCH, 25, Gender.MALE))
        assertNull(strengthLevel(1.0, StrengthLift.BENCH, 5, Gender.MALE))
    }

    @Test
    fun `hareketler guc skalasi hareketlerine eslenir`() {
        assertEquals(StrengthLift.BENCH, Lift.BENCH.toStrengthLift())
        assertEquals(StrengthLift.SQUAT, Lift.SQUAT.toStrengthLift())
        assertEquals(StrengthLift.DEADLIFT, Lift.DEADLIFT.toStrengthLift())
        assertNull(Lift.OHP.toStrengthLift())
    }
}
