package com.routemine.mobile.deliveries

import kotlinx.serialization.Serializable

@Serializable
data class Point(val latitude: Double, val longitude: Double) {
    val label: String
        get() = places.entries.firstOrNull { it.value == this }?.key ?: "$latitude, $longitude"

    companion object {
        val places = mapOf(
            "Склад · Павелецкая" to Point(55.7305, 37.6385),
            "Офис · Тверская" to Point(55.7651, 37.6056),
            "Магазин · Арбат" to Point(55.7495, 37.5861),
        )
    }
}
