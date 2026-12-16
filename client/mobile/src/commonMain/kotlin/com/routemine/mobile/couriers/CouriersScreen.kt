package com.routemine.mobile.couriers

import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.routemine.mobile.ui.*

@Composable
internal fun CouriersScreen(model: CouriersViewModel, create: () -> Unit) {
    val state by model.request.collectAsStateWithLifecycle()
    val items by model.items.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.load() }
    Page("Курьеры", state, reload = model::load) {
        item { Action("Добавить курьера", onClick = create) }
        if (items?.isEmpty() == true) {
            item { Empty("Курьеров пока нет", "Создайте аккаунт и передайте курьеру данные для входа.") }
        }
        items(items.orEmpty(), key = { it.id }) { courier ->
            Panel {
                Badge(if (courier.shiftOpen) "На смене" else "Смена закрыта", courier.shiftOpen)
                Title(courier.name)
                Note("Грузоподъёмность  ·  ${courier.maxWeightGrams} г")
            }
        }
    }
}
