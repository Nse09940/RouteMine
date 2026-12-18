package com.routemine.mobile.couriers

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.routemine.mobile.auth.ProfileMetrics
import com.routemine.mobile.deliveries.DeliveryCard
import com.routemine.mobile.ui.*

@Composable
internal fun CourierDetailsScreen(model: CouriersViewModel, id: String, back: () -> Unit, openOrder: (String) -> Unit) {
    val state by model.request.collectAsStateWithLifecycle()
    val couriers by model.items.collectAsStateWithLifecycle()
    val orders by model.orders.collectAsStateWithLifecycle()
    var filter by rememberSaveable(id) { mutableStateOf<String?>(null) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.loadDetails(id) }
    val courier = couriers?.firstOrNull { it.id == id }
    val carried = remember(orders) {
        orders?.sumOf {
            when (it.status) {
                "PICKED_UP", "IN_TRANSIT", "DELIVERY_FAILED" -> it.weightGrams
                else -> 0L
            }
        }
    }
    Page("Профиль курьера", state, back, reload = { model.loadDetails(id) }, compactHeader = true) {
        if (courier == null) {
            if (couriers != null) item { Empty("Курьер не найден", "Вернитесь к списку и выберите другого курьера.") }
            return@Page
        }
        item { CourierSummary(courier, carried) }
        val assigned = orders ?: return@Page
        val (finished, active) = assigned.partition { it.finished }
        item { Title("За всё время") }
        item {
            ProfileMetrics(
                listOf(
                    "Всего заказов" to assigned.size.toLong(),
                    "Доставлено" to finished.count { it.status == "DELIVERED" }.toLong(),
                    "Возвращено" to finished.count { it.status == "RETURNED" }.toLong(),
                ),
            )
        }
        if (assigned.isEmpty()) {
            item { Empty("Заказов пока нет", "Здесь появятся заказы, назначенные курьеру.") }
            return@Page
        }
        val selected = filter ?: if (active.isEmpty()) "Завершённые" else "В работе"
        val visible = if (selected == "В работе") active else finished
        item {
            CountFilters(mapOf("В работе" to active.size, "Завершённые" to finished.size), selected) { filter = it }
        }
        if (visible.isEmpty()) {
            item { Note(if (selected == "В работе") "Нет заказов в работе" else "Нет завершённых заказов") }
        }
        items(visible, key = { it.id }) { DeliveryCard(it, openOrder) }
    }
}

@Composable
private fun CourierSummary(courier: CreateCourier.Response, carried: Long?) {
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Avatar(courier.name, large = true)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Title(courier.name)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    ShiftBadge(courier.shiftOpen)
                    if (courier.shiftOpen) {
                        Note(if (courier.availableForRoute) "Можно назначить маршрут" else "Новый маршрут пока недоступен")
                    }
                }
            }
        }
        val limit = courier.maxWeightGrams
        if (courier.shiftOpen && carried != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Note("Груз у курьера")
                Text("${weight(carried)} из ${weight(limit)}", style = MaterialTheme.typography.labelLarge)
            }
            LinearProgressIndicator(
                progress = { carried.toFloat() / limit.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth(), color = Blue, trackColor = Sky,
            )
        } else {
            Note("Грузоподъёмность · ${weight(limit)}")
        }
    }
}
