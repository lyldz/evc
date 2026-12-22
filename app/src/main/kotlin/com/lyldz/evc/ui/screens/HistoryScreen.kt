package com.lyldz.evc.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import com.lyldz.evc.ui.components.EffortWheel
import com.lyldz.evc.ui.components.RepsWheel
import com.lyldz.evc.ui.components.WeightWheel
import com.lyldz.evc.ui.components.WheelSpacing
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lyldz.evc.R
import com.lyldz.evc.data.AppData
import com.lyldz.evc.data.EffortMode
import com.lyldz.evc.domain.Lift
import com.lyldz.evc.domain.LiftRecord
import com.lyldz.evc.domain.dayOf
import com.lyldz.evc.domain.formatWeight
import com.lyldz.evc.domain.label
import com.lyldz.evc.domain.parseWeight
import com.lyldz.evc.domain.roundToIncrement
import com.lyldz.evc.domain.withDay
import com.lyldz.evc.ui.components.IconAction
import com.lyldz.evc.ui.components.LiftSegments
import com.lyldz.evc.ui.components.PressButton
import com.lyldz.evc.ui.components.SectionCard
import com.lyldz.evc.ui.components.icon
import com.lyldz.evc.ui.saveSet
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("tr-TR"))

private fun dateText(timestamp: Long): String = DATE.format(dayOf(timestamp, ZoneId.systemDefault()))

@Composable
fun HistoryScreen(
    data: AppData,
    update: (AppData.() -> AppData) -> Unit,
    onDelete: (Lift, LiftRecord) -> Unit,
) {
    var adding by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    val entries = remember(data.history) { data.history.entries() }
    val filters = remember { listOf<Lift?>(null) + Lift.entries }
    val pager = rememberPagerState { filters.size }
    val scope = rememberCoroutineScope()
    val filter = filters[pager.targetPage]

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LiftSegments(filters[pager.targetPage], withAll = true) {
                scope.launch { pager.animateScrollToPage(filters.indexOf(it)) }
            }
            PressButton("+ Set ekle", { adding = true }, Modifier.fillMaxWidth(), primary = true)
        }
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            val shown = entries.filter { filters[page] == null || it.first == filters[page] }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (shown.isEmpty()) {
                    item(key = "empty") { Text("Henüz kayıt yok.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                items(shown, key = { it.second.id }) { (lift, record) ->
                    SectionCard(Modifier.animateItem()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(lift.icon), contentDescription = null, modifier = Modifier.size(36.dp))
                            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                Text(
                                    "${formatWeight(record.weight)} ${record.unit.label} × ${record.reps} @ " +
                                        effortText(record.rpe, data.effortMode),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                val e1rm = roundToIncrement(record.oneRepMax, data.stepFor(record.unit))
                                Text(
                                    "${lift.title} · e1RM ${formatWeight(e1rm, 2)} ${record.unit.label}\n${dateText(record.date)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconAction(R.drawable.ic_edit, "Kaydı düzenle", { editing = record.id })
                            IconAction(R.drawable.ic_delete, "Kaydı sil", { onDelete(lift, record) })
                        }
                    }
                }
            }
        }
    }

    val edited = editing?.let { id -> entries.firstOrNull { it.second.id == id } }
    if (adding || edited != null) {
        SetDialog(
            data = data,
            lift = edited?.first ?: filter ?: data.lift,
            record = edited?.second,
            update = update,
            onDismiss = {
                adding = false
                editing = null
            },
        )
    }
}

/** Yeni set ([record] null) ya da mevcut kaydı düzenleme. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetDialog(
    data: AppData,
    lift: Lift,
    record: LiftRecord?,
    update: (AppData.() -> AppData) -> Unit,
    onDismiss: () -> Unit,
) {
    var chosen by rememberSaveable { mutableStateOf(lift) }
    var date by rememberSaveable { mutableLongStateOf(record?.date ?: System.currentTimeMillis()) }
    var weight by rememberSaveable { mutableStateOf(record?.let { formatWeight(it.weight) } ?: data.weight) }
    var reps by rememberSaveable { mutableIntStateOf(record?.reps ?: data.reps) }
    var rpe by rememberSaveable { mutableDoubleStateOf(record?.rpe ?: data.rpe) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val unit = record?.unit ?: data.unit
    val value = parseWeight(weight)?.takeIf { it > 0 }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (record == null) "Yeni set" else "Seti düzenle") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LiftSegments(chosen) { selected -> selected?.let { chosen = it } }
                PressButton("Tarih: ${dateText(date)}", { picking = true }, Modifier.fillMaxWidth())
                Row(horizontalArrangement = WheelSpacing) {
                    WeightWheel("Ağırlık (${unit.label})", weight, data.stepFor(unit), { weight = it }, Modifier.weight(1.4f))
                    RepsWheel("Tekrar", reps, { reps = it }, Modifier.weight(1f))
                    EffortWheel(
                        data.effortMode.name,
                        rpe,
                        rir = data.effortMode == EffortMode.RIR,
                        { rpe = it },
                        Modifier.weight(1f),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = value != null,
                onClick = {
                    if (submitted) return@TextButton
                    submitted = true
                    val id = record?.id ?: System.currentTimeMillis()
                    value?.let { update { saveSet(chosen, id, date, it, reps, rpe, unit) } }
                    onDismiss()
                },
            ) { Text("Tamam") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } },
    )

    if (picking) {
        val zone = ZoneId.systemDefault()
        // Tarih seçici günleri UTC gece yarısı olarak ifade eder.
        val state = rememberDatePickerState(
            initialSelectedDateMillis = dayOf(date, zone).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { date = withDay(date, it, zone) }
                    picking = false
                }) { Text("Tamam") }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text("Vazgeç") } },
        ) { DatePicker(state) }
    }
}
