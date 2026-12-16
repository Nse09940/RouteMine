package com.routemine.mobile.deliveries

data class DeliveryForm(
    val description: String = "",
    val weight: String = "",
    val name: String = "",
    val phone: String = "",
    val code: String = "",
    val pickup: PointInput = PointInput(),
    val dropoff: PointInput = PointInput(),
    val validate: Boolean = false,
) {
    val errors get() = buildMap {
        if (description.isBlank() || description.length > 500) put("description", "Опишите заказ, до 500 символов.")
        if ((weight.toLongOrNull() ?: 0) <= 0) put("weightGrams", "Введите целое число граммов больше нуля.")
        if (name.isBlank() || name.length > 120) put("recipientName", "Введите имя, до 120 символов.")
        if (phone.length > 40 || !phone.matches(Regex("""[+0-9 ()-]+""")) || phone.count { it.isDigit() } !in 7..15) {
            put("recipientPhone", "Укажите телефон с кодом города или страны.")
        }
        if (!validCode(code)) put("confirmationCode", "Код должен содержать от 4 до 8 цифр.")
        if (pickup.point == null) put("pickup", "Укажите точку забора.")
        if (dropoff.point == null) put("dropoff", "Укажите точку вручения.")
    }

    fun request() = CreateDelivery.Request(
        description.trim(), weight.toLong(), name.trim(), phone.trim(), code, requireNotNull(pickup.point), requireNotNull(dropoff.point),
    )
}

fun validCode(code: String) = code.matches(Regex("[0-9]{4,8}"))
