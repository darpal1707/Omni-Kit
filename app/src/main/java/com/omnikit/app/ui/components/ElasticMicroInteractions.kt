package com.omnikit.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.omnikit.app.ui.theme.LocalElasticMotion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure physics/math helpers for the 10 elastic micro-interactions (unit-tested).
 */
object ElasticPhysicsMath {
    /** Computes squash & stretch factors for a toggle knob based on slide velocity / travel progress [0..1]. */
    fun toggleSquashFactors(progress: Float): Pair<Float, Float> {
        val midPulse = sin(progress.coerceIn(0f, 1f) * PI).toFloat()
        val widthFactor = 1f + 0.58f * midPulse
        val heightFactor = 1f - 0.18f * midPulse
        return widthFactor to heightFactor
    }

    /** Computes container and inner-label magnetic parallax offsets from a pointer vector relative to center. */
    fun magneticOffsets(dx: Float, dy: Float, maxPullPx: Float): Pair<Offset, Offset> {
        val clampedX = dx.coerceIn(-maxPullPx * 3f, maxPullPx * 3f)
        val clampedY = dy.coerceIn(-maxPullPx * 3f, maxPullPx * 3f)
        val container = Offset(
            (clampedX * 0.22f).coerceIn(-maxPullPx, maxPullPx),
            (clampedY * 0.22f).coerceIn(-maxPullPx, maxPullPx)
        )
        val label = Offset(
            (clampedX * 0.44f).coerceIn(-maxPullPx * 1.8f, maxPullPx * 1.8f),
            (clampedY * 0.44f).coerceIn(-maxPullPx * 1.8f, maxPullPx * 1.8f)
        )
        return container to label
    }

    /** Maps horizontal drag velocity (px/s) into a clamped pendulum tilt angle in degrees. */
    fun velocityToTiltDegrees(velocityPxPerSec: Float, maxAngleDeg: Float = 18f): Float {
        return (velocityPxPerSec / 140f).coerceIn(-maxAngleDeg, maxAngleDeg)
    }
}

// ============================================================================================
// 1. TOGGLE SQUASH — The knob stretches as it slides, then lands round.
// ============================================================================================
@Composable
fun ElasticSquashSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val slide = remember { Animatable(if (checked) 1f else 0f) }
    var isPressed by remember { mutableStateOf(false) }

    LaunchedEffect(checked) {
        slide.animateTo(
            targetValue = if (checked) 1f else 0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = 380f
            )
        )
    }

    val trackColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceContainerHighest,
        animationSpec = tween(220),
        label = "squashTrackColor"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.outline,
        animationSpec = tween(220),
        label = "squashThumbColor"
    )
    val pressStretch by animateFloatAsState(
        targetValue = if (isPressed) 0.28f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 500f),
        label = "squashPress"
    )

    val trackW = 58.dp
    val trackH = 32.dp

    Canvas(
        modifier = modifier
            .size(trackW, trackH)
            .clip(CircleShape)
            .pointerInput(checked) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    val up = waitForUpOrCancellation()
                    isPressed = false
                    if (up != null) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCheckedChange(!checked)
                    }
                }
            }
    ) {
        val h = size.height
        val w = size.width
        drawRoundRect(
            color = trackColor,
            cornerRadius = CornerRadius(h / 2f, h / 2f)
        )

        val progress = slide.value
        val (wf, hf) = ElasticPhysicsMath.toggleSquashFactors(progress)
        val baseDia = h * 0.72f
        val knobW = (baseDia * (wf + pressStretch)).coerceAtMost(w - h * 0.28f)
        val knobH = (baseDia * (hf - pressStretch * 0.25f)).coerceAtLeast(h * 0.52f)
        val pad = (h - baseDia) / 2f
        val maxTravel = (w - knobW - pad * 2f).coerceAtLeast(0f)
        val left = pad + maxTravel * progress.coerceIn(0f, 1f)
        val top = (h - knobH) / 2f

        drawRoundRect(
            color = thumbColor,
            topLeft = Offset(left, top),
            size = Size(knobW, knobH),
            cornerRadius = CornerRadius(knobH / 2f, knobH / 2f)
        )
    }
}

// ============================================================================================
// 2. HOLD TO CONFIRM — If you let go early, it drains back. Safer deletes.
// ============================================================================================
@Composable
fun HoldToConfirmButton(
    text: String,
    holdingText: String = "Keep holding…",
    confirmedText: String = "Done!",
    holdDurationMs: Int = 950,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.errorContainer,
    fillColor: Color = MaterialTheme.colorScheme.error,
    contentColor: Color = MaterialTheme.colorScheme.onErrorContainer,
    filledContentColor: Color = MaterialTheme.colorScheme.onError
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var isHolding by remember { mutableStateOf(false) }
    var justConfirmed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = when {
            justConfirmed -> 1.04f
            isHolding -> 0.96f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 420f),
        label = "holdScale"
    )
    val corner by animateDpAsState(
        targetValue = if (isHolding) 16.dp else 26.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 400f),
        label = "holdCorner"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(50.dp)
            .clip(RoundedCornerShape(corner))
            .background(containerColor)
            .pointerInput(holdDurationMs) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isHolding = true
                    justConfirmed = false
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                    val fillJob = scope.launch {
                        progress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = holdDurationMs, easing = LinearEasing)
                        )
                        if (progress.value >= 0.99f) {
                            justConfirmed = true
                            isHolding = false
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onConfirmed()
                            delay(550)
                            progress.animateTo(0f, spring(stiffness = 300f))
                            justConfirmed = false
                        }
                    }

                    waitForUpOrCancellation()
                    if (isHolding && !justConfirmed) {
                        isHolding = false
                        fillJob.cancel()
                        scope.launch {
                            // Released early -> drain smoothly back to 0!
                            progress.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = 260f
                                )
                            )
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Liquid drainable progress fill
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                .align(Alignment.CenterStart)
                .background(fillColor)
        )

        val labelColor by animateColorAsState(
            targetValue = if (progress.value > 0.45f) filledContentColor else contentColor,
            animationSpec = tween(120),
            label = "holdTextColor"
        )

        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = if (justConfirmed) Icons.Rounded.Check else icon,
                    contentDescription = null,
                    tint = labelColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = when {
                    justConfirmed -> confirmedText
                    isHolding -> "$holdingText ${(progress.value * 100).roundToInt()}%"
                    else -> text
                },
                style = MaterialTheme.typography.labelLarge,
                color = labelColor,
                maxLines = 1
            )
        }
    }
}

// ============================================================================================
// 3. MAGNETIC BUTTON — Leans toward your pointer/finger, and the label leans further.
// ============================================================================================
@Composable
fun MagneticButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    tonal: Boolean = false
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val maxPullPx = with(density) { 10.dp.toPx() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var targetContainer by remember { mutableStateOf(Offset.Zero) }
    var targetLabel by remember { mutableStateOf(Offset.Zero) }
    var pressed by remember { mutableStateOf(false) }

    val animCx by animateFloatAsState(
        targetValue = targetContainer.x,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 340f),
        label = "magCx"
    )
    val animCy by animateFloatAsState(
        targetValue = targetContainer.y,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 340f),
        label = "magCy"
    )
    val animLx by animateFloatAsState(
        targetValue = targetLabel.x,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 280f),
        label = "magLx"
    )
    val animLy by animateFloatAsState(
        targetValue = targetLabel.y,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 280f),
        label = "magLy"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 420f),
        label = "magScale"
    )
    val corner by animateDpAsState(
        targetValue = if (pressed && enabled) 14.dp else 26.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 400f),
        label = "magCorner"
    )

    val bg = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainerHighest
        tonal -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.primary
    }
    val fg = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        tonal -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onPrimary
    }

    Surface(
        modifier = modifier
            .onSizeChanged { size = it }
            .graphicsLayer {
                translationX = animCx
                translationY = animCy
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(corner))
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: continue
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val delta = change.position - center
                        when (event.type) {
                            PointerEventType.Press -> {
                                pressed = true
                                val (cOff, lOff) = ElasticPhysicsMath.magneticOffsets(delta.x, delta.y, maxPullPx)
                                targetContainer = cOff
                                targetLabel = lOff
                            }
                            PointerEventType.Move -> {
                                val (cOff, lOff) = ElasticPhysicsMath.magneticOffsets(delta.x, delta.y, maxPullPx)
                                targetContainer = cOff
                                targetLabel = lOff
                            }
                            PointerEventType.Release -> {
                                val wasPressed = pressed
                                pressed = false
                                targetContainer = Offset.Zero
                                targetLabel = Offset.Zero
                                if (wasPressed && change.position.x in 0f..size.width.toFloat() &&
                                    change.position.y in 0f..size.height.toFloat()
                                ) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onClick()
                                }
                            }
                            PointerEventType.Exit -> {
                                pressed = false
                                targetContainer = Offset.Zero
                                targetLabel = Offset.Zero
                            }
                        }
                    }
                }
            },
        shape = RoundedCornerShape(corner),
        color = bg,
        shadowElevation = if (tonal || !enabled) 0.dp else 3.dp
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 13.dp)
                .graphicsLayer {
                    // Inner label leans further for tactile magnetic parallax!
                    translationX = animLx - animCx
                    translationY = animLy - animCy
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text = text, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1)
        }
    }
}

// ============================================================================================
// 4. TAP PILL GLIDE — Front edge moves first, back edge catches up later (worm-glide pill).
// ============================================================================================
@Composable
fun TapPillGlideSegmentBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    pillColor: Color = MaterialTheme.colorScheme.primary,
    selectedTextColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    if (options.isEmpty()) return
    val haptics = LocalHapticFeedback.current
    val prevIndex = remember { mutableIntStateOf(selectedIndex) }
    val movingRight = selectedIndex >= prevIndex.intValue

    // Front edge leads with fast stiffness; back edge trails with softer spring!
    val startEdge = remember { Animatable(selectedIndex.toFloat()) }
    val endEdge = remember { Animatable((selectedIndex + 1).toFloat()) }

    LaunchedEffect(selectedIndex) {
        val goingRight = selectedIndex >= prevIndex.intValue
        prevIndex.intValue = selectedIndex
        val fastSpec = spring<Float>(dampingRatio = 0.72f, stiffness = 680f)
        val slowSpec = spring<Float>(dampingRatio = 0.65f, stiffness = 210f)
        coroutineScope {
            if (goingRight) {
                launch { endEdge.animateTo((selectedIndex + 1).toFloat(), fastSpec) }
                launch { startEdge.animateTo(selectedIndex.toFloat(), slowSpec) }
            } else {
                launch { startEdge.animateTo(selectedIndex.toFloat(), fastSpec) }
                launch { endEdge.animateTo((selectedIndex + 1).toFloat(), slowSpec) }
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth().height(46.dp),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            // Gliding elastic pill indicator
            Canvas(modifier = Modifier.fillMaxSize()) {
                val count = options.size.coerceAtLeast(1)
                val slotW = size.width / count
                val left = (startEdge.value * slotW).coerceIn(0f, size.width)
                val right = (endEdge.value * slotW).coerceIn(left + slotW * 0.4f, size.width)
                drawRoundRect(
                    color = pillColor,
                    topLeft = Offset(left, 0f),
                    size = Size((right - left).coerceAtLeast(12f), size.height),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
            }

            Row(modifier = Modifier.fillMaxSize()) {
                options.forEachIndexed { idx, label ->
                    val isSel = idx == selectedIndex
                    val txtColor by animateColorAsState(
                        targetValue = if (isSel) selectedTextColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(160),
                        label = "glideTxt_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(idx)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = txtColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Floating bottom dock upgraded with true Tap Pill Glide physics (leading edge shoots ahead, trailing edge catches up!).
 */
@Composable
fun TapPillGlideDock(
    destinations: List<DockDestination>,
    currentRoute: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val selectedIdx = destinations.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val prevIdx = remember { mutableIntStateOf(selectedIdx) }
    val startEdge = remember { Animatable(selectedIdx.toFloat()) }
    val endEdge = remember { Animatable((selectedIdx + 1).toFloat()) }

    LaunchedEffect(selectedIdx) {
        val goingRight = selectedIdx >= prevIdx.intValue
        prevIdx.intValue = selectedIdx
        val leadSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 720f)
        val trailSpring = spring<Float>(dampingRatio = 0.62f, stiffness = 200f)
        coroutineScope {
            if (goingRight) {
                launch { endEdge.animateTo((selectedIdx + 1).toFloat(), leadSpring) }
                launch { startEdge.animateTo(selectedIdx.toFloat(), trailSpring) }
            } else {
                launch { startEdge.animateTo(selectedIdx.toFloat(), leadSpring) }
                launch { endEdge.animateTo((selectedIdx + 1).toFloat(), trailSpring) }
            }
        }
    }

    val pillColor = MaterialTheme.colorScheme.primary
    val activeFg = MaterialTheme.colorScheme.onPrimary
    val inactiveFg = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(64.dp),
            shape = RoundedCornerShape(34.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
            tonalElevation = 8.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val slotW = size.width / destinations.size.coerceAtLeast(1)
                    val left = (startEdge.value * slotW).coerceIn(0f, size.width)
                    val right = (endEdge.value * slotW).coerceIn(left + slotW * 0.45f, size.width)
                    drawRoundRect(
                        color = pillColor,
                        topLeft = Offset(left, 0f),
                        size = Size((right - left).coerceAtLeast(16f), size.height),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                }
                Row(modifier = Modifier.fillMaxSize()) {
                    destinations.forEachIndexed { idx, dest ->
                        val sel = idx == selectedIdx
                        val fg by animateColorAsState(
                            targetValue = if (sel) activeFg else inactiveFg,
                            animationSpec = tween(160),
                            label = "dockFg_$idx"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onNavigate(dest.route)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(dest.icon, contentDescription = dest.label, tint = fg, modifier = Modifier.size(21.dp))
                            Text(dest.label, style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================================
// 5. SKELETON HANDOFF — The shimmer itself sweeps across and reveals the content (no hard swap).
// ============================================================================================
@Composable
fun SkeletonHandoffContainer(
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    skeletonHeight: Dp = 180.dp,
    content: @Composable BoxScope.() -> Unit
) {
    // 0f = full skeleton shimmer, 1f = shimmer wave has swept past and unveiled full content
    val revealProgress = remember { Animatable(if (isLoading) 0f else 1f) }
    LaunchedEffect(isLoading) {
        if (isLoading) {
            revealProgress.snapTo(0f)
        } else {
            revealProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
            )
        }
    }

    val shimmerTransition = rememberInfiniteTransition(label = "skeletonShimmer")
    val shimmerX by shimmerTransition.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmerX"
    )

    val baseSkeleton = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlightSkeleton = MaterialTheme.colorScheme.surfaceContainerLowest
    val sheenColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerRadius))
    ) {
        // Real content progressively revealed behind the sweeping handoff curtain
        val p = revealProgress.value
        if (p > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithContent {
                        val revealW = size.width * (p * 1.15f).coerceIn(0f, 1f)
                        clipPath(Path().apply { addRect(Rect(0f, 0f, revealW, size.height)) }) {
                            this@drawWithContent.drawContent()
                        }
                    }
                    .alpha((p * 1.25f).coerceIn(0f, 1f)),
                content = content
            )
        }

        // Shimmer layer that dissolves as its own bright wave unveils the real content
        if (p < 0.99f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(skeletonHeight)
                    .drawWithContent {
                        val curtainStart = size.width * p
                        // Unrevealed skeleton area to the right of the handoff wave
                        val grad = Brush.linearGradient(
                            colors = listOf(baseSkeleton, highlightSkeleton, baseSkeleton),
                            start = Offset(size.width * (shimmerX - 0.35f), 0f),
                            end = Offset(size.width * (shimmerX + 0.35f), size.height)
                        )
                        drawRect(
                            brush = grad,
                            topLeft = Offset(curtainStart, 0f),
                            size = Size((size.width - curtainStart).coerceAtLeast(0f), size.height)
                        )
                        // Luminous reveal wave riding right on the handoff seam!
                        if (p > 0f) {
                            val waveW = size.width * 0.24f
                            val waveBrush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, sheenColor, highlightSkeleton.copy(alpha = 0.7f), Color.Transparent),
                                startX = (curtainStart - waveW / 2f).coerceAtLeast(0f),
                                endX = curtainStart + waveW / 2f
                            )
                            drawRect(
                                brush = waveBrush,
                                topLeft = Offset((curtainStart - waveW / 2f).coerceAtLeast(0f), 0f),
                                size = Size(waveW, size.height)
                            )
                        }
                    }
            )
        }
    }
}

// ============================================================================================
// 6. BUTTON TO PROGRESS — The button becomes the progress bar, then morphs back.
// ============================================================================================
enum class MorphButtonState { IDLE, RUNNING, DONE }

@Composable
fun MorphingProgressButton(
    text: String,
    state: MorphButtonState,
    progress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val haptics = LocalHapticFeedback.current
    val isBar = state == MorphButtonState.RUNNING

    val targetHeight by animateDpAsState(
        targetValue = if (isBar) 18.dp else 50.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 360f),
        label = "morphBtnH"
    )
    val targetCorner by animateDpAsState(
        targetValue = if (isBar) 9.dp else 26.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 360f),
        label = "morphBtnCorner"
    )
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 220f),
        label = "morphBtnProg"
    )
    val bgColor by animateColorAsState(
        targetValue = when (state) {
            MorphButtonState.RUNNING -> MaterialTheme.colorScheme.surfaceContainerHighest
            MorphButtonState.DONE -> MaterialTheme.colorScheme.tertiary
            MorphButtonState.IDLE -> if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = tween(220),
        label = "morphBtnBg"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(targetHeight)
                .clip(RoundedCornerShape(targetCorner))
                .background(bgColor)
                .clickable(enabled = enabled && state == MorphButtonState.IDLE) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            contentAlignment = Alignment.Center
        ) {
            if (isBar) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animProgress.coerceAtLeast(0.08f))
                        .align(Alignment.CenterStart)
                        .clip(RoundedCornerShape(targetCorner))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        )
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val fg = if (enabled || state == MorphButtonState.DONE) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    if (state == MorphButtonState.DONE) {
                        AnimatedStrokeCheckmark(visible = true, tint = fg, size = 19.dp)
                        Text("Completed!", style = MaterialTheme.typography.labelLarge, color = fg)
                    } else {
                        if (icon != null) Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                        Text(text, style = MaterialTheme.typography.labelLarge, color = fg)
                    }
                }
            }
        }
        ExportSuccessBurst(
            trigger = state == MorphButtonState.DONE,
            modifier = Modifier.matchParentSize()
        )
    }
}

// ============================================================================================
// 7. ORIGIN AWARE MENU — Grows directly from the anchor button you clicked, not from nowhere.
// ============================================================================================
data class OriginMenuItem(
    val label: String,
    val icon: ImageVector,
    val destructive: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun OriginAwareMenuButton(
    icon: ImageVector,
    contentDescription: String,
    items: List<OriginMenuItem>,
    modifier: Modifier = Modifier,
    originPivot: TransformOrigin = TransformOrigin(1f, 0f)
) {
    val haptics = LocalHapticFeedback.current
    var expanded by remember { mutableStateOf(false) }

    val triggerScale by animateFloatAsState(
        targetValue = if (expanded) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 460f),
        label = "originTriggerScale"
    )

    Box(modifier = modifier) {
        IconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                expanded = !expanded
            },
            modifier = Modifier.graphicsLayer {
                scaleX = triggerScale
                scaleY = triggerScale
            }
        ) {
            Icon(icon, contentDescription = contentDescription)
        }

        if (expanded) {
            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(0, 12),
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true)
            ) {
                var visible by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { visible = true }

                AnimatedVisibility(
                    visible = visible,
                    enter = scaleIn(
                        initialScale = 0.14f,
                        transformOrigin = originPivot,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = 440f
                        )
                    ) + fadeIn(tween(130)),
                    exit = scaleOut(
                        targetScale = 0.14f,
                        transformOrigin = originPivot,
                        animationSpec = tween(130)
                    ) + fadeOut(tween(110))
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 10.dp,
                        shadowElevation = 14.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.width(220.dp).padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            expanded = false
                                            item.onClick()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    val tint = if (item.destructive) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.primary
                                    Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (item.destructive) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================================
// 8. SEARCH, EXPAND — The icon unrolls into the full search field and slides aside.
// ============================================================================================
@Composable
fun ExpandableSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    placeholder: String = "Search tools…",
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val expandProgress by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = 340f
        ),
        label = "searchExpandProg"
    )
    val corner by animateDpAsState(
        targetValue = if (expanded) 24.dp else 24.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 360f),
        label = "searchCorner"
    )

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterEnd
    ) {
        val collapsedWidth = 48.dp
        val targetWidth = collapsedWidth + (maxWidth - collapsedWidth).coerceAtLeast(0.dp) * expandProgress.coerceIn(0f, 1f)

        Surface(
            modifier = Modifier
                .width(targetWidth)
                .height(48.dp)
                .clip(RoundedCornerShape(corner))
                .clickable(enabled = !expanded) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onExpandedChange(true)
                },
            shape = RoundedCornerShape(corner),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(
                1.dp,
                if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (expandProgress < 0.1f) 0.dp else 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (expandProgress < 0.1f) Arrangement.Center else Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            rotationZ = (1f - expandProgress) * -14f
                        }
                )
                if (expandProgress > 0.25f) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .alpha(((expandProgress - 0.25f) / 0.75f).coerceIn(0f, 1f)),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    IconButton(
                        onClick = {
                            if (query.isNotEmpty()) onQueryChange("")
                            else onExpandedChange(false)
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================================
// 9. VELOCITY TILT — The bubble swings proportionally to how fast you drag/scrub it.
// ============================================================================================
@Composable
fun VelocityTiltScrubber(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    labelFormatter: (Float) -> String,
    modifier: Modifier = Modifier,
    bubbleColor: Color = MaterialTheme.colorScheme.primary
) {
    val scope = rememberCoroutineScope()
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }
    val tiltDeg = remember { Animatable(0f) }

    val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f))
        .coerceIn(0f, 1f)
    val bubbleScale by animateFloatAsState(
        targetValue = if (isDragging) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 420f),
        label = "velBubbleScale"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        // Swinging Velocity-Tilt Bubble riding directly above the thumb
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
        ) {
            val density = LocalDensity.current
            val bubbleW = with(density) { 64.dp.toPx() }
            val thumbCenterX = (fraction * (trackWidthPx - bubbleW)).coerceIn(0f, (trackWidthPx - bubbleW).coerceAtLeast(0f))

            Surface(
                modifier = Modifier
                    .offset { IntOffset(thumbCenterX.roundToInt(), 0) }
                    .width(64.dp)
                    .height(34.dp)
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 1f) // pivots at bottom stem like a real pendulum bubble!
                        rotationZ = tiltDeg.value
                        scaleX = bubbleScale
                        scaleY = bubbleScale
                    },
                shape = RoundedCornerShape(17.dp),
                color = bubbleColor,
                shadowElevation = if (isDragging) 6.dp else 2.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = labelFormatter(value),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        // Draggable Track with real VelocityTracker feeding tiltDeg
        val primaryColor = MaterialTheme.colorScheme.primary
        val trackBg = MaterialTheme.colorScheme.surfaceContainerHighest
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .pointerInput(valueRange) {
                    val velocityTracker = VelocityTracker()
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            velocityTracker.resetTracking()
                            val f = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                            onValueChange(valueRange.start + f * (valueRange.endInclusive - valueRange.start))
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val vx = velocityTracker.calculateVelocity().x
                            val targetAngle = ElasticPhysicsMath.velocityToTiltDegrees(vx, maxAngleDeg = 22f)
                            scope.launch {
                                tiltDeg.snapTo(tiltDeg.value * 0.65f + targetAngle * 0.35f)
                            }
                            val f = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                            onValueChange(valueRange.start + f * (valueRange.endInclusive - valueRange.start))
                        },
                        onDragEnd = {
                            isDragging = false
                            scope.launch {
                                // Swings back to 0° with pendulum overshoot!
                                tiltDeg.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = 260f
                                    )
                                )
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                            scope.launch {
                                tiltDeg.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 260f))
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                drawRoundRect(
                    color = trackBg,
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
                drawRoundRect(
                    color = primaryColor,
                    size = Size(size.width * fraction, size.height),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
                drawCircle(
                    color = Color.White,
                    radius = 12.dp.toPx(),
                    center = Offset(size.width * fraction, size.height / 2f)
                )
                drawCircle(
                    color = primaryColor,
                    radius = 8.dp.toPx(),
                    center = Offset(size.width * fraction, size.height / 2f)
                )
            }
        }
    }
}

/**
 * Interactive free-draggable Velocity-Tilt Jelly Bubble (used as an expressive floating badge / playground).
 */
@Composable
fun VelocityTiltBadge(
    text: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.tertiaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onTertiaryContainer
) {
    val scope = rememberCoroutineScope()
    val dragX = remember { Animatable(0f) }
    val tilt = remember { Animatable(0f) }

    Surface(
        modifier = modifier
            .graphicsLayer {
                translationX = dragX.value
                rotationZ = tilt.value
                transformOrigin = TransformOrigin(0.5f, 0.2f)
            }
            .pointerInput(Unit) {
                val tracker = VelocityTracker()
                detectHorizontalDragGestures(
                    onDragStart = { tracker.resetTracking() },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        tracker.addPosition(change.uptimeMillis, change.position)
                        val vx = tracker.calculateVelocity().x
                        scope.launch {
                            dragX.snapTo((dragX.value + dragAmount * 0.55f).coerceIn(-68f, 68f))
                            tilt.snapTo(ElasticPhysicsMath.velocityToTiltDegrees(vx, maxAngleDeg = 20f))
                        }
                    },
                    onDragEnd = {
                        scope.launch {
                            launch { dragX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 280f)) }
                            launch { tilt.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 220f)) }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            launch { dragX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 280f)) }
                            launch { tilt.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 220f)) }
                        }
                    }
                )
            },
        shape = CircleShape,
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(15.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, color = contentColor)
        }
    }
}

// ============================================================================================
// 10. LIQUID HEART — Feels like glass, sloshes with sine-wave liquid physics, then settles.
// ============================================================================================
@Composable
fun LiquidHeartButton(
    isFavorite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    liquidColor: Color = Color(0xFFE91E63)
) {
    val haptics = LocalHapticFeedback.current
    val fillLevel = remember { Animatable(if (isFavorite) 1f else 0f) }
    val sloshAmp = remember { Animatable(0f) }
    val sloshPhase = remember { Animatable(0f) }
    val bounceTilt = remember { Animatable(0f) }

    LaunchedEffect(isFavorite) {
        coroutineScope {
            launch {
                fillLevel.animateTo(
                    targetValue = if (isFavorite) 1f else 0f,
                    animationSpec = spring(
                        dampingRatio = 0.56f,
                        stiffness = 72f
                    )
                )
            }
            launch {
                // Inject liquid slosh energy, then damp smoothly over ~2.2s so the waves are clearly visible
                sloshAmp.snapTo(1f)
                sloshAmp.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 2200, easing = FastOutSlowInEasing)
                )
            }
            launch {
                sloshPhase.snapTo(0f)
                sloshPhase.animateTo(
                    targetValue = (3.2 * 2.0 * PI).toFloat(),
                    animationSpec = tween(durationMillis = 2200, easing = LinearEasing)
                )
            }
            launch {
                bounceTilt.snapTo(if (isFavorite) -15f else 11f)
                bounceTilt.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.48f,
                        stiffness = 110f
                    )
                )
            }
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isFavorite) 1.09f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 175f),
        label = "liquidHeartScale"
    )
    val glassOutline = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = bounceTilt.value
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle()
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.72f)) {
            val w = this.size.width
            val h = this.size.height
            val heartPath = Path().apply {
                moveTo(w * 0.5f, h * 0.90f)
                cubicTo(w * 0.10f, h * 0.62f, 0f, h * 0.30f, w * 0.25f, h * 0.14f)
                cubicTo(w * 0.39f, h * 0.05f, w * 0.50f, h * 0.18f, w * 0.50f, h * 0.27f)
                cubicTo(w * 0.50f, h * 0.18f, w * 0.61f, h * 0.05f, w * 0.75f, h * 0.14f)
                cubicTo(w, h * 0.30f, w * 0.90f, h * 0.62f, w * 0.50f, h * 0.90f)
                close()
            }

            // Glass vessel fill (subtle translucent glass interior)
            drawPath(heartPath, color = liquidColor.copy(alpha = 0.08f))

            // Clipped sloshing liquid wave inside the glass heart
            val level = fillLevel.value.coerceIn(0f, 1.08f)
            if (level > 0.01f) {
                clipPath(heartPath) {
                    val baseY = h * (1.02f - level * 0.98f)
                    val amp = h * 0.16f * sloshAmp.value
                    val phase = sloshPhase.value

                    // Back deeper wave for 3D liquid parallax
                    val backWave = Path().apply {
                        moveTo(0f, h)
                        lineTo(0f, baseY)
                        val steps = 20
                        for (i in 0..steps) {
                            val x = w * (i.toFloat() / steps)
                            val y = baseY + sin(i * 0.45f - phase * 0.85f).toFloat() * amp * 0.8f
                            lineTo(x, y)
                        }
                        lineTo(w, h)
                        close()
                    }
                    drawPath(backWave, color = liquidColor.copy(alpha = 0.55f))

                    // Front bright liquid wave
                    val frontWave = Path().apply {
                        moveTo(0f, h)
                        lineTo(0f, baseY)
                        val steps = 20
                        for (i in 0..steps) {
                            val x = w * (i.toFloat() / steps)
                            val y = baseY + sin(i * 0.52f + phase).toFloat() * amp
                            lineTo(x, y)
                        }
                        lineTo(w, h)
                        close()
                    }
                    drawPath(
                        path = frontWave,
                        brush = Brush.verticalGradient(
                            colors = listOf(liquidColor.copy(alpha = 0.88f), liquidColor),
                            startY = baseY,
                            endY = h
                        )
                    )
                }
            }

            // Glass heart outline
            drawPath(
                path = heartPath,
                color = if (level > 0.5f) liquidColor else glassOutline,
                style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
            )

            // Specular glass glint highlight on upper-left lobe
            val glint = Path().apply {
                moveTo(w * 0.21f, h * 0.25f)
                cubicTo(w * 0.16f, h * 0.30f, w * 0.16f, h * 0.38f, w * 0.19f, h * 0.44f)
            }
            drawPath(
                path = glint,
                color = Color.White.copy(alpha = if (level > 0.4f) 0.72f else 0.45f),
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}
