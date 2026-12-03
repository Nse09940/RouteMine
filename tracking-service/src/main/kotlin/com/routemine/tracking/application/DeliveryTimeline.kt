package com.routemine.tracking.application

import java.time.Instant
import java.util.UUID

data class StatusEvent(val id: Long, val deliveryId: UUID, val fromStatus: String?, val toStatus: String, val at: Instant) {
    init {
        require(id > 0) { "Event ID must be positive" }
        require(toStatus.isNotBlank()) { "A destination status is required" }
    }
}

interface TimelineRepository {
    fun insert(event: StatusEvent)
    fun history(deliveryId: UUID): List<StatusEvent>
}

class DeliveryTimeline(private val repository: TimelineRepository) {
    fun record(event: StatusEvent) = repository.insert(event)

    fun history(deliveryId: UUID): List<StatusEvent> = repository.history(deliveryId)
}
