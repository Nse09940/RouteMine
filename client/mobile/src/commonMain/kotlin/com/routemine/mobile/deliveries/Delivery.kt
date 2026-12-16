package com.routemine.mobile.deliveries

import kotlinx.serialization.Serializable

@Serializable
data class Delivery(
    val id: String,
    val description: String,
    val weightGrams: Long,
    val recipientName: String,
    val recipientPhone: String,
    val pickup: Point,
    val dropoff: Point,
    val status: String,
    val assignedCourierId: String? = null,
    val routePlanId: String? = null,
) {
    val number get() = id.take(8).uppercase()
    val canCancel get() = status == "CREATED" || status == "ASSIGNED"
    val finished get() = status in setOf("CANCELLED", "DELIVERED", "RETURNED", "PICKUP_FAILED")
}

fun statusLabel(status: String) = when (status) {
    "CREATED" -> "Новый"
    "ASSIGNED" -> "Назначен"
    "PICKED_UP" -> "Забран"
    "IN_TRANSIT" -> "В пути"
    "DELIVERED" -> "Доставлен"
    "CANCELLED" -> "Отменён"
    "PICKUP_FAILED" -> "Не забран"
    "DELIVERY_FAILED" -> "Нужен возврат"
    "RETURNED" -> "Возвращён"
    else -> status
}
