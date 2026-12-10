package com.lyldz.evc.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyldz.evc.R
import com.lyldz.evc.domain.Plate
import com.lyldz.evc.domain.PlateColor
import com.lyldz.evc.domain.PlateCount
import com.lyldz.evc.domain.Setup
import com.lyldz.evc.domain.MAX_PAIRS
import com.lyldz.evc.domain.formatWeight
import com.lyldz.evc.domain.label
import com.lyldz.evc.domain.plateColor
import com.lyldz.evc.domain.plateThickness
import com.lyldz.evc.ui.theme.EvcAnodizedDark
import com.lyldz.evc.ui.theme.EvcBorderSteel
import com.lyldz.evc.ui.theme.EvcMutedText
import com.lyldz.evc.ui.theme.EvcSignalAmber
import com.lyldz.evc.ui.theme.onColor
import com.lyldz.evc.ui.theme.toColor
import kotlin.math.abs

private fun PlateColor.heightFraction(): Float = when (this) {
    PlateColor.RED, PlateColor.BLUE -> 1f
    PlateColor.YELLOW -> 0.88f
    PlateColor.GREEN -> 0.76f
    PlateColor.WHITE -> 0.62f
    PlateColor.DARK -> 0.52f
    PlateColor.GREY -> 0.42f
}

/**
 * [x] konumuna dokunulan plakanın sırası: merkezi en yakın olan. Böylece ince plaka kalın
 * komşusundan pay alır; en dıştaki ince plaka boş mile doğru [minTouch] genişliğine uzar.
 */
internal fun plateIndexAt(x: Float, start: Float, widths: List<Float>, gap: Float, minTouch: Float): Int? {
    if (widths.isEmpty()) return null
    var left = start + gap
    val centers = widths.map { width -> (left + width / 2).also { left += width + gap } }
    val end = centers.last() + maxOf(widths.last(), minTouch) / 2
    if (x < start || x > end) return null
    return centers.indices.minBy { abs(x - centers[it]) }
}

private class BarLayout(
    val shaft: Float,
    val stopper: Float,
    val gap: Float,
    val clipWidth: Float,
    val widths: List<Float>,
) {
    val start = shaft + stopper
}

/** Çizim ve dokunma aynı ölçüleri kullanır. */
private fun Density.barLayout(width: Float, plates: List<Double>, setup: Setup): BarLayout {
    val shaft = width * 0.22f
    val stopper = 10.dp.toPx()
    val clipWidth = if (setup.clipWeight > 0) 14.dp.toPx() else 0f
    val available = width - shaft - stopper - clipWidth - 8.dp.toPx()
    val natural = plates.map { 34.dp.toPx() * plateThickness(it, setup.unit) }
    val gap = if (plates.isEmpty()) 2.dp.toPx() else minOf(2.dp.toPx(), available / plates.size / 4)
    // Çok plaka varsa hepsi aynı oranda daraltılır; kalınlık sırası bozulmaz.
    val scale = if (plates.isEmpty()) 1f else minOf(1f, (available - gap * plates.size) / natural.sum())
    return BarLayout(shaft, stopper, gap, clipWidth, natural.map { it * scale })
}

private fun List<PlateCount>.expanded(): List<Double> = flatMap { count -> List(count.count) { count.weight } }

/** Barın bir ucu: mil, dayama, ağırdan hafife plakalar ve klips. Plakaya dokununca [onPlateTap]. */
@Composable
fun BarbellCanvas(
    setup: Setup,
    perSide: List<PlateCount>,
    description: String,
    onPlateTap: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val current by rememberUpdatedState(perSide)
    val currentSetup by rememberUpdatedState(setup)
    val tap by rememberUpdatedState(onPlateTap)
    val touch = Modifier.pointerInput(Unit) {
        detectTapGestures { position ->
            val plates = current.expanded()
            val layout = barLayout(size.width.toFloat(), plates, currentSetup)
            plateIndexAt(position.x, layout.start, layout.widths, layout.gap, 24.dp.toPx())
                ?.let { tap(plates[it]) }
        }
    }
    Canvas(modifier.fillMaxWidth().height(150.dp).then(touch).semantics { contentDescription = description }) {
        val middle = size.height / 2
        fun block(x: Float, width: Float, height: Float, color: androidx.compose.ui.graphics.Color, radius: Float) {
            drawRoundRect(color, Offset(x, middle - height / 2), Size(width, height), CornerRadius(radius))
        }

        val plates = perSide.expanded()
        val layout = barLayout(size.width, plates, setup)
        val shaft = layout.shaft
        val stopper = layout.stopper
        val start = layout.start
        val gap = layout.gap
        val clipWidth = layout.clipWidth
        block(0f, shaft, 10.dp.toPx(), EvcMutedText, 2.dp.toPx())
        block(shaft, stopper, 34.dp.toPx(), EvcMutedText, 3.dp.toPx())
        block(start, size.width - start, 16.dp.toPx(), EvcBorderSteel, 4.dp.toPx())

        var x = start + gap
        plates.forEachIndexed { index, weight ->
            val plateWidth = layout.widths[index]
            val color = plateColor(weight, setup.unit)
            val height = size.height * color.heightFraction()
            val radius = CornerRadius(4.dp.toPx())
            val topLeft = Offset(x, middle - height / 2)
            drawRoundRect(color.toColor(), topLeft, Size(plateWidth, height), radius)
            drawRoundRect(EvcMutedText, topLeft, Size(plateWidth, height), radius, style = Stroke(1.dp.toPx()))

            val text = measurer.measure(
                formatWeight(weight),
                TextStyle(color = color.onColor(), fontSize = 9.sp, fontWeight = FontWeight.Bold),
            )
            if (text.size.height <= plateWidth + 2.dp.toPx() && text.size.width <= height) {
                val center = Offset(x + plateWidth / 2, middle)
                rotate(-90f, center) {
                    drawText(text, topLeft = center - Offset(text.size.width / 2f, text.size.height / 2f))
                }
            }
            x += plateWidth + gap
        }
        if (clipWidth > 0) block(x, clipWidth, 30.dp.toPx(), EvcSignalAmber, 3.dp.toPx())
    }
}

/** Küçük plaka diski: renkli yüz, iç halka ve göbek deliği. */
@Composable
fun PlateDisc(color: PlateColor, modifier: Modifier = Modifier) {
    Canvas(modifier.size(40.dp)) {
        val radius = size.minDimension / 2
        drawCircle(color.toColor(), radius)
        drawCircle(EvcMutedText, radius - 0.5.dp.toPx(), style = Stroke(1.dp.toPx()))
        drawCircle(color.onColor().copy(alpha = 0.35f), radius * 0.62f, style = Stroke(1.5.dp.toPx()))
        drawCircle(EvcMutedText, radius * 0.28f)
        drawCircle(EvcAnodizedDark, radius * 0.17f)
    }
}

/** Envanter satırı: disk, ağırlık, çift sayısı. 0 çift soluk görünür. */
@Composable
fun PlateRow(setup: Setup, plate: Plate, onPairs: (Int) -> Unit, onDelete: (() -> Unit)? = null) {
    val label = "${formatWeight(plate.weight)} ${setup.unit.label}"
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        val dim = Modifier.alpha(if (plate.pairs == 0) 0.35f else 1f)
        PlateDisc(plateColor(plate.weight, setup.unit), dim)
        Text(
            label,
            modifier = dim.padding(start = 12.dp).weight(1f),
            style = MaterialTheme.typography.titleMedium,
        )
        if (onDelete != null) IconAction(R.drawable.ic_delete, "$label plakasını sil", onDelete)
        StepButton("−", "$label çift azalt", { onPairs(plate.pairs - 1) }, plate.pairs > 0)
        Text(
            "${plate.pairs}",
            modifier = Modifier.padding(horizontal = 14.dp),
            style = MaterialTheme.typography.titleLarge,
        )
        StepButton("+", "$label çift artır", { onPairs(plate.pairs + 1) }, plate.pairs < MAX_PAIRS)
    }
}
