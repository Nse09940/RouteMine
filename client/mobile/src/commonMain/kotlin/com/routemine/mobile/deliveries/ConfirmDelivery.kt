package com.routemine.mobile.deliveries

import kotlinx.serialization.Serializable

object ConfirmDelivery {
    @Serializable
    data class Request(val confirmationCode: String)

    typealias Response = Delivery
}
