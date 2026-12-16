package com.routemine.deliveries.api

import com.routemine.common.api.PointDto
import com.routemine.common.domain.GeoPoint

data class PointRequest(override val latitude: Double, override val longitude: Double) : PointDto {
    constructor(point: GeoPoint) : this(point.latitude, point.longitude)
}
