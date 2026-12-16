package com.routemine.planner.api

import com.routemine.contracts.v1.OptimizeRequest
import com.routemine.contracts.v1.OptimizeResponse
import com.routemine.contracts.v1.PlannedRoute
import com.routemine.contracts.v1.PlannedStop
import com.routemine.contracts.v1.Point
import com.routemine.contracts.v1.RouteRejection
import com.routemine.contracts.v1.RoutingGrpc
import com.routemine.contracts.v1.StopKind
import com.routemine.planner.domain.CapacityExceeded
import com.routemine.planner.domain.ExactRouteOptimizer
import com.routemine.planner.domain.GeoPoint
import com.routemine.planner.domain.PlanningDelivery
import io.grpc.Status
import io.grpc.stub.StreamObserver
import java.util.UUID

class RoutingGrpcApi(private val optimizer: ExactRouteOptimizer) : RoutingGrpc.RoutingImplBase() {
    override fun optimize(request: OptimizeRequest, observer: StreamObserver<OptimizeResponse>) {
        val response = try {
            require(request.hasStart()) { "Start point is required" }
            val parcels = request.parcelsList.map {
                require(it.hasPickup() && it.hasDropoff()) { "Pickup and dropoff are required" }
                PlanningDelivery(UUID.fromString(it.deliveryId), it.weightGrams, it.pickup.toDomain(), it.dropoff.toDomain())
            }
            val result = optimizer.optimize(request.start.toDomain(), parcels, request.capacityGrams)
            OptimizeResponse.newBuilder().setRoute(
                PlannedRoute.newBuilder().setTotalDistanceMeters(result.totalDistanceMeters).addAllStops(
                    result.stops.map { stop ->
                        PlannedStop.newBuilder()
                            .setDeliveryId(stop.deliveryId.toString())
                            .setKind(StopKind.valueOf(stop.type.name))
                            .setLocation(Point.newBuilder().setLatitude(stop.location.latitude).setLongitude(stop.location.longitude))
                            .setDistanceFromPreviousMeters(stop.distanceFromPreviousMeters)
                            .build()
                    },
                ),
            ).build()
        } catch (_: CapacityExceeded) {
            OptimizeResponse.newBuilder().setRejection(RouteRejection.CAPACITY_EXCEEDED).build()
        } catch (exception: IllegalArgumentException) {
            observer.onError(Status.INVALID_ARGUMENT.withDescription(exception.message).asRuntimeException())
            return
        } catch (exception: Exception) {
            System.getLogger(javaClass.name).log(System.Logger.Level.ERROR, "Route calculation failed", exception)
            observer.onError(Status.INTERNAL.asRuntimeException())
            return
        }
        observer.onNext(response)
        observer.onCompleted()
    }

    private fun Point.toDomain() = GeoPoint(latitude, longitude)
}
