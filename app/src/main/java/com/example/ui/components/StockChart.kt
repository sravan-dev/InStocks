package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke

@Composable
fun StockChart(
    history: List<Double>,
    modifier: Modifier = Modifier,
    isPositive: Boolean = true,
    showGrid: Boolean = true
) {
    val strokeColor = if (isPositive) Color(0xFF006B5E) else Color(0xFFBA1A1A)
    val fillColors = if (isPositive) {
        listOf(strokeColor.copy(alpha = 0.35f), strokeColor.copy(alpha = 0.0f))
    } else {
        listOf(strokeColor.copy(alpha = 0.35f), strokeColor.copy(alpha = 0.0f))
    }

    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

    Canvas(modifier = modifier.fillMaxSize()) {
        if (history.isEmpty()) return@Canvas

        val sizeWidth = size.width
        val sizeHeight = size.height

        val maxVal = history.maxOrNull() ?: 1.0
        val minVal = history.minOrNull() ?: 0.0
        val priceDiff = if (maxVal == minVal) 1.0 else maxVal - minVal

        val points = history.mapIndexed { index, price ->
            val x = (index.toFloat() / (history.size - 1).toFloat()) * sizeWidth
            // Invert Y direction since 0 is at the top
            val y = sizeHeight - (((price - minVal) / priceDiff) * sizeHeight * 0.85f + (sizeHeight * 0.075f)).toFloat()
            Offset(x, y)
        }

        // Draw horizontal grid lines
        if (showGrid) {
            val gridLines = 4
            for (i in 0..gridLines) {
                val gridY = (sizeHeight / gridLines) * i
                drawLine(
                    color = gridColor,
                    start = Offset(0f, gridY),
                    end = Offset(sizeWidth, gridY),
                    strokeWidth = 1f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
                )
            }
        }

        // Draw baseline close dotted indicator
        if (points.isNotEmpty()) {
            val baselineY = sizeHeight - (((history.first() - minVal) / priceDiff) * sizeHeight * 0.85f + (sizeHeight * 0.075f)).toFloat()
            drawLine(
                color = gridColor.copy(alpha = 0.25f),
                start = Offset(0f, baselineY),
                end = Offset(sizeWidth, baselineY),
                strokeWidth = 2.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            )
        }

        // Create fill path (gradient under the line)
        val fillPath = Path().apply {
            if (points.isNotEmpty()) {
                moveTo(points.first().x, sizeHeight)
                points.forEach { point ->
                    lineTo(point.x, point.y)
                }
                lineTo(points.last().x, sizeHeight)
                close()
            }
        }

        // Draw fill gradient
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = fillColors,
                startY = points.map { it.y }.minOrNull() ?: 0f,
                endY = sizeHeight
            )
        )

        // Create line path
        val linePath = Path().apply {
            if (points.isNotEmpty()) {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) {
                    val pPrev = points[i - 1]
                    val pCurr = points[i]
                    // Bezier smoothing for a gorgeous curve
                    val controlX = (pPrev.x + pCurr.x) / 2f
                    cubicTo(controlX, pPrev.y, controlX, pCurr.y, pCurr.x, pCurr.y)
                }
            }
        }

        // Draw smoothed line stroke
        drawPath(
            path = linePath,
            color = strokeColor,
            style = Stroke(
                width = 5f,
                pathEffect = null
            )
        )

        // Draw glow-dots at peak prices
        if (points.isNotEmpty()) {
            val lastPoint = points.last()
            drawCircle(
                color = strokeColor,
                radius = 8f,
                center = lastPoint
            )
            drawCircle(
                color = Color.White,
                radius = 3.5f,
                center = lastPoint
            )
        }
    }
}
