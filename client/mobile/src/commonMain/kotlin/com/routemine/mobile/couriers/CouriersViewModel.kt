package com.routemine.mobile.couriers

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import com.routemine.mobile.network.DispatcherRepository
import com.routemine.mobile.ui.CreationModel
import kotlinx.coroutines.flow.MutableStateFlow

internal class CouriersViewModel(repository: DispatcherRepository) : CreationModel(repository) {
    val items = MutableStateFlow<List<CreateCourier.Response>?>(null)
    val created = MutableStateFlow(false)
    val form = MutableStateFlow(CourierForm())
    val password = TextFieldState()

    fun load() {
        if (!request.value.canCheckCreation) runRequest("Загружаем курьеров…") { items.value = repository.couriers() }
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
