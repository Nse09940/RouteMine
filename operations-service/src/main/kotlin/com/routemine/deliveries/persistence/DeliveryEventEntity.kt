package com.routemine.deliveries.persistence

import com.routemine.deliveries.domain.DeliveryStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "delivery_events")
class DeliveryEventEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
    @Column(name = "delivery_id", nullable = false)
    var deliveryId: UUID = UUID.randomUUID(),
    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 30)
    var fromStatus: DeliveryStatus? = null,
    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 30)
    var toStatus: DeliveryStatus = DeliveryStatus.CREATED,
    @Column(name = "actor_user_id")
    var actorUserId: UUID? = null,
    @Column(name = "occurred_at", nullable = false)
    var occurredAt: Instant = Instant.EPOCH,
)
