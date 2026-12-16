package com.routemine.dispatch.application

import com.routemine.common.error.BusinessRuleException
import com.routemine.couriers.application.CourierQuery
import com.routemine.deliveries.application.DeliveryOperations
import com.routemine.routing.application.RouteActivityQuery
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class DispatchService(
    private val couriers: CourierQuery,
    private val deliveries: DeliveryOperations,
    private val routes: RouteActivityQuery,
) {
    @Transactional
    fun assign(deliveryId: UUID, courierId: UUID, actorUserId: UUID) {
        val courier = couriers.lockAvailable(courierId)
        routes.requireNoActiveRoute(courierId)
        val ids = setOf(deliveryId)
        val delivery = deliveries.getForPlanning(ids).single()
        if (delivery.weightGrams > courier.maxWeightGrams) {
            throw BusinessRuleException("CAPACITY_EXCEEDED", "Delivery exceeds courier capacity")
        }
        deliveries.assignAll(ids, courierId, routePlanId = null, actorUserId)
    }
}
