package com.routemine

import com.jayway.jsonpath.JsonPath
import com.routemine.deliveries.persistence.SpringDataDeliveryRepository
import com.routemine.planner.startRoutingServer
import com.routemine.routing.application.RoutePlanRepository
import jakarta.persistence.EntityManagerFactory
import org.awaitility.Awaitility.await
import org.hamcrest.Matchers.startsWith
import org.hibernate.SessionFactory
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActions
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer
import java.time.Duration
import java.time.Instant
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class RouteMineApiIntegrationTest @Autowired constructor(
    private val mvc: MockMvc,
    private val entityManagerFactory: EntityManagerFactory,
    private val deliveryRepository: SpringDataDeliveryRepository,
    private val jdbc: JdbcTemplate,
    private val transactions: TransactionTemplate,
) {
    @Test
    fun `profile is private and reflects the current shift without issuing another token`() {
        mvc.perform(get("/api/v1/me")).andExpect(status().isUnauthorized)
        val dispatcher = login("dispatcher", "dispatcher-pass")
        mvc.perform(get("/api/v1/me").bearer(dispatcher))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.username").value("dispatcher"))
            .andExpect(jsonPath("$.role").value("DISPATCHER"))
            .andExpect(jsonPath("$.courierId").doesNotHaveJsonPath())
            .andExpect(jsonPath("$.shiftOpen").doesNotHaveJsonPath())

        mvc.perform(get("/api/v1/me/stats")).andExpect(status().isUnauthorized)
        val courier = createCourier(dispatcher, "Profile")
        mvc.perform(get("/api/v1/me").bearer(courier.token))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.role").value("COURIER"))
            .andExpect(jsonPath("$.courierId").value(courier.id))
            .andExpect(jsonPath("$.name").value("Profile"))
            .andExpect(jsonPath("$.maxWeightGrams").value(10000))
            .andExpect(jsonPath("$.shiftOpen").value(true))
        mvc.perform(post("/api/v1/couriers/me/shifts/close").bearer(courier.token)).andExpect(status().isOk)
        mvc.perform(get("/api/v1/me").bearer(courier.token))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.shiftOpen").value(false))
    }

    @Test
    @Transactional
    fun `couriers and their open shifts are listed in one query`() {
        val dispatcher = login("dispatcher", "dispatcher-pass")
        val (neverStarted, closed, open) = List(3) { UUID.randomUUID() }
        listOf(neverStarted, closed, open).forEach { id ->
            jdbc.update("INSERT INTO couriers (id, name, max_weight_grams, created_at) VALUES (?, 'Courier', 1000, now())", id)
        }
        listOf(closed, open).forEach { id ->
            jdbc.update("INSERT INTO shifts (id, courier_id, started_at, ended_at) VALUES (?, ?, now(), now())", UUID.randomUUID(), id)
        }
        jdbc.update("INSERT INTO shifts (id, courier_id, started_at) VALUES (?, ?, now())", UUID.randomUUID(), open)

        val body = expectSingleQuery {
            mvc.perform(get("/api/v1/couriers").bearer(dispatcher))
                .andExpect(status().isOk).andReturn().response.contentAsString
        }
        val rows: List<Map<String, Any>> = JsonPath.read(body, "$")
        for (id in listOf(neverStarted, closed, open)) {
            val row = rows.single { it["id"] == id.toString() }
            assertEquals(id == open, row["shiftOpen"])
            assertEquals(id == open, row["availableForRoute"])
        }
    }

    @Test
    fun `active route check does not load stops`(@Autowired routes: RoutePlanRepository) {
        val dispatcher = login("dispatcher", "dispatcher-pass")
        val courier = createCourier(dispatcher, "Route Query")
        val courierId = UUID.fromString(courier.id)
        val order = createDelivery(dispatcher, "1111", 55.751, 37.610, 55.760, 37.620)
        val routeId: String = JsonPath.read(createPlan(dispatcher, courier, listOf(order)), "$.id")
        assertEquals(false, expectSingleQuery { routes.hasActiveRoute(courierId) })
        mvc.perform(post("/api/v1/route-plans/$routeId/confirm").bearer(dispatcher)).andExpect(status().isOk)
        assertEquals(true, expectSingleQuery { routes.hasActiveRoute(courierId) })
        val body = mvc.perform(get("/api/v1/couriers").bearer(dispatcher)).andReturn().response.contentAsString
        val rows: List<Map<String, Any>> = JsonPath.read(body, "$")
        assertEquals(false, rows.single { it["id"] == courier.id }["availableForRoute"])
    }

    @Test
    fun `OpenAPI keeps distinct request and response schemas for each operation`() {
        mvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.components.schemas.LoginRequest.properties.username").exists())
            .andExpect(jsonPath("$.components.schemas.TokenResponse.properties.accessToken").exists())
            .andExpect(jsonPath("$.components.schemas.CreateCourierRequest.properties.password").exists())
            .andExpect(jsonPath("$.components.schemas.CourierResponse.properties.shiftOpen").exists())
            .andExpect(jsonPath("$.components.schemas.CourierResponse.properties.password").doesNotExist())
            .andExpect(jsonPath("$.components.schemas.ManualAssignmentRequest.properties.courierId").exists())
            .andExpect(jsonPath("$.components.schemas.ConfirmationCodeRequest.properties.confirmationCode").exists())
            .andExpect(jsonPath("$.components.schemas.CreateDeliveryRequest.properties.confirmationCode").exists())
            .andExpect(jsonPath("$.components.schemas.DeliveryResponse.properties.confirmationCode").doesNotExist())
            .andExpect(jsonPath("$.components.schemas.DeliveryResponse.properties.status").exists())
            .andExpect(jsonPath("$.components.schemas.CreateRoutePlanRequest.properties.deliveryIds").exists())
            .andExpect(jsonPath("$.components.schemas.RoutePlanResponse.properties.stops").exists())
            .andExpect(jsonPath("$.components.schemas.PointRequest.properties.latitude.maximum").value(90.0))
            .andExpect(jsonPath("$.components.schemas.RoutePointRequest.properties.longitude.minimum").value(-180.0))
    }

    @Test
    fun `creation keys recover committed resources and reject duplicates`() {
        val dispatcher = login("dispatcher", "dispatcher-pass")
        val courierKey = UUID.randomUUID()
        val deliveryKey = UUID.randomUUID()
        val planKey = UUID.randomUUID()
        val courier = createCourier(dispatcher, "Recovery", courierKey)
        val order = createDelivery(dispatcher, "0012", 55.73, 37.6, 55.76, 37.61, requestId = deliveryKey)
        val start = CountDownLatch(1)
        val results = Executors.newFixedThreadPool(2).use { pool ->
            val attempts = List(2) {
                pool.submit<ResultActions> {
                    start.await()
                    planRequest(dispatcher, courier, listOf(order), planKey)
                }
            }
            start.countDown()
            attempts.map { it.get(30, TimeUnit.SECONDS) }
        }
        val (created, duplicate) = results.sortedBy { it.andReturn().response.status }
        created.andExpect(status().isCreated)
        duplicate.andExpect(status().isConflict).andExpect(jsonPath("$.code").value("REQUEST_ALREADY_SAVED"))
        val planId: String = JsonPath.read(created.andReturn().response.contentAsString, "$.id")
        for ((key, expected) in mapOf(courierKey to courier.id, deliveryKey to order.id, planKey to planId)) {
            mvc.perform(get("/api/v1/creation-requests/$key").bearer(dispatcher))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.resourceId").value(expected))
        }
        mvc.perform(get("/api/v1/creation-requests/$planKey").bearer(courier.token)).andExpect(status().isForbidden)
        mvc.perform(get("/api/v1/route-plans/$planId").bearer(dispatcher))
            .andExpect(status().isOk).andExpect(jsonPath("$.status").value("DRAFT"))
        val sql = "SELECT count(*) FROM route_plans WHERE courier_id = ?"
        assertEquals(1, jdbc.queryForObject(sql, Int::class.java, UUID.fromString(courier.id)))
    }

    @Test
    fun `failed creation leaves no receipt and the key can be reused`() {
        val dispatcher = login("dispatcher", "dispatcher-pass")
        val key = UUID.randomUUID()
        val input = """{"name":"Test","username":"dispatcher","password":"${UUID.randomUUID()}","maxWeightGrams":1000}"""
        mvc.perform(
            post("/api/v1/couriers").bearer(dispatcher).header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON).content(input),
        ).andExpect(status().isConflict).andExpect(jsonPath("$.code").value("USERNAME_EXISTS"))
        mvc.perform(get("/api/v1/creation-requests/$key").bearer(dispatcher))
            .andExpect(status().isNotFound).andExpect(jsonPath("$.code").value("REQUEST_NOT_FOUND"))
        val courier = createCourier(dispatcher, "Retry", key)
        mvc.perform(get("/api/v1/creation-requests/$key").bearer(dispatcher))
            .andExpect(status().isOk).andExpect(jsonPath("$.resourceId").value(courier.id))
    }

    @Test
    fun `complete delivery route lifecycle`() {
        val dispatcherToken = login("dispatcher", "dispatcher-pass")
        fun totals(): Pair<Int, Int> {
            val body = mvc.perform(get("/api/v1/me/stats").bearer(dispatcherToken))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.delivered").doesNotHaveJsonPath())
                .andReturn().response.contentAsString
            return Pair(JsonPath.read(body, "$.created"), JsonPath.read(body, "$.assigned"))
        }
        val before = totals()
        val courier = createCourier(dispatcherToken, "Alex Courier")
        val first = createDelivery(dispatcherToken, "1111", 55.751, 37.610, 55.760, 37.620)
        val second = createDelivery(dispatcherToken, "2222", 55.752, 37.611, 55.761, 37.621)
        val orders = listOf(first, second)
        val planBody = planRequest(dispatcherToken, courier, orders)
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.status").value("DRAFT"))
            .andExpect(jsonPath("$.stops.length()").value(4))
            .andReturn().response.contentAsString
        val routeId: String = JsonPath.read(planBody, "$.id")

        mvc.perform(post("/api/v1/route-plans/$routeId/confirm").bearer(dispatcherToken))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.status").value("CONFIRMED"))

        mvc.perform(get("/api/v1/courier/deliveries").bearer(courier.token))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(2))

        mvc.perform(post("/api/v1/courier/routes/$routeId/start").bearer(courier.token))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.status").value("IN_PROGRESS"))

        val codes = orders.associate { it.id to it.code }
        val stops: List<Map<String, Any>> = JsonPath.read(planBody, "$.stops")
        stops.forEach { stop ->
            val deliveryId = stop["deliveryId"] as String
            if (stop["type"] == "PICKUP") {
                transition(courier, deliveryId, "pickup").andExpect(status().isOk)
                transition(courier, deliveryId, "in-transit").andExpect(status().isOk)
            } else {
                deliver(courier, deliveryId, codes.getValue(deliveryId)).andExpect(status().isOk)
                    .andExpect(jsonPath("$.status").value("DELIVERED"))
            }
        }

        mvc.perform(post("/api/v1/courier/routes/$routeId/complete").bearer(courier.token))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.status").value("COMPLETED"))

        assertEquals((before.first + 2) to (before.second + 2), totals())
        mvc.perform(get("/api/v1/me/stats").bearer(courier.token))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.delivered").value(2))
            .andExpect(jsonPath("$.completedRoutes").value(1))
            .andExpect(jsonPath("$.returned").value(0))
            .andExpect(jsonPath("$.created").doesNotHaveJsonPath())
        val other = createCourier(dispatcherToken, "Another Courier")
        mvc.perform(get("/api/v1/me/stats?courierId=${courier.id}").bearer(other.token))
            .andExpect(jsonPath("$.delivered").value(0))
            .andExpect(jsonPath("$.completedRoutes").value(0))

        mvc.perform(get("/api/v1/deliveries/${first.id}/history").bearer(dispatcherToken))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].fromStatus").doesNotExist())
            .andExpect(jsonPath("$[0].toStatus").value("CREATED"))
            .andExpect(jsonPath("$[1].fromStatus").value("CREATED"))
            .andExpect(jsonPath("$[1].toStatus").value("ASSIGNED"))
            .andExpect(jsonPath("$[4].fromStatus").value("IN_TRANSIT"))
            .andExpect(jsonPath("$[4].toStatus").value("DELIVERED"))
    }

    @Test
    fun `concurrent assignment gives a delivery to only one courier`() {
        val dispatcherToken = login("dispatcher", "dispatcher-pass")
        val firstCourier = createCourier(dispatcherToken, "First Courier")
        val secondCourier = createCourier(dispatcherToken, "Second Courier")
        val delivery = createDelivery(dispatcherToken, "3333", 55.751, 37.610, 55.760, 37.620)
        val start = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(2)

        try {
            val attempts = listOf(firstCourier.id, secondCourier.id).map { courierId ->
                executor.submit<Int> {
                    start.await()
                    mvc.perform(
                        post("/api/v1/assignments")
                            .bearer(dispatcherToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"deliveryId\":\"${delivery.id}\",\"courierId\":\"$courierId\"}"),
                    ).andReturn().response.status
                }
            }
            start.countDown()
            val statuses = attempts.map { it.get(30, TimeUnit.SECONDS) }.sorted()

            assertEquals(listOf(204, 409), statuses)
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun `role and parameter errors preserve their HTTP status`() {
        val dispatcher = login("dispatcher", "dispatcher-pass")
        val courier = createCourier(dispatcher, "Restricted Courier")
        mvc.perform(get("/api/v1/deliveries").bearer(courier.token))
            .andExpect(status().isForbidden).andExpect(jsonPath("$.code").value("ACCESS_DENIED"))
        mvc.perform(get("/api/v1/deliveries/not-a-uuid").bearer(dispatcher))
            .andExpect(status().isBadRequest)
        mvc.perform(get("/api/v1/deliveries?status=unknown").bearer(dispatcher))
            .andExpect(status().isBadRequest)
        mvc.perform(get("/api/v1/deliveries"))
            .andExpect(status().isUnauthorized)
            .andExpect(header().string("WWW-Authenticate", startsWith("Bearer")))
            .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"))
        mvc.perform(get("/api/v1/deliveries").bearer("invalid-token"))
            .andExpect(status().isUnauthorized)
            .andExpect(header().string("WWW-Authenticate", startsWith("Bearer")))
            .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"))
    }

    @Test
    fun `unsupported HTTP method and content type are client errors`() {
        val dispatcher = login("dispatcher", "dispatcher-pass")
        mvc.perform(put("/api/v1/deliveries").bearer(dispatcher))
            .andExpect(status().isMethodNotAllowed)
            .andExpect(header().exists("Allow"))
            .andExpect(jsonPath("$.status").value(405))
        mvc.perform(post("/api/v1/deliveries").bearer(dispatcher).contentType(MediaType.TEXT_PLAIN).content("text"))
            .andExpect(status().isUnsupportedMediaType)
            .andExpect(jsonPath("$.status").value(415))
    }

    @Test
    fun `invalid coordinates report the field path in deliveries and route plans`() {
        val dispatcher = login("dispatcher", "dispatcher-pass")
        val point = """{"latitude":91,"longitude":-181}"""
        val delivery = """{
            "description":"Parcel","weightGrams":1000,"recipientName":"Recipient","recipientPhone":"123",
            "confirmationCode":"1234","pickup":$point,"dropoff":{"latitude":0,"longitude":0}
        }"""
        val plan = """{"courierId":"${UUID.randomUUID()}","deliveryIds":["${UUID.randomUUID()}"],"start":$point}"""
        fun checkPoint(path: String, body: String, field: String) {
            mvc.perform(post("/api/v1/$path").bearer(dispatcher).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest)
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors['$field.latitude']").exists())
                .andExpect(jsonPath("$.fieldErrors['$field.longitude']").exists())
        }
        checkPoint("deliveries", delivery, "pickup")
        checkPoint("route-plans", plan, "start")
    }

    @Test
    fun `unknown username and wrong password have the same login error`() {
        for (username in listOf("dispatcher", "unknown-${UUID.randomUUID()}")) {
            mvc.perform(
                post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("""{"username":"$username","password":"wrong-password"}"""),
            ).andExpect(status().isUnauthorized).andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
        }
    }

    @Test
    fun `blank password is rejected before creating a courier account`() {
        val dispatcher = login("dispatcher", "dispatcher-pass")
        val username = "courier-${System.nanoTime()}"
        fun create(password: String) = mvc.perform(
            post("/api/v1/couriers").bearer(dispatcher).contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"name":"Courier","username":"$username","password":"$password","maxWeightGrams":10000}""",
                ),
        )

        create("        ").andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.fieldErrors.password").exists())
        create("courier-pass").andExpect(status().isCreated)
        create("second-password").andExpect(status().isConflict).andExpect(jsonPath("$.code").value("USERNAME_EXISTS"))
        login(username, "courier-pass")
    }

    @Test
    fun `route execution requires start and follows the capacity constrained stop order`() {
        val dispatcher = login("dispatcher", "dispatcher-pass")
        val courier = createCourier(dispatcher, "Route Courier")
        val orders = listOf(
            createDelivery(dispatcher, "1111", 55.751, 37.610, 55.760, 37.620, 7000),
            createDelivery(dispatcher, "2222", 55.752, 37.611, 55.761, 37.621, 7000),
        )
        val body = createPlan(dispatcher, courier, orders)
        val routeId: String = JsonPath.read(body, "$.id")
        val stops: List<Map<String, Any>> = JsonPath.read(body, "$.stops")
        val first = orders.single { it.id == stops.first()["deliveryId"] }
        val second = orders.single { it.id != first.id }
        mvc.perform(post("/api/v1/route-plans/$routeId/confirm").bearer(dispatcher)).andExpect(status().isOk)
        transition(courier, first.id, "pickup").andExpect(status().isConflict)
            .andExpect(jsonPath("$.code").value("ROUTE_NOT_STARTED"))
        mvc.perform(post("/api/v1/courier/routes/$routeId/start").bearer(courier.token)).andExpect(status().isOk)
        transition(courier, second.id, "pickup").andExpect(status().isConflict)
            .andExpect(jsonPath("$.code").value("OUT_OF_ORDER_STOP"))
        transition(courier, first.id, "pickup").andExpect(status().isOk)
        transition(courier, second.id, "pickup").andExpect(status().isConflict)
        transition(courier, first.id, "in-transit").andExpect(status().isOk)
        deliver(courier, first.id, first.code).andExpect(status().isOk)
        transition(courier, second.id, "pickup").andExpect(status().isOk)
        transition(courier, second.id, "in-transit").andExpect(status().isOk)
        deliver(courier, second.id, second.code).andExpect(status().isOk)
        mvc.perform(post("/api/v1/courier/routes/$routeId/complete").bearer(courier.token)).andExpect(status().isOk)
    }

    @Test
    fun `manual assignments block new plans and confirmation of an earlier draft`() {
        val dispatcher = login("dispatcher", "dispatcher-pass")
        val courier = createCourier(dispatcher, "Busy Courier")
        val manual = createDelivery(dispatcher, "1111", 55.751, 37.610, 55.760, 37.620)
        val planned = createDelivery(dispatcher, "2222", 55.752, 37.611, 55.761, 37.621)
        val draft = createPlan(dispatcher, courier, listOf(planned))
        val routeId: String = JsonPath.read(draft, "$.id")
        assign(dispatcher, courier, manual)
        planRequest(dispatcher, courier, listOf(planned)).andExpect(status().isConflict)
            .andExpect(jsonPath("$.code").value("COURIER_HAS_UNFINISHED_ASSIGNMENTS"))
        mvc.perform(post("/api/v1/route-plans/$routeId/confirm").bearer(dispatcher))
            .andExpect(status().isConflict)
        mvc.perform(get("/api/v1/route-plans/$routeId").bearer(dispatcher))
            .andExpect(jsonPath("$.status").value("DRAFT"))
        mvc.perform(get("/api/v1/deliveries/${planned.id}").bearer(dispatcher))
            .andExpect(jsonPath("$.status").value("CREATED"))
    }

    @Test
    fun `shift stays open until the route is completed even if all orders are cancelled`() {
        val dispatcher = login("dispatcher", "dispatcher-pass")
        val courier = createCourier(dispatcher, "Route Shift")
        val order = createDelivery(dispatcher, "1234", 55.751, 37.610, 55.760, 37.620)
        val routeId: String = JsonPath.read(createPlan(dispatcher, courier, listOf(order)), "$.id")
        val route = "/api/v1/route-plans/$routeId"
        val delivery = "/api/v1/deliveries/${order.id}"

        mvc.perform(post("$route/confirm").bearer(dispatcher)).andExpect(status().isOk)
            .andExpect(jsonPath("$.version").value(1))
        mvc.perform(get(route).bearer(dispatcher)).andExpect(jsonPath("$.version").value(1))
        closeShift(courier).andExpect(status().isConflict).andExpect(jsonPath("$.code").value("COURIER_HAS_ACTIVE_ROUTE"))
        mvc.perform(post("/api/v1/courier/routes/$routeId/start").bearer(courier.token)).andExpect(status().isOk)
        mvc.perform(post("$delivery/cancel").bearer(dispatcher)).andExpect(status().isOk)
            .andExpect(jsonPath("$.version").value(2))
        mvc.perform(get(delivery).bearer(dispatcher)).andExpect(jsonPath("$.version").value(2))
        closeShift(courier).andExpect(status().isConflict).andExpect(jsonPath("$.code").value("COURIER_HAS_ACTIVE_ROUTE"))
        mvc.perform(post("/api/v1/courier/routes/$routeId/complete").bearer(courier.token)).andExpect(status().isOk)
        closeShift(courier).andExpect(status().isOk)
    }

    @Test
    fun `manual assignment blocks shift closure until the failed delivery is returned`() {
        val dispatcher = login("dispatcher", "dispatcher-pass")
        val courier = createCourier(dispatcher, "Manual Shift")
        val order = createDelivery(dispatcher, "1234", 55.751, 37.610, 55.760, 37.620)
        assign(dispatcher, courier, order)
        closeShift(courier).andExpect(status().isConflict)
            .andExpect(jsonPath("$.code").value("COURIER_HAS_UNFINISHED_ASSIGNMENTS"))
        transition(courier, order.id, "pickup").andExpect(status().isOk).andExpect(jsonPath("$.version").value(2))
        mvc.perform(get("/api/v1/deliveries/${order.id}").bearer(dispatcher)).andExpect(jsonPath("$.version").value(2))
        transition(courier, order.id, "in-transit").andExpect(status().isOk)
        transition(courier, order.id, "delivery-failed").andExpect(status().isOk)
        closeShift(courier).andExpect(status().isConflict)
        transition(courier, order.id, "return").andExpect(status().isOk)
        closeShift(courier).andExpect(status().isOk)
        mvc.perform(get("/api/v1/me/stats").bearer(courier.token))
            .andExpect(jsonPath("$.returned").value(1))
            .andExpect(jsonPath("$.delivered").value(0))
    }

    @Test
    fun `preexisting assignments cannot be executed outside a shift`() {
        val dispatcher = login("dispatcher", "dispatcher-pass")
        val courier = createCourier(dispatcher, "Closed Shift")
        val order = createDelivery(dispatcher, "1234", 55.751, 37.610, 55.760, 37.620)
        val routeId: String = JsonPath.read(createPlan(dispatcher, courier, listOf(order)), "$.id")
        mvc.perform(post("/api/v1/route-plans/$routeId/confirm").bearer(dispatcher)).andExpect(status().isOk)
        // Simulate records created before shift closure was restricted.
        jdbc.update("UPDATE shifts SET ended_at = now() WHERE courier_id = ?", UUID.fromString(courier.id))
        mvc.perform(post("/api/v1/courier/routes/$routeId/start").bearer(courier.token))
            .andExpect(status().isConflict).andExpect(jsonPath("$.code").value("COURIER_NOT_AVAILABLE"))
        transition(courier, order.id, "pickup").andExpect(status().isConflict)
            .andExpect(jsonPath("$.code").value("COURIER_NOT_AVAILABLE"))
        mvc.perform(post("/api/v1/couriers/me/shifts/open").bearer(courier.token)).andExpect(status().isCreated)
        mvc.perform(post("/api/v1/courier/routes/$routeId/start").bearer(courier.token)).andExpect(status().isOk)
    }

    @Test
    fun `planning waits for a concurrent shift closure`() {
        val dispatcher = login("dispatcher", "dispatcher-pass")
        val courier = createCourier(dispatcher, "Closing Shift Courier")
        val order = createDelivery(dispatcher, "1111", 55.751, 37.610, 55.760, 37.620)
        val courierId = UUID.fromString(courier.id)
        val executor = Executors.newSingleThreadExecutor()

        try {
            val planning = requireNotNull(
                transactions.execute {
                    jdbc.queryForObject("SELECT id FROM couriers WHERE id = ? FOR NO KEY UPDATE", UUID::class.java, courierId)
                    val request = executor.submit<ResultActions> { planRequest(dispatcher, courier, listOf(order)) }
                    await().pollInSameThread().atMost(Duration.ofSeconds(10)).until {
                        check(!request.isDone) { "Planning finished without waiting for the courier lock" }
                        jdbc.queryForObject(
                            """
                        SELECT EXISTS (
                            SELECT 1 FROM pg_locks WHERE NOT granted
                                AND pg_backend_pid() = ANY(pg_blocking_pids(pid))
                        )
                            """.trimIndent(),
                            Boolean::class.java,
                        ) == true
                    }
                    mvc.perform(post("/api/v1/couriers/me/shifts/close").bearer(courier.token)).andExpect(status().isOk)
                    request
                },
            )
            planning.get(10, TimeUnit.SECONDS).andExpect(status().isConflict)
                .andExpect(jsonPath("$.code").value("COURIER_NOT_AVAILABLE"))
            assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM route_plans WHERE courier_id = ?", Int::class.java, courierId))
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun `concurrent manual pickups cannot exceed capacity and delivering releases capacity`() {
        val dispatcher = login("dispatcher", "dispatcher-pass")
        val courier = createCourier(dispatcher, "Capacity Courier")
        val orders = listOf(
            createDelivery(dispatcher, "1111", 55.751, 37.610, 55.760, 37.620, 7000),
            createDelivery(dispatcher, "2222", 55.752, 37.611, 55.761, 37.621, 7000),
        )
        orders.forEach { assign(dispatcher, courier, it) }
        val start = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(2)
        val outcomes = try {
            val attempts = orders.map { order ->
                executor.submit<Pair<TestDelivery, Int>> {
                    start.await()
                    order to transition(courier, order.id, "pickup").andReturn().response.status
                }
            }
            start.countDown()
            attempts.map { it.get(30, TimeUnit.SECONDS) }
        } finally {
            executor.shutdownNow()
        }
        assertEquals(listOf(200, 422), outcomes.map { it.second }.sorted())
        val picked = outcomes.single { it.second == 200 }.first
        val waiting = outcomes.single { it.second == 422 }.first
        transition(courier, waiting.id, "pickup").andExpect(status().`is`(422))
        transition(courier, picked.id, "in-transit").andExpect(status().isOk)
        deliver(courier, picked.id, picked.code).andExpect(status().isOk)
        transition(courier, waiting.id, "pickup").andExpect(status().isOk)
    }

    @Test
    fun `failed delivery still consumes capacity until its return is confirmed`() {
        val dispatcher = login("dispatcher", "dispatcher-pass")
        val courier = createCourier(dispatcher, "Return Courier")
        val picked = createDelivery(dispatcher, "1111", 55.751, 37.610, 55.760, 37.620, 7000)
        val waiting = createDelivery(dispatcher, "2222", 55.752, 37.611, 55.761, 37.621, 7000)
        listOf(picked, waiting).forEach { assign(dispatcher, courier, it) }

        transition(courier, picked.id, "pickup").andExpect(status().isOk)
        transition(courier, picked.id, "in-transit").andExpect(status().isOk)
        transition(courier, picked.id, "return").andExpect(status().`is`(422))
            .andExpect(jsonPath("$.code").value("INVALID_DELIVERY_TRANSITION"))
        transition(courier, picked.id, "delivery-failed").andExpect(status().isOk)
        transition(courier, waiting.id, "pickup").andExpect(status().`is`(422))
            .andExpect(jsonPath("$.code").value("CAPACITY_EXCEEDED"))
        transition(courier, picked.id, "return").andExpect(status().isOk)
            .andExpect(jsonPath("$.status").value("RETURNED"))
        transition(courier, waiting.id, "pickup").andExpect(status().isOk)
    }

    @Test
    fun `failed confirmation attempts commit and persist the lock until expiry`() {
        val dispatcher = login("dispatcher", "dispatcher-pass")
        val courier = createCourier(dispatcher, "Confirmation Courier")
        val order = createDelivery(dispatcher, "1111", 55.751, 37.610, 55.760, 37.620)
        assign(dispatcher, courier, order)
        transition(courier, order.id, "pickup").andExpect(status().isOk)
        transition(courier, order.id, "in-transit").andExpect(status().isOk)
        repeat(4) { attempt ->
            deliver(courier, order.id, "9999").andExpect(status().isConflict)
            assertEquals(attempt + 1, deliveryRepository.findById(UUID.fromString(order.id)).orElseThrow().failedConfirmationAttempts)
        }
        deliver(courier, order.id, "9999").andExpect(status().isTooManyRequests)
        deliver(courier, order.id, order.code).andExpect(status().isTooManyRequests)
        val locked = deliveryRepository.findById(UUID.fromString(order.id)).orElseThrow()
        assertEquals(5, locked.failedConfirmationAttempts)
        assertNotNull(locked.confirmationLockedUntil)
        locked.confirmationLockedUntil = Instant.now().minusSeconds(1)
        deliveryRepository.saveAndFlush(locked)
        deliver(courier, order.id, "9999").andExpect(status().isConflict)
        val afterExpiry = deliveryRepository.findById(UUID.fromString(order.id)).orElseThrow()
        assertEquals(1, afterExpiry.failedConfirmationAttempts)
        assertNull(afterExpiry.confirmationLockedUntil)
        deliver(courier, order.id, order.code).andExpect(status().isOk)
        assertEquals(0, deliveryRepository.findById(UUID.fromString(order.id)).orElseThrow().failedConfirmationAttempts)
    }

    @Test
    fun `concurrent confirmation and manual assignment cannot both succeed`() {
        val dispatcher = login("dispatcher", "dispatcher-pass")
        val courier = createCourier(dispatcher, "Assignment Race Courier")
        val manual = createDelivery(dispatcher, "1111", 55.751, 37.610, 55.760, 37.620)
        val planned = createDelivery(dispatcher, "2222", 55.752, 37.611, 55.761, 37.621)
        val routeId: String = JsonPath.read(createPlan(dispatcher, courier, listOf(planned)), "$.id")
        val start = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(2)
        try {
            val confirmation = executor.submit<Int> {
                start.await()
                mvc.perform(post("/api/v1/route-plans/$routeId/confirm").bearer(dispatcher)).andReturn().response.status
            }
            val assignment = executor.submit<Int> {
                start.await()
                mvc.perform(
                    post("/api/v1/assignments").bearer(dispatcher).contentType(MediaType.APPLICATION_JSON)
                        .content("""{"deliveryId":"${manual.id}","courierId":"${courier.id}"}"""),
                )
                    .andReturn().response.status
            }
            start.countDown()
            val confirmed = confirmation.get(30, TimeUnit.SECONDS)
            val assigned = assignment.get(30, TimeUnit.SECONDS)
            assertEquals(true, (confirmed == 200 && assigned == 409) || (confirmed == 409 && assigned == 204))
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun `cancelled and failed pickups do not block remaining route stops`() {
        val dispatcher = login("dispatcher", "dispatcher-pass")
        val courier = createCourier(dispatcher, "Failed Stop Courier")
        val orders = (1..3).map {
            createDelivery(dispatcher, "1111", 55.751, 37.610, 55.760, 37.620, 7000)
        }
        val body = createPlan(dispatcher, courier, orders)
        val routeId: String = JsonPath.read(body, "$.id")
        val stops: List<Map<String, Any>> = JsonPath.read(body, "$.stops")
        val pickups = stops.filter { it["type"] == "PICKUP" }.map { it["deliveryId"] as String }
        mvc.perform(post("/api/v1/route-plans/$routeId/confirm").bearer(dispatcher)).andExpect(status().isOk)
        mvc.perform(post("/api/v1/deliveries/${pickups[0]}/cancel").bearer(dispatcher)).andExpect(status().isOk)
        mvc.perform(post("/api/v1/courier/routes/$routeId/start").bearer(courier.token)).andExpect(status().isOk)
        transition(courier, pickups[1], "pickup-failed").andExpect(status().isOk)
        transition(courier, pickups[2], "pickup").andExpect(status().isOk)
        transition(courier, pickups[2], "in-transit").andExpect(status().isOk)
        transition(courier, pickups[2], "delivery-failed").andExpect(status().isOk)
        mvc.perform(post("/api/v1/courier/routes/$routeId/complete").bearer(courier.token))
            .andExpect(status().`is`(422)).andExpect(jsonPath("$.code").value("ROUTE_NOT_FINISHED"))
        transition(courier, pickups[2], "return").andExpect(status().isOk)
        mvc.perform(get("/api/v1/deliveries/${pickups[2]}/history").bearer(dispatcher))
            .andExpect(jsonPath("$[5].toStatus").value("RETURNED"))
        mvc.perform(post("/api/v1/courier/routes/$routeId/complete").bearer(courier.token)).andExpect(status().isOk)
    }

    private fun <T> expectSingleQuery(action: () -> T): T {
        val stats = entityManagerFactory.unwrap(SessionFactory::class.java).statistics
        val wasEnabled = stats.isStatisticsEnabled
        stats.isStatisticsEnabled = true
        try {
            val before = stats.prepareStatementCount
            val result = action()
            assertEquals(1L, stats.prepareStatementCount - before)
            return result
        } finally {
            stats.isStatisticsEnabled = wasEnabled
        }
    }

    private fun closeShift(courier: TestCourier) = mvc.perform(post("/api/v1/couriers/me/shifts/close").bearer(courier.token))

    private fun assign(dispatcher: String, courier: TestCourier, order: TestDelivery) {
        mvc.perform(
            post("/api/v1/assignments").bearer(dispatcher).contentType(MediaType.APPLICATION_JSON)
                .content("""{"deliveryId":"${order.id}","courierId":"${courier.id}"}"""),
        )
            .andExpect(status().isNoContent)
    }

    private fun planRequest(dispatcher: String, courier: TestCourier, orders: List<TestDelivery>, requestId: UUID? = null) = mvc.perform(
        post("/api/v1/route-plans").bearer(dispatcher).contentType(MediaType.APPLICATION_JSON)
            .apply { requestId?.let { header("Idempotency-Key", it) } }
            .content(
                """{"courierId":"${courier.id}","deliveryIds":[${orders.joinToString {
                    "\"${it.id}\""
                }}],"start":{"latitude":55.75,"longitude":37.6}}""",
            ),
    )

    private fun createPlan(dispatcher: String, courier: TestCourier, orders: List<TestDelivery>): String =
        planRequest(dispatcher, courier, orders).andExpect(status().isCreated).andReturn().response.contentAsString

    private fun transition(courier: TestCourier, id: String, action: String) =
        mvc.perform(post("/api/v1/courier/deliveries/$id/$action").bearer(courier.token))

    private fun deliver(courier: TestCourier, id: String, code: String) = mvc.perform(
        post("/api/v1/courier/deliveries/$id/deliver").bearer(courier.token).contentType(MediaType.APPLICATION_JSON)
            .content("""{"confirmationCode":"$code"}"""),
    )

    private fun login(username: String, password: String): String {
        val body = mvc.perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"username":"$username","password":"$password"}"""),
        ).andExpect(status().isOk).andReturn().response.contentAsString
        return JsonPath.read(body, "$.accessToken")
    }

    private fun createDelivery(
        token: String,
        code: String,
        pickupLat: Double,
        pickupLon: Double,
        dropoffLat: Double,
        dropoffLon: Double,
        weightGrams: Long = 2000,
        requestId: UUID? = null,
    ): TestDelivery {
        val body = mvc.perform(
            post("/api/v1/deliveries")
                .bearer(token)
                .apply { requestId?.let { header("Idempotency-Key", it) } }
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{
                      "description":"Parcel",
                      "weightGrams":$weightGrams,
                      "recipientName":"Recipient",
                      "recipientPhone":"+70000000000",
                      "confirmationCode":"$code",
                      "pickup":{"latitude":$pickupLat,"longitude":$pickupLon},
                      "dropoff":{"latitude":$dropoffLat,"longitude":$dropoffLon}
                    }
                    """.trimIndent(),
                ),
        ).andExpect(status().isCreated).andReturn().response.contentAsString
        return TestDelivery(JsonPath.read(body, "$.id"), code)
    }

    private fun createCourier(dispatcherToken: String, name: String, requestId: UUID? = null): TestCourier {
        val username = "courier-${System.nanoTime()}"
        val body = mvc.perform(
            post("/api/v1/couriers")
                .bearer(dispatcherToken)
                .apply { requestId?.let { header("Idempotency-Key", it) } }
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{
                      "name":"$name",
                      "maxWeightGrams":10000,
                      "username":"$username",
                      "password":"courier-pass"
                    }
                    """.trimIndent(),
                ),
        ).andExpect(status().isCreated).andReturn().response.contentAsString
        val id: String = JsonPath.read(body, "$.id")
        val token = login(username, "courier-pass")
        mvc.perform(post("/api/v1/couriers/me/shifts/open").bearer(token))
            .andExpect(status().isCreated)
        return TestCourier(id, token)
    }

    private fun org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder.bearer(token: String) =
        header("Authorization", "Bearer $token")

    private data class TestDelivery(val id: String, val code: String)
    private data class TestCourier(val id: String, val token: String)

    companion object {
        private val routing = startRoutingServer(0)

        @AfterAll
        @JvmStatic
        fun stopRouting() {
            routing.shutdownNow().awaitTermination(5, TimeUnit.SECONDS)
        }

        @Container
        @JvmStatic
        val postgres = PostgreSQLContainer("postgres:17-alpine")

        @DynamicPropertySource
        @JvmStatic
        fun databaseProperties(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url", postgres::getJdbcUrl)
            registry.add("spring.datasource.username", postgres::getUsername)
            registry.add("spring.datasource.password", postgres::getPassword)
            registry.add("routemine.grpc.routing-address") { "localhost:${routing.port}" }
        }
    }
}
