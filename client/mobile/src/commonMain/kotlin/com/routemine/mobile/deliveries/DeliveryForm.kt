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
    val step: Step = Step.PARCEL,
    val editingReview: Boolean = false,
) {
    enum class Step(val title: String, val action: String, vararg val fields: String) {
        PARCEL("Посылка", "К получателю", "description", "weightGrams"),
        RECIPIENT("Получатель", "К адресам", "recipientName", "recipientPhone", "confirmationCode"),
        ADDRESSES("Адреса", "Проверить заказ", "pickup", "dropoff"),
        REVIEW("Проверка", "Создать заказ"),
    }

    val errors get() = buildMap {
        if (description.isBlank() || description.length > 500) put("description", "Опишите заказ, до 500 символов.")
        if ((weight.toLongOrNull() ?: 0) <= 0) put("weightGrams", "Выберите вес посылки.")
        if (name.isBlank() || name.length > 120) put("recipientName", "Введите имя, до 120 символов.")
        if (phoneDigits(phone)?.length != 10) put("recipientPhone", "Введите 10 цифр после +7.")
        if (!validCode(code)) put("confirmationCode", "Код должен содержать от 4 до 8 цифр.")
        if (pickup.point == null) put("pickup", "Укажите точку забора.")
        if (dropoff.point == null) put("dropoff", "Укажите точку вручения.")
    }

    fun request() = CreateDelivery.Request(
        description.trim(), weight.toLong(), name.trim(), "+7${requireNotNull(phoneDigits(phone))}", code,
        requireNotNull(pickup.point), requireNotNull(dropoff.point),
    )
}

fun validCode(code: String) = code.matches(Regex("[0-9]{4,8}"))
