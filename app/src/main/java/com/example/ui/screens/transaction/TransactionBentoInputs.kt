package com.example.ui.screens.transaction

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarToday
import com.example.data.model.AppLanguage
import com.example.data.model.TransactionType
import com.example.ui.components.pill3DActive
import com.example.ui.components.segmentedTrackBackground
import com.example.ui.components.segmentedTrackBorder
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.semanticExpenseButtonColor
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.theme.semanticIncomeButtonColor
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.theme.semanticTransferColor
import com.example.ui.util.AppStrings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp

/**
 * Screen-size-adaptive layout metrics for the single-page Add / Edit Transaction screen.
 * Scales card heights, wallet card dimensions, icon sizes, typography accents, and vertical
 * rhythm smoothly based on available container dimensions and active transaction mode so
 * Expense, Income, and Transfer all feel equally well-proportioned with no awkward bottom gaps.
 */
internal data class AddTransactionAdaptiveMetrics(
    val horizontalPadding: Dp,
    val topSpacer: Dp,
    val segmentedTabsHeight: Dp,
    val segmentedTabsIconSize: Dp,
    val sectionGap: Dp,
    val compactGap: Dp,
    val labelBottomGap: Dp,
    val sectionLabelFontSize: TextUnit,
    val dateCardMinHeight: Dp,
    val amountCardMinHeight: Dp,
    val amountVerticalPadding: Dp,
    val amountCurrencyFontSize: TextUnit,
    val amountValueFontSize: TextUnit,
    val amountLongValueFontSize: TextUnit,
    val calcButtonSize: Dp,
    val calcIconSize: Dp,
    val transferFeeCardMinHeight: Dp,
    val transferFeeVerticalPadding: Dp,
    val transferFeeCalcButtonSize: Dp,
    val textFieldMinHeight: Dp,
    val categoryCardMinHeight: Dp,
    val categoryIconSize: Dp,
    val fieldBadgeSize: Dp,
    val fieldIconSize: Dp,
    val fieldVerticalPadding: Dp,
    val chevronSize: Dp,
    val natureChipMinHeight: Dp,
    val natureChipVerticalPadding: Dp,
    val spendingNatureChipHorizontalPadding: Dp,
    val spendingNatureIconSize: Dp,
    val spendingNatureFontSize: TextUnit,
    val transferNatureChipHorizontalPadding: Dp,
    val transferNatureIconSize: Dp,
    val transferNatureFontSize: TextUnit,
    val natureHeaderGap: Dp,
    val budgetCardMinHeight: Dp,
    val budgetIconBadgeSize: Dp,
    val budgetIconSize: Dp,
    val budgetVerticalPadding: Dp,
    val walletHeaderGap: Dp,
    val walletCardWidth: Dp,
    val walletCardMinHeight: Dp,
    val walletIconSize: Dp,
    val walletCheckBadgeSize: Dp,
    val walletCardHorizontalPadding: Dp,
    val walletCardVerticalPadding: Dp,
    val walletNameFontSize: TextUnit,
    val walletBalanceFontSize: TextUnit,
    val bottomBreathingSpacer: Dp,
    val saveButtonHeight: Dp,
    val saveButtonVerticalPadding: Dp
)

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

@Composable
internal fun rememberAddTransactionAdaptiveMetrics(
    availableBodyHeight: Dp,
    availableWidth: Dp,
    selectedType: TransactionType
): AddTransactionAdaptiveMetrics {
    val contentWidth = availableWidth.coerceAtMost(600.dp)
    val widthFactor = ((contentWidth - 340.dp) / (420.dp - 340.dp)).coerceIn(0f, 1f)

    val isIncomeMode = selectedType == TransactionType.INCOME || selectedType == TransactionType.BORROW
    val isTransferMode = selectedType == TransactionType.TRANSFER

    val heightFraction = when {
        isIncomeMode -> ((availableBodyHeight - 460.dp) / (700.dp - 460.dp)).coerceIn(0f, 1f)
        isTransferMode -> ((availableBodyHeight - 525.dp) / (715.dp - 525.dp)).coerceIn(0f, 1f)
        else -> ((availableBodyHeight - 505.dp) / (715.dp - 505.dp)).coerceIn(0f, 1f)
    }

    val animSpecDp = tween<Dp>(durationMillis = 220, easing = FastOutSlowInEasing)
    val animSpecFloat = tween<Float>(durationMillis = 220, easing = FastOutSlowInEasing)

    val targetTopSpacer = when {
        isIncomeMode -> lerpDp(4.dp, 14.dp, heightFraction)
        isTransferMode -> lerpDp(2.dp, 7.dp, heightFraction)
        else -> lerpDp(2.dp, 9.dp, heightFraction)
    }
    val targetSegmentedHeight = when {
        isIncomeMode -> lerpDp(40.dp, 47.dp, heightFraction)
        isTransferMode -> lerpDp(38.dp, 44.dp, heightFraction)
        else -> lerpDp(39.dp, 45.dp, heightFraction)
    }
    val targetSectionGap = when {
        isIncomeMode -> lerpDp(10.dp, 21.dp, heightFraction)
        isTransferMode -> lerpDp(5.dp, 10.dp, heightFraction)
        else -> lerpDp(6.dp, 13.dp, heightFraction)
    }
    val targetCompactGap = when {
        isIncomeMode -> lerpDp(8.dp, 17.dp, heightFraction)
        isTransferMode -> lerpDp(5.dp, 9.dp, heightFraction)
        else -> lerpDp(5.dp, 11.dp, heightFraction)
    }
    val targetLabelBottomGap = when {
        isIncomeMode -> lerpDp(3.dp, 6.dp, heightFraction)
        isTransferMode -> lerpDp(2.dp, 4.dp, heightFraction)
        else -> lerpDp(2.5.dp, 5.dp, heightFraction)
    }
    val targetDateMinHeight = when {
        isIncomeMode -> lerpDp(46.dp, 58.dp, heightFraction)
        isTransferMode -> lerpDp(42.dp, 51.dp, heightFraction)
        else -> lerpDp(43.dp, 53.dp, heightFraction)
    }
    val targetAmountMinHeight = when {
        isIncomeMode -> lerpDp(54.dp, 76.dp, heightFraction)
        isTransferMode -> lerpDp(46.dp, 57.dp, heightFraction)
        else -> lerpDp(48.dp, 65.dp, heightFraction)
    }
    val targetAmountVertPad = when {
        isIncomeMode -> lerpDp(8.dp, 14.dp, heightFraction)
        isTransferMode -> lerpDp(6.dp, 10.dp, heightFraction)
        else -> lerpDp(7.dp, 12.dp, heightFraction)
    }
    val targetCalcButtonSize = when {
        isIncomeMode -> lerpDp(36.dp, 44.dp, heightFraction)
        isTransferMode -> lerpDp(32.dp, 38.dp, heightFraction)
        else -> lerpDp(34.dp, 41.dp, heightFraction)
    }
    // Keep Transaction Name and Category boxes sleek and compact so they never feel oversized
    val targetTextFieldMinHeight = when {
        isIncomeMode -> lerpDp(43.dp, 49.dp, heightFraction)
        isTransferMode -> lerpDp(40.dp, 46.dp, heightFraction)
        else -> lerpDp(42.dp, 47.dp, heightFraction)
    }
    val targetCategoryMinHeight = when {
        isIncomeMode -> lerpDp(45.dp, 51.dp, heightFraction)
        else -> lerpDp(43.dp, 49.dp, heightFraction)
    }
    val targetCategoryIconSize = when {
        isIncomeMode -> lerpDp(31.dp, 35.dp, heightFraction)
        else -> lerpDp(29.dp, 33.dp, heightFraction)
    }
    val targetFieldBadgeSize = when {
        isIncomeMode -> lerpDp(30.dp, 33.dp, heightFraction)
        isTransferMode -> lerpDp(26.dp, 30.dp, heightFraction)
        else -> lerpDp(28.dp, 31.dp, heightFraction)
    }
    val targetFieldVertPad = when {
        isIncomeMode -> lerpDp(6.dp, 8.dp, heightFraction)
        isTransferMode -> lerpDp(4.5.dp, 6.5.dp, heightFraction)
        else -> lerpDp(5.dp, 7.dp, heightFraction)
    }
    val targetNatureMinHeight = when {
        isTransferMode -> lerpDp(30.dp, 36.dp, heightFraction)
        else -> lerpDp(31.dp, 37.dp, heightFraction)
    }
    val targetNatureVertPad = lerpDp(4.dp, 6.dp, heightFraction)
    val targetNatureHeaderGap = lerpDp(3.dp, 5.dp, heightFraction)
    val targetBudgetMinHeight = lerpDp(42.dp, 52.dp, heightFraction)
    val targetBudgetIconBadgeSize = lerpDp(28.dp, 34.dp, heightFraction)
    val targetBudgetVertPad = lerpDp(6.dp, 9.dp, heightFraction)
    val targetWalletHeaderGap = when {
        isIncomeMode -> lerpDp(5.dp, 9.dp, heightFraction)
        isTransferMode -> lerpDp(2.dp, 5.dp, heightFraction)
        else -> lerpDp(3.dp, 7.dp, heightFraction)
    }
    val targetWalletCardMinHeight = when {
        isIncomeMode -> lerpDp(86.dp, 122.dp, heightFraction)
        isTransferMode -> lerpDp(71.dp, 92.dp, heightFraction)
        else -> lerpDp(76.dp, 110.dp, heightFraction)
    }
    val targetWalletIconSize = when {
        isIncomeMode -> lerpDp(30.dp, 38.dp, heightFraction)
        isTransferMode -> lerpDp(24.dp, 31.dp, heightFraction)
        else -> lerpDp(28.dp, 35.dp, heightFraction)
    }
    val targetWalletVertPad = when {
        isIncomeMode -> lerpDp(8.dp, 12.dp, heightFraction)
        isTransferMode -> lerpDp(5.dp, 8.5.dp, heightFraction)
        else -> lerpDp(6.5.dp, 10.5.dp, heightFraction)
    }
    val targetBottomBreathing = when {
        isIncomeMode -> lerpDp(6.dp, 12.dp, heightFraction)
        isTransferMode -> lerpDp(3.dp, 8.dp, heightFraction)
        else -> lerpDp(4.dp, 9.dp, heightFraction)
    }
    val targetAmountFontFloat = when {
        isIncomeMode -> lerpFloat(25.5f, 32f, heightFraction)
        isTransferMode -> lerpFloat(23.5f, 28f, heightFraction)
        else -> lerpFloat(24.5f, 30f, heightFraction)
    }

    val topSpacer by animateDpAsState(targetTopSpacer, animSpecDp, label = "adaptive_top_spacer")
    val segmentedTabsHeight by animateDpAsState(targetSegmentedHeight, animSpecDp, label = "adaptive_tabs_height")
    val sectionGap by animateDpAsState(targetSectionGap, animSpecDp, label = "adaptive_section_gap")
    val compactGap by animateDpAsState(targetCompactGap, animSpecDp, label = "adaptive_compact_gap")
    val labelBottomGap by animateDpAsState(targetLabelBottomGap, animSpecDp, label = "adaptive_label_gap")
    val dateCardMinHeight by animateDpAsState(targetDateMinHeight, animSpecDp, label = "adaptive_date_height")
    val amountCardMinHeight by animateDpAsState(targetAmountMinHeight, animSpecDp, label = "adaptive_amount_height")
    val amountVerticalPadding by animateDpAsState(targetAmountVertPad, animSpecDp, label = "adaptive_amount_vpad")
    val calcButtonSize by animateDpAsState(targetCalcButtonSize, animSpecDp, label = "adaptive_calc_btn")
    val textFieldMinHeight by animateDpAsState(targetTextFieldMinHeight, animSpecDp, label = "adaptive_text_height")
    val categoryCardMinHeight by animateDpAsState(targetCategoryMinHeight, animSpecDp, label = "adaptive_cat_height")
    val categoryIconSize by animateDpAsState(targetCategoryIconSize, animSpecDp, label = "adaptive_cat_icon")
    val fieldBadgeSize by animateDpAsState(targetFieldBadgeSize, animSpecDp, label = "adaptive_badge_size")
    val fieldVerticalPadding by animateDpAsState(targetFieldVertPad, animSpecDp, label = "adaptive_field_vpad")
    val natureChipMinHeight by animateDpAsState(targetNatureMinHeight, animSpecDp, label = "adaptive_nature_height")
    val natureChipVerticalPadding by animateDpAsState(targetNatureVertPad, animSpecDp, label = "adaptive_nature_vpad")
    val natureHeaderGap by animateDpAsState(targetNatureHeaderGap, animSpecDp, label = "adaptive_nature_hgap")
    val budgetCardMinHeight by animateDpAsState(targetBudgetMinHeight, animSpecDp, label = "adaptive_budget_height")
    val budgetIconBadgeSize by animateDpAsState(targetBudgetIconBadgeSize, animSpecDp, label = "adaptive_budget_badge")
    val budgetVerticalPadding by animateDpAsState(targetBudgetVertPad, animSpecDp, label = "adaptive_budget_vpad")
    val walletHeaderGap by animateDpAsState(targetWalletHeaderGap, animSpecDp, label = "adaptive_wallet_hgap")
    val walletCardMinHeight by animateDpAsState(targetWalletCardMinHeight, animSpecDp, label = "adaptive_wallet_height")
    val walletIconSize by animateDpAsState(targetWalletIconSize, animSpecDp, label = "adaptive_wallet_icon")
    val walletCardVerticalPadding by animateDpAsState(targetWalletVertPad, animSpecDp, label = "adaptive_wallet_vpad")
    val bottomBreathingSpacer by animateDpAsState(targetBottomBreathing, animSpecDp, label = "adaptive_bottom_spacer")
    val amountFontFloat by animateFloatAsState(targetAmountFontFloat, animSpecFloat, label = "adaptive_amount_font")

    val horizontalPadding = lerpDp(14.dp, 16.dp, widthFactor)
    val availableRowWidth = contentWidth - horizontalPadding * 2
    val walletCardWidth = ((availableRowWidth - 18.dp) / 2.28f).coerceIn(136.dp, 176.dp)

    return AddTransactionAdaptiveMetrics(
        horizontalPadding = horizontalPadding,
        topSpacer = topSpacer,
        segmentedTabsHeight = segmentedTabsHeight,
        segmentedTabsIconSize = lerpDp(13.5.dp, 15.5.dp, heightFraction),
        sectionGap = sectionGap,
        compactGap = compactGap,
        labelBottomGap = labelBottomGap,
        sectionLabelFontSize = lerpFloat(13f, 14.5f, heightFraction).sp,
        dateCardMinHeight = dateCardMinHeight,
        amountCardMinHeight = amountCardMinHeight,
        amountVerticalPadding = amountVerticalPadding,
        amountCurrencyFontSize = (amountFontFloat * 0.94f).sp,
        amountValueFontSize = amountFontFloat.sp,
        amountLongValueFontSize = (amountFontFloat - 5f).coerceAtLeast(18f).sp,
        calcButtonSize = calcButtonSize,
        calcIconSize = (calcButtonSize * 0.52f).coerceIn(17.dp, 23.dp),
        transferFeeCardMinHeight = lerpDp(40.dp, 47.dp, heightFraction),
        transferFeeVerticalPadding = lerpDp(5.dp, 7.5.dp, heightFraction),
        transferFeeCalcButtonSize = lerpDp(29.dp, 35.dp, heightFraction),
        textFieldMinHeight = textFieldMinHeight,
        categoryCardMinHeight = categoryCardMinHeight,
        categoryIconSize = categoryIconSize,
        fieldBadgeSize = fieldBadgeSize,
        fieldIconSize = (fieldBadgeSize * 0.52f).coerceIn(14.dp, 18.dp),
        fieldVerticalPadding = fieldVerticalPadding,
        chevronSize = lerpDp(24.dp, 28.dp, heightFraction),
        natureChipMinHeight = natureChipMinHeight,
        natureChipVerticalPadding = natureChipVerticalPadding,
        spendingNatureChipHorizontalPadding = lerpDp(5.dp, 8.dp, widthFactor),
        spendingNatureIconSize = lerpDp(13.dp, 14.5.dp, heightFraction),
        spendingNatureFontSize = lerpFloat(11f, 12f, widthFactor).sp,
        transferNatureChipHorizontalPadding = lerpDp(3.5.dp, 6.dp, widthFactor),
        transferNatureIconSize = lerpDp(12.dp, 13.5.dp, heightFraction),
        transferNatureFontSize = lerpFloat(10f, 11f, widthFactor).sp,
        natureHeaderGap = natureHeaderGap,
        budgetCardMinHeight = budgetCardMinHeight,
        budgetIconBadgeSize = budgetIconBadgeSize,
        budgetIconSize = (budgetIconBadgeSize * 0.52f).coerceIn(15.dp, 18.dp),
        budgetVerticalPadding = budgetVerticalPadding,
        walletHeaderGap = walletHeaderGap,
        walletCardWidth = walletCardWidth,
        walletCardMinHeight = walletCardMinHeight,
        walletIconSize = walletIconSize,
        walletCheckBadgeSize = lerpDp(17.dp, 21.dp, heightFraction),
        walletCardHorizontalPadding = lerpDp(10.dp, 13.dp, widthFactor),
        walletCardVerticalPadding = walletCardVerticalPadding,
        walletNameFontSize = lerpFloat(12.5f, 13.5f, heightFraction).sp,
        walletBalanceFontSize = lerpFloat(11.5f, 12.5f, heightFraction).sp,
        bottomBreathingSpacer = bottomBreathingSpacer,
        saveButtonHeight = lerpDp(46.dp, 51.dp, heightFraction),
        saveButtonVerticalPadding = lerpDp(6.dp, 10.dp, heightFraction)
    )
}

/**
 * Tactile, elevated Bento text input container used for Transaction Name and Note (optional)
 * on the Add / Edit Transaction screen.
 *
 * Adapts smoothly to Light and Dark themes and animates a 1.5dp accent border matching the
 * active transaction type (Expense coral-red, Income emerald-green, Transfer royal-blue) on focus.
 */
@Composable
internal fun BentoTransactionTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    iconTint: Color,
    badgeBackgroundColor: Color,
    badgeBorderColor: Color,
    activeAccentColor: Color,
    interactionSource: MutableInteractionSource,
    testTag: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    contentDescription: String? = null,
    onFocusGained: () -> Unit = {},
    minHeight: Dp = 50.dp,
    badgeSize: Dp = 34.dp,
    iconSize: Dp = 18.dp,
    verticalPadding: Dp = 8.dp
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var isFocused by remember { mutableStateOf(false) }

    val focusProgress by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "bento_input_focus_progress"
    )
    val animatedIconTint by animateColorAsState(
        targetValue = if (isFocused) activeAccentColor else iconTint,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "bento_input_icon_tint"
    )

    val fieldShape = RoundedCornerShape(18.dp)
    val badgeShape = CircleShape

    val baseSurfaceColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        Color.White.copy(alpha = 0.94f)
    }
    val surfaceColor = lerp(
        baseSurfaceColor,
        activeAccentColor,
        (if (isDark) 0.11f else 0.055f) * focusProgress
    )

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        interactionSource = interactionSource,
        singleLine = singleLine,
        maxLines = maxLines,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = bilingualFontFamily(value, OutfitFontFamily),
            fontSize = 15.sp,
            fontWeight = if (singleLine) FontWeight.Medium else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface
        ),
        cursorBrush = SolidColor(activeAccentColor),
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focusState ->
                isFocused = focusState.isFocused
                if (focusState.isFocused) {
                    onFocusGained()
                }
            }
            .testTag(testTag),
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = minHeight)
                    .clip(fieldShape)
                    .background(surfaceColor, fieldShape)
                    .padding(horizontal = 12.dp, vertical = verticalPadding),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(badgeSize)
                            .clip(badgeShape)
                            .background(
                                lerp(
                                    badgeBackgroundColor,
                                    activeAccentColor.copy(alpha = if (isDark) 0.22f else 0.12f),
                                    focusProgress
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = contentDescription ?: placeholder,
                            tint = animatedIconTint,
                            modifier = Modifier.size(iconSize)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = bilingualFontFamily(placeholder, OutfitFontFamily),
                                    fontSize = 14.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                )
                            )
                        }
                        innerTextField()
                    }
                }
            }
        }
    )
}

/**
 * Clean, minimal Bento Date selector card with a soft circular calendar badge,
 * stacked "Date" micro-label above bold formatted date text, and a trailing chevron pill.
 */
@Composable
internal fun BentoTransactionDateField(
    label: String,
    formattedDate: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    minHeight: Dp = 52.dp,
    badgeSize: Dp = 34.dp,
    iconSize: Dp = 17.dp,
    verticalPadding: Dp = 9.dp,
    chevronSize: Dp = 28.dp
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val fieldShape = RoundedCornerShape(18.dp)
    val badgeShape = CircleShape

    val skyBlue = Color(0xFF0EA5E9)
    val iconTint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val badgeBg = skyBlue.copy(alpha = if (isDark) 0.20f else 0.12f)

    val surfaceColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        Color.White.copy(alpha = 0.94f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minHeight)
            .clip(fieldShape)
            .background(surfaceColor, fieldShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(badgeSize)
                    .clip(badgeShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarToday,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(iconSize)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f)
                    )
                )
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = bilingualFontFamily(formattedDate, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.40f else 0.50f),
                modifier = Modifier.size(chevronSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size((chevronSize * 0.40f).coerceIn(10.dp, 13.dp))
                    )
                }
            }
        }
    }
}

/**
 * Silky spring-animated segmented tab switcher (`↓ Expense` / `↑ Income` / `⇄ Transfer`)
 * powered by a single sliding underlay capsule pill inside a soft minimal track.
 */
@Composable
internal fun TransactionTypeSegmentedTabs(
    selectedType: TransactionType,
    language: AppLanguage,
    onSelectType: (TransactionType) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    iconSize: Dp = 15.dp
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val selectedIndex = when (selectedType) {
        TransactionType.EXPENSE -> 0
        TransactionType.INCOME -> 1
        TransactionType.TRANSFER -> 2
        else -> 0
    }

    val expenseFill = semanticExpenseButtonColor(isDark)
    val incomeFill = semanticIncomeButtonColor(isDark)
    val transferFill = semanticTransferColor(isDark)
    val mutedSlate = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)

    val trackBg = segmentedTrackBackground(isDark)
    val trackBorder = segmentedTrackBorder(isDark)

    val activePillColor by animateColorAsState(
        targetValue = when (selectedIndex) {
            0 -> expenseFill
            1 -> incomeFill
            else -> transferFill
        },
        animationSpec = tween(durationMillis = 220),
        label = "txTypeActivePillColor"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(trackBg, CircleShape)
            .border(width = 1.dp, color = trackBorder, shape = CircleShape)
            .padding(3.dp)
            .testTag("tx_type_segmented_tabs")
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val tabWidth = maxWidth / 3
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "tabIndicatorOffset"
            )

            // Single sliding 3D capsule pill with vertical sheen & soft hue-matched bottom glow
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .pill3DActive(
                        baseColor = activePillColor,
                        cornerRadius = 999.dp,
                        isDark = isDark
                    )
            )

            // Three foreground tab items with synchronized icon + label tint crossfade
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SegmentedTabItem(
                    label = AppStrings.t("expense", language),
                    icon = Icons.Default.ArrowDownward,
                    isSelected = selectedIndex == 0,
                    selectedColor = Color.White,
                    unselectedColor = mutedSlate,
                    onClick = { onSelectType(TransactionType.EXPENSE) },
                    testTag = "tx_type_tab_expense",
                    iconSize = iconSize,
                    modifier = Modifier.weight(1f)
                )

                SegmentedTabItem(
                    label = AppStrings.t("income", language),
                    icon = Icons.Default.ArrowUpward,
                    isSelected = selectedIndex == 1,
                    selectedColor = Color.White,
                    unselectedColor = mutedSlate,
                    onClick = { onSelectType(TransactionType.INCOME) },
                    testTag = "tx_type_tab_income",
                    iconSize = iconSize,
                    modifier = Modifier.weight(1f)
                )

                SegmentedTabItem(
                    label = AppStrings.t("transfer_label", language),
                    icon = Icons.AutoMirrored.Filled.CompareArrows,
                    isSelected = selectedIndex == 2,
                    selectedColor = Color.White,
                    unselectedColor = mutedSlate,
                    onClick = { onSelectType(TransactionType.TRANSFER) },
                    testTag = "tx_type_tab_transfer",
                    iconSize = iconSize,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SegmentedTabItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    selectedColor: Color,
    unselectedColor: Color,
    onClick: () -> Unit,
    testTag: String,
    iconSize: Dp,
    modifier: Modifier = Modifier
) {
    val animatedTint by animateColorAsState(
        targetValue = if (isSelected) selectedColor else unselectedColor,
        animationSpec = tween(durationMillis = 220),
        label = "tabItemTint_$testTag"
    )

    Row(
        modifier = modifier
            .fillMaxHeight()
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = animatedTint,
            modifier = Modifier.size(iconSize)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 13.sp,
                color = animatedTint
            ),
            maxLines = 1
        )
    }
}
