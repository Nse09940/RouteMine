package com.routemine.deliveries.application

import java.util.UUID

interface TrackingHistory {
    fun history(deliveryId: UUID): List<TrackingEvent>
}
