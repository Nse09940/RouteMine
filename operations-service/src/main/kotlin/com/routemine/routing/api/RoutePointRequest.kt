package com.routemine.routing.api

import com.routemine.common.api.PointDto
import com.routemine.common.domain.GeoPoint

data class RoutePointRequest(override val latitude: Double, override val longitude: Double) : PointDto {
    constructor(point: GeoPoint) : this(point.latitude, point.longitude)
}
