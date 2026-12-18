package com.routemine.mobile.deliveries

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import com.routemine.mobile.maps.LocationMap
import com.routemine.mobile.ui.*

@Composable
internal fun PointField(title: String, input: PointInput, showError: Boolean, edit: (PointInput) -> Unit) {
    val open = remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val hasInput = input.latitude.isNotEmpty() || input.longitude.isNotEmpty()
    val manual = rememberSaveable { mutableStateOf(hasInput && input.point == null) }
    val expand = manual.value
    fun choose(point: Point) {
        focus.clearFocus()
        edit(PointInput(point))
        manual.value = false
        open.value = false
    }
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
        Title(title)
        input.point?.takeIf { it in Point.places.values }?.let { Note(it.label.substringAfter(" · ")) }
    }
    if (!expand) input.point?.takeUnless { it in Point.places.values }?.let { Note(it.label) }
    PlaceChoices(input.point, ::choose)
    if (!expand && hasInput && input.point == null) Note("Проверьте введённые координаты")
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compact = maxWidth / LocalDensity.current.fontScale < 340.dp
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = {
                    focus.clearFocus()
                    open.value = true
                },
                shape = MaterialTheme.shapes.small,
                contentPadding = PaddingValues(horizontal = 14.dp),
            ) {
                Symbol("map", PressedBlue)
                Spacer(Modifier.width(6.dp))
                Text(if (compact) "На карте" else "Выбрать на карте")
            }
            TextButton(onClick = {
                focus.clearFocus()
                manual.value = !expand
            }) {
                Text(if (expand) "Скрыть поля" else "Координаты")
            }
        }
    }
    if (open.value) LocationMap(title, { open.value = false }, initial = input.point, select = ::choose)
    if (expand) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                Field("Широта", input.latitude) { edit(input.copy(latitude = it)) }
            }
            Box(Modifier.weight(1f)) {
                Field("Долгота", input.longitude) { edit(input.copy(longitude = it)) }
            }
        }
    }
    if (input.point == null && (showError || input.latitude.isNotEmpty() && input.longitude.isNotEmpty())) {
        Text(if (hasInput) "Широта от −90 до 90, долгота от −180 до 180." else "Выберите место или введите координаты.",
            color = MaterialTheme.colorScheme.error)
    }
}
