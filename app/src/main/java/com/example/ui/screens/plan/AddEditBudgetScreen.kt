package com.example.ui.screens.plan

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import com.example.ui.components.FlatEditorialIconBadge
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.BudgetEntity
import com.example.data.model.AppLanguage
import com.example.ui.MainViewModel
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.CalculatorEvaluator
import com.example.ui.components.CalculatorKeypad
import com.example.ui.components.HishabPatiDatePickerDialog
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.getIconForName
import com.example.ui.components.pill3DActive
import com.example.ui.components.rememberMotionEnabled
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.components.segmentedTrackBackground
import com.example.ui.components.segmentedTrackBorder
import com.example.data.backup.FinancialIntegrityValidator
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class BudgetDurationPreset {
    DAYS_30,
    DAYS_7,
    DAYS_14,
    END_OF_MONTH,
    CUSTOM
}

private fun detectBudgetDurationPreset(startMillis: Long, endMillis: Long?): BudgetDurationPreset {
    if (endMillis == null || endMillis <= 0L) return BudgetDurationPreset.DAYS_30
    val s = FinancialIntegrityValidator.normalizeDayStartMillis(startMillis)
    val e = FinancialIntegrityValidator.normalizeDayStartMillis(endMillis)
    return when (e) {
        FinancialIntegrityValidator.addDaysStartMillis(s, 6) -> BudgetDurationPreset.DAYS_7
        FinancialIntegrityValidator.addDaysStartMillis(s, 13) -> BudgetDurationPreset.DAYS_14
        FinancialIntegrityValidator.endOfMonthDayStartMillis(s) -> BudgetDurationPreset.END_OF_MONTH
        else -> BudgetDurationPreset.CUSTOM
    }
}

private fun defaultStartMillisForMonthKey(monthKey: String?): Long {
    val cal = Calendar.getInstance()
    if (!monthKey.isNullOrBlank() && monthKey.matches(Regex("\\d{4}-\\d{2}"))) {
        val parts = monthKey.split("-")
        val y = parts[0].toIntOrNull()
        val m = parts[1].toIntOrNull()
        if (y != null && m != null && m in 1..12) {
            cal.set(Calendar.YEAR, y)
            cal.set(Calendar.MONTH, m - 1)
        }
    }
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditBudgetScreen(
    viewModel: MainViewModel,
    initialBudget: BudgetEntity? = null,
    defaultIsOverall: Boolean = false,
    defaultCategory: String? = null,
    defaultMonthKey: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val subcategories by viewModel.subcategories.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val categorySortTypes by viewModel.categorySortTypes.collectAsState()

    val language = settings?.language ?: AppLanguage.ENGLISH
    val currencySymbol = settings?.currencySymbol ?: "৳"
    val currencyCode = settings?.currencyCode?.ifBlank { "BDT" } ?: "BDT"
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val isEditing = initialBudget != null
    val isOverallMode = remember(initialBudget, defaultIsOverall) {
        initialBudget?.isOverall == true || (initialBudget == null && defaultIsOverall)
    }

    val expenseCategories = remember(categories, categorySortTypes, transactions) {
        com.example.ui.util.CategoryOrderingUtil.sortCategoriesForType(
            categories = categories,
            type = com.example.data.model.TransactionType.EXPENSE,
            sortTypes = categorySortTypes,
            transactions = transactions,
            activeOnly = true
        )
    }

    // Core form state
    var budgetName by remember(initialBudget, defaultCategory, isOverallMode) {
        mutableStateOf(
            when {
                initialBudget != null && initialBudget.name.isNotBlank() -> initialBudget.name
                initialBudget != null && initialBudget.categoryName.isNotBlank() -> initialBudget.categoryName
                isOverallMode -> AppStrings.t("overall_budget_mode_banner", language)
                !defaultCategory.isNullOrBlank() -> defaultCategory
                else -> ""
            }
        )
    }

    var amountExpression by remember(initialBudget) {
        val initLimit = initialBudget?.monthlyLimit ?: 0.0
        mutableStateOf(
            if (initLimit > 0.0) {
                if (initLimit % 1.0 == 0.0) initLimit.toLong().toString()
                else String.format(Locale.US, "%.2f", initLimit)
            } else {
                ""
            }
        )
    }

    var showCalculator by remember { mutableStateOf(false) }

    var startDateMillis by remember(initialBudget, defaultMonthKey) {
        val saved = initialBudget?.startDateMillis ?: 0L
        mutableLongStateOf(
            if (saved > 0L) saved else defaultStartMillisForMonthKey(initialBudget?.monthYear ?: defaultMonthKey)
        )
    }
    var endDateMillis by remember(initialBudget) {
        mutableStateOf(initialBudget?.endDateMillis?.takeIf { it > 0L })
    }
    var selectedDurationPreset by remember(initialBudget) {
        mutableStateOf(
            detectBudgetDurationPreset(
                startMillis = startDateMillis,
                endMillis = initialBudget?.endDateMillis?.takeIf { it > 0L }
            )
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    var isManualMode by remember(initialBudget, isOverallMode) {
        mutableStateOf(!isOverallMode && (initialBudget?.isManual == true))
    }

    var enableSubcategories by remember(initialBudget, extendedSettings.enableSubcategories) {
        mutableStateOf(
            extendedSettings.enableSubcategories &&
                initialBudget != null &&
                (initialBudget.selectedSubcategories.isNotBlank() || initialBudget.subcategoryName.isNotBlank())
        )
    }

    var selectedCategoryNames by remember(initialBudget, defaultCategory, isOverallMode) {
        val initialSet = when {
            isOverallMode -> emptySet()
            initialBudget != null -> initialBudget.parsedCategories().toSet()
            !defaultCategory.isNullOrBlank() -> setOf(defaultCategory)
            else -> emptySet()
        }
        mutableStateOf(initialSet)
    }

    var selectedSubcategoryPairs by remember(initialBudget) {
        val initialPairs = initialBudget?.parsedSubcategoryPairs()?.toSet() ?: emptySet()
        mutableStateOf(initialPairs)
    }

    // Automatically derive the budget's icon and color from the linked category
    val primaryLinkedCategoryEntity = remember(
        selectedCategoryNames,
        initialBudget,
        defaultCategory,
        expenseCategories,
        categories,
        isOverallMode,
        isManualMode
    ) {
        if (isOverallMode || isManualMode) {
            null
        } else {
            val targetCatName = selectedCategoryNames.firstOrNull()
                ?: initialBudget?.parsedCategories()?.firstOrNull()
                ?: initialBudget?.categoryName?.takeIf {
                    it.isNotBlank() && !it.equals("Overall", ignoreCase = true) && !it.equals("Manual", ignoreCase = true)
                }
                ?: defaultCategory
            targetCatName?.let { name ->
                expenseCategories.firstOrNull {
                    com.example.data.backup.FinancialIntegrityValidator.budgetNameOrCategoryMatches(it.name, name)
                } ?: categories.firstOrNull {
                    com.example.data.backup.FinancialIntegrityValidator.budgetNameOrCategoryMatches(it.name, name)
                }
            }
        }
    }

    val effectiveIconName = remember(primaryLinkedCategoryEntity, initialBudget, isOverallMode) {
        when {
            isOverallMode -> "wallet"
            primaryLinkedCategoryEntity != null && primaryLinkedCategoryEntity.iconName.isNotBlank() ->
                primaryLinkedCategoryEntity.iconName
            !initialBudget?.iconName.isNullOrBlank() -> initialBudget!!.iconName
            else -> "category"
        }
    }

    val effectiveColorHex = remember(primaryLinkedCategoryEntity, initialBudget, isOverallMode) {
        when {
            isOverallMode -> "#4F46E5"
            primaryLinkedCategoryEntity != null && primaryLinkedCategoryEntity.colorHex.isNotBlank() ->
                primaryLinkedCategoryEntity.colorHex
            !initialBudget?.colorHex.isNullOrBlank() -> initialBudget!!.colorHex
            else -> "#4F46E5"
        }
    }

    var showTrackingInfoSheet by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val parsedAmount = remember(amountExpression) {
        CalculatorEvaluator.evaluate(amountExpression).takeIf { !it.isNaN() && !it.isInfinite() } ?: 0.0
    }

    val formattedStartDate = remember(startDateMillis, language) {
        val raw = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(startDateMillis))
        DateFormatter.localizeText(raw, language)
    }
    val effectivePreviewEndMillis = remember(startDateMillis, endDateMillis) {
        endDateMillis ?: FinancialIntegrityValidator.addDaysStartMillis(startDateMillis, 29)
    }
    val formattedEndDate = remember(effectivePreviewEndMillis, language) {
        val raw = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(effectivePreviewEndMillis))
        DateFormatter.localizeText(raw, language)
    }
    val isDateRangeValid = remember(startDateMillis, endDateMillis) {
        FinancialIntegrityValidator.isValidBudgetDateRange(startDateMillis, endDateMillis)
    }
    val activeDurationDays = remember(startDateMillis, effectivePreviewEndMillis, isDateRangeValid) {
        if (isDateRangeValid) {
            FinancialIntegrityValidator.daysBetweenInclusive(startDateMillis, effectivePreviewEndMillis)
        } else {
            0
        }
    }

    val isRoyalIndigoTheme = com.example.ui.theme.LocalThemeColorOption.current == com.example.data.model.ThemeColorOption.ROYAL_INDIGO ||
        com.example.ui.theme.LocalThemeColorOption.current == com.example.data.model.ThemeColorOption.INDIGO_NIGHT
    val activeBrandPrimary = if (isRoyalIndigoTheme) RoyalIndigoBrand else MaterialTheme.colorScheme.primary
    val activeBrandSecondary = if (isRoyalIndigoTheme) ElectricVioletBrand else MaterialTheme.colorScheme.secondary
    val activeBrandDarkText = if (isRoyalIndigoTheme) {
        Color(0xFFA5B4FC)
    } else {
        androidx.compose.ui.graphics.lerp(activeBrandPrimary, Color.White, 0.35f)
    }
    val accentColor = if (isOverallMode) activeBrandPrimary else parseBudgetHexColor(effectiveColorHex)

    val cardBg = if (isDark) {
        if (isRoyalIndigoTheme) Color(0xFF17192D) else BentoCardDefaults.containerColor(true, activeBrandPrimary, false)
    } else {
        Color.White
    }
    val subtleBg = if (isDark) {
        if (isRoyalIndigoTheme) Color(0xFF1F223B) else androidx.compose.ui.graphics.lerp(Color(0xFF1B212A), activeBrandPrimary, 0.10f)
    } else {
        if (isRoyalIndigoTheme) Color(0xFFF4F5FB) else androidx.compose.ui.graphics.lerp(Color(0xFFF4F6F9), activeBrandPrimary, 0.045f)
    }
    val bottomBarBg = if (isDark) {
        if (isRoyalIndigoTheme) Color(0xFF121426).copy(alpha = 0.94f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
    } else {
        if (isRoyalIndigoTheme) Color(0xFFF9FAFF).copy(alpha = 0.94f) else MaterialTheme.colorScheme.background.copy(alpha = 0.94f)
    }
    val borderCol = if (isDark) Color.White.copy(alpha = 0.08f) else activeBrandPrimary.copy(alpha = 0.12f)
    val cardShape = RoundedCornerShape(20.dp)

    BackHandler {
        if (showCalculator) {
            showCalculator = false
        } else {
            onBack()
        }
    }

    fun handleSave() {
        val trimmedName = budgetName.trim()
        val resolvedLimit = CalculatorEvaluator.evaluate(amountExpression)
        if (resolvedLimit.isNaN() || resolvedLimit.isInfinite() || resolvedLimit <= 0.0) {
            validationError = AppStrings.t("invalid_amount_error", language)
            showCalculator = true
            return
        }
        if (!FinancialIntegrityValidator.isValidBudgetDateRange(startDateMillis, endDateMillis)) {
            validationError = AppStrings.t("end_date_before_start_error", language)
            return
        }
        if (!isOverallMode && !isManualMode && selectedCategoryNames.isEmpty()) {
            validationError = AppStrings.t("select_at_least_one_category_error", language)
            return
        }
        val finalName = when {
            trimmedName.isNotBlank() -> trimmedName
            isOverallMode -> AppStrings.t("overall_budget_mode_banner", language)
            selectedCategoryNames.size == 1 -> selectedCategoryNames.first()
            else -> {
                validationError = AppStrings.t("enter_budget_name_error", language)
                return
            }
        }

        val orderedCategories = selectedCategoryNames.toList()
        val primaryCategory = when {
            isOverallMode -> "Overall"
            isManualMode -> "Manual"
            orderedCategories.isNotEmpty() -> orderedCategories.first()
            else -> finalName
        }

        val activeSubPairs = if (!isOverallMode && !isManualMode && extendedSettings.enableSubcategories && enableSubcategories) {
            selectedSubcategoryPairs.filter { pair ->
                orderedCategories.any { it.equals(pair.first, ignoreCase = true) }
            }
        } else {
            emptyList()
        }

        val serializedCategories = if (!isOverallMode && !isManualMode) {
            orderedCategories.joinToString("|")
        } else {
            ""
        }
        val serializedSubcategories = if (activeSubPairs.isNotEmpty()) {
            activeSubPairs.joinToString("|") { "${it.first}::${it.second}" }
        } else {
            ""
        }
        val singleSubName = if (activeSubPairs.size == 1 && orderedCategories.size == 1) {
            activeSubPairs.first().second
        } else {
            ""
        }

        viewModel.saveBudget(
            id = initialBudget?.id,
            categoryName = primaryCategory,
            limit = resolvedLimit,
            monthYear = "ALL",
            isOverall = isOverallMode,
            rolloverEnabled = initialBudget?.rolloverEnabled ?: false,
            name = finalName,
            subcategoryName = singleSubName,
            iconName = effectiveIconName,
            colorHex = effectiveColorHex,
            alertPercentage = initialBudget?.alertPercentage ?: 80,
            isManual = !isOverallMode && isManualMode,
            recurrence = "MONTHLY",
            startDateMillis = startDateMillis,
            endDateMillis = endDateMillis?.let { FinancialIntegrityValidator.normalizeDayStartMillis(it) },
            description = "",
            selectedCategories = serializedCategories,
            selectedSubcategories = serializedSubcategories
        )
        onBack()
    }

    val listState = rememberLazyListState()
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 56.dp,
        extraTopGap = 6.dp,
        bottomNavClearance = 14.dp
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showCalculator) {
                CalculatorKeypad(
                    expression = amountExpression,
                    onExpressionChange = {
                        amountExpression = it
                        validationError = null
                    },
                    onDone = { evaluated ->
                        if (evaluated > 0.0) {
                            amountExpression = if (evaluated % 1.0 == 0.0) {
                                evaluated.toLong().toString()
                            } else {
                                String.format(Locale.US, "%.2f", evaluated)
                            }
                        }
                        showCalculator = false
                    },
                    onDismiss = { showCalculator = false },
                    language = language,
                    currencySymbol = currencySymbol
                )
            } else {
                Surface(
                    color = bottomBarBg,
                    border = BorderStroke(0.8.dp, borderCol)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!validationError.isNullOrBlank()) {
                            Text(
                                text = validationError!!,
                                style = MaterialTheme.typography.labelMedium,
                                color = CoralRoseBrand,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(activeBrandPrimary, activeBrandSecondary)
                                    )
                                )
                                .clickable { handleSave() }
                                .testTag("save_budget_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isEditing) {
                                    AppStrings.t("update_budget_cta", language)
                                } else {
                                    AppStrings.t("save_budget_cta", language)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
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
                    bottom = innerPadding.calculateBottomPadding() + 14.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Optional Overall Mode Banner
                if (isOverallMode) {
                    item {
                        Surface(
                            shape = cardShape,
                            color = activeBrandPrimary.copy(alpha = if (isDark) 0.18f else 0.08f),
                            border = BorderStroke(1.dp, activeBrandPrimary.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(activeBrandPrimary.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PieChart,
                                        contentDescription = null,
                                        tint = if (isDark) activeBrandDarkText else activeBrandPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = AppStrings.t("overall_budget_mode_banner", language),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = AppStrings.t("overall_budget_mode_desc", language),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // 1. Budget Name Card (uses linked category's icon and color automatically, no standalone icon edit picker)
                item {
                    Surface(
                        shape = cardShape,
                        color = cardBg,
                        border = BorderStroke(1.dp, borderCol)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = budgetName,
                                onValueChange = {
                                    budgetName = it
                                    validationError = null
                                },
                                label = { Text(AppStrings.t("budget_name_field", language)) },
                                placeholder = {
                                    Text(
                                        text = AppStrings.t("budget_name_placeholder", language),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                    )
                                },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(accentColor.copy(alpha = if (isDark) 0.22f else 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = getIconForName(effectiveIconName),
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = activeBrandPrimary,
                                    unfocusedBorderColor = borderCol,
                                    focusedLabelColor = if (isDark) activeBrandDarkText else activeBrandPrimary,
                                    cursorColor = activeBrandPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("budget_name_input")
                            )
                        }
                    }
                }

                // 2. Currency & Target Limit Amount Bento Card
                item {
                    Surface(
                        shape = cardShape,
                        color = cardBg,
                        border = BorderStroke(
                            width = if (showCalculator) 1.5.dp else 1.dp,
                            color = if (showCalculator) activeBrandPrimary else borderCol
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .clickable {
                                showCalculator = true
                                validationError = null
                            }
                            .testTag("budget_amount_input_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = AppStrings.t("target_limit_label", language),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = activeBrandPrimary.copy(alpha = if (isDark) 0.22f else 0.10f)
                                ) {
                                    Text(
                                        text = "$currencyCode $currencySymbol",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) activeBrandDarkText else activeBrandPrimary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    val displayAmount = when {
                                        amountExpression.isBlank() -> "${currencySymbol}0"
                                        parsedAmount > 0.0 -> CurrencyFormatter.format(
                                            parsedAmount,
                                            currencySymbol,
                                            language = language
                                        )
                                        else -> "$currencySymbol$amountExpression"
                                    }
                                    Text(
                                        text = displayAmount,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (amountExpression.isBlank()) {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (amountExpression.any { it in listOf('+', '-', '*', '/', '×', '÷') }) {
                                        Text(
                                            text = amountExpression,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isDark) activeBrandDarkText else activeBrandPrimary
                                        )
                                    } else if (amountExpression.isBlank()) {
                                        Text(
                                            text = AppStrings.t("tap_to_enter_amount", language),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                FlatEditorialIconBadge(
                                    icon = Icons.Default.Calculate,
                                    tint = if (isDark) activeBrandDarkText else activeBrandPrimary,
                                    size = 42.dp,
                                    iconSize = 21.dp,
                                    contentDescription = AppStrings.t("target_limit_label", language),
                                    isDark = isDark
                                )
                            }
                        }
                    }
                }

                // 3. Schedule Bento Card (Starting Date + End Date + Quick Duration Chips)
                item {
                    val isBn = language == AppLanguage.BANGLA
                    Surface(
                        shape = cardShape,
                        color = cardBg,
                        border = BorderStroke(1.dp, borderCol)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Starting Date Pill
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(subtleBg)
                                    .border(1.dp, borderCol, RoundedCornerShape(14.dp))
                                    .clickable {
                                        showCalculator = false
                                        showDatePicker = true
                                    }
                                    .padding(horizontal = 14.dp, vertical = 11.dp)
                                    .testTag("budget_start_date_pill"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(activeBrandPrimary.copy(alpha = if (isDark) 0.22f else 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = null,
                                            tint = if (isDark) activeBrandDarkText else activeBrandPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        val startLabel = AppStrings.t("starting_date_label", language)
                                        Text(
                                            text = startLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = bilingualFontFamily(startLabel, OutfitFontFamily)
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = formattedStartDate,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = bilingualFontFamily(formattedStartDate, OutfitFontFamily)
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = activeBrandPrimary.copy(alpha = if (isDark) 0.22f else 0.10f)
                                ) {
                                    val changeLabel = AppStrings.t("change", language)
                                    Text(
                                        text = changeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(changeLabel, OutfitFontFamily)
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDark) activeBrandDarkText else activeBrandPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            // End Date Pill
                            val endBorderColor = if (!isDateRangeValid) CoralRoseBrand else borderCol
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (!isDateRangeValid) {
                                            CoralRoseBrand.copy(alpha = if (isDark) 0.12f else 0.06f)
                                        } else {
                                            subtleBg
                                        }
                                    )
                                    .border(if (!isDateRangeValid) 1.25.dp else 1.dp, endBorderColor, RoundedCornerShape(14.dp))
                                    .clickable {
                                        showCalculator = false
                                        showEndDatePicker = true
                                    }
                                    .padding(horizontal = 14.dp, vertical = 11.dp)
                                    .testTag("budget_end_date_pill"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (!isDateRangeValid) {
                                                    CoralRoseBrand.copy(alpha = if (isDark) 0.24f else 0.14f)
                                                } else {
                                                    activeBrandSecondary.copy(alpha = if (isDark) 0.22f else 0.12f)
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (!isDateRangeValid) Icons.Default.ErrorOutline else Icons.Default.Event,
                                            contentDescription = null,
                                            tint = if (!isDateRangeValid) {
                                                CoralRoseBrand
                                            } else if (isDark) {
                                                activeBrandDarkText
                                            } else {
                                                activeBrandSecondary
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        val endLabel = AppStrings.t("end_date_label", language)
                                        Text(
                                            text = endLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = bilingualFontFamily(endLabel, OutfitFontFamily)
                                            ),
                                            color = if (!isDateRangeValid) CoralRoseBrand else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = formattedEndDate,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontFamily = bilingualFontFamily(formattedEndDate, OutfitFontFamily)
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = if (!isDateRangeValid) CoralRoseBrand else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (endDateMillis == null) {
                                                val hint = AppStrings.t("budget_default_30_days_hint", language)
                                                Text(
                                                    text = "($hint)",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = bilingualFontFamily(hint, OutfitFontFamily),
                                                        fontSize = 10.5.sp
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (!isDateRangeValid) {
                                        CoralRoseBrand.copy(alpha = 0.14f)
                                    } else {
                                        activeBrandPrimary.copy(alpha = if (isDark) 0.22f else 0.10f)
                                    }
                                ) {
                                    val changeLabel = AppStrings.t("change", language)
                                    Text(
                                        text = changeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(changeLabel, OutfitFontFamily)
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (!isDateRangeValid) {
                                            CoralRoseBrand
                                        } else if (isDark) {
                                            activeBrandDarkText
                                        } else {
                                            activeBrandPrimary
                                        },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            // Inline validation error when endDate < startDate
                            val motionEnabled = rememberMotionEnabled()
                            AnimatedVisibility(
                                visible = !isDateRangeValid,
                                enter = if (motionEnabled) {
                                    expandVertically(tween(180, easing = FastOutSlowInEasing)) + fadeIn(tween(160))
                                } else {
                                    EnterTransition.None
                                },
                                exit = if (motionEnabled) {
                                    shrinkVertically(tween(160, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
                                } else {
                                    ExitTransition.None
                                }
                            ) {
                                val errMsg = AppStrings.t("end_date_before_start_error", language)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp)
                                        .testTag("budget_end_date_error")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = null,
                                        tint = CoralRoseBrand,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = errMsg,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(errMsg, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = CoralRoseBrand
                                    )
                                }
                            }

                            // Quick Duration Chips: 30 days, 7 days, 14 days, End of month, Custom
                            val durationPresets = remember {
                                listOf(
                                    BudgetDurationPreset.DAYS_30 to "budget_duration_30_days",
                                    BudgetDurationPreset.DAYS_7 to "budget_duration_7_days",
                                    BudgetDurationPreset.DAYS_14 to "budget_duration_14_days",
                                    BudgetDurationPreset.END_OF_MONTH to "budget_duration_end_of_month",
                                    BudgetDurationPreset.CUSTOM to "budget_duration_custom"
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                durationPresets.forEach { (preset, stringKey) ->
                                    val isSelected = selectedDurationPreset == preset
                                    val chipLabel = AppStrings.t(stringKey, language)
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isSelected) {
                                            activeBrandPrimary
                                        } else {
                                            subtleBg
                                        },
                                        border = if (isSelected) {
                                            null
                                        } else {
                                            BorderStroke(1.dp, borderCol)
                                        },
                                        onClick = {
                                            showCalculator = false
                                            validationError = null
                                            when (preset) {
                                                BudgetDurationPreset.DAYS_30 -> {
                                                    selectedDurationPreset = BudgetDurationPreset.DAYS_30
                                                    endDateMillis = null
                                                }
                                                BudgetDurationPreset.DAYS_7 -> {
                                                    selectedDurationPreset = BudgetDurationPreset.DAYS_7
                                                    endDateMillis = FinancialIntegrityValidator.addDaysStartMillis(startDateMillis, 6)
                                                }
                                                BudgetDurationPreset.DAYS_14 -> {
                                                    selectedDurationPreset = BudgetDurationPreset.DAYS_14
                                                    endDateMillis = FinancialIntegrityValidator.addDaysStartMillis(startDateMillis, 13)
                                                }
                                                BudgetDurationPreset.END_OF_MONTH -> {
                                                    selectedDurationPreset = BudgetDurationPreset.END_OF_MONTH
                                                    endDateMillis = FinancialIntegrityValidator.endOfMonthDayStartMillis(startDateMillis)
                                                }
                                                BudgetDurationPreset.CUSTOM -> {
                                                    showEndDatePicker = true
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("budget_duration_chip_${preset.name.lowercase(Locale.US)}")
                                    ) {
                                        Text(
                                            text = chipLabel,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = bilingualFontFamily(chipLabel, OutfitFontFamily),
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 12.sp
                                            ),
                                            color = if (isSelected) {
                                                Color.White
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }

                            // Active window compact summary
                            if (isDateRangeValid && activeDurationDays > 0) {
                                val daysNum = if (isBn) {
                                    CurrencyFormatter.convertToBanglaDigits(activeDurationDays.toString())
                                } else {
                                    activeDurationDays.toString()
                                }
                                val dayUnit = if (activeDurationDays == 1) {
                                    AppStrings.t("budget_single_day_unit", language)
                                } else {
                                    AppStrings.t("budget_day_unit", language)
                                }
                                val shortStart = remember(startDateMillis, isBn) {
                                    val raw = SimpleDateFormat("MMM d", Locale.US).format(Date(startDateMillis))
                                    DateFormatter.localizeText(raw, language)
                                }
                                val shortEnd = remember(effectivePreviewEndMillis, isBn) {
                                    val raw = SimpleDateFormat("MMM d", Locale.US).format(Date(effectivePreviewEndMillis))
                                    DateFormatter.localizeText(raw, language)
                                }
                                val summaryText = "$shortStart → $shortEnd  •  $daysNum $dayUnit"
                                Text(
                                    text = summaryText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(summaryText, OutfitFontFamily),
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.5.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }
                    }
                }

                // 4. Budget Tracking Mode (Automatic vs Manual + ? Tooltip)
                if (!isOverallMode) {
                    item {
                        Surface(
                            shape = cardShape,
                            color = cardBg,
                            border = BorderStroke(1.dp, borderCol)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = AppStrings.t("budget_tracking_mode", language),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    IconButton(
                                        onClick = {
                                            showCalculator = false
                                            showTrackingInfoSheet = true
                                        },
                                        modifier = Modifier
                                            .size(30.dp)
                                            .testTag("tracking_mode_help_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.HelpOutline,
                                            contentDescription = AppStrings.t("tracking_mode_info_title", language),
                                            tint = if (isDark) activeBrandDarkText else activeBrandPrimary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }

                                // Segmented 3D Bento Pill Selector
                                BoxWithConstraints(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .background(segmentedTrackBackground(isDark), RoundedCornerShape(15.dp))
                                        .border(1.dp, segmentedTrackBorder(isDark), RoundedCornerShape(15.dp))
                                        .padding(4.dp)
                                ) {
                                    val autoSelected = !isManualMode
                                    val manualSelected = isManualMode
                                    val tabWidth = maxWidth / 2f
                                    val indicatorOffsetX by animateDpAsState(
                                        targetValue = if (manualSelected) tabWidth else 0.dp,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        ),
                                        label = "budget_tracking_mode_pill_offset"
                                    )
                                    val autoLabel = AppStrings.t("tracking_mode_automatic", language)
                                    val manualLabel = AppStrings.t("tracking_mode_manual", language)
                                    val autoTint by animateColorAsState(
                                        targetValue = if (autoSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        animationSpec = tween(durationMillis = 200),
                                        label = "budget_auto_tint"
                                    )
                                    val manualTint by animateColorAsState(
                                        targetValue = if (manualSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        animationSpec = tween(durationMillis = 200),
                                        label = "budget_manual_tint"
                                    )

                                    Box(
                                        modifier = Modifier
                                            .offset { IntOffset(indicatorOffsetX.roundToPx(), 0) }
                                            .width(tabWidth)
                                            .fillMaxHeight()
                                            .pill3DActive(
                                                baseColor = activeBrandPrimary,
                                                cornerRadius = 11.dp,
                                                isDark = isDark
                                            )
                                    )

                                    Row(modifier = Modifier.fillMaxSize()) {
                                        // Automatic Segment
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(11.dp))
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null
                                                ) {
                                                    isManualMode = false
                                                    validationError = null
                                                }
                                                .testTag("tracking_mode_automatic_button"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = if (autoSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = autoLabel,
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontFamily = bilingualFontFamily(autoLabel, OutfitFontFamily),
                                                        fontWeight = if (autoSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = autoTint
                                                    )
                                                )
                                            }
                                        }

                                        // Manual Segment
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(11.dp))
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null
                                                ) {
                                                    isManualMode = true
                                                    validationError = null
                                                }
                                                .testTag("tracking_mode_manual_button"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.TouchApp,
                                                    contentDescription = null,
                                                    tint = if (manualSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = manualLabel,
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontFamily = bilingualFontFamily(manualLabel, OutfitFontFamily),
                                                        fontWeight = if (manualSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = manualTint
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }

                                // Mode helper caption
                                Text(
                                    text = if (isManualMode) {
                                        AppStrings.t("manual_mode_summary", language)
                                    } else {
                                        AppStrings.t("automatic_mode_summary", language)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }

                    // 5. Enable Subcategories Toggle & Multi-Category Picker (Automatic Mode)
                    item {
                        val pickerMotionEnabled = rememberMotionEnabled()
                        AnimatedVisibility(
                            visible = !isManualMode,
                            enter = if (pickerMotionEnabled) {
                                expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180))
                            } else {
                                EnterTransition.None
                            },
                            exit = if (pickerMotionEnabled) {
                                shrinkVertically(tween(190, easing = FastOutSlowInEasing)) + fadeOut(tween(160))
                            } else {
                                ExitTransition.None
                            }
                        ) {
                            BudgetMultiCategoryPickerCard(
                                categories = expenseCategories,
                                subcategories = subcategories,
                                enableSubcategories = extendedSettings.enableSubcategories && enableSubcategories,
                                allowSubcategories = extendedSettings.enableSubcategories,
                                onToggleEnableSubcategories = { enabled ->
                                    if (extendedSettings.enableSubcategories) {
                                        enableSubcategories = enabled
                                        if (!enabled) {
                                            selectedSubcategoryPairs = emptySet()
                                        }
                                    }
                                },
                                selectedCategoryNames = selectedCategoryNames,
                                selectedSubcategoryPairs = selectedSubcategoryPairs,
                                onToggleCategory = { catName ->
                                    validationError = null
                                    val already = selectedCategoryNames.firstOrNull { it.equals(catName, ignoreCase = true) }
                                    if (already != null) {
                                        selectedCategoryNames = selectedCategoryNames - already
                                        selectedSubcategoryPairs = selectedSubcategoryPairs.filterNot {
                                            it.first.equals(catName, ignoreCase = true)
                                        }.toSet()
                                    } else {
                                        selectedCategoryNames = selectedCategoryNames + catName
                                        if (!isEditing && budgetName.isBlank()) {
                                            val catObj = expenseCategories.firstOrNull { it.name.equals(catName, ignoreCase = true) }
                                            budgetName = catObj?.getDisplayName(language) ?: catName
                                        }
                                    }
                                },
                                onToggleSubcategory = { catName, subName ->
                                    validationError = null
                                    val existingPair = selectedSubcategoryPairs.firstOrNull {
                                        it.first.equals(catName, ignoreCase = true) &&
                                            it.second.equals(subName, ignoreCase = true)
                                    }
                                    if (existingPair != null) {
                                        selectedSubcategoryPairs = selectedSubcategoryPairs - existingPair
                                    } else {
                                        if (selectedCategoryNames.none { it.equals(catName, ignoreCase = true) }) {
                                            selectedCategoryNames = selectedCategoryNames + catName
                                        }
                                        selectedSubcategoryPairs = selectedSubcategoryPairs + (catName to subName)
                                    }
                                },
                                language = language
                            )
                        }
                    }
                }
            }

            // Fixed scroll-aware frosted liquid-glass header
            ScrollAwareFixedHeader(
                layoutState = scrollLayout,
                testTag = "add_edit_budget_fixed_header"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) {
                            Color.White.copy(alpha = 0.08f)
                        } else {
                            Color.White.copy(alpha = 0.72f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.85f)
                        ),
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .testTag("add_edit_budget_back_button"),
                        onClick = onBack
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = AppStrings.t("back", language),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEditing) {
                                AppStrings.t("edit_budget_screen_title", language)
                            } else {
                                AppStrings.t("create_budget_title", language)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isOverallMode) {
                            Text(
                                text = AppStrings.t("overall_budget_mode_banner", language),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isDark) activeBrandDarkText else activeBrandPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTrackingInfoSheet) {
        TrackingModeInfoSheet(
            language = language,
            onDismiss = { showTrackingInfoSheet = false }
        )
    }

    if (showDatePicker) {
        HishabPatiDatePickerDialog(
            initialSelectedDateMillis = startDateMillis,
            onDateSelected = { chosen ->
                startDateMillis = chosen
                when (selectedDurationPreset) {
                    BudgetDurationPreset.DAYS_30 -> endDateMillis = null
                    BudgetDurationPreset.DAYS_7 -> endDateMillis = FinancialIntegrityValidator.addDaysStartMillis(chosen, 6)
                    BudgetDurationPreset.DAYS_14 -> endDateMillis = FinancialIntegrityValidator.addDaysStartMillis(chosen, 13)
                    BudgetDurationPreset.END_OF_MONTH -> endDateMillis = FinancialIntegrityValidator.endOfMonthDayStartMillis(chosen)
                    BudgetDurationPreset.CUSTOM -> {
                        // Preserve chosen custom end date so validation flags if end < start
                    }
                }
                validationError = if (!FinancialIntegrityValidator.isValidBudgetDateRange(chosen, endDateMillis)) {
                    AppStrings.t("end_date_before_start_error", language)
                } else {
                    null
                }
                showDatePicker = false
            },
            onDismissRequest = { showDatePicker = false },
            language = language,
            firstDayOfWeek = extendedSettings.startOfWeek,
            titleText = AppStrings.t("starting_date_label", language)
        )
    }

    if (showEndDatePicker) {
        HishabPatiDatePickerDialog(
            initialSelectedDateMillis = effectivePreviewEndMillis,
            onDateSelected = { chosen ->
                endDateMillis = FinancialIntegrityValidator.normalizeDayStartMillis(chosen)
                selectedDurationPreset = detectBudgetDurationPreset(startDateMillis, endDateMillis)
                validationError = if (!FinancialIntegrityValidator.isValidBudgetDateRange(startDateMillis, endDateMillis)) {
                    AppStrings.t("end_date_before_start_error", language)
                } else {
                    null
                }
                showEndDatePicker = false
            },
            onDismissRequest = { showEndDatePicker = false },
            language = language,
            firstDayOfWeek = extendedSettings.startOfWeek,
            titleText = AppStrings.t("end_date_label", language)
        )
    }
}
