package com.routemine.couriers.persistence

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface SpringDataCourierRepository : JpaRepository<CourierEntity, UUID> {
    @Query(
        """
        select c as courier, (s.id is not null) as shiftOpen,
               (s.id is not null and not exists (
                   select 1 from RoutePlanEntity r where r.courierId = c.id and r.status in (CONFIRMED, IN_PROGRESS)
               ) and not exists (
                   select 1 from DeliveryEntity d where d.assignedCourierId = c.id
                   and d.status in (ASSIGNED, PICKED_UP, IN_TRANSIT, DELIVERY_FAILED)
               )) as availableForRoute
        from CourierEntity c
        left join ShiftEntity s on s.courierId = c.id and s.endedAt is null
        """,
    )
    fun findAllWithAvailability(): List<CourierWithShift>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CourierEntity c where c.id = :id")
    fun lockById(@Param("id") id: UUID): CourierEntity?
}
