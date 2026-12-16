package com.routemine.mobile.deliveries

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.routemine.mobile.ui.*

@Composable
internal fun CreateDeliveryScreen(model: DeliveryViewModel, back: () -> Unit, created: (String) -> Unit) {
    val state by model.request.collectAsStateWithLifecycle()
    val form by model.form.collectAsStateWithLifecycle()
    val createdId by model.createdId.collectAsStateWithLifecycle()
    LaunchedEffect(createdId) { createdId?.let(created) }
    val errors = if (form.validate) form.errors else emptyMap()
    fun error(key: String) = state.field(key, errors[key])
    fun edit(input: DeliveryForm) {
        model.form.value = input
        model.clearError()
    }
    Page(
        "Новый заказ",
        state,
        back,
        check = if (state.canCheckCreation) model::checkCreation else null,
        checkLabel = "Проверить ещё раз",
    ) {
        item {
            Panel {
                Title("Посылка")
                Field("Что доставить", form.description, error("description")) { edit(form.copy(description = it)) }
                Field("Вес, г", form.weight, error("weightGrams"), KeyboardType.Number) { edit(form.copy(weight = it)) }
            }
        }
        item {
            Panel {
                Title("Получатель")
                Field("Имя получателя", form.name, error("recipientName")) { edit(form.copy(name = it)) }
                Field("Телефон", form.phone, error("recipientPhone"), KeyboardType.Phone) { edit(form.copy(phone = it)) }
                Field("Код вручения", form.code, error("confirmationCode"), KeyboardType.Number) { edit(form.copy(code = it)) }
                Note("От 4 до 8 цифр. Передайте код получателю. После создания заказа он будет скрыт.")
            }
        }
        item { Panel { PointField("Откуда забрать", form.pickup, form.validate) { edit(form.copy(pickup = it)) } } }
        item { Panel { PointField("Куда доставить", form.dropoff, form.validate) { edit(form.copy(dropoff = it)) } } }
        if (errors.isNotEmpty()) item { Text("Проверьте поля выше.", color = MaterialTheme.colorScheme.error) }
        item { Action("Создать заказ", !state.uncertain && state.pending == null) { model.create() } }
    }
}
