package com.routemine.mobile.deliveries

import kotlinx.serialization.Serializable

@Serializable
data class DeliveryEvent(val toStatus: String, val occurredAt: String)
