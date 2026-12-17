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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * DayMark MotionCraft — implements the 9 core tactile UX principles:
 * 1) Pulse to confirm
 * 2) Expand the same element
 * 3) Crossfade icons with blur
 * 4) Rubber-band spring physics
 * 5) Reveal with masks
 * 6) Stage the focus (choreographed stagger)
 * 7) Fitts's Law (generous thumb-zone touch targets)
 * 8) Hick's Law (clean progressive disclosure)
 * 9) Doherty Threshold (<400ms instant optimistic feedback)
 */

/** 1) Pulse to confirm: crisp tactile spring pop whenever [triggerKey] changes to a confirmed state. */
fun Modifier.pulseOnConfirm(triggerKey: Any?): Modifier = composed {
    val scale = remember { Animatable(1f) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(triggerKey) {
        if (!initialized) {
            initialized = true
            return@LaunchedEffect
        }
        scale.snapTo(0.88f)
        scale.animateTo(
            targetValue = 1.14f,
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
    pressedScale: Float = 0.94f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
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
fun Modifier.stagedReveal(index: Int, maxDelayMs: Int = 260): Modifier = composed {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((index * 45L).coerceAtMost(maxDelayMs.toLong()))
        shown = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "stage_alpha"
    )
    val offsetY by animateFloatAsState(
        targetValue = if (shown) 0f else 22f,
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
    AnimatedContent(
        targetState = icon,
        transitionSpec = {
            (fadeIn(tween(190)) + scaleIn(initialScale = 0.72f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)))
                .togetherWith(fadeOut(tween(140)) + scaleOut(targetScale = 0.72f))
        },
        modifier = modifier,
        label = "crossfade_blur_icon"
    ) { targetIcon ->
        val blurRadius: Dp by remember(targetIcon) { mutableStateOf(0.dp) }
        val animatedBlur = remember { Animatable(6f) }
        LaunchedEffect(targetIcon) {
            animatedBlur.snapTo(5f)
            animatedBlur.animateTo(0f, animationSpec = tween(200))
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
