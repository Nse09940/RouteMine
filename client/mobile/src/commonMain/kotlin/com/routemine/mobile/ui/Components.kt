package com.routemine.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
internal fun Page(
    title: String,
    state: RequestModel.State,
    back: (() -> Unit)? = null,
    reload: (() -> Unit)? = null,
    check: (() -> Unit)? = reload,
    checkLabel: String = "Обновить данные",
    content: LazyListScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (back != null) {
                TextButton(onClick = back, contentPadding = PaddingValues(0.dp)) {
                    Symbol("back", Teal)
                    Text("Назад")
                }
                Spacer(Modifier.width(10.dp))
            }
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (reload != null) TextButton(onClick = reload) { Text("Обновить") }
        }
        if (state.pending != null || state.error != null) {
            Box(Modifier.padding(horizontal = 16.dp)) { Feedback(state, check, checkLabel) }
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp, top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
    }
}

@Composable
internal fun Panel(modifier: Modifier = Modifier, color: Color = Color.White, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().background(color, RoundedCornerShape(20.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
internal fun Title(text: String) = Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

@Composable
internal fun Note(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = Muted)

@Composable
internal fun Badge(text: String, active: Boolean = true) {
    Text(
        text,
        Modifier.background(if (active) Mint else Fog, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 5.dp),
        style = MaterialTheme.typography.labelLarge,
        color = if (active) Teal else Muted,
    )
}

@Composable
internal fun Action(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = enabled, shape = RoundedCornerShape(15.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
internal fun Field(
    label: String,
    value: String,
    error: String? = null,
    keyboard: KeyboardType = KeyboardType.Text,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        singleLine = true,
    )
}

@Composable
internal fun PasswordField(password: TextFieldState, error: String?) {
    OutlinedSecureTextField(
        state = password,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Пароль") },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        shape = RoundedCornerShape(12.dp),
    )
}

@Composable
internal fun Feedback(state: RequestModel.State, retry: (() -> Unit)? = null, label: String = "Обновить данные") {
    if (state.pending != null) {
        Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 3.dp)
                    Text(state.pending)
                }
            }
        }
    }
    if (state.error != null) {
        Panel(color = MaterialTheme.colorScheme.errorContainer) {
            Text(state.error, color = MaterialTheme.colorScheme.onErrorContainer)
            if (retry != null) TextButton(onClick = retry) {
                Text(if (state.uncertain) "Проверить результат" else label)
            }
        }
    }
}

@Composable
internal fun ConfirmAction(
    label: String,
    question: String,
    destructive: Boolean = false,
    enabled: Boolean = true,
    onConfirm: () -> Unit,
) {
    val dialog = remember { mutableStateOf(false) }
    if (destructive) {
        OutlinedButton(onClick = { dialog.value = true }, modifier = Modifier.fillMaxWidth(), enabled = enabled) {
            Text(label, color = MaterialTheme.colorScheme.error)
        }
    } else {
        Action(label, enabled) { dialog.value = true }
    }
    if (dialog.value) {
        AlertDialog(
            onDismissRequest = { dialog.value = false },
            title = { Title(question) },
            confirmButton = {
                TextButton(onClick = {
                    dialog.value = false
                    onConfirm()
                }) { Text(label) }
            },
            dismissButton = { TextButton(onClick = { dialog.value = false }) { Text("Назад") } },
        )
    }
}

@Composable
internal fun Empty(title: String, message: String) {
    Panel {
        Title(title)
        Note(message)
    }
}

internal fun RequestModel.State.field(key: String, formError: String?): String? =
    formError ?: if (key in fields) error else null
