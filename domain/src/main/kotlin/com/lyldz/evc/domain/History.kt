package com.lyldz.evc.domain

enum class Lift(val title: String) { SQUAT("Squat"), BENCH("Bench"), DEADLIFT("Deadlift"), OHP("OHP") }

/** Hızlı kayıt. [id] kaydın alındığı an (epoch ms); hem kimlik hem tarih. */
data class LiftRecord(
    val id: Long,
    val weight: Double,
    val reps: Int,
    val rpe: Double,
    val unit: WeightUnit,
    val oneRepMax: Double,
)

private const val HISTORY_LIMIT = 10

/** Hareket başına son [HISTORY_LIMIT] kayıt, en yeni başta. */
data class History(val records: Map<Lift, List<LiftRecord>> = emptyMap()) {
    fun of(lift: Lift): List<LiftRecord> = records[lift].orEmpty()

    /** Silinen bir kaydı geri almak için de kullanılır; sıra tarihe göre korunur. */
    fun add(lift: Lift, record: LiftRecord): History {
        val updated = (of(lift).filterNot { it.id == record.id } + record)
            .sortedByDescending { it.id }
            .take(HISTORY_LIMIT)
        return History(records + (lift to updated))
    }

    fun remove(lift: Lift, id: Long): History = History(records + (lift to of(lift).filterNot { it.id == id }))
}
