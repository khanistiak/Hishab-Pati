package com.example.ui.screens.activity

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.AppLanguage
import com.example.data.model.TransactionType
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.CategoryIcon
import com.example.ui.components.pill3DActive
import com.example.ui.components.segmentedTrackBackground
import com.example.ui.components.segmentedTrackBorder
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.semanticExpenseButtonColor
import com.example.ui.theme.semanticIncomeButtonColor
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter

@Composable
fun BulkSelectionHeaderBar(
    selectedCount: Int,
    totalVisibleCount: Int,
    language: AppLanguage,
    onClearSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onBulkCategoryClick: () -> Unit,
    onBulkWalletClick: () -> Unit,
    onBulkDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val allSelected = totalVisibleCount > 0 && selectedCount >= totalVisibleCount
    val countText = AppStrings.toBanglaDigits(selectedCount, language)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("bulk_selection_contextual_bar")
    ) {
        // Row 1: Close, Selected count, Select All toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) Color(0xFF1E293B).copy(alpha = 0.8f) else Color.White.copy(alpha = 0.85f),
                    border = BentoCardDefaults.borderStroke(isDark),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .testTag("bulk_selection_close_btn"),
                    onClick = onClearSelection
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = AppStrings.t("cancel", language),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Text(
                    text = if (isBn) "${countText}টি নির্বাচিত" else "$selectedCount selected",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                onClick = onToggleSelectAll,
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.12f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .testTag("bulk_selection_select_all_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SelectAll,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (allSelected) {
                            AppStrings.t("deselect_all", language)
                        } else {
                            AppStrings.t("select_all", language)
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp
                        )
                    )
                }
            }
        }

        // Row 2: Bulk Action Pills (Category, Wallet, Delete)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BulkActionPill(
                label = AppStrings.t("bulk_category", language),
                icon = Icons.Default.Category,
                accentColor = MaterialTheme.colorScheme.primary,
                isDark = isDark,
                onClick = onBulkCategoryClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("bulk_action_category_btn")
            )
            BulkActionPill(
                label = AppStrings.t("bulk_wallet", language),
                icon = Icons.Default.AccountBalanceWallet,
                accentColor = MaterialTheme.colorScheme.secondary,
                isDark = isDark,
                onClick = onBulkWalletClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("bulk_action_wallet_btn")
            )
            BulkActionPill(
                label = AppStrings.t("delete", language),
                icon = Icons.Default.DeleteOutline,
                accentColor = ExpenseRed,
                isDark = isDark,
                onClick = onBulkDeleteClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("bulk_action_delete_btn")
            )
        }
    }
}

@Composable
private fun BulkActionPill(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = accentColor.copy(alpha = if (isDark) 0.18f else 0.10f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (isDark) 0.34f else 0.22f)),
        modifier = modifier.heightIn(min = 44.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    fontSize = 12.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SelectionCheckBadge(
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (isSelected) primary else Color.Transparent)
            .border(
                width = if (isSelected) 0.dp else 1.75.dp,
                color = if (isSelected) primary else outline,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun BulkDeleteConfirmDialog(
    selectedCount: Int,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val isBn = language == AppLanguage.BANGLA
    val countText = AppStrings.toBanglaDigits(selectedCount, language)

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("bulk_delete_confirm_dialog"),
        title = {
            Text(
                text = if (isBn) "${countText}টি লেনদেন মুছবেন?" else "Delete $selectedCount ${if (selectedCount == 1) "Transaction" else "Transactions"}?",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = if (isBn) {
                    "আপনি কি নিশ্চিত যে নির্বাচিত ${countText}টি লেনদেন স্থায়ীভাবে মুছে ফেলবেন? অ্যাকাউন্ট ব্যালেন্স স্বয়ংক্রিয়ভাবে সমন্বয় করা হবে।"
                } else {
                    "Are you sure you want to permanently delete $selectedCount selected ${if (selectedCount == 1) "transaction" else "transactions"}? Account balances will be reverted automatically."
                }
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("bulk_delete_confirm_button")
            ) {
                Text(
                    text = AppStrings.t("delete", language),
                    color = ExpenseRed,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("bulk_delete_cancel_button")
            ) {
                Text(AppStrings.t("cancel", language))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkCategoryPickerSheet(
    selectedTransactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSelectCategory: (String) -> Unit
) {
    val isBn = language == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val defaultIncomeTab = remember(selectedTransactions) {
        val incCount = selectedTransactions.count { it.type == TransactionType.INCOME }
        val expCount = selectedTransactions.count { it.type == TransactionType.EXPENSE }
        incCount > expCount
    }
    var showIncomeCategories by remember(defaultIncomeTab) { mutableStateOf(defaultIncomeTab) }

    val filteredCategories = remember(categories, showIncomeCategories) {
        categories
            .filter { it.isActive && !it.isTransfer && it.isIncome == showIncomeCategories }
            .sortedBy { it.sortOrder }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("bulk_category_picker_sheet")
        ) {
            Text(
                text = AppStrings.t("bulk_change_category_title", language),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            val countText = AppStrings.toBanglaDigits(selectedTransactions.size, language)
            Text(
                text = if (isBn) {
                    "নির্বাচিত ${countText}টি লেনদেনের জন্য নতুন ক্যাটাগরি বেছে নিন"
                } else {
                    "Choose a new category for $countText selected ${if (selectedTransactions.size == 1) "transaction" else "transactions"}"
                },
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Expense / Income 3D sliding tab toggle
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .background(segmentedTrackBackground(isDark), RoundedCornerShape(15.dp))
                    .border(1.dp, segmentedTrackBorder(isDark), RoundedCornerShape(15.dp))
                    .padding(4.dp)
            ) {
                val tabWidth = maxWidth / 2f
                val indicatorOffsetX by animateDpAsState(
                    targetValue = if (showIncomeCategories) tabWidth else 0.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "bulk_cat_type_pill_offset"
                )
                val activePillColor by animateColorAsState(
                    targetValue = if (showIncomeCategories) {
                        semanticIncomeButtonColor(isDark)
                    } else {
                        semanticExpenseButtonColor(isDark)
                    },
                    animationSpec = tween(durationMillis = 220),
                    label = "bulk_cat_type_pill_color"
                )

                Box(
                    modifier = Modifier
                        .offset { IntOffset(indicatorOffsetX.roundToPx(), 0) }
                        .width(tabWidth)
                        .fillMaxHeight()
                        .pill3DActive(
                            baseColor = activePillColor,
                            cornerRadius = 11.dp,
                            isDark = isDark
                        )
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    listOf(
                        false to AppStrings.t("expenses", language),
                        true to AppStrings.t("income", language)
                    ).forEach { (isIncomeTab, label) ->
                        val active = showIncomeCategories == isIncomeTab
                        val textColor by animateColorAsState(
                            targetValue = if (active) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                            animationSpec = tween(durationMillis = 200),
                            label = "bulk_cat_tab_text_$isIncomeTab"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(11.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { showIncomeCategories = isIncomeTab },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = textColor
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filteredCategories, key = { it.id }) { cat ->
                    Surface(
                        onClick = { onSelectCategory(cat.name) },
                        shape = RoundedCornerShape(14.dp),
                        color = BentoCardDefaults.containerColor(isDark),
                        border = BentoCardDefaults.borderStroke(isDark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bulk_cat_option_${cat.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CategoryIcon(
                                iconName = cat.iconName,
                                colorHex = cat.colorHex,
                                size = 34.dp
                            )
                            Text(
                                text = cat.getDisplayName(language),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkWalletPickerSheet(
    selectedCount: Int,
    accounts: List<AccountEntity>,
    currencySymbol: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSelectWallet: (String) -> Unit
) {
    val isBn = language == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val visibleAccounts = remember(accounts) { accounts.filter { !it.isHidden }.ifEmpty { accounts } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("bulk_wallet_picker_sheet")
        ) {
            Text(
                text = AppStrings.t("bulk_change_wallet_title", language),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            val countText = AppStrings.toBanglaDigits(selectedCount, language)
            Text(
                text = if (isBn) {
                    "নির্বাচিত ${countText}টি লেনদেন নতুন ওয়ালেটে স্থানান্তর করুন (ব্যালেন্স স্বয়ংক্রিয়ভাবে আপডেট হবে)"
                } else {
                    "Move $countText selected ${if (selectedCount == 1) "transaction" else "transactions"} to another wallet (balances update automatically)"
                },
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(visibleAccounts, key = { it.id }) { acc ->
                    Surface(
                        onClick = { onSelectWallet(acc.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = BentoCardDefaults.containerColor(isDark),
                        border = BentoCardDefaults.borderStroke(isDark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bulk_wallet_option_${acc.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.12f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = acc.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = acc.type.name.replace('_', ' ').lowercase()
                                            .replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Text(
                                text = CurrencyFormatter.format(acc.balance, currencySymbol, language = language),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
