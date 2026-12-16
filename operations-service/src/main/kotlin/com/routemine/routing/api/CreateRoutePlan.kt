package com.routemine.routing.api

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.Valid
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.Size
import java.util.UUID

object CreateRoutePlan {
    @Schema(name = "CreateRoutePlanRequest")
    data class Request(
        val courierId: UUID,
        @field:NotEmpty @field:Size(max = 8) val deliveryIds: Set<UUID>,
        @field:Valid val start: RoutePointRequest,
    )

    typealias Response = RoutePlanResponse
}
