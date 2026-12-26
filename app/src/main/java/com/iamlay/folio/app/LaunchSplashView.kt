package com.iamlay.folio.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.motion.HapticManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 1:1 Android Compose port of iOS LaunchSplashView.swift:
 * Pastel cream canvas (#FCFBF7), sunlit halo, matcha pocket with thumb-notch & dashed stitch,
 * peeking peach card, sky-blue notched ticket with sun/cloud & folded-ribbon 'F' mark
 * fluttering down in a 4-stage S-curve into the pocket with squish, confetti sparkles,
 * sunlit sheen sweep, and wordmark reveal (~2.65s, tap anywhere to skip).
 */
@Composable
fun LaunchSplashView(
    onFinish: () -> Unit
) {
    val ticketOffsetY = remember { Animatable(-260f) }
    val ticketOffsetX = remember { Animatable(0f) }
    val ticketRotationZ = remember { Animatable(-14f) }
    val ticketTiltX = remember { Animatable(18f) }
    val ticketAlpha = remember { Animatable(0f) }
    val ticketScale = remember { Animatable(0.92f) }

    val pocketScaleX = remember { Animatable(0.90f) }
    val pocketScaleY = remember { Animatable(0.90f) }
    val pocketAlpha = remember { Animatable(0f) }

    val sparklesProgress = remember { Animatable(0f) }
    val sheenProgress = remember { Animatable(-0.6f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(14f) }
    val overallAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // Stage 0: Pocket materializes softly
        launch { pocketAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing)) }
        launch { pocketScaleX.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)) }
        launch { pocketScaleY.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)) }

        delay(160)

        // Stage 1: Ticket appears above & flutters left
        launch { ticketAlpha.animateTo(1f, tween(240)) }
        launch { ticketScale.animateTo(1f, tween(380)) }
        launch { ticketOffsetY.animateTo(-145f, tween(380, easing = FastOutSlowInEasing)) }
        launch { ticketOffsetX.animateTo(-28f, tween(380, easing = FastOutSlowInEasing)) }
        launch { ticketRotationZ.animateTo(-10f, tween(380, easing = FastOutSlowInEasing)) }
        launch { ticketTiltX.animateTo(12f, tween(380)) }
        delay(360)

        // Stage 2: Flutters right
        launch { ticketOffsetY.animateTo(-72f, tween(360, easing = FastOutSlowInEasing)) }
        launch { ticketOffsetX.animateTo(22f, tween(360, easing = FastOutSlowInEasing)) }
        launch { ticketRotationZ.animateTo(8f, tween(360, easing = FastOutSlowInEasing)) }
        launch { ticketTiltX.animateTo(-6f, tween(360)) }
        delay(340)

        // Stage 3: Aligns cleanly over pocket
        launch { ticketOffsetY.animateTo(-30f, tween(240, easing = FastOutSlowInEasing)) }
        launch { ticketOffsetX.animateTo(0f, tween(240, easing = FastOutSlowInEasing)) }
        launch { ticketRotationZ.animateTo(0f, tween(240, easing = FastOutSlowInEasing)) }
        launch { ticketTiltX.animateTo(0f, tween(240)) }
        delay(220)

        // Stage 4: Tucks into pocket + tactile squish + haptic + sparkles + sheen
        launch {
            ticketOffsetY.animateTo(
                targetValue = 16f,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium)
            )
        }
        delay(80)
        HapticManager.cardTap()

        launch {
            pocketScaleX.animateTo(1.07f, tween(110))
            pocketScaleX.animateTo(1.0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium))
        }
        launch {
            pocketScaleY.animateTo(0.92f, tween(110))
            pocketScaleY.animateTo(1.0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium))
        }

        launch {
            sparklesProgress.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
        }
        launch {
            delay(140)
            sheenProgress.animateTo(1.6f, tween(640, easing = LinearEasing))
        }

        // Stage 5: Wordmark reveal
        delay(160)
        launch { titleAlpha.animateTo(1f, tween(420)) }
        launch { titleOffsetY.animateTo(0f, tween(420, easing = FastOutSlowInEasing)) }

        delay(860)

        // Smooth fade out
        overallAlpha.animateTo(0f, tween(280))
        onFinish()
    }

    val creamBg = Color(0xFFFCFBF7)
    val inkColor = Color(0xFF202F39)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(overallAlpha.value)
            .background(creamBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onFinish() }
            ),
        contentAlignment = Alignment.Center
    ) {
        // Radial sunlit halo
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFF3CC).copy(alpha = 0.72f),
                        Color(0xFFFAE6B8).copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.44f),
                    radius = size.minDimension * 0.62f
                ),
                radius = size.minDimension * 0.62f,
                center = Offset(size.width * 0.5f, size.height * 0.44f)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Animated Pocket + Fluttering Ticket Stage
            Box(
                modifier = Modifier.size(width = 240.dp, height = 220.dp),
                contentAlignment = Alignment.Center
            ) {
                // Confetti Sparkles behind/around pocket
                val sp = sparklesProgress.value
                if (sp > 0.01f && sp < 0.99f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f - 10f
                        val colors = listOf(
                            Color(0xFFF6A468),
                            Color(0xFF7CB9E8),
                            Color(0xFFA7C99B),
                            Color(0xFFF2C96B),
                            Color(0xFFE88D8D),
                            Color(0xFF8CC4BA)
                        )
                        val count = 10
                        val fade = (1f - sp).coerceIn(0f, 1f)
                        for (i in 0 until count) {
                            val angle = (-PI + (i.toDouble() / (count - 1)) * PI).toFloat()
                            val radius = (42f + (i % 3) * 18f) * sp * 2.1f
                            val px = cx + cos(angle) * radius
                            val py = cy + sin(angle) * radius - 14f * sp
                            drawCircle(
                                color = colors[i % colors.size].copy(alpha = fade * 0.85f),
                                radius = (4.5f - (i % 2) * 1.2f) * (1f - sp * 0.4f),
                                center = Offset(px, py)
                            )
                        }
                    }
                }

                // Back Layer of Matcha Pocket + Peeking Peach Card
                Box(
                    modifier = Modifier
                        .size(width = 166.dp, height = 122.dp)
                        .offset(y = 24.dp)
                        .alpha(pocketAlpha.value)
                        .graphicsLayer {
                            scaleX = pocketScaleX.value
                            scaleY = pocketScaleY.value
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        // Pocket inner shadow back wall
                        drawRoundRect(
                            color = Color(0xFF8AA87C),
                            topLeft = Offset(0f, 8f),
                            size = Size(w, h - 8f),
                            cornerRadius = CornerRadius(24.dp.toPx())
                        )
                        // Peeking warm peach card behind the ticket
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                listOf(Color(0xFFFCD9B8), Color(0xFFF5B789))
                            ),
                            topLeft = Offset(w * 0.14f, -12.dp.toPx()),
                            size = Size(w * 0.72f, h * 0.65f),
                            cornerRadius = CornerRadius(14.dp.toPx())
                        )
                    }
                }

                // Fluttering Sky-Blue Notched Ticket with Folded-Ribbon 'F'
                Box(
                    modifier = Modifier
                        .size(width = 136.dp, height = 86.dp)
                        .graphicsLayer {
                            translationX = ticketOffsetX.value
                            translationY = ticketOffsetY.value
                            rotationZ = ticketRotationZ.value
                            rotationX = ticketTiltX.value
                            scaleX = ticketScale.value
                            scaleY = ticketScale.value
                            alpha = ticketAlpha.value
                            cameraDistance = 12f * density
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val cr = 13.dp.toPx()
                        val notchR = 7.dp.toPx()
                        val ticketPath = Path().apply {
                            moveTo(cr, 0f)
                            lineTo(w - cr, 0f)
                            arcTo(Rect(w - cr * 2, 0f, w, cr * 2), -90f, 90f, false)
                            lineTo(w, h / 2f - notchR)
                            arcTo(Rect(w - notchR, h / 2f - notchR, w + notchR, h / 2f + notchR), -90f, -180f, false)
                            lineTo(w, h - cr)
                            arcTo(Rect(w - cr * 2, h - cr * 2, w, h), 0f, 90f, false)
                            lineTo(cr, h)
                            arcTo(Rect(0f, h - cr * 2, cr * 2, h), 90f, 90f, false)
                            lineTo(0f, h / 2f + notchR)
                            arcTo(Rect(-notchR, h / 2f - notchR, notchR, h / 2f + notchR), 90f, -180f, false)
                            lineTo(0f, cr)
                            arcTo(Rect(0f, 0f, cr * 2, cr * 2), 180f, 90f, false)
                            close()
                        }
                        drawPath(
                            path = ticketPath,
                            brush = Brush.linearGradient(
                                listOf(Color(0xFF9ED0F5), Color(0xFF6DAEE4))
                            )
                        )
                        // Subtle sun & cloud motif
                        drawCircle(
                            color = Color(0xFFFFE599).copy(alpha = 0.85f),
                            radius = 9.dp.toPx(),
                            center = Offset(w * 0.78f, h * 0.28f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.55f),
                            radius = 7.dp.toPx(),
                            center = Offset(w * 0.72f, h * 0.36f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.65f),
                            radius = 8.dp.toPx(),
                            center = Offset(w * 0.80f, h * 0.38f)
                        )
                        // Folded-ribbon 'F' vector mark
                        val fPath = Path().apply {
                            moveTo(w * 0.22f, h * 0.72f)
                            lineTo(w * 0.22f, h * 0.24f)
                            lineTo(w * 0.46f, h * 0.24f)
                            moveTo(w * 0.22f, h * 0.48f)
                            lineTo(w * 0.40f, h * 0.48f)
                        }
                        drawPath(
                            path = fPath,
                            color = Color.White,
                            style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        // Dotted perforation
                        drawLine(
                            color = Color.White.copy(alpha = 0.45f),
                            start = Offset(w * 0.58f, 8.dp.toPx()),
                            end = Offset(w * 0.58f, h - 8.dp.toPx()),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
                        )
                    }
                }

                // Front Matcha Pocket Lip with curved thumb-notch, stitch & sunlit sheen
                Box(
                    modifier = Modifier
                        .size(width = 166.dp, height = 96.dp)
                        .offset(y = 38.dp)
                        .alpha(pocketAlpha.value)
                        .graphicsLayer {
                            scaleX = pocketScaleX.value
                            scaleY = pocketScaleY.value
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val cr = 22.dp.toPx()
                        val notchW = 46.dp.toPx()
                        val notchDepth = 14.dp.toPx()

                        val pocketPath = Path().apply {
                            moveTo(0f, 12.dp.toPx())
                            quadraticTo(0f, 0f, 12.dp.toPx(), 0f)
                            lineTo(w / 2f - notchW / 2f, 0f)
                            cubicTo(
                                w / 2f - notchW * 0.24f, 0f,
                                w / 2f - notchW * 0.24f, notchDepth,
                                w / 2f, notchDepth
                            )
                            cubicTo(
                                w / 2f + notchW * 0.24f, notchDepth,
                                w / 2f + notchW * 0.24f, 0f,
                                w / 2f + notchW / 2f, 0f
                            )
                            lineTo(w - 12.dp.toPx(), 0f)
                            quadraticTo(w, 0f, w, 12.dp.toPx())
                            lineTo(w, h - cr)
                            arcTo(Rect(w - cr * 2, h - cr * 2, w, h), 0f, 90f, false)
                            lineTo(cr, h)
                            arcTo(Rect(0f, h - cr * 2, cr * 2, h), 90f, 90f, false)
                            close()
                        }

                        drawPath(
                            path = pocketPath,
                            brush = Brush.verticalGradient(
                                listOf(Color(0xFFB5D2A7), Color(0xFF93B884))
                            )
                        )

                        // Inner dashed craftsmanship stitch
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.45f),
                            topLeft = Offset(7.dp.toPx(), 18.dp.toPx()),
                            size = Size(w - 14.dp.toPx(), h - 25.dp.toPx()),
                            cornerRadius = CornerRadius(16.dp.toPx()),
                            style = Stroke(
                                width = 1.2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 6f), 0f)
                            )
                        )

                        // Sunlit sheen sweep
                        val sx = sheenProgress.value * w
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.34f), Color.Transparent),
                                start = Offset(sx - 40f, 0f),
                                end = Offset(sx + 40f, h)
                            ),
                            size = size
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Brand Wordmark
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .alpha(titleAlpha.value)
                    .offset(y = titleOffsetY.value.dp)
            ) {
                Text(
                    text = "Foliot",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp,
                    color = inkColor
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = L10n.tr("收藏每一程温柔记忆"),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = inkColor.copy(alpha = 0.62f),
                    letterSpacing = 1.sp
                )
            }
        }
    }
}
