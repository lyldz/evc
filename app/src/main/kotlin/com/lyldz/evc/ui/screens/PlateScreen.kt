package com.lyldz.evc.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.lyldz.evc.ui.components.TextSegments
import com.lyldz.evc.ui.components.WeightField
import com.lyldz.evc.ui.enterReverse
import com.lyldz.evc.ui.plateView
import com.lyldz.evc.ui.removeLoadedPlate
import com.lyldz.evc.ui.removeReversePlate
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlateScreen(
    data: AppData,
    update: (AppData.() -> AppData) -> Unit,
    onOpenGym: () -> Unit,
) {
    val view = remember(data) { plateView(data) }
    val setup = data.gym.active
    val unit = data.unit.label
    val focus = LocalFocusManager.current
    var inventoryOpen by rememberSaveable { mutableStateOf(false) }
    fun updateSetup(change: Setup.() -> Setup) = update { copy(gym = gym.update(gym.active.change())) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextSegments(
            options = listOf("Hedef", "Tersine"),
            selected = if (data.reverse) 1 else 0,
            onSelect = {
                focus.clearFocus()
                update { if (it == 1) enterReverse() else copy(reverse = false) }
            },
        )

        if (!data.reverse) {
            SectionCard {
                WeightField(
                    value = data.plateTarget,
                    onChange = { update { withPlateTarget(it) } },
                    label = "Hedef ağırlık ($unit)",
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    targetSteps(data.increment).forEach { step ->
                        PressButton(
                            (if (step > 0) "+" else "−") + formatWeight(kotlin.math.abs(step)),
                            onClick = { focus.clearFocus(); update { stepTarget(step) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        SectionCard {
            Text(
                "Toplam: ${formatWeight(view.total)} $unit",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            val summary = sideSummary(view.perSide, data.unit)
            BarbellCanvas(
                setup,
                view.perSide,
                "Bar çizimi. $summary",
                onPlateTap = { focus.clearFocus(); update { removeLoadedPlate(it) } },
            )
            Text(summary, style = MaterialTheme.typography.titleMedium)
            if (view.perSide.isNotEmpty()) Note("Çıkarmak için çizimdeki plakaya dokun.")
            if (view.shortfall > 0) {
                Text("Eksik: ${formatWeight(view.shortfall)} $unit", color = MaterialTheme.colorScheme.error)
            }
            if (view.belowBar) {
                Text("Hedef boş bar ve klipsten hafif.", color = MaterialTheme.colorScheme.error)
            }
        }

        if (data.reverse) {
            SectionCard {
                SectionTitle("Her iki tarafa ekle")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    setup.plates.filter { it.pairs > 0 }.forEach { plate ->
                        val loaded = view.perSide.firstOrNull { it.weight == plate.weight }?.count ?: 0
                        val color = plateColor(plate.weight, data.unit)
                        PressSurface(
                            onClick = { update { addReversePlate(plate.weight) } },
                            modifier = Modifier.height(52.dp),
                            enabled = loaded < plate.pairs,
                            color = color.toColor(),
                            contentColor = color.onColor(),
                        ) {
                            Text("+${formatWeight(plate.weight)}", Modifier.padding(horizontal = 14.dp), fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (view.perSide.isNotEmpty()) {
                    SectionTitle("Takılı (çıkarmak için dokun)")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        view.perSide.forEach {
                            PressButton(
                                "${it.count}× ${formatWeight(it.weight)} ✕",
                                onClick = { update { removeReversePlate(it.weight) } },
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PressButton("Temizle", { update { clearReverse() } }, Modifier.weight(1f))
                    PressButton("Hedef yap", { update { useReverseAsTarget() } }, Modifier.weight(1f), primary = true)
                }
            }
        }

        SectionCard {
            SectionTitle("${setup.name} · bar ($unit)")
            ChipRow {
                setup.bars.forEach { bar ->
                    Chip(
                        label = listOfNotNull(bar.name, formatWeight(bar.weight)).joinToString(" "),
                        selected = bar.weight == setup.barWeight,
                        onClick = { updateSetup { selectBar(bar.weight) } },
                    )
                }
            }
            SectionTitle("Klips (çift toplamı)")
            ChipRow {
                (clipOptions(data.unit) + setup.clipWeight).distinct().forEach { clip ->
                    Chip(clipLabel(clip, data.unit), clip == setup.clipWeight) { updateSetup { withClip(clip) } }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PressButton("Plaka envanteri", { inventoryOpen = true }, Modifier.weight(1f))
                PressButton("Salonum", onOpenGym, Modifier.weight(1f))
            }
        }

        if (view.warmups.isNotEmpty()) {
            SectionCard {
                SectionTitle("Isınma")
                view.warmups.forEach { warmup ->
                    Column {
                        Text(
                            "%${warmup.percent} · ${formatWeight(warmup.load.total)} $unit",
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            if (warmup.load.perSide.isEmpty()) "Boş bar" else sideSummary(warmup.load.perSide, data.unit),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (inventoryOpen) {
        ModalBottomSheet(
            onDismissRequest = { inventoryOpen = false },
            // Uygulama hep koyu; sistem açık temadayken çubuklar beyazlamasın.
            properties = ModalBottomSheetProperties(
                isAppearanceLightStatusBars = false,
                isAppearanceLightNavigationBars = false,
            ),
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
                SectionTitle("Plaka envanteri (çift) · ${setup.name}", Modifier.padding(bottom = 8.dp))
                setup.plates.forEach { plate ->
                    PlateRow(setup, plate, onPairs = { updateSetup { setPairs(plate.weight, it) } })
                }
            }
        }
    }
}
