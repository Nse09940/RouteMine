package com.routemine.mobile.couriers

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import com.routemine.mobile.deliveries.Delivery
import com.routemine.mobile.network.DispatcherRepository
import com.routemine.mobile.ui.CreationModel
import kotlinx.coroutines.flow.MutableStateFlow

internal class CouriersViewModel(repository: DispatcherRepository) : CreationModel(repository) {
    val items = MutableStateFlow<List<CreateCourier.Response>?>(null)
    val orders = MutableStateFlow<List<Delivery>?>(null)
    val created = MutableStateFlow(false)
    val form = MutableStateFlow(CourierForm())
    val password = TextFieldState()

    fun load() {
        if (!request.value.canCheckCreation) runRequest("Загружаем курьеров…", blocking = false) { items.value = repository.couriers() }
    }

    fun loadDetails(id: String) = runRequest("Обновляем профиль курьера…", blocking = false) {
        val couriers = repository.couriers()
        items.value = couriers
        if (couriers.any { it.id == id }) {
            orders.value = repository.deliveries().filter { it.assignedCourierId == id }
        }
    }

    fun create() {
        if (created.value) return
        val input = form.value
        val secret = password.text.toString()
        if (input.errors(secret).isNotEmpty()) {
            form.value = input.copy(validate = true)
            return
        }
        runCreation("Создаём курьера…") { key ->
            recover(repository.create(input.request(secret), key).id)
        }
    }

    override fun onSessionExpired() = password.clearText()

    override suspend fun recover(id: String) {
        password.clearText()
        form.value = CourierForm()
        created.value = true
    }
}
