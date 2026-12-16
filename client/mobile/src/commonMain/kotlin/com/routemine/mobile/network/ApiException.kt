package com.routemine.mobile.network

class ApiException(val error: ApiError, val uncertain: Boolean = false) : Exception(error.code)
