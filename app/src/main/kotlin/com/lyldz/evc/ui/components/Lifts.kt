package com.lyldz.evc.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.lyldz.evc.R
import com.lyldz.evc.domain.Lift

val Lift.icon: Int
    get() = when (this) {
        Lift.SQUAT -> R.drawable.ic_lift_squat
        Lift.BENCH -> R.drawable.ic_lift_bench
        Lift.DEADLIFT -> R.drawable.ic_lift_deadlift
        Lift.OHP -> R.drawable.ic_lift_ohp
    }

/** Silüetli hareket seçici; [withAll] ise başta "Tümü" (null) vardır. */
@Composable
fun LiftSegments(selected: Lift?, withAll: Boolean = false, onSelect: (Lift?) -> Unit) {
    val options: List<Lift?> = if (withAll) listOf<Lift?>(null) + Lift.entries else Lift.entries
    SlidingSegments(
        count = options.size,
        selected = options.indexOf(selected),
        onSelect = { onSelect(options[it]) },
        modifier = Modifier.fillMaxWidth(),
        height = 64.dp,
    ) { index, color ->
        val lift = options[index]
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (lift != null) {
                Icon(painterResource(lift.icon), contentDescription = null, modifier = Modifier.size(32.dp), tint = color)
            }
            Text(lift?.title ?: "Tümü", color = color, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}
