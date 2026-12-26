package com.daymark.app.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Global reduced-motion flag so accessibility preferences smoothly disable bouncy/stagger effects. */
val LocalReducedMotion = staticCompositionLocalOf { false }

/**
 * DayMark MotionCraft v2 — Studio tactile UX engine:
 * 1) Pulse to confirm (spring pop)
 * 2) Expand the same element (in-place spring morph)
 * 3) Crossfade icons with blur
 * 4) Rubber-band spring press physics
 * 5) Reveal with masks
 * 6) Choreographed stagger reveal
 * 7) Rolling odometer tabular numbers
 * 8) Material 3 Expressive scalloped/star polygon badges
 * 9) Elastic Swipe-to-Complete / Swipe-to-MicroWin container
 */

/** 1) Pulse to confirm: crisp tactile spring pop whenever [triggerKey] changes to a confirmed state. */
fun Modifier.pulseOnConfirm(triggerKey: Any?): Modifier = composed {
    val reduced = LocalReducedMotion.current
    val scale = remember { Animatable(1f) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(triggerKey, reduced) {
        if (!initialized) {
            initialized = true
            return@LaunchedEffect
        }
        if (reduced) return@LaunchedEffect
        scale.snapTo(0.86f)
        scale.animateTo(
            targetValue = 1.15f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessHigh
            )
        )
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** 2) Expand the same element: bouncy spring in-place container morphing. */
fun Modifier.expandSameElement(): Modifier = this.animateContentSize(
    animationSpec = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
)

/** 4) Rubber band past the edge: tactile spring press-and-rebound physics. */
fun Modifier.bouncyClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.955f,
    onClick: () -> Unit
): Modifier = composed {
    val reduced = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reduced) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "rubber_band_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

/** 6) Stage the focus: choreographed staggered entrance for cards & list items. */
fun Modifier.stagedReveal(index: Int, maxDelayMs: Int = 240): Modifier = composed {
    val reduced = LocalReducedMotion.current
    if (reduced) return@composed this
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((index * 36L).coerceAtMost(maxDelayMs.toLong()))
        shown = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "stage_alpha"
    )
    val offsetY by animateFloatAsState(
        targetValue = if (shown) 0f else 18f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "stage_y"
    )
    this.graphicsLayer {
        this.alpha = alpha
        this.translationY = offsetY
    }
}

/** 3) Crossfade icons with blur: smooth blur + scale + fade icon swap (API 31+ blur, graceful fallback below). */
@Composable
fun CrossfadeBlurIcon(
    icon: ImageVector,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    if (reduced) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = iconModifier
            )
        }
        return
    }
    AnimatedContent(
        targetState = icon,
        transitionSpec = {
            (fadeIn(tween(180)) + scaleIn(initialScale = 0.75f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)))
                .togetherWith(fadeOut(tween(130)) + scaleOut(targetScale = 0.75f))
        },
        modifier = modifier,
        label = "crossfade_blur_icon"
    ) { targetIcon ->
        val animatedBlur = remember { Animatable(5f) }
        LaunchedEffect(targetIcon) {
            animatedBlur.snapTo(4.5f)
            animatedBlur.animateTo(0f, animationSpec = tween(190))
        }
        val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && animatedBlur.value > 0.2f) {
            iconModifier.blur(animatedBlur.value.dp)
        } else {
            iconModifier
        }
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = targetIcon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = blurMod
            )
        }
    }
}

/** 5) Reveal with masks: clipped vertical mask unveil for progressive content, guides, and wrapped stats. */
@Composable
fun MaskedReveal(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            clip = true
        ) + fadeIn(tween(220)),
        exit = shrinkVertically(tween(180), clip = true) + fadeOut(tween(140)),
        modifier = modifier.clipToBounds()
    ) {
        content()
    }
}

/**
 * 7) Rolling odometer tabular text — digits roll vertically without horizontal jitter (`tnum`).
 */
@Composable
fun RollingNumberText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    fontWeight: FontWeight = FontWeight.Bold,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val style = TextStyle(
        fontSize = fontSize,
        fontWeight = fontWeight,
        color = color,
        fontFeatureSettings = "tnum"
    )
    if (reduced) {
        Text(text = text, style = style, maxLines = 1, softWrap = false, modifier = modifier)
        return
    }
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(180)))
                .togetherWith(slideOutVertically(animationSpec = tween(160)) { -it / 2 } + fadeOut(tween(140)))
        },
        label = "rolling_number",
        modifier = modifier
    ) { value ->
        Text(
            text = value,
            style = style,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * 8) Material 3 Expressive organic scalloped/cookie polygon seal for mastery badges & hero icons.
 */
@Composable
fun ExpressiveBadgePolygon(
    primaryColor: Color,
    secondaryColor: Color,
    lobes: Int = 10,
    size: Dp = 64.dp,
    unlocked: Boolean = true,
    modifier: Modifier = Modifier,
    centerContent: @Composable () -> Unit = {}
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val baseR = minOf(w, h) * 0.44f
            val waveAmp = baseR * 0.11f
            val safeLobes = lobes.coerceIn(5, 16)
            val samples = safeLobes * 12

            val path = Path()
            for (i in 0..samples) {
                val theta = (i.toDouble() / samples.toDouble()) * 2.0 * PI
                val r = baseR + waveAmp * cos(safeLobes * theta).toFloat()
                val x = cx + (r * cos(theta)).toFloat()
                val y = cy + (r * sin(theta)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()

            if (unlocked) {
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(
                        colors = listOf(primaryColor, secondaryColor),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.28f),
                    style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                )
                drawCircle(
                    color = Color.Black.copy(alpha = 0.16f),
                    radius = baseR * 0.64f,
                    center = Offset(cx, cy)
                )
            } else {
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.06f)
                )
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.14f),
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }
        }
        centerContent()
    }
}

/**
 * 9) Tactile elastic swipe container for Habit Cards:
 * - Swipe Right past threshold -> instant Complete / +1 toggle with haptic confirmation
 * - Swipe Left past threshold -> compassionate Micro-Win (2-min fallback credit)
 */
@Composable
fun SwipeableHabitContainer(
    accentColor: Color,
    microWinColor: Color,
    isCompleted: Boolean,
    isMicroWin: Boolean,
    hapticsEnabled: Boolean,
    cornerRadius: Dp = 20.dp,
    onSwipeComplete: () -> Unit,
    onSwipeMicroWin: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val thresholdPx = with(density) { 82.dp.toPx() }
    val maxDragPx = with(density) { 126.dp.toPx() }

    val offsetX = remember { Animatable(0f) }
    var crossedThreshold by remember { mutableStateOf(false) }

    val dragState = rememberDraggableState { delta ->
        val next = (offsetX.value + delta * 0.72f).coerceIn(-maxDragPx, maxDragPx)
        val nowCrossed = abs(next) >= thresholdPx
        if (nowCrossed && !crossedThreshold && hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        crossedThreshold = nowCrossed
        scope.launch { offsetX.snapTo(next) }
    }

    val currentOffset = offsetX.value
    val progress = (abs(currentOffset) / thresholdPx).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerRadius))
    ) {
        if (abs(currentOffset) > 2f) {
            val isRight = currentOffset > 0f
            val bgColor = if (isRight) {
                accentColor.copy(alpha = 0.14f + 0.24f * progress)
            } else {
                microWinColor.copy(alpha = 0.14f + 0.22f * progress)
            }
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (isRight) Arrangement.Start else Arrangement.End
            ) {
                if (isRight) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                val s = 0.8f + 0.3f * progress
                                scaleX = s
                                scaleY = s
                            }
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isCompleted) "Undo" else "Complete",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor
                    )
                } else {
                    Text(
                        text = if (isMicroWin) "Clear Micro" else "Micro Win",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = microWinColor
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = microWinColor,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer {
                                val s = 0.8f + 0.3f * progress
                                scaleX = s
                                scaleY = s
                            }
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    onDragStopped = {
                        val finalOffset = offsetX.value
                        crossedThreshold = false
                        if (finalOffset >= thresholdPx) {
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSwipeComplete()
                        } else if (finalOffset <= -thresholdPx) {
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSwipeMicroWin()
                        }
                        scope.launch {
                            offsetX.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = 0.68f,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }
                )
        ) {
            content()
        }
    }
}
