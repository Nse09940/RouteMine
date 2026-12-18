package com.routemine.mobile

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.routemine.mobile.deliveries.Point
import com.routemine.mobile.deliveries.PointField
import com.routemine.mobile.deliveries.PointInput
import com.routemine.mobile.maps.MapContent
import com.routemine.mobile.maps.WalkingPath
import com.routemine.mobile.maps.RouteSnapshot
import com.routemine.mobile.maps.MapPin
import com.routemine.mobile.maps.Dropoff
import com.routemine.mobile.ui.Blue
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.*
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class MapUiTest {
    @Test
    fun courierPreviewOpensOnTapWithoutZoomControls() {
        val place = Point.places.values.first()
        val pins = listOf(MapPin(place, "1", Blue, true))
        val expanded = mutableStateOf(false)
        HttpClient(MockEngine { respond("Offline", HttpStatusCode.ServiceUnavailable) }).use { client ->
            runDesktopComposeUiTest(360, 680) {
                setContent {
                    RouteSnapshot(client, pins, WalkingPath(listOf(place))) { expanded.value = true }
                }
                onNodeWithText("+").assertDoesNotExist()
                onNodeWithTag("route-snapshot").performTouchInput { click(center) }
                assertTrue(expanded.value)
            }
        }
    }

    @Test
    fun presetFillsBothFieldsAndReplacesIncompleteManualInput() {
        val form = mutableStateOf(PointInput())
        runDesktopComposeUiTest(360, 680) {
            setContent { Column { PointField("Откуда забрать", form.value, false) { form.value = it } } }
            Point.places.forEach { (name, point) ->
                onNodeWithContentDescription(name).performClick().assertIsSelected()
                assertEquals(PointInput(point), form.value)
                onNodeWithText("Координаты").performClick()
                onNodeWithText(point.latitude.toString()).performTextClearance()
                onNodeWithText(point.longitude.toString()).assertIsDisplayed()
                onNodeWithContentDescription(name).assertIsNotSelected()
            }
        }
    }

    @Test
    fun mapPresetWaitsForConfirmationEvenOffline() {
        val selected = mutableListOf<Point>()
        HttpClient(MockEngine { respond("Offline", HttpStatusCode.ServiceUnavailable) }).use { client ->
            runDesktopComposeUiTest(360, 680) {
                val office = Point.places.getValue("Офис · Тверская")
                setContent { Column { MapContent(client, emptyList(), null) { selected.add(it) } } }
                onNodeWithContentDescription(office.label).performClick().assertIsSelected()
                assertTrue(selected.isEmpty())
                onNodeWithText("Выбрать · ${office.label}").performClick()
                assertEquals(listOf(office), selected)
            }
        }
    }

    @Test
    fun courierCanFocusNextStopAndReturnToOverview() {
        val places = Point.places.values.toList()
        val pins = listOf(MapPin(places[0], "1", Blue, true), MapPin(places[1], "2", Dropoff))
        HttpClient(MockEngine { respond("Offline", HttpStatusCode.ServiceUnavailable) }).use { client ->
            runDesktopComposeUiTest(360, 680) {
                setContent { Column { MapContent(client, pins, null, null) } }
                onNodeWithText("Далее · Забрать").assertIsDisplayed()
                onNodeWithText("Показать").performClick()
                waitForIdle()
                onNodeWithText("2").assertIsNotDisplayed()
                onNodeWithText("Весь маршрут").performClick()
                waitForIdle()
                onNodeWithText("2").assertIsDisplayed()
            }
        }
    }

    @Test
    fun offlineMapCanRetryAndOnlyCommitsConfirmedTap() {
        val selected = mutableListOf<Point>()
        HttpClient(MockEngine { respond("Offline", HttpStatusCode.ServiceUnavailable) }).use { client ->
            runDesktopComposeUiTest(480, 600) {
                setContent { Column { MapContent(client, emptyList(), null) { selected.add(it) } } }
                waitUntil(timeoutMillis = 5000) { onAllNodesWithText("Повторить").fetchSemanticsNodes().isNotEmpty() }
                onNodeWithText("Повторить").performClick()
                onNodeWithText("Выберите точку").assertIsNotEnabled()
                onNodeWithTag("location-map").performTouchInput { click(center) }
                waitUntil(timeoutMillis = 5000) { onAllNodesWithText("Выбрать ·", substring = true).fetchSemanticsNodes().isNotEmpty() }
                assertTrue(selected.isEmpty())
                onNodeWithText("Выбрать ·", substring = true).performClick()
                assertEquals(1, selected.size)
                assertEquals(55.751244, selected.single().latitude, 0.001)
                assertEquals(37.618423, selected.single().longitude, 0.001)
            }
        }
    }
}
