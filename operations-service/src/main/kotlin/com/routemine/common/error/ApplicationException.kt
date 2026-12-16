package com.routemine.common.error

enum class FailureKind {
    NOT_FOUND,
    CONFLICT,
    BUSINESS_RULE,
    FORBIDDEN,
    UNAUTHENTICATED,
    RATE_LIMITED,
    DEPENDENCY_UNAVAILABLE,
    DEPENDENCY_TIMEOUT,
    DEPENDENCY_ERROR,
}

open class ApplicationException(val kind: FailureKind, val code: String, override val message: String) : RuntimeException(message)

class NotFoundException(code: String, message: String) : ApplicationException(FailureKind.NOT_FOUND, code, message)

class ConflictException(code: String, message: String) : ApplicationException(FailureKind.CONFLICT, code, message)

class BusinessRuleException(code: String, message: String) : ApplicationException(FailureKind.BUSINESS_RULE, code, message)

class ForbiddenException(code: String, message: String) : ApplicationException(FailureKind.FORBIDDEN, code, message)

class UnauthorizedException(code: String, message: String) : ApplicationException(FailureKind.UNAUTHENTICATED, code, message)
