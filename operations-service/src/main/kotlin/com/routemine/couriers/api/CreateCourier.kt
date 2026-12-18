package com.routemine.couriers.api

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

object CreateCourier {
    @Schema(name = "CreateCourierRequest")
    data class Request(
        @field:NotBlank @field:Size(max = 120) val name: String,
        @field:Positive val maxWeightGrams: Long,
        @field:NotBlank @field:Pattern(regexp = "[a-zA-Z0-9._-]{3,80}") val username: String,
        @field:NotBlank @field:Size(min = 8, max = 72) val password: String,
    )

    @Schema(name = "CourierResponse")
    data class Response(
        val id: UUID,
        val name: String,
        val maxWeightGrams: Long,
        val shiftOpen: Boolean,
        val createdAt: Instant,
        val availableForRoute: Boolean,
    )
}
