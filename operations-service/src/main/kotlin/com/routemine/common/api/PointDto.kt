package com.routemine.common.api

import com.routemine.common.domain.GeoPoint
import jakarta.validation.constraints.DecimalMax
import jakarta.validation.constraints.DecimalMin

interface PointDto {
    @get:DecimalMin("-90.0")
    @get:DecimalMax("90.0")
    val latitude: Double

    @get:DecimalMin("-180.0")
    @get:DecimalMax("180.0")
    val longitude: Double

    fun toDomain() = GeoPoint(latitude, longitude)
}
