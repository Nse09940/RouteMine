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
