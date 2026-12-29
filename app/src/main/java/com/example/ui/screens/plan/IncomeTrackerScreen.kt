package com.example.ui.screens.plan

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.ui.MainViewModel
import com.example.ui.components.AppSpacing
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.TranslucentCard
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.AppHaptics
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.FinancialReportAnalytics
import com.example.ui.util.IncomeStreamItem
import com.example.ui.util.LocalHapticsEnabled
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private data class IncomePeriodOption(
    val key: String,
    val label: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncomeTrackerScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsState()
    val widgetSettings by viewModel.widgetSettings.collectAsState()
    val hideBalance = widgetSettings.hideBalance
    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBn = language == AppLanguage.BANGLA
    val currencySymbol = settings?.currencySymbol ?: "৳"
    val transactions by viewModel.transactions.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val incomeAccent = semanticIncomeColor(isDark)
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    var selectedPeriod by remember { mutableStateOf("6M") } // "3M", "6M", "1Y", "Last Year", "Custom"
    var customStartMs by remember { mutableStateOf<Long?>(null) }
    var customEndMs by remember { mutableStateOf<Long?>(null) }
    var showDateRangePicker by remember { mutableStateOf(false) }
    var selectedStream by remember { mutableStateOf<IncomeStreamItem?>(null) }

    BackHandler(enabled = selectedStream == null && !showDateRangePicker, onBack = onBack)

    val accountsById = remember(accounts) { accounts.associateBy { it.id } }

    val periodOptions = remember(language) {
        listOf(
            IncomePeriodOption("3M", if (isBn) "৩ মাস" else "3M"),
            IncomePeriodOption("6M", if (isBn) "৬ মাস" else "6M"),
            IncomePeriodOption("1Y", if (isBn) "১ বছর" else "1Y"),
            IncomePeriodOption("Last Year", AppStrings.t("last_year", language)),
            IncomePeriodOption("Custom", AppStrings.t("custom", language))
        )
    }

    val activePeriodLabel = remember(selectedPeriod, periodOptions) {
        periodOptions.firstOrNull { it.key == selectedPeriod }?.label ?: selectedPeriod
    }

    val summary = remember(transactions, selectedPeriod, customStartMs, customEndMs) {
        FinancialReportAnalytics.computeIncomeTracker(
            transactions = transactions,
            period = selectedPeriod,
            customStartMs = customStartMs,
            customEndMs = customEndMs
        )
    }

    val customRangeLabel = remember(customStartMs, customEndMs, language) {
        val start = customStartMs
        val end = customEndMs
        if (start != null && end != null) {
            formatIncomeCustomRangeLabel(start, end)
        } else {
            null
        }
    }

    val listState = viewModel.rememberScreenLazyListState(
        screenOverride = com.example.ui.SubScreen.INCOME_TRACKER
    )
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 64.dp,
        extraTopGap = 8.dp,
        bottomNavClearance = 30.dp
    )

    if (showDateRangePicker) {
        val initialStartUtc = customStartMs?.let { localMillisToUtcMidnight(it) }
        val initialEndUtc = customEndMs?.let { localMillisToUtcMidnight(it) }
        IncomeDateRangePickerDialog(
            initialStartUtcMillis = initialStartUtc,
            initialEndUtcMillis = initialEndUtc,
            language = language,
            isDark = isDark,
            onConfirm = { minUtc, maxUtc ->
                customStartMs = utcMidnightToLocalStartOfDay(minUtc)
                customEndMs = utcMidnightToLocalEndOfDay(maxUtc)
                selectedPeriod = "Custom"
                showDateRangePicker = false
            },
            onDismiss = { showDateRangePicker = false }
        )
    }

    val activeStream = selectedStream
    if (activeStream != null) {
        IncomeStreamDetailsSheet(
            stream = activeStream,
            periodBadgeLabel = if (selectedPeriod == "Custom" && customRangeLabel != null) customRangeLabel else activePeriodLabel,
            categories = categories,
            accountsById = accountsById,
            trendMonths = summary.trendMonths,
            currencySymbol = currencySymbol,
            language = language,
            hideBalance = hideBalance,
            isDark = isDark,
            onTransactionClick = { tx ->
                AppHaptics.performTap(view, hapticsEnabled)
                selectedStream = null
                viewModel.openEditTransaction(tx)
            },
            onDismiss = { selectedStream = null }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .recordFrostedBackdrop(
                    scrollLayout.backdropState,
                    listState,
                    scrollLayout.contentGraphicsLayer
                )
                .testTag("income_tracker_lazy_column"),
            contentPadding = PaddingValues(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                top = scrollLayout.contentPadding.calculateTopPadding(),
                bottom = scrollLayout.contentPadding.calculateBottomPadding()
            )
        ) {
            // 1. Time-Range Filter Row (3M, 6M, 1Y, Last Year, Custom)
            item(key = "income_period_filters") {
                Column(modifier = Modifier.padding(bottom = 12.dp)) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("income_period_filter_row")
                    ) {
                        items(periodOptions, key = { it.key }) { option ->
                            val isSelected = selectedPeriod == option.key
                            val pillBg = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                isDark -> BentoCardDefaults.containerColor(isDarkTheme = true).copy(alpha = 0.85f)
                                else -> Color.White.copy(alpha = 0.90f)
                            }
                            val pillBorder = when {
                                isSelected -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                                isDark -> BorderStroke(0.75.dp, Color.White.copy(alpha = 0.12f))
                                else -> BorderStroke(0.75.dp, Color(0xFF0F172A).copy(alpha = 0.08f))
                            }
                            val textColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        AppHaptics.performTap(view, hapticsEnabled)
                                        if (option.key == "Custom") {
                                            showDateRangePicker = true
                                        } else {
                                            selectedPeriod = option.key
                                        }
                                    }
                                    .testTag("income_period_${option.key.lowercase(Locale.US).replace(' ', '_')}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = pillBg,
                                    border = pillBorder
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (option.key == "Custom") {
                                            Icon(
                                                imageVector = Icons.Default.DateRange,
                                                contentDescription = null,
                                                tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(13.5.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                        }
                                        Text(
                                            text = option.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = bilingualFontFamily(option.label, OutfitFontFamily),
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = textColor,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Compact selected date range badge when Custom is active
                    if (selectedPeriod == "Custom" && customRangeLabel != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = CircleShape,
                            color = incomeAccent.copy(alpha = if (isDark) 0.16f else 0.10f),
                            border = BorderStroke(0.75.dp, incomeAccent.copy(alpha = if (isDark) 0.34f else 0.28f)),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    AppHaptics.performTap(view, hapticsEnabled)
                                    showDateRangePicker = true
                                }
                                .testTag("income_custom_range_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = null,
                                    tint = incomeAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = customRangeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(customRangeLabel, OutfitFontFamily),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = incomeAccent,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // 2. Layered Emerald Wave Total Income Hero Card
            item(key = "total_income_card") {
                IncomeTotalHeroCard(
                    summary = summary,
                    periodBadgeLabel = activePeriodLabel,
                    currencySymbol = currencySymbol,
                    language = language,
                    hideBalance = hideBalance,
                    isDark = isDark
                )
            }

            // 3. Monthly Income Trend Section
            item(key = "income_trend_section") {
                Spacer(modifier = Modifier.height(AppSpacing.sectionGap))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShowChart,
                            contentDescription = null,
                            tint = incomeAccent,
                            modifier = Modifier.size(19.dp)
                        )
                        val trendTitle = AppStrings.t("monthly_income_trend", language)
                        Text(
                            text = trendTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = bilingualFontFamily(trendTitle, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        )
                    }

                    val periodCountLabel = if (isBn) {
                        "${CurrencyFormatter.convertToBanglaDigits(summary.monthsCount.toString())} মাস"
                    } else {
                        "${summary.monthsCount} ${if (summary.monthsCount == 1) "mo" else "mos"}"
                    }
                    Text(
                        text = periodCountLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = bilingualFontFamily(periodCountLabel, OutfitFontFamily),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                            fontFeatureSettings = "tnum"
                        )
                    )
                }

                Spacer(modifier = Modifier.height(AppSpacing.headerToCardGap))

                IncomeTrendCard(
                    summary = summary,
                    currencySymbol = currencySymbol,
                    language = language,
                    hideBalance = hideBalance,
                    isDark = isDark
                )
            }

            // 4. Compact, Clickable Income Streams Section
            item(key = "income_streams_header") {
                Spacer(modifier = Modifier.height(AppSpacing.sectionGap))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalance,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        val streamsTitle = AppStrings.t("income_streams", language)
                        Text(
                            text = streamsTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = bilingualFontFamily(streamsTitle, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        )
                    }

                    if (summary.incomeStreams.isNotEmpty()) {
                        val streamsCountStr = if (isBn) {
                            "${CurrencyFormatter.convertToBanglaDigits(summary.incomeStreams.size.toString())}টি উৎস"
                        } else {
                            "${summary.incomeStreams.size} ${if (summary.incomeStreams.size == 1) "source" else "sources"}"
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.16f else 0.09f)
                        ) {
                            Text(
                                text = streamsCountStr,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(streamsCountStr, OutfitFontFamily),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontFeatureSettings = "tnum"
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(AppSpacing.headerToCardGap))
            }

            if (summary.incomeStreams.isEmpty()) {
                item(key = "income_streams_empty") {
                    TranslucentCard(
                        cornerRadius = BentoCardDefaults.CompactCornerRadius,
                        isDarkTheme = isDark,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Payments,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val emptyTitle = if (isBn) "কোনো আয়ের উৎস পাওয়া যায়নি" else "No income streams recorded yet"
                            val emptyDesc = if (isBn) {
                                "নির্বাচিত সময়সীমার মধ্যে আয়ের লেনদেন যোগ করুন"
                            } else {
                                "Log income transactions to track sources, regularity, and share."
                            }
                            Text(
                                text = emptyTitle,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = bilingualFontFamily(emptyTitle, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = emptyDesc,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = bilingualFontFamily(emptyDesc, OutfitFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(summary.incomeStreams, key = { it.title }) { stream ->
                    IncomeStreamBentoCard(
                        stream = stream,
                        categories = categories,
                        currencySymbol = currencySymbol,
                        language = language,
                        hideBalance = hideBalance,
                        isDark = isDark,
                        onClick = { selectedStream = stream },
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }
            }

            item(key = "income_tracker_bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        ScrollAwareFixedHeader(
            layoutState = scrollLayout,
            testTag = "income_tracker_fixed_header"
        ) {
            val headerBtnBg = if (isDark) {
                Color.White.copy(alpha = 0.10f)
            } else {
                Color.White.copy(alpha = 0.78f)
            }
            val headerBtnBorder = if (isDark) {
                BorderStroke(0.75.dp, Color.White.copy(alpha = 0.18f))
            } else {
                BorderStroke(0.75.dp, Color(0xFF0F172A).copy(alpha = 0.09f))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.screenHorizontal, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable {
                            AppHaptics.performTap(view, hapticsEnabled)
                            onBack()
                        }
                        .testTag("income_tracker_back_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = headerBtnBg,
                        border = headerBtnBorder,
                        modifier = Modifier.size(40.dp)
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
                }

                Spacer(modifier = Modifier.width(12.dp))

                val screenTitle = AppStrings.t("income_tracker", language)
                Text(
                    text = screenTitle,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = bilingualFontFamily(screenTitle, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

private fun localMillisToUtcMidnight(localMillis: Long): Long {
    val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH),
            localCal.get(Calendar.DAY_OF_MONTH),
            0,
            0,
            0
        )
    }
    return utcCal.timeInMillis
}

private fun utcMidnightToLocalStartOfDay(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    val localCal = Calendar.getInstance().apply {
        clear()
        set(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH),
            utcCal.get(Calendar.DAY_OF_MONTH),
            0,
            0,
            0
        )
        set(Calendar.MILLISECOND, 0)
    }
    return localCal.timeInMillis
}

private fun utcMidnightToLocalEndOfDay(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    val localCal = Calendar.getInstance().apply {
        clear()
        set(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH),
            utcCal.get(Calendar.DAY_OF_MONTH),
            23,
            59,
            59
        )
        set(Calendar.MILLISECOND, 999)
    }
    return localCal.timeInMillis
}

private fun formatIncomeCustomRangeLabel(startMs: Long, endMs: Long): String {
    val sCal = Calendar.getInstance().apply { timeInMillis = startMs }
    val eCal = Calendar.getInstance().apply { timeInMillis = endMs }
    val sameYear = sCal.get(Calendar.YEAR) == eCal.get(Calendar.YEAR)
    val startFmt = if (sameYear) {
        SimpleDateFormat("MMM d", Locale.US)
    } else {
        SimpleDateFormat("MMM d, yyyy", Locale.US)
    }
    val endFmt = SimpleDateFormat("MMM d, yyyy", Locale.US)
    return "${startFmt.format(Date(startMs))} – ${endFmt.format(Date(endMs))}"
}
