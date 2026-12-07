package com.example.ui.screens.plan

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.TouchApp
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
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class BudgetRecurrenceOption(val code: String, val stringKey: String) {
    MONTHLY("MONTHLY", "recurrence_every_month"),
    WEEKLY("WEEKLY", "recurrence_every_week"),
    YEARLY("YEARLY", "recurrence_every_year"),
    ONE_TIME("ONE_TIME", "recurrence_one_time")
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
    var showDatePicker by remember { mutableStateOf(false) }

    var recurrence by remember(initialBudget) {
        val savedCode = initialBudget?.recurrence ?: "MONTHLY"
        mutableStateOf(
            BudgetRecurrenceOption.entries.firstOrNull { it.code.equals(savedCode, ignoreCase = true) }
                ?: BudgetRecurrenceOption.MONTHLY
        )
    }

    var description by remember(initialBudget) {
        mutableStateOf(initialBudget?.description ?: "")
    }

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

        val targetMonthYear = if (recurrence == BudgetRecurrenceOption.ONE_TIME) {
            val cal = Calendar.getInstance().apply { timeInMillis = startDateMillis }
            String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
        } else {
            "ALL"
        }

        viewModel.saveBudget(
            id = initialBudget?.id,
            categoryName = primaryCategory,
            limit = resolvedLimit,
            monthYear = targetMonthYear,
            isOverall = isOverallMode,
            rolloverEnabled = initialBudget?.rolloverEnabled ?: false,
            name = finalName,
            subcategoryName = singleSubName,
            iconName = effectiveIconName,
            colorHex = effectiveColorHex,
            alertPercentage = initialBudget?.alertPercentage ?: 80,
            isManual = !isOverallMode && isManualMode,
            recurrence = recurrence.code,
            startDateMillis = startDateMillis,
            description = description.trim(),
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
                                        .clip(RoundedCornerShape(11.dp))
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
                                            .clip(RoundedCornerShape(11.dp))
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

                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    activeBrandPrimary.copy(alpha = 0.16f),
                                                    activeBrandSecondary.copy(alpha = 0.16f)
                                                )
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Calculate,
                                        contentDescription = AppStrings.t("target_limit_label", language),
                                        tint = if (isDark) activeBrandDarkText else activeBrandPrimary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Schedule, Recurrence & Optional Description Bento Card
                item {
                    Surface(
                        shape = cardShape,
                        color = cardBg,
                        border = BorderStroke(1.dp, borderCol)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 15.dp),
                            verticalArrangement = Arrangement.spacedBy(13.dp)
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
                                            .clip(RoundedCornerShape(10.dp))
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
                                        Text(
                                            text = AppStrings.t("starting_date_label", language),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = formattedStartDate,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = activeBrandPrimary.copy(alpha = if (isDark) 0.22f else 0.10f)
                                ) {
                                    Text(
                                        text = AppStrings.t("change", language),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDark) activeBrandDarkText else activeBrandPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            // Recurrence 2x2 Bento Selector
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Repeat,
                                        contentDescription = null,
                                        tint = if (isDark) activeBrandDarkText else activeBrandPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = AppStrings.t("recurrence_field_label", language),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                val rows = BudgetRecurrenceOption.entries.chunked(2)
                                rows.forEach { rowOptions ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowOptions.forEach { option ->
                                            val selected = recurrence == option
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(44.dp)
                                                    .clip(RoundedCornerShape(13.dp))
                                                    .then(
                                                        if (selected) {
                                                            Modifier.background(
                                                                Brush.horizontalGradient(
                                                                    listOf(activeBrandPrimary, activeBrandSecondary)
                                                                )
                                                            )
                                                        } else {
                                                            Modifier
                                                                .background(subtleBg)
                                                                .border(1.dp, borderCol, RoundedCornerShape(13.dp))
                                                        }
                                                    )
                                                    .clickable {
                                                        showCalculator = false
                                                        recurrence = option
                                                    }
                                                    .testTag("recurrence_option_${option.code.lowercase(Locale.US)}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = AppStrings.t(option.stringKey, language),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Optional Description Field
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text(AppStrings.t("description_optional_label", language)) },
                                placeholder = {
                                    Text(
                                        text = AppStrings.t("description_placeholder", language),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Notes,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                },
                                maxLines = 2,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = activeBrandPrimary,
                                    unfocusedBorderColor = borderCol,
                                    focusedLabelColor = if (isDark) activeBrandDarkText else activeBrandPrimary,
                                    cursorColor = activeBrandPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("budget_description_input")
                            )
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

                                // Segmented Bento Pill Selector
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(subtleBg)
                                        .border(1.dp, borderCol, RoundedCornerShape(14.dp))
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val autoSelected = !isManualMode
                                    val manualSelected = isManualMode

                                    // Automatic Segment
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .then(
                                                if (autoSelected) {
                                                    Modifier.background(
                                                        Brush.horizontalGradient(
                                                            listOf(activeBrandPrimary, activeBrandSecondary)
                                                        )
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .clickable {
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
                                                text = AppStrings.t("tracking_mode_automatic", language),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (autoSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (autoSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    // Manual Segment
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .then(
                                                if (manualSelected) {
                                                    Modifier.background(
                                                        Brush.horizontalGradient(
                                                            listOf(activeBrandPrimary, activeBrandSecondary)
                                                        )
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .clickable {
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
                                                text = AppStrings.t("tracking_mode_manual", language),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (manualSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (manualSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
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
                        AnimatedVisibility(
                            visible = !isManualMode,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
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
                showDatePicker = false
            },
            onDismissRequest = { showDatePicker = false },
            language = language,
            firstDayOfWeek = extendedSettings.startOfWeek,
            titleText = AppStrings.t("starting_date_label", language)
        )
    }
}
