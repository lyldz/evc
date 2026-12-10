package com.lyldz.evc.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.lyldz.evc.BuildConfig
import com.lyldz.evc.data.AppData
import com.lyldz.evc.domain.Formula
import com.lyldz.evc.domain.formatWeight
import com.lyldz.evc.domain.formulaPreview
import com.lyldz.evc.domain.isNewerVersion
import com.lyldz.evc.domain.label
import com.lyldz.evc.domain.roundingSteps
import com.lyldz.evc.ui.CheckStatus
import com.lyldz.evc.ui.components.PressButton
import com.lyldz.evc.ui.components.SectionCard
import com.lyldz.evc.ui.components.SectionTitle
import com.lyldz.evc.ui.components.TextSegments
import com.lyldz.evc.ui.openDownload
import com.lyldz.evc.ui.withIncrement

@Composable
fun SettingsScreen(
    data: AppData,
    checkStatus: CheckStatus,
    update: (AppData.() -> AppData) -> Unit,
    onCheck: () -> Unit,
    onOpenGym: () -> Unit,
) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionCard {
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

        SectionCard {
            SectionTitle("Yuvarlama adımı (${data.unit.label})")
            TextSegments(
                options = roundingSteps(data.unit).map { formatWeight(it) },
                selected = roundingSteps(data.unit).indexOf(data.increment),
                onSelect = { update { withIncrement(roundingSteps(this.unit)[it]) } },
            )
            PressButton("Salonum (barlar ve plakalar)", onOpenGym, Modifier.fillMaxWidth())
        }

        SectionCard {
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
