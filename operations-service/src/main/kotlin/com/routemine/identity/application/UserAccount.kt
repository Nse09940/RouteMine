package com.routemine.identity.application

import com.routemine.identity.domain.UserRole
import java.time.Instant
import java.util.UUID

data class UserAccount(
    val id: UUID,
    val username: String,
    val passwordHash: String,
    val role: UserRole,
    val courierId: UUID?,
    val createdAt: Instant,
)
