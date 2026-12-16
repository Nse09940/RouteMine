package com.routemine.mobile

import com.routemine.mobile.couriers.CourierForm
import com.routemine.mobile.deliveries.DeliveryForm
import com.routemine.mobile.deliveries.Point
import com.routemine.mobile.deliveries.PointInput
import com.routemine.mobile.deliveries.validCode
import com.routemine.mobile.routes.PlanViewModel
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.*

class FormTest {
    @Test
    fun coordinatesAreFiniteAndAllowCommas() {
        assertEquals(Point(-90.0, 180.0), PointInput("-90", "180").point)
        assertEquals(Point(55.76, 37.6), PointInput("55,76", "37.6").point)
        assertNull(PointInput("91", "37").point)
        assertNull(PointInput("NaN", "180").point)
        assertNull(PointInput("0", "-181").point)
    }

    @Test
    fun requestUsesFlatJsonAndPreservesLeadingZeros() {
        val input = DeliveryForm("Box", "200", "Anna", "+7 900 000 00 00", "0042", PointInput("1", "2"), PointInput("3", "4"))
        assertTrue(input.errors.isEmpty())
        val data = Json.parseToJsonElement(Json.encodeToString(input.request())).jsonObject
        assertEquals("0042", data.getValue("confirmationCode").jsonPrimitive.content)
        assertEquals("200", data.getValue("weightGrams").jsonPrimitive.content)
        assertFalse("request" in data)
        assertTrue("weightGrams" in input.copy(weight = "0").errors)
        assertFalse(validCode("12a4"))
        assertFalse(validCode("123456789"))
    }

    @Test
    fun accountAndPlanningLimitsMatchTheApi() {
        assertEquals(setOf("username", "password"), CourierForm("Test", "5000", "a").errors("123").keys)
        val form = PlanViewModel.Form(courierId = "c", start = PointInput("0", "0"))
        assertFalse(form.ready)
        assertTrue(form.copy(selected = (1..8).map { it.toString() }.toSet()).ready)
        assertFalse(form.copy(selected = (1..9).map { it.toString() }.toSet()).ready)
    }
}
