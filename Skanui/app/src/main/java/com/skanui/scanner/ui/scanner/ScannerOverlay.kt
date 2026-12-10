package com.skanui.scanner.ui.scanner

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import com.skanui.scanner.ui.theme.Mint
import kotlin.math.min

/** Вертикальне положення центру рамки (частка від висоти екрана). */
const val FRAME_CENTER_FRACTION = 0.42f

private val ScrimColor = Color(0xA6050810)

/**
 * Затемнення навколо рамки, анімовані кутики та «промінь» сканування.
 * [highlight] — код розпізнано: кутики спалахують мʼятним і стискаються.
 */
@Composable
fun ScannerOverlay(highlight: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "scanner")
    val linePosition by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "line",
    )
    val breathe by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe",
    )
    val cornerColor by animateColorAsState(
        targetValue = if (highlight) Mint else Color.White,
        animationSpec = tween(220),
        label = "corner",
    )
    val glow by animateFloatAsState(
        targetValue = if (highlight) 1f else 0f,
        animationSpec = tween(260),
        label = "glow",
    )
    val pop by animateFloatAsState(
        targetValue = if (highlight) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "pop",
    )

    Canvas(modifier) {
        val base = min(size.width * 0.68f, 280.dp.toPx())
        val side = base * pop * (if (highlight) 1f else breathe)
        val center = Offset(size.width / 2f, size.height * FRAME_CENTER_FRACTION)
        val frame = Rect(center = center, radius = side / 2f)
        val radius = 30.dp.toPx()
        val corner = CornerRadius(radius, radius)

        // Затемнення з «вікном»
        val scrim = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(Offset.Zero, size))
            addRoundRect(RoundRect(frame, corner))
        }
        drawPath(scrim, ScrimColor)

        // Промінь сканування
        if (!highlight) {
            val window = Path().apply { addRoundRect(RoundRect(frame, corner)) }
            clipPath(window) {
                val y = frame.top + frame.height * linePosition
                val glowHeight = 84.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Mint.copy(alpha = 0.22f)),
                        startY = y - glowHeight,
                        endY = y,
                    ),
                    topLeft = Offset(frame.left, y - glowHeight),
                    size = Size(frame.width, glowHeight),
                )
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Mint, Color.Transparent),
                        startX = frame.left,
                        endX = frame.right,
                    ),
                    start = Offset(frame.left + 16.dp.toPx(), y),
                    end = Offset(frame.right - 16.dp.toPx(), y),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        // Кутики
        val length = side * 0.18f
        val stroke = 5.dp.toPx()
        if (glow > 0.01f) {
            drawCorners(frame, radius, length, Mint.copy(alpha = 0.35f * glow), stroke * 3.2f)
        }
        drawCorners(frame, radius, length, cornerColor, stroke)
    }
}

private fun DrawScope.drawCorners(frame: Rect, r: Float, length: Float, color: Color, strokeWidth: Float) {
    val path = Path().apply {
        // верхній лівий
        moveTo(frame.left, frame.top + length)
        lineTo(frame.left, frame.top + r)
        arcTo(Rect(frame.left, frame.top, frame.left + 2 * r, frame.top + 2 * r), 180f, 90f, false)
        lineTo(frame.left + length, frame.top)
        // верхній правий
        moveTo(frame.right - length, frame.top)
        lineTo(frame.right - r, frame.top)
        arcTo(Rect(frame.right - 2 * r, frame.top, frame.right, frame.top + 2 * r), 270f, 90f, false)
        lineTo(frame.right, frame.top + length)
        // нижній правий
        moveTo(frame.right, frame.bottom - length)
        lineTo(frame.right, frame.bottom - r)
        arcTo(Rect(frame.right - 2 * r, frame.bottom - 2 * r, frame.right, frame.bottom), 0f, 90f, false)
        lineTo(frame.right - length, frame.bottom)
        // нижній лівий
        moveTo(frame.left + length, frame.bottom)
        lineTo(frame.left + r, frame.bottom)
        arcTo(Rect(frame.left, frame.bottom - 2 * r, frame.left + 2 * r, frame.bottom), 90f, 90f, false)
        lineTo(frame.left, frame.bottom - length)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}
