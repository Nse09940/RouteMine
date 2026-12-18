package com.routemine.mobile.deliveries

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.routemine.mobile.ui.*

private val parcelWeights = listOf(
    100L, 200L, 250L, 500L, 750L, 1000L, 1200L, 1400L, 1500L, 2000L, 2500L, 3000L,
    4000L, 5000L, 6000L, 7000L, 8000L, 9000L, 10000L, 15000L, 20000L, 25000L, 30000L, 50000L,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WeightField(value: String, error: String?, change: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val grams = value.toLongOrNull()
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = grams?.let(::weight).orEmpty(),
            onValueChange = {},
            readOnly = true,
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            singleLine = true,
            label = { Text("Вес посылки") },
            leadingIcon = { Symbol("orders", if (expanded) Blue else Muted) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            shape = MaterialTheme.shapes.small,
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 300.dp),
            shape = MaterialTheme.shapes.medium,
            containerColor = Color.White,
        ) {
            parcelWeights.forEach { option ->
                val selected = option == grams
                DropdownMenuItem(
                    text = { Text(weight(option), color = if (selected) PressedBlue else Ink) },
                    modifier = Modifier.background(if (selected) Sky else Color.Transparent),
                    trailingIcon = if (selected) { { Symbol("check", Blue) } } else null,
                    onClick = {
                        expanded = false
                        change(option.toString())
                    },
                )
            }
        }
    }
}
