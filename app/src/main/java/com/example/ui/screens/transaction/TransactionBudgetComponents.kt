package com.example.ui.screens.transaction

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.CompactSwitch
import com.example.ui.components.CompactSwitchAnimationDefaults
import com.example.ui.components.bentoCardDepth
import com.example.ui.components.rememberReducedMotionEnabled
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.backup.FinancialIntegrityValidator
import com.example.data.local.InitialData
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.SubcategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.AppLanguage
import com.example.ui.components.budgetWarningPulse
import com.example.ui.theme.LocalThemeColorOption
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.isRoyalIndigoSignature
import com.example.ui.util.CurrencyFormatter
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

private val IndigoAccent = Color(0xFF4F46E5)
private val VioletAccent = Color(0xFF7C3AED)
private val HealthyEmerald = Color(0xFF10B981)
private val WarningAmber = Color(0xFFF59E0B)
private val ExceededRose = Color(0xFFF43F5E)

/**
 * Compact horizontal row of selectable quick subcategory pills displayed directly below
 * the selected Category card so users can switch subcategories with one tap without
 * reopening the Category modal sheet.
 */
@Composable
internal fun InlineSubcategoryQuickPills(
    subcategories: List<SubcategoryEntity>,
    selectedSubcategoryName: String,
    language: AppLanguage,
    onSelectSubcategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (subcategories.isEmpty()) return

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isBn = language == AppLanguage.BANGLA

    val inactiveBg = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f)
    } else {
        Color.White.copy(alpha = 0.84f)
    }
    val inactiveBorder = if (isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color(0xFFE2E8F0)
    }
    val activeGradient = Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary))

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("inline_subcategory_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        // "All" pill (clears subcategory)
        item(key = "sub_all") {
            val isAllSelected = selectedSubcategoryName.isBlank()
            SubcategoryQuickChip(
                label = if (isBn) "সব" else "All",
                isSelected = isAllSelected,
                activeGradient = activeGradient,
                inactiveBg = inactiveBg,
                inactiveBorder = inactiveBorder,
                onClick = { onSelectSubcategory("") },
                testTag = "inline_sub_chip_all"
            )
        }

        items(subcategories, key = { it.id }) { sub ->
            val isSelected = selectedSubcategoryName.equals(sub.name, ignoreCase = true)
            SubcategoryQuickChip(
                label = sub.getDisplayName(language),
                isSelected = isSelected,
                activeGradient = activeGradient,
                inactiveBg = inactiveBg,
                inactiveBorder = inactiveBorder,
                onClick = { onSelectSubcategory(sub.name) },
                testTag = "inline_sub_chip_${sub.name}"
            )
        }
    }
}

@Composable
private fun SubcategoryQuickChip(
    label: String,
    isSelected: Boolean,
    activeGradient: Brush,
    inactiveBg: Color,
    inactiveBorder: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val shape = RoundedCornerShape(20.dp)
    val textColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(160),
        label = "sub_chip_text_$testTag"
    )

    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 36.dp)
            .then(
                if (isSelected) {
                    Modifier.shadow(
                        elevation = 4.dp,
                        shape = shape,
                        spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        ambientColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .then(
                if (isSelected) {
                    Modifier.background(activeGradient, shape)
                } else {
                    Modifier
                        .background(inactiveBg, shape)
                        .border(width = 1.dp, color = inactiveBorder, shape = shape)
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 12.5.sp,
                color = textColor
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

internal fun resolveAutoMatchedBudgetId(
    selectedCategoryName: String,
    selectedSubcategoryName: String,
    selectedDateTimestamp: Long,
    activeNonOverallBudgets: List<BudgetEntity>
): String? {
    if (activeNonOverallBudgets.isEmpty()) return null
    val probeTx = TransactionEntity(
        id = "probe_auto",
        type = com.example.data.model.TransactionType.EXPENSE,
        amount = 1.0,
        title = "",
        category = selectedCategoryName,
        subcategory = selectedSubcategoryName,
        accountId = "",
        timestamp = selectedDateTimestamp,
        excludeFromBudgets = false,
        assignedBudgetIds = ""
    )
    return activeNonOverallBudgets
        .filter { b ->
            !b.isOverall &&
                !b.categoryName.equals("Overall", ignoreCase = true) &&
                !b.isManual &&
                b.monthlyLimit > 0.0 &&
                FinancialIntegrityValidator.isMatchingBudgetTransaction(probeTx, b)
        }
        .sortedWith(
            compareByDescending<BudgetEntity> { it.subcategoryName.isNotBlank() }
                .thenByDescending { it.parsedSubcategoryPairs().isNotEmpty() }
                .thenByDescending { FinancialIntegrityValidator.isDirectCategoryMatch(selectedCategoryName, it) }
                .thenByDescending { !it.monthYear.equals("ALL", ignoreCase = true) && it.monthYear.isNotBlank() }
                .thenBy { it.parsedCategories().size }
                .thenBy { it.id }
        )
        .firstOrNull()
        ?.id
}

internal fun resolveEffectiveAssignedBudgetId(
    assignedBudgetIds: Set<String>,
    autoMatchedBudgetId: String?,
    validBudgetIds: Set<String>? = null
): String? {
    val tokens = assignedBudgetIds
        .asSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toList()
    val hasExplicitNone = tokens.any {
        it.equals(TransactionEntity.UNASSIGNED_BUDGET_SENTINEL, ignoreCase = true)
    }
    if (hasExplicitNone) return null

    val validExplicitId = tokens.firstOrNull { token ->
        validBudgetIds == null || validBudgetIds.contains(token)
    }
    if (validExplicitId != null) {
        return validExplicitId
    }
    return autoMatchedBudgetId
}

internal fun toggleSingleAssignedBudgetSelection(
    currentState: Set<String>,
    tappedBudgetId: String,
    autoMatchedBudgetId: String?,
    validBudgetIds: Set<String>? = null
): Set<String> {
    val cleanTappedId = tappedBudgetId.trim()
    if (cleanTappedId.isEmpty()) return currentState
    val currentlySelectedId = resolveEffectiveAssignedBudgetId(
        assignedBudgetIds = currentState,
        autoMatchedBudgetId = autoMatchedBudgetId,
        validBudgetIds = validBudgetIds
    )
    return if (currentlySelectedId == cleanTappedId) {
        setOf(TransactionEntity.UNASSIGNED_BUDGET_SENTINEL)
    } else {
        setOf(cleanTappedId)
    }
}

/**
 * Interactive Assigned Budgets preview card displayed directly below the Amount card for Expense
 * transactions. Shows live remaining balance & progress for the single active (auto-matched or
 * manually chosen) budget, and opens [AssignedBudgetsPickerSheet] on tap so users can select
 * or untick a budget directly while adding/editing a transaction.
 */
@Composable
internal fun AssignedBudgetPreviewCard(
    budgets: List<BudgetEntity>,
    transactions: List<TransactionEntity>,
    selectedCategoryName: String,
    selectedSubcategoryName: String,
    selectedDateTimestamp: Long,
    pendingAmount: Double,
    excludeFromBudgets: Boolean,
    editingTransactionId: String?,
    currencySymbol: String,
    language: AppLanguage,
    assignedBudgetIds: Set<String> = emptySet(),
    billingCycleStartDay: Int = 1,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    minHeight: Dp = 46.dp,
    iconBadgeSize: Dp = 32.dp,
    iconSize: Dp = 17.dp,
    verticalPadding: Dp = 8.dp
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isBn = language == AppLanguage.BANGLA

    val (txCycleYear, txCycleMonth) = remember(selectedDateTimestamp, billingCycleStartDay) {
        FinancialIntegrityValidator.resolveBillingCycleAnchorForTimestamp(
            timestamp = selectedDateTimestamp,
            billingCycleStartDay = billingCycleStartDay
        )
    }

    val monthBudgets = remember(budgets, txCycleYear, txCycleMonth) {
        val monthKey = FinancialIntegrityValidator.formatYearMonthKey(txCycleYear, txCycleMonth)
        FinancialIntegrityValidator.resolveBudgetsForMonth(budgets, monthKey)
            .filter { it.monthlyLimit > 0.0 }
    }

    val activeNonOverallBudgets = remember(monthBudgets) {
        monthBudgets.filter { !it.isOverall && !it.categoryName.equals("Overall", ignoreCase = true) }
    }
    val validBudgetIdSet = remember(activeNonOverallBudgets) {
        activeNonOverallBudgets.map { it.id }.toSet()
    }

    val hasManualOverride = remember(assignedBudgetIds, validBudgetIdSet) {
        assignedBudgetIds.any { token ->
            val clean = token.trim()
            clean.equals(TransactionEntity.UNASSIGNED_BUDGET_SENTINEL, ignoreCase = true) ||
                validBudgetIdSet.contains(clean)
        }
    }

    val autoMatchedBudgetId = remember(
        activeNonOverallBudgets,
        selectedCategoryName,
        selectedSubcategoryName,
        selectedDateTimestamp
    ) {
        resolveAutoMatchedBudgetId(
            selectedCategoryName = selectedCategoryName,
            selectedSubcategoryName = selectedSubcategoryName,
            selectedDateTimestamp = selectedDateTimestamp,
            activeNonOverallBudgets = activeNonOverallBudgets
        )
    }

    val effectiveSelectedBudgetId = remember(assignedBudgetIds, autoMatchedBudgetId, validBudgetIdSet) {
        resolveEffectiveAssignedBudgetId(assignedBudgetIds, autoMatchedBudgetId, validBudgetIdSet)
    }
    val hasExplicitNone = hasManualOverride && effectiveSelectedBudgetId == null

    val matchedBudgetsPreview = remember(
        monthBudgets,
        activeNonOverallBudgets,
        transactions,
        selectedCategoryName,
        selectedSubcategoryName,
        selectedDateTimestamp,
        pendingAmount,
        excludeFromBudgets,
        editingTransactionId,
        hasManualOverride,
        effectiveSelectedBudgetId,
        txCycleYear,
        txCycleMonth,
        billingCycleStartDay,
        isBn
    ) {
        val primary = if (effectiveSelectedBudgetId != null) {
            activeNonOverallBudgets.firstOrNull { it.id == effectiveSelectedBudgetId }
        } else if (!hasManualOverride) {
            val probeTx = TransactionEntity(
                id = editingTransactionId ?: "probe",
                type = com.example.data.model.TransactionType.EXPENSE,
                amount = pendingAmount.coerceAtLeast(0.0),
                title = "",
                category = selectedCategoryName,
                subcategory = selectedSubcategoryName,
                accountId = "",
                timestamp = selectedDateTimestamp,
                excludeFromBudgets = false,
                assignedBudgetIds = ""
            )
            monthBudgets.firstOrNull { b ->
                (b.isOverall || b.categoryName.equals("Overall", ignoreCase = true)) &&
                    FinancialIntegrityValidator.isMatchingBudgetTransaction(probeTx, b)
            }
        } else {
            null
        }

        if (primary == null) {
            null
        } else {
            val existingSpent = transactions
                .filter { tx ->
                    tx.id != editingTransactionId &&
                        FinancialIntegrityValidator.isInBillingCycle(
                            timestamp = tx.timestamp,
                            anchorYear = txCycleYear,
                            anchorMonthZeroBased = txCycleMonth,
                            billingCycleStartDay = billingCycleStartDay
                        ) &&
                        FinancialIntegrityValidator.isMatchingBudgetTransaction(tx, primary)
                }
                .sumOf { it.amount }
            val projectedSpent = if (excludeFromBudgets) existingSpent else existingSpent + pendingAmount.coerceAtLeast(0.0)
            val limit = primary.monthlyLimit
            val remaining = limit - projectedSpent
            val ratio = if (limit > 0.0) (projectedSpent / limit).toFloat() else 0f
            val label = when {
                primary.name.isNotBlank() && !primary.name.equals("Overall", ignoreCase = true) -> primary.name
                primary.isOverall || primary.categoryName.equals("Overall", ignoreCase = true) ->
                    if (isBn) "সামগ্রিক বাজেট" else "Overall Budget"
                primary.subcategoryName.isNotBlank() ->
                    "${primary.categoryName} • ${primary.subcategoryName}"
                else -> primary.categoryName
            }
            Quadruple(label, remaining, ratio, 1)
        }
    }

    val hasManualBudgets = remember(activeNonOverallBudgets) { activeNonOverallBudgets.any { it.isManual } }
    val isClickable = onClick != null
    val canTapToAssign = isClickable && !excludeFromBudgets && activeNonOverallBudgets.isNotEmpty()
    val isActiveBudgetState = (matchedBudgetsPreview != null || hasManualBudgets || canTapToAssign) && !excludeFromBudgets

    val surfaceColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        Color.White.copy(alpha = 0.94f)
    }

    val (accentColor, statusLabel, pctInt, progressTarget) = when {
        excludeFromBudgets -> {
            Quadruple(
                Color(0xFF64748B),
                if (isBn) "বাজেট থেকে বাদ দেওয়া হয়েছে" else "Excluded from monthly budgets",
                null,
                0f
            )
        }
        matchedBudgetsPreview == null -> {
            Quadruple(
                if (hasManualBudgets || hasExplicitNone) MaterialTheme.colorScheme.primary else Color(0xFF64748B),
                when {
                    hasExplicitNone -> if (isBn) "কোনো বাজেট নির্ধারিত নেই" else "No budget assigned"
                    hasManualBudgets -> com.example.ui.util.AppStrings.t("tap_to_assign_budgets", language)
                    else -> if (isBn) "বাজেটহীন ক্যাটাগরি" else "Unbudgeted Category"
                },
                null,
                0f
            )
        }
        else -> {
            val (budgetLabel, remaining, ratio, matchCount) = matchedBudgetsPreview
            val color = when {
                ratio > 1f -> ExceededRose
                ratio >= 0.8f -> WarningAmber
                else -> HealthyEmerald
            }
            val pct = (ratio * 100f).toInt().coerceIn(0, 999)
            val extraSuffix = if (matchCount > 1) {
                val extra = matchCount - 1
                val extraTxt = if (isBn) CurrencyFormatter.convertToBanglaDigits(extra.toString()) else extra.toString()
                " (+$extraTxt)"
            } else {
                ""
            }
            val status = if (remaining >= 0.0) {
                val remStr = CurrencyFormatter.format(remaining, currencySymbol, language = language)
                if (isBn) "$budgetLabel$extraSuffix • $remStr বাকি" else "$budgetLabel$extraSuffix • $remStr left"
            } else {
                val overStr = CurrencyFormatter.format(abs(remaining), currencySymbol, language = language)
                if (isBn) "$budgetLabel$extraSuffix • $overStr বেশি" else "$budgetLabel$extraSuffix • Over by $overStr"
            }
            Quadruple(color, status, pct, ratio.coerceIn(0f, 1f))
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "assigned_budget_progress"
    )
    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(durationMillis = 220),
        label = "assigned_budget_accent"
    )

    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minHeight)
            .clip(shape)
            .background(surfaceColor, shape)
            .then(
                if (isClickable) {
                    Modifier.clickable(role = Role.Button) { onClick?.invoke() }
                } else {
                    Modifier
                }
            )
            .testTag("assigned_budget_preview_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(iconBadgeSize)
                    .clip(CircleShape)
                    .background(animatedAccent.copy(alpha = if (isDark) 0.22f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (excludeFromBudgets) Icons.Rounded.Block else Icons.Rounded.PieChart,
                    contentDescription = com.example.ui.util.AppStrings.t("assigned_budgets_title", language),
                    tint = animatedAccent,
                    modifier = Modifier.size(iconSize)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val assignedBudgetsTitle = com.example.ui.util.AppStrings.t("assigned_budgets_title", language)
                    Text(
                        text = assignedBudgetsTitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = bilingualFontFamily(assignedBudgetsTitle, OutfitFontFamily),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        ),
                        maxLines = 1
                    )
                    if (isClickable) {
                        val tapActionText = if (isBn) "• সম্পাদনা" else "• Tap to toggle"
                        Text(
                            text = tapActionText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(tapActionText, OutfitFontFamily),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.primary, Color.White, 0.34f) else MaterialTheme.colorScheme.primary
                            ),
                            maxLines = 1
                        )
                    }
                }
                val isBudgetWarning = (pctInt != null && pctInt >= 80) && !excludeFromBudgets
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = bilingualFontFamily(statusLabel, OutfitFontFamily),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if ((matchedBudgetsPreview != null || hasManualBudgets) && !excludeFromBudgets) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.budgetWarningPulse(
                        isWarning = isBudgetWarning,
                        triggerKey = statusLabel
                    )
                )
            }

            if (pctInt != null && !excludeFromBudgets) {
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    val pctText = if (isBn) {
                        "${CurrencyFormatter.convertToBanglaDigits(pctInt.toString())}%"
                    } else {
                        "$pctInt%"
                    }
                    Text(
                        text = pctText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = bilingualFontFamily(pctText, OutfitFontFamily),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = animatedAccent,
                            fontFeatureSettings = "tnum"
                        ),
                        modifier = Modifier.budgetWarningPulse(
                            isWarning = pctInt >= 80,
                            triggerKey = pctInt
                        )
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(52.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(
                                if (isDark) Color.White.copy(alpha = 0.10f)
                                else Color(0xFFE2E8F0)
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = animatedProgress)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(animatedAccent)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun AssignedBudgetsPickerSheet(
    budgets: List<BudgetEntity>,
    transactions: List<TransactionEntity>,
    selectedCategoryName: String,
    selectedSubcategoryName: String,
    selectedDateTimestamp: Long,
    editingTransactionId: String?,
    assignedBudgetIds: Set<String>,
    currencySymbol: String,
    language: AppLanguage,
    onAssignedBudgetIdsChange: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
    categories: List<CategoryEntity> = emptyList(),
    billingCycleStartDay: Int = 1
) {
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val themeColor = LocalThemeColorOption.current
    val isRoyalIndigo = themeColor.isRoyalIndigoSignature()
    val themePrimary = MaterialTheme.colorScheme.primary
    val (sheetBaseColor, sheetBgBrush) = rememberTransactionSheetThemeSurface(isDark)

    val cardBg = remember(isDark, themePrimary, isRoyalIndigo, themeColor) {
        BentoCardDefaults.containerColor(isDark, themePrimary, isRoyalIndigo)
    }
    val neutralCardBorder = remember(isDark, themePrimary, isRoyalIndigo, themeColor) {
        BentoCardDefaults.borderStroke(isDark, themePrimary, isRoyalIndigo)
    }
    val chipBorderCol = if (isDark) Color.White.copy(alpha = 0.12f) else themePrimary.copy(alpha = 0.14f)
    val textPrimary = if (isDark) CategorySelectionSheetStyle.DARK_TEXT_PRIMARY else CategorySelectionSheetStyle.LIGHT_TEXT_PRIMARY

    val categoryCatalog = remember(categories) {
        (categories + InitialData.getDefaultCategories().first)
            .distinctBy { it.name.trim().lowercase(Locale.ENGLISH) }
    }

    val (txYear, txMonth) = remember(selectedDateTimestamp, billingCycleStartDay) {
        FinancialIntegrityValidator.resolveBillingCycleAnchorForTimestamp(
            timestamp = selectedDateTimestamp,
            billingCycleStartDay = billingCycleStartDay
        )
    }
    val monthKey = remember(txYear, txMonth) {
        FinancialIntegrityValidator.formatYearMonthKey(txYear, txMonth)
    }

    val activeBudgets = remember(budgets, monthKey) {
        FinancialIntegrityValidator.resolveBudgetsForMonth(budgets, monthKey)
            .filter {
                !it.isOverall &&
                    !it.categoryName.equals("Overall", ignoreCase = true) &&
                    it.monthlyLimit > 0.0
            }
    }
    val validBudgetIdSet = remember(activeBudgets) {
        activeBudgets.map { it.id }.toSet()
    }
    val hasManualOverride = remember(assignedBudgetIds, validBudgetIdSet) {
        assignedBudgetIds.any { token ->
            val clean = token.trim()
            clean.equals(TransactionEntity.UNASSIGNED_BUDGET_SENTINEL, ignoreCase = true) ||
                validBudgetIdSet.contains(clean)
        }
    }

    val manualBudgets = remember(activeBudgets) { activeBudgets.filter { it.isManual } }
    val autoBudgets = remember(activeBudgets) { activeBudgets.filter { !it.isManual } }

    val autoMatchedBudgetId = remember(
        activeBudgets,
        selectedCategoryName,
        selectedSubcategoryName,
        selectedDateTimestamp
    ) {
        resolveAutoMatchedBudgetId(
            selectedCategoryName = selectedCategoryName,
            selectedSubcategoryName = selectedSubcategoryName,
            selectedDateTimestamp = selectedDateTimestamp,
            activeNonOverallBudgets = activeBudgets
        )
    }

    val effectiveSelectedBudgetId = remember(assignedBudgetIds, autoMatchedBudgetId, validBudgetIdSet) {
        resolveEffectiveAssignedBudgetId(assignedBudgetIds, autoMatchedBudgetId, validBudgetIdSet)
    }
    val isBn = language == AppLanguage.BANGLA

    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBaseColor,
        shape = RoundedCornerShape(
            topStart = CategorySelectionSheetStyle.SHEET_CORNER_RADIUS,
            topEnd = CategorySelectionSheetStyle.SHEET_CORNER_RADIUS
        ),
        dragHandle = null
    ) {
        DisableSheetForceDark()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(sheetBgBrush)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            UnifiedTransactionSheetDragHandle(isDark = isDark)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val sheetTitle = com.example.ui.util.AppStrings.t("assigned_budgets_title", language)
                Text(
                    text = sheetTitle,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = bilingualFontFamily(sheetTitle, OutfitFontFamily),
                    color = textPrimary
                )
                if (activeBudgets.isNotEmpty() && (effectiveSelectedBudgetId != null || (hasManualOverride && autoMatchedBudgetId != null))) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasManualOverride && autoMatchedBudgetId != null) {
                            val useAutoLabel = if (isBn) "স্বয়ংক্রিয়" else "Use Auto"
                            Surface(
                                shape = CircleShape,
                                color = HealthyEmerald.copy(alpha = if (isDark) 0.20f else 0.12f),
                                border = BorderStroke(1.dp, HealthyEmerald.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button) {
                                        onAssignedBudgetIdsChange(emptySet())
                                    }
                                    .testTag("assigned_budgets_auto_button")
                            ) {
                                Text(
                                    text = useAutoLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = bilingualFontFamily(useAutoLabel, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = HealthyEmerald,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        if (effectiveSelectedBudgetId != null) {
                            val clearLabel = if (isBn) "বাদ দিন" else "Clear"
                            Surface(
                                shape = CircleShape,
                                color = cardBg,
                                border = BorderStroke(1.dp, chipBorderCol),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button) {
                                        onAssignedBudgetIdsChange(setOf(TransactionEntity.UNASSIGNED_BUDGET_SENTINEL))
                                    }
                                    .testTag("assigned_budgets_clear_button")
                            ) {
                                Text(
                                    text = clearLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = bilingualFontFamily(clearLabel, OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (activeBudgets.isEmpty()) {
                val emptyShape = RoundedCornerShape(CategorySelectionSheetStyle.ROW_CORNER_RADIUS)
                val emptyMessage = com.example.ui.util.AppStrings.t("no_budgets_available_assign", language)
                Surface(
                    shape = emptyShape,
                    color = cardBg,
                    border = neutralCardBorder,
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .bentoCardDepth(
                            shape = emptyShape,
                            isDarkTheme = isDark,
                            elevation = 2.2.dp,
                            accentColor = null,
                            isRoyalIndigo = isRoyalIndigo
                        )
                ) {
                    Text(
                        text = emptyMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = bilingualFontFamily(emptyMessage, OutfitFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    )
                }
            } else {
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 470.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 12.dp)
                ) {
                    if (manualBudgets.isNotEmpty()) {
                        item(key = "header_manual") {
                            val manualHeader = com.example.ui.util.AppStrings.t("manual_budgets_header", language)
                            Text(
                                text = manualHeader,
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = bilingualFontFamily(manualHeader, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFFC4B5FD) else VioletAccent
                            )
                        }
                        items(manualBudgets.size, key = { idx -> "manual_${manualBudgets[idx].id}_$idx" }) { idx ->
                            val budget = manualBudgets[idx]
                            val isChecked = effectiveSelectedBudgetId == budget.id
                            val spent = remember(transactions, budget.id, txYear, txMonth, billingCycleStartDay, editingTransactionId) {
                                transactions.filter { tx ->
                                    tx.id != editingTransactionId &&
                                        FinancialIntegrityValidator.isInBillingCycle(
                                            timestamp = tx.timestamp,
                                            anchorYear = txYear,
                                            anchorMonthZeroBased = txMonth,
                                            billingCycleStartDay = billingCycleStartDay
                                        ) &&
                                        FinancialIntegrityValidator.isMatchingBudgetTransaction(tx, budget)
                                }.sumOf { it.amount }
                            }
                            val (resolvedIcon, resolvedColor) = remember(budget, categoryCatalog) {
                                resolveBudgetCategoryVisual(budget, categoryCatalog)
                            }
                            AssignedBudgetSheetRow(
                                budget = budget,
                                categoryIconName = resolvedIcon,
                                categoryColorHex = resolvedColor,
                                spent = spent,
                                isChecked = isChecked,
                                isAutoMatched = false,
                                currencySymbol = currencySymbol,
                                language = language,
                                isDark = isDark,
                                isRoyalIndigo = isRoyalIndigo,
                                cardBg = cardBg,
                                neutralCardBorder = neutralCardBorder,
                                onToggle = {
                                    onAssignedBudgetIdsChange(
                                        toggleSingleAssignedBudgetSelection(
                                            currentState = assignedBudgetIds,
                                            tappedBudgetId = budget.id,
                                            autoMatchedBudgetId = autoMatchedBudgetId,
                                            validBudgetIds = validBudgetIdSet
                                        )
                                    )
                                }
                            )
                        }
                    }

                    if (autoBudgets.isNotEmpty()) {
                        item(key = "header_auto") {
                            if (manualBudgets.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            val autoHeader = com.example.ui.util.AppStrings.t("automatic_budgets_header", language)
                            Text(
                                text = autoHeader,
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = bilingualFontFamily(autoHeader, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(autoBudgets.size, key = { idx -> "auto_${autoBudgets[idx].id}_$idx" }) { idx ->
                            val budget = autoBudgets[idx]
                            val isAutoMatchCandidate = autoMatchedBudgetId == budget.id
                            val isChecked = effectiveSelectedBudgetId == budget.id
                            val spent = remember(transactions, budget.id, txYear, txMonth, billingCycleStartDay, editingTransactionId) {
                                transactions.filter { tx ->
                                    tx.id != editingTransactionId &&
                                        FinancialIntegrityValidator.isInBillingCycle(
                                            timestamp = tx.timestamp,
                                            anchorYear = txYear,
                                            anchorMonthZeroBased = txMonth,
                                            billingCycleStartDay = billingCycleStartDay
                                        ) &&
                                        FinancialIntegrityValidator.isMatchingBudgetTransaction(tx, budget)
                                }.sumOf { it.amount }
                            }
                            val (resolvedIcon, resolvedColor) = remember(budget, categoryCatalog) {
                                resolveBudgetCategoryVisual(budget, categoryCatalog)
                            }
                            AssignedBudgetSheetRow(
                                budget = budget,
                                categoryIconName = resolvedIcon,
                                categoryColorHex = resolvedColor,
                                spent = spent,
                                isChecked = isChecked,
                                isAutoMatched = isAutoMatchCandidate && isChecked && !hasManualOverride,
                                currencySymbol = currencySymbol,
                                language = language,
                                isDark = isDark,
                                isRoyalIndigo = isRoyalIndigo,
                                cardBg = cardBg,
                                neutralCardBorder = neutralCardBorder,
                                onToggle = {
                                    onAssignedBudgetIdsChange(
                                        toggleSingleAssignedBudgetSelection(
                                            currentState = assignedBudgetIds,
                                            tappedBudgetId = budget.id,
                                            autoMatchedBudgetId = autoMatchedBudgetId,
                                            validBudgetIds = validBudgetIdSet
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val doneLabel = com.example.ui.util.AppStrings.t("done_label", language)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)))
                    .clickable { onDismiss() }
                    .testTag("assigned_budgets_sheet_done"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = doneLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = bilingualFontFamily(doneLabel, OutfitFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

private fun resolveBudgetCategoryVisual(
    budget: BudgetEntity,
    categoryCatalog: List<CategoryEntity>
): Pair<String, String> {
    val candidateNames = buildList {
        val primary = budget.categoryName.trim()
        if (primary.isNotEmpty() && !primary.equals("Overall", ignoreCase = true) && !primary.equals("Manual", ignoreCase = true)) {
            add(primary)
        }
        budget.parsedCategories().forEach { catName ->
            val clean = catName.trim()
            if (clean.isNotEmpty() && !clean.equals("Overall", ignoreCase = true) && !clean.equals("Manual", ignoreCase = true)) {
                add(clean)
            }
        }
        budget.parsedSubcategoryPairs().forEach { (catName, _) ->
            val clean = catName.trim()
            if (clean.isNotEmpty()) add(clean)
        }
        val bName = budget.name.trim()
        if (bName.isNotEmpty()) {
            add(bName)
        }
    }.distinct()

    var matchedCat: CategoryEntity? = null
    for (candidate in candidateNames) {
        matchedCat = categoryCatalog.firstOrNull { cat ->
            FinancialIntegrityValidator.budgetNameOrCategoryMatches(cat.name, candidate) ||
                cat.name.equals(candidate, ignoreCase = true) ||
                cat.nameBn.equals(candidate, ignoreCase = true)
        }
        if (matchedCat != null) break
    }

    val resolvedIcon = matchedCat?.iconName?.takeIf { it.isNotBlank() && !it.equals("category", ignoreCase = true) }
        ?: budget.iconName.takeIf { it.isNotBlank() && !it.equals("category", ignoreCase = true) }
        ?: matchedCat?.iconName?.takeIf { it.isNotBlank() }
        ?: budget.iconName.ifBlank { "category" }

    val resolvedColor = matchedCat?.colorHex?.takeIf { it.isNotBlank() }
        ?: budget.colorHex.takeIf { it.isNotBlank() }
        ?: if (budget.isManual) "#7C3AED" else "#4F46E5"

    return resolvedIcon to resolvedColor
}

@Composable
private fun AssignedBudgetSheetRow(
    budget: BudgetEntity,
    categoryIconName: String,
    categoryColorHex: String,
    spent: Double,
    isChecked: Boolean,
    isAutoMatched: Boolean,
    currencySymbol: String,
    language: AppLanguage,
    isDark: Boolean,
    isRoyalIndigo: Boolean,
    cardBg: Color,
    neutralCardBorder: BorderStroke,
    onToggle: () -> Unit
) {
    val accent = try {
        val clean = if (categoryColorHex.startsWith("#")) categoryColorHex else "#$categoryColorHex"
        Color(android.graphics.Color.parseColor(clean))
    } catch (_: Exception) {
        IndigoAccent
    }
    val remaining = budget.monthlyLimit - spent
    val isBn = language == AppLanguage.BANGLA
    val subLine = if (remaining >= 0.0) {
        val remStr = CurrencyFormatter.format(remaining, currencySymbol, language = language)
        if (isBn) "$remStr বাকি" else "$remStr remaining"
    } else {
        val overStr = CurrencyFormatter.format(abs(remaining), currencySymbol, language = language)
        if (isBn) "$overStr বেশি" else "Over by $overStr"
    }

    val rowPrimary = MaterialTheme.colorScheme.primary
    val rowShape = RoundedCornerShape(CategorySelectionSheetStyle.ROW_CORNER_RADIUS)
    val rowColor = if (isChecked) {
        lerp(cardBg, rowPrimary, if (isDark) 0.16f else 0.08f)
    } else {
        cardBg
    }
    val rowBorder = if (isChecked) {
        BorderStroke(
            width = CategorySelectionSheetStyle.SELECTED_BORDER_WIDTH,
            color = rowPrimary.copy(alpha = if (isDark) 0.72f else 0.60f)
        )
    } else {
        neutralCardBorder
    }

    Surface(
        onClick = onToggle,
        shape = rowShape,
        color = rowColor,
        border = rowBorder,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .bentoCardDepth(
                shape = rowShape,
                isDarkTheme = isDark,
                elevation = 2.2.dp,
                accentColor = if (isChecked) rowPrimary else null,
                isRoyalIndigo = isRoyalIndigo
            )
            .testTag("assign_budget_row_${budget.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (isDark) 0.24f else 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = com.example.ui.components.getIconForName(categoryIconName.ifBlank { "category" }),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                val budgetTitle = budget.name.ifBlank { budget.categoryName }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = budgetTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = bilingualFontFamily(budgetTitle, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isAutoMatched) {
                        val autoBadge = com.example.ui.util.AppStrings.t("auto_matched_badge", language)
                        Surface(
                            shape = CircleShape,
                            color = HealthyEmerald.copy(alpha = if (isDark) 0.22f else 0.14f)
                        ) {
                            Text(
                                text = autoBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = bilingualFontFamily(autoBadge, OutfitFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = HealthyEmerald,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    } else if (budget.isManual) {
                        val manualAccent = MaterialTheme.colorScheme.secondary
                        val manualBadge = com.example.ui.util.AppStrings.t("manual_badge_short", language)
                        Surface(
                            shape = CircleShape,
                            color = manualAccent.copy(alpha = if (isDark) 0.24f else 0.14f)
                        ) {
                            Text(
                                text = manualBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = bilingualFontFamily(manualBadge, OutfitFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) lerp(manualAccent, Color.White, 0.34f) else manualAccent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = subLine,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = bilingualFontFamily(subLine, OutfitFontFamily),
                    color = if (remaining < 0.0) ExceededRose else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            androidx.compose.material3.Checkbox(
                checked = isChecked,
                onCheckedChange = { onToggle() },
                colors = androidx.compose.material3.CheckboxDefaults.colors(
                    checkedColor = rowPrimary,
                    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    checkmarkColor = Color.White
                )
            )
        }
    }
}

/**
 * Sleek "Additional Options" Bento section hosting the "Exclude from budgets" toggle
 * for one-off or non-budgeted expenses.
 */
@Composable
internal fun AdditionalOptionsBudgetToggleCard(
    excludeFromBudgets: Boolean,
    onToggleExclude: (Boolean) -> Unit,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isBn = language == AppLanguage.BANGLA

    val togglePrimary = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
    val shape = RoundedCornerShape(18.dp)
    val borderBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                if (excludeFromBudgets) togglePrimary.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.06f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.85f),
                if (excludeFromBudgets) togglePrimary.copy(alpha = 0.30f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("additional_options_section")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                tint = togglePrimary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isBn) "অতিরিক্ত বিকল্প" else "Additional Options",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
        }

        val toggleInteractionSource = remember { MutableInteractionSource() }
        val reducedMotion = rememberReducedMotionEnabled()
        val colorSpec = remember(reducedMotion) { CompactSwitchAnimationDefaults.colorSpec(reducedMotion) }
        val iconContainerColor by animateColorAsState(
            targetValue = if (excludeFromBudgets) {
                togglePrimary.copy(alpha = if (isDark) 0.25f else 0.13f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            },
            animationSpec = colorSpec,
            label = "exclude_budget_icon_bg"
        )
        val iconTintColor by animateColorAsState(
            targetValue = if (excludeFromBudgets) togglePrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = colorSpec,
            label = "exclude_budget_icon_tint"
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(surfaceColor, shape)
                .border(width = 1.dp, brush = borderBrush, shape = shape)
                .toggleable(
                    value = excludeFromBudgets,
                    role = Role.Switch,
                    interactionSource = toggleInteractionSource,
                    indication = ripple(),
                    onValueChange = onToggleExclude
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(iconContainerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = iconTintColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) "বাজেট থেকে বাদ দিন" else "Exclude from budgets",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Text(
                        text = if (isBn) {
                            "মাসিক ও ক্যাটাগরি বাজেট সীমায় গণনা হবে না"
                        } else {
                            "Don't count toward monthly & category limits"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        ),
                        maxLines = 2
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                CompactSwitch(
                    checked = excludeFromBudgets,
                    onCheckedChange = null,
                    interactionSource = toggleInteractionSource,
                    checkedThumbColor = Color.White,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("exclude_from_budgets_switch")
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
