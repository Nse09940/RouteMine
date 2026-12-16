package com.routemine.deliveries.application

import com.routemine.common.domain.GeoPoint

data class NewDelivery(
    val description: String,
    val weightGrams: Long,
    val recipientName: String,
    val recipientPhone: String,
    val confirmationCode: String,
    val pickup: GeoPoint,
    val dropoff: GeoPoint,
)
