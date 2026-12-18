package com.routemine.mobile

import com.routemine.mobile.deliveries.Point
import com.routemine.mobile.maps.*
import com.routemine.mobile.routes.RoutePlan
import com.routemine.mobile.ui.Blue
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class MapTest {
    @Test
    fun automaticWalkingPathRequiresDistinctDemoPlacesOnly() {
        val places = Point.places.values.toList()
        assertTrue(WalkingPath(places).automatic)
        assertFalse(WalkingPath(places + Point(55.76, 37.61)).automatic)
        assertFalse(WalkingPath(listOf(places.first(), places.first())).automatic)
        assertFalse(WalkingPath(emptyList()).automatic)
    }

    @Test
    fun mercatorRoundTripAndAxisDirection() {
        assertEquals(MapPosition(0.5, 0.5), Point(0.0, 0.0).project())
        assertEquals(Point(0.0, 90.0), MapPosition(0.75, 0.5).point())
        assertTrue(Point(55.0, 37.0).project().y < 0.5)
        for (point in Point.places.values + Point(-33.86882, 151.20929)) {
            assertEquals(point, point.project().point())
        }
        assertEquals(0.0, Point(90.0, -180.0).project().y)
        assertEquals(1.0, Point(-90.0, 180.0).project().y)
    }

    @Test
    fun markersRespectServerOrderAndNextStopAtSharedLocation() {
        val point = Point(0.0, 0.0)
        val pickup = RoutePlan.Stop("a", 1, "PICKUP", point, 0)
        val drop = RoutePlan.Stop("a", 2, "DROPOFF", point, 10)
        val route = RoutePlan("r", "c", "IN_PROGRESS", 10, listOf(drop, pickup), point)
        val pins = route.pins(2)
        assertEquals(listOf("С", "1", "2"), pins.map { it.label })
        assertEquals("2", pins.single { it.next }.label)
        assertEquals(Blue, pins[1].color)
        assertEquals(Dropoff, pins[2].color)
        assertEquals(2, route.copy(start = null).pins(null).size)
    }

    @Test
    fun tileErrorsDoNotCrashMapOrLeakCredentials() = runTest {
        val engine = MockEngine { request ->
            assertEquals("https://tile.openstreetmap.org/4/7/2.png", request.url.toString())
            assertNull(request.headers[HttpHeaders.Authorization])
            assertTrue(request.headers[HttpHeaders.UserAgent]!!.startsWith("RouteMine/"))
            respond("Unavailable", HttpStatusCode.ServiceUnavailable)
        }
        HttpClient(engine).use { client ->
            val results = mutableListOf<Boolean>()
            assertNull(mapTiles(client) { results.add(it) }.getTileStream(2, 7, 4))
            assertEquals(listOf(false), results)
        }
    }
}
