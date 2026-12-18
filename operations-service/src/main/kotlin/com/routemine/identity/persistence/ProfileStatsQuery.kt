package com.routemine.identity.persistence

import com.routemine.identity.api.ProfileStats
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class ProfileStatsQuery(private val jdbc: JdbcTemplate) {
    fun courier(id: UUID): ProfileStats = jdbc.queryForObject(
        """
        SELECT count(*) FILTER (WHERE status = 'DELIVERED') AS delivered,
               count(*) FILTER (WHERE status = 'RETURNED') AS returned,
               (SELECT count(*) FROM route_plans WHERE courier_id = ? AND status = 'COMPLETED') AS routes
        FROM deliveries WHERE assigned_courier_id = ?
        """.trimIndent(),
        { row, _ -> ProfileStats(row.getLong("delivered"), row.getLong("returned"), row.getLong("routes")) },
        id,
        id,
    )

    fun dispatcher(id: UUID): ProfileStats = jdbc.queryForObject(
        """
        SELECT count(DISTINCT delivery_id) FILTER (WHERE to_status = 'CREATED') AS created,
               count(DISTINCT delivery_id) FILTER (WHERE to_status = 'ASSIGNED') AS assigned
        FROM delivery_events WHERE actor_user_id = ?
        """.trimIndent(),
        { row, _ -> ProfileStats(created = row.getLong("created"), assigned = row.getLong("assigned")) },
        id,
    )
}
