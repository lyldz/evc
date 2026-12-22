package com.lyldz.evc.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.lyldz.evc.BuildConfig
import com.lyldz.evc.data.AppData
import com.lyldz.evc.domain.Formula
import com.lyldz.evc.domain.Gender
import com.lyldz.evc.domain.MAX_AGE
import com.lyldz.evc.domain.MAX_BODY_WEIGHT_KG
import com.lyldz.evc.domain.MIN_AGE
import com.lyldz.evc.domain.MIN_BODY_WEIGHT_KG
import com.lyldz.evc.domain.WeightUnit
import com.lyldz.evc.domain.ageFromBirthYear
import com.lyldz.evc.domain.convertWeight
import com.lyldz.evc.domain.formatWeight
import com.lyldz.evc.domain.formulaPreview
import com.lyldz.evc.domain.isNewerVersion
import com.lyldz.evc.domain.label
import com.lyldz.evc.domain.roundingSteps
import com.lyldz.evc.ui.CheckStatus
import com.lyldz.evc.ui.components.IntDialog
import com.lyldz.evc.ui.components.Note
import com.lyldz.evc.ui.components.NumberDialog
import com.lyldz.evc.ui.components.PageColumn
import com.lyldz.evc.ui.components.PressButton
import com.lyldz.evc.ui.components.TabbedPages
import com.lyldz.evc.ui.components.SectionCard
import com.lyldz.evc.ui.components.SectionTitle
import com.lyldz.evc.ui.components.TextSegments
import com.lyldz.evc.ui.openDownload
import com.lyldz.evc.ui.withIncrement
import java.time.LocalDate

@Composable
fun SettingsScreen(
    data: AppData,
    checkStatus: CheckStatus,
    update: (AppData.() -> AppData) -> Unit,
    onCheck: () -> Unit,
    onOpenGym: () -> Unit,
) {
    val context = LocalContext.current
    var weightDialog by rememberSaveable { mutableStateOf(false) }
    var yearDialog by rememberSaveable { mutableStateOf(false) }
    val currentYear = LocalDate.now().year
    TabbedPages(listOf("Hesap", "Güncelleme")) { page ->
        PageColumn {
        if (page == 0) SectionCard {
            SectionTitle("1RM formülü (önizleme: RPE 10)")
            Formula.entries.forEach { formula ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .selectable(data.formula == formula, role = Role.RadioButton) { update { copy(formula = formula) } },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = data.formula == formula, onClick = null)
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(formula.title)
                        Text(
                            formulaPreview(formula).joinToString(" · ") { "${it.reps} tekrar: %${formatWeight(it.percent, 1)}" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (page == 0) SectionCard {
            SectionTitle("Yuvarlama adımı (${data.unit.label})")
            TextSegments(
                options = roundingSteps(data.unit).map { formatWeight(it) },
                selected = roundingSteps(data.unit).indexOf(data.increment),
                onSelect = { update { withIncrement(roundingSteps(this.unit)[it]) } },
            )
            PressButton("Salonum (barlar ve plakalar)", onOpenGym, Modifier.fillMaxWidth())
        }

        if (page == 0) SectionCard {
            SectionTitle("Profil (görece güç için)")
            val bodyWeight = data.bodyWeightKg?.let { convertWeight(it, WeightUnit.KG, data.unit) }
            val age = data.birthYear?.let { ageFromBirthYear(it, currentYear) }
            PressButton(
                if (bodyWeight == null) "Vücut ağırlığı: Ayarlanmadı"
                else "Vücut ağırlığı: ${formatWeight(bodyWeight, 1)} ${data.unit.label}",
                { weightDialog = true },
                Modifier.fillMaxWidth(),
            )
            PressButton(
                if (data.birthYear == null) "Doğum yılı: Ayarlanmadı"
                else "Doğum yılı: ${data.birthYear} · Yaş: ${age ?: "—"}",
                { yearDialog = true },
                Modifier.fillMaxWidth(),
            )
            Text("Cinsiyet (güç skalası için)")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Gender.entries.forEach { option ->
                    PressButton(
                        option.label,
                        { update { copy(gender = option) } },
                        Modifier.weight(1f),
                        primary = data.gender == option,
                    )
                }
            }
            if (data.bodyWeightKg != null || data.birthYear != null || data.gender != null) {
                PressButton(
                    "Profil bilgilerini temizle",
                    { update { copy(bodyWeightKg = null, birthYear = null, gender = null) } },
                    Modifier.fillMaxWidth(),
                )
            }
            Note(
                "Görece güç, en iyi e1RM'nin vücut ağırlığına oranıdır; yaş katsayısı ve güç skalası " +
                    "cinsiyet ile yaşa göre 18-29 yaş referanslı tahminidir, resmi standart değildir.",
            )
        }

        if (page == 1) SectionCard {
            SectionTitle("Güncelleme")
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(data.updateCheck, role = Role.Switch) { update { copy(updateCheck = it) } },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Açılışta güncelleme kontrolü", Modifier.weight(1f))
                Switch(checked = data.updateCheck, onCheckedChange = null)
            }
            PressButton(
                "Şimdi kontrol et",
                onCheck,
                Modifier.fillMaxWidth(),
                enabled = checkStatus != CheckStatus.CHECKING,
            )
            val newer = data.latestUpdate?.takeIf { isNewerVersion(it.version, BuildConfig.VERSION_NAME) }
            val status = when (checkStatus) {
                CheckStatus.IDLE -> null
                CheckStatus.CHECKING -> "Kontrol ediliyor…"
                CheckStatus.UP_TO_DATE -> "Güncelsin."
                CheckStatus.AVAILABLE -> "Yeni sürüm var."
                CheckStatus.FAILED -> "Kontrol edilemedi. İnternet bağlantısını dene."
            }
            status?.let { Text(it) }
            newer?.let {
                PressButton("v${it.version} indir", { openDownload(context, it) }, Modifier.fillMaxWidth(), primary = true)
            }
            Text(
                "Yüklü sürüm: v${BuildConfig.VERSION_NAME}. Uygulama çevrimdışı çalışır; internet yalnız bu kontrol için kullanılır.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        }
    }

    if (weightDialog) {
        NumberDialog(
            title = "Vücut ağırlığı",
            label = "Vücut ağırlığı (${data.unit.label})",
            step = if (data.unit == WeightUnit.KG) 0.5 else 1.0,
            initial = data.bodyWeightKg?.let {
                formatWeight(convertWeight(it, WeightUnit.KG, data.unit), 1)
            } ?: "",
            onConfirm = { value ->
                update { copy(bodyWeightKg = convertWeight(value, data.unit, WeightUnit.KG)) }
                weightDialog = false
            },
            onDismiss = { weightDialog = false },
            valid = { value ->
                convertWeight(value, data.unit, WeightUnit.KG) in MIN_BODY_WEIGHT_KG..MAX_BODY_WEIGHT_KG
            },
        )
    }
    if (yearDialog) {
        IntDialog(
            title = "Doğum yılı",
            label = "Doğum yılı",
            initial = data.birthYear?.toString() ?: "",
            range = (currentYear - MAX_AGE)..(currentYear - MIN_AGE),
            onConfirm = { value ->
                update { copy(birthYear = value) }
                yearDialog = false
            },
            onDismiss = { yearDialog = false },
        )
    }
}
