package com.routemine.mobile

import com.routemine.mobile.couriers.Work
import com.routemine.mobile.deliveries.Delivery
import com.routemine.mobile.deliveries.Point
import com.routemine.mobile.routes.RoutePlan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkTest {
    private val point = Point(0.0, 0.0)
    private fun stop(id: String, n: Int, type: String) = RoutePlan.Stop(id, n, type, point, 0)
    private val route = RoutePlan(
        "route", "courier", "IN_PROGRESS", 500,
        listOf(stop("b", 2, "PICKUP"), stop("a", 1, "PICKUP"), stop("a", 3, "DROPOFF"), stop("b", 4, "DROPOFF")),
    )

    private fun job(id: String, status: String) =
        Delivery(id, "Box", 500, "Name", "70000000000", point, point, status, routePlanId = "route")

    private fun work(a: String, b: String) = Work(true, route, mapOf("a" to job("a", a), "b" to job("b", b)))

    @Test
    fun twoPickupsBeforeDropoff() {
        assertEquals("a", work("ASSIGNED", "ASSIGNED").current?.id)
        assertEquals("b", work("PICKED_UP", "ASSIGNED").current?.id)
        assertEquals("a", work("PICKED_UP", "PICKED_UP").current?.id)
        assertEquals(2, work("IN_TRANSIT", "PICKED_UP").completedStops)
        assertEquals("b", work("DELIVERED", "IN_TRANSIT").current?.id)
        assertNull(work("DELIVERED", "DELIVERED").next)
    }

    @Test
    fun cancelledOrdersDoNotBlockTheNextStop() {
        assertEquals("b", work("CANCELLED", "ASSIGNED").current?.id)
        assertEquals(4, work("PICKUP_FAILED", "DELIVERED").completedStops)
    }

    @Test
    fun failureRequiresReturnAndRouteCompletionBeforeClosingShift() {
        val failed = work("DELIVERY_FAILED", "DELIVERED")
        assertNull(failed.next)
        assertEquals("a", failed.returns.single().id)
        assertFalse(failed.canClose)
        assertFalse(work("RETURNED", "DELIVERED").canClose)
        assertTrue(Work(true).canClose)
    }
}
