package com.routemine.identity.application

interface TokenIssuer {
    fun issue(user: AuthenticatedUser): IssuedToken
}

data class IssuedToken(val value: String, val expiresInSeconds: Long)
