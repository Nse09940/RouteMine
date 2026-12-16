package com.routemine.routing.infrastructure

import com.routemine.common.domain.GeoPoint
import com.routemine.common.error.ApplicationException
import com.routemine.common.error.BusinessRuleException
import com.routemine.common.error.FailureKind
import com.routemine.common.grpc.GrpcClients
import com.routemine.contracts.v1.OptimizeRequest
import com.routemine.contracts.v1.Parcel
import com.routemine.contracts.v1.PlannedRoute
import com.routemine.contracts.v1.Point
import com.routemine.contracts.v1.RouteRejection
import com.routemine.deliveries.domain.PlanningDelivery
import com.routemine.routing.application.OptimizedStop
import com.routemine.routing.application.RouteOptimizer
import com.routemine.routing.application.RouteSolution
import com.routemine.routing.domain.StopType
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class GrpcRouteOptimizer(private val clients: GrpcClients) : RouteOptimizer {
    override fun optimize(start: GeoPoint, deliveries: List<PlanningDelivery>, capacityGrams: Long): RouteSolution {
        val request = OptimizeRequest.newBuilder()
            .setStart(start.toProto())
            .setCapacityGrams(capacityGrams)
            .addAllParcels(deliveries.map { it.toProto() })
            .build()
        val response = clients.read("Routing") { clients.routing().optimize(request) }
        if (response.rejection == RouteRejection.CAPACITY_EXCEEDED) {
            throw BusinessRuleException("CAPACITY_EXCEEDED", "A delivery exceeds courier capacity")
        }
        try {
            require(response.hasRoute())
            return response.route.toSolution(deliveries, capacityGrams)
        } catch (_: IllegalArgumentException) {
            throw ApplicationException(FailureKind.DEPENDENCY_ERROR, "DEPENDENCY_ERROR", "Routing returned an invalid result")
        }
    }

    private fun PlannedRoute.toSolution(deliveries: List<PlanningDelivery>, capacityGrams: Long): RouteSolution {
        require(stopsCount == deliveries.size * 2)
        val waiting = deliveries.associateBy { it.id }.toMutableMap()
        val carried = mutableMapOf<UUID, PlanningDelivery>()
        val stops = ArrayList<OptimizedStop>(stopsCount)
        val remainingCapacity = stopsList.fold(capacityGrams) { remaining, stop ->
            val id = UUID.fromString(stop.deliveryId)
            val type = StopType.valueOf(stop.kind.name)
            val (location, capacityAfterStop) = when (type) {
                StopType.PICKUP -> {
                    val delivery = requireNotNull(waiting.remove(id))
                    require(delivery.weightGrams <= remaining)
                    carried[id] = delivery
                    delivery.pickup to (remaining - delivery.weightGrams)
                }
                StopType.DROPOFF -> {
                    val delivery = requireNotNull(carried.remove(id))
                    delivery.dropoff to (remaining + delivery.weightGrams)
                }
            }
            require(stop.hasLocation())
            require(stop.location.latitude == location.latitude && stop.location.longitude == location.longitude)
            stops.add(OptimizedStop(id, type, location, stop.distanceFromPreviousMeters))
            capacityAfterStop
        }
        require(remainingCapacity == capacityGrams)
        val remainingDistance = stops.fold(totalDistanceMeters) { remaining, stop ->
            require(stop.distanceFromPreviousMeters in 0..remaining)
            remaining - stop.distanceFromPreviousMeters
        }
        require(remainingDistance == 0L)
        return RouteSolution(stops, totalDistanceMeters)
    }

    private fun PlanningDelivery.toProto(): Parcel = Parcel.newBuilder()
        .setDeliveryId(id.toString())
        .setWeightGrams(weightGrams)
        .setPickup(pickup.toProto())
        .setDropoff(dropoff.toProto())
        .build()

    private fun GeoPoint.toProto(): Point = Point.newBuilder().setLatitude(latitude).setLongitude(longitude).build()
}
