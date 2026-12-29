package com.lyldz.evc.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.lyldz.evc.R
import com.lyldz.evc.data.AppData
import com.lyldz.evc.domain.Gym
import com.lyldz.evc.domain.Plate
import com.lyldz.evc.domain.Setup
import com.lyldz.evc.domain.WeightUnit
import com.lyldz.evc.domain.formatWeight
import com.lyldz.evc.domain.label
import com.lyldz.evc.ui.components.IconAction
import com.lyldz.evc.ui.components.NameDialog
import com.lyldz.evc.ui.components.NumberDialog
import com.lyldz.evc.ui.components.PageColumn
import com.lyldz.evc.ui.components.PlateRow
import com.lyldz.evc.ui.components.TabbedPages
import com.lyldz.evc.ui.components.PressButton
import com.lyldz.evc.ui.components.SectionCard
import com.lyldz.evc.ui.components.SectionTitle
import com.lyldz.evc.ui.components.TextSegments
import java.util.UUID

private enum class GymDialog { NONE, NEW, RENAME, BAR, CLIP, PLATE }

/** Silme işlemleri hemen uygulanır; [onDeleted] "Geri al" bildirimini gösterir. */
@Composable
fun GymScreen(
    data: AppData,
    update: (AppData.() -> AppData) -> Unit,
    onDeleted: (message: String, undo: AppData.() -> AppData) -> Unit,
) {
    val gym = data.gym
    val setup = gym.active
    val unitLabel = setup.unit.label
    var dialog by rememberSaveable { mutableStateOf(GymDialog.NONE) }
    fun updateGym(change: Gym.() -> Gym) = update {
        val previousUnit = unit
        val next = this.gym.change()
        copy(gym = next, reverse = if (next.unit != previousUnit) false else reverse)
    }
    fun updateSetup(change: Setup.() -> Setup) = updateGym { update(active.change()) }

    /** Geri alma, o sırada başka kurulum seçili olsa da silinenin kurulumuna uygulanır. */
    fun undoOn(setupId: String, change: Setup.() -> Setup): AppData.() -> AppData = {
        val owner = this.gym.setups.firstOrNull { it.id == setupId }
        if (owner == null) this else copy(gym = this.gym.update(owner.change()))
    }

    fun deleteSetup() {
        val index = gym.setups.indexOf(setup)
        updateGym { delete(setup.id) }
        onDeleted("${setup.name} silindi") { copy(gym = this.gym.restore(setup, index)) }
    }

    fun deletePlate(plate: Plate) {
        updateSetup { removePlate(plate.weight) }
        onDeleted(
            "${formatWeight(plate.weight)} $unitLabel plaka silindi",
            undoOn(setup.id) { addPlate(plate.weight).setPairs(plate.weight, plate.pairs) },
        )
    }

    fun deleteBar(weight: Double) {
        val wasSelected = setup.barWeight == weight
        updateSetup { removeBar(weight) }
        onDeleted(
            "${formatWeight(weight)} $unitLabel bar silindi",
            undoOn(setup.id) { if (wasSelected) addBar(weight) else addBar(weight).selectBar(barWeight) },
        )
    }

    TabbedPages(listOf("Kurulum", "Bar & klips", "Plakalar")) { page ->
        PageColumn {
        if (page == 0) ChipRow {
            gym.setups.forEach { Chip(it.name, it.id == setup.id) { updateGym { select(it.id) } } }
            Chip("+ Yeni kurulum", false) { dialog = GymDialog.NEW }
        }

        if (page == 0) SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(setup.name, style = MaterialTheme.typography.titleLarge)
                    SectionTitle("Birim: $unitLabel")
                }
                IconAction(R.drawable.ic_edit, "Kurulum adını düzenle", { dialog = GymDialog.RENAME })
                IconAction(
                    R.drawable.ic_delete,
                    "Kurulumu sil",
                    ::deleteSetup,
                    enabled = gym.setups.count { it.unit == setup.unit } > 1,
                )
            }
        }

        if (page == 1) SectionCard {
            SectionTitle("Bar ($unitLabel)")
            ChipRow {
                setup.bars.forEach { bar ->
                    Chip(
                        listOfNotNull(bar.name, formatWeight(bar.weight)).joinToString(" "),
                        bar.weight == setup.barWeight,
                    ) { updateSetup { selectBar(bar.weight) } }
                }
                Chip("+ Özel bar", false) { dialog = GymDialog.BAR }
            }
            if (setup.barWeight in setup.customBars) {
                PressButton("Seçili özel barı sil", { deleteBar(setup.barWeight) }, Modifier.fillMaxWidth())
            }
            SectionTitle("Klips (iki klipsin toplamı)")
            ChipRow {
                (clipOptions(setup.unit) + setup.clipWeight).distinct().forEach { clip ->
                    Chip(clipLabel(clip, setup.unit), clip == setup.clipWeight) { updateSetup { withClip(clip) } }
                }
                Chip("+ Özel", false) { dialog = GymDialog.CLIP }
            }
        }

        if (page == 2) SectionCard {
            SectionTitle("Plakalar (çift sayısı)")
            val standard = Setup.olympic("", "", setup.unit).plates.map { it.weight }
            setup.plates.forEach { plate ->
                PlateRow(
                    setup = setup,
                    plate = plate,
                    onPairs = { updateSetup { setPairs(plate.weight, it) } },
                    onDelete = if (plate.weight in standard) null else ({ deletePlate(plate) }),
                )
            }
            PressButton("Plaka ağırlığı ekle", { dialog = GymDialog.PLATE }, Modifier.fillMaxWidth(), primary = true)
        }
        }
    }

    val close = { dialog = GymDialog.NONE }
    when (dialog) {
        GymDialog.NONE -> Unit
        GymDialog.NEW -> {
            var newUnit by rememberSaveable { mutableStateOf(setup.unit) }
            NameDialog(
                title = "Yeni kurulum",
                initial = "",
                onConfirm = { name ->
                    val id = UUID.randomUUID().toString()
                    updateGym { addSetup(id, name, newUnit) }
                    close()
                },
                onDismiss = close,
            ) {
                TextSegments(
                    options = WeightUnit.entries.map { it.label },
                    selected = newUnit.ordinal,
                    onSelect = { newUnit = WeightUnit.entries[it] },
                )
            }
        }
        GymDialog.RENAME -> NameDialog(
            title = "Kurulum adı",
            initial = setup.name,
            onConfirm = { updateGym { rename(active.id, it) }; close() },
            onDismiss = close,
        )
        GymDialog.BAR -> NumberDialog(
            title = "Özel bar",
            label = "Bar ağırlığı ($unitLabel)",
            step = data.stepFor(setup.unit),
            onConfirm = { updateSetup { addBar(it) }; close() },
            onDismiss = close,
        )
        GymDialog.CLIP -> NumberDialog(
            title = "Klips ağırlığı",
            label = "İki klips toplamı ($unitLabel)",
            step = data.stepFor(setup.unit),
            onConfirm = { updateSetup { withClip(it) }; close() },
            onDismiss = close,
            allowZero = true,
        )
        GymDialog.PLATE -> NumberDialog(
            title = "Plaka ağırlığı ekle",
            label = "Ağırlık ($unitLabel)",
            step = data.stepFor(setup.unit),
            onConfirm = { updateSetup { addPlate(it) }; close() },
            onDismiss = close,
        )
    }
}
