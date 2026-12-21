package com.omnikit.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 60fps.design — Ticker / Odometer Text:
 * Rolls individual digits smoothly vertically whenever numeric characters change,
 * while keeping static text crisp and stationary.
 */
@Composable
fun RollingTickerText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    rollUp: Boolean = true
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        text.forEachIndexed { index, ch ->
            if (ch.isDigit()) {
                AnimatedContent(
                    targetState = ch,
                    transitionSpec = {
                        val dir = if (rollUp) 1 else -1
                        (slideInVertically(
                            animationSpec = spring(
                                dampingRatio = 0.72f,
                                stiffness = 420f
                            ),
                            initialOffsetY = { fullHeight -> (fullHeight * 0.75f * dir).toInt() }
                        ) + fadeIn(tween(140))) togetherWith (slideOutVertically(
                            animationSpec = tween(160, easing = FastOutSlowInEasing),
                            targetOffsetY = { fullHeight -> (-fullHeight * 0.75f * dir).toInt() }
                        ) + fadeOut(tween(110))) using SizeTransform(clip = false)
                    },
                    label = "tickerDigit_$index"
                ) { digit ->
                    Text(
                        text = digit.toString(),
                        style = style,
                        color = color,
                        fontWeight = fontWeight,
                        maxLines = 1
                    )
                }
            } else {
                Text(
                    text = ch.toString(),
                    style = style,
                    color = color,
                    fontWeight = fontWeight,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * 60fps.design — Stroke Draw Checkmark:
 * Progressively draws a crisp vector checkmark along its stroke path with spring pop.
 */
@Composable
fun AnimatedStrokeCheckmark(
    visible: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    strokeWidth: Dp = 2.4.dp
) {
    val progress = remember { Animatable(0f) }
    val popScale = remember { Animatable(0.75f) }

    LaunchedEffect(visible) {
        if (visible) {
            progress.snapTo(0f)
            popScale.snapTo(0.72f)
            launch {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                )
            }
            launch {
                popScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = 420f
                    )
                )
            }
        } else {
            progress.snapTo(0f)
            popScale.snapTo(0.75f)
        }
    }

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
            }
    ) {
        val p = progress.value
        if (p <= 0.01f) return@Canvas
        val w = this.size.width
        val h = this.size.height
        val start = Offset(w * 0.18f, h * 0.53f)
        val mid = Offset(w * 0.42f, h * 0.76f)
        val end = Offset(w * 0.84f, h * 0.26f)

        val leg1 = (p / 0.42f).coerceIn(0f, 1f)
        val leg2 = ((p - 0.42f) / 0.58f).coerceIn(0f, 1f)

        val path = Path().apply {
            moveTo(start.x, start.y)
            lineTo(
                start.x + (mid.x - start.x) * leg1,
                start.y + (mid.y - start.y) * leg1
            )
            if (leg2 > 0f) {
                lineTo(
                    mid.x + (end.x - mid.x) * leg2,
                    mid.y + (end.y - mid.y) * leg2
                )
            }
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(
                width = strokeWidth.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/**
 * 60fps.design — Staggered Spring Reveal:
 * Gently glides content upward into place with spring physics and index-based stagger.
 * Delay is capped so long lists remain immediately responsive.
 */
@Composable
fun StaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    stepDelayMs: Int = 38,
    slideDistancePx: Float = 26f,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        val cappedDelay = (index.coerceAtMost(6) * stepDelayMs).toLong()
        if (cappedDelay > 0L) delay(cappedDelay)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = 340f
            )
        )
    }

    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value
            alpha = p.coerceIn(0f, 1f)
            translationY = (1f - p) * slideDistancePx
            val s = 0.975f + 0.025f * p
            scaleX = s
            scaleY = s
        }
    ) {
        content()
    }
}

/**
 * 60fps.design — Micro-Confetti Particle Burst:
 * Tasteful 14-particle celebration burst triggered when an async export or action completes.
 */
@Composable
fun ExportSuccessBurst(
    trigger: Boolean,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
            )
        }
    }

    val palette = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
        Color(0xFF00C853),
        Color(0xFFFFB300),
        Color(0xFFE91E63)
    )

    val p = progress.value
    if (p < 0.99f) {
        Canvas(modifier = modifier) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val count = 14
            val maxDist = size.minDimension * 0.85f + 56.dp.toPx()
            val alpha = (1f - p * p).coerceIn(0f, 1f)
            for (i in 0 until count) {
                val angle = (i.toDouble() / count) * 2.0 * PI + (if (i % 2 == 0) 0.14 else -0.09)
                val dist = maxDist * (0.55f + (i % 3) * 0.18f) * p
                val gravity = 22.dp.toPx() * p * p
                val x = cx + cos(angle).toFloat() * dist
                val y = cy + sin(angle).toFloat() * dist + gravity
                val radius = (3.6f - (i % 2) * 1.1f).dp.toPx() * (1f - 0.45f * p)
                drawCircle(
                    color = palette[i % palette.size].copy(alpha = alpha),
                    radius = radius.coerceAtLeast(1f),
                    center = Offset(x, y)
                )
            }
        }
    }
}

/**
 * 60fps.design — Concentric Breathing Radar Pulse:
 * Subtle expanding rings behind a drop zone or live detector card.
 */
@Composable
fun RadarPulseBackground(
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "radarPulse")
    val ring1 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarRing1"
    )
    val ring2 = (ring1 + 0.5f) % 1f

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxRadius = size.maxDimension * 0.58f
        listOf(ring1, ring2).forEach { t ->
            val r = maxRadius * (0.22f + 0.78f * t)
            val a = (1f - t) * 0.18f
            drawCircle(
                color = color.copy(alpha = a.coerceIn(0f, 1f)),
                radius = r,
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )
        }
    }
}
