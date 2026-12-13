package com.example.ui.screens.plan

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.SavingsGoalContribution
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.model.AppLanguage
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.CalculatorEvaluator
import com.example.ui.components.CalculatorKeypad
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.TranslucentCard
import com.example.ui.components.formatCalculatorDisplayExpression
import com.example.ui.components.formatEvaluatedNumber
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.navigation.rememberScreenLazyListState
import com.example.ui.theme.CardBackgroundDark
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val GoalRoyalIndigo = Color(0xFF4F46E5)
private val GoalElectricViolet = Color(0xFF7C3AED)
private val GoalAmber = Color(0xFFF59E0B)
private val GoalCoralRose = Color(0xFFF43F5E)

internal fun resolveGoalDeadlineMillis(goal: SavingsGoalEntity): Long? {
    goal.targetDeadline?.let { return it }
    val raw = goal.targetDeadlineStr.trim()
    if (raw.isBlank()) return null
    val patterns = listOf("yyyy-MM-dd", "MMMM d, yyyy", "MMM d, yyyy", "dd MMM yyyy", "dd/MM/yyyy")
    for (pattern in patterns) {
        try {
            val sdf = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
            val parsed = sdf.parse(raw)
            if (parsed != null) return parsed.time
        } catch (_: Exception) {
        }
    }
    return null
}

private fun calculateDaysRemaining(deadlineMillis: Long): Int {
    val todayCal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val deadlineCal = Calendar.getInstance().apply {
        timeInMillis = deadlineMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val diffMillis = deadlineCal.timeInMillis - todayCal.timeInMillis
    return Math.round(diffMillis / 86_400_000.0).toInt()
}

private enum class GoalFundSheetMode {
    ADD,
    WITHDRAW
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentSubScreen by viewModel.currentSubScreen.collectAsState()
    val savingsGoals by viewModel.savingsGoals.collectAsState()
    val selectedGoalState by viewModel.selectedSavingsGoal.collectAsState()
    val allContributions by viewModel.savingsGoalContributions.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val currencySymbol = settings?.currencySymbol ?: "৳"
    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBn = language == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val liveGoal = savingsGoals.find { it.id == selectedGoalState?.id } ?: selectedGoalState
    var lastKnownGoal by remember { mutableStateOf(liveGoal) }
    if (liveGoal != null) {
        lastKnownGoal = liveGoal
    }
    val goal = liveGoal ?: lastKnownGoal

    if (goal == null) {
        LaunchedEffect(currentSubScreen) {
            if (currentSubScreen == SubScreen.GOAL_DETAILS) {
                onBack()
            }
        }
        return
    }

    var activeSheetMode by remember { mutableStateOf<GoalFundSheetMode?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    BackHandler(
        enabled = currentSubScreen == SubScreen.GOAL_DETAILS && activeSheetMode == null && !showDeleteConfirm,
        onBack = onBack
    )

    val activeAccounts = remember(accounts) {
        accounts.filter { !it.isHidden }
    }

    val goalContributions = remember(allContributions, goal.id) {
        allContributions
            .filter { it.goalId == goal.id }
            .sortedByDescending { it.timestamp }
    }

    val goalColor = remember(goal.themeColorHex) {
        try {
            Color(android.graphics.Color.parseColor(goal.themeColorHex))
        } catch (_: Exception) {
            GoalAmber
        }
    }

    val targetAmount = goal.targetAmount.coerceAtLeast(0.0)
    val savedAmount = goal.savedAmount.coerceAtLeast(0.0)
    val remainingAmount = (targetAmount - savedAmount).coerceAtLeast(0.0)
    val rawProgress = if (targetAmount > 0.0) (savedAmount / targetAmount).toFloat().coerceIn(0f, 1f) else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 450),
        label = "goal_progress_animation"
    )
    val pct = if (targetAmount > 0.0) ((savedAmount / targetAmount) * 100.0).toInt().coerceIn(0, 999) else 0
    val isCompleted = targetAmount > 0.0 && savedAmount >= targetAmount

    val deadlineMillis = remember(goal.targetDeadline, goal.targetDeadlineStr) {
        resolveGoalDeadlineMillis(goal)
    }
    val daysRemaining = remember(deadlineMillis) {
        deadlineMillis?.let { calculateDaysRemaining(it) }
    }
    val deadlineDisplayStr = remember(goal.targetDeadlineStr, deadlineMillis, language) {
        val base = when {
            goal.targetDeadlineStr.isNotBlank() -> goal.targetDeadlineStr
            deadlineMillis != null -> SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(deadlineMillis))
            else -> ""
        }
        if (base.isBlank()) "" else DateFormatter.localizeText(base, language)
    }

    val monthlyPace = remember(remainingAmount, daysRemaining) {
        if (remainingAmount <= 0.0 || daysRemaining == null || daysRemaining <= 0) null
        else if (daysRemaining <= 30) remainingAmount
        else remainingAmount / (daysRemaining / 30.0)
    }
    val weeklyPace = remember(remainingAmount, daysRemaining) {
        if (remainingAmount <= 0.0 || daysRemaining == null || daysRemaining <= 0) null
        else if (daysRemaining <= 7) remainingAmount
        else remainingAmount / (daysRemaining / 7.0)
    }

    val themePrimary = MaterialTheme.colorScheme.primary
    val themeSecondary = MaterialTheme.colorScheme.secondary
    val incomeColor = semanticIncomeColor(isDark)
    val expenseColor = semanticExpenseColor(isDark)
    val indigoVioletGradient = remember(themePrimary, themeSecondary) {
        Brush.horizontalGradient(listOf(themePrimary, themeSecondary))
    }

    val topBarBg = if (isDark) Color(0xEB0E1426) else Color(0xEBFFFFFF)
    val cardBorderColor = themePrimary.copy(alpha = if (isDark) 0.22f else 0.14f)
    val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listState = viewModel.rememberScreenLazyListState(
        subKey = goal.id,
        screenOverride = SubScreen.GOAL_DETAILS
    )
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 64.dp,
        extraTopGap = 8.dp,
        bottomNavClearance = 28.dp
    )

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = if (isDark) CardBackgroundDark else MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = AppStrings.t("delete_goal_title", language),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = AppStrings.t("delete_goal_body", language),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteSavingsGoal(goal.id)
                        onBack()
                    },
                    modifier = Modifier.testTag("goal_delete_confirm_button")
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
                    onClick = { showDeleteConfirm = false },
                    modifier = Modifier.testTag("goal_delete_cancel_button")
                ) {
                    Text(text = AppStrings.t("cancel", language))
                }
            }
        )
    }

    val defaultWalletAccount = remember(goalContributions, activeAccounts) {
        val lastWalletId = goalContributions.firstOrNull { it.walletId.isNotBlank() }?.walletId
        if (lastWalletId != null) activeAccounts.firstOrNull { it.id == lastWalletId } else null
    }

    activeSheetMode?.let { mode ->
        GoalFundAdjustmentSheet(
            mode = mode,
            goal = goal,
            accounts = activeAccounts,
            defaultAccount = defaultWalletAccount,
            currencySymbol = currencySymbol,
            language = language,
            isDark = isDark,
            indigoVioletGradient = indigoVioletGradient,
            onDismiss = { activeSheetMode = null },
            onConfirm = { amount, note, selectedWallet ->
                viewModel.recordSavingsGoalEntry(
                    goalId = goal.id,
                    amount = amount,
                    isWithdrawal = mode == GoalFundSheetMode.WITHDRAW,
                    note = note,
                    account = selectedWallet
                )
                activeSheetMode = null
            }
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("goal_details_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .recordFrostedBackdrop(
                        scrollLayout.backdropState,
                        listState,
                        scrollLayout.contentGraphicsLayer
                    )
                    .testTag("goal_details_lazy_column"),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = scrollLayout.contentPadding.calculateTopPadding(),
                    bottom = scrollLayout.contentPadding.calculateBottomPadding()
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            // 1. Clean Hero Progress Card (Target / Saved / Progress + Flat Metadata)
            item(key = "hero_progress_card") {
                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_hero_bento_card"),
                    cornerRadius = 22.dp,
                    isDarkTheme = isDark
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        val accentColor = if (isCompleted) incomeColor else goalColor
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(15.dp),
                                color = accentColor.copy(alpha = if (isDark) 0.20f else 0.14f),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = resolveGoalIcon(goal.iconName),
                                        contentDescription = goal.name,
                                        tint = accentColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                val savedFormatted = CurrencyFormatter.format(savedAmount, currencySymbol, language = language)
                                val targetFormatted = "/ ${CurrencyFormatter.format(targetAmount, currencySymbol, language = language)}"
                                Text(
                                    text = savedFormatted,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = bilingualFontFamily(savedFormatted, OutfitFontFamily),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 24.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("goal_saved_amount_text")
                                )
                                Text(
                                    text = targetFormatted,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = bilingualFontFamily(targetFormatted, OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("goal_target_amount_text")
                                )
                            }

                            // Completion Percentage Badge
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accentColor.copy(alpha = if (isDark) 0.20f else 0.13f),
                                modifier = Modifier.testTag("goal_completion_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isCompleted) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = incomeColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    val pctLabel = CurrencyFormatter.formatPercent(pct, language)
                                    Text(
                                        text = pctLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = bilingualFontFamily(pctLabel, OutfitFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = accentColor,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .testTag("goal_progress_bar"),
                            color = accentColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                alpha = if (isDark) 0.5f else 0.8f
                            ),
                            strokeCap = StrokeCap.Round
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        val remainingLabel = if (isCompleted) {
                            AppStrings.t("goal_completed", language)
                        } else {
                            "${CurrencyFormatter.format(remainingAmount, currencySymbol, language = language)} ${AppStrings.t("left_suffix", language)}"
                        }
                        Text(
                            text = remainingLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = bilingualFontFamily(remainingLabel, OutfitFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = if (isCompleted) incomeColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                fontFeatureSettings = "tnum"
                            ),
                            modifier = Modifier.testTag("goal_remaining_text")
                        )

                        if (deadlineDisplayStr.isNotBlank() || (monthlyPace != null && !isCompleted)) {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (deadlineDisplayStr.isNotBlank()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        val dueDisplay = if (isBn) "মেয়াদ: $deadlineDisplayStr" else "Due: $deadlineDisplayStr"
                                        Text(
                                            text = dueDisplay,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = bilingualFontFamily(dueDisplay, OutfitFontFamily),
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("goal_deadline_text")
                                        )
                                        if (daysRemaining != null) {
                                            val daysChipText = when {
                                                daysRemaining > 1 -> "${CurrencyFormatter.formatNumber(daysRemaining, language)} ${AppStrings.t("days_left", language)}"
                                                daysRemaining == 1 -> "${CurrencyFormatter.formatNumber(1, language)} ${AppStrings.t("day_left", language)}"
                                                daysRemaining == 0 -> AppStrings.t("due_today", language)
                                                else -> "${AppStrings.t("overdue_by", language)} ${CurrencyFormatter.formatNumber(abs(daysRemaining), language)} ${AppStrings.t("days_label", language)}"
                                            }
                                            val daysChipColor = when {
                                                daysRemaining < 0 && !isCompleted -> expenseColor
                                                daysRemaining <= 14 && !isCompleted -> GoalAmber
                                                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f)
                                            }
                                            Text(
                                                text = daysChipText,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = bilingualFontFamily(daysChipText, OutfitFontFamily),
                                                    color = daysChipColor,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.testTag("goal_days_remaining_text")
                                            )
                                        }
                                    }
                                }

                                if (!isCompleted && monthlyPace != null) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        val paceCaption = AppStrings.t("suggested_pace", language)
                                        val paceValue = "${CurrencyFormatter.format(monthlyPace, currencySymbol, language = language)} ${AppStrings.t("per_month_short", language)}"
                                        Text(
                                            text = paceCaption,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = bilingualFontFamily(paceCaption, OutfitFontFamily),
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                                                fontSize = 11.sp
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = paceValue,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = bilingualFontFamily(paceValue, OutfitFontFamily),
                                                fontWeight = FontWeight.Bold,
                                                color = themePrimary,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("goal_monthly_pace_text")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Add / Withdraw Funds Action Row
            item(key = "fund_actions_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // + Add Savings (Dynamic Theme Gradient)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(indigoVioletGradient)
                            .clickable { activeSheetMode = GoalFundSheetMode.ADD }
                            .testTag("goal_details_add_savings_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            val addLabel = AppStrings.t("add_savings", language)
                            Text(
                                text = addLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = bilingualFontFamily(addLabel, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color.White
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // - Withdraw Action
                    val canWithdraw = savedAmount > 0.0
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .alpha(if (canWithdraw) 1f else 0.48f)
                            .testTag("goal_details_withdraw_button"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDark) {
                            CardBackgroundDark.copy(alpha = 0.85f)
                        } else {
                            Color.White.copy(alpha = 0.92f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (canWithdraw) {
                                expenseColor.copy(alpha = if (isDark) 0.45f else 0.35f)
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            }
                        ),
                        onClick = {
                            if (canWithdraw) {
                                activeSheetMode = GoalFundSheetMode.WITHDRAW
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = null,
                                tint = expenseColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            val withdrawLabel = AppStrings.t("withdraw_funds", language)
                            Text(
                                text = withdrawLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = bilingualFontFamily(withdrawLabel, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = expenseColor
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 3. Contribution / Activity History Header
            item(key = "contribution_history_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = themePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = AppStrings.t("contribution_history", language),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        )
                    }

                    val count = goalContributions.size
                    val countText = "${CurrencyFormatter.formatNumber(count, language)} ${
                        if (count == 1) AppStrings.t("entry_count_singular", language)
                        else AppStrings.t("entries_count_suffix", language)
                    }"
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDark) {
                            Color.White.copy(alpha = 0.08f)
                        } else {
                            themePrimary.copy(alpha = 0.08f)
                        }
                    ) {
                        Text(
                            text = countText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = themePrimary
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // 4. Contribution / Activity History List or Empty State
            if (goalContributions.isEmpty()) {
                item(key = "contribution_history_empty") {
                    TranslucentCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("goal_contributions_empty_card"),
                        cornerRadius = 20.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = themePrimary.copy(alpha = if (isDark) 0.22f else 0.12f),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Savings,
                                        contentDescription = null,
                                        tint = themePrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = AppStrings.t("no_contributions_yet", language),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = AppStrings.t("no_contributions_hint", language),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                                    lineHeight = 18.sp
                                ),
                                textAlign = TextAlign.Center
                            )

                            if (savedAmount > 0.0) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = goalColor.copy(alpha = if (isDark) 0.18f else 0.10f)
                                ) {
                                    Text(
                                        text = "${AppStrings.t("already_saved_note", language)}: ${CurrencyFormatter.format(savedAmount, currencySymbol, language = language)}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = goalColor
                                        ),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                items(goalContributions, key = { it.id }) { entry ->
                    GoalContributionHistoryCard(
                        entry = entry,
                        currencySymbol = currencySymbol,
                        language = language,
                        isDark = isDark
                    )
                }
            }
        }

        ScrollAwareFixedHeader(
            layoutState = scrollLayout,
            testTag = "goal_details_fixed_header"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) {
                        Color.White.copy(alpha = 0.08f)
                    } else {
                        themePrimary.copy(alpha = 0.08f)
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("goal_details_back_button"),
                    onClick = onBack
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = AppStrings.t("back", language),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = goal.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("goal_details_title")
                    )
                    Text(
                        text = AppStrings.t("savings_goal_subtitle", language),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            fontSize = 11.sp
                        ),
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = if (isDark) {
                        Color.White.copy(alpha = 0.08f)
                    } else {
                        themePrimary.copy(alpha = 0.08f)
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("goal_details_edit_button"),
                    onClick = { viewModel.openEditGoal(goal) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = AppStrings.t("edit", language),
                            tint = themePrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = GoalCoralRose.copy(alpha = if (isDark) 0.16f else 0.10f),
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("goal_details_delete_button"),
                    onClick = { showDeleteConfirm = true }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = AppStrings.t("delete", language),
                            tint = GoalCoralRose,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}
}

@Composable
private fun GoalContributionHistoryCard(
    entry: SavingsGoalContribution,
    currencySymbol: String,
    language: AppLanguage,
    isDark: Boolean
) {
    val isWithdrawal = entry.isWithdrawal
    val accentColor = if (isWithdrawal) ExpenseRed else IncomeGreen
    val title = entry.note.ifBlank {
        if (isWithdrawal) AppStrings.t("savings_withdrawal", language)
        else AppStrings.t("savings_deposit", language)
    }
    val dateStr = DateFormatter.formatFull(entry.timestamp, language)
    val signedAmount = CurrencyFormatter.format(
        amount = if (isWithdrawal) -entry.amount else entry.amount,
        symbol = currencySymbol,
        showSign = true,
        language = language
    )

    TranslucentCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("goal_contribution_item_${entry.id}"),
        cornerRadius = 18.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(13.dp),
                color = accentColor.copy(alpha = if (isDark) 0.20f else 0.12f),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isWithdrawal) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (entry.walletName.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isDark) {
                                Color.White.copy(alpha = 0.08f)
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = entry.walletName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = signedAmount,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = accentColor
                ),
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalFundAdjustmentSheet(
    mode: GoalFundSheetMode,
    goal: SavingsGoalEntity,
    accounts: List<AccountEntity>,
    defaultAccount: AccountEntity?,
    currencySymbol: String,
    language: AppLanguage,
    isDark: Boolean,
    indigoVioletGradient: Brush,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, note: String, account: AccountEntity?) -> Unit
) {
    var isCalculatorVisible by remember { mutableStateOf(false) }
    val latestCalcVisibleForSheet by rememberUpdatedState(isCalculatorVisible)
    val sheetCoroutineScope = rememberCoroutineScope()
    var isDismissing by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { targetValue ->
            !(targetValue == SheetValue.Hidden && latestCalcVisibleForSheet)
        }
    )
    val isWithdraw = mode == GoalFundSheetMode.WITHDRAW
    val isBn = language == AppLanguage.BANGLA

    var amountExpression by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var selectedAccount by remember(goal.id, mode, defaultAccount?.id) { mutableStateOf(defaultAccount) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val evaluatedAmount = remember(amountExpression) {
        CalculatorEvaluator.evaluate(amountExpression).takeIf { !it.isNaN() && !it.isInfinite() } ?: 0.0
    }
    val commitAndCloseCalculator: () -> Unit = {
        val evaluated = CalculatorEvaluator.evaluate(amountExpression)
        if (!evaluated.isNaN() && !evaluated.isInfinite()) {
            amountExpression = if (evaluated > 0.0) formatEvaluatedNumber(evaluated) else ""
        }
        isCalculatorVisible = false
    }

    // Track calculator, soft keyboard, and note focus so Back dismisses them before closing the sheet
    val hostDensity = LocalDensity.current
    val isHostImeVisible = WindowInsets.ime.getBottom(hostDensity) > 0
    var isDialogImeVisible by remember { mutableStateOf(false) }
    var isNoteFocused by remember { mutableStateOf(false) }
    val isAnyImeVisible = isHostImeVisible || isDialogImeVisible

    val quickAmounts = remember(isWithdraw) {
        if (isWithdraw) listOf(500.0, 1000.0, 5000.0)
        else listOf(500.0, 1000.0, 5000.0, 10000.0)
    }

    val primaryActionColor = if (isWithdraw) GoalCoralRose else MaterialTheme.colorScheme.primary
    val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

    ModalBottomSheet(
        onDismissRequest = {
            if (isCalculatorVisible) {
                commitAndCloseCalculator()
            } else {
                onDismiss()
            }
        },
        sheetState = sheetState,
        containerColor = if (isDark) CardBackgroundDark else Color(0xFFFDFDFF),
        shape = sheetShape,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = Modifier.statusBarsPadding(),
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = false
        )
    ) {
        val dialogDensity = LocalDensity.current
        val currentDialogImeVisible = WindowInsets.ime.getBottom(dialogDensity) > 0
        SideEffect {
            if (isDialogImeVisible != currentDialogImeVisible) {
                isDialogImeVisible = currentDialogImeVisible
            }
        }

        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current

        var wasImeVisible by remember { mutableStateOf(false) }
        LaunchedEffect(isAnyImeVisible) {
            if (wasImeVisible && !isAnyImeVisible && isNoteFocused) {
                focusManager.clearFocus(force = true)
            }
            wasImeVisible = isAnyImeVisible
        }

        // Smart Back handling on Dialog's own OnBackPressedDispatcher:
        // 1) Close in-app Calculator first, 2) Dismiss keyboard/focus next, 3) Only then close sheet.
        ModalBottomSheetBackHandler {
            when {
                isCalculatorVisible -> commitAndCloseCalculator()
                isAnyImeVisible || isNoteFocused -> {
                    keyboardController?.hide()
                    focusManager.clearFocus(force = true)
                }
                else -> {
                    if (!isDismissing) {
                        isDismissing = true
                        sheetCoroutineScope.launch {
                            try {
                                sheetState.hide()
                            } finally {
                                onDismiss()
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(sheetShape)
                .heightIn(min = if (isCalculatorVisible) 440.dp else 0.dp)
                .animateContentSize(animationSpec = tween(durationMillis = 200))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .then(if (!isAnyImeVisible) Modifier.navigationBarsPadding() else Modifier)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp)
                    .testTag(if (isWithdraw) "withdraw_funds_sheet" else "add_savings_sheet"),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Sleek compact drag handle inside Box (dims cleanly with calculator scrim)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f))
                    )
                }

                // 1. Compact Header with Saved Progress Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val headerText = if (isWithdraw) {
                            AppStrings.t("withdraw_funds_title", language)
                        } else {
                            AppStrings.t("add_savings", language)
                        }
                        Text(
                            text = headerText,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = bilingualFontFamily(headerText, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = goal.name,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = bilingualFontFamily(goal.name, OutfitFontFamily),
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val savedPillText = "${AppStrings.t("saved", language)}: ${CurrencyFormatter.format(goal.savedAmount, currencySymbol, language = language)}"
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = primaryActionColor.copy(alpha = if (isDark) 0.2f else 0.12f),
                        border = BorderStroke(1.dp, primaryActionColor.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = savedPillText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(savedPillText, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = primaryActionColor
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("goal_fund_sheet_close_button"),
                        onClick = {
                            keyboardController?.hide()
                            focusManager.clearFocus(force = true)
                            isCalculatorVisible = false
                            onDismiss()
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = AppStrings.t("close", language),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // 2. Tappable Amount Card (Opens In-App CalculatorKeypad) + Quick-Add Chips
                TranslucentCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val amountLabel = AppStrings.t("amount", language)
                        val formattedAmountDisplay = remember(amountExpression, language) {
                            if (amountExpression.isBlank()) ""
                            else formatCalculatorDisplayExpression(amountExpression, language)
                        }
                        val hasExprOp = amountExpression.any { it in "+-×÷%" }
                        val amountPlaceholder = if (isBn) "ট্যাপ করে পরিমাণ লিখুন" else "Tap to calculate amount"

                        Surface(
                            onClick = {
                                keyboardController?.hide()
                                focusManager.clearFocus(force = true)
                                errorMessage = null
                                isCalculatorVisible = true
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isCalculatorVisible) {
                                primaryActionColor.copy(alpha = if (isDark) 0.14f else 0.06f)
                            } else if (isDark) {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = if (isCalculatorVisible) 1.6.dp else 1.dp,
                                color = when {
                                    errorMessage != null -> ExpenseRed
                                    isCalculatorVisible -> primaryActionColor
                                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.65f else 0.95f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("goal_fund_amount_input")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = amountLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(amountLabel, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isCalculatorVisible) primaryActionColor else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = currencySymbol,
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontFamily = bilingualFontFamily(currencySymbol, OutfitFontFamily),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 20.sp,
                                                color = if (formattedAmountDisplay.isEmpty()) {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                                } else {
                                                    primaryActionColor
                                                }
                                            )
                                        )
                                        Text(
                                            text = if (formattedAmountDisplay.isEmpty()) amountPlaceholder else formattedAmountDisplay,
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontFamily = if (formattedAmountDisplay.isEmpty()) {
                                                    bilingualFontFamily(amountPlaceholder, OutfitFontFamily)
                                                } else {
                                                    bilingualFontFamily(formattedAmountDisplay, OutfitFontFamily)
                                                },
                                                fontWeight = if (formattedAmountDisplay.isEmpty()) FontWeight.Normal else FontWeight.ExtraBold,
                                                fontSize = if (formattedAmountDisplay.isEmpty()) 14.sp else 23.sp,
                                                color = if (formattedAmountDisplay.isEmpty()) {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                fontFeatureSettings = "tnum"
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (hasExprOp && evaluatedAmount > 0.0) {
                                            val eqLabel = "= ${CurrencyFormatter.format(evaluatedAmount, currencySymbol, language = language)}"
                                            Text(
                                                text = eqLabel,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = bilingualFontFamily(eqLabel, OutfitFontFamily),
                                                    fontWeight = FontWeight.Bold,
                                                    color = primaryActionColor,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = primaryActionColor.copy(alpha = if (isDark) 0.22f else 0.12f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Calculate,
                                            contentDescription = amountLabel,
                                            tint = primaryActionColor,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }

                        errorMessage?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = bilingualFontFamily(msg, OutfitFontFamily),
                                    color = ExpenseRed
                                )
                            )
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(quickAmounts) { preset ->
                                val label = if (isWithdraw) {
                                    CurrencyFormatter.format(preset, currencySymbol, language = language)
                                } else {
                                    "+${CurrencyFormatter.format(preset, currencySymbol, language = language)}"
                                }
                                FilterChip(
                                    selected = abs(evaluatedAmount - preset) < 0.005,
                                    onClick = {
                                        amountExpression = preset.toLong().toString()
                                        errorMessage = null
                                        keyboardController?.hide()
                                        focusManager.clearFocus(force = true)
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = primaryActionColor.copy(alpha = 0.2f),
                                        selectedLabelColor = primaryActionColor
                                    )
                                )
                            }
                            if (isWithdraw && goal.savedAmount > 0.0) {
                                item(key = "withdraw_all_chip") {
                                    val maxLabel = AppStrings.t("max_label", language)
                                    FilterChip(
                                        selected = abs(evaluatedAmount - goal.savedAmount) < 0.005,
                                        onClick = {
                                            amountExpression = formatEvaluatedNumber(goal.savedAmount)
                                            errorMessage = null
                                            keyboardController?.hide()
                                            focusManager.clearFocus(force = true)
                                        },
                                        label = {
                                            Text(
                                                text = maxLabel,
                                                fontFamily = bilingualFontFamily(maxLabel, OutfitFontFamily),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = GoalCoralRose.copy(alpha = 0.2f),
                                            selectedLabelColor = GoalCoralRose
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Bento Wallet Selector with Live Balances
                if (accounts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val walletHeader = AppStrings.t("select_wallet_optional", language)
                        Text(
                            text = walletHeader,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = bilingualFontFamily(walletHeader, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                            )
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item(key = "wallet_none") {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selectedAccount == null) {
                                        primaryActionColor.copy(alpha = if (isDark) 0.25f else 0.15f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.4f else 0.6f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (selectedAccount == null) primaryActionColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                    ),
                                    modifier = Modifier.clickable {
                                        selectedAccount = null
                                        keyboardController?.hide()
                                        focusManager.clearFocus(force = true)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Savings,
                                            contentDescription = null,
                                            tint = if (selectedAccount == null) primaryActionColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Column {
                                            val directTitle = AppStrings.t("no_wallet_direct", language)
                                            val directSub = AppStrings.t("direct_unbound", language)
                                            Text(
                                                text = directTitle,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = bilingualFontFamily(directTitle, OutfitFontFamily),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = if (selectedAccount == null) primaryActionColor else MaterialTheme.colorScheme.onSurface
                                                )
                                            )
                                            Text(
                                                text = directSub,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = bilingualFontFamily(directSub, OutfitFontFamily),
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                            items(accounts, key = { it.id }) { acc ->
                                val isSelected = selectedAccount?.id == acc.id
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) {
                                        primaryActionColor.copy(alpha = if (isDark) 0.25f else 0.15f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.4f else 0.6f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) primaryActionColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                    ),
                                    modifier = Modifier.clickable {
                                        selectedAccount = acc
                                        keyboardController?.hide()
                                        focusManager.clearFocus(force = true)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = if (isSelected) primaryActionColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Column {
                                            val balText = CurrencyFormatter.format(acc.balance, currencySymbol, language = language)
                                            Text(
                                                text = acc.name,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = bilingualFontFamily(acc.name, OutfitFontFamily),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = if (isSelected) primaryActionColor else MaterialTheme.colorScheme.onSurface
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = balText,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = bilingualFontFamily(balText, OutfitFontFamily),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        selectedAccount?.let { acc ->
                            val impactText = if (isWithdraw) {
                                if (isBn) {
                                    "${acc.name} ওয়ালেটে অর্থ যোগ হবে এবং লেনদেনে রেকর্ড হবে"
                                } else {
                                    "Will credit ${acc.name} and record in activity"
                                }
                            } else {
                                if (isBn) {
                                    "${acc.name} ওয়ালেট থেকে কাটা হবে এবং লেনদেনে রেকর্ড হবে"
                                } else {
                                    "Will deduct from ${acc.name} and record in activity"
                                }
                            }
                            Text(
                                text = impactText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(impactText, OutfitFontFamily),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = primaryActionColor.copy(alpha = 0.85f)
                                )
                            )
                        }
                    }
                }

                // 4. Glass Note Card
                TranslucentCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp
                ) {
                    val noteLabel = AppStrings.t("note_optional", language)
                    val notePlaceholder = AppStrings.t("contribution_note_placeholder", language)
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = {
                            Text(
                                text = noteLabel,
                                fontFamily = bilingualFontFamily(noteLabel, OutfitFontFamily)
                            )
                        },
                        placeholder = {
                            Text(
                                text = notePlaceholder,
                                fontFamily = bilingualFontFamily(notePlaceholder, OutfitFontFamily)
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = bilingualFontFamily(noteInput, OutfitFontFamily)
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                keyboardController?.hide()
                                focusManager.clearFocus(force = true)
                            }
                        ),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryActionColor,
                            focusedLabelColor = primaryActionColor
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .onFocusChanged { focusState ->
                                isNoteFocused = focusState.isFocused
                                if (focusState.isFocused && isCalculatorVisible) {
                                    commitAndCloseCalculator()
                                }
                            }
                            .testTag("goal_fund_note_input")
                    )
                }

                // 5. Full-Width Gradient CTA Button
                val submitAction = {
                    if (isCalculatorVisible) {
                        commitAndCloseCalculator()
                    }
                    val parsed = CalculatorEvaluator.evaluate(amountExpression)
                        .takeIf { !it.isNaN() && !it.isInfinite() }
                    when {
                        parsed == null || parsed <= 0.0 -> {
                            errorMessage = AppStrings.t("invalid_amount_error", language)
                        }
                        isWithdraw && parsed > goal.savedAmount + 0.0001 -> {
                            errorMessage = AppStrings.t("withdraw_exceeds_saved_error", language)
                        }
                        else -> {
                            keyboardController?.hide()
                            focusManager.clearFocus(force = true)
                            onConfirm(parsed, noteInput.trim(), selectedAccount)
                        }
                    }
                }

                if (isWithdraw) {
                    val withdrawLabel = AppStrings.t("withdraw_funds_title", language)
                    Button(
                        onClick = submitAction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("goal_fund_confirm_button"),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoalCoralRose,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = withdrawLabel,
                            fontFamily = bilingualFontFamily(withdrawLabel, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                } else {
                    val addSavingsLabel = AppStrings.t("add_savings", language)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(indigoVioletGradient)
                            .clickable(onClick = submitAction)
                            .testTag("goal_fund_confirm_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = addSavingsLabel,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = bilingualFontFamily(addSavingsLabel, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.White
                                )
                            )
                        }
                    }
                }
            }

            // Soft dim scrim + In-App Calculator Keypad sliding up on Amount tap
            val scrimTargetColor = when {
                !isCalculatorVisible -> Color.Transparent
                isDark -> Color.Black.copy(alpha = 0.56f)
                else -> Color.Black.copy(alpha = 0.34f)
            }
            val animatedScrimColor by animateColorAsState(
                targetValue = scrimTargetColor,
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                label = "goal_fund_calc_scrim"
            )
            if (isCalculatorVisible || animatedScrimColor.alpha > 0.005f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(animatedScrimColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            commitAndCloseCalculator()
                        }
                )
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = isCalculatorVisible,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(durationMillis = 160)),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(durationMillis = 140)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                CalculatorKeypad(
                    expression = amountExpression,
                    onExpressionChange = {
                        amountExpression = it
                        errorMessage = null
                    },
                    onDone = { evaluated ->
                        amountExpression = if (evaluated > 0.0) formatEvaluatedNumber(evaluated) else ""
                        isCalculatorVisible = false
                    },
                    onDismiss = commitAndCloseCalculator,
                    language = language,
                    currencySymbol = currencySymbol
                )
            }
        }
    }
}
