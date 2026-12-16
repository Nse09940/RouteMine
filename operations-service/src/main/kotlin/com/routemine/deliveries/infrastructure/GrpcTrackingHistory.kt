package com.routemine.deliveries.infrastructure

import com.routemine.common.error.ApplicationException
import com.routemine.common.error.FailureKind
import com.routemine.common.grpc.GrpcClients
import com.routemine.contracts.v1.GetDeliveryHistoryRequest
import com.routemine.deliveries.application.TrackingEvent
import com.routemine.deliveries.application.TrackingHistory
import com.routemine.deliveries.domain.DeliveryStatus
import org.springframework.stereotype.Component
import java.time.Instant
import java.util.UUID

@Component
class GrpcTrackingHistory(private val clients: GrpcClients) : TrackingHistory {
    override fun history(deliveryId: UUID): List<TrackingEvent> {
        val request = GetDeliveryHistoryRequest.newBuilder().setDeliveryId(deliveryId.toString()).build()
        val response = clients.read("Tracking") { clients.tracking().getDeliveryHistory(request) }
        try {
            return response.eventsList.map {
                TrackingEvent(
                    it.eventId,
                    if (it.hasFromStatus()) DeliveryStatus.valueOf(it.fromStatus) else null,
                    DeliveryStatus.valueOf(it.toStatus),
                    Instant.ofEpochSecond(it.occurredAt.seconds, it.occurredAt.nanos.toLong()),
                )
            }
        } catch (_: IllegalArgumentException) {
            throw ApplicationException(FailureKind.DEPENDENCY_ERROR, "DEPENDENCY_ERROR", "Tracking returned an invalid result")
        }
    }
}
