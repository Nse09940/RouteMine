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
            ?: throw UnauthorizedException("INVALID_CREDENTIALS", "Invalid username or password")
        if (!passwordEncoder.matches(password, user.passwordHash)) {
            throw UnauthorizedException("INVALID_CREDENTIALS", "Invalid username or password")
        }
        return tokens.issue(AuthenticatedUser(user.id, user.username, user.role, user.courierId))
    }

    @Transactional
    override fun createCourierAccount(username: String, rawPassword: String, courierId: UUID): UUID {
        if (users.existsByUsername(username)) {
            throw ConflictException("USERNAME_EXISTS", "Username is already in use")
        }
        val id = UUID.randomUUID()
        users.save(
            UserAccount(
                id = id,
                username = username,
                passwordHash = requireNotNull(passwordEncoder.encode(rawPassword)),
                role = UserRole.COURIER,
                courierId = courierId,
                createdAt = clock.instant(),
            ),
        )
        return id
    }

    @Transactional
    fun ensureDispatcher(username: String, rawPassword: String) {
        if (!users.existsByUsername(username)) {
            users.save(
                UserAccount(
                    id = UUID.randomUUID(),
                    username = username,
                    passwordHash = requireNotNull(passwordEncoder.encode(rawPassword)),
                    role = UserRole.DISPATCHER,
                    courierId = null,
                    createdAt = clock.instant(),
                ),
            )
        }
    }
}
