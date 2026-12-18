package com.routemine.mobile.deliveries

import com.routemine.mobile.network.DispatcherRepository
import com.routemine.mobile.ui.CreationModel
import kotlinx.coroutines.flow.MutableStateFlow

internal class DeliveryViewModel(repository: DispatcherRepository) : CreationModel(repository) {
    val items = MutableStateFlow<List<Delivery>?>(null)
    val form = MutableStateFlow(DeliveryForm())
    val createdId = MutableStateFlow<String?>(null)
    val details = MutableStateFlow<Delivery?>(null)
    val history = MutableStateFlow<List<DeliveryEvent>>(emptyList())

    fun load() {
        if (!request.value.canCheckCreation) runRequest("Загружаем заказы…", blocking = false) { items.value = repository.deliveries() }
    }

    fun loadDetails(id: String) = runRequest("Обновляем заказ…", blocking = false) {
        details.value = repository.delivery(id)
        history.value = repository.history(id)
    }

    fun create() {
        if (createdId.value != null) return
        val input = form.value
        if (input.errors.isNotEmpty()) {
            form.value = input.copy(validate = true)
            return
        }
        runCreation("Создаём заказ…") { key ->
            recover(repository.create(input.request(), key).id)
        }
    }

    override suspend fun recover(id: String) {
        form.value = DeliveryForm()
        createdId.value = id
    }

    fun cancel(id: String) = runRequest("Отменяем заказ…", writing = true) {
        details.value = repository.cancel(id)
        history.value = repository.history(id)
    }
}
