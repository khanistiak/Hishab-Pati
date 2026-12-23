package com.example.ui.screens.plan

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.model.AppLanguage
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.CalculatorEvaluator
import com.example.ui.components.CalculatorKeypad
import com.example.ui.components.CompactSwitch
import com.example.ui.components.FrostedGlassSurface
import com.example.ui.components.HishabPatiDatePickerDialog
import com.example.ui.components.HishabPatiDatePickerStyle
import com.example.ui.components.TranslucentCard
import com.example.ui.components.formatCalculatorDisplayExpression
import com.example.ui.screens.accounts.HishabPatiMiniAccountCard
import com.example.ui.screens.transaction.WalletSelectionBottomSheet
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.round

data class GoalColorOption(
    val name: String,
    val color: Color,
    val hex: String
)

data class GoalIconItem(
    val name: String,
    val label: String,
    val icon: ImageVector
) {
    constructor(name: String, icon: ImageVector) : this(
        name = name,
        label = name.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() },
        icon = icon
    )
}

val DefaultGoalThemeColors: List<GoalColorOption> = listOf(
    GoalColorOption("Amber", Color(0xFFF59E0B), "#F59E0B"),
    GoalColorOption("Emerald", Color(0xFF10B981), "#10B981"),
    GoalColorOption("Blue", Color(0xFF3B82F6), "#3B82F6"),
    GoalColorOption("Purple", Color(0xFF8B5CF6), "#8B5CF6"),
    GoalColorOption("Orange", Color(0xFFF97316), "#F97316"),
    GoalColorOption("Rose", Color(0xFFF43F5E), "#F43F5E"),
    GoalColorOption("Cyan", Color(0xFF06B6D4), "#06B6D4"),
    GoalColorOption("Indigo", Color(0xFF6366F1), "#6366F1"),
    GoalColorOption("Teal", Color(0xFF14B8A6), "#14B8A6"),
    GoalColorOption("Pink", Color(0xFFEC4899), "#EC4899"),
    GoalColorOption("Lime", Color(0xFF84CC16), "#84CC16"),
    GoalColorOption("Red", Color(0xFFEF4444), "#EF4444"),
    GoalColorOption("Sky", Color(0xFF0EA5E9), "#0EA5E9"),
    GoalColorOption("Violet", Color(0xFFA855F7), "#A855F7"),
    GoalColorOption("Gold", Color(0xFFEAB308), "#EAB308"),
    GoalColorOption("Slate", Color(0xFF64748B), "#64748B")
)

val DefaultGoalIcons: List<GoalIconItem> = listOf(
    GoalIconItem("savings", "Savings", Icons.Default.Savings),
    GoalIconItem("flight", "Travel", Icons.Default.Flight),
    GoalIconItem("category", "General", Icons.Default.Category),
    GoalIconItem("home", "Home", Icons.Default.Home),
    GoalIconItem("school", "Education", Icons.Default.School),
    GoalIconItem("hospital", "Health", Icons.Default.LocalHospital),
    GoalIconItem("car", "Vehicle", Icons.Default.DirectionsCar),
    GoalIconItem("apartment", "Property", Icons.Default.Apartment),
    GoalIconItem("cart", "Shopping", Icons.Default.ShoppingCart),
    GoalIconItem("restaurant", "Dining", Icons.Default.Restaurant),
    GoalIconItem("laptop", "Laptop", Icons.Default.Laptop),
    GoalIconItem("phone", "Gadget", Icons.Default.Smartphone),
    GoalIconItem("diamond", "Luxury", Icons.Default.Diamond),
    GoalIconItem("gift", "Gift", Icons.Default.CardGiftcard),
    GoalIconItem("fitness", "Fitness", Icons.Default.FitnessCenter),
    GoalIconItem("pets", "Pet", Icons.Default.Pets),
    GoalIconItem("family", "Family", Icons.Default.ChildCare),
    GoalIconItem("beach", "Vacation", Icons.Default.BeachAccess),
    GoalIconItem("bike", "Bike", Icons.AutoMirrored.Filled.DirectionsBike),
    GoalIconItem("music", "Music", Icons.Default.MusicNote),
    GoalIconItem("camera", "Camera", Icons.Default.CameraAlt),
    GoalIconItem("build", "Renovate", Icons.Default.Build),
    GoalIconItem("security", "Emergency", Icons.Default.Security),
    GoalIconItem("trending", "Invest", Icons.AutoMirrored.Filled.TrendingUp)
)

fun resolveGoalIcon(iconName: String): ImageVector {
    return DefaultGoalIcons.firstOrNull { it.name.equals(iconName, ignoreCase = true) }?.icon
        ?: Icons.Default.Savings
}

fun isValidGoalDeadline(candidateMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
    val localCal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val minAllowedMillis = minOf(localCal.timeInMillis, utcCal.timeInMillis)
    return candidateMillis >= minAllowedMillis
}

private fun formatGoalEditableAmount(amount: Double, allowZero: Boolean = false): String {
    if (amount <= 0.0) return if (allowZero) "0" else ""
    return if (amount % 1.0 == 0.0) {
        amount.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", amount)
    }
}

private fun calculateAutoMonthlyContribution(
    targetAmount: Double,
    initialDeposit: Double,
    deadlineMillis: Long?,
    nowMillis: Long = System.currentTimeMillis()
): Pair<Double, Int> {
    if (targetAmount <= 0.0 || deadlineMillis == null) return 0.0 to 0
    val remaining = (targetAmount - initialDeposit).coerceAtLeast(0.0)
    if (remaining <= 0.0) return 0.0 to 0
    val startToday = HishabPatiDatePickerStyle.startOfDayMillis(nowMillis)
    val endDay = HishabPatiDatePickerStyle.startOfDayMillis(deadlineMillis)
    val days = ((endDay - startToday) / 86_400_000.0).coerceAtLeast(1.0)
    val months = round(days / 30.4375).toInt().coerceAtLeast(1)
    return (remaining / months.toDouble()) to months
}

private data class SavingsGoalExtras(
    val linkedWalletId: String = "",
    val note: String = "",
    val monthlyReminderEnabled: Boolean = false,
    val customMonthlyContribution: Double = 0.0
)

private object SavingsGoalExtrasStore {
    private const val PREFS = "hishab_pati_savings_goal_extras"
    private const val KEY_MAP = "goal_extras_json"

    fun load(context: Context, goalId: String): SavingsGoalExtras {
        if (goalId.isBlank()) return SavingsGoalExtras()
        return runCatching {
            val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_MAP, null).orEmpty()
            if (raw.isBlank()) return SavingsGoalExtras()
            val obj = JSONObject(raw).optJSONObject(goalId) ?: return SavingsGoalExtras()
            SavingsGoalExtras(
                linkedWalletId = obj.optString("linkedWalletId", ""),
                note = obj.optString("note", ""),
                monthlyReminderEnabled = obj.optBoolean("monthlyReminderEnabled", false),
                customMonthlyContribution = obj.optDouble("customMonthlyContribution", 0.0)
                    .takeIf { !it.isNaN() && !it.isInfinite() } ?: 0.0
            )
        }.getOrDefault(SavingsGoalExtras())
    }

    fun save(context: Context, goalId: String, extras: SavingsGoalExtras) {
        if (goalId.isBlank()) return
        runCatching {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val root = runCatching {
                val raw = prefs.getString(KEY_MAP, null).orEmpty()
                if (raw.isBlank()) JSONObject() else JSONObject(raw)
            }.getOrDefault(JSONObject())
            root.put(
                goalId,
                JSONObject().apply {
                    put("linkedWalletId", extras.linkedWalletId)
                    put("note", extras.note)
                    put("monthlyReminderEnabled", extras.monthlyReminderEnabled)
                    put("customMonthlyContribution", extras.customMonthlyContribution.coerceAtLeast(0.0))
                }
            )
            prefs.edit().putString(KEY_MAP, root.toString()).apply()
        }
    }
}

private enum class GoalCalculatorTarget {
    TARGET,
    INITIAL_DEPOSIT,
    MONTHLY_TARGET
}

@Composable
fun NewSavingsGoalScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialCustomPickerDateMillis: Long? = null
) {
    val currentSubScreen by viewModel.currentSubScreen.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val widgetSettings by viewModel.widgetSettings.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val goalToEdit by viewModel.savingsGoalToEdit.collectAsState()
    val currencySymbol = settings?.currencySymbol ?: "৳"
    val language = settings?.language ?: AppLanguage.ENGLISH

    val scrollState = viewModel.rememberScreenScrollState(
        screenOverride = SubScreen.NEW_SAVINGS_GOAL
    )

    NewSavingsGoalContent(
        currencySymbol = currencySymbol,
        onBack = onBack,
        onCreateGoal = { goal ->
            if (goalToEdit != null) {
                viewModel.updateSavingsGoal(goal)
            } else {
                viewModel.insertSavingsGoal(goal)
            }
            onBack()
        },
        modifier = modifier,
        initialCustomPickerDateMillis = initialCustomPickerDateMillis,
        scrollState = scrollState,
        initialGoal = goalToEdit,
        language = language,
        handleBack = currentSubScreen == SubScreen.NEW_SAVINGS_GOAL,
        firstDayOfWeek = extendedSettings.startOfWeek,
        accounts = accounts,
        hideBalance = widgetSettings.hideBalance
    )
}

@Composable
fun NewSavingsGoalContent(
    currencySymbol: String = "৳",
    onBack: () -> Unit,
    onCreateGoal: (SavingsGoalEntity) -> Unit,
    modifier: Modifier = Modifier,
    initialCustomPickerDateMillis: Long? = null,
    scrollState: androidx.compose.foundation.ScrollState = rememberScrollState(),
    initialGoal: SavingsGoalEntity? = null,
    language: AppLanguage = AppLanguage.ENGLISH,
    handleBack: Boolean = false,
    firstDayOfWeek: Int = Calendar.SATURDAY,
    accounts: List<AccountEntity> = emptyList(),
    hideBalance: Boolean = false
) {
    val context = LocalContext.current
    val isBn = language == AppLanguage.BANGLA
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val rememberedInitialGoal = remember { initialGoal }
    val isEditMode = remember { initialGoal != null }
    val initialExtras = remember(rememberedInitialGoal?.id) {
        rememberedInitialGoal?.let { SavingsGoalExtrasStore.load(context, it.id) } ?: SavingsGoalExtras()
    }
    val initialDeadlineMillis = remember(
        rememberedInitialGoal?.id,
        rememberedInitialGoal?.targetDeadline,
        rememberedInitialGoal?.targetDeadlineStr
    ) {
        rememberedInitialGoal?.let { resolveGoalDeadlineMillis(it) }
    }

    var goalName by remember(rememberedInitialGoal?.id) {
        mutableStateOf(rememberedInitialGoal?.name ?: "")
    }
    var targetAmountExpr by remember(rememberedInitialGoal?.id) {
        mutableStateOf(
            rememberedInitialGoal?.let { formatGoalEditableAmount(it.targetAmount) } ?: ""
        )
    }
    var initialDepositExpr by remember(rememberedInitialGoal?.id) {
        mutableStateOf(
            rememberedInitialGoal?.let { formatGoalEditableAmount(it.savedAmount, allowZero = false) } ?: ""
        )
    }
    var customMonthlyExpr by remember(rememberedInitialGoal?.id) {
        mutableStateOf(
            if (initialExtras.customMonthlyContribution > 0.0) {
                formatGoalEditableAmount(initialExtras.customMonthlyContribution)
            } else {
                ""
            }
        )
    }
    var linkedWalletId by remember(rememberedInitialGoal?.id) {
        mutableStateOf(initialExtras.linkedWalletId)
    }
    var noteText by remember(rememberedInitialGoal?.id) {
        mutableStateOf(initialExtras.note)
    }
    var monthlyReminderEnabled by remember(rememberedInitialGoal?.id) {
        mutableStateOf(initialExtras.monthlyReminderEnabled)
    }

    var activeCalculatorTarget by remember { mutableStateOf<GoalCalculatorTarget?>(null) }
    var showWalletPickerSheet by remember { mutableStateOf(false) }

    val themeColors = DefaultGoalThemeColors
    var selectedColorIndex by remember(initialGoal?.id) {
        val matched = initialGoal?.let { goal ->
            themeColors.indexOfFirst { it.hex.equals(goal.themeColorHex, ignoreCase = true) }
        } ?: -1
        mutableIntStateOf(if (matched >= 0) matched else 0)
    }
    val goalIcons = DefaultGoalIcons
    var selectedIconIndex by remember(initialGoal?.id) {
        val matched = initialGoal?.let { goal ->
            goalIcons.indexOfFirst { it.name.equals(goal.iconName, ignoreCase = true) }
        } ?: -1
        mutableIntStateOf(if (matched >= 0) matched else 0)
    }
    var showCustomizeIconColorSheet by remember { mutableStateOf(false) }

    var selectedDeadlineMillis by remember(initialGoal?.id) {
        mutableStateOf<Long?>(initialDeadlineMillis)
    }
    var selectedPresetLabel by remember(initialGoal?.id) {
        mutableStateOf<String?>(if (initialDeadlineMillis != null) "Custom date" else null)
    }
    var deadlineError by remember { mutableStateOf<String?>(null) }
    var showTimelinePickerSheet by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    var hasFocusedInput by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var wasImeVisible by remember { mutableStateOf(false) }
    LaunchedEffect(isImeVisible) {
        if (wasImeVisible && !isImeVisible && hasFocusedInput) {
            focusManager.clearFocus(force = true)
        }
        wasImeVisible = isImeVisible
    }

    val targetAmtValue = remember(targetAmountExpr) {
        (CurrencyFormatter.parseLocalizedDouble(targetAmountExpr) ?: CalculatorEvaluator.evaluate(targetAmountExpr))
            .takeIf { !it.isNaN() && !it.isInfinite() }?.coerceAtLeast(0.0) ?: 0.0
    }
    val initialDepositValue = remember(initialDepositExpr) {
        (CurrencyFormatter.parseLocalizedDouble(initialDepositExpr) ?: CalculatorEvaluator.evaluate(initialDepositExpr))
            .takeIf { !it.isNaN() && !it.isInfinite() }?.coerceAtLeast(0.0) ?: 0.0
    }
    val customMonthlyValue = remember(customMonthlyExpr) {
        (CurrencyFormatter.parseLocalizedDouble(customMonthlyExpr) ?: CalculatorEvaluator.evaluate(customMonthlyExpr))
            .takeIf { !it.isNaN() && !it.isInfinite() }?.coerceAtLeast(0.0) ?: 0.0
    }
    val (autoMonthlyContribution, monthsUntilDeadline) = remember(
        targetAmtValue,
        initialDepositValue,
        selectedDeadlineMillis
    ) {
        calculateAutoMonthlyContribution(targetAmtValue, initialDepositValue, selectedDeadlineMillis)
    }
    val effectiveMonthlyContribution = if (customMonthlyValue > 0.0) customMonthlyValue else autoMonthlyContribution
    val activeAccounts = remember(accounts) { accounts.filter { !it.isHidden } }
    val selectedWallet = remember(activeAccounts, linkedWalletId) {
        if (linkedWalletId.isBlank()) null else activeAccounts.firstOrNull { it.id == linkedWalletId }
    }

    val commitAndCloseCalculator: () -> Unit = {
        when (activeCalculatorTarget) {
            GoalCalculatorTarget.TARGET -> {
                val evaluated = CalculatorEvaluator.evaluate(targetAmountExpr)
                if (!evaluated.isNaN() && !evaluated.isInfinite() && evaluated > 0.0) {
                    targetAmountExpr = formatGoalEditableAmount(evaluated)
                } else if (targetAmountExpr.isNotBlank() && evaluated <= 0.0) {
                    targetAmountExpr = ""
                }
            }
            GoalCalculatorTarget.INITIAL_DEPOSIT -> {
                val evaluated = CalculatorEvaluator.evaluate(initialDepositExpr)
                if (!evaluated.isNaN() && !evaluated.isInfinite() && evaluated > 0.0) {
                    initialDepositExpr = formatGoalEditableAmount(evaluated)
                } else {
                    initialDepositExpr = ""
                }
            }
            GoalCalculatorTarget.MONTHLY_TARGET -> {
                val evaluated = CalculatorEvaluator.evaluate(customMonthlyExpr)
                if (!evaluated.isNaN() && !evaluated.isInfinite() && evaluated > 0.0) {
                    customMonthlyExpr = formatGoalEditableAmount(evaluated)
                } else {
                    customMonthlyExpr = ""
                }
            }
            null -> Unit
        }
        activeCalculatorTarget = null
    }

    BackHandler(
        enabled = handleBack && !showTimelinePickerSheet && !showCustomizeIconColorSheet && !showWalletPickerSheet
    ) {
        when {
            activeCalculatorTarget != null -> commitAndCloseCalculator()
            isImeVisible || hasFocusedInput -> {
                keyboardController?.hide()
                focusManager.clearFocus(force = true)
            }
            else -> onBack()
        }
    }

    val deadlineFormatter = remember { SimpleDateFormat("MMMM d, yyyy", Locale.US) }
    val deadlineDisplay = selectedDeadlineMillis?.let {
        DateFormatter.localizeText(deadlineFormatter.format(Date(it)), language)
    } ?: AppStrings.t("set_target_date", language)

    val activeColor = themeColors[selectedColorIndex].color
    val activeColorHex = themeColors[selectedColorIndex].hex
    val activeIcon = goalIcons[selectedIconIndex].icon
    val activeIconName = goalIcons[selectedIconIndex].name

    if (showCustomizeIconColorSheet) {
        GoalCustomizeIconColorSheet(
            themeColors = themeColors,
            goalIcons = goalIcons,
            selectedColorIndex = selectedColorIndex,
            selectedIconIndex = selectedIconIndex,
            onSelectColor = { selectedColorIndex = it },
            onSelectIcon = { selectedIconIndex = it },
            language = language,
            onDismiss = { showCustomizeIconColorSheet = false }
        )
    }

    if (showWalletPickerSheet) {
        WalletSelectionBottomSheet(
            title = if (isBn) "ওয়ালেট নির্বাচন করুন" else "Select Wallet",
            subtitleTextOverride = if (isBn) {
                "এই লক্ষ্যের সাথে সংযুক্ত করার জন্য একটি অ্যাকাউন্ট বাছুন"
            } else {
                "Choose an account to link with this goal"
            },
            selectedAccountId = linkedWalletId,
            accounts = activeAccounts,
            currencySymbol = currencySymbol,
            hideBalance = hideBalance,
            onSelectAccount = { acc ->
                linkedWalletId = acc.id
            },
            onDismiss = { showWalletPickerSheet = false }
        )
    }

    if (showTimelinePickerSheet) {
        val defaultPickerMillis = remember(selectedDeadlineMillis, initialCustomPickerDateMillis) {
            initialCustomPickerDateMillis ?: selectedDeadlineMillis ?: run {
                val cal = Calendar.getInstance()
                cal.add(Calendar.DAY_OF_YEAR, 30)
                cal.timeInMillis
            }
        }
        val minDeadlineMillis = remember(selectedDeadlineMillis, initialCustomPickerDateMillis) {
            if (initialCustomPickerDateMillis != null) {
                null
            } else {
                val today = System.currentTimeMillis()
                selectedDeadlineMillis?.let { minOf(today, it) } ?: today
            }
        }
        HishabPatiDatePickerDialog(
            initialSelectedDateMillis = defaultPickerMillis,
            onDateSelected = { pickedMillis ->
                if (!isValidGoalDeadline(pickedMillis)) {
                    deadlineError = if (isBn) "সময়সীমা অতীতের তারিখ হতে পারে না" else "Deadline cannot be in the past"
                    showTimelinePickerSheet = false
                } else {
                    selectedDeadlineMillis = pickedMillis
                    selectedPresetLabel = "Custom date"
                    deadlineError = null
                    showTimelinePickerSheet = false
                }
            },
            onDismissRequest = { showTimelinePickerSheet = false },
            language = language,
            titleText = if (isBn) "লক্ষ্যের তারিখ" else "Target Date",
            minDateMillis = minDeadlineMillis,
            firstDayOfWeek = firstDayOfWeek
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ScaffoldWithBottomAction(
            onBack = onBack,
            title = if (isEditMode) {
                AppStrings.t("edit_savings_goal", language)
            } else {
                AppStrings.t("new_savings_goal", language)
            },
            language = language,
            bottomAction = {
                val buttonLabel = if (isEditMode) {
                    AppStrings.t("save_changes", language)
                } else {
                    AppStrings.t("create_goal", language)
                }
                Button(
                    onClick = {
                        val amount = targetAmtValue
                        val saved = if (isEditMode) {
                            if (initialDepositExpr.isBlank()) initialGoal!!.savedAmount.coerceAtLeast(0.0)
                            else initialDepositValue
                        } else {
                            initialDepositValue
                        }
                        val name = if (goalName.isBlank()) {
                            initialGoal?.name ?: if (isBn) "আমার সঞ্চয় লক্ষ্য" else "My Savings Goal"
                        } else {
                            goalName.trim()
                        }
                        val isUnchangedExistingDeadline = isEditMode &&
                            selectedDeadlineMillis != null &&
                            selectedDeadlineMillis == initialDeadlineMillis
                        val validDeadline = selectedDeadlineMillis?.takeIf {
                            isUnchangedExistingDeadline || isValidGoalDeadline(it)
                        }
                        val validDeadlineStr = when {
                            validDeadline == null -> ""
                            isUnchangedExistingDeadline && !rememberedInitialGoal?.targetDeadlineStr.isNullOrBlank() ->
                                rememberedInitialGoal!!.targetDeadlineStr
                            else -> deadlineFormatter.format(Date(validDeadline))
                        }
                        val goalId = rememberedInitialGoal?.id ?: "goal_${System.currentTimeMillis()}"
                        SavingsGoalExtrasStore.save(
                            context = context,
                            goalId = goalId,
                            extras = SavingsGoalExtras(
                                linkedWalletId = linkedWalletId,
                                note = noteText.trim(),
                                monthlyReminderEnabled = monthlyReminderEnabled,
                                customMonthlyContribution = customMonthlyValue
                            )
                        )
                        val resultGoal = if (rememberedInitialGoal != null) {
                            rememberedInitialGoal.copy(
                                name = name,
                                targetAmount = amount,
                                savedAmount = saved,
                                themeColorHex = activeColorHex,
                                iconName = activeIconName,
                                targetDeadline = validDeadline,
                                targetDeadlineStr = validDeadlineStr,
                                isCompleted = amount > 0.0 && saved >= amount
                            )
                        } else {
                            SavingsGoalEntity(
                                id = goalId,
                                name = name,
                                targetAmount = amount,
                                savedAmount = saved,
                                themeColorHex = activeColorHex,
                                iconName = activeIconName,
                                targetDeadline = validDeadline,
                                targetDeadlineStr = validDeadlineStr,
                                createdAt = System.currentTimeMillis(),
                                isCompleted = amount > 0.0 && saved >= amount
                            )
                        }
                        onCreateGoal(resultGoal)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("create_goal_button"),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = buttonLabel,
                        fontFamily = bilingualFontFamily(buttonLabel, OutfitFontFamily),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        ) { contentPadding ->
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .onFocusChanged { hasFocusedInput = it.hasFocus }
                    .padding(contentPadding)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("new_savings_goal_form"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Section 1: GOAL DETAILS
                GoalSectionLabel(
                    title = AppStrings.t("goal_details_section", language)
                )

                // Goal Name Card with Circular Theme-Tinted Icon Badge on the Right
                TranslucentCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val goalNameLabel = AppStrings.t("goal_name_label", language)
                            Text(
                                text = goalNameLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(goalNameLabel, OutfitFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            BasicTextField(
                                value = goalName,
                                onValueChange = { goalName = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = bilingualFontFamily(
                                        goalName.ifEmpty { if (isBn) "জরুরি" else "Dream" },
                                        OutfitFontFamily
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                                    .testTag("goal_name_input"),
                                decorationBox = { innerTextField ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (goalName.isEmpty()) {
                                            val placeholder = if (isBn) "যেমন: জরুরি তহবিল" else "e.g. Dream Vacation"
                                            Text(
                                                text = placeholder,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontFamily = bilingualFontFamily(placeholder, OutfitFontFamily),
                                                    fontSize = 15.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        innerTextField()
                                    }
                                }
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Circular theme-tinted Goal Icon badge -> opens merged Icon & Color sheet
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    keyboardController?.hide()
                                    focusManager.clearFocus(force = true)
                                    activeCalculatorTarget = null
                                    showCustomizeIconColorSheet = true
                                }
                                .testTag("goal_icon_color_badge")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = activeColor.copy(alpha = if (isDark) 0.22f else 0.14f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = activeIcon,
                                        contentDescription = "Goal Icon: $activeIconName",
                                        tint = activeColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Target Amount Card -> opens In-App Calculator on tap (no system keyboard)
                GoalAmountCalculatorCard(
                    label = AppStrings.t("target_amount_label", language),
                    expression = targetAmountExpr,
                    currencySymbol = currencySymbol,
                    language = language,
                    accentColor = activeColor,
                    isActive = activeCalculatorTarget == GoalCalculatorTarget.TARGET,
                    testTag = "goal_amount_input",
                    onClick = {
                        keyboardController?.hide()
                        focusManager.clearFocus(force = true)
                        activeCalculatorTarget = GoalCalculatorTarget.TARGET
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // Section 2: TIMELINE
                GoalSectionLabel(
                    title = AppStrings.t("timeline_section", language)
                )

                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            keyboardController?.hide()
                            focusManager.clearFocus(force = true)
                            activeCalculatorTarget = null
                            showTimelinePickerSheet = true
                        }
                        .testTag("deadline_card"),
                    cornerRadius = 18.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularTintedIconBadge(
                            icon = Icons.Default.CalendarMonth,
                            tint = activeColor,
                            contentDescription = if (isBn) "ক্যালেন্ডার" else "Calendar",
                            isDark = isDark
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            val deadlineLabel = AppStrings.t("target_deadline_optional", language)
                            Text(
                                text = deadlineLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(deadlineLabel, OutfitFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp
                                )
                            )
                            Text(
                                text = deadlineDisplay,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = bilingualFontFamily(deadlineDisplay, OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = if (selectedDeadlineMillis != null) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                    }
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("deadline_display_text")
                            )
                        }

                        if (selectedDeadlineMillis != null) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        selectedDeadlineMillis = null
                                        selectedPresetLabel = null
                                        deadlineError = null
                                    }
                                    .testTag("clear_deadline_button")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.12f else 0.08f),
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = if (isBn) "সময়সীমা মুছুন" else "Clear deadline",
                                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (deadlineError != null) {
                    Text(
                        text = deadlineError!!,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = bilingualFontFamily(deadlineError!!, OutfitFontFamily),
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier.testTag("deadline_error_text")
                    )
                }

                // Compact inline quick duration chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val quickOptions = listOf(
                        Triple("3 Months", if (isBn) "৩ মাস" else "3 Months", 90),
                        Triple("6 Months", if (isBn) "৬ মাস" else "6 Months", 180),
                        Triple("1 Year", if (isBn) "১ বছর" else "1 Year", 365)
                    )
                    quickOptions.forEach { (key, displayLabel, days) ->
                        val isSelected = selectedPresetLabel == key && selectedDeadlineMillis != null
                        val tagSuffix = key.lowercase(Locale.US).replace(" ", "_")
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                keyboardController?.hide()
                                focusManager.clearFocus(force = true)
                                val cal = Calendar.getInstance()
                                cal.add(Calendar.DAY_OF_YEAR, days)
                                selectedDeadlineMillis = cal.timeInMillis
                                selectedPresetLabel = key
                                deadlineError = null
                            },
                            label = {
                                Text(
                                    text = displayLabel,
                                    fontFamily = bilingualFontFamily(displayLabel, OutfitFontFamily),
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("deadline_preset_$tagSuffix"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = activeColor.copy(alpha = if (isDark) 0.22f else 0.16f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                selectedBorderColor = activeColor.copy(alpha = 0.55f)
                            )
                        )
                    }

                    val isCustomSelected = selectedPresetLabel == "Custom date" && selectedDeadlineMillis != null
                    val customChipLabel = if (isBn) "নির্দিষ্ট তারিখ" else "Custom date"
                    FilterChip(
                        selected = isCustomSelected,
                        onClick = {
                            keyboardController?.hide()
                            focusManager.clearFocus(force = true)
                            activeCalculatorTarget = null
                            showTimelinePickerSheet = true
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.EditCalendar,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        label = {
                            Text(
                                text = customChipLabel,
                                fontFamily = bilingualFontFamily(customChipLabel, OutfitFontFamily),
                                fontSize = 12.sp,
                                fontWeight = if (isCustomSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("deadline_preset_custom_date"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = activeColor.copy(alpha = if (isDark) 0.22f else 0.16f),
                            selectedLabelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isCustomSelected,
                            selectedBorderColor = activeColor.copy(alpha = 0.55f)
                        )
                    )
                }

                // Section 3: INITIAL SAVINGS & CONTRIBUTION (Bento Grouped Card)
                GoalSectionLabel(
                    title = if (isBn) "প্রাথমিক সঞ্চয় ও কিস্তি" else "INITIAL SAVINGS & CONTRIBUTION"
                )

                TranslucentCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Row A: Initial deposit (optional) / Saved amount
                        val initLabel = if (isEditMode) {
                            AppStrings.t("saved_amount_label", language)
                        } else {
                            if (isBn) "প্রাথমিক জমা (ঐচ্ছিক)" else "Initial deposit (optional)"
                        }
                        val initSubtitle = if (isBn) "বিদ্যমান তহবিল দিয়ে শুরু করুন" else "Start with existing funds"
                        val initDisplay = if (initialDepositValue > 0.0) {
                            CurrencyFormatter.format(initialDepositValue, currencySymbol, language = language)
                        } else {
                            CurrencyFormatter.format(0.0, currencySymbol, language = language)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    keyboardController?.hide()
                                    focusManager.clearFocus(force = true)
                                    activeCalculatorTarget = GoalCalculatorTarget.INITIAL_DEPOSIT
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("goal_saved_amount_input"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularTintedIconBadge(
                                icon = Icons.Default.Savings,
                                tint = IncomeGreen,
                                contentDescription = initLabel,
                                isDark = isDark
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = initLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = bilingualFontFamily(initLabel, OutfitFontFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = initSubtitle,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(initSubtitle, OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = initDisplay,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = bilingualFontFamily(initDisplay, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (initialDepositValue > 0.0) IncomeGreen else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f),
                                    fontFeatureSettings = "tnum"
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = IncomeGreen.copy(alpha = if (isDark) 0.18f else 0.12f),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Calculate,
                                        contentDescription = if (isBn) "ক্যালকুলেটর খুলুন" else "Open calculator",
                                        tint = IncomeGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                            thickness = 0.75.dp,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )

                        // Row B: Monthly target contribution (auto-calculated or editable)
                        val monthlyLabel = if (isBn) "মাসিক লক্ষ্য সঞ্চয়" else "Monthly target contribution"
                        val monthlySubtitle = when {
                            customMonthlyValue > 0.0 -> if (isBn) "কাস্টম মাসিক লক্ষ্য" else "Custom monthly target"
                            monthsUntilDeadline > 0 -> {
                                val mStr = if (isBn) CurrencyFormatter.convertToBanglaDigits(monthsUntilDeadline.toString()) else monthsUntilDeadline.toString()
                                if (isBn) "$mStr মাসের সময়সীমা অনুযায়ী হিসাবকৃত" else "Auto-calculated over $mStr mo"
                            }
                            else -> if (isBn) "লক্ষ্য ও সময়সীমা দিলে হিসাব হবে" else "Auto-fills from target & timeline"
                        }
                        val monthSuffix = if (isBn) " / মাস" else " / month"
                        val monthlyDisplay = CurrencyFormatter.format(effectiveMonthlyContribution, currencySymbol, language = language) + monthSuffix
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    keyboardController?.hide()
                                    focusManager.clearFocus(force = true)
                                    activeCalculatorTarget = GoalCalculatorTarget.MONTHLY_TARGET
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("goal_monthly_contribution_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularTintedIconBadge(
                                icon = Icons.Default.EventRepeat,
                                tint = MaterialTheme.colorScheme.primary,
                                contentDescription = monthlyLabel,
                                isDark = isDark
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = monthlyLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = bilingualFontFamily(monthlyLabel, OutfitFontFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = monthlySubtitle,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(monthlySubtitle, OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = monthlyDisplay,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = bilingualFontFamily(monthlyDisplay, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = if (effectiveMonthlyContribution > 0.0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.50f)
                                    },
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1
                            )
                            if (customMonthlyValue > 0.0) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable { customMonthlyExpr = "" }
                                        .testTag("reset_monthly_contribution_button")
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.12f else 0.08f),
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = if (isBn) "স্বয়ংক্রিয় হিসাব" else "Reset to auto",
                                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                            thickness = 0.75.dp,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )

                        // Row C: Linked Wallet / Account (optional) with Hishab Pati signature mini-card thumbnail
                        val walletTitle = if (isBn) "সংযুক্ত ওয়ালেট / অ্যাকাউন্ট (ঐচ্ছিক)" else "Linked Wallet / Account (optional)"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    keyboardController?.hide()
                                    focusManager.clearFocus(force = true)
                                    activeCalculatorTarget = null
                                    showWalletPickerSheet = true
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("goal_linked_wallet_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (selectedWallet != null) {
                                HishabPatiMiniAccountCard(
                                    account = selectedWallet,
                                    currencySymbol = currencySymbol,
                                    width = 46.dp,
                                    height = 30.dp,
                                    cornerRadius = 6.dp
                                )
                            } else {
                                CircularTintedIconBadge(
                                    icon = Icons.Default.AccountBalanceWallet,
                                    tint = Color(0xFF0EA5E9),
                                    contentDescription = walletTitle,
                                    isDark = isDark
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedWallet?.name ?: walletTitle,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = bilingualFontFamily(selectedWallet?.name ?: walletTitle, OutfitFontFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subText = if (selectedWallet != null) {
                                    val balDisplay = if (hideBalance) {
                                        "$currencySymbol••••••"
                                    } else {
                                        CurrencyFormatter.format(selectedWallet.balance, currencySymbol, language = language)
                                    }
                                    val inst = selectedWallet.institution.ifBlank { selectedWallet.type.name }
                                    "$inst · $balDisplay"
                                } else {
                                    if (isBn) "অ্যাকাউন্ট / ওয়ালেট বাছাই করুন" else "Choose account / wallet"
                                }
                                Text(
                                    text = subText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(subText, OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                                        fontSize = 11.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (selectedWallet != null) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .clickable { linkedWalletId = "" }
                                        .testTag("clear_linked_wallet_button")
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.12f else 0.08f),
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = if (isBn) "ওয়ালেট সরান" else "Unlink wallet",
                                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Section 4: NOTES & REMINDERS (Bento Grouped Card)
                GoalSectionLabel(
                    title = if (isBn) "নোট ও রিমাইন্ডার" else "NOTES & REMINDERS"
                )

                TranslucentCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Row A: Add note / reason (optional)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularTintedIconBadge(
                                icon = Icons.AutoMirrored.Filled.Notes,
                                tint = Color(0xFF8B5CF6),
                                contentDescription = if (isBn) "নোট" else "Note",
                                isDark = isDark
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            BasicTextField(
                                value = noteText,
                                onValueChange = { noteText = it },
                                maxLines = 2,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = bilingualFontFamily(
                                        noteText.ifEmpty { if (isBn) "কারণ" else "Reason" },
                                        OutfitFontFamily
                                    ),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("goal_note_input"),
                                decorationBox = { innerTextField ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (noteText.isEmpty()) {
                                            val notePlaceholder = if (isBn) "নোট বা কারণ লিখুন (ঐচ্ছিক)" else "Add note / reason (optional)"
                                            Text(
                                                text = notePlaceholder,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontFamily = bilingualFontFamily(notePlaceholder, OutfitFontFamily),
                                                    fontSize = 13.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f)
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        innerTextField()
                                    }
                                }
                            )
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                            thickness = 0.75.dp,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )

                        // Row B: Monthly reminder to save (toggle switch)
                        val reminderTitle = if (isBn) "মাসিক সঞ্চয় রিমাইন্ডার" else "Monthly reminder to save"
                        val reminderSub = if (isBn) "প্রতি মাসে সঞ্চয়ের কথা মনে করিয়ে দেবে" else "Gentle nudge each billing cycle"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { monthlyReminderEnabled = !monthlyReminderEnabled }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("goal_monthly_reminder_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularTintedIconBadge(
                                icon = Icons.Default.NotificationsActive,
                                tint = Color(0xFFF59E0B),
                                contentDescription = reminderTitle,
                                isDark = isDark
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = reminderTitle,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = bilingualFontFamily(reminderTitle, OutfitFontFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = reminderSub,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(reminderSub, OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            CompactSwitch(
                                checked = monthlyReminderEnabled,
                                onCheckedChange = { monthlyReminderEnabled = it },
                                modifier = Modifier.testTag("goal_monthly_reminder_switch")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        // Modal Dim Scrim + In-App CalculatorKeypad Bottom Sheet Overlay (no system keyboard)
        val isCalcOpen = activeCalculatorTarget != null
        val scrimTargetColor = when {
            !isCalcOpen -> Color.Transparent
            isDark -> Color.Black.copy(alpha = 0.56f)
            else -> Color.Black.copy(alpha = 0.34f)
        }
        val animatedScrimColor by animateColorAsState(
            targetValue = scrimTargetColor,
            animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
            label = "goal_amount_calc_scrim"
        )
        if (isCalcOpen || animatedScrimColor.alpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(animatedScrimColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        commitAndCloseCalculator()
                    }
            )
        }

        AnimatedVisibility(
            visible = isCalcOpen,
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
        ) {
            val activeExpr = when (activeCalculatorTarget) {
                GoalCalculatorTarget.INITIAL_DEPOSIT -> initialDepositExpr
                GoalCalculatorTarget.MONTHLY_TARGET -> customMonthlyExpr
                GoalCalculatorTarget.TARGET, null -> targetAmountExpr
            }
            CalculatorKeypad(
                expression = activeExpr,
                onExpressionChange = { nextExpr ->
                    when (activeCalculatorTarget) {
                        GoalCalculatorTarget.TARGET -> targetAmountExpr = nextExpr
                        GoalCalculatorTarget.INITIAL_DEPOSIT -> initialDepositExpr = nextExpr
                        GoalCalculatorTarget.MONTHLY_TARGET -> customMonthlyExpr = nextExpr
                        null -> Unit
                    }
                },
                onDone = { evaluated ->
                    when (activeCalculatorTarget) {
                        GoalCalculatorTarget.TARGET -> {
                            targetAmountExpr = if (evaluated > 0.0) formatGoalEditableAmount(evaluated) else ""
                        }
                        GoalCalculatorTarget.INITIAL_DEPOSIT -> {
                            initialDepositExpr = if (evaluated > 0.0) formatGoalEditableAmount(evaluated) else ""
                        }
                        GoalCalculatorTarget.MONTHLY_TARGET -> {
                            customMonthlyExpr = if (evaluated > 0.0) formatGoalEditableAmount(evaluated) else ""
                        }
                        null -> Unit
                    }
                    activeCalculatorTarget = null
                },
                onDismiss = commitAndCloseCalculator,
                language = language,
                currencySymbol = currencySymbol
            )
        }
    }
}

@Composable
private fun GoalSectionLabel(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = bilingualFontFamily(title, OutfitFontFamily),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
            letterSpacing = 0.9.sp,
            fontSize = 11.sp
        ),
        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
    )
}

@Composable
private fun CircularTintedIconBadge(
    icon: ImageVector,
    tint: Color,
    contentDescription: String?,
    isDark: Boolean
) {
    Surface(
        shape = CircleShape,
        color = tint.copy(alpha = if (isDark) 0.20f else 0.13f),
        modifier = Modifier.size(38.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun GoalAmountCalculatorCard(
    label: String,
    expression: String,
    currencySymbol: String,
    language: AppLanguage,
    accentColor: Color,
    isActive: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val isBn = language == AppLanguage.BANGLA

    val formattedExpr = remember(expression, language) {
        if (expression.isBlank()) "" else formatCalculatorDisplayExpression(expression, language)
    }
    val hasExprOp = expression.any { it in "+-×÷%" }
    val evaluatedValue = remember(expression) {
        CalculatorEvaluator.evaluate(expression).takeIf { !it.isNaN() && !it.isInfinite() } ?: 0.0
    }
    val zeroPlaceholder = if (isBn) CurrencyFormatter.convertToBanglaDigits("0") else "0"

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (isActive) {
            MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.14f else 0.06f)
        } else if (isDark) {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
        } else {
            Color.White.copy(alpha = 0.90f)
        },
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) {
                MaterialTheme.colorScheme.primary
            } else if (isDark) {
                Color.White.copy(alpha = 0.09f)
            } else {
                Color(0x166366F1)
            }
        ),
        modifier = modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = currencySymbol,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = bilingualFontFamily(currencySymbol, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = if (formattedExpr.isEmpty()) {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f)
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    )
                    val displayStr = formattedExpr.ifEmpty { zeroPlaceholder }
                    Text(
                        text = displayStr,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = bilingualFontFamily(displayStr, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = if (formattedExpr.isEmpty()) {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.36f)
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hasExprOp && evaluatedValue > 0.0) {
                        val eqText = "= ${CurrencyFormatter.format(evaluatedValue, currencySymbol, language = language)}"
                        Text(
                            text = eqText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(eqText, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = if (isDark) 0.20f else 0.13f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Calculate,
                        contentDescription = if (isBn) "ক্যালকুলেটর খুলুন" else "Open calculator",
                        tint = accentColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ScaffoldWithBottomAction(
    onBack: () -> Unit,
    title: String,
    language: AppLanguage = AppLanguage.ENGLISH,
    bottomAction: @Composable () -> Unit,
    content: @Composable (PaddingValues) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        // Content underneath the fixed frosted bars
        content(
            PaddingValues(
                top = 64.dp + topInset,
                bottom = 78.dp + bottomInset
            )
        )

        // Frosted Fixed Top Bar
        FrostedGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            blurRadius = 24.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                        .testTag("close_goal_screen_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = AppStrings.t("close", language),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = bilingualFontFamily(title, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Frosted Fixed Bottom Action Bar
        FrostedGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            blurRadius = 24.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                bottomAction()
            }
        }
    }
}
