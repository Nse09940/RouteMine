package com.routemine.mobile.routes

import com.routemine.mobile.couriers.CreateCourier
import com.routemine.mobile.deliveries.Delivery
import com.routemine.mobile.deliveries.PointInput
import com.routemine.mobile.network.DispatcherRepository
import com.routemine.mobile.ui.CreationModel
import kotlinx.coroutines.flow.MutableStateFlow

internal class PlanViewModel(repository: DispatcherRepository) : CreationModel(repository) {
    enum class Step(val title: String) {
        COURIER("Курьер"), ORDERS("Заказы"), START("Старт"), REVIEW("Проверка")
    }

    data class Form(
        val step: Step = Step.COURIER,
        val notice: String? = null,
        val couriers: List<CreateCourier.Response> = emptyList(),
        val orders: List<Delivery> = emptyList(),
        val courierId: String? = null,
        val selected: Set<String> = emptySet(),
        val start: PointInput = PointInput(),
        val loaded: Boolean = false,
        val draft: RoutePlan? = null,
    ) {
        val ready get() = courierId != null && selected.size in 1..8 && start.point != null
    }

    val confirmed = MutableStateFlow(false)
    val form = MutableStateFlow(Form())

    fun load() {
        if (request.value.canCheckCreation || confirmed.value) return
        runRequest("Проверяем заказы и смены…", blocking = false) { refresh() }
    }

    fun edit(input: Form) {
        if (request.value.canCheckCreation || request.value.pending != null) return
        form.value = input.copy(notice = null)
        clearError()
    }

    fun addOrder(id: String) {
        val input = form.value
        if (id in input.selected || input.selected.size >= 8) return
        edit(input.copy(
            selected = input.selected + id,
            draft = null,
            step = if (input.courierId == null) Step.COURIER else Step.ORDERS,
        ))
    }

    fun reset() {
        form.value = Form()
        confirmed.value = false
        clearError()
    }

    private suspend fun refresh() {
        val couriers = repository.couriers().filter { it.shiftOpen && it.availableForRoute }
        val orders = repository.deliveries().filter { it.status == "CREATED" }
        val input = form.value
        val selected = input.selected.intersect(orders.map { it.id }.toSet())
        val courier = input.courierId?.takeIf { id -> couriers.any { it.id == id } }
        val changed = courier != input.courierId || selected != input.selected
        form.value = input.copy(
            loaded = true,
            notice = when {
                courier != input.courierId -> "Курьер больше недоступен. Выберите другого и проверьте заказы."
                changed -> "Часть заказов больше недоступна. Проверьте выбор."
                else -> input.notice
            },
            step = when {
                courier == null -> Step.COURIER
                changed -> Step.ORDERS
                else -> input.step
            },
            draft = if (changed) null else input.draft,
            couriers = couriers,
            orders = orders,
            courierId = courier,
            selected = selected,
        )
    }

    fun calculate() {
        val input = form.value
        if (!input.ready || input.draft != null) return
        val data = CreateRoutePlan.Request(requireNotNull(input.courierId), input.selected, requireNotNull(input.start.point))
        runCreation("Рассчитываем маршрут…") { key ->
            form.value = input.copy(step = Step.REVIEW, draft = repository.plan(data, key))
        }
    }

    override suspend fun recover(id: String) {
        val plan = repository.plan(id)
        if (plan.status == "DRAFT") {
            val input = form.value
            form.value = input.copy(
                step = Step.REVIEW,
                courierId = plan.courierId,
                selected = plan.stops.map { it.deliveryId }.toSet(),
                start = plan.start?.let(::PointInput) ?: input.start,
                draft = plan,
            )
        } else {
            confirmed.value = plan.status in setOf("CONFIRMED", "IN_PROGRESS", "COMPLETED")
        }
    }

    fun confirm() {
        val draft = form.value.draft ?: return
        runRequest("Назначаем заказы…", writing = true) {
            repository.confirm(draft.id)
            confirmed.value = true
        }
    }

    fun checkDraft() {
        val draft = form.value.draft ?: return
        runRequest("Проверяем маршрут…") {
            confirmed.value = repository.plan(draft.id).status in setOf("CONFIRMED", "IN_PROGRESS", "COMPLETED")
        }
    }
}
