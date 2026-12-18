package com.routemine.mobile.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.routemine.mobile.deliveries.statusLabel

@Composable
internal fun Page(
    title: String,
    state: RequestModel.State,
    back: (() -> Unit)? = null,
    reload: (() -> Unit)? = null,
    check: (() -> Unit)? = reload,
    checkLabel: String = "Обновить данные",
    createLabel: String? = null,
    create: (() -> Unit)? = null,
    compactHeader: Boolean = false,
    content: LazyListScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        PageHeader(title, state, back, reload, createLabel, create, compact = compactHeader)
        if (!Wide.current && create != null && createLabel != null) {
            Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) { Action(createLabel, onClick = create) }
        }
        Box(Modifier.padding(horizontal = 16.dp)) { Feedback(state, check, checkLabel) }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp, top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

@Composable
internal fun PageHeader(
    title: String,
    state: RequestModel.State,
    back: (() -> Unit)? = null,
    reload: (() -> Unit)? = null,
    createLabel: String? = null,
    create: (() -> Unit)? = null,
    inset: Boolean = true,
    compact: Boolean = false,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = if (inset) 16.dp else 0.dp, vertical = 6.dp).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (back != null && compact) {
            IconButton(
                onClick = back,
                modifier = Modifier.semantics { contentDescription = "Назад" },
                shape = CircleShape,
                colors = IconButtonDefaults.iconButtonColors(containerColor = Fog),
            ) {
                Symbol("back", Ink)
            }
        } else if (back != null) {
            TextButton(onClick = back, contentPadding = PaddingValues(0.dp)) {
                Symbol("back", Blue)
                Text("Назад")
            }
        }
        Text(
            title,
            Modifier.weight(1f),
            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
            fontWeight = if (compact) FontWeight.SemiBold else FontWeight.Bold,
        )
        if (reload != null) RefreshButton(state.pending != null, reload)
        if (Wide.current && create != null && createLabel != null) {
            Button(onClick = create, shape = MaterialTheme.shapes.small) {
                Symbol("plus", Color.White)
                Spacer(Modifier.width(6.dp))
                Text(createLabel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RefreshButton(busy: Boolean, reload: () -> Unit) {
    val rotation = if (busy) {
        rememberInfiniteTransition().animateFloat(0f, 360f, infiniteRepeatable(tween(850, easing = LinearEasing))).value
    } else 0f
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text("Обновить") } },
        state = rememberTooltipState(),
    ) {
        IconButton(onClick = reload, enabled = !busy, modifier = Modifier.semantics { contentDescription = "Обновить" }) {
            Box(Modifier.rotate(rotation)) { Symbol("refresh", if (busy) Blue else Muted) }
        }
    }
}

@Composable
internal fun Avatar(name: String, large: Boolean = false) {
    val initials = name.trim().split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1) }.uppercase()
    Box(Modifier.size(if (large) 64.dp else 36.dp).background(Sky, CircleShape), contentAlignment = Alignment.Center) {
        Text(initials, color = PressedBlue, fontWeight = FontWeight.Bold,
            style = if (large) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun SearchField(value: String, hint: String, change: (String) -> Unit) {
    OutlinedTextField(
        value, change, Modifier.fillMaxWidth(), placeholder = { Text(hint, maxLines = 1) },
        trailingIcon = {
            if (value.isEmpty()) Symbol("search", Muted)
            else IconButton({ change("") }, Modifier.semantics { contentDescription = "Очистить поиск" }) { Symbol("close", Muted) }
        },
        singleLine = true,
        shape = CircleShape,
        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Line, unfocusedContainerColor = Color.White,
            focusedContainerColor = Color.White),
    )
}

@Composable
internal fun Panel(modifier: Modifier = Modifier, color: Color = Color.White, content: @Composable ColumnScope.() -> Unit) {
    val fill by animateColorAsState(color, tween(170))
    val shape = MaterialTheme.shapes.large
    Column(
        // Clip the interaction layer as well as the background.
        Modifier.clip(shape).border(1.dp, if (color == Sky) Blue else Line, shape)
            .then(modifier).fillMaxWidth().background(fill).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
internal fun Title(text: String) = Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

@Composable
internal fun Note(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = Muted)

@Composable
internal fun Badge(text: String, active: Boolean = true, tint: Color = if (active) PressedBlue else Muted) {
    Text(
        text,
        Modifier.background(tint.copy(alpha = 0.09f), RoundedCornerShape(8.dp)).padding(horizontal = 9.dp, vertical = 4.dp),
        style = MaterialTheme.typography.labelLarge,
        color = tint,
    )
}

@Composable
internal fun deliveryColor(status: String) = when (status) {
    "DELIVERED" -> Green
    "DELIVERY_FAILED", "RETURNED" -> Amber
    "CANCELLED", "PICKUP_FAILED" -> MaterialTheme.colorScheme.error
    else -> Blue
}

@Composable
internal fun DeliveryBadge(status: String) {
    val tint = deliveryColor(status)
    Badge(statusLabel(status), tint = if (tint == Blue) PressedBlue else tint)
}

@Composable
internal fun Action(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 50.dp), enabled = enabled, shape = MaterialTheme.shapes.small,
        interactionSource = source, colors = ButtonDefaults.buttonColors(containerColor = if (pressed) PressedBlue else Blue)) {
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
    if (state.pending != null && state.blocking) {
        Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
        TextButton(onClick = { dialog.value = true }, modifier = Modifier.fillMaxWidth(), enabled = enabled) {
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
