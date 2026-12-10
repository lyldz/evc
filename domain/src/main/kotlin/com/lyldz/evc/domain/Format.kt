package com.lyldz.evc.domain

import java.math.BigDecimal
import java.math.RoundingMode

/** Girişte kabul edilen en büyük ağırlık. */
const val MAX_WEIGHT = 2000.0

private val WEIGHT_PATTERN = Regex("""\d+([.,]\d*)?|[.,]\d+""")

/** Kullanıcı girişini ağırlığa çevirir; virgül ve nokta kabul edilir. */
fun parseWeight(text: String): Double? {
    val trimmed = text.trim()
    if (!WEIGHT_PATTERN.matches(trimmed)) return null
    return trimmed.replace(',', '.').toDoubleOrNull()?.takeIf { it <= MAX_WEIGHT }
}

/** Türkçe ondalık virgülüyle, sondaki sıfırlar atılmış. */
fun formatWeight(value: Double, decimals: Int = 3): String {
    val rounded = BigDecimal.valueOf(value).setScale(decimals, RoundingMode.HALF_UP)
    if (rounded.signum() == 0) return "0"
    return rounded.stripTrailingZeros().toPlainString().replace('.', ',')
}

val WeightUnit.label: String
    get() = when (this) {
        WeightUnit.KG -> "kg"
        WeightUnit.LB -> "lb"
    }

fun sideSummary(perSide: List<PlateCount>, unit: WeightUnit): String {
    if (perSide.isEmpty()) return "Tek Taraf: plaka yok"
    return "Tek Taraf: " + perSide.joinToString { "${it.count}× ${formatWeight(it.weight)} ${unit.label}" }
}
