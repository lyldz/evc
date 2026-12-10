package com.lyldz.evc.domain

import kotlin.math.floor

val ROUNDING_INCREMENTS: List<Double> = listOf(1.25, 2.5, 5.0)

fun defaultIncrement(unit: WeightUnit): Double = when (unit) {
    WeightUnit.KG -> 2.5
    WeightUnit.LB -> 5.0
}

/** En yakın [increment] katı; tam ortadaki değer yukarı gider. */
fun roundToIncrement(weight: Double, increment: Double): Double {
    require(increment > 0) { "Yuvarlama adımı pozitif olmalı: $increment" }
    return floor(weight / increment + 0.5 + 1e-9) * increment
}
