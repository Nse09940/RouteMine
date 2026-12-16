package com.routemine.mobile.deliveries

import kotlinx.serialization.Serializable

object CreateDelivery {
    @Serializable
    data class Request(
        val description: String,
        val weightGrams: Long,
        val recipientName: String,
        val recipientPhone: String,
        val confirmationCode: String,
        val pickup: Point,
        val dropoff: Point,
    )

    typealias Response = Delivery
}
