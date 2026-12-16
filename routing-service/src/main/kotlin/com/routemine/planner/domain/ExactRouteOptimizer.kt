package com.routemine.planner.domain

class ExactRouteOptimizer(private val distanceMatrixProvider: DistanceMatrixProvider) {
    fun optimize(start: GeoPoint, deliveries: List<PlanningDelivery>, capacityGrams: Long): RouteSolution {
        require(deliveries.size in 1..MAX_DELIVERIES) { "A route needs 1 to $MAX_DELIVERIES deliveries" }
        require(capacityGrams > 0) { "Capacity must be positive" }
        require(deliveries.all { it.weightGrams > 0 }) { "Weights must be positive" }
        require(deliveries.map { it.id }.toSet().size == deliveries.size) { "Delivery IDs must be unique" }
        deliveries.firstOrNull { it.weightGrams > capacityGrams }?.let {
            throw CapacityExceeded()
        }

        val points = buildList {
            add(start)
            addAll(deliveries.map { it.pickup })
            addAll(deliveries.map { it.dropoff })
        }
        val matrix = distanceMatrixProvider.calculate(points)
        val fullMask = (1 shl deliveries.size) - 1
        val memo = HashMap<State, Result>()

        fun solve(state: State): Result {
            if (state.deliveredMask == fullMask) return Result(0, emptyList())
            memo[state]?.let { return it }

            val load = deliveries.indices.sumOf { index ->
                val picked = state.pickedMask and (1 shl index) != 0
                val delivered = state.deliveredMask and (1 shl index) != 0
                if (picked && !delivered) deliveries[index].weightGrams else 0L
            }

            val best = deliveries.indices.fold<Int, Result?>(null) { current, index ->
                val bit = 1 shl index
                val picked = state.pickedMask and bit != 0
                val next = when {
                    !picked && deliveries[index].weightGrams <= capacityGrams - load ->
                        State(state.pickedMask or bit, state.deliveredMask, 1 + index)
                    picked && state.deliveredMask and bit == 0 ->
                        State(state.pickedMask, state.deliveredMask or bit, 1 + deliveries.size + index)
                    else -> return@fold current
                }
                val tail = solve(next)
                val cost = matrix[state.node][next.node] + tail.cost
                if (current == null || cost < current.cost) Result(cost, listOf(next.node) + tail.nodes) else current
            }
            return checkNotNull(best).also { memo[state] = it }
        }

        val result = solve(State(0, 0, 0))
        val stops = (listOf(0) + result.nodes).zipWithNext { previous, node ->
            val pickup = node <= deliveries.size
            val deliveryIndex = if (pickup) node - 1 else node - 1 - deliveries.size
            val delivery = deliveries[deliveryIndex]
            OptimizedStop(
                deliveryId = delivery.id,
                type = if (pickup) StopType.PICKUP else StopType.DROPOFF,
                location = points[node],
                distanceFromPreviousMeters = matrix[previous][node],
            )
        }
        return RouteSolution(stops, result.cost)
    }

    private data class State(val pickedMask: Int, val deliveredMask: Int, val node: Int)
    private data class Result(val cost: Long, val nodes: List<Int>)

    companion object {
        const val MAX_DELIVERIES = 8
    }
}
