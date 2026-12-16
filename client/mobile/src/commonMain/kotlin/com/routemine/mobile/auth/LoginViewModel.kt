package com.routemine.mobile.auth

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import com.routemine.mobile.network.Api
import com.routemine.mobile.network.createHttpClient
import com.routemine.mobile.ui.RequestModel
import io.ktor.client.HttpClient
import io.ktor.http.Url
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class LoginViewModel(defaultAddress: String, private val client: HttpClient = createHttpClient()) : RequestModel() {
    data class Session(val profile: Profile, val api: Api, val expired: Boolean = false) {
        fun canResume(address: String, account: Profile) =
            expired && address == api.baseUrl && profile.userId == account.userId &&
                profile.username == account.username && profile.role == account.role && profile.courierId == account.courierId
    }

    data class Form(
        val address: String,
        val username: String = "",
        val validate: Boolean = false,
    ) {
        val baseUrl get() = address.trim().trimEnd('/').removeSuffix("/api/v1")
        val validAddress get() = runCatching {
            val url = Url(baseUrl)
            (baseUrl.startsWith("http://") || baseUrl.startsWith("https://")) &&
                url.host.isNotBlank() && url.user == null && url.password == null &&
                url.parameters.isEmpty() && url.fragment.isEmpty() && baseUrl.none { it.isWhitespace() }
        }.getOrDefault(false)
    }

    private val signedIn = MutableStateFlow<Session?>(null)
    val session = signedIn.asStateFlow()
    val form = MutableStateFlow(Form(defaultAddress))
    val password = TextFieldState()

    fun login() {
        val input = form.value
        val secret = password.text.toString()
        if (!input.validAddress || input.username.isBlank() || secret.isBlank()) {
            form.value = input.copy(validate = true)
            return
        }
        runRequest("Входим в аккаунт…") {
            val login = Api(client, input.baseUrl)
            val token: Login.Response = login.post("auth/login", Login.Request(input.username.trim(), secret))
            val api = Api(client, input.baseUrl, token.accessToken, ::expire)
            val profile = api.get<Profile>("me")
            password.clearText()
            form.value = Form(input.baseUrl)
            val previous = signedIn.value
            signedIn.value = if (previous != null && previous.canResume(input.baseUrl, profile)) {
                previous.api.token.value = token.accessToken
                Session(profile, previous.api)
            } else {
                Session(profile, api)
            }
        }
    }

    private fun expire(api: Api) {
        val current = signedIn.value ?: return
        if (current.api !== api) return
        form.value = Form(api.baseUrl, current.profile.username)
        signedIn.value = current.copy(expired = true)
        clearError()
    }

    fun logout() {
        signedIn.value?.api?.token?.value = null
        password.clearText()
        form.value = Form(form.value.address)
        signedIn.value = null
        clearError()
    }

    override fun onCleared() = client.close()
}
