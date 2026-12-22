package com.lyldz.evc.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lyldz.evc.domain.parseWeight

@Composable
private fun FormDialog(
    title: String,
    confirmEnabled: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { content() } },
        confirmButton = { TextButton(onClick = onConfirm, enabled = confirmEnabled) { Text("Tamam") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } },
    )
}

/** Ad girişi; [extra] ek seçenekler (ör. birim) için. */
@Composable
fun NameDialog(
    title: String,
    initial: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    extra: @Composable () -> Unit = {},
) {
    var name by rememberSaveable { mutableStateOf(initial) }
    FormDialog(title, name.isNotBlank(), { onConfirm(name) }, onDismiss) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(32) },
            label = { Text("Ad") },
            singleLine = true,
        )
        extra()
    }
}

/** Ağırlık girişi (çark ya da elle); [allowZero] klips için, [valid] ek aralık doğrulaması. */
@Composable
fun NumberDialog(
    title: String,
    label: String,
    step: Double,
    onConfirm: (Double) -> Unit,
    onDismiss: () -> Unit,
    allowZero: Boolean = false,
    initial: String = "",
    valid: (Double) -> Boolean = { true },
) {
    var text by rememberSaveable { mutableStateOf(initial) }
    val value = parseWeight(text)?.takeIf { (it > 0 || allowZero) && valid(it) }
    FormDialog(title, value != null, { value?.let(onConfirm) }, onDismiss) {
        WeightWheel(label, text, step, { text = it }, Modifier.fillMaxWidth())
    }
}

/** Tam sayı girişi (ör. doğum yılı); [range] dışındaki değerlerde onay kapalıdır. */
@Composable
fun IntDialog(
    title: String,
    label: String,
    initial: String,
    range: IntRange,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(initial) }
    val value = text.toIntOrNull()?.takeIf { it in range }
    FormDialog(title, value != null, { value?.let(onConfirm) }, onDismiss) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it.filter(Char::isDigit).take(4) },
            label = { Text(label) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
    }
}
