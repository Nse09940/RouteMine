package com.routemine.routing.api

import com.routemine.identity.security.CurrentActor
import com.routemine.routing.application.RoutePlanningService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/route-plans")
class RoutePlanController(private val service: RoutePlanningService, private val currentActor: CurrentActor) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('DISPATCHER')")
    fun plan(
        @Valid @RequestBody request: CreateRoutePlan.Request,
        @RequestHeader("Idempotency-Key", required = false) requestId: UUID?,
    ): CreateRoutePlan.Response =
        service.plan(request.courierId, request.deliveryIds, request.start.toDomain(), currentActor.userId(), requestId).toResponse()

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('DISPATCHER')")
    fun get(@PathVariable id: UUID): RoutePlanResponse = service.get(id).toResponse()

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasRole('DISPATCHER')")
    fun confirm(@PathVariable id: UUID): RoutePlanResponse = service.confirm(id, currentActor.userId()).toResponse()
}
