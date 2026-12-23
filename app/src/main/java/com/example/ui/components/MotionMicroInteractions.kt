package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Shared GPU-friendly motion tokens aligned with Hishab Pati's calm, responsive Bento feel.
 */
object AppMotionSpecs {
    const val NAV_FORWARD_MS = 240
    const val NAV_BACK_MS = 230
    const val NAV_EXIT_FADE_MS = 195
    const val HERO_SHARED_MS = 240

    const val DIALOG_ENTER_SCALE = 0.94f
    const val DIALOG_ENTER_MS = 190
    const val DIALOG_EXIT_MS = 130

    const val SHEET_SETTLE_DAMPING = 0.86f
    const val SHEET_SETTLE_STIFFNESS = 380f

    val SheetSettleSpring = spring<Float>(
        dampingRatio = SHEET_SETTLE_DAMPING,
        stiffness = SHEET_SETTLE_STIFFNESS
    )

    val SelectionBounceSpring = spring<Float>(
        dampingRatio = 0.72f,
        stiffness = 460f
    )
}

@Stable
class DialogPopState internal constructor(
    val modifier: Modifier,
    val dismissWithAnimation: () -> Unit
)

/**
 * Crisp `0.94 -> 1.0` scale + fade entrance and quick `1.0 -> 0.94` + fade exit on `graphicsLayer`
 * for modal dialogs and popups. Honors [rememberMotionEnabled].
 */
@Composable
fun rememberDialogPopState(
    onDismiss: () -> Unit
): DialogPopState {
    val motionEnabled = rememberMotionEnabled()
    val latestOnDismiss by rememberUpdatedState(onDismiss)
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(if (motionEnabled) AppMotionSpecs.DIALOG_ENTER_SCALE else 1f) }
    val alpha = remember { Animatable(if (motionEnabled) 0f else 1f) }
    var isExiting by remember { mutableStateOf(false) }

    LaunchedEffect(motionEnabled) {
        if (!motionEnabled) {
            scale.snapTo(1f)
            alpha.snapTo(1f)
            return@LaunchedEffect
        }
        coroutineScope {
            launch {
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)
                )
            }
            launch {
                alpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = AppMotionSpecs.DIALOG_ENTER_MS,
                        easing = FastOutSlowInEasing
                    )
                )
            }
        }
    }

    val dismissWithAnimation = remember(motionEnabled, scope) {
        {
            if (!isExiting) {
                if (!motionEnabled) {
                    isExiting = true
                    latestOnDismiss()
                } else {
                    isExiting = true
                    scope.launch {
                        try {
                            coroutineScope {
                                launch {
                                    scale.animateTo(
                                        targetValue = AppMotionSpecs.DIALOG_ENTER_SCALE,
                                        animationSpec = tween(
                                            durationMillis = AppMotionSpecs.DIALOG_EXIT_MS,
                                            easing = FastOutSlowInEasing
                                        )
                                    )
                                }
                                launch {
                                    alpha.animateTo(
                                        targetValue = 0f,
                                        animationSpec = tween(
                                            durationMillis = AppMotionSpecs.DIALOG_EXIT_MS,
                                            easing = FastOutSlowInEasing
                                        )
                                    )
                                }
                            }
                        } finally {
                            latestOnDismiss()
                        }
                    }
                }
            }
        }
    }

    val animModifier = if (motionEnabled) {
        Modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
            this.alpha = alpha.value
        }
    } else {
        Modifier
    }

    return remember(animModifier, dismissWithAnimation) {
        DialogPopState(
            modifier = animModifier,
            dismissWithAnimation = dismissWithAnimation
        )
    }
}

/**
 * Refined GPU-only spring settle (`dampingRatio ~0.86`, `stiffness ~380`) for bottom sheets.
 * Adds a gentle lift-and-settle feel on entry without interfering with drag gestures.
 */
@Composable
fun Modifier.sheetSpringSettle(
    triggerKey: Any? = Unit,
    initialOffsetDp: Dp = 20.dp
): Modifier {
    val motionEnabled = rememberMotionEnabled()
    val initialPx = with(LocalDensity.current) { initialOffsetDp.toPx() }
    val offsetY = remember(triggerKey) { Animatable(if (motionEnabled) initialPx else 0f) }
    val sheetAlpha = remember(triggerKey) { Animatable(if (motionEnabled) 0.90f else 1f) }

    LaunchedEffect(triggerKey, motionEnabled, initialPx) {
        if (!motionEnabled) {
            offsetY.snapTo(0f)
            sheetAlpha.snapTo(1f)
            return@LaunchedEffect
        }
        coroutineScope {
            launch {
                offsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = AppMotionSpecs.SheetSettleSpring
                )
            }
            launch {
                sheetAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    if (!motionEnabled) return this

    return this.graphicsLayer {
        translationY = offsetY.value
        alpha = sheetAlpha.value
    }
}

/**
 * Crisp spring scale feedback for color swatches, icon tiles, and selectable filter chips.
 * Runs purely on `graphicsLayer` and respects [rememberMotionEnabled].
 */
@Composable
fun Modifier.selectionScaleFeedback(
    isSelected: Boolean,
    selectedScale: Float = 1.07f
): Modifier {
    val motionEnabled = rememberMotionEnabled()
    val scale by animateFloatAsState(
        targetValue = if (isSelected && motionEnabled) selectedScale else 1f,
        animationSpec = if (motionEnabled) AppMotionSpecs.SelectionBounceSpring else snap(),
        label = "selection_scale_feedback"
    )

    if (!motionEnabled) return this

    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Single one-shot gentle breathing highlight (`1.0f -> 1.04f -> 1.0f` over ~780ms)
 * for budget warning badges when entering warning state or when the warning value updates.
 * Strictly avoids infinite/repeating blink or pulse loops, and skips immediately when
 * reduced motion or Liquid Glass motion is disabled.
 */
@Composable
fun Modifier.budgetWarningPulse(
    isWarning: Boolean,
    triggerKey: Any? = isWarning
): Modifier {
    val motionEnabled = rememberMotionEnabled()
    val pulseScale = remember { Animatable(1f) }
    val pulseAlpha = remember { Animatable(1f) }

    LaunchedEffect(isWarning, triggerKey, motionEnabled) {
        if (!isWarning || !motionEnabled) {
            pulseScale.snapTo(1f)
            pulseAlpha.snapTo(1f)
            return@LaunchedEffect
        }
        pulseScale.snapTo(1f)
        pulseAlpha.snapTo(1f)
        coroutineScope {
            launch {
                pulseScale.animateTo(
                    targetValue = 1.04f,
                    animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing)
                )
                pulseScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing)
                )
            }
            launch {
                pulseAlpha.animateTo(
                    targetValue = 0.84f,
                    animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing)
                )
                pulseAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    if (!isWarning || !motionEnabled) return this

    return this.graphicsLayer {
        scaleX = pulseScale.value
        scaleY = pulseScale.value
        alpha = pulseAlpha.value
    }
}

/**
 * Subtle vertical sine float (~4–6dp amplitude) for empty-state illustrations/icons only.
 * Immediately stops/skips when [enabled] is false, reduced-motion is active, or `lg_enabled` is off.
 */
@Composable
fun Modifier.emptyStateIllustrationDrift(
    enabled: Boolean = true,
    amplitudeDp: Dp = 5.dp,
    durationMillis: Int = 2600
): Modifier {
    val motionEnabled = rememberMotionEnabled()
    if (!enabled || !motionEnabled) return this

    val amplitudePx = with(LocalDensity.current) { amplitudeDp.toPx() }
    val infiniteTransition = rememberInfiniteTransition(label = "empty_state_drift")
    val driftFraction by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "empty_state_drift_y"
    )

    return this.graphicsLayer {
        translationY = driftFraction * amplitudePx
    }
}
