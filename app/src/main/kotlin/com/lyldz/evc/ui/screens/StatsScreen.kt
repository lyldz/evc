package com.lyldz.evc.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import com.lyldz.evc.ui.components.PageColumn
import com.lyldz.evc.ui.components.TabbedPages
import com.lyldz.evc.ui.theme.Motion
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lyldz.evc.data.AppData
import com.lyldz.evc.domain.DayBest
import com.lyldz.evc.domain.Lift
import com.lyldz.evc.domain.formatWeight
import com.lyldz.evc.domain.label
import com.lyldz.evc.domain.oneRepMaxSeries
import com.lyldz.evc.domain.personalBests
import com.lyldz.evc.domain.roundToIncrement
import com.lyldz.evc.domain.weeklyVolume
import com.lyldz.evc.ui.components.LiftSegments
import com.lyldz.evc.ui.components.Note
import com.lyldz.evc.ui.components.SectionCard
import com.lyldz.evc.ui.components.SectionTitle
import com.lyldz.evc.ui.components.icon
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DAY = DateTimeFormatter.ofPattern("d MMM yy", Locale.forLanguageTag("tr-TR"))
private val WEEK = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("tr-TR"))

@Composable
fun StatsScreen(data: AppData) {
    var lift by rememberSaveable { mutableStateOf(data.lift) }
    val zone = ZoneId.systemDefault()
    val unit = data.unit.label
    fun rounded(weight: Double) = formatWeight(roundToIncrement(weight, data.increment), 2)

    TabbedPages(listOf("Rekorlar", "e1RM", "Hacim")) { page ->
        PageColumn {
            if (page == 0) SectionCard {
            SectionTitle("Kişisel rekorlar")
            Lift.entries.forEach { each ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(each.icon), contentDescription = null, modifier = Modifier.size(32.dp))
                    Column(Modifier.padding(start = 10.dp)) {
                        Text(each.title, fontWeight = FontWeight.SemiBold)
                        val bests = personalBests(data.history.of(each))
                        if (bests == null) {
                            Note("Kayıt yok")
                        } else {
                            val top = bests.oneRepMax
                            val heavy = bests.heaviest
                            val e1rm = roundToIncrement(top.oneRepMax, data.stepFor(top.unit))
                            Text(
                                "En iyi e1RM: ${formatWeight(e1rm, 2)} ${top.unit.label}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Note("En ağır set: ${formatWeight(heavy.weight)} ${heavy.unit.label} × ${heavy.reps}")
                        }
                    }
                }
            }
        }

        if (page == 1) SectionCard {
            SectionTitle("e1RM zaman grafiği ($unit)")
            LiftSegments(lift) { selected -> selected?.let { lift = it } }
            val series = oneRepMaxSeries(data.history.of(lift), data.unit, zone)
            if (series.isEmpty()) {
                Note("${lift.title} için henüz kayıt yok.")
            } else {
                Note("En yüksek ${rounded(series.maxOf { it.oneRepMax })} $unit")
                LineChart(
                    series,
                    "${lift.title} e1RM grafiği, ${series.size} gün, son ${rounded(series.last().oneRepMax)} $unit",
                )
                Note("En düşük ${rounded(series.minOf { it.oneRepMax })} $unit")
                Row {
                    Box(Modifier.weight(1f)) { Note(DAY.format(series.first().day)) }
                    if (series.size > 1) Note(DAY.format(series.last().day))
                }
            }
        }

        if (page == 2) SectionCard {
            SectionTitle("Haftalık toplam hacim ($unit)")
            val records = data.history.entries().map { it.second }
            val weeks = weeklyVolume(records, data.unit, LocalDate.now(zone), zone)
            val most = weeks.maxOf { it.volume }
            weeks.forEach { week ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(WEEK.format(week.weekStart), Modifier.width(64.dp), style = MaterialTheme.typography.bodySmall)
                    Box(Modifier.weight(1f).height(14.dp)) {
                        if (week.volume > 0) {
                            var filled by remember { mutableStateOf(false) }
                            LaunchedEffect(Unit) { filled = true }
                            val share = (week.volume / most).toFloat()
                            val scale by animateFloatAsState(if (filled) 1f else 0f, Motion.medium(), label = "bar")
                            Box(
                                Modifier
                                    .fillMaxWidth(share)
                                    .fillMaxHeight()
                                    .graphicsLayer {
                                        scaleX = scale
                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                    }
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                        }
                    }
                    Text(
                        formatWeight(week.volume, 0),
                        Modifier.width(64.dp).padding(start = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Note("Ağırlık × tekrar toplamı; tarihler haftanın pazartesisi.")
        }
        }
    }
}

/** Gün aralıklarıyla orantılı yatay eksen; değerler en düşük–en yüksek arasına yayılır. */
@Composable
private fun LineChart(series: List<DayBest>, description: String) {
    val color = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outline
    Canvas(Modifier.fillMaxWidth().height(140.dp).semantics { contentDescription = description }) {
        val inset = 5.dp.toPx()
        val low = series.minOf { it.oneRepMax }
        val range = series.maxOf { it.oneRepMax } - low
        val first = series.first().day.toEpochDay()
        val days = series.last().day.toEpochDay() - first
        val points = series.map {
            val x = if (days == 0L) 0.5f else (it.day.toEpochDay() - first).toFloat() / days
            val y = if (range == 0.0) 0.5f else ((it.oneRepMax - low) / range).toFloat()
            Offset(inset + x * (size.width - 2 * inset), size.height - inset - y * (size.height - 2 * inset))
        }
        listOf(inset, size.height - inset).forEach { drawLine(grid, Offset(0f, it), Offset(size.width, it)) }
        points.zipWithNext { a, b -> drawLine(color, a, b, strokeWidth = 2.dp.toPx()) }
        points.forEach { drawCircle(color, 4.dp.toPx(), it) }
    }
}
