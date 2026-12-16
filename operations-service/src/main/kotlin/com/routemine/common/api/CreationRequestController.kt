package com.routemine.common.api

import com.routemine.common.error.NotFoundException
import com.routemine.common.persistence.CreationRequests
import com.routemine.identity.security.CurrentActor
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
class CreationRequestController(private val requests: CreationRequests, private val actor: CurrentActor) {
    @GetMapping("/api/v1/creation-requests/{requestId}")
    @PreAuthorize("hasRole('DISPATCHER')")
    fun get(@PathVariable requestId: UUID): CreationResult {
        val id = requests.find(actor.userId(), requestId)
            ?: throw NotFoundException("REQUEST_NOT_FOUND", "No committed result for this request")
        return CreationResult(id)
    }
}
