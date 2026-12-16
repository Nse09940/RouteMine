package com.routemine.couriers.persistence

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface SpringDataShiftRepository : JpaRepository<ShiftEntity, UUID> {
    fun findByCourierIdAndEndedAtIsNull(courierId: UUID): ShiftEntity?
}
