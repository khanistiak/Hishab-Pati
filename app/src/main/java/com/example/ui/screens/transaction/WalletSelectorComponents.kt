package com.example.ui.screens.transaction

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.AccountEntity
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.CategoryIcon
import com.example.ui.components.bentoCardDepth
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LocalThemeColorOption
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.isRoyalIndigoSignature
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.CurrencyFormatter

/**
 * Horizontally scrollable Wallet/Account selector row with "View Wallet" action.
 */
@Composable
fun WalletRowSelector(
    label: String,
    selectedAccountId: String,
    accounts: List<AccountEntity>,
    currencySymbol: String,
    onSelectAccount: (AccountEntity) -> Unit,
    onViewAllWallets: () -> Unit,
    modifier: Modifier = Modifier,
    excludedAccountId: String? = null,
    testTagPrefix: String = "wallet",
    labelFontSize: TextUnit = 14.sp,
    headerGap: Dp = 4.dp,
    cardWidth: Dp = 148.dp,
    cardMinHeight: Dp = 90.dp,
    iconSize: Dp = 30.dp,
    checkBadgeSize: Dp = 18.dp,
    cardHorizontalPadding: Dp = 11.dp,
    cardVerticalPadding: Dp = 8.dp,
    nameFontSize: TextUnit = 13.sp,
    balanceFontSize: TextUnit = 12.sp
) {
    Column(modifier = modifier.fillMaxWidth()) {
        // Header: Label + "View Wallet" Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                    fontWeight = FontWeight.Bold,
                    fontSize = labelFontSize,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )

            // "View Wallet" Action Button
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onViewAllWallets)
                    .testTag("${testTagPrefix}_view_wallet_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    val viewWalletLabel = if (CurrencyFormatter.currentLanguage == com.example.data.model.AppLanguage.BANGLA) "ওয়ালেট দেখুন" else "View Wallet"
                    Text(
                        text = viewWalletLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = bilingualFontFamily(viewWalletLabel, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 11.5.sp
                        )
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(9.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(headerGap))

        val activeAccounts = accounts.filter { !it.isHidden }

        if (activeAccounts.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val emptyWalletsText = if (CurrencyFormatter.currentLanguage == com.example.data.model.AppLanguage.BANGLA) "কোন সক্রিয় ওয়ালেট নেই। প্রথমে একটি ওয়ালেট তৈরি করুন।" else "No wallets available. Create a wallet first."
                    Text(
                        text = emptyWalletsText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = bilingualFontFamily(emptyWalletsText, OutfitFontFamily)
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            // Horizontal swipeable row
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
            ) {
                items(activeAccounts, key = { it.id }) { acc ->
                    val isSelected = acc.id == selectedAccountId
                    val isExcluded = excludedAccountId != null && acc.id == excludedAccountId

                    WalletCardItem(
                        account = acc,
                        currencySymbol = currencySymbol,
                        isSelected = isSelected,
                        isExcluded = isExcluded,
                        onClick = {
                            if (!isExcluded) {
                                onSelectAccount(acc)
                            }
                        },
                        testTag = "${testTagPrefix}_item_${acc.id}",
                        cardWidth = cardWidth,
                        cardMinHeight = cardMinHeight,
                        iconSize = iconSize,
                        checkBadgeSize = checkBadgeSize,
                        horizontalPadding = cardHorizontalPadding,
                        verticalPadding = cardVerticalPadding,
                        nameFontSize = nameFontSize,
                        balanceFontSize = balanceFontSize
                    )
                }
            }
        }
    }
}

/**
 * Individual wallet card in the horizontal swipeable row.
 */
@Composable
private fun WalletCardItem(
    account: AccountEntity,
    currencySymbol: String,
    isSelected: Boolean,
    isExcluded: Boolean,
    onClick: () -> Unit,
    testTag: String,
    cardWidth: Dp,
    cardMinHeight: Dp,
    iconSize: Dp,
    checkBadgeSize: Dp,
    horizontalPadding: Dp,
    verticalPadding: Dp,
    nameFontSize: TextUnit,
    balanceFontSize: TextUnit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val walletColor = try {
        Color(android.graphics.Color.parseColor(account.colorHex))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.primary
    }
    val baseCardSurface = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        Color.White.copy(alpha = 0.94f)
    }
    val cardColor = when {
        isSelected -> lerp(baseCardSurface, walletColor, if (isDark) 0.22f else 0.12f)
        isExcluded -> baseCardSurface.copy(alpha = if (isDark) 0.52f else 0.60f)
        else -> baseCardSurface
    }

    val borderStroke = when {
        isSelected -> BorderStroke(
            width = 1.15.dp,
            color = walletColor.copy(alpha = if (isDark) 0.72f else 0.62f)
        )
        isExcluded -> BorderStroke(
            width = 0.85.dp,
            color = walletColor.copy(alpha = if (isDark) 0.16f else 0.14f)
        )
        else -> BorderStroke(
            width = 1.dp,
            color = walletColor.copy(alpha = if (isDark) 0.34f else 0.28f)
        )
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardColor,
        border = borderStroke,
        shadowElevation = 0.dp,
        modifier = Modifier
            .width(cardWidth)
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = !isExcluded, onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = cardMinHeight)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                com.example.ui.screens.accounts.HishabPatiMiniAccountCard(
                    account = account,
                    currencySymbol = currencySymbol,
                    width = (iconSize * 1.48f).coerceIn(40.dp, 46.dp),
                    height = (iconSize * 0.98f).coerceIn(27.dp, 31.dp),
                    cornerRadius = 6.dp
                )

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(checkBadgeSize)
                            .clip(CircleShape)
                            .background(walletColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = Color.White,
                            modifier = Modifier.size((checkBadgeSize * 0.60f).coerceIn(10.dp, 13.dp))
                        )
                    }
                } else if (isExcluded) {
                    val sourceLabel = if (CurrencyFormatter.currentLanguage == com.example.data.model.AppLanguage.BANGLA) "উৎস" else "Source"
                    Text(
                        text = sourceLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = bilingualFontFamily(sourceLabel, OutfitFontFamily),
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (cardMinHeight <= 78.dp) 3.dp else 5.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = account.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = bilingualFontFamily(account.name, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        fontSize = nameFontSize,
                        color = if (isExcluded) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(if (cardMinHeight <= 78.dp) 1.dp else 2.dp))

                val formattedBalance = CurrencyFormatter.format(account.balance, currencySymbol)
                Text(
                    text = formattedBalance,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = bilingualFontFamily(formattedBalance, OutfitFontFamily),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = balanceFontSize,
                        color = when {
                            isExcluded -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            account.balance >= 0 -> IncomeGreen
                            else -> ExpenseRed
                        }
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Clean, modern bottom sheet for viewing and selecting from all available wallets,
 * styled consistently with the Edit Budget category picker.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletSelectionBottomSheet(
    title: String = "Select Wallet",
    selectedAccountId: String,
    accounts: List<AccountEntity>,
    currencySymbol: String,
    onSelectAccount: (AccountEntity) -> Unit,
    onDismiss: () -> Unit,
    excludedAccountId: String? = null,
    onAddAccount: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeAccounts = accounts.filter { !it.isHidden }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val themeColor = LocalThemeColorOption.current
    val isRoyalIndigo = themeColor.isRoyalIndigoSignature()
    val themePrimary = MaterialTheme.colorScheme.primary
    val (sheetBaseColor, sheetBgBrush) = rememberTransactionSheetThemeSurface(isDark)

    val neutralCardBg = remember(isDark, themePrimary, isRoyalIndigo, themeColor) {
        BentoCardDefaults.containerColor(isDark, themePrimary, isRoyalIndigo)
    }
    val neutralCardBorder = remember(isDark, themePrimary, isRoyalIndigo, themeColor) {
        BentoCardDefaults.borderStroke(isDark, themePrimary, isRoyalIndigo)
    }

    val textPrimary = if (isDark) CategorySelectionSheetStyle.DARK_TEXT_PRIMARY else CategorySelectionSheetStyle.LIGHT_TEXT_PRIMARY
    val textSecondary = if (isDark) CategorySelectionSheetStyle.DARK_TEXT_SECONDARY else CategorySelectionSheetStyle.LIGHT_TEXT_SECONDARY
    val incomeSemantic = semanticIncomeColor(isDark)
    val expenseSemantic = semanticExpenseColor(isDark)
    val selectedCardBg = lerp(neutralCardBg, themePrimary, if (isDark) 0.16f else 0.08f)
    val selectedBorderColor = themePrimary.copy(alpha = if (isDark) 0.72f else 0.62f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(
            topStart = CategorySelectionSheetStyle.SHEET_CORNER_RADIUS,
            topEnd = CategorySelectionSheetStyle.SHEET_CORNER_RADIUS
        ),
        containerColor = sheetBaseColor,
        dragHandle = null
    ) {
        DisableSheetForceDark()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .background(sheetBgBrush)
                .navigationBarsPadding()
                .testTag("wallet_selection_sheet")
        ) {
            UnifiedTransactionSheetDragHandle(isDark = isDark)

            // Header Row: Title & Subtitle + High-Contrast Circular Plus (+) and Close (×) Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = bilingualFontFamily(title, OutfitFontFamily),
                        color = textPrimary
                    )
                    val subtitleText = if (CurrencyFormatter.currentLanguage == com.example.data.model.AppLanguage.BANGLA)
                        "এই লেনদেনের জন্য একটি অ্যাকাউন্ট নির্বাচন করুন"
                    else
                        "Choose an account for this transaction"
                    Text(
                        text = subtitleText,
                        fontSize = 12.sp,
                        fontFamily = bilingualFontFamily(subtitleText, OutfitFontFamily),
                        color = textSecondary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onAddAccount != null) {
                        SheetHeaderCircleActionButton(
                            onClick = onAddAccount,
                            icon = CategorySelectionSheetStyle.HighContrastPlusIcon,
                            contentDescription = "Add Account",
                            isDark = isDark,
                            testTag = "btn_add_wallet_account"
                        )
                    }

                    SheetHeaderCircleActionButton(
                        onClick = onDismiss,
                        icon = CategorySelectionSheetStyle.HighContrastCloseIcon,
                        contentDescription = "Close",
                        isDark = isDark,
                        testTag = "btn_close_wallet_sheet"
                    )
                }
            }

            if (activeAccounts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val emptyText = if (CurrencyFormatter.currentLanguage == com.example.data.model.AppLanguage.BANGLA)
                        "কোন সক্রিয় ওয়ালেট নেই"
                    else
                        "No wallets available"
                    Text(
                        text = emptyText,
                        fontSize = 14.sp,
                        fontFamily = bilingualFontFamily(emptyText, OutfitFontFamily),
                        color = textSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("wallet_selection_lazy_column"),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp)
                ) {
                    items(activeAccounts, key = { it.id }) { acc ->
                        val isSelected = acc.id == selectedAccountId
                        val isExcluded = excludedAccountId != null && acc.id == excludedAccountId
                        val rowShape = RoundedCornerShape(CategorySelectionSheetStyle.ROW_CORNER_RADIUS)

                        Surface(
                            onClick = {
                                if (!isExcluded) {
                                    onSelectAccount(acc)
                                    onDismiss()
                                }
                            },
                            enabled = !isExcluded,
                            shape = rowShape,
                            color = when {
                                isExcluded -> neutralCardBg.copy(alpha = if (isDark) 0.55f else 0.65f)
                                isSelected -> selectedCardBg
                                else -> neutralCardBg
                            },
                            border = when {
                                isExcluded -> BorderStroke(1.dp, textSecondary.copy(alpha = 0.20f))
                                isSelected -> BorderStroke(CategorySelectionSheetStyle.SELECTED_BORDER_WIDTH, selectedBorderColor)
                                else -> neutralCardBorder
                            },
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (!isExcluded) {
                                        Modifier.bentoCardDepth(
                                            shape = rowShape,
                                            isDarkTheme = isDark,
                                            elevation = 2.2.dp,
                                            accentColor = if (isSelected) themePrimary else null,
                                            isRoyalIndigo = isRoyalIndigo
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("wallet_sheet_item_${acc.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                com.example.ui.screens.accounts.HishabPatiMiniAccountCard(
                                    account = acc,
                                    currencySymbol = currencySymbol,
                                    width = 48.dp,
                                    height = 32.dp,
                                    cornerRadius = 7.dp
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = acc.name,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        fontFamily = bilingualFontFamily(acc.name, OutfitFontFamily),
                                        color = if (isExcluded) textSecondary.copy(alpha = 0.6f) else textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    val institutionText = when {
                                        isExcluded -> if (CurrencyFormatter.currentLanguage == com.example.data.model.AppLanguage.BANGLA)
                                            "উৎস ওয়ালেট হিসেবে নির্বাচিত"
                                        else
                                            "Selected as source wallet"
                                        acc.institution.isNotBlank() -> acc.institution
                                        else -> acc.type.name
                                    }

                                    Text(
                                        text = institutionText,
                                        fontSize = 12.sp,
                                        fontFamily = bilingualFontFamily(institutionText, OutfitFontFamily),
                                        color = if (isExcluded) expenseSemantic else textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    val balanceStr = CurrencyFormatter.format(acc.balance, currencySymbol)
                                    Text(
                                        text = balanceStr,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        fontFamily = bilingualFontFamily(balanceStr, OutfitFontFamily),
                                        color = when {
                                            isExcluded -> textSecondary.copy(alpha = 0.6f)
                                            acc.balance >= 0 -> incomeSemantic
                                            else -> expenseSemantic
                                        }
                                    )

                                    if (isSelected) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(themePrimary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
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
    }
}
