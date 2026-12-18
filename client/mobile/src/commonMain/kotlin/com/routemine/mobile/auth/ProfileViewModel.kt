package com.routemine.mobile.auth

import com.routemine.mobile.network.Api
import com.routemine.mobile.ui.RequestModel
import kotlinx.coroutines.flow.MutableStateFlow

internal class ProfileViewModel(private val api: Api, initial: Profile) : RequestModel() {
    val profile = MutableStateFlow(initial)
    val stats = MutableStateFlow<ProfileStats?>(null)

    fun load() = runRequest("Обновляем профиль…", blocking = false) {
        stats.value = null
        profile.value = api.get("me")
        stats.value = api.get("me/stats")
    }
}
