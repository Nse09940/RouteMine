package com.routemine.common.error

open class ApplicationException(val kind: FailureKind, val code: String, override val message: String) : RuntimeException(message)
