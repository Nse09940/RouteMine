package com.routemine.identity.persistence

import com.routemine.identity.application.UserAccount
import com.routemine.identity.application.UserRepository
import org.springframework.stereotype.Repository

@Repository
class UserPersistenceAdapter(private val users: UserJpaRepository) : UserRepository {
    override fun findByUsername(username: String): UserAccount? =
        users.findByUsername(username)?.let {
            UserAccount(it.id, it.username, it.passwordHash, it.role, it.courierId, it.createdAt)
        }

    override fun existsByUsername(username: String): Boolean = users.existsByUsername(username)

    override fun save(user: UserAccount) {
        users.save(UserEntity(user.id, user.username, user.passwordHash, user.role, user.courierId, user.createdAt))
    }
}
