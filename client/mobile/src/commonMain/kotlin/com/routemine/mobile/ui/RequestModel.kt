package com.routemine.mobile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.routemine.mobile.network.ApiException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal open class RequestModel : ViewModel() {
    data class State(
        val pending: String? = null,
        val blocking: Boolean = true,
        val error: String? = null,
        val uncertain: Boolean = false,
        val code: String? = null,
        val fields: Set<String> = emptySet(),
    ) {
        val canCheckCreation get() = uncertain || code == "REQUEST_NOT_FOUND"
    }

    private val current = MutableStateFlow(State())
    val request = current.asStateFlow()

    fun clearError() {
        if (current.value.pending == null && !current.value.canCheckCreation) current.value = State()
    }

    protected open fun onSessionExpired() = Unit

    protected fun runRequest(label: String, writing: Boolean = false, blocking: Boolean = true, action: suspend () -> Unit) {
        val before = current.value
        if (before.pending != null || (writing && before.uncertain)) return
        if (!current.compareAndSet(before, State(pending = label, blocking = blocking))) return
        viewModelScope.launch {
            try {
                action()
                current.value = State()
            } catch (e: ApiException) {
                if (e.error.code == "SESSION_EXPIRED") onSessionExpired()
                val uncertain = if (writing) e.uncertain else before.canCheckCreation && e.error.code != "REQUEST_NOT_FOUND"
                val message = if (uncertain) {
                    "Результат не подтверждён. Проверьте данные на сервере перед повторной отправкой."
                } else {
                    e.error.text
                }
                val fields = when (e.error.code) {
                    "USERNAME_EXISTS" -> setOf("username")
                    "INVALID_CONFIRMATION_CODE", "CONFIRMATION_CODE_LOCKED" -> setOf("confirmationCode")
                    else -> e.error.fieldErrors.keys
                }
                current.value = State(error = message, uncertain = uncertain, code = e.error.code, fields = fields)
            }
        }
    }
}
