package com.routemine.mobile.routes

import com.routemine.mobile.couriers.CreateCourier
import com.routemine.mobile.deliveries.Delivery
import com.routemine.mobile.deliveries.PointInput
import com.routemine.mobile.network.DispatcherRepository
import com.routemine.mobile.ui.CreationModel
import kotlinx.coroutines.flow.MutableStateFlow

internal class PlanViewModel(repository: DispatcherRepository) : CreationModel(repository) {
    data class Form(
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
        if (request.value.canCheckCreation || form.value.draft != null) return
        runRequest("Проверяем заказы и смены…") { refresh() }
    }

    private suspend fun refresh() {
        val couriers = repository.couriers().filter { it.shiftOpen }
        val orders = repository.deliveries().filter { it.status == "CREATED" }
        val input = form.value
        form.value = input.copy(
            loaded = true,
            couriers = couriers,
            orders = orders,
            courierId = input.courierId?.takeIf { id -> couriers.any { it.id == id } },
            selected = input.selected.intersect(orders.map { it.id }.toSet()),
        )
    }

    fun calculate() {
        val input = form.value
        if (!input.ready || input.draft != null) return
        val data = CreateRoutePlan.Request(requireNotNull(input.courierId), input.selected, requireNotNull(input.start.point))
        runCreation("Рассчитываем маршрут…") { key ->
            form.value = input.copy(draft = repository.plan(data, key))
        }
    }

    override suspend fun recover(id: String) {
        val plan = repository.plan(id)
        if (plan.status == "DRAFT") {
            val input = form.value
            form.value = input.copy(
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
