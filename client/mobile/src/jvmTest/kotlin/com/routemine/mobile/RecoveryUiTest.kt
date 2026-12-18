package com.routemine.mobile

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.routemine.mobile.couriers.Work
import com.routemine.mobile.couriers.WorkScreen
import com.routemine.mobile.couriers.WorkViewModel
import com.routemine.mobile.deliveries.Delivery
import com.routemine.mobile.deliveries.Point
import com.routemine.mobile.network.Api
import com.routemine.mobile.network.CourierRepository
import com.routemine.mobile.network.configureApi
import com.routemine.mobile.routes.RoutePlan
import com.sun.net.httpserver.HttpServer
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import java.net.InetSocketAddress
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class RecoveryUiTest {
    @Test
    fun startingAndDepartingOnlySendAfterConfirmation() {
        val calls = CopyOnWriteArrayList<String>()
        val engine = MockEngine { request ->
            calls.add(request.url.encodedPath)
            // Stop at the command, before the refresh that follows a successful write.
            respond("{}", HttpStatusCode.Conflict)
        }
        HttpClient(engine) { configureApi() }.use { client ->
            val model = WorkViewModel(CourierRepository(Api(client, "https://example.test")))
            val point = Point(0.0, 0.0)
            val stop = RoutePlan.Stop("order", 1, "DROPOFF", point, 0)
            val route = RoutePlan("route", "courier", "CONFIRMED", 0, listOf(stop))
            val order = Delivery("order", "Box", 500, "Name", "70000000000", point, point, "PICKED_UP", routePlanId = "route")
            model.work.value = Work(true, route, mapOf(order.id to order))
            runDesktopComposeUiTest(960, 880) {
                setContent { WorkScreen(model) }
                fun checkConfirmation(label: String, path: String) {
                    val before = calls.size
                    fun press(text: String) {
                        onAllNodesWithText(text).onLast().performSemanticsAction(SemanticsActions.OnClick)
                        waitForIdle()
                    }
                    press(label)
                    press("Назад")
                    assertEquals(before, calls.size)
                    press(label)
                    assertEquals(before, calls.size)
                    press(label)
                    waitUntil("POST $path", 5000) { calls.size > before && model.request.value.pending == null }
                    assertEquals(before + 1, calls.size)
                    assertEquals(path, calls.last())
                }
                checkConfirmation("Начать маршрут", "/api/v1/courier/routes/route/start")
                runOnUiThread {
                    model.clearError()
                    model.work.value = model.work.value!!.copy(route = route.copy(status = "IN_PROGRESS"))
                }
                waitForIdle()
                checkConfirmation("Выехать к получателю", "/api/v1/courier/deliveries/order/in-transit")
            }
        }
    }

    @Test
    fun reauthenticationKeepsTheOriginalNavigationEntryWithoutResubmitting() {
        val attempts = AtomicInteger()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/v1/") { exchange ->
            exchange.requestBody.use { it.readBytes() }
            val (status, body) = when (exchange.requestURI.path.removePrefix("/api/v1/")) {
                "auth/login" -> 200 to """{"accessToken":"${UUID.randomUUID()}"}"""
                "me" -> 200 to """{"userId":"1","username":"qa","role":"DISPATCHER"}"""
                "me/stats" -> 200 to """{"created":2,"assigned":1}"""
                "deliveries" -> 200 to "[]"
                "couriers" -> if (exchange.requestMethod == "GET") 200 to "[]" else {
                    attempts.incrementAndGet()
                    401 to "{}"
                }
                else -> 404 to "{}"
            }
            val bytes = body.encodeToByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(status, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        try {
            runDesktopComposeUiTest(960, 880) {
                setContent { App("http://127.0.0.1:${server.address.port}") }
                fun see(label: String) {
                    waitUntil(label, 6000) { onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
                    waitForIdle()
                }
                fun click(label: String) {
                    see(label)
                    onNodeWithText(label).performSemanticsAction(SemanticsActions.OnClick)
                    waitForIdle()
                    mainClock.advanceTimeBy(500)
                }
                fun fill(label: String, text: String) {
                    onNode(hasSetTextAction() and hasText(label)).performTextReplacement(text)
                    waitForIdle()
                }
                fun signIn() {
                    see("Войти")
                    fill("Логин", "qa")
                    fill("Пароль", UUID.randomUUID().toString())
                    click("Войти")
                }

                signIn()
                see("Заказов пока нет")
                click("Курьеры")
                see("Курьеров пока нет")
                click("Добавить курьера")
                see("Новый курьер")
                fill("Имя курьера", "Вера")
                fill("Грузоподъёмность, г", "5000")
                fill("Логин", "vera")
                fill("Пароль", UUID.randomUUID().toString())
                click("Создать курьера")
                see("Сессия истекла. Войдите снова.")
                onNodeWithText("Вера").assertDoesNotExist()
                signIn()
                see("Новый курьер")
                see("Вера")
                see("5000")
                see("vera")
                assertEquals(1, attempts.get())
                click("Назад")
                see("Курьеров пока нет")
                onNodeWithContentDescription("Личный профиль").performSemanticsAction(SemanticsActions.OnClick)
                mainClock.advanceTimeBy(600)
                see("Выйти")
                click("Выйти")
                onAllNodesWithText("Выйти").onLast().performSemanticsAction(SemanticsActions.OnClick)
                see("Войти")
            }
        } finally {
            server.stop(0)
        }
    }
}
