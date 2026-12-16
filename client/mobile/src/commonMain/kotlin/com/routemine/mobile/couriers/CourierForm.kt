package com.routemine.mobile.couriers

data class CourierForm(
    val name: String = "",
    val weight: String = "",
    val username: String = "",
    val validate: Boolean = false,
) {
    fun errors(password: String) = buildMap {
        if (name.isBlank() || name.length > 120) put("name", "Введите имя, до 120 символов.")
        if ((weight.toLongOrNull() ?: 0) <= 0) put("maxWeightGrams", "Укажите грузоподъёмность в граммах.")
        if (!username.trim().matches(Regex("[A-Za-z0-9._-]{3,80}"))) {
            put("username", "От 3 до 80 символов. Латиница, цифры, точка, дефис или подчёркивание.")
        }
        if (password.isBlank() || password.length !in 8..72 || password.encodeToByteArray().size > 72) {
            put("password", "От 8 символов, максимум 72 байта.")
        }
    }

    fun request(password: String) = CreateCourier.Request(name.trim(), weight.toLong(), username.trim(), password)
}
