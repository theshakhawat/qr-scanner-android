package com.qrscanner.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

@Composable
fun ScannerOverlay(
    isScanning: Boolean,
    accentColor: Color = Color(0xFF2DD4BF),
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "laser")
    val laserProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laserY"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        val frameSize = size.minDimension * 0.68f
        val left = (size.width - frameSize) / 2f
        val top = (size.height - frameSize) / 2f - size.height * 0.04f
        val cornerRadius = 24.dp.toPx()

        // Dimmed backdrop
        drawRect(color = Color.Black.copy(alpha = 0.56f))

        // Cut out transparent viewfinder area
        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(left, top),
            size = Size(frameSize, frameSize),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            blendMode = BlendMode.Clear
        )

        // Subtle inner frame border
        drawRoundRect(
            color = Color.White.copy(alpha = 0.3f),
            topLeft = Offset(left, top),
            size = Size(frameSize, frameSize),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            style = Stroke(width = 1.dp.toPx())
        )

        // Corner brackets
        val strokeWidth = 4.5.dp.toPx()
        val bracketLength = 34.dp.toPx()
        val r = cornerRadius

        fun drawCorner(cx: Float, cy: Float, dx: Float, dy: Float) {
            drawLine(
                color = accentColor,
                start = Offset(cx + dx * r, cy),
                end = Offset(cx + dx * bracketLength, cy),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
            drawLine(
                color = accentColor,
                start = Offset(cx, cy + dy * r),
                end = Offset(cx, cy + dy * bracketLength),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
            // Smooth arc connecting horizontal and vertical edges
            val arcTopLeft = Offset(
                x = if (dx > 0) cx else cx - 2 * r,
                y = if (dy > 0) cy else cy - 2 * r
            )
            val startAngle = when {
                dx > 0 && dy > 0 -> 180f
                dx < 0 && dy > 0 -> 270f
                dx < 0 && dy < 0 -> 0f
                else -> 90f
            }
            drawArc(
                color = accentColor,
                startAngle = startAngle,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = Size(2 * r, 2 * r),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        drawCorner(left, top, 1f, 1f)
        drawCorner(left + frameSize, top, -1f, 1f)
        drawCorner(left, top + frameSize, 1f, -1f)
        drawCorner(left + frameSize, top + frameSize, -1f, -1f)

        // Animated laser line while actively scanning
        if (isScanning) {
            val padding = 16.dp.toPx()
            val y = top + padding + (frameSize - 2 * padding) * laserProgress
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        accentColor.copy(alpha = 0.85f),
                        accentColor,
                        accentColor.copy(alpha = 0.85f),
                        Color.Transparent
                    ),
                    startX = left + padding,
                    endX = left + frameSize - padding
                ),
                start = Offset(left + padding, y),
                end = Offset(left + frameSize - padding, y),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
