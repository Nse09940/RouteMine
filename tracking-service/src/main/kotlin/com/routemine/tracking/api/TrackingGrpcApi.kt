package com.routemine.tracking.api

import com.google.protobuf.Timestamp
import com.routemine.contracts.v1.DeliveryStatusEvent
import com.routemine.contracts.v1.GetDeliveryHistoryRequest
import com.routemine.contracts.v1.GetDeliveryHistoryResponse
import com.routemine.contracts.v1.TrackingGrpc
import com.routemine.tracking.application.DeliveryTimeline
import com.routemine.tracking.application.StatusEvent
import io.grpc.Status
import io.grpc.stub.StreamObserver
import java.sql.SQLException
import java.util.UUID

class TrackingGrpcApi(private val timeline: DeliveryTimeline) : TrackingGrpc.TrackingImplBase() {
    override fun getDeliveryHistory(request: GetDeliveryHistoryRequest, observer: StreamObserver<GetDeliveryHistoryResponse>) {
        val deliveryId = try {
            UUID.fromString(request.deliveryId)
        } catch (_: IllegalArgumentException) {
            observer.onError(Status.INVALID_ARGUMENT.withDescription("Delivery ID must be a UUID").asRuntimeException())
            return
        }
        val events = try {
            timeline.history(deliveryId)
        } catch (exception: SQLException) {
            System.getLogger(javaClass.name).log(System.Logger.Level.WARNING, "Cannot read delivery timeline", exception)
            observer.onError(Status.UNAVAILABLE.asRuntimeException())
            return
        }
        val response = GetDeliveryHistoryResponse.newBuilder().addAllEvents(events.map { it.toProto() }).build()
        observer.onNext(response)
        observer.onCompleted()
    }

    private fun StatusEvent.toProto(): DeliveryStatusEvent {
        val event = DeliveryStatusEvent.newBuilder()
            .setEventId(id)
            .setDeliveryId(deliveryId.toString())
            .setToStatus(toStatus)
            .setOccurredAt(Timestamp.newBuilder().setSeconds(at.epochSecond).setNanos(at.nano))
        fromStatus?.let { event.setFromStatus(it) }
        return event.build()
    }
}
