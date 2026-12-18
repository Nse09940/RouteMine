package com.routemine.mobile

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PlanUiTest {
    @Test
    fun quickStartSurvivesTabsAndConfirmationClearsWizard() {
        val confirmed = AtomicInteger()
        val point = """{"latitude":55.7651,"longitude":37.6056}"""
        val order = """{"id":"d","description":"Книги","recipientName":"Тест","recipientPhone":"0",
            "weightGrams":1200,"pickup":$point,"dropoff":$point,"status":"CREATED"}"""
        val draft = """{"id":"plan","status":"DRAFT","courierId":"c","stops":[],"totalDistanceMeters":0,"start":$point}"""
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/v1/") { exchange ->
            exchange.requestBody.close()
            val response = when (exchange.requestURI.path.removePrefix("/api/v1/")) {
                "auth/login" -> """{"accessToken":"${UUID.randomUUID()}"}"""
                "me" -> """{"username":"qa","role":"DISPATCHER"}"""
                "couriers" -> """[{"id":"c","name":"Вера","shiftOpen":true,"maxWeightGrams":5000}]"""
                "deliveries" -> "[$order]"
                "deliveries/d" -> order
                "deliveries/d/history" -> "[]"
                "route-plans" -> draft
                "route-plans/plan/confirm" -> {
                    confirmed.incrementAndGet()
                    draft.replace("DRAFT", "CONFIRMED")
                }
                else -> error("Unexpected request")
            }
            val body = response.encodeToByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        try {
            runDesktopComposeUiTest(480, 760) {
                setContent { App("http://127.0.0.1:${server.address.port}") }
                fun click(label: String) {
                    val nodes = onAllNodes(hasText(label) and isEnabled() and hasClickAction())
                    waitUntil(label, 6000) { nodes.fetchSemanticsNodes().isNotEmpty() }
                    nodes.onLast().performSemanticsAction(SemanticsActions.OnClick)
                    mainClock.advanceTimeBy(600)
                    waitForIdle()
                }
                onNode(hasSetTextAction() and hasText("Логин")).performTextReplacement("qa")
                onNode(hasSetTextAction() and hasText("Пароль")).performTextReplacement(UUID.randomUUID().toString())
                click("Войти")
                click("Книги")
                click("Добавить в маршрут")
                click("Вера")
                click("К заказам")
                click("Курьеры")
                click("Маршрут")
                click("К точке старта")
                click("Офис")
                click("Назад")
                click("К точке старта")
                click("Рассчитать маршрут")
                click("Назначить маршрут")
                assertEquals(0, confirmed.get())
                click("Назначить маршрут")
                waitUntil("assigned", 6000) { confirmed.get() == 1 && onAllNodesWithText("Создать заказ").fetchSemanticsNodes().isNotEmpty() }
                mainClock.advanceTimeBy(600)
                click("Маршрут")
                waitUntil("empty form", 6000) { onAllNodesWithText("К заказам").fetchSemanticsNodes().isNotEmpty() }
                onNodeWithText("К заказам").assertIsNotEnabled()
                assertEquals(1, confirmed.get())
            }
        } finally {
            server.stop(0)
        }
    }
}
