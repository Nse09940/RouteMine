package com.routemine.mobile.deliveries

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.routemine.mobile.ui.*

@Composable
internal fun DeliveriesScreen(model: DeliveryViewModel, create: () -> Unit, open: (String) -> Unit) {
    val state by model.request.collectAsStateWithLifecycle()
    val items by model.items.collectAsStateWithLifecycle()
    val filter = rememberSaveable { mutableStateOf("Все") }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.load() }
    val visible = items.orEmpty().filter {
        when (filter.value) {
            "Новые" -> it.status == "CREATED"
            "В работе" -> !it.finished && it.status != "CREATED"
            "Завершённые" -> it.finished
            else -> true
        }
    }
    Page("Заказы", state, reload = model::load) {
        item { Action("Создать заказ", onClick = create) }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Все", "Новые", "В работе", "Завершённые").forEach { label ->
                    FilterChip(selected = filter.value == label, onClick = { filter.value = label }, label = { Text(label) })
                }
            }
        }
        if (items != null && visible.isEmpty()) {
            item {
                if (items.isNullOrEmpty()) Empty("Заказов пока нет", "Создайте первый заказ и добавьте его в маршрут.")
                else Empty("Заказы не найдены", "Выберите другой фильтр.")
            }
        }
        items(visible, key = { it.id }) { order ->
            Panel(Modifier.clickable { open(order.id) }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("№ ${order.number}", Modifier.weight(1f), color = Muted)
                    Badge(statusLabel(order.status), !order.finished || order.status == "DELIVERED")
                }
                Title(order.description)
                Note("${order.recipientName}  ·  ${order.weightGrams} г")
                HorizontalDivider()
                Text("${order.pickup.label}  →  ${order.dropoff.label}", style = MaterialTheme.typography.bodyMedium)
                Text("Открыть заказ  ›", color = Teal, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
