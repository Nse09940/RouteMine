package com.routemine.mobile.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun FilterRow(
    query: String,
    hint: String,
    change: (String) -> Unit,
    counts: Map<String, Int>,
    selected: String,
    select: (String) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth / LocalDensity.current.fontScale >= 760.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.weight(1f)) { SearchField(query, hint, change) }
                CountFilters(counts, selected, select)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SearchField(query, hint, change)
                CountFilters(counts, selected, select)
            }
        }
    }
}

@Composable
internal fun CountFilters(counts: Map<String, Int>, selected: String, select: (String) -> Unit) {
    val density = LocalDensity.current
    val widths = remember(density) { mutableStateMapOf<String, Dp>() }
    val scroll = rememberScrollState()
    Box(Modifier.clip(CircleShape).background(Fog).horizontalScroll(scroll).padding(horizontal = 4.dp)) {
        // Move one surface behind the labels, including when segments have different widths.
        if (counts.keys.all { it in widths }) {
            val left = counts.keys.takeWhile { it != selected }.fold(0.dp) { sum, key -> sum + widths.getValue(key) }
            val size = widths.getValue(selected)
            val start by animateDpAsState(left, tween(180))
            val width by animateDpAsState(size, tween(180))
            LaunchedEffect(left, size, scroll.viewportSize) {
                if (scroll.viewportSize == 0) return@LaunchedEffect
                val first = with(density) { left.roundToPx() }
                val last = with(density) { (left + size + 8.dp).roundToPx() }
                if (first < scroll.value) scroll.animateScrollTo(first, tween(180))
                else if (last > scroll.value + scroll.viewportSize) scroll.animateScrollTo(last - scroll.viewportSize, tween(180))
            }
            Box(
                Modifier.matchParentSize().padding(vertical = 4.dp).wrapContentWidth(Alignment.Start)
                    .offset(x = start).width(width).shadow(3.dp, CircleShape).background(Color.White, CircleShape),
            )
        }
        Row(Modifier.selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
            counts.forEach { (label, count) ->
                val active = label == selected
                val interactions = remember { MutableInteractionSource() }
                val hovered by interactions.collectIsHoveredAsState()
                val pressed by interactions.collectIsPressedAsState()
                var showFocus by remember { mutableStateOf(false) }
                val underline = showFocus && !hovered && !pressed
                val color by animateColorAsState(
                    when {
                        active -> Ink
                        pressed || underline -> PressedBlue
                        else -> Muted
                    },
                    tween(100),
                )
                Box(
                    Modifier.onSizeChanged { widths[label] = with(density) { it.width.toDp() } }
                        .pointerHoverIcon(PointerIcon.Hand)
                        .onFocusChanged { showFocus = it.isFocused }
                        .selectable(active, interactionSource = interactions, indication = null, role = Role.RadioButton) {
                            showFocus = false
                            if (!active) select(label)
                        }
                        .heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "$label  $count", color = color, style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold, maxLines = 1,
                        textDecoration = if (underline) TextDecoration.Underline else null,
                    )
                }
            }
        }
    }
}
