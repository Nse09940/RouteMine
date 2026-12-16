package com.routemine.identity.application

import com.routemine.common.error.ConflictException
import com.routemine.common.error.UnauthorizedException
import com.routemine.identity.domain.UserRole
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

@Service
class AuthService(
    private val users: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val tokens: TokenIssuer,
    private val clock: Clock,
) : UserAccountPort {
    @Transactional(readOnly = true)
    fun login(username: String, password: String): IssuedToken {
        val user = users.findByUsername(username)
            ?.takeIf { passwordEncoder.matches(password, it.passwordHash) }
            ?: throw UnauthorizedException("INVALID_CREDENTIALS", "Invalid username or password")
        return tokens.issue(AuthenticatedUser(user.id, user.username, user.role, user.courierId))
    }

    @Transactional
    override fun createCourierAccount(username: String, rawPassword: String, courierId: UUID) {
        if (users.existsByUsername(username)) {
            throw ConflictException("USERNAME_EXISTS", "Username is already in use")
        }
        createAccount(username, rawPassword, UserRole.COURIER, courierId)
    }

    @Transactional
    fun ensureDispatcher(username: String, rawPassword: String) {
        if (!users.existsByUsername(username)) {
            createAccount(username, rawPassword, UserRole.DISPATCHER, courierId = null)
        }
    }

    private fun createAccount(username: String, rawPassword: String, role: UserRole, courierId: UUID?) {
        users.save(
            UserAccount(
                id = UUID.randomUUID(),
                username = username,
                passwordHash = requireNotNull(passwordEncoder.encode(rawPassword)),
                role = role,
                courierId = courierId,
                createdAt = clock.instant(),
            ),
        )
    }
}
