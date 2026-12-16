package com.routemine.dispatch.api

import io.swagger.v3.oas.annotations.media.Schema
import java.util.UUID

object ManualAssignment {
    @Schema(name = "ManualAssignmentRequest")
    data class Request(val deliveryId: UUID, val courierId: UUID)

    typealias Response = Unit
}
