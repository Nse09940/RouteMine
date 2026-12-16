package com.routemine.mobile.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.routemine.mobile.ui.*

@Composable
internal fun LoginScreen(model: LoginViewModel, allowConnection: (String, (Boolean) -> Unit) -> Unit) {
    val form by model.form.collectAsStateWithLifecycle()
    val state by model.request.collectAsStateWithLifecycle()
    val session by model.session.collectAsStateWithLifecycle()
    val settings = remember { mutableStateOf(false) }
    val denied = remember { mutableStateOf(false) }
    fun edit(input: LoginViewModel.Form) {
        denied.value = false
        model.form.value = input
        model.clearError()
    }
    Column(
        Modifier.widthIn(max = 480.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Mark()
            Text("RouteMine", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Вход в систему", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Note("Диспетчер планирует доставки, курьер выполняет маршрут. Войдите под своей учётной записью.")
        }
        Panel {
            if (session?.expired == true) Text("Сессия истекла. Войдите снова.", color = MaterialTheme.colorScheme.error)
            Field("Логин", form.username, if (form.validate && form.username.isBlank()) "Введите логин" else null) {
                edit(form.copy(username = it))
            }
            PasswordField(model.password, if (form.validate && model.password.text.isBlank()) "Введите пароль" else null)
            Feedback(state)
            if (denied.value) {
                Text("Разрешите доступ к локальной сети в настройках приложения или укажите внешний сервер.",
                    color = MaterialTheme.colorScheme.error)
            }
            Action("Войти", state.pending == null) {
                if (!form.validAddress || form.username.isBlank() || model.password.text.isBlank()) {
                    model.login()
                } else {
                    allowConnection(form.baseUrl) { allowed ->
                        denied.value = !allowed
                        if (allowed) model.login()
                    }
                }
            }
            if (session?.expired == true) {
                Note("Войдите в тот же аккаунт на том же сервере, чтобы вернуться к работе.")
                ConfirmAction("Выйти и сбросить ввод", "Удалить несохранённые данные формы?", destructive = true,
                    enabled = state.pending == null, onConfirm = model::logout)
            }
        }
        Column {
            TextButton(onClick = { settings.value = !settings.value }) {
                Text(if (settings.value) "Скрыть настройки" else "Подключение к серверу")
            }
            if (settings.value || form.validate && !form.validAddress) {
                Field("Адрес сервера", form.address, if (form.validAddress) null else "Укажите http:// или https://", KeyboardType.Uri) {
                    edit(form.copy(address = it))
                }
                Note("Для локального запуска укажите адрес компьютера и порт. Для удалённого сервера используйте HTTPS.")
            } else {
                Note(form.address)
            }
        }
    }
}
