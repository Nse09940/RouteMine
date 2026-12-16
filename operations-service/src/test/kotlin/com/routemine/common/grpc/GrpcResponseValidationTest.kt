package com.routemine.common.grpc

import com.google.protobuf.Timestamp
import com.google.protobuf.UnknownFieldSet
import com.routemine.common.domain.GeoPoint
import com.routemine.common.error.ApplicationException
import com.routemine.common.error.FailureKind
import com.routemine.contracts.v1.DeliveryStatusEvent
import com.routemine.contracts.v1.GetDeliveryHistoryRequest
import com.routemine.contracts.v1.GetDeliveryHistoryResponse
import com.routemine.contracts.v1.OptimizeRequest
import com.routemine.contracts.v1.OptimizeResponse
import com.routemine.contracts.v1.PlannedRoute
import com.routemine.contracts.v1.PlannedStop
import com.routemine.contracts.v1.Point
import com.routemine.contracts.v1.RoutingGrpc
import com.routemine.contracts.v1.StopKind
import com.routemine.contracts.v1.TrackingGrpc
import com.routemine.deliveries.domain.PlanningDelivery
import com.routemine.deliveries.infrastructure.GrpcTrackingHistory
import com.routemine.routing.infrastructure.GrpcRouteOptimizer
import io.grpc.BindableService
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder
import io.grpc.stub.StreamObserver
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class GrpcResponseValidationTest {
    @Test
    fun `routing rejects overload wrong coordinates incorrect distances and duplicate stops`() {
        val pickup = GeoPoint(55.0, 37.0)
        val dropoff = GeoPoint(56.0, 38.0)
        val orders = List(2) { PlanningDelivery(UUID.randomUUID(), 7000, pickup, dropoff) }
        fun stop(index: Int, kind: StopKind): PlannedStop {
            val location = if (kind == StopKind.PICKUP) pickup else dropoff
            return PlannedStop.newBuilder().setDeliveryId(orders[index].id.toString()).setKind(kind)
                .setLocation(Point.newBuilder().setLatitude(location.latitude).setLongitude(location.longitude))
                .setDistanceFromPreviousMeters(1).build()
        }
        val a = stop(0, StopKind.PICKUP)
        val b = stop(1, StopKind.PICKUP)
        val endA = stop(0, StopKind.DROPOFF)
        val endB = stop(1, StopKind.DROPOFF)
        val valid = PlannedRoute.newBuilder().addAllStops(listOf(a, endA, b, endB)).setTotalDistanceMeters(4).build()
        val invalid = listOf(
            valid.toBuilder().setStops(1, b).setStops(2, endA).build(),
            valid.toBuilder().setStops(0, a.toBuilder().clearLocation()).build(),
            valid.toBuilder().setStops(0, a.toBuilder().setLocation(a.location.toBuilder().setLatitude(56.0))).build(),
            valid.toBuilder().setStops(0, a.toBuilder().setLocation(a.location.toBuilder().setLongitude(38.0))).build(),
            valid.toBuilder().setTotalDistanceMeters(5).build(),
            valid.toBuilder().setTotalDistanceMeters(3).build(),
            valid.toBuilder().setStops(2, a).build(),
            valid.toBuilder().setStops(0, endA).setStops(1, a).build(),
        )
        val extraFields = UnknownFieldSet.newBuilder().mergeVarintField(100, 1).build()
        val extendedPoint = a.location.toBuilder().setUnknownFields(extraFields)
        val extendedRoute = valid.toBuilder().setStops(0, a.toBuilder().setLocation(extendedPoint)).build()
        val responses = (invalid + valid + extendedRoute).iterator()
        val routing = object : RoutingGrpc.RoutingImplBase() {
            override fun optimize(request: OptimizeRequest, observer: StreamObserver<OptimizeResponse>) {
                observer.onNext(OptimizeResponse.newBuilder().setRoute(responses.next()).build())
                observer.onCompleted()
            }
        }
        withClient(routing) { client ->
            val optimizer = GrpcRouteOptimizer(client)
            for (route in invalid) {
                val failure = assertFailsWith<ApplicationException>("Accepted $route") { optimizer.optimize(pickup, orders, 10000) }
                assertEquals(FailureKind.DEPENDENCY_ERROR, failure.kind)
            }
            val solution = optimizer.optimize(pickup, orders, 10000)
            assertEquals(4L, solution.totalDistanceMeters)
            assertEquals(solution, optimizer.optimize(pickup, orders, 10000))
        }
    }

    @Test
    fun `tracking rejects events with incorrect identity or timestamp`() {
        val id = UUID.randomUUID()
        val event = DeliveryStatusEvent.newBuilder().setDeliveryId(id.toString()).setEventId(1)
            .setToStatus("CREATED").setOccurredAt(Timestamp.newBuilder().setSeconds(1)).build()
        val invalid = listOf(
            event.toBuilder().clearOccurredAt().build(),
            event.toBuilder().setOccurredAt(Timestamp.newBuilder().setSeconds(Long.MAX_VALUE)).build(),
            event.toBuilder().clearEventId().build(),
            event.toBuilder().setDeliveryId(UUID.randomUUID().toString()).build(),
        )
        val responses = (invalid + event).iterator()
        val tracking = object : TrackingGrpc.TrackingImplBase() {
            override fun getDeliveryHistory(request: GetDeliveryHistoryRequest, observer: StreamObserver<GetDeliveryHistoryResponse>) {
                observer.onNext(GetDeliveryHistoryResponse.newBuilder().addEvents(responses.next()).build())
                observer.onCompleted()
            }
        }
        withClient(tracking) { client ->
            val history = GrpcTrackingHistory(client)
            for (record in invalid) {
                val failure = assertFailsWith<ApplicationException>("Accepted $record") { history.history(id) }
                assertEquals(FailureKind.DEPENDENCY_ERROR, failure.kind)
            }
            assertEquals(event.eventId, history.history(id).single().id)
        }
    }

    private fun withClient(service: BindableService, test: (GrpcClients) -> Unit) {
        val server = NettyServerBuilder.forPort(0).addService(service).build().start()
        try {
            val address = "localhost:${server.port}"
            GrpcClients(address, address, 1500).use(test)
        } finally {
            server.shutdownNow().awaitTermination(5, TimeUnit.SECONDS)
        }
    }
}
