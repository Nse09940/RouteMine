package com.routemine.common.error

class BusinessRuleException(code: String, message: String) : ApplicationException(FailureKind.BUSINESS_RULE, code, message)
