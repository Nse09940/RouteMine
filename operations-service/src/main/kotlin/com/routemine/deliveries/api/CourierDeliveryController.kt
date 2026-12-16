package com.routemine.deliveries.api

import com.routemine.deliveries.application.DeliveryService
import com.routemine.deliveries.domain.DeliveryStatus
import com.routemine.identity.security.CurrentActor
import jakarta.validation.Valid
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/courier/deliveries")
class CourierDeliveryController(private val service: DeliveryService, private val currentActor: CurrentActor) {
    @GetMapping
    @PreAuthorize("hasRole('COURIER')")
    fun listAssigned(): List<DeliveryResponse> = service.listForCourier(currentActor.courierId()).map { it.toResponse() }

    @PostMapping("/{id}/pickup")
    @PreAuthorize("hasRole('COURIER')")
    fun pickup(@PathVariable id: UUID): DeliveryResponse = transition(id, DeliveryStatus.PICKED_UP)

    @PostMapping("/{id}/in-transit")
    @PreAuthorize("hasRole('COURIER')")
    fun inTransit(@PathVariable id: UUID): DeliveryResponse = transition(id, DeliveryStatus.IN_TRANSIT)

    @PostMapping("/{id}/deliver")
    @PreAuthorize("hasRole('COURIER')")
    fun deliver(@PathVariable id: UUID, @Valid @RequestBody request: ConfirmDelivery.Request): ConfirmDelivery.Response =
        transition(id, DeliveryStatus.DELIVERED, request.confirmationCode)

    @PostMapping("/{id}/pickup-failed")
    @PreAuthorize("hasRole('COURIER')")
    fun pickupFailed(@PathVariable id: UUID): DeliveryResponse = transition(id, DeliveryStatus.PICKUP_FAILED)

    @PostMapping("/{id}/delivery-failed")
    @PreAuthorize("hasRole('COURIER')")
    fun deliveryFailed(@PathVariable id: UUID): DeliveryResponse = transition(id, DeliveryStatus.DELIVERY_FAILED)

    @PostMapping("/{id}/return")
    @PreAuthorize("hasRole('COURIER')")
    fun confirmReturn(@PathVariable id: UUID): DeliveryResponse = transition(id, DeliveryStatus.RETURNED)

    private fun transition(id: UUID, target: DeliveryStatus, code: String? = null): DeliveryResponse {
        val result = service.courierTransition(
            id,
            target,
            currentActor.courierId(),
            currentActor.userId(),
            code,
        )
        return result.toResponse()
    }
}
