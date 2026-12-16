package com.routemine.routing.application

import java.util.UUID

interface RouteActivityQuery {
    fun requireIdleCourier(courierId: UUID)
    fun requireNoActiveRoute(courierId: UUID)
}
