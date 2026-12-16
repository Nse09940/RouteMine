package com.routemine.identity.application

interface TokenIssuer {
    fun issue(user: AuthenticatedUser): IssuedToken
}
