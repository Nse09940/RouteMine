package com.routemine.common.persistence

import com.routemine.common.error.ConflictException
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Repository
class CreationRequests(private val jdbc: JdbcTemplate) {
    // Both the receipt and its resource must commit or roll back together.
    @Transactional(propagation = Propagation.MANDATORY)
    fun reserve(actorId: UUID, requestId: UUID?): UUID {
        val resourceId = UUID.randomUUID()
        if (requestId == null) return resourceId
        val inserted = jdbc.update(
            "INSERT INTO creation_requests (actor_id, request_id, resource_id) VALUES (?, ?, ?) ON CONFLICT DO NOTHING",
            actorId,
            requestId,
            resourceId,
        )
        if (inserted == 0) throw ConflictException("REQUEST_ALREADY_SAVED", "Check the result of the original request")
        return resourceId
    }

    fun find(actorId: UUID, requestId: UUID): UUID? = jdbc.queryForList(
        "SELECT resource_id FROM creation_requests WHERE actor_id = ? AND request_id = ?",
        UUID::class.java,
        actorId,
        requestId,
    ).singleOrNull()
}
