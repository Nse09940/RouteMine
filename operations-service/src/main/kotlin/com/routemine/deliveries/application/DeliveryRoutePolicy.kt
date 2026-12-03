package com.routemine.deliveries.application

import com.routemine.deliveries.domain.Delivery
import com.routemine.deliveries.domain.DeliveryStatus
import java.util.UUID

interface DeliveryRoutePolicy {
    fun validateTransition(delivery: Delivery, target: DeliveryStatus, routeStatuses: Map<UUID, DeliveryStatus>)
}
