package com.lyldz.evc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lyldz.evc.data.REPS_RANGE
import com.lyldz.evc.domain.MAX_WEIGHT
import com.lyldz.evc.domain.RPE_STEPS
import com.lyldz.evc.domain.formatWeight
import com.lyldz.evc.domain.parseWeight
import com.lyldz.evc.domain.rirFromRpe
import com.lyldz.evc.domain.rpeFromRir
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs
import kotlin.math.floor

/**
 * Ağırlık çarkının değerleri: [step] katları. Elle yazılan ara değer ([current]) kaybolmasın diye
 * sırasına eklenir. İkinci eleman [current]'ın sırasıdır.
 */
internal fun weightWheel(current: Double?, step: Double): Pair<List<Double>, Int> {
    val grid = List(floor(MAX_WEIGHT / step + 1e-9).toInt() + 1) { it * step }
    if (current == null) return grid to 0
    val found = grid.binarySearch { if (abs(it - current) < 1e-6) 0 else it.compareTo(current) }
    if (found >= 0) return grid to found
    val at = -found - 1
    return grid.toMutableList().apply { add(at, current) } to at
}

private val ROW = 52.dp
private val DECIMAL_INPUT = Regex("""\d{0,4}([.,]\d{0,3})?""")

/**
 * Dikey sayı çarkı. Kaydırınca ya da üst/alt değere dokununca seçer; ortadaki değere dokununca
 * klavyeyle yazılır. Her adımda hafif titreşim verir.
 */
@Composable
private fun Wheel(
    label: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    text: String,
    onType: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = selected)
    val haptic = LocalHapticFeedback.current
    val focus = LocalFocusManager.current
    val rowPx = with(LocalDensity.current) { ROW.toPx() }
    var editing by remember { mutableStateOf(false) }
    // Yalnız parmakla başlayan kaydırma değer bildirir; programla kaydırma bildirmez.
    var byUser by remember { mutableStateOf(false) }
    val select by rememberUpdatedState(onSelect)
    val current by rememberUpdatedState(selected)
    val size by rememberUpdatedState(options.size)
    val centered by remember {
        derivedStateOf {
            (state.firstVisibleItemIndex + if (state.firstVisibleItemScrollOffset > rowPx / 2) 1 else 0)
                .coerceIn(0, maxOf(size - 1, 0))
        }
    }

    LaunchedEffect(state) {
        state.interactionSource.interactions.collect {
            if (it is DragInteraction.Start) {
                byUser = true
                focus.clearFocus() // sürükleme yazmayı bitirir
            }
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { centered }.collect { if (byUser) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }.collectLatest { scrolling ->
            if (!scrolling && byUser) {
                delay(80) // sürükleme ile savrulma arasındaki anlık duraklamayı atla
                byUser = false
                if (centered != current) select(centered)
            }
        }
    }
    // Değer dışarıdan değişince çark oraya gider; yakınsa kayarak.
    LaunchedEffect(selected, options.size) {
        if (!byUser) {
            if (abs(selected - state.firstVisibleItemIndex) <= 3) state.animateScrollToItem(selected)
            else state.scrollToItem(selected)
        }
    }

    fun tap(index: Int) {
        focus.clearFocus()
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        select(index)
    }

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        SectionTitle(label)
        Box(Modifier.fillMaxWidth().height(ROW * 3), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(ROW)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
            )
            LazyColumn(
                state = state,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = ROW),
                flingBehavior = rememberSnapFlingBehavior(state),
            ) {
                items(options.size) { index ->
                    val middle = index == selected
                    val description = when (index - selected) {
                        0 -> "$label değeri"
                        -1 -> "$label azalt"
                        1 -> "$label artır"
                        else -> null
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(ROW)
                            .clickable { if (middle) editing = true else tap(index) }
                            .semantics { description?.let { contentDescription = it } },
                        contentAlignment = Alignment.Center,
                    ) {
                        val big = index == centered
                        if (!(middle && editing)) {
                            Text(
                                options[index],
                                style = if (big) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleLarge,
                                color = if (big) MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
            if (editing) WheelEditor(label, text, onType) { editing = false }
        }
    }
}

/** Ortadaki satırda elle yazma; odak gidince ya da "Bitti" ile kapanır. */
@Composable
private fun WheelEditor(label: String, text: String, onType: (String) -> Unit, onClose: () -> Unit) {
    val focus = LocalFocusManager.current
    val requester = remember { FocusRequester() }
    var field by remember { mutableStateOf(TextFieldValue(text, TextRange(0, text.length))) }
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value = field,
        onValueChange = {
            if (DECIMAL_INPUT.matches(it.text)) {
                val changed = it.text != field.text
                field = it
                if (changed) onType(it.text)
            }
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.headlineLarge.copy(
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .focusRequester(requester)
            .semantics { contentDescription = "$label girişi" }
            .onFocusChanged {
                if (it.isFocused) focused = true else if (focused) onClose()
            },
    )
    LaunchedEffect(Unit) { requester.requestFocus() }
}

/** Ağırlık: çark adımı seçili yuvarlama adımıdır. */
@Composable
fun WeightWheel(
    label: String,
    value: String,
    step: Double,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val parsed = parseWeight(value)
    val (values, selected) = remember(parsed, step) { weightWheel(parsed, step) }
    val options = remember(values) { values.map { formatWeight(it) } }
    Wheel(
        label,
        options,
        selected,
        { onChange(options[it]) },
        value,
        { typed -> if (typed.isEmpty() || parseWeight(typed) != null) onChange(typed) },
        modifier,
    )
}

@Composable
fun RepsWheel(label: String, reps: Int, onReps: (Int) -> Unit, modifier: Modifier = Modifier) {
    val options = remember { REPS_RANGE.map { "$it" } }
    Wheel(
        label = label,
        options = options,
        selected = reps - REPS_RANGE.first,
        onSelect = { onReps(REPS_RANGE.first + it) },
        text = "$reps",
        onType = { typed -> typed.toIntOrNull()?.takeIf { it in REPS_RANGE }?.let(onReps) },
        modifier = modifier,
    )
}

/** RPE ya da RIR ([rir]) çarkı; değer her zaman RPE olarak bildirilir. */
@Composable
fun EffortWheel(label: String, rpe: Double, rir: Boolean, onRpe: (Double) -> Unit, modifier: Modifier = Modifier) {
    // Her iki gösterimde de sayılar küçükten büyüğe dizilir.
    val steps = remember(rir) { if (rir) RPE_STEPS.reversed() else RPE_STEPS }
    fun shown(value: Double) = formatWeight(if (rir) rirFromRpe(value) else value)
    Wheel(
        label = label,
        options = steps.map(::shown),
        selected = steps.indexOf(rpe).coerceAtLeast(0),
        onSelect = { onRpe(steps[it]) },
        text = shown(rpe),
        onType = { typed ->
            val number = parseWeight(typed) ?: return@Wheel
            val value = if (rir) rpeFromRir(number) else number
            if (value in RPE_STEPS) onRpe(value)
        },
        modifier = modifier,
    )
}

/** Çarkları yan yana dizen satır aralığı. */
val WheelSpacing = Arrangement.spacedBy(8.dp)
