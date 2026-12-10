package com.lyldz.evc.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lyldz.evc.R
import com.lyldz.evc.data.AppData
import com.lyldz.evc.data.EffortMode
import com.lyldz.evc.data.REPS_RANGE
import com.lyldz.evc.domain.Formula
import com.lyldz.evc.domain.Lift
import com.lyldz.evc.domain.LiftRecord
import com.lyldz.evc.domain.MAX_WEIGHT
import com.lyldz.evc.domain.RPE_STEPS
import com.lyldz.evc.domain.formatWeight
import com.lyldz.evc.domain.label
import com.lyldz.evc.domain.parseWeight
import com.lyldz.evc.domain.rirFromRpe
import com.lyldz.evc.domain.roundToIncrement
import com.lyldz.evc.domain.roundingSteps
import com.lyldz.evc.ui.components.IconAction
import com.lyldz.evc.ui.components.LiftSegments
import com.lyldz.evc.ui.components.Note
import com.lyldz.evc.ui.components.PressButton
import com.lyldz.evc.ui.components.SectionCard
import com.lyldz.evc.ui.components.SectionTitle
import com.lyldz.evc.ui.components.StepButton
import com.lyldz.evc.ui.components.Stepper
import com.lyldz.evc.ui.components.TapRow
import com.lyldz.evc.ui.components.TextSegments
import com.lyldz.evc.ui.components.WeightField
import com.lyldz.evc.ui.oneRepMaxView
import com.lyldz.evc.ui.recall
import com.lyldz.evc.ui.saveRecord
import com.lyldz.evc.ui.theme.Motion
import com.lyldz.evc.ui.withIncrement
import com.lyldz.evc.ui.withWeight
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val Formula.title: String
    get() = when (this) {
        Formula.RTS -> "RTS"
        Formula.EPLEY -> "Epley"
        Formula.BRZYCKI -> "Brzycki"
        Formula.LOMBARDI -> "Lombardi"
    }

private fun effortText(rpe: Double, mode: EffortMode): String =
    if (mode == EffortMode.RPE) "RPE ${formatWeight(rpe)}" else "RIR ${formatWeight(rirFromRpe(rpe))}"

@Composable
private fun EffortStepper(rpe: Double, mode: EffortMode, label: String, onRpe: (Double) -> Unit) {
    val index = RPE_STEPS.indexOf(rpe)
    // RIR gösteriminde "+" RIR'i artırır, yani RPE'yi düşürür.
    val direction = if (mode == EffortMode.RPE) 1 else -1
    val value = if (mode == EffortMode.RPE) rpe else rirFromRpe(rpe)
    Stepper(
        label = label,
        value = formatWeight(value),
        onMinus = { onRpe(RPE_STEPS[(index - direction).coerceIn(RPE_STEPS.indices)]) },
        onPlus = { onRpe(RPE_STEPS[(index + direction).coerceIn(RPE_STEPS.indices)]) },
        canMinus = index - direction in RPE_STEPS.indices,
        canPlus = index + direction in RPE_STEPS.indices,
    )
}

@Composable
private fun OutsideTableWarning() {
    Text(
        "Tablo dışı — Epley uzantısı",
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.bodySmall,
    )
}

private const val RECENT = 10

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OneRepMaxScreen(
    data: AppData,
    listState: LazyListState,
    update: (AppData.() -> AppData) -> Unit,
    onSendToPlate: (Double) -> Unit,
    onDeleteRecord: (Lift, LiftRecord) -> Unit,
    onSaved: (Lift, Long) -> Unit,
) {
    val view = remember(data) { oneRepMaxView(data) }
    val unit = data.unit.label
    val focus = LocalFocusManager.current
    val typing = WindowInsets.isImeVisible
    val records = data.history.of(data.lift).take(RECENT)
    val dates = remember { SimpleDateFormat("d MMM yyyy HH:mm", Locale.forLanguageTag("tr-TR")) }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "input") {
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    fun step(delta: Double) {
                        focus.clearFocus()
                        update {
                            val next = ((parseWeight(weight) ?: 0.0) + delta).coerceIn(0.0, MAX_WEIGHT)
                            withWeight(formatWeight(next))
                        }
                    }
                    StepButton("−", "Ağırlık azalt", { step(-data.increment) })
                    WeightField(
                        value = data.weight,
                        onChange = { update { withWeight(it) } },
                        label = "Ağırlık ($unit)",
                        modifier = Modifier.weight(1f),
                    )
                    StepButton("+", "Ağırlık artır", { step(data.increment) })
                }
                Stepper(
                    label = "Tekrar",
                    value = "${data.reps}",
                    onMinus = { update { copy(reps = (reps - 1).coerceIn(REPS_RANGE)) } },
                    onPlus = { update { copy(reps = (reps + 1).coerceIn(REPS_RANGE)) } },
                    canMinus = data.reps > REPS_RANGE.first,
                    canPlus = data.reps < REPS_RANGE.last,
                )
                TextSegments(
                    options = EffortMode.entries.map { it.name },
                    selected = data.effortMode.ordinal,
                    onSelect = { update { copy(effortMode = EffortMode.entries[it]) } },
                )
                EffortStepper(data.rpe, data.effortMode, data.effortMode.name) { update { copy(rpe = it) } }
                // Klavye açıkken gizlenir; yoksa sonuç klavyenin altında kalıyor.
                if (!typing) {
                    Note("RPE (zorluk, 1-10): Set ne kadar zor geldi. 10 = hiç tekrar kalmadı; 8 = 2 tekrar daha yapabilirdim.")
                    Note("RIR (yedekte kalan tekrar): Setten sonra kaç tekrar daha yapabilirdin. RIR 2 = RPE 8.")
                }
            }
        }

        item(key = "result") {
            SectionCard {
                SectionTitle("Tahmini 1RM")
                val result = view.oneRepMax
                if (result == null) {
                    Text("Ağırlık girin", style = MaterialTheme.typography.headlineMedium)
                } else {
                    // Sayı eski değerden yenisine sayarak geçer.
                    val rounded = view.shownOneRepMax ?: result
                    val shown by animateFloatAsState(rounded.toFloat(), tween(600), label = "e1rm")
                    val settled = shown == rounded.toFloat()
                    TapRow(onClick = { view.oneRepMaxLoad?.let(onSendToPlate) }) {
                        Text(
                            "${formatWeight(if (settled) rounded else shown.toDouble(), if (settled) 2 else 1)} $unit",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (view.outsideTable) OutsideTableWarning()
                Note("1RM: bir kez kaldırabileceğin en fazla ağırlık. e1RM: tahmini 1RM.")
                TextSegments(
                    options = Formula.entries.map { it.title },
                    selected = data.formula.ordinal,
                    onSelect = { update { copy(formula = Formula.entries[it]) } },
                )
                LiftSegments(data.lift) { lift -> lift?.let { update { copy(lift = it) } } }
                PressButton(
                    "Geçmişe kaydet",
                    onClick = {
                        focus.clearFocus()
                        val now = System.currentTimeMillis()
                        update { saveRecord(now) }
                        onSaved(data.lift, now)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = view.oneRepMax != null,
                    primary = true,
                )
            }
        }

        item(key = "target") {
            SectionCard {
                SectionTitle("Hedef set (back-off)")
                Stepper(
                    label = "Hedef tekrar",
                    value = "${data.targetReps}",
                    onMinus = { update { copy(targetReps = (targetReps - 1).coerceIn(REPS_RANGE)) } },
                    onPlus = { update { copy(targetReps = (targetReps + 1).coerceIn(REPS_RANGE)) } },
                    canMinus = data.targetReps > REPS_RANGE.first,
                    canPlus = data.targetReps < REPS_RANGE.last,
                )
                EffortStepper(data.targetRpe, data.effortMode, "Hedef ${data.effortMode.name}") {
                    update { copy(targetRpe = it) }
                }
                view.targetWeight?.let { weight ->
                    PressButton(
                        "${data.targetReps} tekrar: ${formatWeight(weight)} $unit → Plaka",
                        onClick = { onSendToPlate(weight) },
                        modifier = Modifier.fillMaxWidth(),
                        primary = true,
                    )
                }
                if (view.targetOutsideTable) OutsideTableWarning()
            }
        }

        if (view.table.isNotEmpty()) {
            item(key = "table") {
                SectionCard {
                    SectionTitle("Yüzde tablosu · yuvarlama ($unit)")
                    TextSegments(
                        options = roundingSteps(data.unit).map { formatWeight(it) },
                        selected = roundingSteps(data.unit).indexOf(data.increment),
                        onSelect = { update { withIncrement(roundingSteps(this.unit)[it]) } },
                    )
                    Column {
                        view.table.forEach { row ->
                            TapRow(onClick = { onSendToPlate(row.weight) }) {
                                Row {
                                    Text("%${row.percent}", Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${formatWeight(row.weight)} $unit", fontWeight = FontWeight.SemiBold)
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }

        item(key = "save") {
            SectionCard {
                SectionTitle("Son kayıtlar · ${data.lift.title}")
                PressButton(
                    "Sonuncuyu getir",
                    onClick = {
                        focus.clearFocus()
                        records.firstOrNull()?.let { update { recall(it) } }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = records.isNotEmpty(),
                )
                if (records.isEmpty()) {
                    Text("Henüz ${data.lift.title} kaydı yok.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        items(records, key = { "${data.lift}-${it.id}" }) { record ->
            SectionCard(Modifier.animateItem(fadeInSpec = Motion.medium(), placementSpec = Motion.spring())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TapRow(onClick = { focus.clearFocus(); update { recall(record) } }, modifier = Modifier.weight(1f)) {
                        Column {
                            Text(
                                "${formatWeight(record.weight)} ${record.unit.label} × ${record.reps} @ " +
                                    effortText(record.rpe, data.effortMode),
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                "e1RM ${formatWeight(roundToIncrement(record.oneRepMax, data.stepFor(record.unit)), 2)} " +
                                    "${record.unit.label} · " +
                                    dates.format(Date(record.date)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconAction(R.drawable.ic_barbell, "Plakaya aktar", {
                        update { recall(record) }
                        onSendToPlate(record.weight)
                    })
                    IconAction(R.drawable.ic_delete, "Kaydı sil", { onDeleteRecord(data.lift, record) })
                }
            }
        }
    }
}
