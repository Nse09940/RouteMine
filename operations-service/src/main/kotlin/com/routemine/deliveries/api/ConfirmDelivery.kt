package com.routemine.deliveries.api

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Pattern

object ConfirmDelivery {
    @Schema(name = "ConfirmationCodeRequest")
    data class Request(@field:Pattern(regexp = "[0-9]{4,8}") val confirmationCode: String)

    typealias Response = DeliveryResponse
}
