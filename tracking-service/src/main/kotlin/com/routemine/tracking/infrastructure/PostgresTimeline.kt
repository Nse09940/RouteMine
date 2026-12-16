package com.routemine.tracking.infrastructure

import com.routemine.tracking.application.StatusEvent
import com.routemine.tracking.application.TimelineRepository
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID
import javax.sql.DataSource

class PostgresTimeline(private val database: DataSource) : TimelineRepository {
    override fun insert(event: StatusEvent) {
        database.connection.use { connection ->
            connection.prepareStatement(
                """
                INSERT INTO tracking_events (event_id, delivery_id, from_status, to_status, occurred_at)
                VALUES (?, ?, ?, ?, ?) ON CONFLICT (event_id) DO NOTHING
                """.trimIndent(),
            ).use { statement ->
                statement.queryTimeout = 3
                statement.setLong(1, event.id)
                statement.setObject(2, event.deliveryId)
                statement.setString(3, event.fromStatus)
                statement.setString(4, event.toStatus)
                statement.setObject(5, event.at.atOffset(ZoneOffset.UTC))
                statement.executeUpdate()
            }
        }
    }

    override fun history(deliveryId: UUID): List<StatusEvent> = database.connection.use { connection ->
        connection.prepareStatement(
            """
            SELECT event_id, from_status, to_status, occurred_at FROM tracking_events
            WHERE delivery_id = ? ORDER BY event_id
            """.trimIndent(),
        ).use { statement ->
            statement.queryTimeout = 3
            statement.setObject(1, deliveryId)
            statement.executeQuery().use { rows ->
                buildList {
                    while (rows.next()) {
                        add(
                            StatusEvent(
                                rows.getLong("event_id"),
                                deliveryId,
                                rows.getString("from_status"),
                                rows.getString("to_status"),
                                rows.getObject("occurred_at", OffsetDateTime::class.java).toInstant(),
                            ),
                        )
                    }
                }
            }
        }
    }
}
