package com.routemine.common.error

class ConflictException(code: String, message: String) : ApplicationException(FailureKind.CONFLICT, code, message)
