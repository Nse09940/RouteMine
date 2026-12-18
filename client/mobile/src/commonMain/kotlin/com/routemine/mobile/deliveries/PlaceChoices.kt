package com.routemine.mobile.deliveries

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.routemine.mobile.ui.*

@Composable
internal fun PlaceChoices(selected: Point?, choose: (Point) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = maxWidth / LocalDensity.current.fontScale
        val compact = width < 375.dp
        val stacked = width < 246.dp
        val shape = MaterialTheme.shapes.small
        FlowRow(
            Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            maxItemsInEachRow = if (stacked) 1 else 3,
        ) {
            Point.places.forEach { (name, point) ->
                val active = point == selected
                val title = name.substringBefore(" · ")
                val icon = when (title) {
                    "Офис" -> "office"
                    "Магазин" -> "shop"
                    else -> "orders"
                }
                val tint = if (active) PressedBlue else Ink
                Row(
                    Modifier.weight(1f).clip(shape).background(if (active) Sky else Paper)
                        .border(if (active) 2.dp else 1.dp, if (active) Blue else Line, shape)
                        .selectable(active, role = Role.RadioButton) { choose(point) }
                        .semantics { contentDescription = name }
                        .heightIn(min = 54.dp).padding(horizontal = 4.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (stacked || width >= 480.dp) Symbol(if (active) "check" else icon, if (active) Blue else Muted)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (!stacked && width < 480.dp) Symbol(if (active) "check" else icon, if (active) Blue else Muted)
                        Text(title, color = tint, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        if (!compact || stacked) {
                            Text(name.substringAfter(" · "), style = MaterialTheme.typography.bodySmall, color = if (active) PressedBlue else Muted)
                        }
                    }
                }
            }
        }
    }
}
