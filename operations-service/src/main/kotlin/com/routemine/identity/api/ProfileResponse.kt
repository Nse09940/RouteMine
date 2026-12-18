package com.routemine.identity.api

import com.fasterxml.jackson.annotation.JsonInclude
import com.routemine.identity.domain.UserRole
import java.util.UUID

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ProfileResponse(
    val userId: UUID,
    val username: String,
    val role: UserRole,
    val courierId: UUID? = null,
    val shiftOpen: Boolean? = null,
    val name: String? = null,
    val maxWeightGrams: Long? = null,
)
