package com.example.ui.screens.plan

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.backup.FinancialIntegrityValidator
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.AppLanguage
import com.example.data.model.TransactionType
import com.example.ui.components.CategoryIcon
import com.example.ui.components.TranslucentCard
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

data class RecurringCommitmentRule(
    val id: String,
    val title: String,
    val amount: Double,
    val type: TransactionType = TransactionType.EXPENSE,
    val category: String = "Rent & Utilities",
    val subcategory: String = "",
    val accountId: String = "",
    val dayOfMonth: Int = 1,
    val notes: String = ""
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
    val lastLoggedTransactionId: String? = null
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
            .filter { tx -> tx.type == TransactionType.EXPENSE || tx.type == TransactionType.INCOME }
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
            val resolvedAccount = accountsById[rule.accountId] ?: defaultAccount
            val (iconName, colorHex) = resolveCategoryVisual(rule.category, rule.type)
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
                lastLoggedTransactionId = latestTx?.id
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
    onItemClick: (RecurringRadarItem) -> Unit = {}
) {
    val isBn = language == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var expanded by remember { mutableStateOf(false) }

    TranslucentCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .animateContentSize()
            .testTag("plan_recurring_radar_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (summary.items.isEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.12f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Autorenew,
                                contentDescription = AppStrings.t("recurring_radar_title", language),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = AppStrings.t("monthly_commitments", language),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = CurrencyFormatter.format(
                                    summary.totalMonthlyExpenseCommitments,
                                    currencySymbol,
                                    language = language
                                ),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 22.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = AppStrings.t("per_month_short", language),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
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
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFF59E0B).copy(alpha = if (isDark) 0.22f else 0.13f)
                            ) {
                                Text(
                                    text = pendingText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                                        fontSize = 11.sp
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        val loggedText = if (isBn) {
                            "${CurrencyFormatter.convertToBanglaDigits(summary.loggedCount.toString())} লগড"
                        } else {
                            "${summary.loggedCount} logged"
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = IncomeGreen.copy(alpha = if (isDark) 0.20f else 0.12f)
                        ) {
                            Text(
                                text = loggedText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color(0xFF34D399) else Color(0xFF047857),
                                    fontSize = 11.sp
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (summary.totalMonthlyIncomeCommitments > 0.0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val incFormatted = CurrencyFormatter.format(
                        summary.totalMonthlyIncomeCommitments,
                        currencySymbol,
                        language = language
                    )
                    Text(
                        text = if (isBn) {
                            "নিয়মিত আয়: +$incFormatted/মাস"
                        } else {
                            "Recurring income: +$incFormatted/mo"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = IncomeGreen,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    thickness = 0.8.dp
                )
                Spacer(modifier = Modifier.height(6.dp))

                val visibleItems = if (expanded) summary.items else summary.items.take(4)
                visibleItems.forEachIndexed { index, item ->
                    RecurringRadarItemRow(
                        item = item,
                        pendingLog = pendingLogs[item.id],
                        currencySymbol = currencySymbol,
                        language = language,
                        isDark = isDark,
                        onRowClick = { onItemClick(item) },
                        onQuickLog = { onQuickLog(item) },
                        onUndoPendingLog = { onUndoPendingLog(item.id) }
                    )
                    if (index < visibleItems.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                            thickness = 0.6.dp,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }

                if (summary.items.size > 4) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val hiddenCount = summary.items.size - 4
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
                            text = if (expanded) {
                                if (isBn) "কম দেখুন" else "Show less"
                            } else {
                                if (isBn) {
                                    "আরও ${CurrencyFormatter.convertToBanglaDigits(hiddenCount.toString())}টি দেখুন"
                                } else {
                                    "Show $hiddenCount more"
                                }
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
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

@Composable
private fun RecurringRadarItemRow(
    item: RecurringRadarItem,
    pendingLog: PendingRecurringLogState?,
    currencySymbol: String,
    language: AppLanguage,
    isDark: Boolean,
    onRowClick: () -> Unit,
    onQuickLog: () -> Unit,
    onUndoPendingLog: () -> Unit
) {
    val isBn = language == AppLanguage.BANGLA
    val isLogged = item.status == RecurringDueStatus.LOGGED_THIS_MONTH
    val isIncome = item.type == TransactionType.INCOME
    val haptic = LocalHapticFeedback.current

    val statusChipLabel = when {
        pendingLog != null -> {
            val s = if (isBn) {
                CurrencyFormatter.convertToBanglaDigits(pendingLog.remainingSeconds.toString())
            } else {
                pendingLog.remainingSeconds.toString()
            }
            if (isBn) "${s}সে-এ লগ হবে" else "Logging in ${s}s"
        }
        item.status == RecurringDueStatus.LOGGED_THIS_MONTH -> if (isBn) "লগড" else "Logged"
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

    val statusColor = when {
        pendingLog != null -> if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
        item.status == RecurringDueStatus.LOGGED_THIS_MONTH -> if (isDark) Color(0xFF34D399) else Color(0xFF059669)
        item.status == RecurringDueStatus.DUE_TODAY -> if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
        item.status == RecurringDueStatus.OVERDUE -> ExpenseRed
        else -> MaterialTheme.colorScheme.primary
    }

    val scheduleText = RecurringRadarCalculator.formatOrdinalDay(item.dayOfMonth, language)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onRowClick)
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .testTag("recurring_item_row_${item.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIcon(
            iconName = item.iconName,
            colorHex = item.colorHex,
            size = 38.dp
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = if (item.accountName.isNotBlank()) "$scheduleText · ${item.accountName}" else scheduleText,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                    fontSize = 11.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(3.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = (if (isIncome) "+" else "") + CurrencyFormatter.format(
                        item.amount,
                        currencySymbol,
                        language = language
                    ),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (isIncome) IncomeGreen else MaterialTheme.colorScheme.onSurface,
                        fontSize = 12.5.sp,
                        fontFeatureSettings = "tnum"
                    )
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = statusColor.copy(alpha = if (isDark) 0.20f else 0.11f)
                ) {
                    Text(
                        text = statusChipLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor,
                            fontFeatureSettings = "tnum"
                        ),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        val actionMode = when {
            pendingLog != null -> 1
            isLogged -> 2
            else -> 0
        }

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
                    Surface(
                        onClick = onRowClick,
                        shape = RoundedCornerShape(14.dp),
                        color = IncomeGreen.copy(alpha = if (isDark) 0.18f else 0.11f),
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag("recurring_logged_badge_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = if (isBn) "লগ করা হয়েছে" else "Logged",
                                tint = if (isDark) Color(0xFF34D399) else IncomeGreen,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isBn) "লগড" else "Logged",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color(0xFF34D399) else Color(0xFF047857),
                                    fontSize = 11.5.sp
                                )
                            )
                        }
                    }
                }
                else -> {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onQuickLog()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .testTag("recurring_log_now_btn_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = AppStrings.t("confirm_and_log", language),
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = AppStrings.t("log_now", language),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 11.5.sp
                                )
                            )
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
    editingRule: RecurringCommitmentRule? = null
) {
    val isBn = language == AppLanguage.BANGLA
    val isEditing = editingRule != null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val visibleAccounts = remember(accounts) { accounts.filter { !it.isHidden }.ifEmpty { accounts } }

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
    var amountText by remember(editingRule?.id) {
        mutableStateOf(initialAmountStr)
    }
    var dayOfMonth by remember(editingRule?.id) {
        mutableIntStateOf(
            editingRule?.dayOfMonth?.coerceIn(1, 31)
                ?: Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        )
    }
    var notes by remember(editingRule?.id) {
        mutableStateOf(editingRule?.notes ?: "")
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
    LaunchedEffect(selectedType, availableCategories) {
        if (availableCategories.isNotEmpty() &&
            availableCategories.none { it.name.equals(selectedCategory, ignoreCase = true) }
        ) {
            selectedCategory = availableCategories.firstOrNull {
                it.name.contains("Rent", ignoreCase = true) || it.name.contains("Sub", ignoreCase = true)
            }?.name ?: availableCategories.first().name
        }
    }

    var selectedAccountId by remember(editingRule?.id, visibleAccounts) {
        mutableStateOf(
            editingRule?.accountId?.takeIf { id -> visibleAccounts.any { it.id == id } }
                ?: visibleAccounts.firstOrNull()?.id
                ?: ""
        )
    }

    val parsedAmount = amountText.trim().replace(",", "").toDoubleOrNull() ?: 0.0
    val canSave = title.trim().isNotEmpty() && parsedAmount > 0.0 && selectedAccountId.isNotBlank()

    // Track input focus & soft keyboard visibility across both host and dialog windows so
    // Back gesture closes the keyboard / clears focus FIRST instead of dismissing the entire modal.
    val hostDensity = LocalDensity.current
    val isHostImeVisible = WindowInsets.ime.getBottom(hostDensity) > 0
    var isDialogImeVisible by remember { mutableStateOf(false) }
    var isTitleFocused by remember { mutableStateOf(false) }
    var isAmountFocused by remember { mutableStateOf(false) }
    var isNotesFocused by remember { mutableStateOf(false) }
    val isAnyInputFocused = isTitleFocused || isAmountFocused || isNotesFocused
    val isAnyImeVisible = isHostImeVisible || isDialogImeVisible
    val isKeyboardOrInputActive = isAnyImeVisible || isAnyInputFocused

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = !isKeyboardOrInputActive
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

        // When the system IME itself intercepts Back and closes the keyboard, clear input focus
        // so the subsequent Back gesture cleanly closes the modal.
        var wasImeVisible by remember { mutableStateOf(false) }
        LaunchedEffect(isAnyImeVisible) {
            if (wasImeVisible && !isAnyImeVisible && isAnyInputFocused) {
                focusManager.clearFocus(force = true)
            }
            wasImeVisible = isAnyImeVisible
        }

        // Intercept Back while keyboard or text field is active to close keyboard / clear focus first.
        BackHandler(enabled = isKeyboardOrInputActive) {
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("add_recurring_commitment_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Autorenew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = if (isEditing) {
                            AppStrings.t("edit_recurring_item", language)
                        } else {
                            AppStrings.t("add_recurring_item", language)
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Text(
                        text = if (isBn) "প্রতি মাসে এক ট্যাপে লগ করার জন্য সেট করুন" else "Track monthly bills & subscriptions with 1-tap logging",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    )
                }
            }

            // Type Toggle: Expense / Income
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    TransactionType.EXPENSE to AppStrings.t("expenses", language),
                    TransactionType.INCOME to AppStrings.t("income", language)
                ).forEach { (type, label) ->
                    val isSelected = selectedType == type
                    Surface(
                        onClick = { selectedType = type },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }
            }

            // Title input
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(if (isBn) "নাম (যেমন: ইন্টারনেট, Netflix, বাসা ভাড়া)" else "Name (e.g., Internet, Netflix, Rent)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isTitleFocused = it.isFocused }
                    .testTag("recurring_title_input")
            )

            // Amount input
            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() || it == '.' }
                    if (filtered.count { it == '.' } <= 1) amountText = filtered
                },
                label = { Text(if (isBn) "মাসিক পরিমাণ ($currencySymbol)" else "Monthly Amount ($currencySymbol)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        keyboardController?.hide()
                        focusManager.clearFocus(force = true)
                    }
                ),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isAmountFocused = it.isFocused }
                    .testTag("recurring_amount_input")
            )

            // Billing Day of Month picker
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                        text = if (isBn) "প্রতি মাসের বিল তারিখ" else "Monthly billing day",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..31).forEach { day ->
                        val isPicked = dayOfMonth == day
                        val label = if (isBn) CurrencyFormatter.convertToBanglaDigits(day.toString()) else day.toString()
                        Surface(
                            onClick = { dayOfMonth = day },
                            shape = CircleShape,
                            color = if (isPicked) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isPicked) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Category picker
            if (availableCategories.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isBn) "ক্যাটাগরি" else "Category",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 4.dp)
                    ) {
                        items(availableCategories, key = { it.id }) { cat ->
                            val isPicked = selectedCategory.equals(cat.name, ignoreCase = true)
                            Surface(
                                onClick = { selectedCategory = cat.name },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isPicked) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = if (isPicked) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CategoryIcon(
                                        iconName = cat.iconName,
                                        colorHex = cat.colorHex,
                                        size = 22.dp
                                    )
                                    Text(
                                        text = cat.getDisplayName(language),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Wallet picker
            if (visibleAccounts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isBn) "ওয়ালেট" else "Wallet",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 4.dp)
                    ) {
                        items(visibleAccounts, key = { it.id }) { acc ->
                            val isPicked = selectedAccountId == acc.id
                            Surface(
                                onClick = { selectedAccountId = acc.id },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isPicked) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = if (isPicked) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null
                            ) {
                                Text(
                                    text = acc.name,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Optional note input
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(if (isBn) "নোট (ঐচ্ছিক)" else "Notes (optional)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        keyboardController?.hide()
                        focusManager.clearFocus(force = true)
                    }
                ),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isNotesFocused = it.isFocused }
                    .testTag("recurring_notes_input")
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = {
                        keyboardController?.hide()
                        focusManager.clearFocus(force = true)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(AppStrings.t("cancel", language))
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
                                    amount = parsedAmount,
                                    type = selectedType,
                                    category = selectedCategory,
                                    subcategory = editingRule?.subcategory ?: "",
                                    accountId = selectedAccountId,
                                    dayOfMonth = dayOfMonth,
                                    notes = notes.trim()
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
                        .weight(1.5f)
                        .height(48.dp)
                        .testTag("recurring_save_button")
                ) {
                    Text(
                        text = AppStrings.t("save", language),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
