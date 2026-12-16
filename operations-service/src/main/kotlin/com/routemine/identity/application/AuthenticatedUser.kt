package com.routemine.identity.application

import com.routemine.identity.domain.UserRole
import java.util.UUID

data class AuthenticatedUser(val id: UUID, val username: String, val role: UserRole, val courierId: UUID?)
