package com.lyldz.evc.data

import com.lyldz.evc.domain.Formula
import com.lyldz.evc.domain.Gender
import com.lyldz.evc.domain.Gym
import com.lyldz.evc.domain.History
import com.lyldz.evc.domain.Lift
import com.lyldz.evc.domain.PlateCount
import com.lyldz.evc.domain.Update
import com.lyldz.evc.domain.WeightUnit
import com.lyldz.evc.domain.defaultIncrement

enum class EffortMode { RPE, RIR }

private val DEFAULT_WEIGHTS = mapOf(WeightUnit.KG to "100", WeightUnit.LB to "225")

val REPS_RANGE = 1..15

/**
 * Kalıcı uygulama durumu. Girişler metin olarak ve birim başına ayrı tutulur;
 * kg/lb geçişi sayıları dönüştürmez, o birimdeki son girişe döner.
 */
data class AppData(
    val gym: Gym = Gym.default(),
    val history: History = History(),
    val formula: Formula = Formula.EPLEY,
    val effortMode: EffortMode = EffortMode.RPE,
    val increments: Map<WeightUnit, Double> = WeightUnit.entries.associateWith(::defaultIncrement),
    val lift: Lift = Lift.SQUAT,
    val weights: Map<WeightUnit, String> = DEFAULT_WEIGHTS,
    val reps: Int = 5,
    val rpe: Double = 8.0,
    val targetReps: Int = 3,
    val targetRpe: Double = 8.0,
    val plateTargets: Map<WeightUnit, String> = DEFAULT_WEIGHTS,
    /** Görece güç hesabı için profil bilgileri (kg, doğum yılı ve cinsiyet). */
    val bodyWeightKg: Double? = null,
    val birthYear: Int? = null,
    val gender: Gender? = null,
    val reverse: Boolean = false,
    val reverseSides: Map<WeightUnit, List<PlateCount>> = emptyMap(),
    val updateCheck: Boolean = true,
    val lastUpdateCheck: Long = 0,
    val latestUpdate: Update? = null,
    val notifiedVersion: String = "",
) {
    val unit: WeightUnit get() = gym.unit
    val increment: Double get() = stepFor(unit)
    fun stepFor(unit: WeightUnit): Double = increments[unit] ?: defaultIncrement(unit)
    val weight: String get() = weights[unit].orEmpty()
    val plateTarget: String get() = plateTargets[unit].orEmpty()
}
