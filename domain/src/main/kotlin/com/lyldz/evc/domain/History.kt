package com.lyldz.evc.domain

enum class Lift(val title: String) { SQUAT("Squat"), BENCH("Bench"), DEADLIFT("Deadlift"), OHP("OHP") }

/** Kaydedilen set. [id] kaydın oluşturulduğu an; [date] setin yapıldığı an (epoch ms). */
data class LiftRecord(
    val id: Long,
    val weight: Double,
    val reps: Int,
    val rpe: Double,
    val unit: WeightUnit,
    val oneRepMax: Double,
    val date: Long = id,
)

private val NEWEST_FIRST = compareByDescending<LiftRecord> { it.date }.thenByDescending { it.id }

/** Tüm kayıt arşivi, hareket başına en yeni başta. */
data class History(val records: Map<Lift, List<LiftRecord>> = emptyMap()) {
    fun of(lift: Lift): List<LiftRecord> = records[lift].orEmpty()

    /** Tüm hareketler birlikte, en yeni başta. */
    fun entries(): List<Pair<Lift, LiftRecord>> =
        records.flatMap { (lift, list) -> list.map { lift to it } }
            .sortedWith { a, b -> NEWEST_FIRST.compare(a.second, b.second) }

    /** Ekler; aynı kimlik varsa (düzenleme, geri alma) hareketi değişse de yerine geçer. */
    fun add(lift: Lift, record: LiftRecord): History {
        val others = records.mapValues { (_, list) -> list.filterNot { it.id == record.id } }
            .filterValues { it.isNotEmpty() }
        return History(others + (lift to (others[lift].orEmpty() + record).sortedWith(NEWEST_FIRST)))
    }

    fun remove(lift: Lift, id: Long): History {
        val remaining = of(lift).filterNot { it.id == id }
        val updated = if (remaining.isEmpty()) records - lift else records + (lift to remaining)
        return History(updated)
    }
}
