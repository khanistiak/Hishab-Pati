package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.LocalLiquidGlassConfig
import com.example.data.model.ThemeColorOption
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeColorOption
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.util.AppHaptics
import com.example.ui.util.LocalHapticsEnabled

@Immutable
data class LiquidGlassNavItem(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val testTag: String,
    val spotlightTarget: HomeSpotlightTarget? = null
)

/**
 * Synchronized Liquid Glass floating bottom navigation pill (58.dp capsule height)
 * with optional companion quick-add FAB and bottom edge fade scrim.
 * Reads all optical settings live from LocalLiquidGlassConfig in lockstep with LiquidGlassTopHeader.
 */
@Composable
fun LiquidGlassBottomNavPill(
    items: List<LiquidGlassNavItem>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onAddClick: (() -> Unit)? = null,
    addContentDescription: String = "Add Transaction",
    addTestTag: String = "floating_add_transaction_button",
    showBottomEdgeScrim: Boolean = true,
    applySystemInsetsAndPadding: Boolean = true,
    pillHeight: Dp = 58.dp
) {
    val glassConfig = LocalLiquidGlassConfig.current
    val primary = MaterialTheme.colorScheme.primary
    val backgroundColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceContainerHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val isDark = LocalIsDarkTheme.current ?: (surfaceColor.luminance() < 0.5f)
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val reducedMotion = rememberReducedMotionEnabled()
    val supportsRenderEffectBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val isGlassActive = glassConfig.enabled

    val themeColorOption = LocalThemeColorOption.current
    val isRoyalIndigoTheme = themeColorOption == ThemeColorOption.ROYAL_INDIGO ||
        themeColorOption == ThemeColorOption.INDIGO_NIGHT

    val opacityScale = glassConfig.backdropOpacity.coerceIn(0f, 1f)
    val capsuleTintColor = remember(isDark, surfaceContainerHigh, primary, isRoyalIndigoTheme, isGlassActive, opacityScale) {
        if (!isGlassActive) {
            if (isDark) surfaceContainerHigh.copy(alpha = 0.94f) else Color.White.copy(alpha = 0.96f)
        } else if (isDark) {
            val darkBase = if (isRoyalIndigoTheme) surfaceContainerHigh else lerp(surfaceContainerHigh, primary, 0.06f)
            darkBase.copy(alpha = (0.34f * opacityScale).coerceIn(0f, 0.85f))
        } else {
            val lightBase = if (isRoyalIndigoTheme) Color.White else lerp(Color.White, primary, 0.035f)
            lightBase.copy(alpha = (0.38f * opacityScale).coerceIn(0f, 0.85f))
        }
    }

    val capsuleOverlayBrush = remember(
        isDark,
        primary,
        surfaceContainerHigh,
        supportsRenderEffectBlur,
        isRoyalIndigoTheme,
        isGlassActive,
        opacityScale
    ) {
        if (!isGlassActive) {
            val flatBase = if (isDark) {
                if (isRoyalIndigoTheme) Color(0xFF1E293B) else lerp(surfaceContainerHigh, primary, 0.07f)
            } else {
                if (isRoyalIndigoTheme) Color.White else lerp(Color.White, primary, 0.03f)
            }
            Brush.verticalGradient(
                listOf(flatBase.copy(alpha = 0.95f), flatBase.copy(alpha = 0.92f))
            )
        } else if (isDark) {
            val darkTop = if (isRoyalIndigoTheme) Color(0xFF1E293B) else lerp(surfaceContainerHigh, primary, 0.09f)
            val darkMid = if (isRoyalIndigoTheme) Color(0xFF0F172A) else lerp(surfaceContainerHigh, primary, 0.05f)
            if (supportsRenderEffectBlur) {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to lerp(darkTop, Color.White, 0.10f).copy(alpha = (0.22f * opacityScale).coerceIn(0f, 0.48f)),
                        0.38f to darkMid.copy(alpha = (0.12f * opacityScale).coerceIn(0f, 0.36f)),
                        0.82f to darkMid.copy(alpha = (0.15f * opacityScale).coerceIn(0f, 0.40f)),
                        1.0f to darkTop.copy(alpha = (0.24f * opacityScale).coerceIn(0f, 0.50f))
                    )
                )
            } else {
                val aTop = (0.22f + 0.48f * opacityScale).coerceIn(0f, 0.72f)
                val aMid = (0.18f + 0.42f * opacityScale).coerceIn(0f, 0.62f)
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to darkTop.copy(alpha = aTop),
                        0.5f to darkMid.copy(alpha = aMid),
                        1.0f to darkTop.copy(alpha = aTop)
                    )
                )
            }
        } else {
            val lightTop = if (isRoyalIndigoTheme) Color.White else lerp(Color.White, primary, 0.04f)
            val lightMid = if (isRoyalIndigoTheme) Color(0xFFF8FAFC) else lerp(Color(0xFFF8FAFC), primary, 0.05f)
            val lightBottom = if (isRoyalIndigoTheme) Color(0xFFF1F5F9) else lerp(Color(0xFFF1F5F9), primary, 0.06f)
            if (supportsRenderEffectBlur) {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to lightTop.copy(alpha = (0.24f * opacityScale).coerceIn(0f, 0.48f)),
                        0.36f to lightMid.copy(alpha = (0.12f * opacityScale).coerceIn(0f, 0.34f)),
                        0.78f to lightBottom.copy(alpha = (0.16f * opacityScale).coerceIn(0f, 0.38f)),
                        1.0f to lightTop.copy(alpha = (0.24f * opacityScale).coerceIn(0f, 0.48f))
                    )
                )
            } else {
                val aTop = (0.22f + 0.46f * opacityScale).coerceIn(0f, 0.70f)
                val aMid = (0.18f + 0.40f * opacityScale).coerceIn(0f, 0.60f)
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to lightTop.copy(alpha = aTop),
                        0.5f to lightMid.copy(alpha = aMid),
                        1.0f to lightBottom.copy(alpha = aTop)
                    )
                )
            }
        }
    }

    val capsuleBorder = remember(isDark, primary, isGlassActive, glassConfig.highlightStrength, glassConfig.highlightWidth) {
        if (!isGlassActive) {
            BorderStroke(
                width = 0.8.dp,
                color = if (isDark) Color.White.copy(alpha = 0.12f) else Color(0xFF0F172A).copy(alpha = 0.08f)
            )
        } else {
            val hs = glassConfig.highlightStrength.coerceIn(0f, 1.8f)
            val hw = (0.9.dp * glassConfig.highlightWidth.coerceIn(0.4f, 1.8f))
            val midRimColor = if (isDark) {
                lerp(primary, Color.White, 0.25f).copy(alpha = (0.20f * hs).coerceIn(0f, 0.65f))
            } else {
                lerp(primary, Color(0xFF475569), 0.45f).copy(alpha = (0.17f * hs).coerceIn(0f, 0.55f))
            }
            val lowerFlankColor = if (isDark) {
                Color.White.copy(alpha = (0.14f * hs).coerceIn(0f, 0.5f))
            } else {
                lerp(primary, Color(0xFF64748B), 0.35f).copy(alpha = (0.13f * hs).coerceIn(0f, 0.45f))
            }
            BorderStroke(
                width = hw,
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = ((if (isDark) 0.66f else 0.94f) * hs).coerceIn(0f, 1f)),
                        0.22f to Color.White.copy(alpha = ((if (isDark) 0.28f else 0.60f) * hs).coerceIn(0f, 0.9f)),
                        0.52f to midRimColor,
                        0.80f to lowerFlankColor,
                        1.0f to Color.White.copy(alpha = ((if (isDark) 0.36f else 0.72f) * hs).coerceIn(0f, 0.95f))
                    )
                )
            )
        }
    }

    val capsuleOuterShadowColor = remember(isDark, glassConfig.depthEffect) {
        when {
            glassConfig.depthEffect -> Color.Black.copy(alpha = if (isDark) 0.52f else 0.25f)
            else -> Color.Black.copy(alpha = if (isDark) 0.20f else 0.06f)
        }
    }

    val activeTabAccent = remember(isDark, primary) {
        if (isDark) lerp(primary, Color.White, 0.28f) else primary
    }
    val pillFillBrush = remember(isDark, primary) {
        if (isDark) {
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to lerp(primary, Color.White, 0.28f).copy(alpha = 0.28f),
                    0.50f to primary.copy(alpha = 0.16f),
                    1.0f to primary.copy(alpha = 0.24f)
                )
            )
        } else {
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to lerp(Color.White, primary, 0.18f).copy(alpha = 0.54f),
                    0.50f to primary.copy(alpha = 0.11f),
                    1.0f to primary.copy(alpha = 0.18f)
                )
            )
        }
    }
    val pillSheenBrush = remember(isDark) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = if (isDark) 0.20f else 0.50f),
                0.34f to Color.Transparent,
                1.0f to Color.White.copy(alpha = if (isDark) 0.06f else 0.15f)
            )
        )
    }
    val pillBorder = remember(isDark, primary) {
        BorderStroke(
            width = 0.95.dp,
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = if (isDark) 0.46f else 0.92f),
                    0.48f to primary.copy(alpha = if (isDark) 0.30f else 0.20f),
                    1.0f to Color.White.copy(alpha = if (isDark) 0.22f else 0.62f)
                )
            )
        )
    }

    val safeIndex = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val useLiquidMotion = isGlassActive && !reducedMotion

    val targetPillShadowColor = remember(isDark, primary) {
        if (isDark) lerp(primary, Color.White, 0.14f) else primary
    }
    val activePillShadowColor by animateColorAsState(
        targetValue = targetPillShadowColor,
        animationSpec = when {
            reducedMotion -> snap()
            !isGlassActive -> tween(durationMillis = 120, easing = FastOutSlowInEasing)
            else -> spring(dampingRatio = 0.78f, stiffness = 380f)
        },
        label = "bottom_nav_pill_shadow_color"
    )
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    Box(modifier = modifier.fillMaxWidth()) {
        if (showBottomEdgeScrim) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.45f to backgroundColor.copy(alpha = 0.32f),
                                1.0f to backgroundColor.copy(alpha = 0.72f)
                            )
                        )
                    )
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (applySystemInsetsAndPadding) {
                        Modifier
                            .navigationBarsPadding()
                            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 26.dp)
                    } else {
                        Modifier
                    }
                )
                .testTag("bottom_nav_container"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .height(pillHeight)
            ) {
                val trackWidth = (maxWidth - 10.dp).coerceAtLeast(0.dp)
                val slotWidth = if (items.isNotEmpty()) trackWidth / items.size else 0.dp
                val targetIndicatorOffset = if (items.isNotEmpty()) slotWidth * safeIndex else 0.dp
                val indicatorOffset by animateDpAsState(
                    targetValue = targetIndicatorOffset,
                    animationSpec = when {
                        reducedMotion -> snap()
                        !isGlassActive -> tween(durationMillis = 120, easing = FastOutSlowInEasing)
                        else -> spring(
                            dampingRatio = 0.78f,
                            stiffness = 380f
                        )
                    },
                    label = "lg_nav_indicator_offset"
                )

                // Vivid color-matched soft shadow blooming underneath the sliding active pill
                if (items.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .padding(horizontal = 5.dp, vertical = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(slotWidth)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    translationX = (if (isRtl) -1f else 1f) * indicatorOffset.toPx()
                                }
                                .pillColoredSoftShadow(
                                    baseColor = activePillShadowColor,
                                    cornerRadius = 999.dp,
                                    isDark = isDark,
                                    shadowScale = if (glassConfig.depthEffect) 1.32f else 0.90f,
                                    ambientDropDp = if (glassConfig.depthEffect) 14.dp else 8.dp
                                )
                        )
                    }
                }

                FrostedGlassSurface(
                    modifier = Modifier
                        .fillMaxSize()
                        .crystalOuterShadow(
                            shape = CircleShape,
                            color = capsuleOuterShadowColor,
                            blurSpread = if (glassConfig.depthEffect) 24.dp else 8.dp,
                            offsetY = if (glassConfig.depthEffect) 11.dp else 3.dp
                        )
                        .testTag("bottom_nav_capsule"),
                    shape = CircleShape,
                    baseBackgroundColor = capsuleTintColor,
                    overlayBrush = capsuleOverlayBrush,
                    restingTintBrush = capsuleOverlayBrush,
                    blurRadius = 4.5.dp,
                    glassProgressOverride = if (isGlassActive) 1f else 0f,
                    border = capsuleBorder,
                    enableRefraction = true,
                    useConfigFrost = true
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                drawContent()
                                drawLiquidGlassEdgeReflection(
                                    config = glassConfig,
                                    isDark = isDark,
                                    accentColor = primary,
                                    isCapsule = true,
                                    cornerRadiusPx = size.height / 2f
                                )
                            }
                            .padding(horizontal = 5.dp, vertical = 5.dp)
                    ) {
                        if (items.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .width(slotWidth)
                                    .fillMaxHeight()
                                    .graphicsLayer {
                                        translationX = (if (isRtl) -1f else 1f) * indicatorOffset.toPx()
                                    }
                                    .clip(CircleShape)
                                    .background(pillFillBrush)
                                    .background(pillSheenBrush)
                                    .border(pillBorder, CircleShape)
                                    .testTag("bottom_nav_selected_indicator")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items.forEachIndexed { index, item ->
                                val selected = index == safeIndex
                                val targetTint = if (selected) {
                                    activeTabAccent
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.84f else 0.80f)
                                }
                                val contentTint by animateColorAsState(
                                    targetValue = targetTint,
                                    animationSpec = when {
                                        reducedMotion -> snap()
                                        !isGlassActive -> tween(durationMillis = 120, easing = FastOutSlowInEasing)
                                        else -> spring(
                                            dampingRatio = 0.78f,
                                            stiffness = 380f
                                        )
                                    },
                                    label = "lg_tab_tint_${item.id}"
                                )

                                val tabInteractionSource = remember { MutableInteractionSource() }
                                val isTabPressed by tabInteractionSource.collectIsPressedAsState()
                                val pressScale by animateFloatAsState(
                                    targetValue = if (isTabPressed && useLiquidMotion) 0.96f else 1f,
                                    animationSpec = if (useLiquidMotion) {
                                        spring(
                                            dampingRatio = 0.78f,
                                            stiffness = 380f
                                        )
                                    } else {
                                        snap()
                                    },
                                    label = "lg_tab_press_scale_${item.id}"
                                )

                                val spotlightMod = if (item.spotlightTarget != null) {
                                    Modifier.homeSpotlightTarget(item.spotlightTarget)
                                } else {
                                    Modifier
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .then(spotlightMod)
                                        .clip(CircleShape)
                                        .clickable(
                                            interactionSource = tabInteractionSource,
                                            indication = null,
                                            onClick = {
                                                if (index != safeIndex) {
                                                    AppHaptics.performTap(view, hapticsEnabled)
                                                    onItemSelected(index)
                                                }
                                            }
                                        )
                                        .padding(vertical = 2.dp)
                                        .testTag(item.testTag),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.graphicsLayer {
                                            scaleX = pressScale
                                            scaleY = pressScale
                                        }
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.title,
                                            tint = contentTint,
                                            modifier = Modifier.size(21.dp)
                                        )
                                        Spacer(modifier = Modifier.height(1.dp))
                                        Text(
                                            text = item.title,
                                            fontFamily = bilingualFontFamily(item.title, OutfitFontFamily),
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            fontSize = 11.sp,
                                            lineHeight = 13.sp,
                                            color = contentTint,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (onAddClick != null) {
                LiquidGlassAddFab(
                    onClick = onAddClick,
                    contentDescription = addContentDescription,
                    testTag = addTestTag
                )
            }
        }
    }
}

/**
 * Scroll-aware Liquid Glass top header anchored at Alignment.TopCenter.
 * Shares exact live optical parameters with LiquidGlassBottomNavPill via LocalLiquidGlassConfig.
 */
@Composable
fun BoxScope.LiquidGlassTopHeader(
    layoutState: ScrollAwareGlassLayoutState,
    modifier: Modifier = Modifier,
    testTag: String = "liquid_glass_top_header",
    alwaysFrosted: Boolean = false,
    content: @Composable () -> Unit
) {
    ScrollAwareFixedHeader(
        layoutState = layoutState,
        modifier = modifier,
        testTag = testTag,
        alwaysFrosted = alwaysFrosted,
        content = content
    )
}
