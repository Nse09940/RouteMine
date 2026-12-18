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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
internal fun Mark() {
    Box(Modifier.size(34.dp).background(Blue, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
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
            "refresh" -> {
                drawArc(tint, 5f, 311f, false, p(4, 4), Size(16 * scale, 16 * scale), style = style)
                path(listOf(p(12, 7), p(18, 7), p(18, 1)))
            }
            "search" -> {
                drawCircle(tint, 7 * scale, p(10, 10), style = style)
                path(listOf(p(15, 15), p(21, 21)))
            }
            "next" -> path(listOf(p(9, 5), p(16, 12), p(9, 19)))
            "close" -> {
                path(listOf(p(6, 6), p(18, 18)))
                path(listOf(p(18, 6), p(6, 18)))
            }
            "check" -> path(listOf(p(4, 12), p(10, 18), p(20, 6)))
            "plus" -> {
                path(listOf(p(5, 12), p(19, 12)))
                path(listOf(p(12, 5), p(12, 19)))
            }
            "map" -> {
                path(listOf(p(2, 6), p(9, 3), p(15, 6), p(22, 3), p(22, 18), p(15, 21), p(9, 18), p(2, 21), p(2, 6)))
                path(listOf(p(9, 3), p(9, 18)))
                path(listOf(p(15, 6), p(15, 21)))
            }
            "office" -> {
                path(listOf(p(5, 21), p(5, 3), p(19, 3), p(19, 21), p(5, 21)))
                for (y in listOf(7, 11, 15)) for (x in listOf(9, 14)) path(listOf(p(x, y), p(x + 1, y)))
            }
            "shop" -> {
                path(listOf(p(4, 11), p(4, 21), p(20, 21), p(20, 11)))
                path(listOf(p(2, 10), p(5, 3), p(19, 3), p(22, 10), p(2, 10)))
                path(listOf(p(9, 21), p(9, 15), p(15, 15), p(15, 21)))
            }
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
