package com.lyldz.evc.domain

/** kg -> en kalın (25 kg) plakaya göre kalınlık; ara ağırlıklar doğrusal hesaplanır. */
private val THICKNESS = listOf(
    0.0 to 0.22, 0.5 to 0.26, 1.0 to 0.32, 2.0 to 0.38, 2.5 to 0.43,
    5.0 to 0.50, 10.0 to 0.62, 15.0 to 0.76, 20.0 to 0.88, 25.0 to 1.0,
)

/** Çizimdeki göreli plaka kalınlığı (0..1]; ağır plaka daha kalındır. */
fun plateThickness(weight: Double, unit: WeightUnit): Float {
    val kg = convertWeight(weight, unit, WeightUnit.KG).coerceIn(0.0, THICKNESS.last().first)
    val (low, high) = THICKNESS.zipWithNext().first { (_, high) -> kg <= high.first }
    return (low.second + (high.second - low.second) * (kg - low.first) / (high.first - low.first)).toFloat()
}
