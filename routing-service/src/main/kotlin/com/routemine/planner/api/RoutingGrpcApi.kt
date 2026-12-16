package com.routemine.planner.api

import com.routemine.contracts.v1.OptimizeRequest
import com.routemine.contracts.v1.OptimizeResponse
import com.routemine.contracts.v1.Parcel
import com.routemine.contracts.v1.PlannedRoute
import com.routemine.contracts.v1.PlannedStop
import com.routemine.contracts.v1.Point
import com.routemine.contracts.v1.RouteRejection
import com.routemine.contracts.v1.RoutingGrpc
import com.routemine.contracts.v1.StopKind
import com.routemine.planner.domain.CapacityExceeded
import com.routemine.planner.domain.ExactRouteOptimizer
import com.routemine.planner.domain.GeoPoint
import com.routemine.planner.domain.OptimizedStop
import com.routemine.planner.domain.PlanningDelivery
import com.routemine.planner.domain.RouteSolution
import io.grpc.Status
import io.grpc.stub.StreamObserver
import java.util.UUID

class RoutingGrpcApi(private val optimizer: ExactRouteOptimizer) : RoutingGrpc.RoutingImplBase() {
    override fun optimize(request: OptimizeRequest, observer: StreamObserver<OptimizeResponse>) {
        val response = try {
            require(request.hasStart()) { "Start point is required" }
            val parcels = request.parcelsList.map { it.toDomain() }
            optimizer.optimize(request.start.toDomain(), parcels, request.capacityGrams).toProto()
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

    private fun Parcel.toDomain(): PlanningDelivery {
        require(hasPickup() && hasDropoff()) { "Pickup and dropoff are required" }
        return PlanningDelivery(UUID.fromString(deliveryId), weightGrams, pickup.toDomain(), dropoff.toDomain())
    }

    private fun Point.toDomain() = GeoPoint(latitude, longitude)

    private fun RouteSolution.toProto(): OptimizeResponse {
        val route = PlannedRoute.newBuilder()
            .setTotalDistanceMeters(totalDistanceMeters)
            .addAllStops(stops.map { it.toProto() })
        return OptimizeResponse.newBuilder().setRoute(route).build()
    }

    private fun OptimizedStop.toProto(): PlannedStop = PlannedStop.newBuilder()
        .setDeliveryId(deliveryId.toString())
        .setKind(StopKind.valueOf(type.name))
        .setLocation(Point.newBuilder().setLatitude(location.latitude).setLongitude(location.longitude))
        .setDistanceFromPreviousMeters(distanceFromPreviousMeters)
        .build()
}
