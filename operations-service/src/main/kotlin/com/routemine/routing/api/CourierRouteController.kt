package com.routemine.routing.api

import com.routemine.identity.security.CurrentActor
import com.routemine.routing.application.RoutePlanningService
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/courier/routes")
class CourierRouteController(private val service: RoutePlanningService, private val currentActor: CurrentActor) {
    @GetMapping("/active")
    @PreAuthorize("hasRole('COURIER')")
    fun active(): RoutePlanResponse = service.active(currentActor.courierId()).toResponse()

    @PostMapping("/{id}/start")
    @PreAuthorize("hasRole('COURIER')")
    fun start(@PathVariable id: UUID): RoutePlanResponse = service.start(id, currentActor.courierId()).toResponse()

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasRole('COURIER')")
    fun complete(@PathVariable id: UUID): RoutePlanResponse = service.complete(id, currentActor.courierId()).toResponse()
}
