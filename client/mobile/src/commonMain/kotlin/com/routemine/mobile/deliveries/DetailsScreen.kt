package com.routemine.mobile.deliveries

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.routemine.mobile.maps.Dropoff
import com.routemine.mobile.maps.MapButton
import com.routemine.mobile.maps.MapPin
import com.routemine.mobile.routes.PlanViewModel
import com.routemine.mobile.ui.*

@Composable
internal fun DetailsScreen(
    model: DeliveryViewModel,
    id: String,
    back: () -> Unit,
    plan: PlanViewModel,
    openPlan: () -> Unit,
) {
    val state by model.request.collectAsStateWithLifecycle()
    val order by model.details.collectAsStateWithLifecycle()
    val history by model.history.collectAsStateWithLifecycle()
    LaunchedEffect(id) { model.loadDetails(id) }
    val title = order?.let { "Заказ № ${it.number}" } ?: "Заказ"
    Page(title, state, back, reload = { model.loadDetails(id) }, compactHeader = true) {
        val delivery = order ?: return@Page
        item { DeliveryProgress(delivery.status, history) }
        item {
            if (Wide.current) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.weight(1f)) { DeliveryAddresses(delivery) }
                    Box(Modifier.weight(1f)) { ParcelAndRecipient(delivery) }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ParcelAndRecipient(delivery)
                    DeliveryAddresses(delivery)
                }
            }
        }
        if (delivery.status == "CREATED" && !state.uncertain && state.pending == null) {
            item { AddToPlan(plan, id, openPlan) }
        }
        if (delivery.canCancel) item {
            ConfirmAction("Отменить заказ", "Отменить заказ № ${delivery.number} без возможности восстановления?",
                destructive = true, enabled = !state.uncertain && state.pending == null) { model.cancel(id) }
        }
    }
}

private val normalStages = listOf("CREATED", "ASSIGNED", "PICKED_UP", "IN_TRANSIT", "DELIVERED")

@Composable
private fun DeliveryProgress(status: String, history: List<DeliveryEvent>) {
    val stages = when (status) {
        in normalStages -> normalStages
        "DELIVERY_FAILED", "RETURNED" -> normalStages.dropLast(1) + listOf("DELIVERY_FAILED", "RETURNED")
        else -> history.takeWhile { it.toStatus != status }.map { it.toStatus } + status
    }
    val current = stages.indexOf(status)
    var viewed by remember(status) { mutableStateOf(status) }
    val event = history.lastOrNull { it.toStatus == viewed }
    Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(Color.White).animateContentSize()) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val scale = LocalDensity.current.fontScale
            val scroll = rememberScrollState()
            val compact = maxWidth / scale < 540.dp
            val width = maxOf(maxWidth, 80.dp * scale * stages.size)
            LaunchedEffect(viewed, scroll.maxValue) {
                if (scroll.maxValue != Int.MAX_VALUE && stages.size > 1) {
                    scroll.scrollTo(scroll.maxValue * stages.indexOf(viewed) / stages.lastIndex)
                }
            }
            Box(Modifier.horizontalScroll(scroll).width(width)) {
                StepLabels(current, stages.map(::statusLabel), compact, deliveryColor(status)) {
                    viewed = stages[it]
                }
            }
        }
        HorizontalDivider(Modifier.padding(horizontal = 16.dp))
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            DeliveryBadge(viewed)
            event?.let {
                val date = it.occurredAt.take(10).split('-').reversed().joinToString(".")
                Note("$date  ·  ${it.occurredAt.drop(11).take(8)} UTC")
            }
            if (viewed != status) {
                TextButton(onClick = { viewed = status }) { Text("К текущему этапу") }
            }
        }
    }
}

@Composable
private fun ParcelAndRecipient(order: Delivery) {
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Symbol("orders", Blue)
            Box(Modifier.weight(1f)) { Title(order.description) }
            Badge(weight(order.weightGrams))
        }
        HorizontalDivider()
        Note("Получатель")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(order.recipientName)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Title(order.recipientName)
                RecipientPhone(order.recipientPhone)
            }
        }
    }
}

@Composable
private fun DeliveryAddresses(order: Delivery) {
    Panel {
        Address("Забрать", order.pickup, "1", Blue)
        Address("Доставить", order.dropoff, "2", Dropoff)
        MapButton("Показать на карте", "Заказ № ${order.number}", listOf(
            MapPin(order.pickup, "1", Blue),
            MapPin(order.dropoff, "2", Dropoff),
        ))
    }
}

@Composable
private fun Address(title: String, point: Point, number: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Badge(number, tint = color)
        Column {
            Note(title)
            Title(point.label)
        }
    }
}

@Composable
private fun AddToPlan(model: PlanViewModel, id: String, open: () -> Unit) {
    val form by model.form.collectAsStateWithLifecycle()
    val request by model.request.collectAsStateWithLifecycle()
    fun add() {
        model.addOrder(id)
        open()
    }
    when {
        request.pending != null -> Note("Проверяем маршрут…")
        request.canCheckCreation -> Action("Проверить результат в маршруте", onClick = open)
        id in form.selected -> Action("Открыть маршрут", onClick = open)
        form.selected.size >= 8 -> {
            Note("Уже выбрано 8 заказов. Уберите один из них в маршруте.")
            Action("Открыть маршрут", onClick = open)
        }
        form.draft != null -> ConfirmAction("Добавить в маршрут", "Добавить заказ? Черновик потребуется рассчитать заново.") { add() }
        else -> Action("Добавить в маршрут") { add() }
    }
}
