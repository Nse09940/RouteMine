package com.routemine.routing.infrastructure

import com.routemine.common.domain.GeoPoint
import com.routemine.common.error.ApplicationException
import com.routemine.common.error.BusinessRuleException
import com.routemine.common.error.FailureKind
import com.routemine.common.grpc.GrpcClients
import com.routemine.contracts.v1.OptimizeRequest
import com.routemine.contracts.v1.Parcel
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
            .setStart(start.toProto()).setCapacityGrams(capacityGrams)
            .addAllParcels(
                deliveries.map {
                    Parcel.newBuilder().setDeliveryId(it.id.toString()).setWeightGrams(it.weightGrams)
                        .setPickup(it.pickup.toProto()).setDropoff(it.dropoff.toProto()).build()
                },
            ).build()
        val response = clients.read("Routing") { clients.routing().optimize(request) }
        if (response.rejection == RouteRejection.CAPACITY_EXCEEDED) {
            throw BusinessRuleException("CAPACITY_EXCEEDED", "A delivery exceeds courier capacity")
        }
        try {
            require(response.hasRoute())
            val route = response.route
            require(route.totalDistanceMeters >= 0)
            val stops = route.stopsList.map {
                require(it.hasLocation() && it.distanceFromPreviousMeters >= 0)
                OptimizedStop(
                    UUID.fromString(it.deliveryId),
                    StopType.valueOf(it.kind.name),
                    GeoPoint(it.location.latitude, it.location.longitude),
                    it.distanceFromPreviousMeters,
                )
            }
            val byDelivery = stops.groupBy { it.deliveryId }
            require(byDelivery.keys == deliveries.map { it.id }.toSet())
            require(byDelivery.values.all { group -> group.map { it.type } == listOf(StopType.PICKUP, StopType.DROPOFF) })
            return RouteSolution(stops, route.totalDistanceMeters)
        } catch (_: IllegalArgumentException) {
            throw ApplicationException(FailureKind.DEPENDENCY_ERROR, "DEPENDENCY_ERROR", "Routing returned an invalid result")
        }
    }

    private fun GeoPoint.toProto(): Point = Point.newBuilder().setLatitude(latitude).setLongitude(longitude).build()
}
