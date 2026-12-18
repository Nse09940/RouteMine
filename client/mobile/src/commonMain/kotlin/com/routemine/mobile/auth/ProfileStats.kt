package com.routemine.mobile.auth

import kotlinx.serialization.Serializable

@Serializable
internal data class ProfileStats(
    val delivered: Long? = null,
    val returned: Long? = null,
    val completedRoutes: Long? = null,
    val created: Long? = null,
    val assigned: Long? = null,
)
