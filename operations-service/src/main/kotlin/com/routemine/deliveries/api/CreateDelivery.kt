package com.routemine.deliveries.api

import com.routemine.deliveries.application.NewDelivery
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.Size

object CreateDelivery {
    @Schema(name = "CreateDeliveryRequest")
    data class Request(
        @field:NotBlank @field:Size(max = 500) val description: String,
        @field:Positive val weightGrams: Long,
        @field:NotBlank @field:Size(max = 120) val recipientName: String,
        @field:NotBlank @field:Size(max = 40) val recipientPhone: String,
        @field:Pattern(regexp = "[0-9]{4,8}") val confirmationCode: String,
        @field:Valid val pickup: PointRequest,
        @field:Valid val dropoff: PointRequest,
    ) {
        fun toCommand() = NewDelivery(
            description,
            weightGrams,
            recipientName,
            recipientPhone,
            confirmationCode,
            pickup.toDomain(),
            dropoff.toDomain(),
        )
    }

    typealias Response = DeliveryResponse
}
