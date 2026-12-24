package com.example.ui.screens.plan

import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.findViewTreeOnBackPressedDispatcherOwner
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import com.example.ui.components.AppSpacing
import com.example.ui.components.FlatEditorialIconBadge
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.backup.FinancialIntegrityValidator
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.SavingsAccountKind
import com.example.data.local.entity.SubcategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.isSavingsAccount
import com.example.data.local.entity.savingsInstallmentAmount
import com.example.data.local.entity.savingsKind
import com.example.data.model.AppLanguage
import com.example.data.model.SavingsInstrument
import com.example.data.model.SavingsInstrumentType
import com.example.data.model.TransactionType
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.CalculatorEvaluator
import com.example.ui.components.CalculatorKeypad
import com.example.ui.components.CategoryIcon
import com.example.ui.components.TranslucentCard
import com.example.ui.components.formatCalculatorDisplayExpression
import com.example.ui.components.formatEvaluatedNumber
import com.example.ui.components.pill3DActive
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.components.segmentedTrackBackground
import com.example.ui.components.segmentedTrackBorder
import com.example.ui.screens.accounts.HishabPatiMiniAccountCard
import com.example.ui.screens.home.resolveAccountCardColor
import com.example.ui.screens.transaction.CategorySelectionSheetStyle
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.semanticExpenseButtonColor
import com.example.ui.theme.semanticExpenseColor
import kotlinx.coroutines.launch
import com.example.ui.theme.semanticIncomeButtonColor
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.widget.WidgetSettingsStore
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class RecurringCommitmentRule(
    val id: String,
    val title: String,
    val amount: Double,
    val type: TransactionType = TransactionType.EXPENSE,
    val category: String = "Rent & Utilities",
    val subcategory: String = "",
    val accountId: String = "",
    val dayOfMonth: Int = 1,
    val notes: String = "",
    val linkedDpsAccountId: String = "",
    val linkedDpsInstrumentId: String = ""
)

enum class RecurringDueStatus {
    OVERDUE,
    DUE_TODAY,
    UPCOMING,
    LOGGED_THIS_MONTH
}

data class RecurringRadarItem(
    val id: String,
    val ruleId: String?,
    val title: String,
    val amount: Double,
    val type: TransactionType,
    val category: String,
    val subcategory: String,
    val accountId: String,
    val accountName: String,
    val dayOfMonth: Int,
    val status: RecurringDueStatus,
    val daysDelta: Int, // positive = days remaining, negative = days overdue, 0 = today
    val iconName: String,
    val colorHex: String,
    val notes: String,
    val isCustomRule: Boolean,
    val lastLoggedTimestamp: Long? = null,
    val lastLoggedAmount: Double? = null,
    val lastLoggedTransactionId: String? = null,
    val linkedDpsAccountId: String = "",
    val linkedDpsInstrumentId: String = ""
)

data class PendingRecurringLogState(
    val item: RecurringRadarItem,
    val startedAtMillis: Long,
    val totalDurationMillis: Long = 5000L,
    val remainingSeconds: Int = 5
)

data class RecurringRadarSummary(
    val items: List<RecurringRadarItem>,
    val totalMonthlyExpenseCommitments: Double,
    val totalMonthlyIncomeCommitments: Double,
    val pendingCount: Int,
    val loggedCount: Int
)

object RecurringRadarCalculator {

    private val TRAILING_MONTH_SUFFIX_REGEX = Regex(
        "\\s*\\((?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Sept|Oct|Nov|Dec|January|February|March|April|June|July|August|September|October|November|December)(?:\\s+\\d{2,4})?\\)\\s*$",
        RegexOption.IGNORE_CASE
    )
    private val INTERNAL_REC_TAG_REGEX = Regex("\\[rec:([^\\]]+)\\]", RegexOption.IGNORE_CASE)

    fun normalizeTitle(rawTitle: String): String {
        return rawTitle
            .replace(TRAILING_MONTH_SUFFIX_REGEX, "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun normalizedKey(title: String, type: TransactionType): String {
        return "${type.name}::${normalizeTitle(title).lowercase(Locale.US)}"
    }

    private fun extractRuleId(notes: String?): String? {
        if (notes.isNullOrBlank()) return null
        return INTERNAL_REC_TAG_REGEX.find(notes)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun stripInternalRecurringTag(notes: String?): String {
        if (notes.isNullOrBlank()) return ""
        return notes.replace(INTERNAL_REC_TAG_REGEX, "").trim()
    }

    fun buildSummary(
        customRules: List<RecurringCommitmentRule>,
        transactions: List<TransactionEntity>,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>
    ): RecurringRadarSummary {
        val activeCal = FinancialIntegrityValidator.resolveActiveCalendar()
        val refYear = activeCal.get(Calendar.YEAR)
        val refMonth = activeCal.get(Calendar.MONTH)
        val todayDay = activeCal.get(Calendar.DAY_OF_MONTH)
        val daysInMonth = activeCal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(28)

        val accountsById = accounts.associateBy { it.id }
        val defaultAccount = accounts.firstOrNull { !it.isHidden } ?: accounts.firstOrNull()
        val categoriesByLower = categories.associateBy { it.name.trim().lowercase(Locale.US) }

        val eligibleTxsDesc = transactions
            .filter { tx ->
                tx.type == TransactionType.EXPENSE ||
                    tx.type == TransactionType.INCOME ||
                    (tx.type == TransactionType.TRANSFER && extractRuleId(tx.notes) != null)
            }
            .sortedByDescending { it.timestamp }

        val latestTxByRuleId = HashMap<String, TransactionEntity>()
        val latestTxByKey = HashMap<String, TransactionEntity>()
        eligibleTxsDesc.forEach { tx ->
            extractRuleId(tx.notes)?.let { rId ->
                if (!latestTxByRuleId.containsKey(rId)) latestTxByRuleId[rId] = tx
            }
            val txKey = normalizedKey(tx.title, tx.type)
            if (!latestTxByKey.containsKey(txKey)) latestTxByKey[txKey] = tx
        }

        val currentMonthTxs = eligibleTxsDesc.filter { tx ->
            FinancialIntegrityValidator.isInYearMonth(tx.timestamp, refYear, refMonth)
        }
        val loggedKeysThisMonth = currentMonthTxs.map { normalizedKey(it.title, it.type) }.toSet()
        val loggedRuleIdsThisMonth = currentMonthTxs.mapNotNull { extractRuleId(it.notes) }.toSet()

        val itemsByKey = LinkedHashMap<String, RecurringRadarItem>()

        fun resolveCategoryVisual(categoryName: String, type: TransactionType): Pair<String, String> {
            val matched = categoriesByLower[categoryName.trim().lowercase(Locale.US)]
            if (matched != null) return matched.iconName to matched.colorHex
            if (type == TransactionType.INCOME) return "payments" to "#10B981"
            val lower = categoryName.lowercase(Locale.US)
            return when {
                lower.contains("rent") || lower.contains("util") || lower.contains("bill") -> "home" to "#6366F1"
                lower.contains("sub") || lower.contains("entertain") -> "movie" to "#8B5CF6"
                lower.contains("family") -> "favorite" to "#EC4899"
                lower.contains("health") -> "medical_services" to "#EF4444"
                else -> "receipt_long" to "#4F46E5"
            }
        }

        fun resolveStatusAndDelta(dayOfMonth: Int, isLogged: Boolean): Pair<RecurringDueStatus, Int> {
            if (isLogged) return RecurringDueStatus.LOGGED_THIS_MONTH to 0
            val effectiveDueDay = dayOfMonth.coerceIn(1, daysInMonth)
            val delta = effectiveDueDay - todayDay
            return when {
                delta < 0 -> RecurringDueStatus.OVERDUE to delta
                delta == 0 -> RecurringDueStatus.DUE_TODAY to 0
                else -> RecurringDueStatus.UPCOMING to delta
            }
        }

        // 1. Explicit custom rules first
        customRules.forEach { rule ->
            val cleanTitle = normalizeTitle(rule.title).ifBlank { rule.category }
            val key = normalizedKey(cleanTitle, rule.type)
            val isLogged = rule.id in loggedRuleIdsThisMonth || key in loggedKeysThisMonth
            val (status, delta) = resolveStatusAndDelta(rule.dayOfMonth, isLogged)
            val isDpsLinked = rule.linkedDpsAccountId.isNotBlank() || rule.linkedDpsInstrumentId.isNotBlank()
            val resolvedAccount = accountsById[rule.accountId] ?: if (isDpsLinked) null else defaultAccount
            val (iconName, colorHex) = if (isDpsLinked) {
                "savings" to "#059669"
            } else {
                resolveCategoryVisual(rule.category, rule.type)
            }
            val latestTx = latestTxByRuleId[rule.id] ?: latestTxByKey[key]

            itemsByKey[key] = RecurringRadarItem(
                id = "rule_${rule.id}",
                ruleId = rule.id,
                title = cleanTitle,
                amount = rule.amount,
                type = rule.type,
                category = rule.category,
                subcategory = rule.subcategory,
                accountId = resolvedAccount?.id ?: rule.accountId,
                accountName = resolvedAccount?.name ?: "",
                dayOfMonth = rule.dayOfMonth.coerceIn(1, 31),
                status = status,
                daysDelta = delta,
                iconName = iconName,
                colorHex = colorHex,
                notes = stripInternalRecurringTag(rule.notes),
                isCustomRule = true,
                lastLoggedTimestamp = latestTx?.timestamp,
                lastLoggedAmount = latestTx?.amount,
                lastLoggedTransactionId = latestTx?.id,
                linkedDpsAccountId = rule.linkedDpsAccountId,
                linkedDpsInstrumentId = rule.linkedDpsInstrumentId
            )
        }

        // 2. Auto-detected recurring transactions (tx.isRecurring == true)
        val recurringTxs = eligibleTxsDesc
            .filter { tx ->
                tx.isRecurring &&
                    tx.amount > 0.0 &&
                    !tx.category.equals("Transfer", ignoreCase = true)
            }

        val cal = Calendar.getInstance(FinancialIntegrityValidator.resolveActiveTimeZone())
        recurringTxs.forEach { tx ->
            val cleanTitle = normalizeTitle(tx.title).ifBlank { tx.category }
            val key = normalizedKey(cleanTitle, tx.type)
            if (itemsByKey.containsKey(key)) return@forEach

            cal.timeInMillis = tx.timestamp
            val dueDay = cal.get(Calendar.DAY_OF_MONTH).coerceIn(1, 31)
            val isLogged = key in loggedKeysThisMonth
            val (status, delta) = resolveStatusAndDelta(dueDay, isLogged)
            val resolvedAccount = accountsById[tx.accountId] ?: defaultAccount
            val (iconName, colorHex) = resolveCategoryVisual(tx.category, tx.type)
            val latestTx = latestTxByKey[key] ?: tx

            itemsByKey[key] = RecurringRadarItem(
                id = "txrec_${tx.id}",
                ruleId = null,
                title = cleanTitle,
                amount = tx.amount,
                type = tx.type,
                category = tx.category,
                subcategory = tx.subcategory,
                accountId = resolvedAccount?.id ?: tx.accountId,
                accountName = resolvedAccount?.name ?: "",
                dayOfMonth = dueDay,
                status = status,
                daysDelta = delta,
                iconName = iconName,
                colorHex = colorHex,
                notes = stripInternalRecurringTag(tx.displayNotes()),
                isCustomRule = false,
                lastLoggedTimestamp = latestTx.timestamp,
                lastLoggedAmount = latestTx.amount,
                lastLoggedTransactionId = latestTx.id
            )
        }

        val sortedItems = itemsByKey.values.sortedWith(
            compareBy<RecurringRadarItem> {
                when (it.status) {
                    RecurringDueStatus.DUE_TODAY -> 0
                    RecurringDueStatus.OVERDUE -> 1
                    RecurringDueStatus.UPCOMING -> 2
                    RecurringDueStatus.LOGGED_THIS_MONTH -> 3
                }
            }.thenBy {
                if (it.status == RecurringDueStatus.OVERDUE) it.daysDelta else abs(it.daysDelta)
            }.thenByDescending { it.amount }
        )

        val totalMonthlyExpense = sortedItems
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }
        val totalMonthlyIncome = sortedItems
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amount }
        val pendingCount = sortedItems.count { it.status != RecurringDueStatus.LOGGED_THIS_MONTH }
        val loggedCount = sortedItems.count { it.status == RecurringDueStatus.LOGGED_THIS_MONTH }

        return RecurringRadarSummary(
            items = sortedItems,
            totalMonthlyExpenseCommitments = totalMonthlyExpense,
            totalMonthlyIncomeCommitments = totalMonthlyIncome,
            pendingCount = pendingCount,
            loggedCount = loggedCount
        )
    }

    fun formatOrdinalDay(day: Int, language: AppLanguage): String {
        val safeDay = day.coerceIn(1, 31)
        if (language == AppLanguage.BANGLA) {
            return "প্রতি মাসের ${CurrencyFormatter.convertToBanglaDigits(safeDay.toString())} তারিখ"
        }
        val suffix = when {
            safeDay in 11..13 -> "th"
            safeDay % 10 == 1 -> "st"
            safeDay % 10 == 2 -> "nd"
            safeDay % 10 == 3 -> "rd"
            else -> "th"
        }
        return "Every ${safeDay}$suffix"
    }
}

@Composable
fun RecurringRadarCard(
    summary: RecurringRadarSummary,
    currencySymbol: String,
    language: AppLanguage,
    onQuickLog: (RecurringRadarItem) -> Unit,
    onAddClick: () -> Unit,
    onDeleteCustomRule: (String) -> Unit,
    modifier: Modifier = Modifier,
    pendingLogs: Map<String, PendingRecurringLogState> = emptyMap(),
    onUndoPendingLog: (String) -> Unit = {},
    onItemClick: (RecurringRadarItem) -> Unit = {},
    isBalanceVisible: Boolean = true
) {
    val isBn = language == AppLanguage.BANGLA
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val incomeTint = semanticIncomeColor(isDark)
    var expanded by remember { mutableStateOf(false) }

    TranslucentCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.screenHorizontal)
            .testTag("plan_recurring_radar_card"),
        isDarkTheme = isDark
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .padding(
                    horizontal = AppSpacing.cardPaddingHorizontal,
                    vertical = AppSpacing.cardPaddingVertical
                )
        ) {
            if (summary.items.isEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlatEditorialIconBadge(
                        icon = Icons.Default.Autorenew,
                        tint = MaterialTheme.colorScheme.primary,
                        size = 42.dp,
                        iconSize = 22.dp,
                        contentDescription = AppStrings.t("recurring_radar_title", language),
                        isDark = isDark
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = AppStrings.t("recurring_empty_title", language),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = AppStrings.t("recurring_empty_subtitle", language),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                                lineHeight = 16.sp
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    onClick = onAddClick,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.11f),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.35f else 0.20f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("recurring_empty_add_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = AppStrings.t("add_recurring_item", language),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            } else {
                // Hero Monthly Commitments Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = AppSpacing.rowGap)
                    ) {
                        val commitmentsTitle = AppStrings.t("monthly_commitments", language)
                        Text(
                            text = commitmentsTitle,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = bilingualFontFamily(commitmentsTitle, OutfitFontFamily),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.64f),
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val formattedCommitments = if (isBalanceVisible) {
                            CurrencyFormatter.format(
                                summary.totalMonthlyExpenseCommitments,
                                currencySymbol,
                                language = language
                            )
                        } else {
                            "$currencySymbol••••"
                        }
                        val perMonthLabel = AppStrings.t("per_month_short", language)
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = formattedCommitments,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = bilingualFontFamily(formattedCommitments, OutfitFontFamily),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 22.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = perMonthLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = bilingualFontFamily(perMonthLabel, OutfitFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                ),
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                    }

                    // Status badges: Pending / Logged
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (summary.pendingCount > 0) {
                            val pendingText = if (isBn) {
                                "${CurrencyFormatter.convertToBanglaDigits(summary.pendingCount.toString())} বাকি"
                            } else {
                                "${summary.pendingCount} due"
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFF59E0B).copy(alpha = if (isDark) 0.20f else 0.12f)
                            ) {
                                Text(
                                    text = pendingText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(pendingText, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                                        fontSize = 11.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        val loggedText = if (isBn) {
                            "${CurrencyFormatter.convertToBanglaDigits(summary.loggedCount.toString())} লগড"
                        } else {
                            "${summary.loggedCount} logged"
                        }
                        Surface(
                            shape = CircleShape,
                            color = IncomeGreen.copy(alpha = if (isDark) 0.18f else 0.12f)
                        ) {
                            Text(
                                text = loggedText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(loggedText, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = incomeTint,
                                    fontSize = 11.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (summary.totalMonthlyIncomeCommitments > 0.0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val incFormatted = if (isBalanceVisible) {
                        "+" + CurrencyFormatter.format(
                            summary.totalMonthlyIncomeCommitments,
                            currencySymbol,
                            language = language
                        )
                    } else {
                        "$currencySymbol••••"
                    }
                    val incomeChipText = if (isBn) {
                        "নিয়মিত আয়: $incFormatted/মাস"
                    } else {
                        "Recurring income: $incFormatted/mo"
                    }
                    Surface(
                        shape = CircleShape,
                        color = IncomeGreen.copy(alpha = if (isDark) 0.14f else 0.09f),
                        border = BorderStroke(
                            0.75.dp,
                            IncomeGreen.copy(alpha = if (isDark) 0.26f else 0.18f)
                        )
                    ) {
                        Text(
                            text = incomeChipText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(incomeChipText, OutfitFontFamily),
                                color = incomeTint,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(AppSpacing.rowGap))
                HorizontalDivider(
                    color = BentoCardDefaults.borderColor(isDark),
                    thickness = 1.dp
                )

                val visibleItems = if (expanded) summary.items else summary.items.take(4)
                visibleItems.forEachIndexed { index, item ->
                    RecurringRadarItemRow(
                        item = item,
                        pendingLog = pendingLogs[item.id],
                        currencySymbol = currencySymbol,
                        language = language,
                        isDark = isDark,
                        isBalanceVisible = isBalanceVisible,
                        onRowClick = { onItemClick(item) },
                        onQuickLog = { onQuickLog(item) },
                        onUndoPendingLog = { onUndoPendingLog(item.id) }
                    )
                    if (index < visibleItems.lastIndex) {
                        HorizontalDivider(
                            color = BentoCardDefaults.borderColor(isDark),
                            thickness = 1.dp
                        )
                    }
                }

                if (summary.items.size > 4) {
                    HorizontalDivider(
                        color = BentoCardDefaults.borderColor(isDark),
                        thickness = 1.dp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val hiddenCount = summary.items.size - 4
                    val expandText = if (expanded) {
                        if (isBn) "কম দেখুন" else "Show less"
                    } else {
                        if (isBn) {
                            "আরও ${CurrencyFormatter.convertToBanglaDigits(hiddenCount.toString())}টি দেখুন"
                        } else {
                            "Show $hiddenCount more"
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { expanded = !expanded }
                            .padding(vertical = 8.dp)
                            .testTag("recurring_radar_expand_toggle"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = expandText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = bilingualFontFamily(expandText, OutfitFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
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

private fun formatConciseRecurringDay(day: Int, language: AppLanguage): String {
    val safeDay = day.coerceIn(1, 31)
    if (language == AppLanguage.BANGLA) {
        return "${CurrencyFormatter.convertToBanglaDigits(safeDay.toString())} তারিখ"
    }
    val suffix = when {
        safeDay in 11..13 -> "th"
        safeDay % 10 == 1 -> "st"
        safeDay % 10 == 2 -> "nd"
        safeDay % 10 == 3 -> "rd"
        else -> "th"
    }
    return "$safeDay$suffix"
}

@Composable
private fun RecurringRadarItemRow(
    item: RecurringRadarItem,
    pendingLog: PendingRecurringLogState?,
    currencySymbol: String,
    language: AppLanguage,
    isDark: Boolean,
    isBalanceVisible: Boolean = true,
    onRowClick: () -> Unit,
    onQuickLog: () -> Unit,
    onUndoPendingLog: () -> Unit
) {
    val isBn = language == AppLanguage.BANGLA
    val isLogged = item.status == RecurringDueStatus.LOGGED_THIS_MONTH
    val isIncome = item.type == TransactionType.INCOME
    val haptic = LocalHapticFeedback.current
    val incomeTint = semanticIncomeColor(isDark)

    val dueStatusText = when {
        pendingLog != null -> null
        item.status == RecurringDueStatus.LOGGED_THIS_MONTH -> null
        item.status == RecurringDueStatus.DUE_TODAY -> if (isBn) "আজ বাকি" else "Due today"
        item.status == RecurringDueStatus.OVERDUE -> {
            val d = abs(item.daysDelta)
            if (isBn) "${CurrencyFormatter.convertToBanglaDigits(d.toString())} দিন বিলম্ব" else "${d}d overdue"
        }
        else -> {
            val d = item.daysDelta
            if (isBn) "${CurrencyFormatter.convertToBanglaDigits(d.toString())} দিন পর" else "In ${d}d"
        }
    }

    val conciseDay = formatConciseRecurringDay(item.dayOfMonth, language)
    val baseSubtitle = if (item.accountName.isNotBlank()) "$conciseDay · ${item.accountName}" else conciseDay
    val subtitleText = if (dueStatusText != null) "$baseSubtitle · $dueStatusText" else baseSubtitle

    val formattedAmount = if (isBalanceVisible) {
        (if (isIncome) "+" else "") + CurrencyFormatter.format(
            item.amount,
            currencySymbol,
            language = language
        )
    } else {
        "$currencySymbol••••"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onRowClick)
            .padding(vertical = AppSpacing.rowGap)
            .testTag("recurring_item_row_${item.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Circular tinted icon + title + concise subtitle
        CategoryIcon(
            iconName = item.iconName,
            colorHex = item.colorHex,
            size = 38.dp
        )

        Spacer(modifier = Modifier.width(AppSpacing.rowGap))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = bilingualFontFamily(item.title, OutfitFontFamily),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (item.linkedDpsAccountId.isNotBlank() || item.linkedDpsInstrumentId.isNotBlank()) {
                    val dpsBadgeText = AppStrings.t("dps_recurring_badge", language)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = incomeTint.copy(alpha = if (isDark) 0.20f else 0.12f)
                    ) {
                        Text(
                            text = dpsBadgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(dpsBadgeText, OutfitFontFamily),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = incomeTint
                            ),
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                        )
                    }
                }
            }

            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = bilingualFontFamily(subtitleText, OutfitFontFamily),
                    color = if (item.status == RecurringDueStatus.OVERDUE && pendingLog == null) {
                        ExpenseRed.copy(alpha = 0.88f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontSize = 11.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(AppSpacing.rowGap))

        // Right: Right-aligned tabular amount + single compact status/action below
        val actionMode = when {
            pendingLog != null -> 1
            isLogged -> 2
            else -> 0
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = formattedAmount,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = bilingualFontFamily(formattedAmount, OutfitFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = if (isIncome) incomeTint else MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1
            )

            AnimatedContent(
                targetState = actionMode,
                transitionSpec = {
                    (fadeIn(tween(170)) + scaleIn(initialScale = 0.92f, animationSpec = tween(170))) togetherWith
                        (fadeOut(tween(130)) + scaleOut(targetScale = 0.94f, animationSpec = tween(130)))
                },
                label = "recurring_row_action_transition"
            ) { mode ->
                when (mode) {
                    1 -> {
                        val activePending = pendingLog
                        if (activePending != null) {
                            RecurringUndoCountdownPill(
                                itemId = item.id,
                                pendingLog = activePending,
                                language = language,
                                isDark = isDark,
                                onUndo = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUndoPendingLog()
                                }
                            )
                        }
                    }
                    2 -> {
                        val loggedLabel = if (isBn) "লগড" else "Logged"
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.testTag("recurring_logged_badge_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = if (isBn) "লগ করা হয়েছে" else "Logged",
                                tint = incomeTint,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = loggedLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(loggedLabel, OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    color = incomeTint,
                                    fontSize = 11.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                    else -> {
                        val logNowText = AppStrings.t("log_now", language)
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onQuickLog()
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .heightIn(min = 26.dp)
                                .testTag("recurring_log_now_btn_${item.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = AppStrings.t("confirm_and_log", language),
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = logNowText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(logNowText, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecurringUndoCountdownPill(
    itemId: String,
    pendingLog: PendingRecurringLogState,
    language: AppLanguage,
    isDark: Boolean,
    onUndo: () -> Unit
) {
    val isBn = language == AppLanguage.BANGLA
    val reducedMotion = rememberReducedMotionEnabled()
    val undoAccent = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)

    val progressAnim = remember(pendingLog.startedAtMillis) {
        val elapsed = (System.currentTimeMillis() - pendingLog.startedAtMillis)
            .coerceIn(0L, pendingLog.totalDurationMillis)
        val initialFraction = (1f - elapsed.toFloat() / pendingLog.totalDurationMillis.toFloat())
            .coerceIn(0f, 1f)
        Animatable(initialFraction)
    }

    LaunchedEffect(pendingLog.startedAtMillis, reducedMotion) {
        if (!reducedMotion) {
            val elapsed = (System.currentTimeMillis() - pendingLog.startedAtMillis)
                .coerceIn(0L, pendingLog.totalDurationMillis)
            val remainingMs = (pendingLog.totalDurationMillis - elapsed).coerceAtLeast(50L)
            progressAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = remainingMs.toInt(),
                    easing = LinearEasing
                )
            )
        }
    }

    val secText = if (isBn) {
        "${CurrencyFormatter.convertToBanglaDigits(pendingLog.remainingSeconds.toString())}সে"
    } else {
        "${pendingLog.remainingSeconds}s"
    }
    val progressFraction = if (reducedMotion) {
        (pendingLog.remainingSeconds / 5f).coerceIn(0f, 1f)
    } else {
        progressAnim.value.coerceIn(0f, 1f)
    }

    Surface(
        onClick = onUndo,
        shape = RoundedCornerShape(14.dp),
        color = undoAccent.copy(alpha = if (isDark) 0.16f else 0.10f),
        border = BorderStroke(1.dp, undoAccent.copy(alpha = if (isDark) 0.45f else 0.35f)),
        modifier = Modifier
            .height(38.dp)
            .testTag("recurring_undo_btn_$itemId")
    ) {
        Box(contentAlignment = Alignment.Center) {
            // Draining progress fill matching the 5-second grace period
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(14.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fraction = progressFraction)
                        .background(undoAccent.copy(alpha = if (isDark) 0.24f else 0.17f))
                )
            }

            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Undo,
                    contentDescription = AppStrings.t("undo", language),
                    tint = undoAccent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = AppStrings.t("undo", language),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = undoAccent,
                        fontSize = 11.5.sp
                    )
                )
                Text(
                    text = secText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = undoAccent,
                        fontSize = 11.sp,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRecurringCommitmentSheet(
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    currencySymbol: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (RecurringCommitmentRule) -> Unit,
    editingRule: RecurringCommitmentRule? = null,
    subcategories: List<SubcategoryEntity> = emptyList(),
    savingsInstruments: List<SavingsInstrument> = emptyList(),
    isBalanceVisible: Boolean = true
) {
    val isBn = language == AppLanguage.BANGLA
    val isEditing = editingRule != null && editingRule.id.isNotBlank()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val context = LocalContext.current
    val widgetSettings by WidgetSettingsStore.stateFlow(context).collectAsState()
    val effectiveBalanceVisible = isBalanceVisible && !widgetSettings.hideBalance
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
    val visibleAccounts = remember(accounts) { accounts.filter { !it.isHidden }.ifEmpty { accounts } }
    val spendingAccounts = remember(visibleAccounts) {
        visibleAccounts.filter { !it.isSavingsAccount() }.ifEmpty { visibleAccounts }
    }
    val dpsAccounts = remember(visibleAccounts) {
        visibleAccounts.filter { it.savingsKind() == SavingsAccountKind.DPS }
    }
    val dpsInstruments = remember(savingsInstruments) {
        savingsInstruments.filter { it.instrumentType == SavingsInstrumentType.DPS }
    }

    val initialAmountStr = remember(editingRule) {
        val amt = editingRule?.amount ?: 0.0
        if (amt <= 0.0) {
            ""
        } else if (amt % 1.0 == 0.0) {
            amt.toLong().toString()
        } else {
            amt.toString()
        }
    }

    var selectedType by remember(editingRule?.id) {
        mutableStateOf(editingRule?.type ?: TransactionType.EXPENSE)
    }
    var title by remember(editingRule?.id) {
        mutableStateOf(editingRule?.title ?: "")
    }
    var amountExpression by remember(editingRule?.id) {
        mutableStateOf(initialAmountStr)
    }
    var dayOfMonth by remember(editingRule?.id) {
        mutableIntStateOf(
            editingRule?.dayOfMonth?.coerceIn(1, 31)
                ?: Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        )
    }

    val availableCategories = remember(categories, selectedType) {
        categories.filter { cat ->
            cat.isActive && !cat.isTransfer &&
                if (selectedType == TransactionType.INCOME) cat.isIncome else !cat.isIncome
        }.sortedBy { it.sortOrder }
    }
    var selectedCategory by remember(editingRule?.id) {
        mutableStateOf(
            editingRule?.category?.takeIf { it.isNotBlank() }
                ?: availableCategories.firstOrNull {
                    it.name.contains("Rent", ignoreCase = true) || it.name.contains("Sub", ignoreCase = true)
                }?.name
                ?: availableCategories.firstOrNull()?.name
                ?: if (selectedType == TransactionType.INCOME) "Salary" else "Rent & Utilities"
        )
    }
    var selectedSubcategory by remember(editingRule?.id) {
        mutableStateOf(editingRule?.subcategory ?: "")
    }

    var expandedCategoryId by remember(editingRule?.id) {
        mutableStateOf<String?>(
            if (!editingRule?.subcategory.isNullOrBlank()) {
                availableCategories.firstOrNull {
                    it.name.equals(selectedCategory, ignoreCase = true)
                }?.id
            } else {
                null
            }
        )
    }

    LaunchedEffect(selectedType, availableCategories) {
        if (availableCategories.isNotEmpty() &&
            availableCategories.none { it.name.equals(selectedCategory, ignoreCase = true) }
        ) {
            selectedCategory = availableCategories.firstOrNull {
                it.name.contains("Rent", ignoreCase = true) || it.name.contains("Sub", ignoreCase = true)
            }?.name ?: availableCategories.first().name
            selectedSubcategory = ""
            expandedCategoryId = null
        }
    }

    val selectedCategoryEntity = remember(availableCategories, selectedCategory) {
        availableCategories.firstOrNull { it.name.equals(selectedCategory, ignoreCase = true) }
    }
    val categorySubcategories = remember(subcategories, selectedCategoryEntity) {
        selectedCategoryEntity?.let { cat ->
            subcategories.filter { it.categoryId == cat.id }.sortedBy { it.sortOrder }
        } ?: emptyList()
    }
    LaunchedEffect(categorySubcategories) {
        if (selectedSubcategory.isNotBlank() &&
            categorySubcategories.none { it.name.equals(selectedSubcategory, ignoreCase = true) }
        ) {
            selectedSubcategory = ""
        }
    }

    var linkedDpsAccountId by remember(editingRule?.id) {
        mutableStateOf(editingRule?.linkedDpsAccountId ?: "")
    }
    var linkedDpsInstrumentId by remember(editingRule?.id) {
        mutableStateOf(editingRule?.linkedDpsInstrumentId ?: "")
    }
    val isDpsLinked = linkedDpsAccountId.isNotBlank() || linkedDpsInstrumentId.isNotBlank()
    val selectableWallets = remember(isDpsLinked, spendingAccounts, visibleAccounts) {
        if (isDpsLinked) spendingAccounts else visibleAccounts
    }

    var selectedAccountId by remember(editingRule?.id, selectableWallets) {
        mutableStateOf(
            editingRule?.accountId?.takeIf { id -> selectableWallets.any { it.id == id } }
                ?: selectableWallets.firstOrNull()?.id
                ?: ""
        )
    }

    val evaluatedAmount = remember(amountExpression) {
        CalculatorEvaluator.evaluate(amountExpression).takeIf { !it.isNaN() && !it.isInfinite() } ?: 0.0
    }
    val canSave = title.trim().isNotEmpty() && evaluatedAmount > 0.0 && (selectedAccountId.isNotBlank() || isDpsLinked)

    val commitAndCloseCalculator: () -> Unit = {
        val evaluated = CalculatorEvaluator.evaluate(amountExpression)
        if (!evaluated.isNaN() && !evaluated.isInfinite()) {
            amountExpression = if (evaluated > 0.0) formatEvaluatedNumber(evaluated) else ""
        }
        isCalculatorVisible = false
    }

    // Track input focus, soft keyboard, and calculator visibility so Back dismisses
    // the active calculator first, then keyboard/focus, and only then closes the sheet.
    val hostDensity = LocalDensity.current
    val isHostImeVisible = WindowInsets.ime.getBottom(hostDensity) > 0
    var isDialogImeVisible by remember { mutableStateOf(false) }
    var isTitleFocused by remember { mutableStateOf(false) }
    val isAnyImeVisible = isHostImeVisible || isDialogImeVisible

    val expenseAccent = semanticExpenseColor(isDark)
    val incomeAccent = semanticIncomeColor(isDark)
    val unselectedPillBg = if (isDark) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f)
    }
    val unselectedPillBorder = BorderStroke(
        width = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.58f else 0.88f)
    )
    val selectedThemePillBg = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.20f else 0.11f)
    val selectedThemePillBorder = BorderStroke(1.35.dp, MaterialTheme.colorScheme.primary)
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
        shape = sheetShape,
        containerColor = MaterialTheme.colorScheme.surface,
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
            if (wasImeVisible && !isAnyImeVisible && isTitleFocused) {
                focusManager.clearFocus(force = true)
            }
            wasImeVisible = isAnyImeVisible
        }

        // Intercept Back gestures directly on the Dialog's own OnBackPressedDispatcher:
        // 1) Close in-app Calculator first, 2) Dismiss keyboard/focus next, 3) Only then close sheet.
        ModalBottomSheetBackHandler {
            when {
                isCalculatorVisible -> commitAndCloseCalculator()
                isAnyImeVisible || isTitleFocused -> {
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

        val formScrollState = rememberScrollState()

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
                    .testTag("add_recurring_commitment_sheet")
            ) {
                // Sleek compact drag handle inside Box (no excess 48dp white bar, dims with calculator scrim)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 6.dp),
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

                // Pinned Sheet Header (never scrolls into status bar)
                val headerTitle = if (isEditing) {
                    AppStrings.t("edit_recurring_item", language)
                } else {
                    AppStrings.t("add_recurring_item", language)
                }
                val headerSubtitle = if (isBn) {
                    "প্রতি মাসে এক ট্যাপে লগ করার জন্য সেট করুন"
                } else {
                    "Track monthly bills & subscriptions with 1-tap logging"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 0.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FlatEditorialIconBadge(
                        icon = Icons.Default.Autorenew,
                        tint = MaterialTheme.colorScheme.primary,
                        size = 40.dp,
                        iconSize = 20.dp,
                        isDark = isDark
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = bilingualFontFamily(headerTitle, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = headerSubtitle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = bilingualFontFamily(headerSubtitle, OutfitFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }

                if (formScrollState.value > 0) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.30f else 0.50f)
                    )
                }

                // Clipped scrollable form body cleanly below the pinned header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .clipToBounds()
                        .verticalScroll(formScrollState)
                        .then(if (!isAnyImeVisible) Modifier.navigationBarsPadding() else Modifier)
                        .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {

                // Semantic Type Toggle: Expenses (Red) / Income (Green) — 3D sliding pill
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(segmentedTrackBackground(isDark), RoundedCornerShape(16.dp))
                        .border(1.dp, segmentedTrackBorder(isDark), RoundedCornerShape(16.dp))
                        .padding(4.dp)
                ) {
                    val isIncomeSelected = selectedType == TransactionType.INCOME
                    val tabWidth = maxWidth / 2f
                    val indicatorOffsetX by animateDpAsState(
                        targetValue = if (isIncomeSelected) tabWidth else 0.dp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "recurring_type_pill_offset"
                    )
                    val activePillColor by animateColorAsState(
                        targetValue = if (isIncomeSelected) {
                            semanticIncomeButtonColor(isDark)
                        } else {
                            semanticExpenseButtonColor(isDark)
                        },
                        animationSpec = tween(durationMillis = 220),
                        label = "recurring_type_pill_color"
                    )

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(indicatorOffsetX.roundToPx(), 0) }
                            .width(tabWidth)
                            .fillMaxHeight()
                            .pill3DActive(
                                baseColor = activePillColor,
                                cornerRadius = 12.dp,
                                isDark = isDark
                            )
                    )

                    Row(modifier = Modifier.fillMaxSize()) {
                        listOf(
                            TransactionType.EXPENSE to AppStrings.t("expenses", language),
                            TransactionType.INCOME to AppStrings.t("income", language)
                        ).forEach { (type, label) ->
                            val isSelected = selectedType == type
                            val semanticAccent = if (type == TransactionType.EXPENSE) expenseAccent else incomeAccent
                            val textColor by animateColorAsState(
                                targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                animationSpec = tween(durationMillis = 200),
                                label = "recurring_type_text_${type.name}"
                            )
                            val dotColor by animateColorAsState(
                                targetValue = if (isSelected) Color.White else semanticAccent.copy(alpha = 0.65f),
                                animationSpec = tween(durationMillis = 200),
                                label = "recurring_type_dot_${type.name}"
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        selectedType = type
                                        if (type == TransactionType.INCOME) {
                                            linkedDpsAccountId = ""
                                            linkedDpsInstrumentId = ""
                                        }
                                        focusManager.clearFocus(force = true)
                                        keyboardController?.hide()
                                    }
                                    .testTag(
                                        if (type == TransactionType.EXPENSE) "recurring_type_expense"
                                        else "recurring_type_income"
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = textColor
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Optional DPS Link Selector (when DPS accounts or instruments exist)
                if (selectedType == TransactionType.EXPENSE && (dpsAccounts.isNotEmpty() || dpsInstruments.isNotEmpty())) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val linkedDpsLabel = AppStrings.t("linked_dps_label", language)
                        Text(
                            text = linkedDpsLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = bilingualFontFamily(linkedDpsLabel, OutfitFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        val dpsAccent = incomeAccent
                        val noneLabel = if (isBn) "সাধারণ বিল" else "Standard bill"
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(end = 4.dp)
                        ) {
                            item(key = "dps_none") {
                                val isNone = !isDpsLinked
                                Surface(
                                    onClick = {
                                        linkedDpsAccountId = ""
                                        linkedDpsInstrumentId = ""
                                        focusManager.clearFocus(force = true)
                                        keyboardController?.hide()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isNone) selectedThemePillBg else unselectedPillBg,
                                    border = if (isNone) selectedThemePillBorder else unselectedPillBorder
                                ) {
                                    Text(
                                        text = noneLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = bilingualFontFamily(noneLabel, OutfitFontFamily),
                                            fontWeight = if (isNone) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isNone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        ),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            items(dpsAccounts, key = { "dps_acc_${it.id}" }) { dpsAcc ->
                                val isPicked = linkedDpsAccountId == dpsAcc.id
                                val instAmt = dpsAcc.savingsInstallmentAmount()
                                Surface(
                                    onClick = {
                                        linkedDpsAccountId = dpsAcc.id
                                        linkedDpsInstrumentId = ""
                                        if (title.isBlank()) title = dpsAcc.name
                                        if (amountExpression.isBlank() && instAmt > 0.0) {
                                            amountExpression = formatEvaluatedNumber(instAmt)
                                        }
                                        if (selectedAccountId == dpsAcc.id) {
                                            selectedAccountId = spendingAccounts.firstOrNull { it.id != dpsAcc.id }?.id ?: ""
                                        }
                                        focusManager.clearFocus(force = true)
                                        keyboardController?.hide()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isPicked) dpsAccent.copy(alpha = if (isDark) 0.22f else 0.12f) else unselectedPillBg,
                                    border = if (isPicked) BorderStroke(1.4.dp, dpsAccent) else unselectedPillBorder,
                                    modifier = Modifier.testTag("recurring_dps_acc_${dpsAcc.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Savings,
                                            contentDescription = null,
                                            tint = dpsAccent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = dpsAcc.name,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = bilingualFontFamily(dpsAcc.name, OutfitFontFamily),
                                                fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isPicked) dpsAccent else MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                    }
                                }
                            }
                            items(dpsInstruments, key = { "dps_inst_${it.id}" }) { dpsInst ->
                                val isPicked = linkedDpsInstrumentId == dpsInst.id
                                val dpsName = dpsInst.title.ifBlank { dpsInst.providerName.ifBlank { "DPS" } }
                                Surface(
                                    onClick = {
                                        linkedDpsInstrumentId = dpsInst.id
                                        linkedDpsAccountId = ""
                                        if (title.isBlank()) title = dpsName
                                        if (amountExpression.isBlank() && dpsInst.installmentAmount > 0.0) {
                                            amountExpression = formatEvaluatedNumber(dpsInst.installmentAmount)
                                        }
                                        focusManager.clearFocus(force = true)
                                        keyboardController?.hide()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isPicked) dpsAccent.copy(alpha = if (isDark) 0.22f else 0.12f) else unselectedPillBg,
                                    border = if (isPicked) BorderStroke(1.4.dp, dpsAccent) else unselectedPillBorder,
                                    modifier = Modifier.testTag("recurring_dps_inst_${dpsInst.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Savings,
                                            contentDescription = null,
                                            tint = dpsAccent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = dpsName,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = bilingualFontFamily(dpsName, OutfitFontFamily),
                                                fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isPicked) dpsAccent else MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Name input
                val nameLabel = if (isBn) "নাম (যেমন: ইন্টারনেট, Netflix, বাসা ভাড়া)" else "Name (e.g., Internet, Netflix, Rent)"
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = {
                        Text(
                            text = nameLabel,
                            fontFamily = bilingualFontFamily(nameLabel, OutfitFontFamily),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = bilingualFontFamily(title, OutfitFontFamily)
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(
                        onNext = {
                            keyboardController?.hide()
                            focusManager.clearFocus(force = true)
                            isCalculatorVisible = true
                        }
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.65f else 0.95f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            isTitleFocused = focusState.isFocused
                            if (focusState.isFocused && isCalculatorVisible) {
                                commitAndCloseCalculator()
                            }
                        }
                        .testTag("recurring_title_input")
                )

                // Monthly Amount (৳) — Opens in-app CalculatorKeypad on tap (no system keyboard)
                val amountLabel = if (isBn) "মাসিক পরিমাণ ($currencySymbol)" else "Monthly Amount ($currencySymbol)"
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
                        isCalculatorVisible = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCalculatorVisible) {
                        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.12f else 0.05f)
                    } else if (isDark) {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (isCalculatorVisible) 1.6.dp else 1.dp,
                        color = if (isCalculatorVisible) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.65f else 0.95f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recurring_amount_input")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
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
                                    color = if (isCalculatorVisible) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = currencySymbol,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = bilingualFontFamily(currencySymbol, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = if (formattedAmountDisplay.isEmpty()) {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                )
                                Text(
                                    text = if (formattedAmountDisplay.isEmpty()) amountPlaceholder else formattedAmountDisplay,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = if (formattedAmountDisplay.isEmpty()) {
                                            bilingualFontFamily(amountPlaceholder, OutfitFontFamily)
                                        } else {
                                            bilingualFontFamily(formattedAmountDisplay, OutfitFontFamily)
                                        },
                                        fontWeight = if (formattedAmountDisplay.isEmpty()) FontWeight.Normal else FontWeight.Bold,
                                        fontSize = if (formattedAmountDisplay.isEmpty()) 14.sp else 18.sp,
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
                                            color = MaterialTheme.colorScheme.primary,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Calculate,
                                contentDescription = amountLabel,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Monthly billing day picker (with subtle border strokes on pills)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val billingLabel = if (isBn) "প্রতি মাসের বিল তারিখ" else "Monthly billing day"
                    val selectedDayBadge = RecurringRadarCalculator.formatOrdinalDay(dayOfMonth, language)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = billingLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = bilingualFontFamily(billingLabel, OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = selectedThemePillBg,
                            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = selectedDayBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(selectedDayBadge, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontFeatureSettings = "tnum"
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        (1..31).forEach { day ->
                            val isPicked = dayOfMonth == day
                            val label = if (isBn) CurrencyFormatter.convertToBanglaDigits(day.toString()) else day.toString()
                            Surface(
                                onClick = {
                                    dayOfMonth = day
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                },
                                shape = CircleShape,
                                color = if (isPicked) MaterialTheme.colorScheme.primary else unselectedPillBg,
                                border = if (isPicked) selectedThemePillBorder else unselectedPillBorder,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                                            fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isPicked) Color.White else MaterialTheme.colorScheme.onSurface,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Horizontal scrolling Categories with inline Subcategory pills anchored directly below the tapped Category
                if (availableCategories.isNotEmpty()) {
                    val subcategoriesByCategory = remember(subcategories) {
                        subcategories.groupBy { it.categoryId }.mapValues { (_, list) ->
                            list.sortedBy { it.sortOrder }
                        }
                    }
                    val categoryListState = rememberLazyListState()
                    val categoryCoroutineScope = rememberCoroutineScope()
                    val pillBaseStyle = MaterialTheme.typography.labelMedium
                    var categoryContainerRootX by remember { mutableFloatStateOf(0f) }
                    var categoryContainerWidthPx by remember { mutableFloatStateOf(0f) }
                    val pillCenterXById = remember { mutableStateMapOf<String, Float>() }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coords ->
                                categoryContainerRootX = coords.positionInRoot().x
                                categoryContainerWidthPx = coords.size.width.toFloat()
                            },
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val categorySectionLabel = if (isBn) "ক্যাটাগরি" else "Category"
                        Text(
                            text = categorySectionLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = bilingualFontFamily(categorySectionLabel, OutfitFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )

                        LazyRow(
                            state = categoryListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recurring_categories_row"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(end = 4.dp)
                        ) {
                            itemsIndexed(availableCategories, key = { _, cat -> cat.id }) { index, cat ->
                                val isPicked = selectedCategory.equals(cat.name, ignoreCase = true)
                                val catSubs = subcategoriesByCategory[cat.id].orEmpty()
                                val hasSubs = catSubs.isNotEmpty()
                                val isExpanded = hasSubs && expandedCategoryId == cat.id
                                val displayName = cat.getDisplayName(language)
                                val chevronRotation by animateFloatAsState(
                                    targetValue = if (isExpanded) 180f else 0f,
                                    animationSpec = tween(durationMillis = 180),
                                    label = "recurring_cat_chevron_${cat.id}"
                                )

                                Surface(
                                    onClick = {
                                        selectedCategory = cat.name
                                        if (catSubs.none { it.name.equals(selectedSubcategory, ignoreCase = true) }) {
                                            selectedSubcategory = ""
                                        }
                                        val nextExpandedId = if (hasSubs) {
                                            if (isExpanded && isPicked) null else cat.id
                                        } else {
                                            null
                                        }
                                        expandedCategoryId = nextExpandedId
                                        if (nextExpandedId != null) {
                                            categoryCoroutineScope.launch {
                                                categoryListState.animateScrollToItem(index, scrollOffset = -24)
                                            }
                                        }
                                        focusManager.clearFocus(force = true)
                                        keyboardController?.hide()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isPicked) selectedThemePillBg else unselectedPillBg,
                                    border = if (isPicked) selectedThemePillBorder else unselectedPillBorder,
                                    modifier = Modifier
                                        .onGloballyPositioned { coords ->
                                            val centerX = (coords.positionInRoot().x - categoryContainerRootX) +
                                                (coords.size.width / 2f)
                                            pillCenterXById[cat.id] = centerX
                                        }
                                        .testTag("recurring_category_pill_${cat.name}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CategoryIcon(
                                            iconName = cat.iconName,
                                            colorHex = cat.colorHex,
                                            size = 22.dp
                                        )
                                        Text(
                                            text = displayName,
                                            style = pillBaseStyle.copy(
                                                fontFamily = bilingualFontFamily(displayName, OutfitFontFamily),
                                                fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isPicked) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            ),
                                            maxLines = 1
                                        )
                                        if (hasSubs) {
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = if (isPicked) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .graphicsLayer { rotationZ = chevronRotation }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Subcategory pills anchored directly underneath the tapped category pill
                        val expandedCat = remember(availableCategories, expandedCategoryId) {
                            availableCategories.firstOrNull { it.id == expandedCategoryId }
                        }
                        val expandedSubs = expandedCat?.let { subcategoriesByCategory[it.id] }.orEmpty()

                        AnimatedVisibility(
                            visible = expandedCat != null && expandedSubs.isNotEmpty(),
                            enter = expandVertically(animationSpec = tween(200, easing = FastOutSlowInEasing)) +
                                fadeIn(animationSpec = tween(160)),
                            exit = shrinkVertically(animationSpec = tween(160, easing = FastOutSlowInEasing)) +
                                fadeOut(animationSpec = tween(120))
                        ) {
                            val activeCat = expandedCat
                            val isNoneSelected = selectedSubcategory.isBlank()
                            val noneLabel = if (isBn) "কোনোটি না" else "None"
                            val rawCenterX = activeCat?.let { pillCenterXById[it.id] }
                            val trayBg = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.10f else 0.055f)
                            val trayBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.30f else 0.22f)

                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Subtle pointer notch aligned right below the tapped category pill
                                if (rawCenterX != null && categoryContainerWidthPx > 0f) {
                                    val minMarginPx = with(dialogDensity) { 22.dp.toPx() }
                                    val maxCenterPx = (categoryContainerWidthPx - minMarginPx).coerceAtLeast(minMarginPx)
                                    val targetPointerX = rawCenterX.coerceIn(minMarginPx, maxCenterPx)
                                    val animatedPointerX by animateFloatAsState(
                                        targetValue = targetPointerX,
                                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                        label = "recurring_sub_pointer_x"
                                    )
                                    val isPointerVisible = rawCenterX in -12f..(categoryContainerWidthPx + 12f)
                                    if (isPointerVisible) {
                                        Canvas(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(7.dp)
                                        ) {
                                            val halfBase = 6.dp.toPx()
                                            val cx = animatedPointerX.coerceIn(halfBase + 8.dp.toPx(), size.width - halfBase - 8.dp.toPx())
                                            val triangle = Path().apply {
                                                moveTo(cx - halfBase, size.height)
                                                lineTo(cx, 0f)
                                                lineTo(cx + halfBase, size.height)
                                                close()
                                            }
                                            drawPath(path = triangle, color = trayBg)
                                            val outline = Path().apply {
                                                moveTo(cx - halfBase, size.height)
                                                lineTo(cx, 0f)
                                                lineTo(cx + halfBase, size.height)
                                            }
                                            drawPath(
                                                path = outline,
                                                color = trayBorderColor,
                                                style = Stroke(width = 1.dp.toPx())
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = trayBg,
                                    border = BorderStroke(1.dp, trayBorderColor),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("recurring_subcategory_row")
                                    ) {
                                        item(key = "none") {
                                            Surface(
                                                onClick = {
                                                    if (activeCat != null) {
                                                        selectedCategory = activeCat.name
                                                    }
                                                    selectedSubcategory = ""
                                                    focusManager.clearFocus(force = true)
                                                    keyboardController?.hide()
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isNoneSelected) selectedThemePillBg else MaterialTheme.colorScheme.surface,
                                                border = if (isNoneSelected) selectedThemePillBorder else unselectedPillBorder
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    if (isNoneSelected) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = noneLabel,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontFamily = bilingualFontFamily(noneLabel, OutfitFontFamily),
                                                            fontWeight = if (isNoneSelected) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (isNoneSelected) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurface
                                                            }
                                                        )
                                                    )
                                                }
                                            }
                                        }

                                        itemsIndexed(expandedSubs, key = { _, sub -> sub.id }) { index, sub ->
                                            val isSubPicked = selectedSubcategory.equals(sub.name, ignoreCase = true)
                                            val subLabel = sub.getDisplayName(language)
                                            val bulletColor = CategorySelectionSheetStyle.subcategoryBulletColor(index, isDark)
                                            Surface(
                                                onClick = {
                                                    if (activeCat != null) {
                                                        selectedCategory = activeCat.name
                                                    }
                                                    selectedSubcategory = if (isSubPicked) "" else sub.name
                                                    focusManager.clearFocus(force = true)
                                                    keyboardController?.hide()
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isSubPicked) selectedThemePillBg else MaterialTheme.colorScheme.surface,
                                                border = if (isSubPicked) selectedThemePillBorder else unselectedPillBorder
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .clip(CircleShape)
                                                            .background(bulletColor)
                                                    )
                                                    Text(
                                                        text = subLabel,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontFamily = bilingualFontFamily(subLabel, OutfitFontFamily),
                                                            fontWeight = if (isSubPicked) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (isSubPicked) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurface
                                                            }
                                                        )
                                                    )
                                                    if (isSubPicked) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(13.dp)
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

                // Wallet cards with mini account/card thumbnails, tabular balance, and clear selected checkmark
                if (selectableWallets.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val walletSectionLabel = if (isDpsLinked) {
                            AppStrings.t("pay_from_wallet_label", language)
                        } else if (isBn) {
                            "ওয়ালেট"
                        } else {
                            "Wallet"
                        }
                        Text(
                            text = walletSectionLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = bilingualFontFamily(walletSectionLabel, OutfitFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.rowGap),
                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(selectableWallets, key = { it.id }) { acc ->
                                val isPicked = selectedAccountId == acc.id
                                val rawWalletColor = remember(acc.colorHex, acc.type, acc.institution, acc.name) {
                                    resolveAccountCardColor(acc)
                                }
                                val walletAccent = remember(rawWalletColor, isDark) {
                                    if (isDark) {
                                        if (rawWalletColor.luminance() < 0.25f) {
                                            lerp(rawWalletColor, Color.White, 0.30f)
                                        } else {
                                            rawWalletColor
                                        }
                                    } else {
                                        if (rawWalletColor.luminance() > 0.72f) {
                                            lerp(rawWalletColor, Color.Black, 0.28f)
                                        } else {
                                            rawWalletColor
                                        }
                                    }
                                }
                                val balanceStr = if (effectiveBalanceVisible) {
                                    CurrencyFormatter.format(acc.balance, currencySymbol, language = language)
                                } else {
                                    "$currencySymbol••••••"
                                }
                                val balanceColor = when {
                                    !effectiveBalanceVisible -> MaterialTheme.colorScheme.onSurfaceVariant
                                    acc.balance >= 0.0 -> incomeAccent
                                    else -> expenseAccent
                                }

                                Surface(
                                    onClick = {
                                        selectedAccountId = acc.id
                                        focusManager.clearFocus(force = true)
                                        keyboardController?.hide()
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (isPicked) 1.6.dp else 1.dp,
                                        color = if (isPicked) {
                                            walletAccent
                                        } else {
                                            walletAccent.copy(alpha = if (isDark) 0.28f else 0.22f)
                                        }
                                    ),
                                    shadowElevation = if (isPicked) 3.dp else 0.dp,
                                    modifier = Modifier
                                        .widthIn(min = 148.dp, max = 240.dp)
                                        .width(IntrinsicSize.Max)
                                        .testTag("recurring_wallet_pill_${acc.id}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                if (isPicked) {
                                                    rawWalletColor.copy(alpha = if (isDark) 0.16f else 0.10f)
                                                } else if (isDark) {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f)
                                                } else {
                                                    Color.Transparent
                                                }
                                            )
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            HishabPatiMiniAccountCard(
                                                account = acc,
                                                currencySymbol = currencySymbol,
                                                width = 46.dp
                                            )

                                            Spacer(modifier = Modifier.width(10.dp))

                                            Box(
                                                modifier = Modifier.size(20.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isPicked) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .clip(CircleShape)
                                                            .background(walletAccent),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = AppStrings.t("selected", language),
                                                            tint = if (walletAccent.luminance() > 0.65f) Color(0xFF0F172A) else Color.White,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))

                                        Text(
                                            text = acc.name,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = bilingualFontFamily(acc.name, OutfitFontFamily),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Spacer(modifier = Modifier.height(2.dp))

                                        Text(
                                            text = balanceStr,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = bilingualFontFamily(balanceStr, OutfitFontFamily),
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp,
                                                color = balanceColor,
                                                fontFeatureSettings = "tnum"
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
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Proportionate Cancel & Save actions (equal width)
                val cancelLabel = AppStrings.t("cancel", language)
                val saveLabel = AppStrings.t("save", language)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            keyboardController?.hide()
                            focusManager.clearFocus(force = true)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.7f else 0.95f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("recurring_cancel_button")
                    ) {
                        Text(
                            text = cancelLabel,
                            fontFamily = bilingualFontFamily(cancelLabel, OutfitFontFamily),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Button(
                        onClick = {
                            if (canSave) {
                                keyboardController?.hide()
                                focusManager.clearFocus(force = true)
                                onSave(
                                    RecurringCommitmentRule(
                                        id = editingRule?.id?.takeIf { it.isNotBlank() }
                                            ?: "rec_${System.currentTimeMillis()}",
                                        title = title.trim(),
                                        amount = evaluatedAmount,
                                        type = selectedType,
                                        category = selectedCategory,
                                        subcategory = selectedSubcategory,
                                        accountId = selectedAccountId,
                                        dayOfMonth = dayOfMonth,
                                        notes = editingRule?.notes ?: "",
                                        linkedDpsAccountId = linkedDpsAccountId,
                                        linkedDpsInstrumentId = linkedDpsInstrumentId
                                    )
                                )
                            }
                        },
                        enabled = canSave,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("recurring_save_button")
                    ) {
                        Text(
                            text = saveLabel,
                            fontFamily = bilingualFontFamily(saveLabel, OutfitFontFamily),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            // Soft dim scrim + In-App Calculator Keypad sliding up from bottom on Amount tap
            val scrimTargetColor = when {
                !isCalculatorVisible -> Color.Transparent
                isDark -> Color.Black.copy(alpha = 0.56f)
                else -> Color.Black.copy(alpha = 0.34f)
            }
            val animatedScrimColor by animateColorAsState(
                targetValue = scrimTargetColor,
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                label = "recurring_calc_scrim"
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
                    onExpressionChange = { amountExpression = it },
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

/**
 * Registers a Back callback directly on the ModalBottomSheet's own ComponentDialog
 * OnBackPressedDispatcher (handling both legacy KEYCODE_BACK and API 33+ predictive Back
 * when paired with `ModalBottomSheetProperties(shouldDismissOnBackPress = false)`).
 * Safely waits for window attachment so the Dialog's ViewTreeOnBackPressedDispatcherOwner
 * is always found.
 */
@Composable
internal fun ModalBottomSheetBackHandler(
    onBack: () -> Unit
) {
    val dialogView = LocalView.current
    val currentOnBack by rememberUpdatedState(onBack)

    DisposableEffect(dialogView) {
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                currentOnBack()
            }
        }
        var registered = false

        fun tryRegister(view: View) {
            if (registered) return
            val owner = view.findViewTreeOnBackPressedDispatcherOwner()
                ?: view.rootView?.findViewTreeOnBackPressedDispatcherOwner()
            if (owner != null) {
                owner.onBackPressedDispatcher.addCallback(callback)
                registered = true
            }
        }

        val attachListener = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                tryRegister(v)
            }

            override fun onViewDetachedFromWindow(v: View) = Unit
        }

        tryRegister(dialogView)
        if (!registered) {
            dialogView.addOnAttachStateChangeListener(attachListener)
            dialogView.post { tryRegister(dialogView) }
        }

        onDispose {
            dialogView.removeOnAttachStateChangeListener(attachListener)
            callback.remove()
        }
    }
}
