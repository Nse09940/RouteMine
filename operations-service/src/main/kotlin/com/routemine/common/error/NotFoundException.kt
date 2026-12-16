package com.routemine.common.error

class NotFoundException(code: String, message: String) : ApplicationException(FailureKind.NOT_FOUND, code, message)
