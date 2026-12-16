package com.routemine.planner.domain

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ExactRouteOptimizerTest {
    private val optimizer = ExactRouteOptimizer(HaversineDistanceMatrixProvider())

    @Test
    fun `pickup always precedes its dropoff`() {
        val deliveries = listOf(
            delivery(2_000, 55.751, 37.610, 55.760, 37.620),
            delivery(2_000, 55.752, 37.611, 55.761, 37.621),
        )

        val solution = optimizer.optimize(GeoPoint(55.750, 37.600), deliveries, 10_000)

        assertEquals(4, solution.stops.size)
        deliveries.forEach { delivery ->
            val pickup = solution.stops.indexOfFirst { it.deliveryId == delivery.id && it.type == StopType.PICKUP }
            val dropoff = solution.stops.indexOfFirst { it.deliveryId == delivery.id && it.type == StopType.DROPOFF }
            assertTrue(pickup in 0 until dropoff)
        }
        assertEquals(solution.stops.sumOf { it.distanceFromPreviousMeters }, solution.totalDistanceMeters)
    }

    @Test
    fun `capacity can force a dropoff before the next pickup`() {
        val first = delivery(7_000, 55.751, 37.610, 55.760, 37.620)
        val second = delivery(7_000, 55.752, 37.611, 55.761, 37.621)

        val solution = optimizer.optimize(GeoPoint(55.750, 37.600), listOf(first, second), 10_000)

        val finalLoad = solution.stops.fold(0L) { load, stop ->
            val weight = if (stop.deliveryId == first.id) first.weightGrams else second.weightGrams
            val nextLoad = if (stop.type == StopType.PICKUP) load + weight else load - weight
            assertTrue(nextLoad in 0..10_000)
            nextLoad
        }
        assertEquals(0L, finalLoad)
    }

    @Test
    fun `single overweight delivery has no feasible route`() {
        assertFailsWith<CapacityExceeded> {
            optimizer.optimize(
                GeoPoint(55.750, 37.600),
                listOf(delivery(11_000, 55.751, 37.610, 55.760, 37.620)),
                10_000,
            )
        }
    }

    @Test
    fun `large weights cannot overflow the capacity check`() {
        val deliveries = List(2) { delivery(5_000_000_000_000_000_000L, 55.751, 37.610, 55.760, 37.620) }
        val solution = optimizer.optimize(deliveries.first().pickup, deliveries, 9_000_000_000_000_000_000L)

        assertEquals(
            listOf(StopType.PICKUP, StopType.DROPOFF, StopType.PICKUP, StopType.DROPOFF),
            solution.stops.map { it.type },
        )
        assertEquals(solution.stops[0].deliveryId, solution.stops[1].deliveryId)
    }

    @Test
    fun `nearly opposite coordinates produce a valid distance`() {
        val delivery = delivery(
            1_000,
            -65.31020233604511,
            -15.031352154707577,
            65.31020234914187,
            164.96864792406177,
        )
        val solution = optimizer.optimize(delivery.pickup, listOf(delivery), 1_000)

        assertTrue(solution.totalDistanceMeters in 20_015_000L..20_015_100L)
    }

    private fun delivery(weight: Long, pickupLat: Double, pickupLon: Double, dropoffLat: Double, dropoffLon: Double) = PlanningDelivery(
        UUID.randomUUID(),
        weight,
        GeoPoint(pickupLat, pickupLon),
        GeoPoint(dropoffLat, dropoffLon),
    )
}
