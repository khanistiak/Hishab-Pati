package com.example.ui.screens.plan

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.DebtEntity
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.DebtType
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.bentoCardDepth
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.screens.home.resolveAccountCardColor
import com.example.data.model.ThemeColorOption
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeColorOption
import com.example.ui.theme.ambientPalette
import com.example.ui.theme.isRoyalIndigoSignature
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import kotlin.math.abs

private val RoyalIndigo = Color(0xFF3B38F5)
private val RoyalIndigoLight = Color(0xFF818CF8)
private val CoralAmberLight = Color(0xFFD9480F)
private val CoralAmberDark = Color(0xFFFB923C)

private fun Modifier.upcomingBillsAmbientBackground(
    isDark: Boolean,
    themeColor: ThemeColorOption
): Modifier = this.drawBehind {
    val isRoyalIndigo = themeColor.isRoyalIndigoSignature()
    val palette = themeColor.ambientPalette()
    val primary = Color(themeColor.primaryHex)
    val secondary = Color(themeColor.secondaryHex)

    val baseGradient = if (isDark) {
        if (isRoyalIndigo) {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF090D16),
                    Color(0xFF111827),
                    Color(0xFF0B132B)
                )
            )
        } else {
            Brush.verticalGradient(colors = palette.darkGradientStops)
        }
    } else if (isRoyalIndigo) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFE0E7FF), // Soft lavender / royal indigo tint
                Color(0xFFFCE7F3), // Soft pastel rose-pink blend
                Color(0xFFEFF6FF), // Cool airy sky tint
                Color(0xFFF8FAFC)  // Clean soft light surface
            )
        )
    } else {
        Brush.verticalGradient(colors = palette.lightAuroraStops)
    }
    drawRect(brush = baseGradient)

    if (isDark) {
        if (isRoyalIndigo) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF4F46E5).copy(alpha = 0.16f),
                        Color(0xFF3730A3).copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.12f, size.height * 0.08f),
                    radius = size.width * 0.75f
                ),
                radius = size.width * 0.75f,
                center = Offset(size.width * 0.12f, size.height * 0.08f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF818CF8).copy(alpha = 0.10f),
                        Color(0xFF38BDF8).copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.22f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.88f, size.height * 0.22f)
            )
        } else {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.18f),
                        primary.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.12f, size.height * 0.08f),
                    radius = size.width * 0.75f
                ),
                radius = size.width * 0.75f,
                center = Offset(size.width * 0.12f, size.height * 0.08f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondary.copy(alpha = 0.12f),
                        primary.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.22f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.88f, size.height * 0.22f)
            )
        }
    } else if (isRoyalIndigo) {
        // Top-right soft pastel rose-pink glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFF43F5E).copy(alpha = 0.13f),
                    Color(0xFFFB7185).copy(alpha = 0.08f),
                    Color(0xFFFBCFE8).copy(alpha = 0.04f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.90f, size.height * 0.06f),
                radius = size.width * 0.68f
            ),
            radius = size.width * 0.68f,
            center = Offset(size.width * 0.90f, size.height * 0.06f)
        )
        // Top-left soft pastel lavender / Royal Indigo glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF4F46E5).copy(alpha = 0.14f),
                    Color(0xFF6366F1).copy(alpha = 0.08f),
                    Color(0xFFE0E7FF).copy(alpha = 0.04f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.10f, size.height * 0.09f),
                radius = size.width * 0.78f
            ),
            radius = size.width * 0.78f,
            center = Offset(size.width * 0.10f, size.height * 0.09f)
        )
        // Mid-canvas cool sky & lavender ambient wash
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF818CF8).copy(alpha = 0.07f),
                    Color(0xFF38BDF8).copy(alpha = 0.04f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.50f, size.height * 0.45f),
                radius = size.width * 0.80f
            ),
            radius = size.width * 0.80f,
            center = Offset(size.width * 0.50f, size.height * 0.45f)
        )
    } else {
        val rightBloom = palette.lightTopRightBloom
        val leftBloom = palette.lightTopLeftBloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    rightBloom[0].copy(alpha = 0.13f),
                    rightBloom[1].copy(alpha = 0.08f),
                    rightBloom[2].copy(alpha = 0.04f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.90f, size.height * 0.06f),
                radius = size.width * 0.68f
            ),
            radius = size.width * 0.68f,
            center = Offset(size.width * 0.90f, size.height * 0.06f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    leftBloom[0].copy(alpha = 0.14f),
                    leftBloom[1].copy(alpha = 0.08f),
                    leftBloom[2].copy(alpha = 0.04f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.10f, size.height * 0.09f),
                radius = size.width * 0.78f
            ),
            radius = size.width * 0.78f,
            center = Offset(size.width * 0.10f, size.height * 0.09f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primary.copy(alpha = 0.06f),
                    secondary.copy(alpha = 0.035f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.50f, size.height * 0.45f),
                radius = size.width * 0.80f
            ),
            radius = size.width * 0.80f,
            center = Offset(size.width * 0.50f, size.height * 0.45f)
        )
    }
}

@Composable
private fun UpcomingBillFrostedCard(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = BentoCardDefaults.CornerRadius,
    elevation: Dp = 5.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val themeColor = LocalThemeColorOption.current
    val isRoyalIndigo = themeColor.isRoyalIndigoSignature()
    val primaryColor = MaterialTheme.colorScheme.primary
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val surfaceBrush = remember(isDark, isRoyalIndigo, primaryColor, themeColor) {
        if (isDark) {
            if (isRoyalIndigo) {
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1E293B).copy(alpha = 0.92f),
                        Color(0xFF172033).copy(alpha = 0.88f)
                    )
                )
            } else {
                val top = lerp(Color(0xFF161B22), primaryColor, 0.09f)
                val bottom = lerp(Color(0xFF12171D), primaryColor, 0.06f)
                Brush.verticalGradient(
                    colors = listOf(
                        top.copy(alpha = 0.92f),
                        bottom.copy(alpha = 0.88f)
                    )
                )
            }
        } else {
            if (isRoyalIndigo) {
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.93f),
                        Color(0xFFFDFEFF).copy(alpha = 0.87f)
                    )
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.94f),
                        lerp(Color.White, primaryColor, 0.025f).copy(alpha = 0.89f)
                    )
                )
            }
        }
    }
    val borderBrush = remember(isDark, isRoyalIndigo, primaryColor, themeColor) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.24f),
                    if (isRoyalIndigo) Color(0x38818CF8) else primaryColor.copy(alpha = 0.22f),
                    Color.Black.copy(alpha = 0.30f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.98f),
                    if (isRoyalIndigo) Color(0x2E6366F1) else primaryColor.copy(alpha = 0.18f),
                    Color(0x240F172A)
                )
            )
        }
    }

    val baseModifier = modifier
        .bentoCardDepth(
            shape = shape,
            isDarkTheme = isDark,
            elevation = elevation
        )
        .background(brush = surfaceBrush, shape = shape)
        .border(width = 1.dp, brush = borderBrush, shape = shape)

    val interactiveModifier = if (onClick != null) {
        baseModifier.clickable(onClick = onClick)
    } else {
        baseModifier
    }

    Box(modifier = interactiveModifier) {
        content()
    }
}

@Composable
fun UpcomingBillsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    BackHandler { runCatching { onBack() } }

    val accounts by viewModel.accounts.collectAsState(initial = emptyList())
    val debts by viewModel.debts.collectAsState(initial = emptyList())
    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val currencySymbol = settings?.currencySymbol?.takeIf { it.isNotBlank() } ?: "৳"
    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBn = language == AppLanguage.BANGLA
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val themeColor = LocalThemeColorOption.current
    val isRoyalIndigo = themeColor.isRoyalIndigoSignature()
    val remindersActive = extendedSettings.notificationsEnabled &&
        (extendedSettings.creditPaymentDueReminderEnabled || extendedSettings.borrowLendingAlertsEnabled)

    val primaryThemeColor = MaterialTheme.colorScheme.primary
    val indigoAccent = if (isRoyalIndigo) {
        if (isDark) RoyalIndigoLight else RoyalIndigo
    } else {
        if (isDark) lerp(primaryThemeColor, Color.White, 0.25f) else primaryThemeColor
    }
    val borrowedAccent = if (isDark) CoralAmberDark else CoralAmberLight

    val scrollState = rememberLazyListState()
    val glassLayout = rememberScrollAwareGlassLayout(
        listState = scrollState,
        defaultHeaderHeight = 64.dp,
        extraTopGap = 6.dp,
        bottomNavClearance = 28.dp
    )

    // Filter credit cards with bills / dues safely
    val creditCardBills = remember(accounts, language, isBn) {
        runCatching {
            accounts.filter { cc ->
                !cc.isHidden &&
                    cc.type == AccountType.CREDIT_CARD &&
                    (cc.paymentDueDate.isNotBlank() || cc.balance < 0.0 || cc.minPayment > 0.0)
            }.map { cc ->
                val rawOutstanding = com.example.data.repository.CardLedgerHelper.computeCreditCardOutstanding(cc.balance)
                val safeOutstanding = if (rawOutstanding.isFinite() && rawOutstanding > 0.0) rawOutstanding else 0.0
                val rawDue = cc.paymentDueDate.trim()
                val dueLabel = if (rawDue.isNotBlank()) {
                    DateFormatter.localizeText(rawDue, language)
                } else {
                    if (isBn) "পরিশোধযোগ্য" else "Due soon"
                }
                Triple(cc, safeOutstanding, dueLabel)
            }
        }.getOrDefault(emptyList())
    }

    // Filter active borrowed debts (to pay) safely
    val borrowedDebts = remember(debts, language, isBn) {
        runCatching {
            debts.filter { it.type == DebtType.BORROWED && !it.isSettled && it.amount > 0.0 }
                .map { debt ->
                    val rawRemaining = runCatching { calculateDebtRemaining(debt) }.getOrDefault(0.0)
                    val safeRemaining = if (rawRemaining.isFinite() && rawRemaining > 0.0) rawRemaining else 0.0
                    val dueStr = debt.resolvedDueDateStr(language)
                    val dueLabel = dueStr.ifBlank {
                        if (isBn) "নির্ধারিত তারিখ নেই" else "No due date"
                    }
                    Triple(debt, safeRemaining, dueLabel)
                }
        }.getOrDefault(emptyList())
    }

    val totalCcAmount = remember(creditCardBills) {
        creditCardBills.sumOf { it.second }.takeIf { it.isFinite() } ?: 0.0
    }
    val totalDebtAmount = remember(borrowedDebts) {
        borrowedDebts.sumOf { it.second }.takeIf { it.isFinite() } ?: 0.0
    }
    val grandTotal = remember(totalCcAmount, totalDebtAmount) {
        (totalCcAmount + totalDebtAmount).takeIf { it.isFinite() } ?: 0.0
    }
    val activeItemsCount = remember(creditCardBills, borrowedDebts) {
        creditCardBills.count { it.second > 0.0 } + borrowedDebts.count { it.second > 0.0 }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .upcomingBillsAmbientBackground(isDark = isDark, themeColor = themeColor)
            .testTag("upcoming_bills_screen")
    ) {
        LazyColumn(
            state = scrollState,
            modifier = Modifier
                .fillMaxSize()
                .recordFrostedBackdrop(
                    glassLayout.backdropState,
                    scrollState,
                    glassLayout.contentGraphicsLayer
                )
                .testTag("upcoming_bills_list"),
            contentPadding = PaddingValues(
                top = glassLayout.contentPadding.calculateTopPadding() + 4.dp,
                bottom = maxOf(glassLayout.contentPadding.calculateBottomPadding(), 32.dp)
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Hero Summary Bento Card ("Total Upcoming Payable")
            item(key = "summary_bento") {
                TotalUpcomingPayableCard(
                    grandTotal = grandTotal,
                    totalCcAmount = totalCcAmount,
                    totalDebtAmount = totalDebtAmount,
                    activeCount = activeItemsCount,
                    currencySymbol = currencySymbol,
                    language = language,
                    isBn = isBn,
                    isDark = isDark,
                    indigoAccent = indigoAccent,
                    borrowedAccent = borrowedAccent,
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }

            // 2. Section 1 — Upcoming Credit Card Bills
            item(key = "section_cc_header") {
                BillSectionHeader(
                    title = if (isBn) "আসন্ন ক্রেডিট কার্ড বিল" else "Upcoming Credit Card Bills",
                    badgeText = "${creditCardBills.size}",
                    isDark = isDark,
                    indigoAccent = indigoAccent,
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 6.dp)
                )
            }

            if (creditCardBills.isEmpty()) {
                item(key = "cc_empty") {
                    EmptyBillsCard(
                        icon = Icons.Default.CreditCard,
                        message = if (isBn) "কোনো আসন্ন ক্রেডিট কার্ড বিল নেই" else "No upcoming credit card bills",
                        isDark = isDark,
                        indigoAccent = indigoAccent,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )
                }
            } else {
                itemsIndexed(
                    items = creditCardBills,
                    key = { index, (cc, _, _) -> "cc_${index}_${cc.id.trim().ifBlank { "noid" }}" }
                ) { _, (cc, amount, dueText) ->
                    CreditCardBillItemCard(
                        account = cc,
                        amount = amount,
                        dueText = dueText,
                        currencySymbol = currencySymbol,
                        language = language,
                        isBn = isBn,
                        isDark = isDark,
                        indigoAccent = indigoAccent,
                        onClick = {
                            runCatching {
                                if (cc.id.isNotBlank()) {
                                    viewModel.openAccountDetail(cc.id)
                                }
                            }
                        },
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )
                }
            }

            // 3. Section 2 — Borrowed (To Pay)
            item(key = "section_borrowed_header") {
                BillSectionHeader(
                    title = if (isBn) "ধার নেওয়া (পরিশোধযোগ্য)" else "Borrowed (To Pay)",
                    actionLabel = if (isBn) "পরিচালনা" else "Manage",
                    onActionClick = {
                        runCatching { viewModel.openSubScreen(SubScreen.MANAGE_DEBTS) }
                    },
                    isDark = isDark,
                    indigoAccent = indigoAccent,
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp)
                )
            }

            if (borrowedDebts.isEmpty()) {
                item(key = "borrowed_empty") {
                    EmptyBillsCard(
                        icon = Icons.Default.Person,
                        message = if (isBn) "কোনো পরিশোধযোগ্য ঋণ নেই" else "No active borrowed dues",
                        isDark = isDark,
                        indigoAccent = indigoAccent,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )
                }
            } else {
                itemsIndexed(
                    items = borrowedDebts,
                    key = { index, (debt, _, _) -> "debt_${index}_${debt.id.trim().ifBlank { "noid" }}" }
                ) { _, (debt, remaining, dueText) ->
                    BorrowedDueItemCard(
                        debt = debt,
                        remaining = remaining,
                        dueText = dueText,
                        currencySymbol = currencySymbol,
                        language = language,
                        isBn = isBn,
                        isDark = isDark,
                        indigoAccent = indigoAccent,
                        borrowedAccent = borrowedAccent,
                        onClick = {
                            runCatching { viewModel.openSubScreen(SubScreen.MANAGE_DEBTS) }
                        },
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )
                }
            }
        }

        // Fixed Frosted Top Header
        ScrollAwareFixedHeader(
            layoutState = glassLayout,
            testTag = "upcoming_bills_fixed_header"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) {
                        Color(0xFF1E293B).copy(alpha = 0.88f)
                    } else {
                        Color.White.copy(alpha = 0.90f)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isDark) Color(0x33FFFFFF) else Color(0xFFE2E8F0)
                    ),
                    shadowElevation = if (isDark) 0.dp else 2.dp,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("upcoming_bills_back_button"),
                    onClick = { runCatching { onBack() } }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isBn) "পেছনে যান" else "Back",
                            tint = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) "আসন্ন বিলসমূহ" else "Upcoming Bills",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp,
                            color = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isBn) "ক্রেডিট কার্ড ও ধার নেওয়া" else "Credit Cards & Borrowed",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (remindersActive) {
                        (if (isRoyalIndigo) RoyalIndigo else primaryThemeColor).copy(alpha = if (isDark) 0.24f else 0.10f)
                    } else {
                        if (isDark) Color(0xFF1E293B).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.90f)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (remindersActive) {
                            indigoAccent.copy(alpha = if (isDark) 0.36f else 0.22f)
                        } else {
                            if (isDark) Color(0x33FFFFFF) else Color(0xFFE2E8F0)
                        }
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            runCatching { viewModel.openSubScreen(SubScreen.NOTIFICATION_MANAGER) }
                        }
                        .testTag("upcoming_bills_reminders_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (remindersActive) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                            contentDescription = if (isBn) "রিমাইন্ডার" else "Reminders",
                            tint = if (remindersActive) indigoAccent else (if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isBn) "রিমাইন্ডার" else "Reminders",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (remindersActive) indigoAccent else (if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569))
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoFitSingleLineCurrencyText(
    text: String,
    baseFontSize: TextUnit,
    minFontSize: TextUnit,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null
) {
    var currentFontSize by remember(text, baseFontSize) { mutableStateOf(baseFontSize) }
    Text(
        text = text,
        modifier = modifier,
        color = color,
        textAlign = textAlign,
        style = style.copy(
            fontSize = currentFontSize,
            lineHeight = (currentFontSize.value * 1.18f).sp
        ),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        onTextLayout = { layoutResult ->
            if (layoutResult.hasVisualOverflow && currentFontSize.value > minFontSize.value) {
                val nextSize = (currentFontSize.value - 0.75f).coerceAtLeast(minFontSize.value)
                if (nextSize < currentFontSize.value) {
                    currentFontSize = nextSize.sp
                }
            }
        }
    )
}

@Composable
private fun TotalUpcomingPayableCard(
    grandTotal: Double,
    totalCcAmount: Double,
    totalDebtAmount: Double,
    activeCount: Int,
    currencySymbol: String,
    language: AppLanguage,
    isBn: Boolean,
    isDark: Boolean,
    indigoAccent: Color,
    borrowedAccent: Color,
    modifier: Modifier = Modifier
) {
    UpcomingBillFrostedCard(
        isDark = isDark,
        modifier = modifier.testTag("upcoming_bills_summary_card"),
        cornerRadius = BentoCardDefaults.CornerRadius,
        elevation = 5.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp)
        ) {
            // Top label row + active due count pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(indigoAccent)
                    )
                    Text(
                        text = if (isBn) "মোট আসন্ন পরিশোধযোগ্য" else "Total Upcoming Payable",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)
                        )
                    )
                }
                if (activeCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = indigoAccent.copy(alpha = if (isDark) 0.20f else 0.10f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = indigoAccent.copy(alpha = if (isDark) 0.30f else 0.18f)
                        )
                    ) {
                        Text(
                            text = if (isBn) "${activeCount}টি সক্রিয়" else "$activeCount Active",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = indigoAccent
                            ),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Hero Figure (auto-fits cleanly in Bangla and English without ellipsis)
            AutoFitSingleLineCurrencyText(
                text = safeFormatCurrency(grandTotal, currencySymbol, language),
                baseFontSize = 27.sp,
                minFontSize = 18.sp,
                style = MaterialTheme.typography.headlineMedium.copy(
                    letterSpacing = (-0.6).sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A),
                modifier = Modifier.fillMaxWidth()
            )

            // Subtle proportional split indicator bar
            if (grandTotal > 0.0) {
                val ccFraction = (totalCcAmount / grandTotal).toFloat().coerceIn(0f, 1f)
                val debtFraction = (1f - ccFraction).coerceIn(0f, 1f)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (ccFraction > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(ccFraction)
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(indigoAccent)
                        )
                    }
                    if (debtFraction > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(debtFraction)
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(borrowedAccent)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Split Bento Sub-Tiles: Credit Cards & Borrowed Dues
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummarySplitTile(
                    label = if (isBn) "ক্রেডিট কার্ড" else "Credit Cards",
                    amountText = safeFormatCurrency(totalCcAmount, currencySymbol, language),
                    accentColor = indigoAccent,
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                SummarySplitTile(
                    label = if (isBn) "ধার নেওয়া" else "Borrowed Dues",
                    amountText = safeFormatCurrency(totalDebtAmount, currencySymbol, language),
                    accentColor = borrowedAccent,
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SummarySplitTile(
    label: String,
    amountText: String,
    accentColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = accentColor.copy(alpha = if (isDark) 0.16f else 0.08f),
        border = BorderStroke(
            width = 1.dp,
            color = accentColor.copy(alpha = if (isDark) 0.28f else 0.18f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            AutoFitSingleLineCurrencyText(
                text = amountText,
                baseFontSize = 15.5.sp,
                minFontSize = 11.sp,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                ),
                color = accentColor,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun BillSectionHeader(
    title: String,
    isDark: Boolean,
    indigoAccent: Color,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
                color = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (badgeText != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = indigoAccent.copy(alpha = if (isDark) 0.20f else 0.10f),
                border = BorderStroke(1.dp, indigoAccent.copy(alpha = 0.20f))
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = indigoAccent
                    ),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.5.dp)
                )
            }
        }

        if (actionLabel != null && onActionClick != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = indigoAccent.copy(alpha = if (isDark) 0.18f else 0.09f),
                border = BorderStroke(
                    width = 1.dp,
                    color = indigoAccent.copy(alpha = if (isDark) 0.30f else 0.22f)
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onActionClick)
                    .testTag("upcoming_bills_manage_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = indigoAccent
                        )
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                        contentDescription = null,
                        tint = indigoAccent,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CreditCardBillItemCard(
    account: AccountEntity,
    amount: Double,
    dueText: String,
    currencySymbol: String,
    language: AppLanguage,
    isBn: Boolean,
    isDark: Boolean,
    indigoAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasActiveBalance = amount > 0.0
    val cardAccentColor = remember(account.id, account.name, account.colorHex, isDark) {
        val rawColor = resolveAccountCardColor(account)
        when {
            isDark && rawColor.luminance() < 0.12f -> lerp(rawColor, Color.White, 0.40f)
            !isDark && rawColor.luminance() > 0.65f -> lerp(rawColor, Color(0xFF334155), 0.50f)
            else -> rawColor
        }
    }

    UpcomingBillFrostedCard(
        isDark = isDark,
        modifier = modifier.testTag("upcoming_cc_card_${account.id}"),
        cornerRadius = BentoCardDefaults.CompactCornerRadius,
        elevation = 4.5.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoyalIndigoFrostedIconBadge(
                icon = Icons.Default.CreditCard,
                isActive = true,
                isDark = isDark,
                indigoAccent = cardAccentColor
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = account.name.trim().ifBlank { if (isBn) "ক্রেডিট কার্ড" else "Credit Card" },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.5.sp,
                        fontWeight = if (hasActiveBalance) FontWeight.SemiBold else FontWeight.Medium,
                        color = when {
                            isDark && hasActiveBalance -> Color(0xFFF8FAFC)
                            isDark -> Color(0xFFCBD5E1)
                            hasActiveBalance -> Color(0xFF0F172A)
                            else -> Color(0xFF475569)
                        }
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                DueDateChip(
                    label = if (isBn) "বিল তারিখ: $dueText" else "Due: $dueText",
                    highlighted = hasActiveBalance,
                    accentColor = cardAccentColor,
                    isDark = isDark
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AutoFitSingleLineCurrencyText(
                    text = safeFormatCurrency(amount, currencySymbol, language),
                    baseFontSize = 15.5.sp,
                    minFontSize = 11.5.sp,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (hasActiveBalance) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = when {
                        hasActiveBalance -> semanticExpenseColor(isDark)
                        isDark -> Color(0xFF94A3B8)
                        else -> Color(0xFF64748B)
                    }
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = null,
                    tint = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun BorrowedDueItemCard(
    debt: DebtEntity,
    remaining: Double,
    dueText: String,
    currencySymbol: String,
    language: AppLanguage,
    isBn: Boolean,
    isDark: Boolean,
    indigoAccent: Color,
    borrowedAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasActiveBalance = remaining > 0.0

    UpcomingBillFrostedCard(
        isDark = isDark,
        modifier = modifier.testTag("upcoming_borrowed_card_${debt.id}"),
        cornerRadius = BentoCardDefaults.CompactCornerRadius,
        elevation = 4.5.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoyalIndigoFrostedIconBadge(
                icon = Icons.Default.Person,
                isActive = hasActiveBalance,
                isDark = isDark,
                indigoAccent = indigoAccent
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = debt.personName.trim().ifBlank { if (isBn) "অজানা ব্যক্তি" else "Unknown" },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.5.sp,
                        fontWeight = if (hasActiveBalance) FontWeight.SemiBold else FontWeight.Medium,
                        color = when {
                            isDark && hasActiveBalance -> Color(0xFFF8FAFC)
                            isDark -> Color(0xFFCBD5E1)
                            hasActiveBalance -> Color(0xFF0F172A)
                            else -> Color(0xFF475569)
                        }
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                DueDateChip(
                    label = if (isBn) "তারিখ: $dueText" else "Due: $dueText",
                    highlighted = hasActiveBalance,
                    accentColor = borrowedAccent,
                    isDark = isDark
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    AutoFitSingleLineCurrencyText(
                        text = safeFormatCurrency(remaining, currencySymbol, language),
                        baseFontSize = 15.5.sp,
                        minFontSize = 11.5.sp,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (hasActiveBalance) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = when {
                            hasActiveBalance -> borrowedAccent
                            isDark -> Color(0xFF64748B)
                            else -> Color(0xFF94A3B8)
                        },
                        textAlign = TextAlign.End
                    )
                    Text(
                        text = if (isBn) "পরিশোধযোগ্য" else "Payable",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                        ),
                        maxLines = 1
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = null,
                    tint = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun RoyalIndigoFrostedIconBadge(
    icon: ImageVector,
    isActive: Boolean,
    isDark: Boolean,
    indigoAccent: Color
) {
    val badgeShape = CircleShape
    val badgeBrush = if (isActive) {
        Brush.linearGradient(
            colors = listOf(
                indigoAccent.copy(alpha = if (isDark) 0.28f else 0.16f),
                indigoAccent.copy(alpha = if (isDark) 0.14f else 0.08f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                indigoAccent.copy(alpha = if (isDark) 0.14f else 0.07f),
                indigoAccent.copy(alpha = if (isDark) 0.08f else 0.04f)
            )
        )
    }
    val borderColor = if (isActive) {
        indigoAccent.copy(alpha = if (isDark) 0.38f else 0.26f)
    } else {
        indigoAccent.copy(alpha = if (isDark) 0.18f else 0.12f)
    }

    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(badgeShape)
            .background(badgeBrush)
            .border(1.dp, borderColor, badgeShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isActive) indigoAccent else indigoAccent.copy(alpha = 0.65f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun DueDateChip(
    label: String,
    highlighted: Boolean,
    accentColor: Color,
    isDark: Boolean
) {
    val chipBg = when {
        highlighted -> accentColor.copy(alpha = if (isDark) 0.16f else 0.08f)
        isDark -> Color(0xFF253247)
        else -> Color(0xFFF1F5F9)
    }
    val chipTextColor = when {
        highlighted -> if (isDark) accentColor else accentColor.copy(alpha = 0.92f)
        isDark -> Color(0xFF94A3B8)
        else -> Color(0xFF64748B)
    }

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = chipBg
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
        ) {
            Icon(
                imageVector = Icons.Default.DateRange,
                contentDescription = null,
                tint = chipTextColor,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = chipTextColor
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyBillsCard(
    icon: ImageVector,
    message: String,
    isDark: Boolean,
    indigoAccent: Color,
    modifier: Modifier = Modifier
) {
    UpcomingBillFrostedCard(
        isDark = isDark,
        modifier = modifier,
        cornerRadius = BentoCardDefaults.CornerRadius,
        elevation = 4.5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RoyalIndigoFrostedIconBadge(
                icon = icon,
                isActive = false,
                isDark = isDark,
                indigoAccent = indigoAccent
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                )
            )
        }
    }
}

private fun safeFormatCurrency(
    amount: Double,
    currencySymbol: String,
    language: AppLanguage
): String {
    val safeAmount = if (amount.isFinite()) amount else 0.0
    return runCatching {
        CurrencyFormatter.format(safeAmount, currencySymbol, false, language)
    }.getOrElse {
        "$currencySymbol 0"
    }
}
