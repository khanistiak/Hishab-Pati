package com.example.ui.screens.plan

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.model.AppLanguage
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.TranslucentCard
import com.example.ui.components.emptyStateIllustrationDrift
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberMotionEnabled
import com.example.ui.components.rememberOneTimeAnimatedProgress
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.navigation.heroElementSharedBounds
import com.example.ui.navigation.rememberNavigationScopeKey
import com.example.ui.theme.CardBackgroundDark
import com.example.ui.theme.LocalPrimaryCtaGradient
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.roundToInt

enum class SavingsGoalFilterTab(val label: String, val bnLabel: String) {
    ALL("All", "সব"),
    IN_PROGRESS("In Progress", "চলমান"),
    COMPLETED("Completed", "সম্পন্ন")
}

@Composable
fun AllSavingsGoalsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentSubScreen by viewModel.currentSubScreen.collectAsState()
    BackHandler(enabled = currentSubScreen == SubScreen.ALL_SAVINGS_GOALS, onBack = onBack)

    val savingsGoals by viewModel.savingsGoals.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val currencySymbol = settings?.currencySymbol ?: "৳"
    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBn = language == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val incomeColor = semanticIncomeColor(isDark)
    val primary = MaterialTheme.colorScheme.primary
    val primaryGradient = LocalPrimaryCtaGradient.current

    var selectedFilter by remember { mutableStateOf(SavingsGoalFilterTab.ALL) }

    val totalSaved = remember(savingsGoals) { savingsGoals.sumOf { it.savedAmount } }
    val totalTarget = remember(savingsGoals) { savingsGoals.sumOf { it.targetAmount } }
    val overallProgress = if (totalTarget > 0.0) (totalSaved / totalTarget).toFloat().coerceIn(0f, 1f) else 0f
    val overallPct = (overallProgress * 100).roundToInt()
    val totalRemaining = (totalTarget - totalSaved).coerceAtLeast(0.0)
    val activeGoalsCount = remember(savingsGoals) { savingsGoals.count { !it.isCompleted && it.savedAmount < it.targetAmount } }

    val filteredGoals = remember(savingsGoals, selectedFilter) {
        when (selectedFilter) {
            SavingsGoalFilterTab.ALL -> savingsGoals
            SavingsGoalFilterTab.IN_PROGRESS -> savingsGoals.filter { !it.isCompleted && it.savedAmount < it.targetAmount }
            SavingsGoalFilterTab.COMPLETED -> savingsGoals.filter { it.isCompleted || it.savedAmount >= it.targetAmount }
        }
    }

    val navScopeKey = rememberNavigationScopeKey(
        viewModel = viewModel,
        screenOverride = SubScreen.ALL_SAVINGS_GOALS
    )
    val listScrollKey = "$navScopeKey|LAZY:${selectedFilter.name}"
    val listState = remember(navScopeKey, selectedFilter) {
        val initial = viewModel.scrollStateStore.getLazyPosition(listScrollKey)
        LazyListState(
            firstVisibleItemIndex = initial.index,
            firstVisibleItemScrollOffset = initial.offset
        )
    }
    LaunchedEffect(listState, listScrollKey) {
        val saved = viewModel.scrollStateStore.getLazyPosition(listScrollKey)
        if (listState.firstVisibleItemIndex != saved.index || listState.firstVisibleItemScrollOffset != saved.offset) {
            listState.scrollToItem(saved.index, saved.offset)
        }
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (index, offset) ->
                viewModel.scrollStateStore.saveLazyPosition(listScrollKey, index, offset)
            }
    }
    DisposableEffect(listState, listScrollKey) {
        onDispose {
            viewModel.scrollStateStore.saveLazyPosition(listScrollKey, listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        }
    }

    val motionEnabled = rememberMotionEnabled()
    val progressPlayedMap = remember { HashMap<String, Boolean>() }
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 68.dp,
        extraTopGap = 6.dp
    )

    val cardColor = if (isDark) CardBackgroundDark else MaterialTheme.colorScheme.surfaceContainerLowest
    val cardBorderColor = if (isDark) Color(0x22FFFFFF) else primary.copy(alpha = 0.08f)

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        Box(modifier = modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .recordFrostedBackdrop(
                        scrollLayout.backdropState,
                        listState,
                        scrollLayout.contentGraphicsLayer
                    )
                    .testTag("all_savings_goals_lazy_column"),
                contentPadding = PaddingValues(
                    top = scrollLayout.contentPadding.calculateTopPadding() + 4.dp,
                    bottom = maxOf(scrollLayout.contentPadding.calculateBottomPadding(), 120.dp)
                )
            ) {
                // 1. Clean Lightweight Goals Summary Card (Target / Saved / Progress)
                item(key = "savings_hero_card") {
                    TranslucentCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        cornerRadius = BentoCardDefaults.CornerRadius,
                        isDarkTheme = isDark
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val heroLabel = if (isBn) "মোট লক্ষ্য সঞ্চয়" else "Total Goal Savings"
                                Text(
                                    text = heroLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = bilingualFontFamily(heroLabel, OutfitFontFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                    )
                                )
                                val pctLabel = CurrencyFormatter.formatPercent(overallPct, language)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = incomeColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = pctLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(pctLabel, OutfitFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            color = incomeColor,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                val savedText = CurrencyFormatter.format(totalSaved, currencySymbol, language = language)
                                val targetText = "${if (isBn) "লক্ষ্য" else "of"} ${CurrencyFormatter.format(totalTarget, currencySymbol, language = language)}"
                                Text(
                                    text = savedText,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = bilingualFontFamily(savedText, OutfitFontFamily),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 27.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = targetText,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = bilingualFontFamily(targetText, OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            val animatedOverallGoalProgress = rememberOneTimeAnimatedProgress(
                                targetProgress = overallProgress,
                                key = "all_goals_overall",
                                playedRegistry = progressPlayedMap,
                                motionEnabled = motionEnabled,
                                durationMillis = 550
                            )
                            LinearProgressIndicator(
                                progress = { animatedOverallGoalProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (overallPct >= 100) incomeColor else primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = if (isDark) 0.5f else 0.8f
                                ),
                                strokeCap = StrokeCap.Round
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val remText = if (isBn) {
                                    "বাকি: ${CurrencyFormatter.format(totalRemaining, currencySymbol, language = language)}"
                                } else {
                                    "Remaining: ${CurrencyFormatter.format(totalRemaining, currencySymbol, language = language)}"
                                }
                                val activeText = if (isBn) {
                                    "${CurrencyFormatter.formatNumber(activeGoalsCount, language)}টি চলমান"
                                } else {
                                    "$activeGoalsCount active"
                                }
                                Text(
                                    text = remText,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = bilingualFontFamily(remText, OutfitFontFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = activeText,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = bilingualFontFamily(activeText, OutfitFontFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        color = primary,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                        }
                    }
                }

                // 2. Clean Filter Pills
                item(key = "savings_filter_pills") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SavingsGoalFilterTab.entries.forEach { tab ->
                            val isSelected = selectedFilter == tab
                            val count = when (tab) {
                                SavingsGoalFilterTab.ALL -> savingsGoals.size
                                SavingsGoalFilterTab.IN_PROGRESS -> savingsGoals.count { !it.isCompleted && it.savedAmount < it.targetAmount }
                                SavingsGoalFilterTab.COMPLETED -> savingsGoals.count { it.isCompleted || it.savedAmount >= it.targetAmount }
                            }
                            val tabLabel = if (isBn) tab.bnLabel else tab.label
                            val fullLabel = "$tabLabel (${CurrencyFormatter.formatNumber(count, language)})"

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) primary else cardColor,
                                border = if (isSelected) null else BorderStroke(1.dp, cardBorderColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("filter_tab_${tab.name.lowercase()}"),
                                onClick = { selectedFilter = tab }
                            ) {
                                Text(
                                    text = fullLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = bilingualFontFamily(fullLabel, OutfitFontFamily),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        fontSize = 12.5.sp
                                    ),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // 3. Goal Cards List or Empty State
                if (filteredGoals.isEmpty()) {
                    item(key = "empty_savings_goals") {
                        TranslucentCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            cornerRadius = BentoCardDefaults.CornerRadius,
                            isDarkTheme = isDark
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp, horizontal = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = primary.copy(alpha = 0.12f),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Savings,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .emptyStateIllustrationDrift(amplitudeDp = 5.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                val emptyTitle = if (isBn) "কোনো সঞ্চয় লক্ষ্য পাওয়া যায়নি" else "No savings goals found"
                                val emptyDesc = if (isBn) "নতুন লক্ষ্য যোগ করতে নিচের বাটনে ট্যাপ করুন" else "Tap Add Goal below to start tracking your target"
                                Text(
                                    text = emptyTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = bilingualFontFamily(emptyTitle, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold
                                    ),
                                    textAlign = TextAlign.Center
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
                    items(
                        items = filteredGoals,
                        key = { it.id }
                    ) { goal ->
                        val itemAnimMod = if (motionEnabled) {
                            Modifier.animateItem(
                                fadeInSpec = tween(200),
                                placementSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f),
                                fadeOutSpec = tween(150)
                            )
                        } else {
                            Modifier
                        }
                        AllSavingsGoalCardItem(
                            goal = goal,
                            currencySymbol = currencySymbol,
                            language = language,
                            cardColor = cardColor,
                            borderColor = cardBorderColor,
                            progressPlayedMap = progressPlayedMap,
                            onClick = { viewModel.openGoalDetails(goal.id) },
                            onSaveClick = { viewModel.openGoalDetails(goal.id) },
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .then(itemAnimMod)
                        )
                    }
                }
            }

            // Fixed scroll-aware frosted header
            ScrollAwareFixedHeader(
                layoutState = scrollLayout,
                testTag = "all_savings_goals_fixed_header"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isDark) {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            } else {
                                Color.White.copy(alpha = 0.85f)
                            },
                            shadowElevation = if (isDark) 0.dp else 1.dp,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("all_savings_goals_back_button"),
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

                        val screenTitle = AppStrings.t("savings_goals", language)
                        Text(
                            text = screenTitle,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = bilingualFontFamily(screenTitle, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Unclipped Pill CTA (+ Add Goal)
            val addGoalLabel = if (isBn) "নতুন লক্ষ্য" else "Add Goal"
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(28.dp),
                        clip = false
                    )
                    .clip(RoundedCornerShape(28.dp))
                    .background(primaryGradient)
                    .clickable { viewModel.openNewSavingsGoal() }
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 22.dp, vertical = 13.dp)
                    .testTag("add_savings_goal_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = addGoalLabel,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = addGoalLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = bilingualFontFamily(addGoalLabel, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun AllSavingsGoalCardItem(
    goal: SavingsGoalEntity,
    currencySymbol: String,
    language: AppLanguage,
    cardColor: Color,
    borderColor: Color,
    progressPlayedMap: MutableMap<String, Boolean>? = null,
    onClick: () -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val incomeColor = semanticIncomeColor(isDark)
    val progress = if (goal.targetAmount > 0.0) (goal.savedAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f) else 0f
    val pct = (progress * 100).roundToInt()
    val isCompleted = goal.isCompleted || (goal.targetAmount > 0.0 && goal.savedAmount >= goal.targetAmount)
    val isBn = language == AppLanguage.BANGLA
    val goalColor = try {
        Color(android.graphics.Color.parseColor(goal.themeColorHex))
    } catch (_: Exception) {
        Color(0xFFF59E0B)
    }
    val accentColor = if (isCompleted) incomeColor else goalColor

    TranslucentCard(
        cornerRadius = BentoCardDefaults.CornerRadius,
        isDarkTheme = isDark,
        modifier = modifier
            .fillMaxWidth()
            .testTag("savings_goal_card_${goal.id}"),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = if (isDark) 0.20f else 0.14f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = resolveGoalIcon(goal.iconName),
                            contentDescription = goal.name,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = goal.name,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = bilingualFontFamily(goal.name, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (goal.targetDeadlineStr.isNotBlank()) {
                        val dueText = if (isBn) {
                            "মেয়াদ: ${DateFormatter.localizeText(goal.targetDeadlineStr, language)}"
                        } else {
                            "Due: ${goal.targetDeadlineStr}"
                        }
                        Text(
                            text = dueText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = bilingualFontFamily(dueText, OutfitFontFamily),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                                fontSize = 11.5.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                val pctText = CurrencyFormatter.formatPercent(pct, language)
                Text(
                    text = pctText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = bilingualFontFamily(pctText, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        fontFeatureSettings = "tnum"
                    ),
                    modifier = Modifier.heroElementSharedBounds(
                        key = "goal_pct_${goal.id}",
                        cornerRadius = 8.dp
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val animatedGoalProgress = rememberOneTimeAnimatedProgress(
                targetProgress = progress,
                key = "all_goals_${goal.id}",
                playedRegistry = progressPlayedMap,
                durationMillis = 550
            )
            LinearProgressIndicator(
                progress = { animatedGoalProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .heroElementSharedBounds(
                        key = "goal_progress_${goal.id}",
                        cornerRadius = 3.dp
                    ),
                color = accentColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                    alpha = if (isDark) 0.5f else 0.8f
                ),
                strokeCap = StrokeCap.Round
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val savedText = CurrencyFormatter.format(goal.savedAmount, currencySymbol, language = language)
                val targetText = CurrencyFormatter.format(goal.targetAmount, currencySymbol, language = language)
                Text(
                    text = savedText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = bilingualFontFamily(savedText, OutfitFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        fontFeatureSettings = "tnum"
                    )
                )
                val targetLabel = if (isBn) "লক্ষ্য: $targetText" else "Target: $targetText"
                Text(
                    text = targetLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = bilingualFontFamily(targetLabel, OutfitFontFamily),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f),
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}
