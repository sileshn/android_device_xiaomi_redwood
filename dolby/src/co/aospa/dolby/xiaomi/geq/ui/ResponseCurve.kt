/*
 * SPDX-FileCopyrightText: 2026 Silesh K Nair
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.dolby.xiaomi.geq.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

// Smooth preview of the EQ curve. Bands are log spaced, so drawing them at
// equal horizontal steps approximates a log frequency axis.
@Composable
fun ResponseCurve(
    positions: List<Float>,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val fillColor = lineColor.copy(alpha = 0.16f)
    val zeroColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier) {
        if (positions.size < 2) return@Canvas

        val strokeWidth = 3.dp.toPx()
        val inset = strokeWidth
        val midY = size.height / 2f
        val amplitude = midY - inset
        val stepX = (size.width - 2 * inset) / (positions.size - 1)

        val points = positions.mapIndexed { i, p ->
            Offset(inset + i * stepX, midY - p.coerceIn(-1f, 1f) * amplitude)
        }

        // Catmull-Rom spline through the band points, as cubic beziers
        val curve = Path().apply {
            moveTo(points[0].x, points[0].y)
            for (i in 0 until points.size - 1) {
                val p0 = points[maxOf(i - 1, 0)]
                val p1 = points[i]
                val p2 = points[i + 1]
                val p3 = points[minOf(i + 2, points.size - 1)]
                cubicTo(
                    p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f,
                    p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f,
                    p2.x, p2.y
                )
            }
        }

        val fill = Path().apply {
            addPath(curve)
            lineTo(points.last().x, midY)
            lineTo(points.first().x, midY)
            close()
        }

        drawLine(
            color = zeroColor,
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))
        )
        drawPath(path = fill, color = fillColor)
        drawPath(
            path = curve,
            color = lineColor,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}
