package com.routemine.identity.application

import com.routemine.identity.domain.UserRole
import java.time.Instant
import java.util.UUID

interface UserRepository {
    fun findByUsername(username: String): UserAccount?
    fun existsByUsername(username: String): Boolean
    fun save(user: UserAccount)
}

data class UserAccount(
    val id: UUID,
    val username: String,
    val passwordHash: String,
    val role: UserRole,
    val courierId: UUID?,
    val createdAt: Instant,
)
