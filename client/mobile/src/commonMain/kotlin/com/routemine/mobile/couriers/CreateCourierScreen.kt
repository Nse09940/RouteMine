package com.routemine.mobile.couriers

import androidx.compose.runtime.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.routemine.mobile.ui.*

@Composable
internal fun CreateCourierScreen(model: CouriersViewModel, back: () -> Unit) {
    val state by model.request.collectAsStateWithLifecycle()
    val form by model.form.collectAsStateWithLifecycle()
    val created by model.created.collectAsStateWithLifecycle()
    LaunchedEffect(created) { if (created) back() }
    val errors = if (form.validate) form.errors(model.password.text.toString()) else emptyMap()
    fun error(key: String) = state.field(key, errors[key])
    fun edit(input: CourierForm) {
        model.form.value = input
        model.clearError()
    }
    Page(
        "Новый курьер",
        state,
        back,
        check = if (state.canCheckCreation) model::checkCreation else null,
        checkLabel = "Проверить ещё раз",
    ) {
        if (state.code == "SESSION_EXPIRED") item {
            Note("Данные курьера сохранены в форме. Введите пароль ещё раз.")
        }
        item {
            Panel {
                Title("Данные курьера")
                Field("Имя курьера", form.name, error("name")) { edit(form.copy(name = it)) }
                Field("Грузоподъёмность, г", form.weight, error("maxWeightGrams"), KeyboardType.Number) {
                    edit(form.copy(weight = it))
                }
            }
        }
        item {
            Panel {
                Title("Доступ к приложению")
                Field("Логин", form.username, error("username")) { edit(form.copy(username = it)) }
                PasswordField(model.password, error("password"))
                Note("Пароль от 8 символов. Передайте данные курьеру, чтобы он мог открыть смену.")
            }
        }
        item { Action("Создать курьера", !state.uncertain && state.pending == null) { model.create() } }
    }
}
