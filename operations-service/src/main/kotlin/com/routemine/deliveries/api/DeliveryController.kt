package com.routemine.deliveries.api

import com.routemine.deliveries.application.DeliveryService
import com.routemine.deliveries.application.DeliveryTracking
import com.routemine.deliveries.application.TrackingEvent
import com.routemine.deliveries.domain.DeliveryEvent
import com.routemine.deliveries.domain.DeliveryStatus
import com.routemine.identity.security.CurrentActor
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/deliveries")
class DeliveryController(
    private val service: DeliveryService,
    private val tracking: DeliveryTracking,
    private val currentActor: CurrentActor,
) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('DISPATCHER')")
    fun create(
        @Valid @RequestBody request: CreateDelivery.Request,
        @RequestHeader("Idempotency-Key", required = false) requestId: UUID?,
    ): CreateDelivery.Response = service.create(request.toCommand(), currentActor.userId(), requestId).toResponse()

    @GetMapping
    @PreAuthorize("hasRole('DISPATCHER')")
    fun list(@RequestParam(required = false) status: DeliveryStatus?): List<DeliveryResponse> = service.list(status).map { it.toResponse() }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('DISPATCHER')")
    fun get(@PathVariable id: UUID): DeliveryResponse = service.get(id).toResponse()

    @GetMapping("/{id}/history")
    @PreAuthorize("hasRole('DISPATCHER')")
    fun history(@PathVariable id: UUID): List<DeliveryEventResponse> = service.history(id).map { it.toResponse() }

    @GetMapping("/{id}/tracking")
    @PreAuthorize("hasRole('DISPATCHER')")
    fun tracking(@PathVariable id: UUID): List<TrackingEvent> = tracking.history(id)

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('DISPATCHER')")
    fun cancel(@PathVariable id: UUID): DeliveryResponse = service.cancel(id, currentActor.userId()).toResponse()

    private fun DeliveryEvent.toResponse() = DeliveryEventResponse(id, fromStatus, toStatus, actorUserId, occurredAt)
}
