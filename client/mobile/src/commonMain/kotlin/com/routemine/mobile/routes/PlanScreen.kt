package com.routemine.mobile.routes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.routemine.mobile.deliveries.PointField
import com.routemine.mobile.deliveries.matches
import com.routemine.mobile.routes.PlanViewModel.Form
import com.routemine.mobile.routes.PlanViewModel.Step
import com.routemine.mobile.ui.*

@Composable
internal fun PlanScreen(model: PlanViewModel, done: () -> Unit) {
    val form by model.form.collectAsStateWithLifecycle()
    val state by model.request.collectAsStateWithLifecycle()
    val confirmed by model.confirmed.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.load() }
    LaunchedEffect(confirmed) {
        if (confirmed) {
            done()
            model.reset()
        }
    }
    val editable = state.pending == null && !state.canCheckCreation
    fun back() {
        if (form.step != Step.COURIER) model.edit(form.copy(step = Step.entries[form.step.ordinal - 1], draft = null))
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = form.step != Step.COURIER && editable,
        onBackCompleted = ::back,
    )
    if (state.pending != null && state.blocking) Feedback(state)
    val retry = state.code?.startsWith("DEPENDENCY_") == true && !state.uncertain
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        PageHeader("Маршрут", state, reload = model::load.takeUnless { state.canCheckCreation }, inset = false)
        if (!form.loaded && state.error == null) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            return@Column
        }
        WizardSteps(form.step.ordinal, Step.entries.map { it.title })
        Row(Modifier.weight(1f).padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            key(form.step) {
                val enter = remember { Animatable(0f) }
                LaunchedEffect(Unit) { enter.animateTo(1f, tween(190)) }
                val step = form.step
                val list = rememberLazyListState()
                LaunchedEffect(state.error, form.notice) {
                    if (state.error != null || form.notice != null) list.scrollToItem(0)
                }
                var search by remember { mutableStateOf("") }
                LazyColumn(
                    Modifier.weight(1f).fillMaxHeight().graphicsLayer {
                        alpha = enter.value
                        translationY = 10.dp.toPx() * (1f - enter.value)
                    },
                    state = list,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    if (state.error != null) item {
                        Feedback(
                            state,
                            when {
                                state.uncertain && form.draft != null -> model::checkDraft
                                state.canCheckCreation -> model::checkCreation
                                retry -> model::calculate
                                else -> model::load
                            },
                            when {
                                state.canCheckCreation -> "Проверить ещё раз"
                                retry -> "Повторить расчёт"
                                else -> "Обновить данные"
                            },
                        )
                    }
                    form.notice?.let { message -> item { Text(message, color = Amber) } }
                    if (!form.loaded) return@LazyColumn
                    when (step) {
                        Step.COURIER -> courierStep(form, editable, search, model::edit) { search = it }
                        Step.ORDERS -> ordersStep(form, editable, search, model::edit) { search = it }
                        Step.START -> {
                            item {
                                Title("Откуда начнётся маршрут?")
                                Note("Укажите, где курьер будет перед первым забором.")
                            }
                            item {
                                Panel { PointField("Точка старта", form.start, false) { model.edit(form.copy(start = it)) } }
                            }
                        }
                        Step.REVIEW -> {
                            item {
                                Title("Проверьте маршрут")
                                Note("После подтверждения заказы появятся у курьера.")
                            }
                            item {
                                if (!Wide.current) Panel {
                                    Title(form.couriers.firstOrNull { it.id == form.courierId }?.name ?: "Курьер")
                                    Note("Заказов: ${form.selected.size} · Старт: ${form.start.point?.label}")
                                }
                            }
                            form.draft?.let { draft -> item { Stops(draft, form.orders.associateBy { it.id }) } }
                        }
                    }
                }
            }
            if (Wide.current) {
                Column(Modifier.width(264.dp).verticalScroll(rememberScrollState())) { Summary(form) }
            }
        }
        if (form.loaded) {
            WizardActions(form.step != Step.COURIER, editable, ::back) {
                when (form.step) {
                    Step.COURIER -> Action("К заказам", editable && form.courierId != null) { model.edit(form.copy(step = Step.ORDERS)) }
                    Step.ORDERS -> Action("К точке старта", editable && form.selected.isNotEmpty()) { model.edit(form.copy(step = Step.START)) }
                    Step.START -> Action("Рассчитать маршрут", form.ready && state.pending == null && !state.uncertain, model::calculate)
                    Step.REVIEW -> ConfirmAction("Назначить маршрут", "Передать заказы курьеру?", enabled = editable) { model.confirm() }
                }
            }
        }
    }
}

private fun LazyListScope.courierStep(
    form: Form,
    editable: Boolean,
    search: String,
    edit: (Form) -> Unit,
    onQuery: (String) -> Unit,
) {
    item {
        Title("Кто повезёт заказы?")
        Note("Выберите свободного курьера с открытой сменой.")
    }
    if (form.couriers.isEmpty()) {
        item { Empty("Нет свободных курьеров", "Дождитесь открытия смены или завершения маршрута и обновите список.") }
    } else {
        item { SearchField(search, "Имя курьера", onQuery) }
        val found = form.couriers.filter { it.name.contains(search.trim(), true) }
        if (found.isEmpty()) item { Note("Курьеры не найдены") }
        items(found, key = { it.id }) { courier ->
            val selected = form.courierId == courier.id
            Panel(Modifier.selectable(selected, editable, Role.RadioButton) {
                edit(form.copy(courierId = courier.id))
            }, if (selected) Sky else Color.White) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Avatar(courier.name)
                    Column(Modifier.weight(1f)) {
                        Title(courier.name)
                        Note("До ${weight(courier.maxWeightGrams)}")
                    }
                    RadioButton(selected, onClick = null)
                }
            }
        }
    }
}

private fun LazyListScope.ordersStep(
    form: Form,
    editable: Boolean,
    search: String,
    edit: (Form) -> Unit,
    onQuery: (String) -> Unit,
) {
    item {
        Title("Выбрано ${form.selected.size} из 8")
        Note("Отметьте заказы для одного маршрута. Порядок остановок рассчитаем автоматически.")
    }
    if (form.orders.isEmpty()) {
        item { Empty("Нет новых заказов", "Создайте заказ во вкладке «Заказы».") }
    } else {
        item { SearchField(search, "Номер, описание или получатель", onQuery) }
        val found = form.orders.filter { it.matches(search) }
        if (found.isEmpty()) item { Note("Заказы не найдены") }
        items(found, key = { it.id }) { order ->
            val selected = order.id in form.selected
            val enabled = editable && (selected || form.selected.size < 8)
            Panel(Modifier.toggleable(selected, enabled, Role.Checkbox) {
                edit(form.copy(selected = if (it) form.selected + order.id else form.selected - order.id))
            }, if (selected) Sky else Color.White) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Title(order.description)
                        Note("№ ${order.number} · ${order.recipientName} · ${weight(order.weightGrams)}")
                        Note("${order.pickup.label} → ${order.dropoff.label}")
                    }
                    Checkbox(selected, onCheckedChange = null, enabled = enabled)
                }
            }
        }
    }
}

@Composable
private fun Summary(form: Form) {
    val courier = form.couriers.firstOrNull { it.id == form.courierId }
    Panel {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Symbol("route", Blue)
            Title("Ваш маршрут")
        }
        HorizontalDivider()
        Note("Курьер")
        Title(courier?.name ?: "Не выбран")
        courier?.let { Note("До ${weight(it.maxWeightGrams)}") }
        HorizontalDivider()
        Note("Заказы")
        Title("${form.selected.size} из 8")
        Note("Старт")
        Title(form.start.point?.label ?: "Не указан")
        form.draft?.let { draft ->
            HorizontalDivider()
            Note("По прямой · ${draft.stops.size} ост.")
            Text(distance(draft.totalDistanceMeters), style = MaterialTheme.typography.headlineSmall,
                color = PressedBlue, fontWeight = FontWeight.Bold)
        }
    }
}
