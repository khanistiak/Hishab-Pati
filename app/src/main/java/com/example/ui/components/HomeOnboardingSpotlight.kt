package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeColorOption
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.isRoyalIndigoSignature
import com.example.ui.util.CurrencyFormatter
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

enum class HomeSpotlightTarget {
    TOTAL_BALANCE,
    ACCOUNTS,
    BUDGET,
    UPCOMING_BILLS,
    VOICE_ENTRY,
    SCAN_RECEIPT,
    ACTIVITY_TAB,
    PLAN_TAB,
    INSIGHTS_TAB
}

@Stable
class HomeSpotlightRegistry {
    private val targetBounds: Map<HomeSpotlightTarget, androidx.compose.runtime.MutableState<Rect?>> =
        HomeSpotlightTarget.entries.associateWith { mutableStateOf(null) }

    var activeTarget by mutableStateOf<HomeSpotlightTarget?>(null)
    var isScrollingToTarget by mutableStateOf(false)

    fun updateBounds(target: HomeSpotlightTarget, rect: Rect) {
        if (rect.width <= 1f || rect.height <= 1f) return
        val state = targetBounds[target] ?: return
        val prev = state.value
        if (prev != null &&
            abs(prev.left - rect.left) < 1f &&
            abs(prev.top - rect.top) < 1f &&
            abs(prev.right - rect.right) < 1f &&
            abs(prev.bottom - rect.bottom) < 1f
        ) {
            return
        }
        state.value = rect
    }

    fun removeBounds(target: HomeSpotlightTarget) {
        targetBounds[target]?.value = null
    }

    fun getBounds(target: HomeSpotlightTarget): Rect? = targetBounds[target]?.value

    fun boundsState(target: HomeSpotlightTarget): State<Rect?> = targetBounds.getValue(target)
}

val LocalHomeSpotlightRegistry = compositionLocalOf<HomeSpotlightRegistry?> { null }

@Composable
fun Modifier.homeSpotlightTarget(target: HomeSpotlightTarget): Modifier {
    val registry = LocalHomeSpotlightRegistry.current ?: return this
    DisposableEffect(registry, target) {
        onDispose {
            registry.removeBounds(target)
        }
    }
    return this.onGloballyPositioned { coordinates ->
        if (coordinates.isAttached) {
            val rect = coordinates.boundsInRoot()
            if (rect.width > 1f && rect.height > 1f) {
                registry.updateBounds(target, rect)
            }
        }
    }
}

private data class HomeSpotlightStepSpec(
    val target: HomeSpotlightTarget,
    val icon: ImageVector,
    val titleEn: String,
    val titleBn: String,
    val noteEn: String,
    val noteBn: String,
    val cornerRadiusDp: Float
)

// Ordered strictly top-to-bottom on Home screen, followed by bottom navigation tabs
private val HOME_SPOTLIGHT_STEPS: List<HomeSpotlightStepSpec> = listOf(
    HomeSpotlightStepSpec(
        target = HomeSpotlightTarget.TOTAL_BALANCE,
        icon = Icons.Default.AccountBalanceWallet,
        titleEn = "Total Balance & Spent Today",
        titleBn = "মোট ব্যালেন্স ও আজকের খরচ",
        noteEn = "Track combined balance (with privacy toggle) and today's spending pace.",
        noteBn = "গোপনীয়তা টগলসহ মোট ব্যালেন্স ও আজকের খরচের হিসাব এক নজরে দেখুন।",
        cornerRadiusDp = 20f
    ),
    HomeSpotlightStepSpec(
        target = HomeSpotlightTarget.ACCOUNTS,
        icon = Icons.Default.CreditCard,
        titleEn = "Accounts & Wallets",
        titleBn = "অ্যাকাউন্ট ও ওয়ালেট",
        noteEn = "Add bank, MFS, or cash wallets so balances and debts stay in sync.",
        noteBn = "ব্যাংক, মোবাইল ব্যাংকিং বা ক্যাশ ওয়ালেট যুক্ত করে ব্যালেন্স সিঙ্ক রাখুন।",
        cornerRadiusDp = 24f
    ),
    HomeSpotlightStepSpec(
        target = HomeSpotlightTarget.BUDGET,
        icon = Icons.Default.Savings,
        titleEn = "Budget & Safe Daily Limit",
        titleBn = "মাসিক বাজেট ও দৈনিক সীমা",
        noteEn = "Set monthly spending limits with automatic safe daily allowance.",
        noteBn = "মাসিক খরচের সীমা নির্ধারণ করুন ও প্রতিদিনের নিরাপদ খরচের হিসাব দেখুন।",
        cornerRadiusDp = 22f
    ),
    HomeSpotlightStepSpec(
        target = HomeSpotlightTarget.UPCOMING_BILLS,
        icon = Icons.Default.EventRepeat,
        titleEn = "Upcoming Bills",
        titleBn = "আসন্ন বিলসমূহ",
        noteEn = "Track upcoming card bills and payable due dates so nothing slips.",
        noteBn = "কার্ডের বিল ও পরিশোধযোগ্য ঋণের তারিখ ট্র্যাক করুন যেন কিছু বাদ না পড়ে।",
        cornerRadiusDp = 22f
    ),
    HomeSpotlightStepSpec(
        target = HomeSpotlightTarget.VOICE_ENTRY,
        icon = Icons.Default.Mic,
        titleEn = "Voice Entry",
        titleBn = "ভয়েস এন্ট্রি",
        noteEn = "Speak in Bangla, English, or Banglish to log expenses hands-free.",
        noteBn = "বাংলা, ইংরেজি বা বাংলিশে কথা বলেই দ্রুত খরচ স্বয়ংক্রিয়ভাবে যুক্ত করুন।",
        cornerRadiusDp = 20f
    ),
    HomeSpotlightStepSpec(
        target = HomeSpotlightTarget.SCAN_RECEIPT,
        icon = Icons.Default.CameraAlt,
        titleEn = "Scan Receipt",
        titleBn = "রসিদ স্ক্যান",
        noteEn = "Snap a receipt photo to auto-fill amount, merchant, and category.",
        noteBn = "রসিদের ছবি তুলেই টাকার পরিমাণ ও ক্যাটাগরি স্বয়ংক্রিয়ভাবে বসান।",
        cornerRadiusDp = 20f
    ),
    HomeSpotlightStepSpec(
        target = HomeSpotlightTarget.ACTIVITY_TAB,
        icon = Icons.AutoMirrored.Filled.ReceiptLong,
        titleEn = "Activity Tab",
        titleBn = "অ্যাক্টিভিটি ট্যাব",
        noteEn = "Browse full transaction history with instant search and smart filters.",
        noteBn = "সব লেনদেনের ইতিহাস, তাৎক্ষণিক সার্চ ও স্মার্ট ফিল্টার এখানে পাবেন।",
        cornerRadiusDp = 24f
    ),
    HomeSpotlightStepSpec(
        target = HomeSpotlightTarget.PLAN_TAB,
        icon = Icons.Default.AccountBalanceWallet,
        titleEn = "Plan Tab",
        titleBn = "প্ল্যান ট্যাব",
        noteEn = "Manage category budgets, lent/borrowed debts, and savings goals.",
        noteBn = "মাসিক বাজেট, ধার-দেনা ও সঞ্চয়ের লক্ষ্য এক জায়গায় পরিচালনা করুন।",
        cornerRadiusDp = 24f
    ),
    HomeSpotlightStepSpec(
        target = HomeSpotlightTarget.INSIGHTS_TAB,
        icon = Icons.Default.PieChart,
        titleEn = "Insights Tab",
        titleBn = "ইনসাইটস ট্যাব",
        noteEn = "Explore category breakdowns, cash-flow trends, and financial reports.",
        noteBn = "খরচের চার্ট, ক্যাশ-ফ্লো ট্রেন্ড ও বিস্তারিত আর্থিক রিপোর্ট দেখুন।",
        cornerRadiusDp = 24f
    )
)

@Composable
fun HomeOnboardingSpotlightOverlay(
    registry: HomeSpotlightRegistry,
    language: AppLanguage,
    onDismissOrComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBangla = language == AppLanguage.BANGLA
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val themeColor = LocalThemeColorOption.current
    val isRoyalIndigo = themeColor.isRoyalIndigoSignature()
    val primaryColor = if (isRoyalIndigo) {
        if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5)
    } else {
        MaterialTheme.colorScheme.primary
    }

    var currentStepIndex by rememberSaveable { mutableIntStateOf(0) }
    val safeStepIndex = currentStepIndex.coerceIn(0, HOME_SPOTLIGHT_STEPS.lastIndex)
    val step = HOME_SPOTLIGHT_STEPS[safeStepIndex]
    val isLastStep = safeStepIndex == HOME_SPOTLIGHT_STEPS.lastIndex

    LaunchedEffect(step.target) {
        registry.activeTarget = step.target
    }

    DisposableEffect(Unit) {
        onDispose {
            registry.activeTarget = null
            registry.isScrollingToTarget = false
        }
    }

    BackHandler(enabled = true) {
        onDismissOrComplete()
    }

    val rawTargetRect = registry.getBounds(step.target)

    val density = LocalDensity.current
    val statusBarTopPx = with(density) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx()
    }
    val navBarBottomPx = with(density) {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().toPx()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_onboarding_spotlight_overlay")
    ) {
        val viewportWidthPx = constraints.maxWidth.toFloat()
        val viewportHeightPx = constraints.maxHeight.toFloat()

        // Pre-compute density-based pixel constants outside DrawScope to keep draws allocation-free
        val fullWidthInsetPx = remember(density) { with(density) { 12.dp.toPx() } }
        val cardHorizontalMarginPx = remember(density) { with(density) { 18.dp.toPx() } }
        val gapFromTargetPx = remember(density) { with(density) { 14.dp.toPx() } }
        val cutoutPadPx = remember(density) { with(density) { 4.dp.toPx() } }
        val minTopMarginPx = remember(density) { with(density) { 12.dp.toPx() } }
        val maxBottomMarginPx = remember(density) { with(density) { 16.dp.toPx() } }
        val haloBasePx = remember(density) { with(density) { 2f.dp.toPx() } }
        val haloPulseDeltaPx = remember(density) { with(density) { 2.5f.dp.toPx() } }
        val stroke1DpPx = remember(density) { with(density) { 1.dp.toPx() } }
        val stroke12DpPx = remember(density) { with(density) { 1.2.dp.toPx() } }
        val anchorPadPx = remember(density) { with(density) { 24.dp.toPx() } }
        val anchorDotRadiusPx = remember(density) { with(density) { 2.5.dp.toPx() } }

        // Validate that the target rect is reasonably within the visible screen viewport
        val validTargetRect = remember(rawTargetRect, viewportWidthPx, viewportHeightPx, statusBarTopPx, fullWidthInsetPx) {
            rawTargetRect?.takeIf { rect ->
                rect.width > 8f &&
                    rect.height > 8f &&
                    rect.bottom > statusBarTopPx + 8f &&
                    rect.top < viewportHeightPx - 8f &&
                    rect.right > 0f &&
                    rect.left < viewportWidthPx
            }?.let { rect ->
                // If target spans edge-to-edge, inset slightly so the rounded spotlight ring is crisp
                val clampedLeft = if (rect.left < fullWidthInsetPx && rect.width > viewportWidthPx * 0.88f) {
                    fullWidthInsetPx
                } else {
                    rect.left
                }
                val clampedRight = if (rect.right > viewportWidthPx - fullWidthInsetPx && rect.width > viewportWidthPx * 0.88f) {
                    viewportWidthPx - fullWidthInsetPx
                } else {
                    rect.right
                }
                Rect(
                    left = clampedLeft,
                    top = rect.top,
                    right = clampedRight.coerceAtLeast(clampedLeft + 16f),
                    bottom = rect.bottom
                )
            }
        }

        // Hold the last settled rect while scrolling to an off-screen target so neither the
        // spotlight cutout nor the callout card jumps to the viewport center mid-transition.
        var settledTargetRect by remember { mutableStateOf<Rect?>(null) }
        LaunchedEffect(step.target, validTargetRect) {
            if (validTargetRect != null) {
                settledTargetRect = validTargetRect
            } else {
                delay(480L)
                settledTargetRect = null
            }
        }

        val hasTarget = validTargetRect != null
        val anchorRect = validTargetRect ?: settledTargetRect

        // Critically-damped smooth spring for silky, wobble-free morphs across targets
        val morphSpring = remember {
            spring<Float>(
                dampingRatio = 0.92f,
                stiffness = 340f
            )
        }

        // Keep all animation states as State<Float> so reading .value happens ONLY in draw/placement
        // phases — eliminating 60/120fps recomposition spikes during transitions.
        val targetLeftState = animateFloatAsState(
            targetValue = anchorRect?.left ?: (viewportWidthPx * 0.5f),
            animationSpec = morphSpring,
            label = "spotlight_left"
        )
        val targetTopState = animateFloatAsState(
            targetValue = anchorRect?.top ?: (viewportHeightPx * 0.5f),
            animationSpec = morphSpring,
            label = "spotlight_top"
        )
        val targetRightState = animateFloatAsState(
            targetValue = anchorRect?.right ?: (viewportWidthPx * 0.5f),
            animationSpec = morphSpring,
            label = "spotlight_right"
        )
        val targetBottomState = animateFloatAsState(
            targetValue = anchorRect?.bottom ?: (viewportHeightPx * 0.5f),
            animationSpec = morphSpring,
            label = "spotlight_bottom"
        )
        val cutoutCornerPxState = animateFloatAsState(
            targetValue = with(density) { step.cornerRadiusDp.dp.toPx() },
            animationSpec = morphSpring,
            label = "spotlight_corner_radius"
        )
        val cutoutAlphaState = animateFloatAsState(
            targetValue = if (hasTarget) 1f else 0f,
            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
            label = "spotlight_cutout_alpha"
        )

        val infiniteTransition = rememberInfiniteTransition(label = "spotlight_pulse")
        val pulseProgressState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "spotlight_ring_pulse"
        )

        var cardHeightPx by remember { mutableIntStateOf(with(density) { 112.dp.roundToPx() }) }

        val placeCardAboveTarget = remember(anchorRect, viewportHeightPx) {
            if (anchorRect == null) {
                false
            } else {
                val targetCenterY = (anchorRect.top + anchorRect.bottom) * 0.5f
                targetCenterY > viewportHeightPx * 0.50f
            }
        }

        val targetCardTopPx = remember(
            anchorRect,
            placeCardAboveTarget,
            cardHeightPx,
            viewportHeightPx,
            statusBarTopPx,
            navBarBottomPx,
            minTopMarginPx,
            maxBottomMarginPx,
            cutoutPadPx,
            gapFromTargetPx
        ) {
            val minTop = statusBarTopPx + minTopMarginPx
            val maxTop = (viewportHeightPx - navBarBottomPx - cardHeightPx - maxBottomMarginPx)
                .coerceAtLeast(minTop)
            if (anchorRect == null) {
                ((viewportHeightPx - cardHeightPx) * 0.5f).coerceIn(minTop, maxTop)
            } else if (placeCardAboveTarget) {
                (anchorRect.top - cutoutPadPx - gapFromTargetPx - cardHeightPx)
                    .coerceIn(minTop, maxTop)
            } else {
                (anchorRect.bottom + cutoutPadPx + gapFromTargetPx)
                    .coerceIn(minTop, maxTop)
            }
        }

        val animatedCardTopPxState = animateFloatAsState(
            targetValue = targetCardTopPx,
            animationSpec = morphSpring,
            label = "spotlight_card_top_y"
        )

        val scrimColor = remember(isDark) {
            Color.Black.copy(alpha = if (isDark) 0.44f else 0.26f)
        }
        val scrimInteractionSource = remember { MutableInteractionSource() }

        // Lightweight airy scrim + spotlight cutout + delicate hairline ring (Draw-phase only!)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .clickable(
                    interactionSource = scrimInteractionSource,
                    indication = null,
                    onClick = {
                        // Consume background taps so underlying widgets aren't triggered accidentally
                    }
                )
        ) {
            drawRect(color = scrimColor)

            val cutoutAlpha = cutoutAlphaState.value
            val left = (targetLeftState.value - cutoutPadPx).coerceAtLeast(6f)
            val top = (targetTopState.value - cutoutPadPx).coerceAtLeast(6f)
            val right = (targetRightState.value + cutoutPadPx).coerceAtMost(viewportWidthPx - 6f)
            val bottom = (targetBottomState.value + cutoutPadPx).coerceAtMost(viewportHeightPx - 6f)
            val rectWidth = right - left
            val rectHeight = bottom - top

            if (cutoutAlpha > 0.01f && rectWidth > 4f && rectHeight > 4f) {
                val cutoutCornerPx = cutoutCornerPxState.value
                val pulseProgress = pulseProgressState.value

                // Clear spotlight window
                drawRoundRect(
                    color = Color.Black.copy(alpha = cutoutAlpha),
                    topLeft = Offset(left, top),
                    size = Size(rectWidth, rectHeight),
                    cornerRadius = CornerRadius(cutoutCornerPx, cutoutCornerPx),
                    blendMode = BlendMode.Clear
                )

                // Subtle breathing outer halo
                val expandPx = haloBasePx + haloPulseDeltaPx * pulseProgress
                drawRoundRect(
                    color = primaryColor.copy(alpha = (0.26f - 0.12f * pulseProgress) * cutoutAlpha),
                    topLeft = Offset(left - expandPx, top - expandPx),
                    size = Size(rectWidth + expandPx * 2f, rectHeight + expandPx * 2f),
                    cornerRadius = CornerRadius(cutoutCornerPx + expandPx, cutoutCornerPx + expandPx),
                    style = Stroke(width = stroke1DpPx)
                )

                // Delicate hairline rim around target
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.82f * cutoutAlpha),
                            primaryColor.copy(alpha = 0.72f * cutoutAlpha)
                        ),
                        start = Offset(left, top),
                        end = Offset(right, bottom)
                    ),
                    topLeft = Offset(left, top),
                    size = Size(rectWidth, rectHeight),
                    cornerRadius = CornerRadius(cutoutCornerPx, cutoutCornerPx),
                    style = Stroke(width = stroke12DpPx)
                )

                // Hairline connector & tiny anchor dot between cutout and callout
                val centerX = (left + right) * 0.5f
                val anchorX = centerX.coerceIn(
                    cardHorizontalMarginPx + anchorPadPx,
                    (viewportWidthPx - cardHorizontalMarginPx - anchorPadPx).coerceAtLeast(cardHorizontalMarginPx + anchorPadPx)
                )
                val cardTopNow = animatedCardTopPxState.value
                val lineStartY = if (placeCardAboveTarget) {
                    top - expandPx
                } else {
                    bottom + expandPx
                }
                val lineEndY = if (placeCardAboveTarget) {
                    cardTopNow + cardHeightPx
                } else {
                    cardTopNow
                }

                if ((placeCardAboveTarget && lineStartY > lineEndY + 3f) ||
                    (!placeCardAboveTarget && lineEndY > lineStartY + 3f)
                ) {
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.55f * cutoutAlpha),
                                Color.White.copy(alpha = 0.35f * cutoutAlpha)
                            )
                        ),
                        start = Offset(anchorX, lineStartY),
                        end = Offset(anchorX, lineEndY),
                        strokeWidth = stroke1DpPx
                    )
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.80f * cutoutAlpha),
                        radius = anchorDotRadiusPx,
                        center = Offset(anchorX, lineStartY)
                    )
                }
            }
        }

        // Solid, high-contrast theme surface callout card (opaque so background text never bleeds through)
        val cardShape = remember { RoundedCornerShape(18.dp) }
        val themeSurfaceColor = MaterialTheme.colorScheme.surface
        val cardBaseColor = remember(isDark, primaryColor, isRoyalIndigo, themeSurfaceColor) {
            if (isDark) {
                if (isRoyalIndigo) {
                    Color(0xFF161C31)
                } else {
                    lerp(themeSurfaceColor, primaryColor, 0.08f).copy(alpha = 1f)
                }
            } else {
                if (isRoyalIndigo) {
                    Color(0xFFFFFFFF)
                } else {
                    lerp(themeSurfaceColor, primaryColor, 0.03f).copy(alpha = 1f)
                }
            }
        }

        val cardOverlayBrush = remember(isDark, primaryColor) {
            if (isDark) {
                Brush.verticalGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.06f),
                        Color.Transparent
                    )
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.03f),
                        Color.Transparent
                    )
                )
            }
        }

        val cardBorder = remember(isDark, primaryColor) {
            BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(
                            primaryColor.copy(alpha = 0.42f),
                            primaryColor.copy(alpha = 0.24f),
                            Color.White.copy(alpha = 0.12f)
                        )
                    } else {
                        listOf(
                            primaryColor.copy(alpha = 0.26f),
                            primaryColor.copy(alpha = 0.16f),
                            primaryColor.copy(alpha = 0.10f)
                        )
                    }
                )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, animatedCardTopPxState.value.roundToInt()) }
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 368.dp)
                    .onSizeChanged { size ->
                        if (size.height > 0 && abs(cardHeightPx - size.height) > 2) {
                            cardHeightPx = size.height
                        }
                    }
                    .testTag("home_onboarding_card"),
                shape = cardShape,
                color = cardBaseColor,
                border = cardBorder,
                shadowElevation = 8.dp,
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(cardOverlayBrush)
                        .padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Compact Top Header: Icon + Title + Step Pill on Left, Instant Skip on Right
                    AnimatedContent(
                        targetState = safeStepIndex,
                        transitionSpec = {
                            fadeIn(tween(140, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(90, easing = FastOutSlowInEasing)) using
                                SizeTransform(clip = false)
                        },
                        label = "spotlight_step_content"
                    ) { activeIdx ->
                        val currentStep = HOME_SPOTLIGHT_STEPS[activeIdx]
                        val titleText = if (isBangla) currentStep.titleBn else currentStep.titleEn
                        val noteText = if (isBangla) currentStep.noteBn else currentStep.noteEn
                        val stepCounterText = remember(activeIdx, isBangla) {
                            val raw = "${activeIdx + 1}/${HOME_SPOTLIGHT_STEPS.size}"
                            if (isBangla) CurrencyFormatter.localizeDigits(raw, AppLanguage.BANGLA) else raw
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(primaryColor.copy(alpha = if (isDark) 0.20f else 0.11f))
                                            .border(
                                                width = 0.7.dp,
                                                color = primaryColor.copy(alpha = if (isDark) 0.32f else 0.20f),
                                                shape = RoundedCornerShape(8.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = currentStep.icon,
                                            contentDescription = titleText,
                                            tint = primaryColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }

                                    Text(
                                        text = titleText,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = bilingualFontFamily(titleText, OutfitFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            lineHeight = if (isBangla) 18.sp else 17.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        maxLines = 2,
                                        softWrap = true,
                                        overflow = TextOverflow.Visible,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )

                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(primaryColor.copy(alpha = if (isDark) 0.16f else 0.09f))
                                            .padding(horizontal = 6.dp, vertical = 1.5.dp)
                                    ) {
                                        Text(
                                            text = stepCounterText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = bilingualFontFamily(stepCounterText, OutfitFontFamily),
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 10.sp,
                                                color = primaryColor
                                            )
                                        )
                                    }
                                }

                                val skipLabel = if (isBangla) "এড়িয়ে যান" else "Skip"
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(onClick = onDismissOrComplete)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                        .testTag("home_onboarding_skip_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = skipLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(skipLabel, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // Full wrapped description text (never truncated with ellipsis)
                            Text(
                                text = noteText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = bilingualFontFamily(noteText, OutfitFontFamily),
                                    fontSize = 12.sp,
                                    lineHeight = if (isBangla) 18.sp else 16.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                softWrap = true,
                                overflow = TextOverflow.Visible,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // Compact Bottom Row: Step dots + Sleek Next / Done Glass Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            HOME_SPOTLIGHT_STEPS.forEachIndexed { idx, _ ->
                                val isSelected = idx == safeStepIndex
                                val dotWidth = if (isSelected) 13.dp else 4.5.dp
                                val dotColor = if (isSelected) {
                                    primaryColor
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                                }
                                Box(
                                    modifier = Modifier
                                        .height(4.5.dp)
                                        .width(dotWidth)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                            }
                        }

                        val ctaText = if (isLastStep) {
                            if (isBangla) "সম্পন্ন" else "Done"
                        } else {
                            if (isBangla) "পরবর্তী" else "Next"
                        }
                        val ctaTextColor = if (primaryColor.luminance() > 0.58f) {
                            Color(0xFF0F172A)
                        } else {
                            Color.White
                        }

                        Surface(
                            shape = CircleShape,
                            color = primaryColor,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 68.dp, minHeight = 28.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (isLastStep) {
                                        onDismissOrComplete()
                                    } else {
                                        currentStepIndex = (safeStepIndex + 1).coerceAtMost(HOME_SPOTLIGHT_STEPS.lastIndex)
                                    }
                                }
                                .testTag("home_onboarding_next_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = ctaText,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = bilingualFontFamily(ctaText, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        color = ctaTextColor
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (isLastStep) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = ctaTextColor,
                                    modifier = Modifier.size(12.5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
