package com.routemine.mobile.network

import kotlinx.serialization.Serializable

@Serializable
data class ApiError(val code: String, val fieldErrors: Map<String, String> = emptyMap()) {
    val text: String
        get() = when (code) {
            "INVALID_CREDENTIALS" -> "Проверьте логин и пароль."
            "SESSION_EXPIRED" -> "Сеанс прервался. Проверьте данные и повторите действие."
            "REQUEST_NOT_FOUND" -> "Сохранённого результата пока нет. Проверьте ещё раз или повторите отправку вручную."
            "USERNAME_EXISTS" -> "Этот логин уже занят. Выберите другой."
            "INVALID_CONFIRMATION_CODE" -> "Код не подошёл. Уточните его у получателя."
            "CONFIRMATION_CODE_LOCKED" -> "Слишком много попыток. Попробуйте через 15 минут."
            "COURIER_NOT_AVAILABLE", "SHIFT_NOT_OPEN" -> "Смена закрыта. Обновите список курьеров."
            "SHIFT_ALREADY_OPEN" -> "Смена уже открыта. Обновите данные."
            "COURIER_HAS_ACTIVE_ROUTE", "COURIER_HAS_UNFINISHED_ASSIGNMENTS" ->
                "У курьера есть незавершённые задания. Завершите их или выберите другого курьера."
            "CAPACITY_EXCEEDED" -> "Превышена грузоподъёмность. Измените заказы или выберите другого курьера."
            "DEPENDENCY_TIMEOUT" -> "Сервис расчёта не ответил вовремя. Повторите расчёт чуть позже."
            "DEPENDENCY_ERROR", "DEPENDENCY_UNAVAILABLE" -> "Сервис расчёта недоступен. Повторите позже."
            "VALIDATION_FAILED", "INVALID_REQUEST" -> "Проверьте заполненные поля."
            "ROUTE_NOT_FINISHED" -> "Сначала выполните все задания маршрута."
            "ACCESS_DENIED", "HTTP_403" -> "У этой учётной записи нет доступа."
            "HTTP_404", "DELIVERY_NOT_FOUND" -> "Данные не найдены. Обновите список."
            "NO_CONNECTION" -> "Нет ответа от сервера. Проверьте адрес и подключение."
            "TIMEOUT" -> "Сервер долго не отвечает. Проверьте подключение."
            "BAD_RESPONSE" -> "Не удалось прочитать ответ сервера. Проверьте адрес API."
            "DELIVERY_NOT_AVAILABLE", "CONCURRENT_MODIFICATION", "OUT_OF_ORDER_STOP", "INVALID_DELIVERY_TRANSITION",
            "ROUTE_NOT_STARTED" -> "Данные изменились. Обновите их и проверьте доступные действия."
            else -> "Операция не выполнена. Обновите данные и попробуйте ещё раз."
        }
}
