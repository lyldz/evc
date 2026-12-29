package com.lyldz.evc.ui

import com.lyldz.evc.data.AppData
import com.lyldz.evc.domain.Formula
import com.lyldz.evc.domain.Lift
import com.lyldz.evc.domain.LiftRecord
import com.lyldz.evc.domain.MAX_WEIGHT
import com.lyldz.evc.domain.PercentRow
import com.lyldz.evc.domain.PlateCount
import com.lyldz.evc.domain.WarmupSet
import com.lyldz.evc.domain.WeightUnit
import com.lyldz.evc.domain.addPlate
import com.lyldz.evc.domain.clampToInventory
import com.lyldz.evc.domain.estimateOneRepMax
import com.lyldz.evc.domain.formatWeight
import com.lyldz.evc.domain.isOutsideRtsTable
import com.lyldz.evc.domain.parseWeight
import com.lyldz.evc.domain.percentTable
import com.lyldz.evc.domain.removePlate
import com.lyldz.evc.domain.roundToIncrement
import com.lyldz.evc.domain.targetWeight
import com.lyldz.evc.domain.totalWeight
import com.lyldz.evc.domain.warmupSets

// Ekranların gösterdiği değerler ve durum geçişleri; Android'den bağımsız, testli.

data class OneRepMaxView(
    val oneRepMax: Double?,
    /** Ekranda gösterilen, adıma yuvarlanmış tahmin. */
    val shownOneRepMax: Double?,
    /** Tahminin bara kurulabilen hali (Plaka sekmesine bu aktarılır). */
    val oneRepMaxLoad: Double?,
    val table: List<PercentRow>,
    val targetWeight: Double?,
    val outsideTable: Boolean,
    val targetOutsideTable: Boolean,
)

data class PlateView(
    val perSide: List<PlateCount>,
    val total: Double,
    val shortfall: Double,
    val belowBar: Boolean,
    val warmups: List<WarmupSet>,
)

private fun AppData.parsedWeight(): Double? = parseWeight(weight)?.takeIf { it > 0 }

fun oneRepMaxView(data: AppData): OneRepMaxView {
    val oneRepMax = data.parsedWeight()?.let { estimateOneRepMax(it, data.reps, data.rpe, data.formula) }
    val rts = data.formula == Formula.RTS
    fun loadable(weight: Double) = data.gym.active.load(weight, data.increment).total
    return OneRepMaxView(
        oneRepMax = oneRepMax,
        shownOneRepMax = oneRepMax?.let { roundToIncrement(it, data.increment) },
        oneRepMaxLoad = oneRepMax?.let(::loadable),
        table = oneRepMax?.let { percentTable(it, ::loadable) }.orEmpty(),
        targetWeight = oneRepMax?.let { loadable(targetWeight(it, data.targetReps, data.targetRpe, data.formula)) },
        outsideTable = rts && isOutsideRtsTable(data.reps, data.rpe),
        targetOutsideTable = rts && isOutsideRtsTable(data.targetReps, data.targetRpe),
    )
}

private fun AppData.reverseSide(): List<PlateCount> =
    clampToInventory(reverseSides[unit].orEmpty(), gym.active.plates)

fun plateView(data: AppData, forceWarmups: Boolean = false): PlateView {
    val setup = data.gym.active
    val emptyWeight = setup.barWeight + setup.clipWeight
    if (data.reverse) {
        val perSide = data.reverseSide()
        val total = totalWeight(setup.barWeight, setup.clipWeight, perSide)
        return PlateView(
            perSide = perSide,
            total = total,
            shortfall = 0.0,
            belowBar = false,
            warmups = if (forceWarmups && total > emptyWeight) {
                warmupSets(total, setup.barWeight, setup.clipWeight, setup.plates, data.increment)
            } else {
                emptyList()
            },
        )
    }
    val parsedTarget = parseWeight(data.plateTarget)
    val target = parsedTarget ?: 0.0
    val load = setup.load(target, data.increment)
    return PlateView(
        perSide = load.perSide,
        total = load.total,
        shortfall = load.shortfall,
        belowBar = parsedTarget == null || load.belowBar,
        warmups = if (target > emptyWeight) {
            warmupSets(target, setup.barWeight, setup.clipWeight, setup.plates, data.increment)
        } else {
            emptyList()
        },
    )
}

fun AppData.withWeight(text: String): AppData = copy(weights = weights + (unit to text))

fun AppData.withPlateTarget(text: String): AppData = copy(plateTargets = plateTargets + (unit to text))

/** Birim değişince eski birimin tersine modu yeni birime taşınmaz. */
fun AppData.withUnit(unit: WeightUnit): AppData =
    copy(gym = gym.switchUnit(unit), reverse = if (unit != this.unit) false else reverse)

fun AppData.withIncrement(increment: Double): AppData = copy(increments = increments + (unit to increment))

fun AppData.saveRecord(now: Long): AppData {
    val weight = parsedWeight() ?: return this
    val record = LiftRecord(now, weight, reps, rpe, unit, estimateOneRepMax(weight, reps, rpe, formula))
    return copy(history = history.add(lift, record))
}

/** Geçmiş ekranından ekleme ve düzenleme; e1RM her zaman Epley. */
fun AppData.saveSet(
    lift: Lift,
    id: Long,
    date: Long,
    weight: Double,
    reps: Int,
    rpe: Double,
    unit: WeightUnit,
): AppData {
    val oneRepMax = estimateOneRepMax(weight, reps, rpe, Formula.EPLEY)
    return copy(history = history.add(lift, LiftRecord(id, weight, reps, rpe, unit, oneRepMax, date)))
}

fun AppData.recall(record: LiftRecord): AppData =
    withUnit(record.unit).withWeight(formatWeight(record.weight)).copy(reps = record.reps, rpe = record.rpe)

fun AppData.sendToPlate(weight: Double): AppData {
    if (!weight.isFinite() || weight < 0.0 || weight > MAX_WEIGHT) return this
    return withPlateTarget(formatWeight(weight)).copy(reverse = false)
}

fun AppData.stepTarget(delta: Double): AppData {
    val next = ((parseWeight(plateTarget) ?: 0.0) + delta).coerceIn(0.0, MAX_WEIGHT)
    return withPlateTarget(formatWeight(next))
}

private fun AppData.withReverseSide(side: List<PlateCount>): AppData =
    copy(reverseSides = reverseSides + (unit to side))

/** Tersine mod, hedefin mevcut dizilimiyle başlar. */
fun AppData.enterReverse(): AppData =
    if (reverse) this else withReverseSide(plateView(this).perSide).copy(reverse = true)

fun AppData.addReversePlate(weight: Double): AppData =
    withReverseSide(addPlate(reverseSide(), weight, gym.active.plates))

fun AppData.removeReversePlate(weight: Double): AppData = withReverseSide(removePlate(reverseSide(), weight))

/** Bar çizimindeki plakaya dokunma: o çift iner, elle yükleme (Tersine) moduna geçilir. */
fun AppData.removeLoadedPlate(weight: Double): AppData = enterReverse().removeReversePlate(weight)

fun AppData.clearReverse(): AppData = withReverseSide(emptyList())

fun AppData.useReverseAsTarget(): AppData = sendToPlate(plateView(copy(reverse = true)).total)
