package com.routemine.mobile.couriers

import androidx.lifecycle.viewModelScope
import com.routemine.mobile.deliveries.validCode
import com.routemine.mobile.maps.WalkingPath
import com.routemine.mobile.network.CourierRepository
import com.routemine.mobile.ui.RequestModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest

internal class WorkViewModel(private val repository: CourierRepository) : RequestModel() {
    val work = MutableStateFlow<Work?>(null)
    val path = MutableStateFlow<WalkingPath?>(null)
    val code = MutableStateFlow("")
    val notice = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            path.collectLatest { if (it != null && it.automatic) it.load() }
        }
    }

    private suspend fun refresh() {
        val updated = repository.work()
        if (work.value?.taskId != updated.taskId) code.value = ""
        val points = updated.mapPins.map { it.point }.ifEmpty { null }
        if (points != path.value?.points) path.value = points?.let(::WalkingPath)
        work.value = updated
    }

    fun load() = runRequest("Обновляем смену…", blocking = false) {
        notice.value = null
        refresh()
    }

    private fun change(result: String, action: suspend () -> Unit) = runRequest("Сохраняем изменения…", writing = true) {
        notice.value = null
        action()
        // The write succeeded. Don't offer the old action if the following GET fails.
        work.value = null
        code.value = ""
        notice.value = result
        refresh()
    }

    fun shift(open: Boolean) = change(if (open) "Смена открыта" else "Смена закрыта") { repository.shift(open) }
    fun start(id: String) = change("Маршрут начат") { repository.start(id) }
    fun complete(id: String) = change("Маршрут завершён") { repository.complete(id) }

    fun transition(id: String, action: String) = change(
        when (action) {
            "pickup" -> "Заказ забран"
            "in-transit" -> "Заказ в пути"
            "return" -> "Возврат подтверждён"
            "pickup-failed" -> "Не удалось забрать заказ"
            else -> "Не забудьте вернуть заказ отправителю"
        },
    ) { repository.transition(id, action) }

    fun deliver(id: String) {
        val input = code.value
        if (validCode(input)) change("Заказ вручён") { repository.deliver(id, input) }
    }
}
