package com.routemine.mobile.routes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.routemine.mobile.deliveries.PointField
import com.routemine.mobile.ui.*

@Composable
internal fun PlanScreen(model: PlanViewModel, done: () -> Unit) {
    val form by model.form.collectAsStateWithLifecycle()
    val state by model.request.collectAsStateWithLifecycle()
    LaunchedEffect(model) { if (!form.loaded) model.load() }
    fun edit(input: PlanViewModel.Form) {
        model.form.value = input
        model.clearError()
    }
    val confirmed by model.confirmed.collectAsStateWithLifecycle()
    LaunchedEffect(confirmed) { if (confirmed) done() }
    val draft = form.draft
    if (draft != null) {
        val back = { edit(form.copy(draft = null)) }
        NavigationBackHandler(
            state = rememberNavigationEventState(NavigationEventInfo.None),
            isBackEnabled = !state.uncertain,
            onBackCompleted = back,
        )
        Page(
            "Маршрут",
            state,
            back = back.takeUnless { state.uncertain },
            check = model::checkDraft.takeIf { state.uncertain },
        ) {
            item {
                Panel(color = Mint) {
                    Badge("Черновик")
                    Title(form.couriers.firstOrNull { it.id == draft.courierId }?.name ?: "Курьер № ${draft.courierId.take(8)}")
                    Note("Старт · ${form.start.point?.label}")
                    Note("Проверьте остановки. Заказы будут назначены после подтверждения.")
                }
            }
            item { Stops(draft, form.orders.associateBy { it.id }) }
            item {
                ConfirmAction("Назначить маршрут", "Передать заказы курьеру?", enabled = !state.uncertain) {
                    model.confirm()
                }
            }
        }
        return
    }
    val retry = state.code?.startsWith("DEPENDENCY_") == true && !state.uncertain
    Page(
        "Маршрут",
        state,
        reload = model::load.takeUnless { state.canCheckCreation },
        check = when {
            state.canCheckCreation -> model::checkCreation
            retry -> model::calculate
            else -> model::load
        },
        checkLabel = when {
            state.canCheckCreation -> "Проверить ещё раз"
            retry -> "Повторить расчёт"
            else -> "Обновить данные"
        },
    ) {
        if (!form.loaded) return@Page
        item { Title("1. Выберите курьера") }
        if (form.couriers.isEmpty()) {
            item { Empty("Нет открытых смен", "Попросите курьера открыть смену, затем обновите данные.") }
        }
        items(form.couriers, key = { it.id }) { courier ->
            val selected = form.courierId == courier.id
            Panel(Modifier.clickable { edit(form.copy(courierId = courier.id)) }, if (selected) Mint else Color.White) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    RadioButton(selected, onClick = null)
                    Column {
                        Title(courier.name)
                        Note("До ${courier.maxWeightGrams} г")
                    }
                }
            }
        }
        item { Title("2. Выберите заказы · ${form.selected.size} из 8") }
        if (form.orders.isEmpty()) item { Empty("Нет новых заказов", "Создайте заказ во вкладке «Заказы».") }
        items(form.orders, key = { it.id }) { order ->
            val selected = order.id in form.selected
            val enabled = selected || form.selected.size < 8
            Panel(Modifier.clickable(enabled = enabled) {
                edit(form.copy(selected = if (selected) form.selected - order.id else form.selected + order.id))
            }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Checkbox(selected, onCheckedChange = null, enabled = enabled)
                    Column {
                        Title(order.description)
                        Note("${order.recipientName} · ${order.weightGrams} г")
                        Note("${order.pickup.label} → ${order.dropoff.label}")
                    }
                }
            }
        }
        item { Panel { PointField("3. Точка старта", form.start, false) { edit(form.copy(start = it)) } } }
        item { Action("Рассчитать маршрут", form.ready && !state.uncertain, model::calculate) }
    }
}
