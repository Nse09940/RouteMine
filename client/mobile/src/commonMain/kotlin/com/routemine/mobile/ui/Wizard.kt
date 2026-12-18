package com.routemine.mobile.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
internal fun WizardSteps(step: Int, titles: List<String>) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val scale = LocalDensity.current.fontScale
        if (maxHeight / scale < 410.dp || maxWidth / scale < 320.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Note("Шаг ${step + 1} из ${titles.size} · ${titles[step]}")
                LinearProgressIndicator(progress = { (step + 1f) / titles.size }, modifier = Modifier.fillMaxWidth())
            }
        } else {
            StepLabels(step, titles, compact = maxWidth / scale < 400.dp)
        }
    }
}

@Composable
internal fun StepLabels(
    step: Int,
    titles: List<String>,
    compact: Boolean,
    activeColor: Color = Blue,
    onStep: ((Int) -> Unit)? = null,
) {
    Row(Modifier.fillMaxWidth().background(Color.White, MaterialTheme.shapes.large).padding(vertical = 12.dp)) {
        titles.forEachIndexed { item, title ->
            val current = item == step
            val visited = item < step
            val color by animateColorAsState(if (current) activeColor else if (visited) Sky else Fog)
            val action = if (onStep != null && item <= step) {
                Modifier.clip(MaterialTheme.shapes.small).clickable(role = Role.Button, onClickLabel = "Показать время") { onStep(item) }
            } else Modifier
            Column(
                Modifier.weight(1f).then(action),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (item != 0) HorizontalDivider(Modifier.align(Alignment.CenterStart).fillMaxWidth(.5f),
                        color = if (item <= step) Blue else Line)
                    if (item != titles.lastIndex) HorizontalDivider(Modifier.align(Alignment.CenterEnd).fillMaxWidth(.5f),
                        color = if (visited) Blue else Line)
                    Box(Modifier.size(30.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
                        if (visited) Symbol("check", Blue)
                        else Text("${item + 1}", color = if (current) Color.White else Muted, fontWeight = FontWeight.Bold)
                    }
                }
                Text(title, style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    color = if (current) activeColor else Muted,
                    fontWeight = if (current) FontWeight.Bold else FontWeight.Medium)
            }
        }
    }
}

@Composable
internal fun WizardActions(showBack: Boolean, enabled: Boolean, back: () -> Unit, next: @Composable () -> Unit) {
    HorizontalDivider()
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (showBack) TextButton(onClick = back, enabled = enabled) { Text("Назад") }
        if (Wide.current) Spacer(Modifier.weight(1f))
        Box(if (Wide.current) Modifier.width(260.dp) else Modifier.weight(1f)) { next() }
    }
}
