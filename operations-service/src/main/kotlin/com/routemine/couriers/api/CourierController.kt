package com.routemine.couriers.api

import com.routemine.couriers.application.CourierService
import com.routemine.couriers.application.ShiftService
import com.routemine.couriers.domain.CourierAvailability
import com.routemine.couriers.domain.Shift
import com.routemine.identity.security.CurrentActor
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/couriers")
class CourierController(private val service: CourierService, private val shifts: ShiftService, private val currentActor: CurrentActor) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('DISPATCHER')")
    fun create(
        @Valid @RequestBody request: CreateCourier.Request,
        @RequestHeader("Idempotency-Key", required = false) requestId: UUID?,
    ): CreateCourier.Response = service.create(
        request.name,
        request.maxWeightGrams,
        request.username,
        request.password,
        currentActor.userId(),
        requestId,
    ).toResponse()

    @GetMapping
    @PreAuthorize("hasRole('DISPATCHER')")
    fun list(): List<CreateCourier.Response> = service.list().map { it.toResponse() }

    @PostMapping("/me/shifts/open")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('COURIER')")
    fun openShift(): ShiftResponse = shifts.openShift(currentActor.courierId()).toResponse()

    @PostMapping("/me/shifts/close")
    @PreAuthorize("hasRole('COURIER')")
    fun closeShift(): ShiftResponse = shifts.closeShift(currentActor.courierId()).toResponse()

    private fun CourierAvailability.toResponse() = CreateCourier.Response(
        courier.id,
        courier.name,
        courier.maxWeightGrams,
        shiftOpen,
        courier.createdAt,
        availableForRoute,
    )

    private fun Shift.toResponse() = ShiftResponse(id, courierId, startedAt, endedAt)
}
