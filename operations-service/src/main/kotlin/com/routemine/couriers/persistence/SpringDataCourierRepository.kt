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
        select c as courier, (s.id is not null) as shiftOpen
        from CourierEntity c
        left join ShiftEntity s on s.courierId = c.id and s.endedAt is null
        """,
    )
    fun findAllWithAvailability(): List<CourierWithShift>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CourierEntity c where c.id = :id")
    fun lockById(@Param("id") id: UUID): CourierEntity?
}
