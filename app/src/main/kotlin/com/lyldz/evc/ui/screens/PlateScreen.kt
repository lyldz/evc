package com.lyldz.evc.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import com.lyldz.evc.ui.PlateView
import com.lyldz.evc.ui.components.PageColumn
import com.lyldz.evc.ui.components.TabbedPages
import com.lyldz.evc.ui.components.WeightWheel
import com.lyldz.evc.ui.components.animatedWeight
import kotlinx.coroutines.flow.drop
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lyldz.evc.data.AppData
import com.lyldz.evc.domain.Setup
import com.lyldz.evc.domain.WeightUnit
import com.lyldz.evc.domain.formatWeight
import com.lyldz.evc.domain.label
import com.lyldz.evc.domain.plateColor
import com.lyldz.evc.domain.sideSummary
import com.lyldz.evc.ui.addReversePlate
import com.lyldz.evc.ui.clearReverse
import com.lyldz.evc.ui.components.BarbellCanvas
import com.lyldz.evc.ui.components.Note
import com.lyldz.evc.ui.components.PlateRow
import com.lyldz.evc.ui.components.PressButton
import com.lyldz.evc.ui.components.PressSurface
import com.lyldz.evc.ui.components.SectionCard
import com.lyldz.evc.ui.components.SectionTitle
import com.lyldz.evc.ui.enterReverse
import com.lyldz.evc.ui.plateView
import com.lyldz.evc.ui.removeLoadedPlate
import com.lyldz.evc.ui.stepTarget
import com.lyldz.evc.ui.theme.onColor
import com.lyldz.evc.ui.theme.toColor
import com.lyldz.evc.ui.useReverseAsTarget
import com.lyldz.evc.ui.withPlateTarget

/** En küçük düğme yuvarlama adımını izler (lb'de en çok 2,5). */
private fun targetSteps(increment: Double): List<Double> {
    val small = minOf(increment, 2.5)
    return listOf(-10.0, -5.0, -small, small, 5.0, 10.0)
}

/** Klips seçenekleri iki klipsin toplamıdır. */
fun clipOptions(unit: WeightUnit): List<Double> =
    if (unit == WeightUnit.KG) listOf(0.0, 0.5, 2.5, 5.0) else listOf(0.0, 1.0, 5.0, 10.0)

fun clipLabel(weight: Double, unit: WeightUnit): String =
    if (weight == 0.0) "Yok" else "${formatWeight(weight)} ${unit.label}"

@Composable
fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        modifier = Modifier.height(40.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        ),
    )
}

@Composable
fun ChipRow(content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

private val PAGES = listOf("Hedef", "Tersine", "Ekipman", "Isınma")
private const val REVERSE_PAGE = 1

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlateScreen(
    data: AppData,
    update: (AppData.() -> AppData) -> Unit,
    onOpenGym: () -> Unit,
) {
    val setup = data.gym.active
    var inventoryOpen by rememberSaveable { mutableStateOf(false) }
    fun updateSetup(change: Setup.() -> Setup) = update { copy(gym = gym.update(gym.active.change())) }

    val pager = rememberPagerState(initialPage = if (data.reverse) REVERSE_PAGE else 0) { PAGES.size }
    // Hedef/Tersine sekmesi modu belirler; Ekipman ve Isınma son modu gösterir.
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.drop(1).collect { page ->
            if (page == 0) update { copy(reverse = false) }
            if (page == REVERSE_PAGE) update { enterReverse() }
        }
    }
    // Mod başka yoldan değişince (çizimden plaka çıkarma, "Hedef yap") sekme de geçer.
    LaunchedEffect(data.reverse) {
        val wanted = if (data.reverse) REVERSE_PAGE else 0
        if (pager.currentPage <= REVERSE_PAGE && pager.currentPage != wanted) pager.animateScrollToPage(wanted)
    }

    TabbedPages(PAGES, state = pager) { page ->
        when (page) {
            0 -> TargetPage(data, update)
            REVERSE_PAGE -> ReversePage(data, update)
            2 -> EquipmentPage(data, ::updateSetup, { inventoryOpen = true }, onOpenGym)
            else -> WarmupPage(data)
        }
    }

    if (inventoryOpen) {
        ModalBottomSheet(onDismissRequest = { inventoryOpen = false }) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
                SectionTitle("Plaka envanteri (çift) · ${setup.name}", Modifier.padding(bottom = 8.dp))
                setup.plates.forEach { plate ->
                    PlateRow(setup, plate, onPairs = { updateSetup { setPairs(plate.weight, it) } })
                }
            }
        }
    }
}

/** Toplam ağırlık, bar çizimi ve dokunarak çıkarma. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LoadCard(data: AppData, view: PlateView, onRemove: (Double) -> Unit) {
    val unit = data.unit.label
    val focus = LocalFocusManager.current
    SectionCard {
        Text(
            "Toplam: ${animatedWeight(view.total)} $unit",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        val summary = sideSummary(view.perSide, data.unit)
        BarbellCanvas(
            data.gym.active,
            view.perSide,
            "Bar çizimi. $summary",
            onPlateTap = { focus.clearFocus(); onRemove(it) },
        )
        Text(summary, style = MaterialTheme.typography.titleMedium)
        if (view.perSide.isNotEmpty()) {
            // İnce plakalar için büyük dokunma hedefi: çizimle aynı sırada.
            Note("Çıkarmak için plakaya ya da düğmesine dokun.")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                view.perSide.forEach {
                    PressButton(
                        "${it.count}× ${formatWeight(it.weight)} ✕",
                        onClick = { focus.clearFocus(); onRemove(it.weight) },
                        modifier = Modifier.widthIn(min = 80.dp),
                    )
                }
            }
        }
        if (view.shortfall > 0) {
            Text("Eksik: ${formatWeight(view.shortfall)} $unit", color = MaterialTheme.colorScheme.error)
        }
        if (view.belowBar) {
            Text("Hedef boş bar ve klipsten hafif.", color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun TargetPage(data: AppData, update: (AppData.() -> AppData) -> Unit) {
    // Sayfa kayarken de doğru görünsün diye mod burada sabitlenir.
    val view = remember(data) { plateView(data.copy(reverse = false)) }
    val focus = LocalFocusManager.current
    PageColumn {
        SectionCard {
            WeightWheel(
                "Hedef ağırlık (${data.unit.label})",
                data.plateTarget,
                data.increment,
                { update { withPlateTarget(it) } },
                Modifier.fillMaxWidth(),
            )
            val steps = targetSteps(data.increment)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                steps.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        row.forEach { step ->
                            PressButton(
                                (if (step > 0) "+" else "−") + formatWeight(kotlin.math.abs(step)),
                                onClick = { focus.clearFocus(); update { stepTarget(step) } },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
        LoadCard(data, view) { update { removeLoadedPlate(it) } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReversePage(data: AppData, update: (AppData.() -> AppData) -> Unit) {
    val view = remember(data) { plateView(data.enterReverse()) }
    PageColumn {
        LoadCard(data, view) { update { removeLoadedPlate(it) } }
        SectionCard {
            SectionTitle("Her iki tarafa ekle")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                data.gym.active.plates.filter { it.pairs > 0 }.forEach { plate ->
                    val loaded = view.perSide.firstOrNull { it.weight == plate.weight }?.count ?: 0
                    val color = plateColor(plate.weight, data.unit)
                    PressSurface(
                        onClick = { update { enterReverse().addReversePlate(plate.weight) } },
                        // Beyaz plaka açık temada kartta kaybolmasın.
                        modifier = Modifier
                            .height(52.dp)
                            .border(1.dp, MaterialTheme.colorScheme.onSurfaceVariant, RoundedCornerShape(12.dp)),
                        enabled = loaded < plate.pairs,
                        color = color.toColor(),
                        contentColor = color.onColor(),
                    ) {
                        Text("+${formatWeight(plate.weight)}", Modifier.padding(horizontal = 14.dp), fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PressButton("Temizle", { update { enterReverse().clearReverse() } }, Modifier.weight(1f))
                PressButton("Hedef yap", { update { useReverseAsTarget() } }, Modifier.weight(1f), primary = true)
            }
        }
    }
}

@Composable
private fun EquipmentPage(
    data: AppData,
    updateSetup: (Setup.() -> Setup) -> Unit,
    onOpenInventory: () -> Unit,
    onOpenGym: () -> Unit,
) {
    val setup = data.gym.active
    val view = remember(data) { plateView(data) }
    PageColumn {
        SectionCard {
            Text(
                "Toplam: ${formatWeight(view.total)} ${data.unit.label}",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            SectionTitle("${setup.name} · bar (${data.unit.label})")
            ChipRow {
                setup.bars.forEach { bar ->
                    Chip(
                        label = listOfNotNull(bar.name, formatWeight(bar.weight)).joinToString(" "),
                        selected = bar.weight == setup.barWeight,
                        onClick = { updateSetup { selectBar(bar.weight) } },
                    )
                }
            }
            SectionTitle("Klips (iki klipsin toplamı)")
            ChipRow {
                (clipOptions(data.unit) + setup.clipWeight).distinct().forEach { clip ->
                    Chip(clipLabel(clip, data.unit), clip == setup.clipWeight) { updateSetup { withClip(clip) } }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PressButton("Plaka envanteri", onOpenInventory, Modifier.weight(1f))
                PressButton("Salonum", onOpenGym, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun WarmupPage(data: AppData) {
    val view = remember(data) { plateView(data, forceWarmups = data.reverse) }
    val unit = data.unit.label
    PageColumn {
        SectionCard {
            SectionTitle("Isınma")
            if (view.warmups.isEmpty()) {
                Text("Boş bardan ağır bir hedef girin.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            view.warmups.forEach { warmup ->
                Column {
                    Text(
                        "%${warmup.percent} · ${formatWeight(warmup.load.total)} $unit",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        if (warmup.load.perSide.isEmpty()) "Boş bar" else sideSummary(warmup.load.perSide, data.unit),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
