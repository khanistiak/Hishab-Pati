package com.example.ui.screens.home

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.backup.FinancialIntegrityValidator
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.AppLanguage
import com.example.ui.ActivityFilterType
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.AppSpacing
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.TranslucentCard
import com.example.ui.components.emptyStateIllustrationDrift
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.navigation.rememberScreenLazyListState
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class SpendingStreakDay(
    val dayOfMonth: Int,
    val dateMillis: Long,
    val spent: Double,
    val isUnderAverage: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean = false
)

data class SpendingStreakSummary(
    val hasExpenses: Boolean,
    val currentStreak: Int,
    val bestStreak: Int,
    val dailyAverage: Double,
    val todaySpent: Double,
    val todayRemaining: Double,
    val todayExceededBy: Double,
    val isTodayUnderAverage: Boolean,
    val underAverageDaysCount: Int,
    val totalDaysTracked: Int,
    val recentDays: List<SpendingStreakDay>,
    val monthDays: List<SpendingStreakDay> = emptyList(),
    val activeMonthYearMillis: Long = 0L
)

internal fun computeSpendingStreakSummary(
    transactions: List<TransactionEntity>,
    @Suppress("UNUSED_PARAMETER") budgets: List<BudgetEntity> = emptyList()
): SpendingStreakSummary {
    val nowCal = FinancialIntegrityValidator.resolveActiveCalendar()
    val refYear = nowCal.get(Calendar.YEAR)
    val refMonth = nowCal.get(Calendar.MONTH)
    val todayDay = nowCal.get(Calendar.DAY_OF_MONTH)

    val monthExpenses = transactions.filter {
        FinancialIntegrityValidator.isEligibleExpense(it) &&
            FinancialIntegrityValidator.isInYearMonth(it.timestamp, refYear, refMonth)
    }

    val totalMonthSpend = monthExpenses.sumOf { it.amount }
    if (monthExpenses.isEmpty() || totalMonthSpend <= 0.0) {
        return SpendingStreakSummary(
            hasExpenses = false,
            currentStreak = 0,
            bestStreak = 0,
            dailyAverage = 0.0,
            todaySpent = 0.0,
            todayRemaining = 0.0,
            todayExceededBy = 0.0,
            isTodayUnderAverage = true,
            underAverageDaysCount = 0,
            totalDaysTracked = 0,
            recentDays = emptyList(),
            monthDays = emptyList(),
            activeMonthYearMillis = nowCal.timeInMillis
        )
    }

    val tz = FinancialIntegrityValidator.resolveActiveTimeZone()
    val cal = Calendar.getInstance(tz)
    val byDay = mutableMapOf<Int, Double>()
    var maxDay = 1
    for (tx in monthExpenses) {
        cal.timeInMillis = tx.timestamp
        val dom = cal.get(Calendar.DAY_OF_MONTH)
        if (dom > maxDay) maxDay = dom
        byDay[dom] = (byDay[dom] ?: 0.0) + tx.amount
    }

    val anchorDay = maxOf(maxDay, todayDay)
    val dailyAverage = totalMonthSpend / anchorDay.coerceAtLeast(1)
    val threshold = dailyAverage.coerceAtLeast(1.0)

    var currentStreak = 0
    for (d in anchorDay downTo 1) {
        val spend = byDay[d] ?: 0.0
        if (spend <= threshold) {
            currentStreak++
        } else {
            break
        }
    }

    var bestStreak = 0
    var running = 0
    for (d in 1..anchorDay) {
        val spend = byDay[d] ?: 0.0
        if (spend <= threshold) {
            running++
            if (running > bestStreak) bestStreak = running
        } else {
            running = 0
        }
    }

    val todaySpent = byDay[anchorDay] ?: 0.0
    val isTodayUnderAverage = todaySpent <= threshold
    val todayRemaining = (dailyAverage - todaySpent).coerceAtLeast(0.0)
    val todayExceededBy = (todaySpent - dailyAverage).coerceAtLeast(0.0)

    val daysInMonth = Calendar.getInstance(tz).apply {
        set(Calendar.YEAR, refYear)
        set(Calendar.MONTH, refMonth)
        set(Calendar.DAY_OF_MONTH, 1)
    }.getActualMaximum(Calendar.DAY_OF_MONTH)

    val monthDays = (1..daysInMonth).map { day ->
        val dayCal = Calendar.getInstance(tz).apply {
            set(Calendar.YEAR, refYear)
            set(Calendar.MONTH, refMonth)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val isFutureDay = day > anchorDay
        val daySpend = if (isFutureDay) 0.0 else (byDay[day] ?: 0.0)
        SpendingStreakDay(
            dayOfMonth = day,
            dateMillis = dayCal.timeInMillis,
            spent = daySpend,
            isUnderAverage = !isFutureDay && daySpend <= threshold,
            isToday = day == anchorDay,
            isFuture = isFutureDay
        )
    }

    val trackedMonthDays = monthDays.filter { !it.isFuture }
    val windowStart = (anchorDay - 13).coerceAtLeast(1)
    val recentDays = monthDays.filter { it.dayOfMonth in windowStart..anchorDay }

    return SpendingStreakSummary(
        hasExpenses = true,
        currentStreak = currentStreak,
        bestStreak = bestStreak,
        dailyAverage = dailyAverage,
        todaySpent = todaySpent,
        todayRemaining = todayRemaining,
        todayExceededBy = todayExceededBy,
        isTodayUnderAverage = isTodayUnderAverage,
        underAverageDaysCount = trackedMonthDays.count { it.isUnderAverage },
        totalDaysTracked = trackedMonthDays.size,
        recentDays = recentDays,
        monthDays = monthDays,
        activeMonthYearMillis = nowCal.timeInMillis
    )
}

internal fun formatStreakDurationLabel(days: Int, isBangla: Boolean): String {
    return if (isBangla) {
        "${CurrencyFormatter.convertToBanglaDigits(days.toString())} দিন"
    } else {
        "$days ${if (days == 1) "day" else "days"}"
    }
}

private fun resolveActiveMonthExpenseRange(language: AppLanguage): Pair<Pair<Long, Long>, String> {
    val tz = FinancialIntegrityValidator.resolveActiveTimeZone()
    val nowCal = FinancialIntegrityValidator.resolveActiveCalendar()
    val year = nowCal.get(Calendar.YEAR)
    val month = nowCal.get(Calendar.MONTH)

    val startCal = Calendar.getInstance(tz).apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val endCal = Calendar.getInstance(tz).apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }
    val monthFmt = SimpleDateFormat("MMM yyyy", Locale.US)
    val label = DateFormatter.localizeText(monthFmt.format(startCal.time), language)
    return (startCal.timeInMillis to endCal.timeInMillis) to label
}

@Composable
fun SpendingStreakScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transactions by viewModel.transactions.collectAsState()
    val budgets by viewModel.budgets.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val widgetSettings by viewModel.widgetSettings.collectAsState()
    val currentSubScreen by viewModel.currentSubScreen.collectAsState()

    val isBalanceVisible = !widgetSettings.hideBalance
    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBangla = language == AppLanguage.BANGLA
    val currencySymbol = settings?.currencySymbol ?: "৳"
    val isDarkTheme = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)

    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryTint = if (isDarkTheme) lerp(primaryColor, Color.White, 0.28f) else primaryColor
    val greenTint = if (isDarkTheme) Color(0xFF34D399) else Color(0xFF059669)
    val redTint = if (isDarkTheme) Color(0xFFF87171) else Color(0xFFDC2626)
    val amberTint = if (isDarkTheme) Color(0xFFFBBF24) else Color(0xFFD97706)

    val summary = remember(transactions, budgets) {
        computeSpendingStreakSummary(transactions, budgets)
    }
    val dayFormat = remember { SimpleDateFormat("dd MMM", Locale.US) }
    val monthHeaderFormat = remember { SimpleDateFormat("MMMM yyyy", Locale.US) }
    val activeMonthDays = remember(summary.monthDays) { summary.monthDays }
    val defaultSelectedDay = remember(activeMonthDays) {
        activeMonthDays.lastOrNull { it.isToday }?.dayOfMonth
            ?: activeMonthDays.lastOrNull { !it.isFuture }?.dayOfMonth
            ?: -1
    }
    var selectedDayOfMonth by remember(defaultSelectedDay) {
        mutableIntStateOf(defaultSelectedDay)
    }
    val selectedDay = remember(activeMonthDays, selectedDayOfMonth) {
        activeMonthDays.firstOrNull { it.dayOfMonth == selectedDayOfMonth && !it.isFuture }
            ?: activeMonthDays.lastOrNull { !it.isFuture }
    }
    val monthStripState = rememberLazyListState()
    LaunchedEffect(activeMonthDays.size, defaultSelectedDay) {
        if (activeMonthDays.isNotEmpty()) {
            val selectedIdx = activeMonthDays.indexOfFirst { it.dayOfMonth == selectedDayOfMonth }
            val fallbackIdx = activeMonthDays.indexOfLast { !it.isFuture }.coerceAtLeast(0)
            val focusIdx = if (selectedIdx >= 0) selectedIdx else fallbackIdx
            monthStripState.scrollToItem((focusIdx - 3).coerceAtLeast(0))
        }
    }

    val isScreenActive = currentSubScreen == SubScreen.SPENDING_STREAK
    val listState = viewModel.rememberScreenLazyListState(
        screenOverride = SubScreen.SPENDING_STREAK
    )
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 68.dp,
        extraTopGap = 12.dp,
        bottomNavClearance = 36.dp,
        isActive = isScreenActive
    )

    // Prevent rapid double-taps from double-popping or double-pushing routes.
    var lastNavActionMs by remember { mutableLongStateOf(0L) }
    val safeBack: () -> Unit = {
        val now = SystemClock.elapsedRealtime()
        if (now - lastNavActionMs > 420L) {
            lastNavActionMs = now
            onBack()
        }
    }
    val safeOpenFilteredInsights: () -> Unit = {
        val now = SystemClock.elapsedRealtime()
        if (now - lastNavActionMs > 420L) {
            lastNavActionMs = now
            val (range, rangeLabel) = resolveActiveMonthExpenseRange(language)
            viewModel.openFilteredReports(
                category = null,
                dateRange = range,
                dateRangeLabel = rangeLabel,
                filterType = ActivityFilterType.EXPENSES
            )
        }
    }

    BackHandler(enabled = currentSubScreen == SubScreen.SPENDING_STREAK) {
        safeBack()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("spending_streak_screen")
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .recordFrostedBackdrop(
                    scrollLayout.backdropState,
                    listState,
                    scrollLayout.contentGraphicsLayer
                )
                .testTag("spending_streak_lazy_column"),
            contentPadding = PaddingValues(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                top = scrollLayout.contentPadding.calculateTopPadding(),
                bottom = scrollLayout.contentPadding.calculateBottomPadding()
            ),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sectionGap)
        ) {
            // 1. Summary Tiles: Current Streak | Best Streak | Daily Average
            item(key = "streak_summary_tiles") {
                val currentLabel = if (isBangla) "বর্তমান" else "Current"
                val bestLabel = if (isBangla) "সর্বোচ্চ" else "Best"
                val avgLabel = if (isBangla) "দৈনিক গড়" else "Daily Avg"

                val currentVal = formatStreakDurationLabel(summary.currentStreak, isBangla)
                val bestVal = formatStreakDurationLabel(summary.bestStreak, isBangla)
                val avgVal = if (!summary.hasExpenses) {
                    if (isBangla) "${currencySymbol}০" else "${currencySymbol}0"
                } else if (isBalanceVisible) {
                    CurrencyFormatter.format(summary.dailyAverage, currencySymbol, language = language)
                } else {
                    "••••••"
                }

                val currentAccent = when {
                    !summary.hasExpenses -> MaterialTheme.colorScheme.onSurfaceVariant
                    summary.currentStreak > 0 -> greenTint
                    else -> amberTint
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.rowGap)
                ) {
                    StreakSummaryTile(
                        label = currentLabel,
                        value = currentVal,
                        accentColor = currentAccent,
                        icon = Icons.Default.LocalFireDepartment,
                        isDarkTheme = isDarkTheme,
                        floatIcon = !summary.hasExpenses,
                        modifier = Modifier.weight(1f)
                    )
                    StreakSummaryTile(
                        label = bestLabel,
                        value = bestVal,
                        accentColor = primaryTint,
                        icon = Icons.Default.EmojiEvents,
                        isDarkTheme = isDarkTheme,
                        modifier = Modifier.weight(1f)
                    )
                    StreakSummaryTile(
                        label = avgLabel,
                        value = avgVal,
                        accentColor = primaryTint,
                        icon = Icons.Default.BarChart,
                        isDarkTheme = isDarkTheme,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 2. Today's Pace Indicator
            item(key = "streak_today_pace") {
                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("spending_streak_today_pace_card"),
                    cornerRadius = 20.dp,
                    elevation = 2.dp,
                    isDarkTheme = isDarkTheme
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = AppSpacing.cardPaddingHorizontal,
                                vertical = AppSpacing.cardPaddingVertical
                            ),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.rowGap)
                    ) {
                        val paceTitle = if (isBangla) "আজকের গতি" else "Today's Pace"
                        val statusLabel = when {
                            !summary.hasExpenses -> if (isBangla) "ব্যয় নেই" else "No data"
                            summary.isTodayUnderAverage -> if (isBangla) "নিয়ন্ত্রণে" else "On track"
                            else -> if (isBangla) "গড়ের উপরে" else "Over avg"
                        }
                        val statusColor = when {
                            !summary.hasExpenses -> MaterialTheme.colorScheme.onSurfaceVariant
                            summary.isTodayUnderAverage -> greenTint
                            else -> redTint
                        }
                        val todaySpentText = if (isBalanceVisible) {
                            CurrencyFormatter.format(summary.todaySpent, currencySymbol, language = language)
                        } else {
                            "••••••"
                        }
                        val avgBenchmarkText = if (isBalanceVisible) {
                            CurrencyFormatter.format(summary.dailyAverage, currencySymbol, language = language)
                        } else {
                            "••••••"
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = paceTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = bilingualFontFamily(paceTitle, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = statusColor.copy(alpha = if (isDarkTheme) 0.20f else 0.12f)
                                ) {
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(statusLabel, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 10.5.sp,
                                            color = statusColor
                                        ),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            if (summary.hasExpenses) {
                                val ratioText = "$todaySpentText / $avgBenchmarkText"
                                Text(
                                    text = ratioText,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = bilingualFontFamily(ratioText, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                        }

                        val rawProgress = if (summary.hasExpenses && summary.dailyAverage > 0.0) {
                            (summary.todaySpent / summary.dailyAverage).toFloat().coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        val animatedProgress by animateFloatAsState(
                            targetValue = rawProgress,
                            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                            label = "today_pace_progress"
                        )
                        val barColor = when {
                            !summary.hasExpenses -> primaryColor
                            !summary.isTodayUnderAverage -> ExpenseRed
                            rawProgress >= 0.75f -> Color(0xFFF59E0B)
                            else -> IncomeGreen
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(barColor.copy(alpha = if (isDarkTheme) 0.18f else 0.14f))
                        ) {
                            if (animatedProgress > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animatedProgress)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(barColor.copy(alpha = 0.85f), barColor)
                                            )
                                        )
                                )
                            }
                        }

                        val paceMessage = when {
                            !summary.hasExpenses -> if (isBangla) {
                                "দৈনিক গড় হিসাব করতে এই মাসে ব্যয় যোগ করুন।"
                            } else {
                                "Log expenses this month to track your daily average pace."
                            }
                            summary.isTodayUnderAverage -> {
                                val remText = if (isBalanceVisible) {
                                    CurrencyFormatter.format(summary.todayRemaining, currencySymbol, language = language)
                                } else {
                                    "••••••"
                                }
                                if (isBangla) {
                                    "স্ট্রিক ধরে রাখতে আজ আরও $remText পর্যন্ত ব্যয় করতে পারবেন"
                                } else {
                                    "$remText left today to keep your streak alive"
                                }
                            }
                            else -> {
                                val overText = if (isBalanceVisible) {
                                    CurrencyFormatter.format(summary.todayExceededBy, currencySymbol, language = language)
                                } else {
                                    "••••••"
                                }
                                if (isBangla) {
                                    "আজ দৈনিক গড়ের চেয়ে $overText বেশি ব্যয় হয়েছে"
                                } else {
                                    "Exceeded daily average by $overText today"
                                }
                            }
                        }
                        Text(
                            text = paceMessage,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = bilingualFontFamily(paceMessage, OutfitFontFamily),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (!summary.hasExpenses) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else if (summary.isTodayUnderAverage) {
                                    greenTint
                                } else {
                                    redTint
                                }
                            )
                        )
                    }
                }
            }

            // 3. Recent Day-by-Day Streak Tracker
            item(key = "streak_recent_days") {
                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("spending_streak_recent_days_card"),
                    cornerRadius = 20.dp,
                    elevation = 2.dp,
                    isDarkTheme = isDarkTheme
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = AppSpacing.cardPaddingHorizontal,
                                vertical = AppSpacing.cardPaddingVertical
                            ),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.rowGap)
                    ) {
                        val recentTitle = if (isBangla) "সাম্প্রতিক দিনসমূহ" else "Recent Days"
                        val monthCaption = remember(summary.activeMonthYearMillis, language) {
                            if (summary.activeMonthYearMillis > 0L) {
                                DateFormatter.localizeText(
                                    monthHeaderFormat.format(Date(summary.activeMonthYearMillis)),
                                    language
                                )
                            } else {
                                ""
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = recentTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = bilingualFontFamily(recentTitle, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                if (monthCaption.isNotEmpty()) {
                                    Text(
                                        text = monthCaption,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(monthCaption, OutfitFontFamily),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }
                            if (summary.totalDaysTracked > 0) {
                                val countBadge = if (isBangla) {
                                    val underBn = CurrencyFormatter.convertToBanglaDigits(summary.underAverageDaysCount.toString())
                                    val totalBn = CurrencyFormatter.convertToBanglaDigits(summary.totalDaysTracked.toString())
                                    "$totalBn দিনে $underBn দিন নিচে"
                                } else {
                                    "${summary.underAverageDaysCount}/${summary.totalDaysTracked} under avg"
                                }
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = primaryColor.copy(alpha = if (isDarkTheme) 0.18f else 0.10f)
                                ) {
                                    Text(
                                        text = countBadge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(countBadge, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.sp,
                                            color = primaryTint,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        if (!summary.hasExpenses || activeMonthDays.isEmpty()) {
                            val emptyDaysText = if (isBangla) {
                                "ব্যয় যোগ করলে সাম্প্রতিক দিনগুলোর তালিকা এখানে দেখাবে।"
                            } else {
                                "Your day-by-day streak breakdown will appear here once you log expenses."
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.rowGap)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = primaryColor.copy(alpha = if (isDarkTheme) 0.16f else 0.10f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = primaryTint,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .emptyStateIllustrationDrift(amplitudeDp = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = emptyDaysText,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = bilingualFontFamily(emptyDaysText, OutfitFontFamily),
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            // Full-month horizontally scrollable circular date strip (auto-scrolled to today/selected date)
                            LazyRow(
                                state = monthStripState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("spending_streak_month_date_strip"),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                            ) {
                                items(
                                    items = activeMonthDays,
                                    key = { it.dayOfMonth }
                                ) { day ->
                                    val isSelected = !day.isFuture && selectedDay?.dayOfMonth == day.dayOfMonth
                                    val statusBaseColor = if (day.isUnderAverage) IncomeGreen else ExpenseRed
                                    val statusAccentColor = if (day.isUnderAverage) greenTint else redTint
                                    val dayNum = if (isBangla) {
                                        CurrencyFormatter.convertToBanglaDigits(day.dayOfMonth.toString())
                                    } else {
                                        day.dayOfMonth.toString()
                                    }

                                    val circleFillColor = when {
                                        day.isFuture -> MaterialTheme.colorScheme.surfaceVariant.copy(
                                            alpha = if (isDarkTheme) 0.18f else 0.34f
                                        )
                                        isSelected -> lerp(
                                            BentoCardDefaults.containerColor(isDarkTheme),
                                            primaryColor,
                                            if (isDarkTheme) 0.28f else 0.14f
                                        )
                                        else -> statusBaseColor.copy(
                                            alpha = if (isDarkTheme) 0.15f else 0.09f
                                        )
                                    }
                                    val circleBorder = when {
                                        day.isFuture -> BorderStroke(
                                            0.75.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(
                                                alpha = if (isDarkTheme) 0.22f else 0.30f
                                            )
                                        )
                                        isSelected -> BorderStroke(
                                            1.8.dp,
                                            statusAccentColor
                                        )
                                        day.isToday -> BorderStroke(
                                            1.25.dp,
                                            primaryTint.copy(alpha = 0.72f)
                                        )
                                        else -> BorderStroke(
                                            0.9.dp,
                                            statusBaseColor.copy(alpha = if (isDarkTheme) 0.34f else 0.28f)
                                        )
                                    }
                                    val textColor = when {
                                        day.isFuture -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.32f)
                                        isSelected -> MaterialTheme.colorScheme.onSurface
                                        day.isToday -> MaterialTheme.colorScheme.onSurface
                                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(width = 40.dp, height = 48.dp)
                                            .clip(CircleShape)
                                            .clickable(enabled = !day.isFuture) {
                                                selectedDayOfMonth = day.dayOfMonth
                                            }
                                            .testTag("spending_streak_day_chip_${day.dayOfMonth}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = circleFillColor,
                                            border = circleBorder,
                                            shadowElevation = if (isSelected) 3.dp else 0.dp,
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = dayNum,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = bilingualFontFamily(dayNum, OutfitFontFamily),
                                                        fontSize = 12.sp,
                                                        lineHeight = 13.sp,
                                                        fontWeight = when {
                                                            isSelected -> FontWeight.ExtraBold
                                                            day.isToday -> FontWeight.Bold
                                                            day.isFuture -> FontWeight.Normal
                                                            else -> FontWeight.SemiBold
                                                        },
                                                        color = textColor,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    maxLines = 1
                                                )
                                                if (!day.isFuture) {
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Box(
                                                        modifier = Modifier
                                                            .size(if (isSelected) 4.5.dp else 3.5.dp)
                                                            .clip(CircleShape)
                                                            .background(statusAccentColor)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                                thickness = 0.75.dp
                            )

                            // Selected Day Detail Panel
                            if (selectedDay != null) {
                                val maxReference = maxOf(
                                    summary.dailyAverage,
                                    activeMonthDays.maxOfOrNull { it.spent } ?: 1.0,
                                    1.0
                                )
                                AnimatedContent(
                                    targetState = selectedDay,
                                    transitionSpec = {
                                        fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                                            fadeOut(tween(120, easing = FastOutSlowInEasing))
                                    },
                                    label = "selected_streak_day"
                                ) { day ->
                                    val rawDate = DateFormatter.localizeText(
                                        dayFormat.format(Date(day.dateMillis)),
                                        language
                                    )
                                    val dayLabel = if (day.isToday) {
                                        if (isBangla) "আজ · $rawDate" else "Today · $rawDate"
                                    } else {
                                        rawDate
                                    }
                                    val dayAmountStr = if (isBalanceVisible) {
                                        CurrencyFormatter.format(day.spent, currencySymbol, language = language)
                                    } else {
                                        "••••••"
                                    }
                                    val avgFormatted = if (isBalanceVisible) {
                                        CurrencyFormatter.format(summary.dailyAverage, currencySymbol, language = language)
                                    } else {
                                        "••••••"
                                    }
                                    val delta = kotlin.math.abs(summary.dailyAverage - day.spent)
                                    val deltaFormatted = if (isBalanceVisible) {
                                        CurrencyFormatter.format(delta, currencySymbol, language = language)
                                    } else {
                                        "••••••"
                                    }
                                    val statusColor = if (day.isUnderAverage) greenTint else redTint
                                    val statusBaseColor = if (day.isUnderAverage) IncomeGreen else ExpenseRed
                                    val statusTag = if (day.isUnderAverage) {
                                        if (isBangla) "গড়ের নিচে" else "Under avg"
                                    } else {
                                        if (isBangla) "গড়ের উপরে" else "Over avg"
                                    }
                                    val deltaLabel = if (day.isUnderAverage) {
                                        if (isBangla) "গড় থেকে $deltaFormatted কম" else "$deltaFormatted below avg"
                                    } else {
                                        if (isBangla) "গড় থেকে $deltaFormatted বেশি" else "$deltaFormatted above avg"
                                    }
                                    val barFill = (day.spent / maxReference).toFloat().coerceIn(0f, 1f)
                                    val pctOfAvg = if (summary.dailyAverage > 0.0) {
                                        ((day.spent / summary.dailyAverage) * 100).toInt()
                                    } else {
                                        0
                                    }
                                    val pctText = if (isBangla) {
                                        "গড়ের ${CurrencyFormatter.convertToBanglaDigits(pctOfAvg.toString())}%"
                                    } else {
                                        "$pctOfAvg% of avg"
                                    }

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .testTag("spending_streak_selected_day_detail"),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(statusBaseColor.copy(alpha = if (isDarkTheme) 0.20f else 0.12f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (day.isUnderAverage) Icons.Default.Check else Icons.Rounded.TrendingUp,
                                                    contentDescription = statusTag,
                                                    tint = statusColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }

                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = dayLabel,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontFamily = bilingualFontFamily(dayLabel, OutfitFontFamily),
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = deltaLabel,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontFamily = bilingualFontFamily(deltaLabel, OutfitFontFamily),
                                                        fontSize = 12.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Column(
                                                horizontalAlignment = Alignment.End,
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = dayAmountStr,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontFamily = bilingualFontFamily(dayAmountStr, OutfitFontFamily),
                                                        fontSize = 14.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = statusColor,
                                                        fontFeatureSettings = "tnum"
                                                    )
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = statusBaseColor.copy(alpha = if (isDarkTheme) 0.18f else 0.10f)
                                                ) {
                                                    Text(
                                                        text = statusTag,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = bilingualFontFamily(statusTag, OutfitFontFamily),
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = statusColor
                                                        ),
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(
                                                        alpha = if (isDarkTheme) 0.42f else 0.58f
                                                    )
                                                )
                                        ) {
                                            if (barFill > 0f) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(barFill)
                                                        .fillMaxHeight()
                                                        .clip(CircleShape)
                                                        .background(statusBaseColor)
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val avgCaption = if (isBangla) "দৈনিক গড়: $avgFormatted" else "Daily avg: $avgFormatted"
                                            Text(
                                                text = avgCaption,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = bilingualFontFamily(avgCaption, OutfitFontFamily),
                                                    fontSize = 11.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontFeatureSettings = "tnum"
                                                )
                                            )
                                            Text(
                                                text = pctText,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = bilingualFontFamily(pctText, OutfitFontFamily),
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = statusColor,
                                                    fontFeatureSettings = "tnum"
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Action Button: View Full Insights (pushes Filtered Reports above Spending Streak)
            item(key = "streak_view_full_insights") {
                val insightsBtnLabel = if (isBangla) "বিস্তারিত ইনসাইটস দেখুন" else "View Full Insights"
                Surface(
                    shape = CircleShape,
                    color = primaryColor.copy(alpha = if (isDarkTheme) 0.18f else 0.10f),
                    border = BorderStroke(
                        1.dp,
                        primaryColor.copy(alpha = if (isDarkTheme) 0.34f else 0.24f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .height(50.dp)
                        .clip(CircleShape)
                        .clickable(onClick = safeOpenFilteredInsights)
                        .testTag("spending_streak_view_insights_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = null,
                            tint = primaryTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = insightsBtnLabel,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = bilingualFontFamily(insightsBtnLabel, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = primaryTint
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                            contentDescription = null,
                            tint = primaryTint,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }

        // Liquid Glass Fixed Header with status-bar/cutout inset & scroll-beneath frost
        val titleText = if (isBangla) "ব্যয় নিয়ন্ত্রণ স্ট্রিক" else "Spending streak"
        val subtitleText = if (isBangla) {
            "দৈনিক গড় ব্যয়ের নিচে থাকার ধারাবাহিকতা"
        } else {
            "Days under your daily spending average"
        }
        val backDesc = if (isBangla) "ফিরে যান" else "Back"

        val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val headerScrimAlpha by animateFloatAsState(
            targetValue = if (scrollLayout.targetGlassProgress > 0.01f) 0.94f else 0f,
            animationSpec = tween(durationMillis = 160),
            label = "spending_streak_header_scrim_alpha"
        )
        val headerScrimColor = MaterialTheme.colorScheme.background

        ScrollAwareFixedHeader(
            layoutState = scrollLayout,
            modifier = Modifier.zIndex(10f),
            testTag = "spending_streak_header"
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerScrimColor.copy(alpha = headerScrimAlpha))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppSpacing.screenHorizontal, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (isDarkTheme) {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                } else {
                                    Color.White.copy(alpha = 0.90f)
                                }
                            )
                            .border(
                                0.75.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f),
                                CircleShape
                            )
                            .clickable(onClick = safeBack)
                            .testTag("spending_streak_back_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = backDesc,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Surface(
                        shape = CircleShape,
                        color = if (isDarkTheme) Color(0xFFFB923C).copy(alpha = 0.18f) else Color(0xFFFFEDD5),
                        border = BorderStroke(
                            0.75.dp,
                            if (isDarkTheme) Color(0xFFFB923C).copy(alpha = 0.30f) else Color(0xFFFED7AA)
                        ),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = "🔥", fontSize = 18.sp)
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = bilingualFontFamily(titleText, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.5.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = bilingualFontFamily(subtitleText, OutfitFontFamily),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (statusBarTopPadding > 0.dp && headerScrimAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(statusBarTopPadding)
                    .zIndex(11f)
                    .background(headerScrimColor.copy(alpha = headerScrimAlpha))
            )
        }
    }
}

@Composable
private fun StreakSummaryTile(
    label: String,
    value: String,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isDarkTheme: Boolean,
    floatIcon: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tileShape = RoundedCornerShape(18.dp)
    val baseSurface = BentoCardDefaults.containerColor(isDarkTheme)
    val tileBg = lerp(baseSurface, accentColor, if (isDarkTheme) 0.10f else 0.05f)
    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            if (isDarkTheme) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.90f),
            accentColor.copy(alpha = if (isDarkTheme) 0.22f else 0.16f)
        )
    )

    Surface(
        shape = tileShape,
        color = tileBg,
        border = BorderStroke(1.dp, borderBrush),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AppSpacing.cardPaddingHorizontal,
                    vertical = AppSpacing.cardPaddingVertical
                ),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.progressGap)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier
                        .size(14.dp)
                        .emptyStateIllustrationDrift(enabled = floatIcon, amplitudeDp = 4.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    maxLines = 2
                )
            }
            val valueFontSize = when {
                value.length > 9 -> 13.sp
                value.length > 6 -> 14.sp
                else -> 15.5.sp
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = bilingualFontFamily(value, OutfitFontFamily),
                    fontSize = valueFontSize,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 2
            )
        }
    }
}
