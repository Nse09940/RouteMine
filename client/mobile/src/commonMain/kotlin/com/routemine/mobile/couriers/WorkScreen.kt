package com.routemine.mobile.couriers

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.routemine.mobile.deliveries.Delivery
import com.routemine.mobile.deliveries.RecipientPhone
import com.routemine.mobile.deliveries.validCode
import com.routemine.mobile.maps.Dropoff
import com.routemine.mobile.maps.MapButton
import com.routemine.mobile.maps.MapPin
import com.routemine.mobile.maps.WalkingPath
import com.routemine.mobile.maps.RouteSnapshot
import com.routemine.mobile.maps.LocationMap
import com.routemine.mobile.maps.WalkingControls
import com.routemine.mobile.maps.tileClient
import com.routemine.mobile.routes.Stops
import com.routemine.mobile.ui.*

@Composable
internal fun WorkScreen(model: WorkViewModel) {
    val state by model.request.collectAsStateWithLifecycle()
    val work by model.work.collectAsStateWithLifecycle()
    val path by model.path.collectAsStateWithLifecycle()
    val notice by model.notice.collectAsStateWithLifecycle()
    LaunchedEffect(model) { if (work == null || state.code == "SESSION_EXPIRED") model.load() }
    val enabled = state.pending == null && !state.uncertain
    Page("Моя смена", state, reload = model::load) {
        notice?.let { message -> item { Badge(message) } }
        val data = work ?: return@Page
        if (!data.shiftOpen) {
            item {
                Panel {
                    Title("Готовы к работе?")
                    Note("Откройте смену, чтобы диспетчер смог назначить вам маршрут.")
                    Action("Открыть смену", enabled) { model.shift(true) }
                }
            }
            return@Page
        }
        val route = data.route
        if (route != null) {
            item(key = "route-${route.id}") {
                val pins = data.mapPins
                val points = pins.map { it.point }
                val walking = path?.takeIf { it.points == points } ?: remember(points) { WalkingPath(points) }
                RouteOverview(pins, walking, data.completedStops, data.stops.size, route.status == "CONFIRMED")
            }
            when {
                route.status == "CONFIRMED" -> item {
                    ConfirmAction("Начать маршрут", "Приступить к выполнению маршрута?", enabled = enabled) {
                        model.start(route.id)
                    }
                }
                data.current != null -> item(key = data.current.id + data.current.status) {
                    TaskCard(data.current, model, state, enabled)
                }
                data.next != null -> item { Empty("Данные изменились", "Обновите смену для проверки заказов.") }
                data.returns.isEmpty() -> item {
                    ConfirmAction("Завершить маршрут", "Все остановки пройдены. Завершить маршрут?", enabled = enabled) {
                        model.complete(route.id)
                    }
                }
            }
        } else if (data.canClose) {
            item {
                Panel {
                    Badge("На смене")
                    Title("Маршрут пока не назначен")
                    Note("После назначения нажмите на круговую стрелку вверху.")
                }
            }
        }
        data.returns.forEach { order ->
            item {
                Panel {
                    Title("Верните заказ отправителю")
                    Text(order.description)
                    Note(order.pickup.label)
                    ConfirmAction("Подтвердить возврат", "Заказ уже у отправителя?", enabled = enabled) {
                        model.transition(order.id, "return")
                    }
                }
            }
        }
        data.standalone.firstOrNull()?.let { order ->
            item(key = order.id + order.status) { TaskCard(order, model, state, enabled) }
        }
        if (route != null) {
            item { Stops(route, data.deliveries, data.completedStops) }
        }
        if (data.canClose) item {
            ConfirmAction("Закрыть смену", "Завершить работу на сегодня?", enabled = enabled) { model.shift(false) }
        }
    }
}

@Composable
private fun RouteOverview(pins: List<MapPin>, path: WalkingPath, completed: Int, total: Int, overview: Boolean) {
    val title = when {
        overview -> "Мой маршрут"
        pins.isEmpty() -> "Остановки пройдены"
        else -> "Текущий этап"
    }
    val open = remember { mutableStateOf(false) }
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { Title(title) }
            Badge("Пройдено $completed из $total", tint = Green)
        }
        LinearProgressIndicator(
            progress = { completed.toFloat() / total.coerceAtLeast(1) },
            modifier = Modifier.fillMaxWidth(), color = Blue, trackColor = Sky,
        )
        if (pins.isNotEmpty()) {
            RouteSnapshot(tileClient(), pins, path) { open.value = true }
            val next = pins.firstOrNull { it.next }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    if (next != null) {
                        val action = if (next.color == Blue) "Забрать" else "Вручить"
                        Text("Далее · $action", color = PressedBlue, style = MaterialTheme.typography.labelLarge)
                        Title(next.point.label)
                    } else Title("Остановки пройдены")
                }
                TextButton(onClick = { open.value = true }) {
                    Symbol("map", Blue)
                    Spacer(Modifier.width(6.dp))
                    Text("Развернуть")
                }
            }
            if (pins.size > 1) {
                if (path.hasPath) WalkingControls(path) else Note("Остановки по одному адресу")
            }
            if (open.value) LocationMap(title, { open.value = false }, pins, walkingPath = path)
        }
    }
}

@Composable
private fun TaskCard(order: Delivery, model: WorkViewModel, state: RequestModel.State, enabled: Boolean) {
    val pickup = order.status == "ASSIGNED"
    Panel {
        DeliveryBadge(order.status)
        val location = if (pickup) order.pickup else order.dropoff
        Title(when (order.status) {
            "ASSIGNED" -> "Заберите заказ"
            "PICKED_UP" -> "Отправляйтесь к получателю"
            else -> "Вручите заказ"
        })
        Text(location.label, style = MaterialTheme.typography.titleLarge)
        Note("${order.description} · № ${order.number} · ${weight(order.weightGrams)}")
        MapButton("Открыть на карте", if (pickup) "Забрать заказ" else "Вручить заказ",
            listOf(MapPin(location, "1", if (pickup) Blue else Dropoff)))
        Text(order.recipientName)
        RecipientPhone(order.recipientPhone)
        when (order.status) {
            "ASSIGNED" -> {
                ConfirmAction("Забрать заказ", "Посылка у вас?", enabled = enabled) { model.transition(order.id, "pickup") }
                ConfirmAction("Не удалось забрать", "Завершить заказ без забора?", true, enabled) {
                    model.transition(order.id, "pickup-failed")
                }
            }
            "PICKED_UP" -> ConfirmAction("Выехать к получателю", "Отметить заказ № ${order.number} как «В пути»?", enabled = enabled) {
                model.transition(order.id, "in-transit")
            }
            "IN_TRANSIT" -> {
                val code by model.code.collectAsStateWithLifecycle()
                val error = if (code.isNotEmpty() && !validCode(code)) "Введите от 4 до 8 цифр." else null
                Field("Код получателя", code, state.field("confirmationCode", error), KeyboardType.Number) {
                    model.code.value = it
                    model.clearError()
                }
                ConfirmAction("Подтвердить вручение", "Заказ передан получателю?", enabled = enabled && validCode(code)) {
                    model.deliver(order.id)
                }
                ConfirmAction("Не удалось вручить", "Отметить неудачу? Посылку нужно будет вернуть.", true, enabled) {
                    model.transition(order.id, "delivery-failed")
                }
            }
        }
    }
}
