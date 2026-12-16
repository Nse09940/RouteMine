package com.routemine.couriers.persistence

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "shifts")
class ShiftEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(name = "courier_id", nullable = false)
    var courierId: UUID = UUID.randomUUID(),

    @Column(name = "started_at", nullable = false)
    var startedAt: Instant = Instant.EPOCH,

    @Column(name = "ended_at")
    var endedAt: Instant? = null,
)
