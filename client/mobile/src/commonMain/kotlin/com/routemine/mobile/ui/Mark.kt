package com.routemine.mobile.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
internal fun Mark() {
    Box(Modifier.size(38.dp).background(Teal, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
        Symbol("route", Color.White)
    }
}

@Composable
internal fun Symbol(name: String, tint: Color) {
    Canvas(Modifier.size(24.dp)) {
        val scale = size.width / 24f
        val style = Stroke(scale * 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun p(x: Int, y: Int) = Offset(x * scale, y * scale)
        fun path(points: List<Offset>) {
            drawPath(Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
            }, tint, style = style)
        }
        when (name) {
            "orders" -> {
                path(listOf(p(3, 7), p(12, 2), p(21, 7), p(21, 17), p(12, 22), p(3, 17), p(3, 7), p(12, 12), p(21, 7)))
                path(listOf(p(12, 12), p(12, 22)))
                path(listOf(p(8, 5), p(16, 10)))
            }
            "couriers" -> {
                drawCircle(tint, 4 * scale, p(12, 7), style = style)
                drawPath(Path().apply {
                    moveTo(4 * scale, 21 * scale)
                    cubicTo(4 * scale, 12 * scale, 20 * scale, 12 * scale, 20 * scale, 21 * scale)
                }, tint, style = style)
            }
            "back" -> path(listOf(p(15, 5), p(8, 12), p(15, 19)))
            else -> {
                drawCircle(tint, 2.4f * scale, p(5, 19))
                drawCircle(tint, 2.4f * scale, p(19, 5))
                drawPath(Path().apply {
                    moveTo(5 * scale, 19 * scale)
                    lineTo(15 * scale, 19 * scale)
                    cubicTo(20 * scale, 19 * scale, 20 * scale, 12 * scale, 15 * scale, 12 * scale)
                    lineTo(9 * scale, 12 * scale)
                    cubicTo(4 * scale, 12 * scale, 4 * scale, 5 * scale, 9 * scale, 5 * scale)
                    lineTo(19 * scale, 5 * scale)
                }, tint, style = style)
            }
        }
    }
}
