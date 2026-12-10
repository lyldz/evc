package com.lyldz.evc.domain

import kotlin.math.floor
import kotlin.math.roundToLong

/** Envanterdeki bir plaka: ağırlık ve eldeki çift sayısı. */
data class Plate(val weight: Double, val pairs: Int)

/** Barın tek tarafındaki plaka ve adedi. */
data class PlateCount(val weight: Double, val count: Int)

/**
 * @property perSide tek tarafa takılacak plakalar, ağırdan hafife
 * @property total bar + klips + iki tarafın plakaları
 * @property shortfall hedefe ulaşmak için eksik kalan toplam ağırlık
 * @property belowBar hedef, boş bar + klipsten hafif
 */
data class PlateLoad(
    val perSide: List<PlateCount>,
    val total: Double,
    val shortfall: Double,
    val belowBar: Boolean,
)

data class WarmupSet(val percent: Int, val target: Double, val load: PlateLoad)

/** Ondalık hatasından kaçmak için hesap tam sayı gram (binde bir birim) ile yapılır. */
private const val SCALE = 1000

private fun Double.toUnits(): Long = (this * SCALE).roundToLong()

/**
 * Hedefi aşmadan hedefe en yakın dizilimi bulur. Eşit toplamlar arasında ağır plakalar
 * önceliklidir; açgözlü seçim tam sonuç veriyorsa sonuç onunla aynıdır, tıkanıyorsa
 * (ör. 20+? yerine 15+15) geri döner. Liftosaur gibi hep aşağı yuvarlar.
 *
 * [clip] iki klipsin toplam ağırlığıdır. [step] verilirse toplam onun katı olur; hiçbir
 * kat kurulamıyorsa adım yok sayılır.
 */
fun calculateLoad(
    target: Double,
    bar: Double,
    clip: Double,
    inventory: List<Plate>,
    step: Double? = null,
): PlateLoad {
    val empty = bar + clip
    if (target.toUnits() < empty.toUnits()) return PlateLoad(emptyList(), empty, 0.0, belowBar = true)

    val stepUnits = step?.toUnits()?.takeIf { it > 0 }
    val perSide = bestSide(floor((target - empty) / 2 * SCALE + 1e-6).toLong(), inventory) { side ->
        stepUnits == null || (empty.toUnits() + 2 * side) % stepUnits == 0L
    }
    val total = totalWeight(bar, clip, perSide)
    val shortfall = (target.toUnits() - total.toUnits()).coerceAtLeast(0).toDouble() / SCALE
    return PlateLoad(perSide, total, shortfall, belowBar = false)
}

private fun bestSide(limit: Long, inventory: List<Plate>, fits: (Long) -> Boolean): List<PlateCount> {
    val plates = inventory
        .filter { it.pairs > 0 && it.weight.toUnits() > 0 }
        .sortedByDescending { it.weight }
    if (plates.isEmpty()) return emptyList()

    val unit = plates.map { it.weight.toUnits() }.reduce(::gcd)
    val everything = plates.sumOf { it.weight.toUnits() * it.pairs }
    val size = (minOf(limit, everything) / unit).toInt()
    val widths = plates.map { (it.weight.toUnits() / unit).toInt() }

    // reachable[i][s]: i ve sonrasındaki plakalarla tam s elde edilebilir mi?
    val reachable = Array(plates.size + 1) { BooleanArray(size + 1) }
    reachable[plates.size][0] = true
    for (i in plates.indices.reversed()) {
        val width = widths[i]
        val rest = reachable[i + 1]
        val nearest = IntArray(size + 1)
        for (s in 0..size) {
            nearest[s] = when {
                rest[s] -> s
                s >= width -> nearest[s - width]
                else -> -1
            }
            reachable[i][s] = nearest[s] >= 0 && (s - nearest[s]) / width <= plates[i].pairs
        }
    }

    var remaining = (size downTo 0).firstOrNull { reachable[0][it] && fits(it * unit) }
        ?: (size downTo 0).first { reachable[0][it] }
    return buildList {
        plates.forEachIndexed { i, plate ->
            val count = (minOf(plate.pairs, remaining / widths[i]) downTo 0)
                .first { reachable[i + 1][remaining - it * widths[i]] }
            if (count > 0) add(PlateCount(plate.weight, count))
            remaining -= count * widths[i]
        }
    }
}

private fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)

/** Tersine mod: takılı plakalardan toplam ağırlık. */
fun totalWeight(bar: Double, clip: Double, perSide: List<PlateCount>): Double {
    val side = perSide.sumOf { it.weight.toUnits() * it.count }
    return (bar.toUnits() + clip.toUnits() + 2 * side).toDouble() / SCALE
}

/** Envanterde boşta çift varsa tek tarafa bir plaka ekler. */
fun addPlate(perSide: List<PlateCount>, weight: Double, inventory: List<Plate>): List<PlateCount> {
    val available = inventory.firstOrNull { it.weight == weight }?.pairs ?: 0
    val loaded = perSide.firstOrNull { it.weight == weight }?.count ?: 0
    if (loaded >= available) return perSide
    return (perSide.filterNot { it.weight == weight } + PlateCount(weight, loaded + 1))
        .sortedByDescending { it.weight }
}

fun removePlate(perSide: List<PlateCount>, weight: Double): List<PlateCount> =
    perSide.mapNotNull {
        when {
            it.weight != weight -> it
            it.count > 1 -> it.copy(count = it.count - 1)
            else -> null
        }
    }

/** Çalışma ağırlığının %40 / %60 / %80'i; boş barın altına inmez. */
fun warmupSets(
    working: Double,
    bar: Double,
    clip: Double,
    inventory: List<Plate>,
    step: Double,
): List<WarmupSet> = listOf(40, 60, 80).map { percent ->
    val target = (working * percent / 100).coerceAtLeast(bar + clip)
    val load = calculateLoad(target, bar, clip, inventory, step)
    WarmupSet(percent, load.total, load)
}

/** Envanter küçülünce tersine moddaki takılı plakaları eldeki çift sayısına indirir. */
fun clampToInventory(perSide: List<PlateCount>, inventory: List<Plate>): List<PlateCount> =
    perSide.mapNotNull { loaded ->
        val available = inventory.firstOrNull { it.weight == loaded.weight }?.pairs ?: 0
        val count = minOf(loaded.count, available)
        if (count > 0) loaded.copy(count = count) else null
    }
