package com.routemine.mobile.deliveries

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.routemine.mobile.ui.*

internal fun Delivery.matches(query: String): Boolean {
    val term = query.trim()
    return number.contains(term.removePrefix("№").trim(), true) || description.contains(term, true) || recipientName.contains(term, true)
}

@Composable
internal fun DeliveriesScreen(model: DeliveryViewModel, create: () -> Unit, open: (String) -> Unit) {
    val state by model.request.collectAsStateWithLifecycle()
    val orders by model.items.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf("Все") }
    var query by rememberSaveable { mutableStateOf("") }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.load() }
    val groups = remember(orders, query) {
        val found = orders.orEmpty().filter { it.matches(query) }
        mapOf(
            "Все" to found,
            "Новые" to found.filter { it.status == "CREATED" },
            "В работе" to found.filter { !it.finished && it.status != "CREATED" },
            "Завершённые" to found.filter { it.finished },
        )
    }
    val visible = groups.getValue(filter)
    Page("Заказы", state, reload = model::load, createLabel = "Создать заказ", create = create) {
        if (!orders.isNullOrEmpty()) {
            item {
                FilterRow(
                    query, "Номер, описание или получатель", { query = it },
                    groups.mapValues { it.value.size }, filter,
                ) { filter = it }
            }
        }
        if (orders != null && visible.isEmpty()) {
            item {
                if (orders.isNullOrEmpty()) Empty("Заказов пока нет", "Создайте первый заказ и добавьте его в маршрут.")
                else Empty("Заказы не найдены", "Измените запрос или выберите другой фильтр.")
            }
        }
        items(visible, key = { it.id }) { order ->
            DeliveryCard(order, open)
        }
    }
}

@Composable
internal fun DeliveryCard(order: Delivery, open: (String) -> Unit) {
    Panel(Modifier.clickable(onClickLabel = "Открыть заказ") { open(order.id) }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Title(order.description)
                Note("№ ${order.number}  ·  ${order.recipientName}  ·  ${weight(order.weightGrams)}")
            }
            DeliveryBadge(order.status)
            if (Wide.current) Symbol("next", Muted)
        }
        Text("${order.pickup.label}  →  ${order.dropoff.label}", style = MaterialTheme.typography.bodyMedium)
    }
}
