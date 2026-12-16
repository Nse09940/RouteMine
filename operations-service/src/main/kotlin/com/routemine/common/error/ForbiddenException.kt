package com.routemine.common.error

class ForbiddenException(code: String, message: String) : ApplicationException(FailureKind.FORBIDDEN, code, message)
