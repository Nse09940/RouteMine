package com.routemine.tracking.application

import java.util.UUID

interface DeliveryTimeline {
    fun record(event: StatusEvent)
    fun history(deliveryId: UUID): List<StatusEvent>
}
