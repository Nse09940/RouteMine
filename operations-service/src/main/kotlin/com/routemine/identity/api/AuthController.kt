package com.routemine.identity.api

import com.routemine.identity.application.AuthService
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/auth")
class AuthController(private val authService: AuthService) {
    @PostMapping("/login")
    fun login(@Valid @RequestBody request: Login.Request): ResponseEntity<Login.Response> {
        val token = authService.login(request.username.trim(), request.password)
        return ResponseEntity.ok(Login.Response(token.value, expiresIn = token.expiresInSeconds))
    }
}
