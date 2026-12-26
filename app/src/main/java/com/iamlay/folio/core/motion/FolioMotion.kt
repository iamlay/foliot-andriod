package com.iamlay.folio.core.motion

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object FolioMotion {
    fun <T> deckSpring(): SpringSpec<T> = spring(dampingRatio = 0.86f, stiffness = 360f)
    fun <T> heroSpring(): SpringSpec<T> = spring(dampingRatio = 0.88f, stiffness = 400f)
    fun <T> flipSpring(): SpringSpec<T> = spring(dampingRatio = 0.78f, stiffness = 220f)
    fun <T> stampSpring(): SpringSpec<T> = spring(dampingRatio = 0.58f, stiffness = 560f)
    fun <T> folderNavSpring(): SpringSpec<T> = spring(dampingRatio = 0.90f, stiffness = 420f)
}

@Composable
fun SpecularSheenOverlay(
    tiltX: Double,
    tiltY: Double,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    intensity: Float = 0.24f,
    drawBorder: Boolean = true
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cr = cornerRadius.toPx()

        val startX = (0.15 + tiltX * 0.42).toFloat() * w
        val startY = (0.05 + tiltY * 0.32).toFloat() * h
        val endX = (0.85 + tiltX * 0.42).toFloat() * w
        val endY = (0.95 + tiltY * 0.32).toFloat() * h

        drawRoundRect(
            brush = Brush.linearGradient(
                0.00f to Color.Transparent,
                0.32f to Color.White.copy(alpha = intensity * 0.24f),
                0.48f to Color.White.copy(alpha = intensity * 0.62f),
                0.64f to Color.White.copy(alpha = intensity * 0.20f),
                1.00f to Color.Transparent,
                start = Offset(startX, startY),
                end = Offset(endX, endY)
            ),
            cornerRadius = CornerRadius(cr, cr),
            size = Size(w, h)
        )

        if (drawBorder) {
            val borderStartX = (0.5 - tiltX * 0.5).coerceIn(0.0, 1.0).toFloat() * w
            val borderEndX = (0.5 + tiltX * 0.5).coerceIn(0.0, 1.0).toFloat() * w
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.42f),
                        Color.White.copy(alpha = 0.10f),
                        Color.White.copy(alpha = 0.26f)
                    ),
                    start = Offset(borderStartX, 0f),
                    end = Offset(borderEndX, h)
                ),
                cornerRadius = CornerRadius(cr, cr),
                size = Size(w, h),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

@Composable
fun MotionSpecularSheenOverlay(
    useMotion: Boolean,
    fallbackTiltX: Double = 0.0,
    fallbackTiltY: Double = 0.0,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    intensity: Float = 0.24f,
    drawBorder: Boolean = true
) {
    val effectiveX = if (useMotion) MotionManager.tiltX else fallbackTiltX
    val effectiveY = if (useMotion) MotionManager.tiltY else fallbackTiltY
    SpecularSheenOverlay(
        tiltX = effectiveX,
        tiltY = effectiveY,
        modifier = modifier,
        cornerRadius = cornerRadius,
        intensity = intensity,
        drawBorder = drawBorder
    )
}

@Composable
fun MotionAmbientOrb(
    useMotion: Boolean = false,
    fallbackTiltX: Double = 0.0,
    fallbackTiltY: Double = 0.0,
    modifier: Modifier = Modifier
) {
    val effectiveX = if (useMotion) MotionManager.tiltX else fallbackTiltX
    val effectiveY = if (useMotion) MotionManager.tiltY else fallbackTiltY
    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width * 0.5f + (90.dp.toPx() + effectiveX.toFloat() * 26.dp.toPx())
        val cy = size.height * 0.5f + (-55.dp.toPx() + effectiveY.toFloat() * 22.dp.toPx())
        val radius = 150.dp.toPx()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(cx, cy),
                radius = radius
            ),
            radius = radius,
            center = Offset(cx, cy)
        )
    }
}

fun Modifier.motionTilt(
    enabled: Boolean,
    maxYaw: Float = 5.0f,
    maxPitch: Float = 4.5f
): Modifier = graphicsLayer {
    if (enabled) {
        rotationY = (MotionManager.tiltX * maxYaw).toFloat()
        rotationX = (-MotionManager.tiltY * maxPitch).toFloat()
        cameraDistance = 12f * density
    }
}
