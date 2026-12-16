package com.routemine.mobile.ui

import com.routemine.mobile.network.DispatcherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.uuid.Uuid

internal abstract class CreationModel(protected val repository: DispatcherRepository) : RequestModel() {
    // A check can race the original commit. A manual retry must still use the same key.
    private val key = MutableStateFlow<String?>(null)

    protected fun runCreation(label: String, submit: suspend (String) -> Unit) {
        runRequest(label, writing = true) {
            val id = key.value ?: Uuid.random().toString().also { key.value = it }
            submit(id)
            key.value = null
        }
    }

    fun checkCreation() {
        if (!request.value.canCheckCreation) return
        val id = key.value ?: return
        runRequest("Проверяем результат…") {
            recover(repository.creationResult(id))
            key.value = null
        }
    }

    protected abstract suspend fun recover(id: String)
}
