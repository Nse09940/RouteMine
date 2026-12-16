package com.routemine.identity.application

interface UserRepository {
    fun findByUsername(username: String): UserAccount?
    fun existsByUsername(username: String): Boolean
    fun save(user: UserAccount)
}
