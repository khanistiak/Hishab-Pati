package com.example.ui.screens.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.LocalLiquidGlassConfig
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.isSpendingEligible
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.ui.HomeCardStyle
import com.example.ui.components.TranslucentCard
import com.example.ui.components.bentoCardDepth
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.navigation.walletCardSharedBounds
import com.example.ui.screens.accounts.HishabPatiAccountCard
import com.example.ui.screens.accounts.cardDesignOverride
import com.example.ui.screens.accounts.resolveLargePaymentCardHeight
import com.example.ui.screens.accounts.toCardVisualModel
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.util.CurrencyFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MAX_VISIBLE_STACK_CARDS = 5
private const val Z_SWAP_PROGRESS = 0.45f

private enum class StackSwipeDirection {
    NONE,
    FORWARD_RIGHT,
    BACKWARD_LEFT
}

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float {
    return start + (stop - start) * fraction.coerceIn(0f, 1f)
}

private fun lerpFloatUnclamped(start: Float, stop: Float, fraction: Float): Float {
    return start + (stop - start) * fraction
}

private fun lerpDpUnclamped(start: Dp, stop: Dp, fraction: Float): Dp {
    return start + (stop - start) * fraction
}

private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Compact vertical peek offsets for the top 3 cards + 2 slim text-free depth strips:
 * - pos 0: 0.dp (full front card)
 * - pos 1: -22.dp (2nd card peeking header)
 * - pos 2: -42.dp (3rd card peeking header)
 * - pos 3: -46.dp (4th slim colored/shadow depth strip)
 * - pos 4: -50.dp (5th slim colored/shadow depth strip)
 */
private fun slotYDp(slot: Int): Dp = when (slot) {
    0 -> 0.dp
    1 -> (-22).dp
    2 -> (-42).dp
    3 -> (-46).dp
    else -> (-50).dp
}

private fun slotScale(slot: Int): Float = when (slot) {
    0 -> 1.00f
    1 -> 0.96f
    2 -> 0.92f
    3 -> 0.885f
    else -> 0.85f
}

private fun slotAlpha(slot: Int): Float = when (slot) {
    0 -> 1.00f
    1 -> 0.92f
    2 -> 0.92f
    3 -> 0.90f
    else -> 0.88f
}

private fun slotShadowElevation(slot: Int): Dp = when (slot) {
    0 -> 12.dp
    1 -> 8.dp
    2 -> 6.dp
    3 -> 4.dp
    else -> 3.dp
}

private fun nextIndexForDirection(currentIndex: Int, dir: StackSwipeDirection, count: Int): Int {
    if (count <= 1) return 0
    return when (dir) {
        StackSwipeDirection.FORWARD_RIGHT -> (currentIndex + 1) % count
        StackSwipeDirection.BACKWARD_LEFT -> (currentIndex - 1 + count) % count
        StackSwipeDirection.NONE -> currentIndex
    }
}

private fun resolveDefaultStackIndex(
    visibleAccounts: List<AccountEntity>,
    defaultWalletId: String
): Int {
    if (visibleAccounts.isEmpty()) return 0
    if (defaultWalletId.isNotBlank()) {
        val matched = visibleAccounts.indexOfFirst { it.id == defaultWalletId }
        if (matched >= 0) return matched
    }
    val firstActiveSpending = visibleAccounts.indexOfFirst { it.isSpendingEligible() }
    return if (firstActiveSpending >= 0) firstActiveSpending else 0
}

private data class RenderedDeckCard(
    val renderKey: Any,
    val account: AccountEntity,
    val testPos: Int,
    val baseSlotYDp: Dp,
    val translationXPx: Float,
    val translationYDp: Dp,
    val scale: Float,
    val alpha: Float,
    val zIndex: Float,
    val shadowElevation: Dp,
    val peekingAmount: Float,
    val contentVisibility: Float,
    val isFrontInteractive: Boolean,
    val tapSlotOffset: Int
)

@Composable
internal fun StackedAccountCards(
    accounts: List<AccountEntity>,
    defaultWalletId: String = "",
    isBalanceVisible: Boolean,
    currencySymbol: String,
    isBangla: Boolean = false,
    isHomeActive: Boolean = true,
    currentCardStyle: HomeCardStyle = HomeCardStyle.STACK,
    showHeader: Boolean = true,
    availableViewportHeight: Dp = Dp.Unspecified,
    creditCardBalances: Map<String, Double> = emptyMap(),
    isDarkTheme: Boolean = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f),
    onSwitchViewMode: (() -> Unit)? = null,
    onAccountClick: (AccountEntity) -> Unit,
    onAllAccountsClick: () -> Unit
) {
    val visibleAccounts = remember(accounts) { accounts.filter { !it.isHidden } }
    if (visibleAccounts.isEmpty()) {
        TranslucentCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("home_wallet_card_stack"),
            cornerRadius = 24.dp,
            isDarkTheme = isDarkTheme
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (showHeader && onSwitchViewMode != null) {
                    HomeCardViewSwitcherButton(
                        currentStyle = currentCardStyle,
                        isBangla = isBangla,
                        onClick = onSwitchViewMode,
                        isDarkTheme = isDarkTheme,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                Icon(
                    imageVector = Icons.Default.AccountBalance,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (isBangla) "কোনো অ্যাকাউন্ট নেই" else "No accounts yet",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isBangla) "লেনদেন শুরু করতে একটি অ্যাকাউন্ট যোগ করুন" else "Add your Bank, MFS, or Cash account to get started",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onAllAccountsClick,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(text = if (isBangla) "অ্যাকাউন্ট যোগ করুন" else "Add Account")
                }
                }
            }
        }
        return
    }

    val n = visibleAccounts.size
    val initialDefaultIndex = remember(visibleAccounts, defaultWalletId) {
        resolveDefaultStackIndex(visibleAccounts, defaultWalletId)
    }
    var rawActiveIndex by rememberSaveable { mutableIntStateOf(initialDefaultIndex) }
    var lastAppliedDefaultWalletId by rememberSaveable { mutableStateOf(defaultWalletId) }
    var hasResolvedDefaultMatch by rememberSaveable {
        mutableStateOf(
            defaultWalletId.isBlank() || visibleAccounts.any { it.id == defaultWalletId }
        )
    }
    var userInteractedWithStack by rememberSaveable { mutableStateOf(false) }
    val activeIndex = ((rawActiveIndex % n) + n) % n

    LaunchedEffect(defaultWalletId, visibleAccounts) {
        val defaultChanged = lastAppliedDefaultWalletId != defaultWalletId
        if (defaultChanged) {
            userInteractedWithStack = false
            lastAppliedDefaultWalletId = defaultWalletId
            rawActiveIndex = resolveDefaultStackIndex(visibleAccounts, defaultWalletId)
            hasResolvedDefaultMatch =
                defaultWalletId.isBlank() || visibleAccounts.any { it.id == defaultWalletId }
        } else if (!hasResolvedDefaultMatch && !userInteractedWithStack) {
            val matchedIdx = visibleAccounts.indexOfFirst { it.id == defaultWalletId }
            if (matchedIdx >= 0) {
                rawActiveIndex = matchedIdx
                hasResolvedDefaultMatch = true
            }
        }
        if (rawActiveIndex >= n || rawActiveIndex < 0) {
            rawActiveIndex = ((rawActiveIndex % n) + n) % n
        }
    }

    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = com.example.ui.util.LocalHapticsEnabled.current
    val density = LocalDensity.current
    val reducedMotion = rememberReducedMotionEnabled()
    val isGlassEnabled = LocalLiquidGlassConfig.current.enabled
    val useSoftSpring = !reducedMotion && isGlassEnabled
    val lifecycleOwner = LocalLifecycleOwner.current

    // Zero-lag 1:1 horizontal finger drag tracking + snap-back job
    var liveDragOffsetX by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    val snapBackAnimatable = remember { Animatable(0f) }
    var snapBackJob by remember { mutableStateOf<Job?>(null) }

    // Single atomic transition Animatable(0f -> 1f) driving all cards in lockstep
    val transitionProgress = remember { Animatable(0f) }
    var activeTransitionDir by remember { mutableStateOf(StackSwipeDirection.NONE) }
    var transitionStartX by remember { mutableFloatStateOf(0f) }
    var transitionStartProgress by remember { mutableFloatStateOf(0f) }
    var transitionJob by remember { mutableStateOf<Job?>(null) }

    // Subtle spring settle pulse when jumping directly to a deeper peeking card (slot 2+)
    val tapSettleAnimatable = remember { Animatable(1f) }
    var tapSettleJob by remember { mutableStateOf<Job?>(null) }

    // Entry & Home-return staggered fan-out unfold animation
    var fanReplayTick by remember { mutableIntStateOf(1) }
    var wasHomeActive by remember { mutableStateOf(isHomeActive) }
    var hasSeenInitialResume by remember { mutableStateOf(false) }

    LaunchedEffect(isHomeActive) {
        if (isHomeActive && !wasHomeActive) {
            fanReplayTick++
        }
        wasHomeActive = isHomeActive
    }

    DisposableEffect(lifecycleOwner, isHomeActive) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (hasSeenInitialResume && isHomeActive) {
                    fanReplayTick++
                }
                hasSeenInitialResume = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val fanAnimatables = remember {
        List(MAX_VISIBLE_STACK_CARDS) { Animatable(if (reducedMotion) 1f else 0f) }
    }

    LaunchedEffect(fanReplayTick, reducedMotion, isGlassEnabled) {
        if (reducedMotion) {
            fanAnimatables.forEach { it.snapTo(1f) }
        } else if (!isGlassEnabled) {
            fanAnimatables.forEach { it.snapTo(0f) }
            fanAnimatables.forEach { anim ->
                launch {
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
                    )
                }
            }
        } else {
            fanAnimatables.forEach { it.snapTo(0f) }
            for (pos in 0 until MAX_VISIBLE_STACK_CARDS) {
                launch {
                    delay(pos * 40L)
                    fanAnimatables[pos].animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.78f,
                            stiffness = Spring.StiffnessLow
                        )
                    )
                }
            }
        }
    }

    val countPillBgColor = remember(isDarkTheme) {
        if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.58f)
        else Color.White.copy(alpha = 0.64f)
    }
    val countPillBorderColor = remember(isDarkTheme) {
        if (isDarkTheme) Color.White.copy(alpha = 0.14f)
        else Color.White.copy(alpha = 0.78f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (showHeader) 6.dp else 0.dp, bottom = if (showHeader) 10.dp else 0.dp)
            .testTag("home_wallet_card_stack")
    ) {
        if (showHeader) {
            // Lightweight floating header row: frosted glass total account count pill on left,
            // "All accounts >" + circular frosted view-switcher button on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val accountCountText = if (isBangla) {
                    "${CurrencyFormatter.convertToBanglaDigits(n.toString())}টি অ্যাকাউন্ট"
                } else {
                    if (n == 1) "1 account" else "$n accounts"
                }

                key(isDarkTheme) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                color = countPillBgColor,
                                shape = CircleShape
                            )
                            .border(
                                width = 1.dp,
                                color = countPillBorderColor,
                                shape = CircleShape
                            )
                            .padding(horizontal = 11.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = accountCountText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.80f),
                                fontSize = 12.sp
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onAllAccountsClick() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("stack_all_accounts_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (isBangla) "সকল অ্যাকাউন্ট" else "All accounts",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp
                            )
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(11.dp)
                        )
                    }

                    if (onSwitchViewMode != null) {
                        HomeCardViewSwitcherButton(
                            currentStyle = currentCardStyle,
                            isBangla = isBangla,
                            onClick = onSwitchViewMode,
                            isDarkTheme = isDarkTheme
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }

        val visibleCount = minOf(n, MAX_VISIBLE_STACK_CARDS)
        val backSlot = (visibleCount - 1).coerceAtLeast(0)
        val maxTopPeekDp = -slotYDp(backSlot)

            val dismissThresholdPx = with(density) { 68.dp.toPx() }
            val currentActiveIndex by rememberUpdatedState(activeIndex)
            val currentTransitionDir by rememberUpdatedState(activeTransitionDir)

            // Synchronously commits any in-flight swipe before starting a new drag/swipe so
            // rapid 4-5+ consecutive swipes NEVER leave cards stuck or the front slot empty.
            fun commitActiveTransitionImmediately(): Int {
                val inFlightDir = currentTransitionDir
                if (inFlightDir != StackSwipeDirection.NONE) {
                    transitionJob?.cancel()
                    transitionJob = null
                    val committedIdx = nextIndexForDirection(currentActiveIndex, inFlightDir, n)
                    rawActiveIndex = committedIdx
                    activeTransitionDir = StackSwipeDirection.NONE
                    transitionStartX = 0f
                    transitionStartProgress = 0f
                    liveDragOffsetX = 0f
                    scope.launch { transitionProgress.snapTo(0f) }
                    return committedIdx
                }
                return currentActiveIndex
            }

            fun startAtomicTransition(
                direction: StackSwipeDirection,
                startX: Float,
                startProgress: Float = 0f,
                initialVelocityProgress: Float = 0f
            ) {
                if (n <= 1 || direction == StackSwipeDirection.NONE) return
                userInteractedWithStack = true
                snapBackJob?.cancel()
                snapBackJob = null
                tapSettleJob?.cancel()
                tapSettleJob = null
                scope.launch { tapSettleAnimatable.snapTo(1f) }

                val baseIdx = commitActiveTransitionImmediately()
                if (hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }

                if (reducedMotion) {
                    rawActiveIndex = nextIndexForDirection(baseIdx, direction, n)
                    liveDragOffsetX = 0f
                    return
                }

                val clampedStartProgress = startProgress.coerceIn(0f, 0.92f)
                transitionStartX = startX
                transitionStartProgress = clampedStartProgress
                liveDragOffsetX = 0f
                activeTransitionDir = direction

                transitionJob = scope.launch {
                    try {
                        val settleSpec = if (useSoftSpring) {
                            spring<Float>(
                                dampingRatio = 0.82f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        } else {
                            tween<Float>(
                                durationMillis = 150,
                                easing = FastOutSlowInEasing
                            )
                        }
                        transitionProgress.snapTo(clampedStartProgress)
                        transitionProgress.animateTo(
                            targetValue = 1f,
                            initialVelocity = if (useSoftSpring) initialVelocityProgress.coerceIn(0f, 8f) else 0f,
                            animationSpec = settleSpec
                        )
                        // Atomic handoff: update index and clear direction together in one frame
                        rawActiveIndex = nextIndexForDirection(baseIdx, direction, n)
                        activeTransitionDir = StackSwipeDirection.NONE
                        transitionStartX = 0f
                        transitionStartProgress = 0f
                        transitionProgress.snapTo(0f)
                    } catch (_: CancellationException) {
                        // Interrupted by a rapid follow-up swipe; already committed cleanly
                    }
                }
            }

            fun startSnapBack(fromX: Float, velocityX: Float) {
                snapBackJob?.cancel()
                snapBackJob = scope.launch {
                    try {
                        if (reducedMotion) {
                            snapBackAnimatable.snapTo(0f)
                            liveDragOffsetX = 0f
                            return@launch
                        }
                        snapBackAnimatable.snapTo(fromX)
                        val snapSpec = if (useSoftSpring) {
                            spring<Float>(
                                dampingRatio = 0.78f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        } else {
                            tween<Float>(
                                durationMillis = 120,
                                easing = FastOutSlowInEasing
                            )
                        }
                        snapBackAnimatable.animateTo(
                            targetValue = 0f,
                            initialVelocity = if (useSoftSpring) velocityX else 0f,
                            animationSpec = snapSpec
                        ) {
                            liveDragOffsetX = value
                        }
                        liveDragOffsetX = 0f
                    } catch (_: CancellationException) {
                        // Interrupted by new drag
                    }
                }
            }

            fun triggerDeepTapSettle() {
                tapSettleJob?.cancel()
                if (reducedMotion) {
                    scope.launch { tapSettleAnimatable.snapTo(1f) }
                    return
                }
                tapSettleJob = scope.launch {
                    try {
                        tapSettleAnimatable.snapTo(0f)
                        val settleSpec = if (useSoftSpring) {
                            spring<Float>(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        } else {
                            tween<Float>(
                                durationMillis = 130,
                                easing = FastOutSlowInEasing
                            )
                        }
                        tapSettleAnimatable.animateTo(
                            targetValue = 1f,
                            animationSpec = settleSpec
                        )
                    } catch (_: CancellationException) {
                        // Interrupted by follow-up tap/drag
                    }
                }
            }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            val baseCardHeight = resolveLargePaymentCardHeight(maxWidth)
            val cardHeight = if (availableViewportHeight != Dp.Unspecified) {
                // Scale front card responsively between compact (156dp) and tall (198dp) screens
                val targetByViewport = (availableViewportHeight * 0.222f).coerceIn(156.dp, 198.dp)
                minOf(baseCardHeight, targetByViewport)
            } else {
                baseCardHeight
            }
            val totalStackHeight = cardHeight + maxTopPeekDp
            val cardWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(300f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalStackHeight)
                    .pointerInput(n, cardWidthPx) {
                            if (n > 1) {
                                val velocityTracker = VelocityTracker()
                                detectHorizontalDragGestures(
                                    onDragStart = {
                                        velocityTracker.resetTracking()
                                        snapBackJob?.cancel()
                                        snapBackJob = null
                                        commitActiveTransitionImmediately()
                                        isDragging = true
                                    },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                        // Zero-lag synchronous 1:1 horizontal tracking
                                        liveDragOffsetX = (liveDragOffsetX + dragAmount)
                                            .coerceIn(-cardWidthPx * 1.05f, cardWidthPx * 1.05f)
                                    },
                                    onDragEnd = {
                                        isDragging = false
                                        val velocityX = velocityTracker.calculateVelocity().x
                                        val currentX = liveDragOffsetX
                                        val rtlProgress = (-currentX / cardWidthPx).coerceIn(0f, 1f)
                                        val shouldCommitRight =
                                            currentX > dismissThresholdPx ||
                                                (velocityX > 450f && currentX >= -24f)
                                        val shouldCommitLeft =
                                            rtlProgress > 0.25f ||
                                                (velocityX < -500f && currentX <= 24f)

                                        when {
                                            shouldCommitRight -> {
                                                val ltrProgress = (currentX / cardWidthPx).coerceIn(0f, 1f)
                                                startAtomicTransition(
                                                    direction = StackSwipeDirection.FORWARD_RIGHT,
                                                    startX = currentX,
                                                    startProgress = ltrProgress,
                                                    initialVelocityProgress = (velocityX / cardWidthPx).coerceAtLeast(0f)
                                                )
                                            }
                                            shouldCommitLeft -> {
                                                startAtomicTransition(
                                                    direction = StackSwipeDirection.BACKWARD_LEFT,
                                                    startX = currentX,
                                                    startProgress = rtlProgress,
                                                    initialVelocityProgress = (-velocityX / cardWidthPx).coerceAtLeast(0f)
                                                )
                                            }
                                            else -> {
                                                startSnapBack(currentX, velocityX)
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        isDragging = false
                                        startSnapBack(liveDragOffsetX, 0f)
                                    }
                                )
                            }
                        }
                ) {
                    val rawP = if (activeTransitionDir == StackSwipeDirection.NONE) {
                        0f
                    } else {
                        transitionProgress.value
                    }
                    val p = rawP.coerceIn(0f, 1f)
                    val settleP = rawP.coerceIn(0f, 1.035f)
                    val rightEdgeMarginPx = with(density) { 24.dp.toPx() }

                    fun MutableList<RenderedDeckCard>.appendBackwardLeftCards(
                        rtlP: Float,
                        rtlSettleP: Float,
                        isSettlingCommit: Boolean
                    ) {
                        val incomingIdx = (activeIndex - 1 + n) % n
                        val incomingAcc = visibleAccounts[incomingIdx]

                        // 1. Existing stack cards keep their stable account.id key and smoothly step backward 1 slot.
                        for (pos in (visibleCount - 1) downTo 0) {
                            val idx = (activeIndex + pos) % n
                            val acc = visibleAccounts[idx]
                            val fan = fanAnimatables[pos.coerceIn(0, MAX_VISIBLE_STACK_CARDS - 1)].value
                            val baseTy = lerpDp(0.dp, slotYDp(pos), fan)
                            val baseScale = lerpFloat(0.94f, slotScale(pos), fan)

                            if (pos == visibleCount - 1 && (n <= MAX_VISIBLE_STACK_CARDS || idx == incomingIdx)) {
                                // Back-most card keeps stable key acc.id and gently fades in place while the
                                // incoming front copy glides onto slot 0 from the right.
                                val backFade = 1f - smoothStep(0.10f, 0.65f, rtlP)
                                add(
                                    RenderedDeckCard(
                                        renderKey = acc.id,
                                        account = acc,
                                        testPos = pos,
                                        baseSlotYDp = slotYDp(pos),
                                        translationXPx = 0f,
                                        translationYDp = baseTy,
                                        scale = baseScale,
                                        alpha = (fan * slotAlpha(pos) * backFade).coerceIn(0f, 1f),
                                        zIndex = (9 - pos).toFloat().coerceAtLeast(1f),
                                        shadowElevation = slotShadowElevation(pos),
                                        peekingAmount = if (pos in 1..2) 1f else 0f,
                                        contentVisibility = if (pos < 3) 1f else 0f,
                                        isFrontInteractive = false,
                                        tapSlotOffset = pos
                                    )
                                )
                            } else {
                                val targetSlot = pos + 1
                                if (targetSlot < MAX_VISIBLE_STACK_CARDS) {
                                    val resolvedPos = if (isSettlingCommit) targetSlot else pos
                                    val cardPeeking = when (pos) {
                                        0 -> smoothStep(0.12f, 0.78f, rtlP)
                                        1, 2 -> 1f
                                        else -> 0f
                                    }
                                    val cardVisibility = when {
                                        pos <= 1 -> 1f
                                        pos == 2 -> 1f - smoothStep(0.12f, 0.72f, rtlP)
                                        else -> 0f
                                    }
                                    add(
                                        RenderedDeckCard(
                                            renderKey = acc.id,
                                            account = acc,
                                            testPos = resolvedPos,
                                            baseSlotYDp = slotYDp(resolvedPos),
                                            translationXPx = 0f,
                                            translationYDp = lerpDpUnclamped(baseTy, slotYDp(targetSlot), rtlSettleP),
                                            scale = lerpFloatUnclamped(baseScale, slotScale(targetSlot), rtlSettleP),
                                            alpha = (fan * lerpFloat(slotAlpha(pos), slotAlpha(targetSlot), rtlP)).coerceIn(0f, 1f),
                                            zIndex = (9 - pos).toFloat().coerceAtLeast(2f),
                                            shadowElevation = lerpDp(
                                                slotShadowElevation(pos),
                                                slotShadowElevation(targetSlot),
                                                rtlP
                                            ),
                                            peekingAmount = cardPeeking,
                                            contentVisibility = cardVisibility,
                                            isFrontInteractive = false,
                                            tapSlotOffset = targetSlot
                                        )
                                    )
                                } else {
                                    val backCapPos = MAX_VISIBLE_STACK_CARDS - 1
                                    add(
                                        RenderedDeckCard(
                                            renderKey = acc.id,
                                            account = acc,
                                            testPos = backCapPos,
                                            baseSlotYDp = slotYDp(backCapPos),
                                            translationXPx = 0f,
                                            translationYDp = slotYDp(backCapPos),
                                            scale = slotScale(backCapPos),
                                            alpha = (fan * slotAlpha(backCapPos) * (1f - smoothStep(0.05f, 0.65f, rtlP))).coerceIn(0f, 1f),
                                            zIndex = 2f,
                                            shadowElevation = slotShadowElevation(backCapPos),
                                            peekingAmount = 0f,
                                            contentVisibility = 0f,
                                            isFrontInteractive = false,
                                            tapSlotOffset = backCapPos
                                        )
                                    )
                                }
                            }
                        }

                        // 2. Incoming card glides smoothly from the right edge at zIndex = 10f onto slot 0.
                        if (rtlP > 0.001f || isSettlingCommit) {
                            val incomingTx = (cardWidthPx + rightEdgeMarginPx) * (1f - rtlSettleP)
                            add(
                                RenderedDeckCard(
                                    renderKey = "rtl_incoming_${incomingAcc.id}",
                                    account = incomingAcc,
                                    testPos = 0,
                                    baseSlotYDp = slotYDp(0),
                                    translationXPx = incomingTx,
                                    translationYDp = lerpDpUnclamped((-4).dp, 0.dp, rtlSettleP),
                                    scale = lerpFloatUnclamped(0.985f, 1.0f, rtlSettleP),
                                    alpha = 1f,
                                    zIndex = 10f,
                                    shadowElevation = lerpDp(16.dp, slotShadowElevation(0), rtlP),
                                    peekingAmount = 0f,
                                    contentVisibility = 1f,
                                    isFrontInteractive = isSettlingCommit && rtlP >= Z_SWAP_PROGRESS,
                                    tapSlotOffset = 0
                                )
                            )
                        }
                    }

                    fun MutableList<RenderedDeckCard>.appendPromotedBackgroundCards(
                        promoteP: Float,
                        promoteSettleP: Float
                    ) {
                        for (pos in (visibleCount - 1) downTo 1) {
                            val idx = (activeIndex + pos) % n
                            val acc = visibleAccounts[idx]
                            val fan = fanAnimatables[pos.coerceIn(0, MAX_VISIBLE_STACK_CARDS - 1)].value
                            val targetSlot = pos - 1
                            val cardPeeking = when (pos) {
                                1 -> 1f - smoothStep(0.08f, 0.72f, promoteP)
                                2, 3 -> 1f
                                else -> 0f
                            }
                            val cardVisibility = when {
                                pos <= 2 -> 1f
                                pos == 3 -> smoothStep(0.06f, 0.68f, promoteP)
                                else -> 0f
                            }
                            val restingY = lerpDpUnclamped(0.dp, slotYDp(pos), fan)
                            val targetY = lerpDpUnclamped(0.dp, slotYDp(targetSlot), fan)
                            val restingScale = lerpFloatUnclamped(0.94f, slotScale(pos), fan)
                            val targetScale = lerpFloatUnclamped(0.94f, slotScale(targetSlot), fan)
                            add(
                                RenderedDeckCard(
                                    renderKey = acc.id,
                                    account = acc,
                                    testPos = if (promoteP > 0.5f) targetSlot else pos,
                                    baseSlotYDp = slotYDp(pos),
                                    translationXPx = 0f,
                                    translationYDp = lerpDpUnclamped(restingY, targetY, promoteSettleP),
                                    scale = lerpFloatUnclamped(restingScale, targetScale, promoteSettleP),
                                    alpha = (fan * lerpFloat(slotAlpha(pos), slotAlpha(targetSlot), promoteP)).coerceIn(0f, 1f),
                                    zIndex = (10 - pos).toFloat(),
                                    shadowElevation = lerpDp(
                                        slotShadowElevation(pos),
                                        slotShadowElevation(targetSlot),
                                        promoteP
                                    ),
                                    peekingAmount = cardPeeking,
                                    contentVisibility = cardVisibility,
                                    isFrontInteractive = false,
                                    tapSlotOffset = targetSlot
                                )
                            )
                        }

                        if (n > MAX_VISIBLE_STACK_CARDS && promoteP > 0.005f) {
                            val incomingRearIdx = (activeIndex + MAX_VISIBLE_STACK_CARDS) % n
                            val backCapPos = MAX_VISIBLE_STACK_CARDS - 1
                            add(
                                RenderedDeckCard(
                                    renderKey = visibleAccounts[incomingRearIdx].id,
                                    account = visibleAccounts[incomingRearIdx],
                                    testPos = backCapPos,
                                    baseSlotYDp = slotYDp(backCapPos),
                                    translationXPx = 0f,
                                    translationYDp = slotYDp(backCapPos),
                                    scale = slotScale(backCapPos),
                                    alpha = (smoothStep(0.15f, 0.90f, promoteP) * slotAlpha(backCapPos)).coerceIn(0f, 1f),
                                    zIndex = 2f,
                                    shadowElevation = slotShadowElevation(backCapPos),
                                    peekingAmount = 0f,
                                    contentVisibility = 0f,
                                    isFrontInteractive = false,
                                    tapSlotOffset = backCapPos
                                )
                            )
                        }
                    }

                    val tapPulse = tapSettleAnimatable.value
                    val renderedCards = buildList {
                        when (activeTransitionDir) {
                            StackSwipeDirection.NONE -> {
                                val isPullingFromRight = liveDragOffsetX < -0.5f && n > 1
                                if (isPullingFromRight) {
                                    val rtlProgress = (-liveDragOffsetX / cardWidthPx).coerceIn(0f, 1f)
                                    appendBackwardLeftCards(
                                        rtlP = rtlProgress,
                                        rtlSettleP = rtlProgress,
                                        isSettlingCommit = false
                                    )
                                } else {
                                    val dragFraction = if (n > 1 && liveDragOffsetX > 0f) {
                                        (liveDragOffsetX / cardWidthPx).coerceIn(0f, 1f)
                                    } else {
                                        0f
                                    }
                                    appendPromotedBackgroundCards(
                                        promoteP = dragFraction,
                                        promoteSettleP = dragFraction
                                    )

                                    val frontAcc = visibleAccounts[activeIndex]
                                    val fan = fanAnimatables[0].value
                                    val liftDp = if (dragFraction > 0f) (-10f * dragFraction).dp else 0.dp
                                    val tapDeltaYDp = if (tapPulse != 1f) {
                                        lerpDpUnclamped((-8).dp, 0.dp, tapPulse)
                                    } else {
                                        0.dp
                                    }
                                    val tapScaleMul = if (tapPulse != 1f) {
                                        lerpFloatUnclamped(0.965f, 1.0f, tapPulse).coerceIn(0.95f, 1.015f)
                                    } else {
                                        1f
                                    }
                                    val dragScale = if (dragFraction > 0f) {
                                        lerpFloat(1.0f, 0.96f, dragFraction)
                                    } else {
                                        1f
                                    }
                                    add(
                                        RenderedDeckCard(
                                            renderKey = frontAcc.id,
                                            account = frontAcc,
                                            testPos = 0,
                                            baseSlotYDp = slotYDp(0),
                                            translationXPx = liveDragOffsetX,
                                            translationYDp = lerpDpUnclamped(0.dp, slotYDp(0), fan) + liftDp + tapDeltaYDp,
                                            scale = lerpFloatUnclamped(0.94f, slotScale(0), fan) * dragScale * tapScaleMul,
                                            alpha = (fan * slotAlpha(0)).coerceIn(0f, 1f),
                                            zIndex = 12f,
                                            shadowElevation = if (dragFraction > 0f || tapPulse < 1f) {
                                                lerpDp(slotShadowElevation(0), 15.dp, maxOf(dragFraction, (1f - tapPulse).coerceIn(0f, 1f)))
                                            } else {
                                                slotShadowElevation(0)
                                            },
                                            peekingAmount = 0f,
                                            contentVisibility = 1f,
                                            isFrontInteractive = true,
                                            tapSlotOffset = 0
                                        )
                                    )
                                }
                            }

                            StackSwipeDirection.FORWARD_RIGHT -> {
                                // Outgoing front card (pos = 0): continues seamlessly from drag startProgress
                                val outgoingAcc = visibleAccounts[activeIndex]
                                val startP = transitionStartProgress
                                val startDragFraction = (abs(transitionStartX) / cardWidthPx).coerceIn(0f, 1f)
                                val startLiftDp = (-10f * startDragFraction).dp
                                val startDragScale = lerpFloat(1.0f, 0.96f, startDragFraction)
                                val peakRightX = maxOf(
                                    transitionStartX + cardWidthPx * 0.10f,
                                    cardWidthPx * 0.94f
                                ).coerceAtMost(cardWidthPx * 1.04f)
                                val zSwapP = if (startP < Z_SWAP_PROGRESS) {
                                    Z_SWAP_PROGRESS
                                } else {
                                    (startP + 0.14f).coerceAtMost(0.72f)
                                }
                                val isBehind = p >= zSwapP
                                val overshootTail = (settleP - 1f).coerceIn(-0.02f, 0.035f)

                                val outTx: Float
                                val outTy: Dp
                                val outScale: Float
                                val outAlpha: Float
                                val outPeeking: Float
                                val outVisibility: Float
                                if (!isBehind) {
                                    val phase1 = FastOutSlowInEasing.transform(
                                        ((p - startP) / (zSwapP - startP).coerceAtLeast(0.05f)).coerceIn(0f, 1f)
                                    )
                                    outTx = lerpFloat(transitionStartX, peakRightX, phase1)
                                    outTy = lerpDp(startLiftDp, (-14).dp, phase1)
                                    outScale = lerpFloat(startDragScale, 0.94f, phase1)
                                    outAlpha = 1f
                                    outPeeking = 0f
                                    outVisibility = 1f
                                } else {
                                    val phase2 = FastOutSlowInEasing.transform(
                                        ((p - zSwapP) / (1f - zSwapP).coerceAtLeast(0.05f)).coerceIn(0f, 1f)
                                    )
                                    val phaseWithSettle = (phase2 + overshootTail).coerceIn(0f, 1.035f)
                                    outTx = lerpFloatUnclamped(peakRightX, 0f, phaseWithSettle)
                                    outTy = lerpDpUnclamped((-14).dp, slotYDp(backSlot), phaseWithSettle)
                                    outScale = lerpFloatUnclamped(0.94f, slotScale(backSlot), phaseWithSettle)
                                    outAlpha = if (n > MAX_VISIBLE_STACK_CARDS) {
                                        lerpFloat(1f, 0f, phase2)
                                    } else {
                                        lerpFloat(1f, slotAlpha(backSlot), phase2)
                                    }
                                    outPeeking = if (backSlot in 1..2) smoothStep(0.05f, 0.65f, phase2) else 0f
                                    outVisibility = if (backSlot >= 3) 1f - smoothStep(0.0f, 0.55f, phase2) else 1f
                                }

                                add(
                                    RenderedDeckCard(
                                        renderKey = outgoingAcc.id,
                                        account = outgoingAcc,
                                        testPos = backSlot,
                                        baseSlotYDp = slotYDp(backSlot),
                                        translationXPx = outTx,
                                        translationYDp = outTy,
                                        scale = outScale,
                                        alpha = outAlpha,
                                        zIndex = if (isBehind) 1f else 12f,
                                        shadowElevation = if (isBehind) slotShadowElevation(backSlot) else 14.dp,
                                        peekingAmount = outPeeking,
                                        contentVisibility = outVisibility,
                                        isFrontInteractive = false,
                                        tapSlotOffset = 0
                                    )
                                )

                                appendPromotedBackgroundCards(
                                    promoteP = p,
                                    promoteSettleP = settleP
                                )
                            }

                            StackSwipeDirection.BACKWARD_LEFT -> {
                                appendBackwardLeftCards(
                                    rtlP = p,
                                    rtlSettleP = settleP,
                                    isSettlingCommit = true
                                )
                            }
                        }
                    }

                    renderedCards.forEach { card ->
                        key(card.renderKey) {
                            val sharedBoundsModifier = if (
                                card.isFrontInteractive &&
                                card.renderKey == card.account.id &&
                                activeTransitionDir == StackSwipeDirection.NONE &&
                                !isDragging
                            ) {
                                Modifier.walletCardSharedBounds(
                                    accountId = card.account.id,
                                    cornerRadius = 22.dp
                                )
                            } else {
                                Modifier
                            }

                            StackedDeckCardSurface(
                                account = card.account,
                                balanceOverride = if (card.account.type == AccountType.CREDIT_CARD) {
                                    creditCardBalances[card.account.id]
                                } else {
                                    null
                                },
                                currencySymbol = currencySymbol,
                                isBalanceVisible = isBalanceVisible,
                                isBangla = isBangla,
                                isDarkTheme = isDarkTheme,
                                shadowElevation = card.shadowElevation,
                                peekingAmount = card.peekingAmount,
                                contentVisibility = card.contentVisibility,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(cardHeight)
                                    .zIndex(card.zIndex)
                                    .offset {
                                        IntOffset(0, card.baseSlotYDp.roundToPx())
                                    }
                                    .graphicsLayer {
                                        translationX = card.translationXPx
                                        translationY = (card.translationYDp - card.baseSlotYDp).toPx()
                                        scaleX = card.scale
                                        scaleY = card.scale
                                        alpha = card.alpha.coerceIn(0f, 1f)
                                        rotationZ = 0f // Strictly horizontal (0° rotation at all times)
                                        transformOrigin = TransformOrigin(0.5f, 0f)
                                    }
                                    .then(sharedBoundsModifier)
                                    .clickable {
                                        if (!isDragging && abs(liveDragOffsetX) < 12f) {
                                            if (card.isFrontInteractive) {
                                                commitActiveTransitionImmediately()
                                                onAccountClick(card.account)
                                            } else if (n > 1 && card.tapSlotOffset > 0) {
                                                if (card.tapSlotOffset == 1) {
                                                    startAtomicTransition(StackSwipeDirection.FORWARD_RIGHT, 0f)
                                                } else if (card.tapSlotOffset == n - 1) {
                                                    startAtomicTransition(StackSwipeDirection.BACKWARD_LEFT, 0f)
                                                } else {
                                                    val base = commitActiveTransitionImmediately()
                                                    if (hapticsEnabled) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    userInteractedWithStack = true
                                                    rawActiveIndex = (base + card.tapSlotOffset) % n
                                                    triggerDeepTapSettle()
                                                }
                                            }
                                        }
                                    }
                                    .testTag("wallet_stack_card_${card.testPos}")
                            )
                        }
                    }
            }
        }
    }
}

private val STACK_CARD_SHAPE = RoundedCornerShape(22.dp)

@Composable
private fun StackedDeckCardSurface(
    account: AccountEntity,
    balanceOverride: Double? = null,
    currencySymbol: String,
    isBalanceVisible: Boolean,
    isBangla: Boolean,
    isDarkTheme: Boolean,
    shadowElevation: Dp,
    peekingAmount: Float,
    contentVisibility: Float,
    modifier: Modifier = Modifier
) {
    val language = if (isBangla) AppLanguage.BANGLA else AppLanguage.ENGLISH
    val cardShape = STACK_CARD_SHAPE
    val cardHue = remember(account) { resolveAccountCardColor(account) }
    val bottomDepthElevation = (shadowElevation * 0.38f).coerceIn(1.5.dp, 4.8.dp)
    val cardModel = remember(account, balanceOverride) {
        val base = account.toCardVisualModel()
        if (balanceOverride != null) base.copy(balance = balanceOverride) else base
    }
    val resolvedDesign = remember(account) { account.cardDesignOverride() }

    Box(
        modifier = modifier
            .bentoCardDepth(
                shape = cardShape,
                isDarkTheme = isDarkTheme,
                elevation = bottomDepthElevation,
                accentColor = cardHue,
                isRoyalIndigo = false
            )
    ) {
        HishabPatiAccountCard(
            model = cardModel,
            currencySymbol = currencySymbol,
            isBalanceVisible = isBalanceVisible,
            language = language,
            cornerRadius = 22.dp,
            shadowElevation = 0.dp,
            peekingAmount = peekingAmount,
            contentVisibility = contentVisibility,
            cardDesignOverride = resolvedDesign,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Resolves account card color matching account creation and detail screens.
 * Uses saved colorHex, or falls back to official brand colors (bKash #E2136E, Nagad #F26522, etc.).
 */
internal fun resolveAccountCardColor(account: AccountEntity): Color {
    val hex = account.colorHex.trim()
    if (hex.isNotBlank() && hex != "#000000" && hex != "0") {
        try {
            return Color(android.graphics.Color.parseColor(hex))
        } catch (_: Exception) {}
    }
    return if (account.type == AccountType.MFS) {
        val prov = (account.institution.ifBlank { account.name }).lowercase()
        when {
            prov.contains("bkash") -> Color(0xFFE2136E)
            prov.contains("nagad") -> Color(0xFFF26522)
            prov.contains("rocket") -> Color(0xFF8C3494)
            prov.contains("upay") -> Color(0xFFF9D800)
            prov.contains("gpay") -> Color(0xFF2E3583)
            prov.contains("ipay") -> Color(0xFF009886)
            prov.contains("d money") || prov.contains("dmoney") -> Color(0xFFF38E1D)
            prov.contains("pathao") -> Color(0xFF3A7FD5)
            prov.contains("tap") -> Color(0xFF0084C7)
            prov.contains("cellfin") -> Color(0xFF008848)
            else -> Color(0xFF00897B)
        }
    } else when (account.type) {
        AccountType.CREDIT_CARD -> Color(0xFF475569)
        AccountType.BANK -> Color(0xFF2E3FA8)
        AccountType.CASH -> Color(0xFF10B981)
        AccountType.MFS -> Color(0xFFDB2777)
        else -> Color(0xFF2E3FA8)
    }
}
