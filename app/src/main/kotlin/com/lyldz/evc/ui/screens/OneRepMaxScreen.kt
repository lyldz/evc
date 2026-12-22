package com.lyldz.evc.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lyldz.evc.R
import com.lyldz.evc.data.AppData
import com.lyldz.evc.data.EffortMode
import com.lyldz.evc.domain.Formula
import com.lyldz.evc.domain.Lift
import com.lyldz.evc.domain.LiftRecord
import com.lyldz.evc.domain.formatWeight
import com.lyldz.evc.domain.label
import com.lyldz.evc.domain.rirFromRpe
import com.lyldz.evc.domain.roundToIncrement
import com.lyldz.evc.domain.roundingSteps
import com.lyldz.evc.ui.OneRepMaxView
import com.lyldz.evc.ui.components.EffortWheel
import com.lyldz.evc.ui.components.IconAction
import com.lyldz.evc.ui.components.PageColumn
import com.lyldz.evc.ui.components.RepsWheel
import com.lyldz.evc.ui.components.TabbedPages
import com.lyldz.evc.ui.components.WeightWheel
import com.lyldz.evc.ui.components.WheelSpacing
import com.lyldz.evc.ui.components.animatedWeight
import com.lyldz.evc.ui.components.LiftSegments
import com.lyldz.evc.ui.components.Note
import com.lyldz.evc.ui.components.PressButton
import com.lyldz.evc.ui.components.SectionCard
import com.lyldz.evc.ui.components.SectionTitle
import com.lyldz.evc.ui.components.TapRow
import com.lyldz.evc.ui.components.TextSegments
import com.lyldz.evc.ui.oneRepMaxView
import com.lyldz.evc.ui.recall
import com.lyldz.evc.ui.saveRecord
import com.lyldz.evc.ui.theme.Motion
import com.lyldz.evc.ui.withIncrement
import com.lyldz.evc.ui.withWeight
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

val Formula.title: String
    get() = when (this) {
        Formula.RTS -> "RTS"
        Formula.EPLEY -> "Epley"
        Formula.BRZYCKI -> "Brzycki"
        Formula.LOMBARDI -> "Lombardi"
    }

/** Kullanıcının seçtiği RPE/RIR gösterimine göre zorluk metni. */
fun effortText(rpe: Double, mode: EffortMode): String =
    if (mode == EffortMode.RPE) "RPE ${formatWeight(rpe)}" else "RIR ${formatWeight(rirFromRpe(rpe))}"

@Composable
private fun OutsideTableWarning() {
    Text(
        "Tablo dışı — Epley uzantısı",
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.bodySmall,
    )
}

private const val RECENT = 10
private val DATE_TIME = DateTimeFormatter.ofPattern("d MMM yyyy HH:mm", Locale.forLanguageTag("tr-TR"))
private val PAGES = listOf("1RM", "Hedef", "Yüzde", "Kayıtlar")

@Composable
fun OneRepMaxScreen(
    data: AppData,
    update: (AppData.() -> AppData) -> Unit,
    onSendToPlate: (Double) -> Unit,
    onDeleteRecord: (Lift, LiftRecord) -> Unit,
    onSaved: (Lift, Long) -> Unit,
) {
    val view = remember(data) { oneRepMaxView(data) }
    val pager = rememberPagerState { PAGES.size }
    val scope = rememberCoroutineScope()
    TabbedPages(PAGES, state = pager) { page ->
        when (page) {
            0 -> EstimatePage(data, view, update, onSendToPlate, onSaved)
            1 -> TargetPage(data, view, update, onSendToPlate)
            2 -> TablePage(data, view, update, onSendToPlate)
            else -> RecordsPage(data, update, onSendToPlate, onDeleteRecord) { record ->
                // Getirilen set 1RM sekmesinde görünür.
                update { recall(record) }
                scope.launch { pager.animateScrollToPage(0) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EstimatePage(
    data: AppData,
    view: OneRepMaxView,
    update: (AppData.() -> AppData) -> Unit,
    onSendToPlate: (Double) -> Unit,
    onSaved: (Lift, Long) -> Unit,
) {
    val unit = data.unit.label
    val focus = LocalFocusManager.current
    val typing = WindowInsets.isImeVisible
    val lastSave = remember { mutableLongStateOf(0L) }
    PageColumn {
        SectionCard {
            Row(horizontalArrangement = WheelSpacing) {
                WeightWheel(
                    "Ağırlık ($unit)",
                    data.weight,
                    data.increment,
                    { update { withWeight(it) } },
                    Modifier.weight(1.4f),
                )
                RepsWheel("Tekrar", data.reps, { update { copy(reps = it) } }, Modifier.weight(1f))
                EffortWheel(
                    data.effortMode.name,
                    data.rpe,
                    data.effortMode == EffortMode.RIR,
                    { update { copy(rpe = it) } },
                    Modifier.weight(1f),
                )
            }
            TextSegments(
                options = EffortMode.entries.map { it.name },
                selected = data.effortMode.ordinal,
                onSelect = {
                    focus.clearFocus()
                    update { copy(effortMode = EffortMode.entries[it]) }
                },
            )
        }

        SectionCard {
            SectionTitle("Tahmini 1RM")
            val result = view.oneRepMax
            if (result == null) {
                Text("Ağırlık girin", style = MaterialTheme.typography.headlineMedium)
            } else {
                val shown = animatedWeight(view.shownOneRepMax ?: result)
                TapRow(onClick = { view.oneRepMaxLoad?.let(onSendToPlate) }) {
                    Text(
                        "$shown $unit",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (view.outsideTable) OutsideTableWarning()
            LiftSegments(data.lift) { lift -> lift?.let { update { copy(lift = it) } } }
            PressButton(
                "Geçmişe kaydet",
                onClick = {
                    val now = System.currentTimeMillis()
                    // Hızlı çift dokunuş aynı seti iki kez kaydetmesin.
                    if (now - lastSave.longValue < 700L) return@PressButton
                    lastSave.longValue = now
                    focus.clearFocus()
                    update { saveRecord(now) }
                    onSaved(data.lift, now)
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = view.oneRepMax != null,
                primary = true,
            )
            SectionTitle("Formül")
            TextSegments(
                options = Formula.entries.map { it.title },
                selected = data.formula.ordinal,
                onSelect = { update { copy(formula = Formula.entries[it]) } },
            )
        }

        // Klavye açıkken gizlenir; yoksa sonuç klavyenin altında kalıyor.
        if (!typing) {
            Note("1RM: bir kez kaldırabileceğin en fazla ağırlık. e1RM: tahmini 1RM.")
            Note("RPE (zorluk, 1-10): Set ne kadar zor geldi. 10 = hiç tekrar kalmadı; 8 = 2 tekrar daha yapabilirdim.")
            Note("RIR (yedekte kalan tekrar): Setten sonra kaç tekrar daha yapabilirdin. RIR 2 = RPE 8.")
        }
    }
}

@Composable
private fun TargetPage(
    data: AppData,
    view: OneRepMaxView,
    update: (AppData.() -> AppData) -> Unit,
    onSendToPlate: (Double) -> Unit,
) {
    val unit = data.unit.label
    PageColumn {
        SectionCard {
            SectionTitle("Hedef set (back-off)")
            Row(horizontalArrangement = WheelSpacing) {
                RepsWheel("Hedef tekrar", data.targetReps, { update { copy(targetReps = it) } }, Modifier.weight(1f))
                EffortWheel(
                    "Hedef ${data.effortMode.name}",
                    data.targetRpe,
                    data.effortMode == EffortMode.RIR,
                    { update { copy(targetRpe = it) } },
                    Modifier.weight(1f),
                )
            }
            val weight = view.targetWeight
            if (weight == null) {
                Text("1RM sekmesinde ağırlık girin", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(
                    "${animatedWeight(weight)} $unit",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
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
}

@Composable
private fun TablePage(
    data: AppData,
    view: OneRepMaxView,
    update: (AppData.() -> AppData) -> Unit,
    onSendToPlate: (Double) -> Unit,
) {
    val unit = data.unit.label
    PageColumn {
        SectionCard {
            SectionTitle("Yüzde tablosu · yuvarlama ($unit)")
            TextSegments(
                options = roundingSteps(data.unit).map { formatWeight(it) },
                selected = roundingSteps(data.unit).indexOf(data.increment),
                onSelect = { update { withIncrement(roundingSteps(this.unit)[it]) } },
            )
            if (view.table.isEmpty()) {
                Text("1RM sekmesinde ağırlık girin", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column {
                view.table.forEach { row ->
                    TapRow(onClick = { onSendToPlate(row.weight) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("%${row.percent}", Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${formatWeight(row.weight)} $unit", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun RecordsPage(
    data: AppData,
    update: (AppData.() -> AppData) -> Unit,
    onSendToPlate: (Double) -> Unit,
    onDeleteRecord: (Lift, LiftRecord) -> Unit,
    onRecall: (LiftRecord) -> Unit,
) {
    val records = data.history.of(data.lift).take(RECENT)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "save") {
            SectionCard {
                SectionTitle("Son kayıtlar · ${data.lift.title}")
                LiftSegments(data.lift) { lift -> lift?.let { update { copy(lift = it) } } }
                PressButton(
                    "Sonuncuyu getir",
                    onClick = { records.firstOrNull()?.let(onRecall) },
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
                    TapRow(onClick = { onRecall(record) }, modifier = Modifier.weight(1f)) {
                        Column {
                            Text(
                                "${formatWeight(record.weight)} ${record.unit.label} × ${record.reps} @ " +
                                    effortText(record.rpe, data.effortMode),
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                "e1RM ${formatWeight(roundToIncrement(record.oneRepMax, data.stepFor(record.unit)), 2)} " +
                                    "${record.unit.label} · " +
                                    DATE_TIME.format(Instant.ofEpochMilli(record.date).atZone(ZoneId.systemDefault())),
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
