package com.routemine.planner.domain

interface DistanceMatrixProvider {
    fun calculate(points: List<GeoPoint>): Array<LongArray>
}
