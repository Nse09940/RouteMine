package com.routemine.mobile.network

import com.routemine.mobile.couriers.CreateCourier
import com.routemine.mobile.deliveries.CreateDelivery
import com.routemine.mobile.deliveries.Delivery
import com.routemine.mobile.deliveries.DeliveryEvent
import com.routemine.mobile.routes.CreateRoutePlan
import com.routemine.mobile.routes.RoutePlan

internal class DispatcherRepository(private val api: Api) {
    suspend fun creationResult(key: String): String = api.get<CreationResult>("creation-requests/$key").resourceId
    suspend fun deliveries(): List<Delivery> = api.get("deliveries")
    suspend fun delivery(id: String): Delivery = api.get("deliveries/$id")
    suspend fun history(id: String): List<DeliveryEvent> = api.get("deliveries/$id/history")
    suspend fun create(request: CreateDelivery.Request, key: String): CreateDelivery.Response = api.post("deliveries", request, key)
    suspend fun cancel(id: String): Delivery = api.post("deliveries/$id/cancel")
    suspend fun couriers(): List<CreateCourier.Response> = api.get("couriers")
    suspend fun create(request: CreateCourier.Request, key: String): CreateCourier.Response = api.post("couriers", request, key)
    suspend fun plan(request: CreateRoutePlan.Request, key: String): CreateRoutePlan.Response = api.post("route-plans", request, key)
    suspend fun plan(id: String): RoutePlan = api.get("route-plans/$id")
    suspend fun confirm(id: String): RoutePlan = api.post("route-plans/$id/confirm")
}
