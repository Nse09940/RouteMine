package com.routemine.mobile

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.routemine.mobile.auth.LoginViewModel
import com.routemine.mobile.couriers.CourierForm
import com.routemine.mobile.couriers.CouriersViewModel
import com.routemine.mobile.deliveries.DeliveryForm
import com.routemine.mobile.deliveries.DeliveryViewModel
import com.routemine.mobile.deliveries.PointInput
import com.routemine.mobile.network.*
import com.routemine.mobile.routes.PlanViewModel
import com.routemine.mobile.ui.RequestModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import kotlinx.io.EOFException
import kotlinx.io.IOException
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class NetworkTest {
    private val json = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
    private val form = DeliveryForm("Box", "200", "Anna", "+7 900 000 00 00", "0042", PointInput("1", "2"), PointInput("3", "4"))

    private suspend fun StateFlow<RequestModel.State>.firstIdle() = first { it.pending == null }

    @BeforeTest
    fun setup() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun cleanup() = Dispatchers.resetMain()

    @Test
    fun closedIdleConnectionRetriesGetOnce() = runTest {
        val attempts = mutableListOf<HttpMethod>()
        val engine = MockEngine { request ->
            attempts.add(request.method)
            if (attempts.size == 1) throw IOException("unexpected end of stream", EOFException())
            respond("[]", headers = json)
        }
        HttpClient(engine) { configureApi() }.use { client ->
            val repo = DispatcherRepository(Api(client, "https://example.test"))
            assertTrue(repo.deliveries().isEmpty())
            assertEquals(listOf(HttpMethod.Get, HttpMethod.Get), attempts)
        }
    }

    @Test
    fun repeatedDisconnectStopsAfterSecondGetAndNeverReplaysPost() = runTest {
        val attempts = mutableListOf<HttpMethod>()
        val engine = MockEngine { request ->
            attempts.add(request.method)
            throw IOException("unexpected end of stream", EOFException())
        }
        HttpClient(engine) { configureApi() }.use { client ->
            val repo = DispatcherRepository(Api(client, "https://example.test"))
            val read = assertFailsWith<ApiException> { repo.deliveries() }
            assertEquals("NO_CONNECTION", read.error.code)
            assertFalse(read.uncertain)
            val write = assertFailsWith<ApiException> { repo.cancel("id") }
            assertTrue(write.uncertain)
            assertEquals(listOf(HttpMethod.Get, HttpMethod.Get, HttpMethod.Post), attempts)
        }
    }

    @Test
    fun otherConnectionErrorsDoNotRetryGet() = runTest {
        val attempts = mutableListOf<HttpMethod>()
        val engine = MockEngine { request ->
            attempts.add(request.method)
            throw IOException("network unavailable")
        }
        HttpClient(engine) { configureApi() }.use { client ->
            val repo = DispatcherRepository(Api(client, "https://example.test"))
            val error = assertFailsWith<ApiException> { repo.deliveries() }
            assertEquals("NO_CONNECTION", error.error.code)
            assertEquals(listOf(HttpMethod.Get), attempts)
        }
    }

    @Test
    fun serverErrorDoesNotRetryGet() = runTest {
        val engine = MockEngine { respond("""{"code":"DEPENDENCY_ERROR"}""", HttpStatusCode.BadGateway, json) }
        HttpClient(engine) { configureApi() }.use { client ->
            val repo = DispatcherRepository(Api(client, "https://example.test"))
            val error = assertFailsWith<ApiException> { repo.deliveries() }
            assertEquals("DEPENDENCY_ERROR", error.error.code)
            assertEquals(1, engine.requestHistory.size)
        }
    }

    @Test
    fun rapidTapsAndLostPostResponseRequireExplicitCheck() = runTest {
        val calls = mutableListOf<HttpMethod>()
        val gate = CompletableDeferred<Unit>()
        val engine = MockEngine { request ->
            calls.add(request.method)
            if (request.method == HttpMethod.Post) {
                gate.await()
                throw IOException("connection closed")
            }
            respond("""{"code":"REQUEST_NOT_FOUND"}""", HttpStatusCode.NotFound, json)
        }
        HttpClient(engine) { configureApi() }.use { client ->
            val model = DeliveryViewModel(DispatcherRepository(Api(client, "https://example.test")))
            model.form.value = form
            repeat(3) { model.create() }
            assertNotNull(model.request.value.pending)
            gate.complete(Unit)
            model.request.firstIdle()
            assertTrue(model.request.value.uncertain)
            assertNull(model.createdId.value)
            assertEquals(form, model.form.value)
            model.create()
            model.checkCreation()
            model.request.firstIdle()
            assertEquals(listOf(HttpMethod.Post, HttpMethod.Get), calls)
            assertFalse(model.request.value.uncertain)
            assertEquals("REQUEST_NOT_FOUND", model.request.value.code)
        }
    }

    @Test
    fun missingActiveRouteIsAnEmptyShift() = runTest {
        val engine = MockEngine { request ->
            assertEquals("Bearer test", request.headers[HttpHeaders.Authorization])
            when (request.url.encodedPath) {
                "/api/v1/me" -> respond("""{"username":"courier","role":"COURIER","shiftOpen":true}""", headers = json)
                "/api/v1/courier/routes/active" -> respond("""{"code":"ACTIVE_ROUTE_NOT_FOUND"}""", HttpStatusCode.NotFound, json)
                "/api/v1/courier/deliveries" -> respond("[]", headers = json)
                else -> fail("Unexpected request")
            }
        }
        HttpClient(engine) { configureApi() }.use { client ->
            val work = CourierRepository(Api(client, "https://example.test", "test")).work()
            assertTrue(work.shiftOpen)
            assertNull(work.route)
            assertTrue(work.canClose)
        }
    }

    @Test
    fun dependencyTimeoutKeepsSelectionAndAllowsManualRetry() = runTest {
        val engine = MockEngine { respond("""{"code":"DEPENDENCY_TIMEOUT"}""", HttpStatusCode.GatewayTimeout, json) }
        HttpClient(engine) { configureApi() }.use { client ->
            val repo = DispatcherRepository(Api(client, "https://example.test"))
            val model = PlanViewModel(repo)
            val selection = model.form.value.copy(courierId = "c", selected = setOf("d"), start = PointInput("1", "2"))
            model.form.value = selection
            model.calculate()
            model.request.firstIdle()
            assertEquals(selection, model.form.value)
            assertFalse(model.request.value.uncertain)
            assertNotNull(model.request.value.error)
            assertEquals(1, engine.requestHistory.size)
            model.calculate()
            model.request.firstIdle()
            assertEquals(2, engine.requestHistory.size)
        }
    }

    @Test
    fun secondLostResponseReplacesTheOldCheckAndRecoversTheExactOrder() = runTest {
        val keys = mutableListOf<String>()
        val calls = mutableListOf<HttpMethod>()
        val engine = MockEngine { request ->
            calls.add(request.method)
            if (request.method == HttpMethod.Post) {
                keys.add(requireNotNull(request.headers["Idempotency-Key"]))
                throw IOException("lost response")
            }
            assertEquals("/api/v1/creation-requests/${keys.last()}", request.url.encodedPath)
            if (keys.size == 1) respond("""{"code":"REQUEST_NOT_FOUND"}""", HttpStatusCode.NotFound, json)
            else respond("""{"resourceId":"saved"}""", headers = json)
        }
        HttpClient(engine) { configureApi() }.use { client ->
            val model = DeliveryViewModel(DispatcherRepository(Api(client, "https://example.test")))
            model.form.value = form
            model.create()
            model.request.firstIdle()
            model.checkCreation()
            assertEquals("REQUEST_NOT_FOUND", model.request.firstIdle().code)
            model.create()
            val second = model.request.firstIdle()
            assertTrue(second.uncertain)
            assertEquals("NO_CONNECTION", second.code)
            assertEquals(2, keys.size)
            assertEquals(keys.first(), keys.last())
            model.form.value = form.copy(description = "Edited")
            model.load()
            model.create()
            model.checkCreation()
            assertNull(model.request.firstIdle().error)
            assertEquals("saved", model.createdId.value)
            assertEquals(listOf(HttpMethod.Post, HttpMethod.Get, HttpMethod.Post, HttpMethod.Get), calls)
        }
    }

    @Test
    fun failedCheckKeepsCourierBlockedUntilTheServerConfirmsItsKey() = runTest {
        val calls = mutableListOf<String>()
        val engine = MockEngine { request ->
            calls.add(request.url.encodedPath)
            when (calls.size) {
                1 -> respond("""{"code":"REQUEST_ALREADY_SAVED"}""", HttpStatusCode.Conflict, json)
                2 -> respond("{}", HttpStatusCode.BadGateway, json)
                else -> respond("""{"resourceId":"courier"}""", headers = json)
            }
        }
        HttpClient(engine) { configureApi() }.use { client ->
            val model = CouriersViewModel(DispatcherRepository(Api(client, "https://example.test")))
            model.form.value = CourierForm("Anna", "3000", "courier")
            model.password.setTextAndPlaceCursorAtEnd(kotlin.uuid.Uuid.random().toString())
            model.create()
            assertTrue(model.request.firstIdle().uncertain)
            model.form.value = model.form.value.copy(name = "Changed")
            model.checkCreation()
            assertTrue(model.request.firstIdle().uncertain)
            assertFalse(model.created.value)
            model.create()
            model.checkCreation()
            assertNull(model.request.firstIdle().error)
            val key = assertNotNull(engine.requestHistory.first().headers["Idempotency-Key"])
            val check = "/api/v1/creation-requests/$key"
            assertEquals(listOf("/api/v1/couriers", check, check), calls)
            assertTrue(model.created.value)
            assertTrue(model.password.text.isEmpty())
        }
    }

    @Test
    fun lostCalculationAndConfirmationAreCheckedSeparatelyWithoutReplayingEitherPost() = runTest {
        val calls = mutableListOf<String>()
        val keys = mutableListOf<String>()
        val engine = MockEngine { request ->
            calls.add(request.url.encodedPath)
            request.headers["Idempotency-Key"]?.let(keys::add)
            when {
                request.method == HttpMethod.Post -> throw IOException("lost")
                request.url.encodedPath.contains("creation-requests") -> respond("""{"resourceId":"plan"}""", headers = json)
                else -> {
                    val status = if (calls.size == 3) "DRAFT" else "CONFIRMED"
                    respond(
                        """{"id":"plan","courierId":"c","status":"$status","totalDistanceMeters":10,
                          "start":{"latitude":1.0,"longitude":2.0},"stops":[{"deliveryId":"d","position":1,
                          "type":"PICKUP","location":{"latitude":1.0,"longitude":2.0},"distanceFromPreviousMeters":0}]}""",
                        headers = json,
                    )
                }
            }
        }
        HttpClient(engine) { configureApi() }.use { client ->
            val model = PlanViewModel(DispatcherRepository(Api(client, "https://example.test")))
            model.form.value = PlanViewModel.Form(courierId = "c", selected = setOf("d"), start = PointInput("1", "2"))
            model.calculate()
            assertTrue(model.request.firstIdle().uncertain)
            model.form.value = model.form.value.copy(courierId = "other", start = PointInput("3", "4"))
            model.load()
            model.calculate()
            model.checkCreation()
            assertNull(model.request.firstIdle().error)
            assertEquals("plan", model.form.value.draft?.id)
            assertEquals("c", model.form.value.courierId)
            assertEquals(PointInput("1", "2").point, model.form.value.start.point)
            assertFalse(model.confirmed.value)
            model.confirm()
            assertTrue(model.request.firstIdle().uncertain)
            model.confirm()
            model.checkDraft()
            assertNull(model.request.firstIdle().error)
            assertTrue(model.confirmed.value)
            val key = keys.single()
            val path = "/api/v1/route-plans"
            assertEquals(listOf(path, "/api/v1/creation-requests/$key", "$path/plan", "$path/plan/confirm", "$path/plan"), calls)
        }
    }

    @Test
    fun onlyTheSameAccountAndServerCanResumeAfterExpiry() = runTest {
        val accounts = listOf("first", "first", "second", "second", "second").iterator()
        val engine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/api/v1/auth/login" -> respond("""{"accessToken":"${kotlin.uuid.Uuid.random()}"}""", headers = json)
                "/api/v1/me" -> respond("""{"userId":"${accounts.next()}","username":"qa","role":"DISPATCHER"}""", headers = json)
                else -> respond("{}", HttpStatusCode.Unauthorized, json)
            }
        }
        HttpClient(engine) { configureApi() }.use { client ->
            val address = "https://example.test"
            val login = LoginViewModel(address, client)
            suspend fun signIn(base: String = address): Api {
                login.form.value = LoginViewModel.Form(base, "qa")
                login.password.setTextAndPlaceCursorAtEnd(kotlin.uuid.Uuid.random().toString())
                login.login()
                assertNull(login.request.firstIdle().error)
                assertTrue(login.password.text.isEmpty())
                return assertNotNull(login.session.value).api
            }
            val original = signIn()
            val model = CouriersViewModel(DispatcherRepository(original))
            val courier = CourierForm("A", "3000", "courier")
            model.form.value = courier
            model.password.setTextAndPlaceCursorAtEnd(kotlin.uuid.Uuid.random().toString())
            model.create()
            assertEquals("SESSION_EXPIRED", model.request.firstIdle().code)
            assertTrue(login.session.value!!.expired)
            assertNull(original.token.value)
            assertEquals(courier, model.form.value)
            assertTrue(model.password.text.isEmpty())
            assertSame(original, signIn("$address/api/v1/"))
            assertNotNull(original.token.value)
            assertEquals(1, engine.requestHistory.count { it.url.encodedPath.endsWith("/couriers") })
            assertFailsWith<ApiException> { original.get<Unit>("couriers") }
            val changed = signIn()
            assertNotSame(original, changed)
            assertFailsWith<ApiException> { changed.get<Unit>("couriers") }
            val other = signIn("https://other.test")
            assertNotSame(changed, other)
            login.logout()
            assertNull(login.session.value)
            assertNotSame(other, signIn("https://other.test"))
        }
    }
}
