package com.routemine.deliveries.application

import com.routemine.common.error.ApplicationException
import com.routemine.common.error.FailureKind

class ConfirmationCodeException(blocked: Boolean) :
    ApplicationException(
        if (blocked) FailureKind.RATE_LIMITED else FailureKind.CONFLICT,
        if (blocked) "CONFIRMATION_CODE_LOCKED" else "INVALID_CONFIRMATION_CODE",
        if (blocked) "Confirmation attempts are temporarily locked" else "Confirmation code is invalid",
    )
