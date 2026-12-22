package com.lyldz.evc.domain

/** Profil alanlarının kabul edilen sınırları. */
const val MIN_AGE = 10
const val MAX_AGE = 100
const val MIN_BODY_WEIGHT_KG = 20.0
const val MAX_BODY_WEIGHT_KG = 500.0

const val MIN_BIRTH_YEAR = 1900
const val MAX_BIRTH_YEAR = 2100

/** Doğum yılından yaş; makul aralık dışındaysa null. */
fun ageFromBirthYear(birthYear: Int, currentYear: Int): Int? =
    (currentYear - birthYear).takeIf { it in MIN_AGE..MAX_AGE }

/**
 * Görece güç yaş katsayısı: 18-29 yaş referans alınır.
 * Katsayı yalnızca tahmini karşılaştırma içindir, resmi bir standart değildir.
 */
fun relativeStrengthAgeFactor(age: Int): Double? = when (age) {
    !in MIN_AGE..MAX_AGE -> null
    in 10..17 -> 0.85
    in 18..29 -> 1.0
    in 30..39 -> 0.95
    in 40..49 -> 0.88
    in 50..59 -> 0.78
    in 60..69 -> 0.68
    else -> 0.58
}

/** En iyi 1RM'nin vücut ağırlığına oranı (vücut ağırlığı başına kat). */
fun relativeStrength(oneRepMaxKg: Double, bodyWeightKg: Double): Double? {
    if (!oneRepMaxKg.isFinite() || oneRepMaxKg <= 0) return null
    if (!bodyWeightKg.isFinite() || bodyWeightKg !in MIN_BODY_WEIGHT_KG..MAX_BODY_WEIGHT_KG) return null
    return oneRepMaxKg / bodyWeightKg
}

/** Yaşa göre düzeltilmiş görece güç oranı. */
fun ageAdjustedRelativeStrength(ratio: Double, age: Int): Double? {
    if (!ratio.isFinite() || ratio <= 0) return null
    val factor = relativeStrengthAgeFactor(age) ?: return null
    return ratio / factor
}
