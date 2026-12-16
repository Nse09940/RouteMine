package com.routemine.common.error

class UnauthorizedException(code: String, message: String) : ApplicationException(FailureKind.UNAUTHENTICATED, code, message)
