package com.routemine.routing.application

import com.routemine.common.domain.GeoPoint
import com.routemine.common.error.BusinessRuleException
import com.routemine.common.error.ConflictException
import com.routemine.common.error.ForbiddenException
import com.routemine.common.error.NotFoundException
import com.routemine.common.persistence.CreationRequests
import com.routemine.couriers.application.CourierQuery
import com.routemine.deliveries.application.DeliveryOperations
import com.routemine.routing.domain.RoutePlan
import com.routemine.routing.domain.RouteStop
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.util.UUID

@Service
class RoutePlanningService(
    private val routePlans: RoutePlanRepository,
    private val couriers: CourierQuery,
    private val deliveries: DeliveryOperations,
    private val optimizer: RouteOptimizer,
    private val clock: Clock,
    private val transactions: TransactionTemplate,
    private val requests: CreationRequests,
) : RouteActivityQuery {
    fun plan(courierId: UUID, deliveryIds: Set<UUID>, start: GeoPoint, actorId: UUID, requestId: UUID?): RoutePlan {
        val courier = couriers.getAvailable(courierId)
        requireIdleCourier(courierId)
        val planningDeliveries = deliveries.getForPlanning(deliveryIds)
        val solution = optimizer.optimize(start, planningDeliveries, courier.maxWeightGrams)
        // The RPC never holds a database lock. Recheck availability before committing the draft.
        return checkNotNull(
            transactions.execute {
                couriers.lockAvailable(courierId)
                requireIdleCourier(courierId)
                deliveries.getForPlanning(deliveryIds)
                saveDraft(requests.reserve(actorId, requestId), courierId, start, solution)
            },
        )
    }

    private fun saveDraft(id: UUID, courierId: UUID, start: GeoPoint, solution: RouteSolution): RoutePlan {
        val stops = solution.stops.mapIndexed { index, stop ->
            RouteStop(
                id = UUID.randomUUID(),
                routePlanId = id,
                deliveryId = stop.deliveryId,
                type = stop.type,
                position = index + 1,
                location = stop.location,
                distanceFromPreviousMeters = stop.distanceFromPreviousMeters,
            )
        }
        return routePlans.save(
            RoutePlan(
                id = id,
                courierId = courierId,
                start = start,
                totalDistanceMeters = solution.totalDistanceMeters,
                createdAt = clock.instant(),
                stops = stops,
            ),
        )
    }

    @Transactional(readOnly = true)
    fun get(id: UUID): RoutePlan = routePlans.findById(id)
        ?: throw NotFoundException("ROUTE_NOT_FOUND", "Route $id was not found")

    @Transactional
    fun confirm(id: UUID, actorUserId: UUID): RoutePlan {
        val plan = routePlans.lockById(id)
            ?: throw NotFoundException("ROUTE_NOT_FOUND", "Route plan $id was not found")
        couriers.lockAvailable(plan.courierId)
        requireIdleCourier(plan.courierId)
        deliveries.assignAll(plan.deliveryIds, plan.courierId, plan.id, actorUserId)
        return routePlans.save(plan.confirm(clock.instant()))
    }

    @Transactional
    fun start(id: UUID, courierId: UUID): RoutePlan {
        val plan = lockForExecution(id, courierId)
        return routePlans.save(plan.start(clock.instant()))
    }

    @Transactional
    fun complete(id: UUID, courierId: UUID): RoutePlan {
        val plan = lockForExecution(id, courierId)
        if (!deliveries.allTerminal(plan.deliveryIds)) {
            throw BusinessRuleException("ROUTE_NOT_FINISHED", "All route deliveries must be finished first")
        }
        return routePlans.save(plan.complete(clock.instant()))
    }

    @Transactional(readOnly = true)
    fun active(courierId: UUID): RoutePlan = routePlans.findActiveByCourierId(courierId)
        ?: throw NotFoundException("ACTIVE_ROUTE_NOT_FOUND", "Courier does not have an active route")

    @Transactional(readOnly = true)
    override fun requireNoActiveRoute(courierId: UUID) {
        if (routePlans.hasActiveRoute(courierId)) {
            throw ConflictException("COURIER_HAS_ACTIVE_ROUTE", "Courier already has an active route")
        }
    }

    @Transactional(readOnly = true)
    override fun requireIdleCourier(courierId: UUID) {
        requireNoActiveRoute(courierId)
        deliveries.requireNoUnfinishedAssignments(courierId)
    }

    private fun lockForExecution(id: UUID, courierId: UUID): RoutePlan {
        val plan = routePlans.lockById(id)
            ?: throw NotFoundException("ROUTE_NOT_FOUND", "Route $id was not found")
        if (plan.courierId != courierId) {
            throw ForbiddenException("ROUTE_NOT_ASSIGNED", "Route is not assigned to the current courier")
        }
        couriers.lockAvailable(courierId)
        return plan
    }
}
