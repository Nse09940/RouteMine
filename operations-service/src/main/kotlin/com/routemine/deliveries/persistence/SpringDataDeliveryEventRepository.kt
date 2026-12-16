package com.routemine.deliveries.persistence

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface SpringDataDeliveryEventRepository : JpaRepository<DeliveryEventEntity, Long> {
    fun findAllByDeliveryIdOrderByOccurredAtAsc(deliveryId: UUID): List<DeliveryEventEntity>
}
