package com.routemine.mobile.auth

import kotlinx.serialization.Serializable

@Serializable
data class Profile(
    val username: String,
    val role: String,
    val courierId: String? = null,
    val shiftOpen: Boolean? = null,
    val userId: String? = null,
    val name: String? = null,
    val maxWeightGrams: Long? = null,
)
