package com.routemine.mobile.couriers

import kotlinx.serialization.Serializable

object CreateCourier {
    @Serializable
    data class Request(val name: String, val maxWeightGrams: Long, val username: String, val password: String)

    @Serializable
    data class Response(
        val id: String,
        val name: String,
        val maxWeightGrams: Long,
        val shiftOpen: Boolean,
        val availableForRoute: Boolean = shiftOpen,
    )
}
