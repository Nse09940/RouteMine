package com.routemine.mobile.couriers

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.routemine.mobile.ui.*

@Composable
internal fun CouriersScreen(model: CouriersViewModel, create: () -> Unit, open: (String) -> Unit) {
    val state by model.request.collectAsStateWithLifecycle()
    val couriers by model.items.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("Все") }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.load() }
    val found = couriers.orEmpty().filter { it.name.contains(query.trim(), true) }
    val groups = mapOf("Все" to found, "На смене" to found.filter { it.shiftOpen })
    val visible = groups.getValue(filter)
    Page("Курьеры", state, reload = model::load, createLabel = "Добавить курьера", create = create) {
        if (couriers?.isEmpty() == true) {
            item { Empty("Курьеров пока нет", "Создайте аккаунт и передайте курьеру данные для входа.") }
        } else if (couriers != null) {
            item {
                FilterRow(query, "Имя курьера", { query = it }, groups.mapValues { it.value.size }, filter) { filter = it }
            }
            if (visible.isEmpty()) item { Empty("Курьеры не найдены", "Измените запрос или выберите другой фильтр.") }
        }
        items(visible, key = { it.id }) { courier ->
            Panel(Modifier.clickable(onClickLabel = "Открыть профиль курьера") { open(courier.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Avatar(courier.name)
                    Column(Modifier.weight(1f)) {
                        Title(courier.name)
                        if (Wide.current) Note("До ${weight(courier.maxWeightGrams)}")
                        else FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            Note("До ${weight(courier.maxWeightGrams)}")
                            ShiftBadge(courier.shiftOpen)
                        }
                    }
                    if (Wide.current) ShiftBadge(courier.shiftOpen)
                    Symbol("next", Muted)
                }
            }
        }
    }
}

@Composable
internal fun ShiftBadge(open: Boolean) {
    Badge(if (open) "На смене" else "Смена закрыта", tint = if (open) Green else Muted)
}
