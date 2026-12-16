package com.routemine.identity.api

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank

object Login {
    @Schema(name = "LoginRequest")
    data class Request(@field:NotBlank val username: String, @field:NotBlank val password: String)

    @Schema(name = "TokenResponse")
    data class Response(val accessToken: String, val tokenType: String = "Bearer", val expiresIn: Long)
}
