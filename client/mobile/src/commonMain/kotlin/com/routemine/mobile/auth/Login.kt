package com.routemine.mobile.auth

import kotlinx.serialization.Serializable

object Login {
    @Serializable
    data class Request(val username: String, val password: String)

    @Serializable
    data class Response(val accessToken: String)
}
