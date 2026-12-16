package com.routemine.identity.application

import java.util.UUID

interface UserAccountPort {
    fun createCourierAccount(username: String, rawPassword: String, courierId: UUID)
}
