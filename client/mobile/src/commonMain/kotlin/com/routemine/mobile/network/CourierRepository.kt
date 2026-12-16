package com.routemine.mobile.network

import com.routemine.mobile.auth.Profile
import com.routemine.mobile.couriers.Work
import com.routemine.mobile.deliveries.ConfirmDelivery
import com.routemine.mobile.deliveries.Delivery
import com.routemine.mobile.routes.RoutePlan

internal class CourierRepository(private val api: Api) {
    suspend fun work(): Work {
        val profile = api.get<Profile>("me")
        if (profile.shiftOpen != true) return Work(false)
        val route = try {
            api.get<RoutePlan>("courier/routes/active")
        } catch (e: ApiException) {
            if (e.error.code != "ACTIVE_ROUTE_NOT_FOUND") throw e
            null
        }
        val deliveries = api.get<List<Delivery>>("courier/deliveries")
        return Work(true, route, deliveries.associateBy { it.id })
    }

    suspend fun shift(open: Boolean) {
        api.post<Unit>("couriers/me/shifts/" + if (open) "open" else "close")
    }

    suspend fun start(id: String): RoutePlan = api.post("courier/routes/$id/start")
    suspend fun complete(id: String): RoutePlan = api.post("courier/routes/$id/complete")
    suspend fun transition(id: String, action: String): Delivery = api.post("courier/deliveries/$id/$action")
    suspend fun deliver(id: String, code: String): ConfirmDelivery.Response =
        api.post("courier/deliveries/$id/deliver", ConfirmDelivery.Request(code))
}
