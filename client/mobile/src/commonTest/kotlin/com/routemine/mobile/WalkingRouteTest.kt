package com.routemine.mobile

import com.routemine.mobile.deliveries.Point
import com.routemine.mobile.maps.WalkingRoute
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class WalkingRouteTest {
    private val stops = listOf(Point(55.73, 37.63), Point(55.76, 37.60), Point(55.74, 37.58))

    @Test
    fun routeKeepsOrderAndUsesGeoJsonLongitudeFirst() = runTest {
        val engine = MockEngine { request ->
            assertEquals("routing.openstreetmap.de", request.url.host)
            assertEquals("/routed-foot/route/v1/foot/37.63,55.73;37.6,55.76;37.58,55.74", request.url.encodedPath)
            assertEquals("geojson", request.url.parameters["geometries"])
            assertEquals("full", request.url.parameters["overview"])
            assertEquals("100;100;100", request.url.parameters["radiuses"])
            assertNull(request.headers[HttpHeaders.Authorization])
            respond("""{"code":"Ok","routes":[{"geometry":{"type":"LineString","coordinates":[[37.63,55.73],[37.62,55.75],[37.6,55.76],[37.58,55.74]]}}]}""")
        }
        HttpClient(engine).use { client ->
            assertEquals(listOf(stops[0], Point(55.75, 37.62), stops[1], stops[2]), WalkingRoute.load(stops, client))
        }
    }

    @Test
    fun noRouteNeverSubstitutesStraightLine() = runTest {
        HttpClient(MockEngine { respond("""{"code":"NoRoute"}""", HttpStatusCode.BadRequest) }).use {
            assertTrue(WalkingRoute.load(stops, it).isEmpty())
        }
    }
}
