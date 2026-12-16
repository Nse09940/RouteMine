package com.routemine.mobile.deliveries

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.routemine.mobile.ui.*

@Composable
internal fun PointField(title: String, input: PointInput, showError: Boolean, edit: (PointInput) -> Unit) {
    Title(title)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Point.places.forEach { (label, point) ->
            FilterChip(selected = point == input.point, onClick = { edit(PointInput(point)) }, label = { Text(label) })
        }
    }
    Note("Выберите точку или введите координаты")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f)) {
            Field("Широта", input.latitude, keyboard = KeyboardType.Text) { edit(input.copy(latitude = it)) }
        }
        Box(Modifier.weight(1f)) {
            Field("Долгота", input.longitude, keyboard = KeyboardType.Text) { edit(input.copy(longitude = it)) }
        }
    }
    if (input.point == null && (showError || input.latitude.isNotEmpty() && input.longitude.isNotEmpty())) {
        Text("Широта от −90 до 90, долгота от −180 до 180.", color = MaterialTheme.colorScheme.error)
    }
}
