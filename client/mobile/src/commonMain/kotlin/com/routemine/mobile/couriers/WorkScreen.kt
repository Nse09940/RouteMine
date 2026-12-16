package com.routemine.mobile.couriers

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.routemine.mobile.deliveries.Delivery
import com.routemine.mobile.deliveries.statusLabel
import com.routemine.mobile.deliveries.validCode
import com.routemine.mobile.routes.Stops
import com.routemine.mobile.ui.*

@Composable
internal fun WorkScreen(model: WorkViewModel) {
    val state by model.request.collectAsStateWithLifecycle()
    val work by model.work.collectAsStateWithLifecycle()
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
            item {
                Panel(color = Ink) {
                    Badge("На смене")
                    Text("Мой маршрут", color = Color.White, style = MaterialTheme.typography.headlineSmall)
                    Text("Пройдено ${data.completedStops} из ${data.stops.size} остановок", color = Mint)
                    LinearProgressIndicator(
                        progress = { data.completedStops.toFloat() / data.stops.size.coerceAtLeast(1) },
                        color = Mint,
                        trackColor = Muted,
                    )
                }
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
                    Note("После назначения диспетчером нажмите «Обновить».")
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
        if (route != null) item { Stops(route, data.deliveries, data.completedStops) }
        if (data.canClose) item {
            ConfirmAction("Закрыть смену", "Завершить работу на сегодня?", enabled = enabled) { model.shift(false) }
        }
    }
}

@Composable
private fun TaskCard(order: Delivery, model: WorkViewModel, state: RequestModel.State, enabled: Boolean) {
    val pickup = order.status == "ASSIGNED"
    Panel {
        Badge(statusLabel(order.status))
        Title(if (pickup) "Заберите заказ" else "Доставьте заказ")
        Text(order.description)
        Note("№ ${order.number} · ${order.weightGrams} г")
        HorizontalDivider()
        Title(if (pickup) order.pickup.label else order.dropoff.label)
        Note("${order.recipientName} · ${order.recipientPhone}")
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
