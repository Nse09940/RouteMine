package com.routemine.mobile.deliveries

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import com.routemine.mobile.ui.Line
import com.routemine.mobile.ui.Muted

internal fun phoneDigits(input: String): String? {
    val text = input.trim()
    if (text.any { it !in "0123456789+()-" && !it.isWhitespace() }) return null
    val digits = text.filter { it in '0'..'9' }
    return when {
        text.startsWith("+7") && '+' !in text.drop(1) -> digits.drop(1)
        '+' in text -> null
        digits.length == 11 && digits.first() in "78" -> digits.drop(1)
        else -> digits
    }?.takeIf { it.length <= 10 }
}

private const val mask = "(###) ###-##-##"
private val positions = mask.indices.filter { mask[it] == '#' }

private fun formatted(digits: String): String = buildString {
    var index = 0
    for (char in mask) {
        if (index == digits.length) break
        append(if (char == '#') digits[index++] else char)
    }
}

private val phoneMask = VisualTransformation { input ->
    val display = formatted(input.text)
    TransformedText(AnnotatedString(display), object : OffsetMapping {
        override fun originalToTransformed(offset: Int) = if (offset == input.length) display.length else positions[offset]
        override fun transformedToOriginal(offset: Int) = positions.count { it < offset }
    })
}

@Composable
private fun Flag() {
    val shape = RoundedCornerShape(3.dp)
    Column(Modifier.size(24.dp, 16.dp).clip(shape).border(1.dp, Line, shape).semantics { contentDescription = "Россия" }) {
        for (color in listOf(Color.White, Color(0xFF0039A6), Color(0xFFD52B1E))) {
            Spacer(Modifier.fillMaxWidth().weight(1f).background(color))
        }
    }
}

@Composable
internal fun PhoneField(value: String, error: String?, change: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { phoneDigits(it)?.let(change) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Телефон") },
        leadingIcon = {
            Row(Modifier.padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Flag()
                Text("+7", color = MaterialTheme.colorScheme.onSurface)
                VerticalDivider(Modifier.height(20.dp))
            }
        },
        placeholder = { Text("(000) 000-00-00", color = Muted) },
        visualTransformation = phoneMask,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
    )
}

@Composable
internal fun RecipientPhone(value: String) {
    val digits = phoneDigits(value)
    if (digits?.length == 10) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Flag()
            Text("+7 ${formatted(digits)}")
        }
    } else {
        Text(value)
    }
}
