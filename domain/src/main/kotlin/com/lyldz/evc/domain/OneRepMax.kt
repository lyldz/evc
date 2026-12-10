package com.lyldz.evc.domain

import kotlin.math.pow

enum class Formula { RTS, EPLEY, BRZYCKI, LOMBARDI }

data class PercentRow(val percent: Int, val weight: Double)

data class PreviewRow(val reps: Int, val percent: Double)

private const val MAX_REPS = 30

/**
 * [reps] tekrarı [rpe] zorlukta kaldırılan ağırlığın 1RM'e oranı (0..1].
 * Formüller: astashov/liftosaur, src/models/weight.ts.
 */
fun rpeMultiplier(reps: Int, rpe: Double, formula: Formula): Double {
    val r = reps.coerceIn(1, MAX_REPS)
    val e = rpe.coerceAtMost(10.0)
    if (r == 1 && e == 10.0) return 1.0
    val repsToFailure = r + 10 - e
    return when (formula) {
        Formula.RTS -> rts(10 - e + (r - 1))
        Formula.EPLEY -> 1 / (1 + repsToFailure / 30)
        Formula.BRZYCKI -> (37 - repsToFailure.coerceAtMost(MAX_REPS.toDouble())) / 36
        Formula.LOMBARDI -> repsToFailure.pow(-0.1)
    }
}

/** openpowerlifting eğri uyumu; x >= 16 sonrası Epley uzantısı. */
private fun rts(x: Double): Double {
    if (x >= 16) return rtsFit(16.0) * (30 + 16 + 1) / (30 + x + 1)
    return rtsFit(x)
}

private fun rtsFit(x: Double): Double =
    if (x <= 2.92) (0.347619 * x * x - 4.60714 * x + 99.9667) / 100
    else (-2.64249 * x + 97.0955) / 100

fun estimateOneRepMax(weight: Double, reps: Int, rpe: Double, formula: Formula): Double =
    weight / rpeMultiplier(reps, rpe, formula)

/** Verilen 1RM için [reps] @ [rpe] hedef setinin yuvarlanmamış ağırlığı. */
fun targetWeight(oneRepMax: Double, reps: Int, rpe: Double, formula: Formula): Double =
    oneRepMax * rpeMultiplier(reps, rpe, formula)

/** Klasik RTS tablosu 1–12 tekrar ve RPE 6–10 aralığını kapsar. */
fun isOutsideRtsTable(reps: Int, rpe: Double): Boolean = reps > 12 || rpe < 6.0

fun percentTable(oneRepMax: Double, increment: Double): List<PercentRow> =
    (100 downTo 50 step 5).map { PercentRow(it, roundToIncrement(oneRepMax * it / 100, increment)) }

fun formulaPreview(formula: Formula): List<PreviewRow> =
    listOf(5, 10, 15).map { PreviewRow(it, rpeMultiplier(it, 10.0, formula) * 100) }
