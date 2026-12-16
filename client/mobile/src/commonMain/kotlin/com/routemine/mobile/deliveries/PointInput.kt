package com.routemine.mobile.deliveries

data class PointInput(val latitude: String = "", val longitude: String = "") {
    constructor(point: Point) : this(point.latitude.toString(), point.longitude.toString())

    val point: Point?
        get() {
            val lat = latitude.trim().replace(',', '.').toDoubleOrNull() ?: return null
            val lon = longitude.trim().replace(',', '.').toDoubleOrNull() ?: return null
            return if (lat in -90.0..90.0 && lon in -180.0..180.0) Point(lat, lon) else null
        }
}
