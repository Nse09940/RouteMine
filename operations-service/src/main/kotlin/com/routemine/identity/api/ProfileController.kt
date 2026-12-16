package com.routemine.identity.api

import com.routemine.couriers.application.ShiftService
import com.routemine.identity.domain.UserRole
import com.routemine.identity.security.CurrentActor
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class ProfileController(private val shifts: ShiftService, private val actor: CurrentActor) {
    @GetMapping("/api/v1/me")
    fun profile(): ProfileResponse {
        val username = actor.username()
        val role = actor.role()
        if (role == UserRole.DISPATCHER) return ProfileResponse(actor.userId(), username, role)
        val courierId = actor.courierId()
        return ProfileResponse(actor.userId(), username, role, courierId, shifts.isOpen(courierId))
    }
}
