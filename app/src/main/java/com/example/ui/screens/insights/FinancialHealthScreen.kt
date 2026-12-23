package com.example.ui.screens.insights

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.backup.FinancialIntegrityValidator
import com.example.data.local.UserSettingsPreferences
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.DebtEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.AppLanguage
import com.example.data.model.TransactionType
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.TranslucentCard
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.navigation.rememberScreenLazyListState
import com.example.ui.screens.transaction.CategorySelectionSheetStyle
import com.example.ui.screens.transaction.DisableSheetForceDark
import com.example.ui.screens.transaction.SheetHeaderCircleActionButton
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Helper resolving the active billing/calendar month as an InsightsDateRange.
 */
fun resolveActiveHealthDateRange(): InsightsDateRange {
    val (refYear, refMonth) = FinancialIntegrityValidator.resolveActiveYearMonth()
    val startCal = Calendar.getInstance().apply {
        set(Calendar.YEAR, refYear)
        set(Calendar.MONTH, refMonth)
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val endCal = Calendar.getInstance().apply {
        set(Calendar.YEAR, refYear)
        set(Calendar.MONTH, refMonth)
        set(Calendar.DAY_OF_MONTH, startCal.getActualMaximum(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }
    val labelEn = java.text.SimpleDateFormat("MMMM yyyy", java.util.Locale.US).format(startCal.time)
    val labelBn = CurrencyFormatter.convertToBanglaDigits(labelEn)
    return InsightsDateRange(
        startMillis = startCal.timeInMillis,
        endMillis = endCal.timeInMillis,
        formattedDisplay = labelEn,
        formattedDisplayBn = labelBn
    )
}

@Composable
fun FinancialHealthScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentSubScreen by viewModel.currentSubScreen.collectAsState()
    BackHandler(enabled = currentSubScreen == SubScreen.FINANCIAL_HEALTH, onBack = onBack)

    val transactions by viewModel.transactions.collectAsState()
    val budgets by viewModel.budgets.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val debts by viewModel.debts.collectAsState()
    val savingsGoals by viewModel.savingsGoals.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBn = language == AppLanguage.BANGLA
    val currencySymbol = settings?.currencySymbol ?: "৳"
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)

    var showScoreReportSheet by remember { mutableStateOf(false) }
    var showSpendingReportSheet by remember { mutableStateOf(false) }

    val dateRange = remember(transactions, budgets) { resolveActiveHealthDateRange() }
    val health = remember(transactions, budgets, accounts, debts, savingsGoals, dateRange, language) {
        InsightsCalculator.calculateFinancialHealth(
            transactions = transactions,
            budgets = budgets,
            dateRange = dateRange,
            language = language,
            accounts = accounts,
            debts = debts,
            savingsGoals = savingsGoals,
            allTransactions = transactions
        )
    }

    val listState = viewModel.rememberScreenLazyListState(screenOverride = SubScreen.FINANCIAL_HEALTH)
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 68.dp,
        extraTopGap = 6.dp
    )

    val scoreColor = when {
        !health.hasActivity -> MaterialTheme.colorScheme.outlineVariant
        health.score >= 85 -> IncomeGreen
        health.score >= 70 -> MaterialTheme.colorScheme.primary
        health.score >= 50 -> Color(0xFFF59E0B)
        else -> ExpenseRed
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("financial_health_screen")
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .recordFrostedBackdrop(
                    scrollLayout.backdropState,
                    listState,
                    scrollLayout.contentGraphicsLayer
                ),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = scrollLayout.contentPadding.calculateTopPadding(),
                bottom = scrollLayout.contentPadding.calculateBottomPadding() + 22.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Hero Score Ring Card (tap opens Score & Grade Report)
            item(key = "fh_hero_card") {
                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fh_hero_score_card"),
                    cornerRadius = BentoCardDefaults.CornerRadius,
                    isDarkTheme = isDark,
                    onClick = { showScoreReportSheet = true }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(82.dp)
                            ) {
                                CircularProgressIndicator(
                                    progress = { if (health.hasActivity) (health.score / 100f).coerceIn(0f, 1f) else 0f },
                                    modifier = Modifier.fillMaxSize(),
                                    color = scoreColor,
                                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (health.hasActivity) 0.10f else 0.06f),
                                    strokeWidth = 8.dp
                                )
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = if (health.hasActivity) {
                                            if (isBn) CurrencyFormatter.convertToBanglaDigits(health.score.toString()) else "${health.score}"
                                        } else "--",
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 24.sp,
                                            color = if (health.hasActivity) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                                            },
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                    if (health.hasActivity) {
                                        Text(
                                            text = if (isBn) "/১০০" else "/100",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.5.sp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f)
                                            )
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = scoreColor.copy(alpha = if (isDark) 0.22f else 0.14f)
                                    ) {
                                        val gradeText = if (health.hasActivity) {
                                            "${if (isBn) health.ratingBn else health.rating} · ${health.letterGrade}"
                                        } else {
                                            if (isBn) health.ratingBn else health.rating
                                        }
                                        Text(
                                            text = gradeText,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = scoreColor,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                        )
                                    }
                                    if (health.isCappedByCompleteness) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFFF59E0B).copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = if (isBn) {
                                                    "সীমা ${CurrencyFormatter.convertToBanglaDigits(health.scoreCap.toString())}"
                                                } else {
                                                    "Cap ${health.scoreCap}"
                                                },
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(5.dp))

                                Text(
                                    text = if (isBn) health.explanationBn else health.explanation,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                                        lineHeight = 17.sp
                                    )
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (isBn) "স্কোর ও গ্রেড রিপোর্ট দেখুন" else "View Score & Grade Report",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Auditable Sub-Score Breakdown (35 / 30 / 25 / 10)
            item(key = "fh_subscores_card") {
                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fh_subscores_card"),
                    cornerRadius = BentoCardDefaults.CornerRadius,
                    isDarkTheme = isDark
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isBn) "স্কোর বিভাজন (১০০ পয়েন্ট)" else "Score Breakdown (100 pts)",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            )
                            if (health.hasActivity) {
                                Text(
                                    text = if (isBn) {
                                        "মোট ${CurrencyFormatter.convertToBanglaDigits(health.rawScoreUncapped.toString())}/১০০"
                                    } else {
                                        "Raw ${health.rawScoreUncapped}/100"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            } else {
                                Text(
                                    text = if (isBn) "তথ্যের অপেক্ষায়" else "Awaiting data",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.44f),
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                        }

                        health.subScores.forEachIndexed { idx, sub ->
                            val ratio = if (sub.maxPoints > 0) (sub.pointsEarned.toFloat() / sub.maxPoints.toFloat()).coerceIn(0f, 1f) else 0f
                            val barColor = when {
                                !health.hasActivity || !sub.hasData -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                ratio >= 0.8f -> IncomeGreen
                                ratio >= 0.55f -> MaterialTheme.colorScheme.primary
                                else -> ExpenseRed
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = if (isBn) sub.labelBn else sub.label,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.5.sp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (health.hasActivity) 1f else 0.72f)
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (health.hasActivity) 0.6f else 0.38f)
                                        ) {
                                            Text(
                                                text = "${if (isBn) CurrencyFormatter.convertToBanglaDigits(sub.weightPct.toString()) else sub.weightPct}%",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (health.hasActivity) 1f else 0.65f),
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    val ptsText = if (health.hasActivity) {
                                        if (isBn) {
                                            "${CurrencyFormatter.convertToBanglaDigits(sub.pointsEarned.toString())}/${CurrencyFormatter.convertToBanglaDigits(sub.maxPoints.toString())}"
                                        } else {
                                            "${sub.pointsEarned}/${sub.maxPoints}"
                                        }
                                    } else {
                                        if (isBn) {
                                            "--/${CurrencyFormatter.convertToBanglaDigits(sub.maxPoints.toString())}"
                                        } else {
                                            "--/${sub.maxPoints}"
                                        }
                                    }
                                    Text(
                                        text = ptsText,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (health.hasActivity) FontWeight.Bold else FontWeight.Medium,
                                            color = barColor,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                                if (health.hasActivity) {
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.5.dp)
                                            .clip(CircleShape),
                                        color = barColor,
                                        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(2.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.055f))
                                    )
                                }
                                Text(
                                    text = if (isBn) sub.detailBn else sub.detail,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (health.hasActivity) 0.62f else 0.48f),
                                        fontSize = 11.5.sp
                                    )
                                )
                            }
                            if (idx < health.subScores.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                                    thickness = 0.5.dp
                                )
                            }
                        }
                    }
                }
            }

            // 3. Data Completeness Notice (shown whenever key pillars are missing/empty)
            if (health.missingDataNotes.isNotEmpty()) {
                item(key = "fh_data_completeness") {
                    Surface(
                        shape = RoundedCornerShape(BentoCardDefaults.CompactCornerRadius),
                        color = if (isDark) Color(0xFF2D2514).copy(alpha = 0.72f) else Color(0xFFFFFBEB),
                        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = if (isDark) 0.35f else 0.30f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fh_data_completeness_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isBn) "তথ্য সম্পূর্ণতা নোট" else "Data Completeness Note",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color(0xFFFDE68A) else Color(0xFF92400E)
                                    )
                                )
                            }
                            val notes = if (isBn) health.missingDataNotesBn else health.missingDataNotes
                            notes.forEach { note ->
                                Text(
                                    text = "• $note",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = if (isDark) Color(0xFFFEF3C7).copy(alpha = 0.85f) else Color(0xFF78350F),
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp
                                    )
                                )
                            }
                            if (health.activeSavingsGoalsCount == 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFF59E0B).copy(alpha = 0.18f),
                                    onClick = { viewModel.openAllSavingsGoals() },
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Flag,
                                            contentDescription = null,
                                            tint = if (isDark) Color(0xFFFBBF24) else Color(0xFF92400E),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (isBn) "সঞ্চয় লক্ষ্য খুলুন" else "Open Savings Goals",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color(0xFFFDE68A) else Color(0xFF92400E)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Separate Entry: Spending Intelligence Report (distinct from Score & Grade Report)
            item(key = "fh_spending_intel_entry") {
                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fh_open_spending_intelligence_card"),
                    cornerRadius = BentoCardDefaults.CompactCornerRadius,
                    isDarkTheme = isDark,
                    onClick = { showSpendingReportSheet = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.12f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "ব্যয় বুদ্ধিমত্তা রিপোর্ট" else "Spending Intelligence Report",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (isBn) "খরচের খাত, নিয়মিত বিল ও গতি" else "Drivers, recurring load & pace",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                                    fontSize = 11.5.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }

        ScrollAwareFixedHeader(
            layoutState = scrollLayout,
            testTag = "financial_health_fixed_header"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.85f),
                    shadowElevation = if (isDark) 0.dp else 1.dp,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("financial_health_back_button"),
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
                        text = if (isBn) "আর্থিক স্বাস্থ্য" else "Financial Health",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    )
                    Text(
                        text = if (isBn) "বাস্তবিক স্কোর ও তথ্য সম্পূর্ণতা" else "Calibrated score & data completeness",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f),
                            fontSize = 11.5.sp
                        )
                    )
                }
            }
        }
    }

    if (showScoreReportSheet) {
        ScoreAndGradeReportSheet(
            health = health,
            language = language,
            onDismiss = { showScoreReportSheet = false }
        )
    }
    if (showSpendingReportSheet) {
        SpendingIntelligenceReportSheet(
            transactions = transactions,
            budgets = budgets,
            currencySymbol = currencySymbol,
            language = language,
            isBalanceVisible = true,
            onDismiss = { showSpendingReportSheet = false }
        )
    }
}

/**
 * Dedicated Score & Grade Report bottom sheet (weights, grade thresholds, cap explanation,
 * and concrete steps to reach 95–100).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoreAndGradeReportSheet(
    health: FinancialHealthData,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val isBn = language == AppLanguage.BANGLA
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val sheetBg = if (isDark) Color(0xFF141824) else Color(0xFFF8FAFC)
    val cardBg = if (isDark) Color(0xFF1E2433).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.92f)
    val border = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0x186366F1)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetBg,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color.White.copy(alpha = 0.22f) else Color(0xFFCBD5E1))
            )
        }
    ) {
        DisableSheetForceDark()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(top = 2.dp, bottom = 20.dp)
                .testTag("score_and_grade_report_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.20f else 0.12f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.HealthAndSafety,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) "স্কোর ও গ্রেড রিপোর্ট" else "Score & Grade Report",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = if (health.hasActivity) {
                            "${if (isBn) CurrencyFormatter.convertToBanglaDigits(health.score.toString()) else health.score}/100 • ${if (isBn) health.ratingBn else health.rating} · ${health.letterGrade}"
                        } else {
                            if (isBn) "চলতি মাসে এখনো তথ্য নেই" else "No activity yet this period"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SheetHeaderCircleActionButton(
                    icon = CategorySelectionSheetStyle.HighContrastCloseIcon,
                    contentDescription = AppStrings.t("close", language),
                    isDark = isDark,
                    onClick = onDismiss,
                    testTag = "score_report_close_button"
                )
            }

            // Formula Weights Table
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                border = BorderStroke(1.dp, border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isBn) "সূত্রের ওজন (মোট ১০০%)" else "Scoring Weights (100% Total)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    health.subScores.forEach { sub ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) sub.labelBn else sub.label,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = if (isBn) sub.detailBn else sub.detail,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f),
                                        fontSize = 11.sp
                                    )
                                )
                            }
                            Text(
                                text = if (health.hasActivity) {
                                    "${sub.pointsEarned}/${sub.maxPoints} (${sub.weightPct}%)"
                                } else {
                                    if (isBn) "${CurrencyFormatter.convertToBanglaDigits(sub.weightPct.toString())}% ওজন" else "${sub.weightPct}% weight"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (health.hasActivity) FontWeight.Bold else FontWeight.Medium,
                                    color = if (health.hasActivity) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }
                    if (health.isCappedByCompleteness) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        Text(
                            text = if (isBn) {
                                "অসম্পূর্ণ প্রোফাইলের কারণে সর্বোচ্চ স্কোর ${CurrencyFormatter.convertToBanglaDigits(health.scoreCap.toString())}-এ সীমাবদ্ধ (মূল স্কোর ${CurrencyFormatter.convertToBanglaDigits(health.rawScoreUncapped.toString())})।"
                            } else {
                                "Completeness cap applied: raw ${health.rawScoreUncapped}/100 clamped to max ${health.scoreCap}/100 until missing data is tracked."
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }

            // Grade Thresholds
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                border = BorderStroke(1.dp, border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = if (isBn) "গ্রেড সীমা" else "Grade Thresholds",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    val rows = listOf(
                        Triple("A", if (isBn) "চমৎকার" else "Excellent", if (isBn) "৮৫ – ১০০" else "85 – 100") to IncomeGreen,
                        Triple("B", if (isBn) "ভালো" else "Good", if (isBn) "৭০ – ৮৪" else "70 – 84") to MaterialTheme.colorScheme.primary,
                        Triple("C", if (isBn) "মোটামুটি" else "Fair", if (isBn) "৫০ – ৬৯" else "50 – 69") to Color(0xFFF59E0B),
                        Triple("D", if (isBn) "মনোযোগ প্রয়োজন" else "Needs Attention", if (isBn) "১ – ৪৯" else "1 – 49") to ExpenseRed
                    )
                    rows.forEach { (triple, col) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${triple.first} • ${triple.second}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = col
                                )
                            )
                            Text(
                                text = triple.third,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }
                }
            }

            // Steps to reach 95–100
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                border = BorderStroke(1.dp, border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isBn) "৯৫–১০০ স্কোরে পৌঁছানোর করণীয়" else "Steps to Reach 95–100",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    val steps = if (isBn) health.nextGradeStepsBn else health.nextGradeSteps
                    steps.forEach { step ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = IncomeGreen,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(15.dp)
                            )
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                    lineHeight = 18.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Distinct Spending Intelligence Report bottom sheet (MoM delta, top spending drivers,
 * recurring commitment impact, and daily burn-rate / budget pace warnings).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpendingIntelligenceReportSheet(
    transactions: List<TransactionEntity>,
    budgets: List<BudgetEntity>,
    currencySymbol: String,
    language: AppLanguage,
    isBalanceVisible: Boolean = true,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isBn = language == AppLanguage.BANGLA
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val sheetBg = if (isDark) Color(0xFF141824) else Color(0xFFF8FAFC)
    val cardBg = if (isDark) Color(0xFF1E2433).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.92f)
    val border = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0x186366F1)

    val report = remember(transactions, budgets, context) {
        val (refYear, refMonth) = FinancialIntegrityValidator.resolveActiveYearMonth()
        val prevCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, refYear)
            set(Calendar.MONTH, refMonth)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -1)
        }
        val prevYear = prevCal.get(Calendar.YEAR)
        val prevMonth = prevCal.get(Calendar.MONTH)

        val thisExpenses = transactions.filter {
            FinancialIntegrityValidator.isEligibleExpense(it) &&
                FinancialIntegrityValidator.isInYearMonth(it.timestamp, refYear, refMonth)
        }
        val lastExpenses = transactions.filter {
            FinancialIntegrityValidator.isEligibleExpense(it) &&
                FinancialIntegrityValidator.isInYearMonth(it.timestamp, prevYear, prevMonth)
        }
        val thisTotal = thisExpenses.sumOf { it.amount }
        val lastTotal = lastExpenses.sumOf { it.amount }
        val momDeltaPct = if (lastTotal > 0.0) (((thisTotal - lastTotal) / lastTotal) * 100.0).roundToInt() else null

        val topDrivers = thisExpenses
            .groupBy { it.category.ifBlank { "Other" } }
            .map { (cat, list) -> cat to list.sumOf { it.amount } }
            .sortedByDescending { it.second }
            .take(5)

        val rules = runCatching { UserSettingsPreferences.loadRecurringRules(context) }.getOrDefault(emptyList())
        val recurringExpenseTotal = rules.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val recurringCount = rules.count { it.type == TransactionType.EXPENSE }

        val cal = Calendar.getInstance()
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
        val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH).coerceIn(1, daysInMonth)
        val dailyAvg = if (dayOfMonth > 0) thisTotal / dayOfMonth else 0.0
        val projectedTotal = dailyAvg * daysInMonth

        val totalBudgetLimit = budgets
            .filter { it.monthlyLimit > 0.0 }
            .let { list ->
                val overall = list.firstOrNull { it.categoryName.equals("Overall", ignoreCase = true) || it.categoryName.equals("Total", ignoreCase = true) }
                overall?.monthlyLimit ?: list.sumOf { it.monthlyLimit }
            }
        val paceOverBudget = totalBudgetLimit > 0.0 && projectedTotal > totalBudgetLimit * 1.05

        SpendingIntelBundle(
            thisMonthTotal = thisTotal,
            lastMonthTotal = lastTotal,
            momDeltaPct = momDeltaPct,
            topDrivers = topDrivers,
            recurringTotal = recurringExpenseTotal,
            recurringCount = recurringCount,
            dailyAvg = dailyAvg,
            projectedTotal = projectedTotal,
            totalBudgetLimit = totalBudgetLimit,
            paceOverBudget = paceOverBudget
        )
    }

    val fmt: (Double) -> String = { amount ->
        if (isBalanceVisible) CurrencyFormatter.format(amount, currencySymbol, language = language) else "••••••"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetBg,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color.White.copy(alpha = 0.22f) else Color(0xFFCBD5E1))
            )
        }
    ) {
        DisableSheetForceDark()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(top = 2.dp, bottom = 20.dp)
                .testTag("spending_intelligence_report_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.20f else 0.12f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) "ব্যয় বুদ্ধিমত্তা রিপোর্ট" else "Spending Intelligence Report",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = if (isBn) "মাসিক ব্যয় ও গতির সারসংক্ষেপ" else "Monthly drivers & pace",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SheetHeaderCircleActionButton(
                    icon = CategorySelectionSheetStyle.HighContrastCloseIcon,
                    contentDescription = AppStrings.t("close", language),
                    isDark = isDark,
                    onClick = onDismiss,
                    testTag = "spending_intel_close_button"
                )
            }

            // 1. Month-over-Month Delta Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                border = BorderStroke(1.dp, border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "মাসিক ব্যয় পরিবর্তন (MoM)" else "Month-over-Month Delta",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
                            )
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = fmt(report.thisMonthTotal),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = if (report.thisMonthTotal > 0.0) ExpenseRed else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                                fontFeatureSettings = "tnum"
                            )
                        )
                        if (report.lastMonthTotal > 0.0) {
                            Text(
                                text = if (isBn) "গত মাস: ${fmt(report.lastMonthTotal)}" else "Last month: ${fmt(report.lastMonthTotal)}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            )
                        }
                        if (report.thisMonthTotal == 0.0) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isBn) "চলতি মাসে এখনো কোনো ব্যয় যোগ হয়নি" else "No spend logged yet in current cycle",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.50f),
                                    fontSize = 11.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    report.momDeltaPct?.let { pct ->
                        val isDown = pct <= 0
                        val badgeColor = if (isDown) IncomeGreen else ExpenseRed
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = badgeColor.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isDown) Icons.Default.TrendingDown else Icons.Default.TrendingUp,
                                    contentDescription = null,
                                    tint = badgeColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                val absStr = if (isBn) CurrencyFormatter.convertToBanglaDigits(abs(pct).toString()) else "${abs(pct)}"
                                Text(
                                    text = "${if (isDown) "-" else "+"}$absStr%",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = badgeColor
                                )
                            }
                        }
                    }
                }
            }

            // 2. Top Spending Drivers
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                border = BorderStroke(1.dp, border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isBn) "শীর্ষ ব্যয়ের খাত" else "Top Spending Drivers",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    if (report.topDrivers.isEmpty()) {
                        Text(
                            text = if (isBn) "এই মাসে কোনো ব্যয় রেকর্ড হয়নি।" else "No expenses logged this month yet.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f)
                            )
                        )
                    } else {
                        report.topDrivers.forEach { (cat, amt) ->
                            val share = if (report.thisMonthTotal > 0.0) (amt / report.thisMonthTotal).toFloat().coerceIn(0f, 1f) else 0f
                            val sharePct = (share * 100).roundToInt()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${fmt(amt)} (${if (isBn) CurrencyFormatter.convertToBanglaDigits(sharePct.toString()) else sharePct}%)",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = ExpenseRed,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { share },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape),
                                    color = ExpenseRed.copy(alpha = 0.85f),
                                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Recurring Commitment Impact & Pace Warning
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.EventRepeat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isBn) "নিয়মিত বিল" else "Recurring Load",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                        Text(
                            text = fmt(report.recurringTotal),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            )
                        )
                        val countStr = if (isBn) CurrencyFormatter.convertToBanglaDigits(report.recurringCount.toString()) else "${report.recurringCount}"
                        Text(
                            text = if (isBn) "$countStr টি নিয়মিত খরচ" else "$countStr recurring rules",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f),
                                fontSize = 11.sp
                            )
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    border = BorderStroke(
                        1.dp,
                        if (report.paceOverBudget) ExpenseRed.copy(alpha = 0.4f) else border
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (report.paceOverBudget) Icons.Default.WarningAmber else Icons.Default.Speed,
                                contentDescription = null,
                                tint = if (report.paceOverBudget) ExpenseRed else IncomeGreen,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isBn) "মাসিক পূর্বাভাস" else "Projected Pace",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                        Text(
                            text = fmt(report.projectedTotal),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (report.paceOverBudget) ExpenseRed else MaterialTheme.colorScheme.onSurface,
                                fontFeatureSettings = "tnum"
                            )
                        )
                        Text(
                            text = when {
                                report.paceOverBudget -> if (isBn) "বাজেটের চেয়ে বেশি গতি" else "Trending over budget"
                                report.totalBudgetLimit > 0.0 -> if (isBn) "বাজেটের মধ্যে রয়েছে" else "Within budget pace"
                                else -> if (isBn) "দৈনিক গড় ${fmt(report.dailyAvg)}" else "${fmt(report.dailyAvg)}/day avg"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (report.paceOverBudget) ExpenseRed else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f),
                                fontSize = 11.sp
                            )
                        )
                    }
                }
            }
        }
    }
}

private data class SpendingIntelBundle(
    val thisMonthTotal: Double,
    val lastMonthTotal: Double,
    val momDeltaPct: Int?,
    val topDrivers: List<Pair<String, Double>>,
    val recurringTotal: Double,
    val recurringCount: Int,
    val dailyAvg: Double,
    val projectedTotal: Double,
    val totalBudgetLimit: Double,
    val paceOverBudget: Boolean
)
