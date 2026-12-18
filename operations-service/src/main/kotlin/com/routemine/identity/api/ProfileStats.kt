package com.routemine.identity.api

import com.fasterxml.jackson.annotation.JsonInclude

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ProfileStats(
    val delivered: Long? = null,
    val returned: Long? = null,
    val completedRoutes: Long? = null,
    val created: Long? = null,
    val assigned: Long? = null,
)
