package com.example.ui.screens.plan

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.backup.FinancialIntegrityValidator
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.AppLanguage
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.TranslucentCard
import com.example.ui.components.getIconForName
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

private data class SunburstSubSlice(
    val label: String,
    val amount: Double,
    val sweepAngle: Float,
    val color: Color,
    val isRemainingHeadroom: Boolean = false,
    val isOverrun: Boolean = false
)

private data class SunburstCategorySlice(
    val key: String,
    val label: String,
    val spent: Double,
    val limit: Double,
    val hasLimit: Boolean,
    val percentage: Float,
    val color: Color,
    val iconName: String = "category",
    val startAngle: Float,
    val sweepAngle: Float,
    val outerSlices: List<SunburstSubSlice>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetSunburstCard(
    activeBudgetModels: List<CategoryBudgetUiModel>,
    unbudgetedWithSpend: List<CategoryBudgetUiModel>,
    monthExpenses: List<TransactionEntity>,
    totalMonthSpent: Double,
    totalBudgetLimit: Double,
    currencySymbol: String,
    language: AppLanguage,
    cardColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    budgetedSpent: Double = totalMonthSpent,
    enableSubcategories: Boolean = true
) {
    val isBn = language == AppLanguage.BANGLA

    val slices = remember(activeBudgetModels, unbudgetedWithSpend, monthExpenses, enableSubcategories, isBn) {
        buildSunburstSlices(
            activeBudgetModels = activeBudgetModels,
            unbudgetedWithSpend = unbudgetedWithSpend,
            monthExpenses = monthExpenses,
            isBn = isBn,
            enableSubcategories = enableSubcategories
        )
    }

    var selectedKey by remember(slices) { mutableStateOf<String?>(null) }
    var selectedSubLabel by remember(slices) { mutableStateOf<String?>(null) }
    var selectedSubAmount by remember(slices) { mutableStateOf<Double?>(null) }

    val selectedSlice = remember(slices, selectedKey) {
        slices.firstOrNull { it.key == selectedKey }
    }

    val sweepProgress by animateFloatAsState(
        targetValue = if (slices.isEmpty()) 0f else 1f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "sunburst_sweep"
    )

    var isExpanded by remember { mutableStateOf(false) }

    TranslucentCard(
        cornerRadius = BentoCardDefaults.CornerRadius,
        modifier = modifier
            .fillMaxWidth()
            .testTag("budget_sunburst_card")
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { isExpanded = !isExpanded }
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.t("spending_distribution", language),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (isExpanded) AppStrings.t("sunburst_subtitle", language) else (if (isBn) "দেখতে ট্যাপ করুন" else "Tap to expand spending breakdown"),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f),
                            fontSize = 11.5.sp
                        )
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedSlice != null && isExpanded) {
                        val isDarkPill = MaterialTheme.colorScheme.background.luminance() < 0.5f
                        val pillAccent = semanticExpenseColor(isDarkPill)
                        Surface(
                            shape = CircleShape,
                            color = pillAccent.copy(alpha = 0.14f),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    selectedKey = null
                                    selectedSubLabel = null
                                    selectedSubAmount = null
                                }
                        ) {
                            Text(
                                text = AppStrings.t("all", language),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = pillAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(10.dp))

                    if (slices.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = AppStrings.t("sunburst_empty", language),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f)
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        // Interactive 2-Ring Sunburst Chart
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val trackBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            val dividerColor = cardColor

                            Canvas(
                                modifier = Modifier
                                    .size(210.dp)
                                    .testTag("budget_sunburst_canvas")
                                    .pointerInput(slices) {
                                        detectTapGestures { offset ->
                                            val cx = size.width / 2f
                                            val cy = size.height / 2f
                                            val dx = offset.x - cx
                                            val dy = offset.y - cy
                                            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                                            val maxR = minOf(cx, cy)

                                            val innerStroke = maxR * 0.24f
                                            val outerStroke = maxR * 0.22f
                                            val innerRadius = maxR * 0.55f
                                            val outerRadius = maxR * 0.84f

                                            // Center hub tap resets selection
                                            if (dist <= innerRadius - (innerStroke / 2f)) {
                                                selectedKey = null
                                                selectedSubLabel = null
                                                selectedSubAmount = null
                                                return@detectTapGestures
                                            }

                                            var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                            if (angle < 0f) angle += 360f

                                            val isOuterRing = dist >= innerRadius + (innerStroke / 2f) && dist <= outerRadius + (outerStroke / 2f)
                                            val isInnerRing = dist >= innerRadius - (innerStroke / 2f) && dist <= innerRadius + (innerStroke / 2f)

                                            if (isOuterRing || isInnerRing) {
                                                val hitCategory = slices.firstOrNull { slice ->
                                                    var start = slice.startAngle
                                                    var sweep = slice.sweepAngle * sweepProgress
                                                    while (start < 0f) start += 360f
                                                    val end = start + sweep
                                                    if (end > 360f) {
                                                        angle >= start || angle <= (end - 360f)
                                                    } else {
                                                        angle >= start && angle <= end
                                                    }
                                                }

                                                if (hitCategory != null) {
                                                    if (isOuterRing && hitCategory.outerSlices.isNotEmpty()) {
                                                        // Determine tapped sub-slice
                                                        var subStart = hitCategory.startAngle
                                                        val subPool = hitCategory.outerSlices.sumOf { it.amount.coerceAtLeast(0.001) }
                                                        var foundSub = false
                                                        for (sub in hitCategory.outerSlices) {
                                                            val subSweep = (((sub.amount.coerceAtLeast(0.001) / subPool) * hitCategory.sweepAngle) * sweepProgress).toFloat()
                                                            var sNorm = subStart
                                                            while (sNorm < 0f) sNorm += 360f
                                                            val eNorm = sNorm + subSweep
                                                            val inSub = if (eNorm > 360f) {
                                                                angle >= sNorm || angle <= (eNorm - 360f)
                                                            } else {
                                                                angle >= sNorm && angle <= eNorm
                                                            }
                                                            if (inSub) {
                                                                selectedKey = hitCategory.key
                                                                selectedSubLabel = sub.label
                                                                selectedSubAmount = sub.amount
                                                                foundSub = true
                                                                break
                                                            }
                                                            subStart += subSweep
                                                        }
                                                        if (!foundSub) {
                                                            selectedSubLabel = null
                                                            selectedSubAmount = null
                                                        }
                                                    } else {
                                                        if (selectedKey == hitCategory.key && selectedSubLabel == null) {
                                                            selectedKey = null
                                                        } else {
                                                            selectedKey = hitCategory.key
                                                        }
                                                        selectedSubLabel = null
                                                        selectedSubAmount = null
                                                    }
                                                }
                                            }
                                        }
                                    }
                            ) {
                                val minDim = minOf(size.width, size.height)
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val maxR = minDim / 2f

                                val innerStroke = maxR * 0.24f
                                val outerStroke = maxR * 0.22f
                                val innerRadius = maxR * 0.55f
                                val outerRadius = maxR * 0.84f

                                val innerTopLeft = Offset(cx - innerRadius, cy - innerRadius)
                                val innerSize = Size(innerRadius * 2f, innerRadius * 2f)
                                val outerTopLeft = Offset(cx - outerRadius, cy - outerRadius)
                                val outerSize = Size(outerRadius * 2f, outerRadius * 2f)

                                // Subtle background rings
                                drawArc(
                                    color = trackBg,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = innerTopLeft,
                                    size = innerSize,
                                    style = Stroke(width = innerStroke)
                                )
                                drawArc(
                                    color = trackBg.copy(alpha = 0.25f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = outerTopLeft,
                                    size = outerSize,
                                    style = Stroke(width = outerStroke)
                                )

                                // 1. Inner Ring (Categories / Top-level Slices)
                                slices.forEach { slice ->
                                    val isSelected = selectedKey == slice.key
                                    val alphaVal = if (selectedKey == null || isSelected) 1f else 0.3f
                                    val animatedSweep = slice.sweepAngle * sweepProgress

                                    drawArc(
                                        color = slice.color.copy(alpha = alphaVal),
                                        startAngle = slice.startAngle,
                                        sweepAngle = animatedSweep,
                                        useCenter = false,
                                        topLeft = innerTopLeft,
                                        size = innerSize,
                                        style = Stroke(width = if (isSelected) innerStroke * 1.08f else innerStroke, cap = StrokeCap.Butt)
                                    )

                                    // Divider arc
                                    drawArc(
                                        color = dividerColor,
                                        startAngle = slice.startAngle,
                                        sweepAngle = 1.2f,
                                        useCenter = false,
                                        topLeft = innerTopLeft,
                                        size = innerSize,
                                        style = Stroke(width = innerStroke + 2.dp.toPx(), cap = StrokeCap.Butt)
                                    )
                                }

                                // 2. Outer Ring (Subcategories / Spent vs Overrun / Headroom)
                                slices.forEach { slice ->
                                    val isSelected = selectedKey == slice.key
                                    val parentAlpha = if (selectedKey == null || isSelected) 1f else 0.2f
                                    val outerPool = slice.outerSlices.sumOf { it.amount.coerceAtLeast(0.001) }
                                    var subStartAngle = slice.startAngle

                                    slice.outerSlices.forEach { sub ->
                                        val subFraction = (sub.amount.coerceAtLeast(0.001) / outerPool).toFloat()
                                        val subSweep = (slice.sweepAngle * subFraction) * sweepProgress
                                        val isSubSelected = isSelected && selectedSubLabel == sub.label

                                        drawArc(
                                            color = sub.color.copy(alpha = if (parentAlpha < 0.5f) 0.2f else if (isSubSelected) 1f else 0.88f),
                                            startAngle = subStartAngle,
                                            sweepAngle = subSweep,
                                            useCenter = false,
                                            topLeft = outerTopLeft,
                                            size = outerSize,
                                            style = Stroke(width = if (isSubSelected) outerStroke * 1.08f else outerStroke, cap = StrokeCap.Butt)
                                        )

                                        // Sub divider
                                        drawArc(
                                            color = dividerColor,
                                            startAngle = subStartAngle,
                                            sweepAngle = 1f,
                                            useCenter = false,
                                            topLeft = outerTopLeft,
                                            size = outerSize,
                                            style = Stroke(width = outerStroke + 2.dp.toPx(), cap = StrokeCap.Butt)
                                        )

                                        subStartAngle += subSweep
                                    }
                                }
                            }

                            // Center Hub Summary Info
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            ) {
                                val displayLabel = when {
                                    selectedSubLabel != null -> selectedSubLabel!!
                                    selectedSlice != null -> selectedSlice.label
                                    else -> if (isBn) "মোট ব্যয়" else "Total Spent"
                                }
                                val displayAmount = when {
                                    selectedSubAmount != null -> selectedSubAmount!!
                                    selectedSlice != null -> selectedSlice.spent
                                    else -> budgetedSpent
                                }
                                Text(
                                    text = displayLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = CurrencyFormatter.format(displayAmount, currencySymbol, language = language),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                if (selectedSlice != null && selectedSubLabel == null && selectedSlice.hasLimit) {
                                    val limitText = CurrencyFormatter.format(selectedSlice.limit, currencySymbol, language = language)
                                    Text(
                                        text = "${if (isBn) "সীমা" else "Limit"}: $limitText",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Interactive Category Breakdown Pills (Legend)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            slices.forEach { slice ->
                                val isSelected = selectedKey == slice.key
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) {
                                        slice.color.copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) slice.color.copy(alpha = 0.5f) else Color.Transparent
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            if (selectedKey == slice.key) {
                                                selectedKey = null
                                            } else {
                                                selectedKey = slice.key
                                            }
                                            selectedSubLabel = null
                                            selectedSubAmount = null
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(slice.color.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = getIconForName(slice.iconName),
                                                contentDescription = null,
                                                tint = slice.color,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = slice.label,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        val badgeText = if (slice.hasLimit) {
                                            val p = if (isBn) {
                                                CurrencyFormatter.convertToBanglaDigits(slice.percentage.roundToInt().toString())
                                            } else {
                                                slice.percentage.roundToInt().toString()
                                            }
                                            "$p%"
                                        } else {
                                            CurrencyFormatter.format(slice.spent, currencySymbol, language = language)
                                        }
                                        Text(
                                            text = badgeText,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                !slice.hasLimit -> MaterialTheme.colorScheme.onSurfaceVariant
                                                slice.percentage >= 100f -> ExpenseRed
                                                slice.percentage >= 80f -> Color(0xFFF59E0B)
                                                else -> slice.color
                                            }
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

private fun buildSunburstSlices(
    activeBudgetModels: List<CategoryBudgetUiModel>,
    unbudgetedWithSpend: List<CategoryBudgetUiModel>,
    monthExpenses: List<TransactionEntity>,
    isBn: Boolean,
    enableSubcategories: Boolean = true
): List<SunburstCategorySlice> {
    data class RawEntry(
        val key: String,
        val label: String,
        val categoryName: String,
        val subcategoryName: String,
        val iconName: String,
        val spent: Double,
        val limit: Double,
        val hasLimit: Boolean,
        val percentage: Float,
        val color: Color,
        val weight: Double,
        val budget: BudgetEntity? = null
    )

    val entries = mutableListOf<RawEntry>()

    activeBudgetModels.forEach { model ->
        val baseColor = try {
            Color(android.graphics.Color.parseColor(model.categoryColorHex))
        } catch (_: Exception) {
            Color(0xFF0284C7)
        }
        val weight = maxOf(model.limit, model.spent).coerceAtLeast(1.0)
        entries.add(
            RawEntry(
                key = model.uniqueKey,
                label = model.displayName,
                categoryName = model.categoryName,
                subcategoryName = model.subcategoryName,
                iconName = model.categoryIcon,
                spent = model.spent,
                limit = model.limit,
                hasLimit = true,
                percentage = model.percentage,
                color = baseColor,
                weight = weight,
                budget = model.budget
            )
        )
    }

    val unbudgetedTotal = unbudgetedWithSpend.sumOf { it.spent }
    if (unbudgetedTotal > 0.001) {
        entries.add(
            RawEntry(
                key = "__unbudgeted__",
                label = if (isBn) "বাজেটবিহীন" else "Unbudgeted",
                categoryName = "",
                subcategoryName = "",
                iconName = "category",
                spent = unbudgetedTotal,
                limit = 0.0,
                hasLimit = false,
                percentage = 0f,
                color = Color(0xFF64748B),
                weight = unbudgetedTotal,
                budget = null
            )
        )
    }

    val totalWeight = entries.sumOf { it.weight }
    if (totalWeight <= 0.0 || entries.isEmpty()) return emptyList()

    var currentStartAngle = -90f
    return entries.map { entry ->
        val sweep = ((entry.weight / totalWeight) * 360.0).toFloat().coerceAtLeast(2f)
        val outerSlices = mutableListOf<SunburstSubSlice>()

        if (!entry.hasLimit) {
            var remainingSweep = sweep
            val topUnbudgeted = unbudgetedWithSpend.take(4)
            val otherAmt = unbudgetedWithSpend.drop(4).sumOf { it.spent }
            topUnbudgeted.forEachIndexed { idx, uModel ->
                val subSweep = ((uModel.spent / unbudgetedTotal) * sweep).toFloat().coerceAtLeast(0.5f)
                val shade = lerp(entry.color, Color(0xFF94A3B8), (idx * 0.18f).coerceAtMost(0.6f))
                outerSlices.add(
                    SunburstSubSlice(
                        label = uModel.displayName,
                        amount = uModel.spent,
                        sweepAngle = subSweep.coerceAtMost(remainingSweep),
                        color = shade
                    )
                )
                remainingSweep = (remainingSweep - subSweep).coerceAtLeast(0f)
            }
            if (otherAmt > 0.001 && remainingSweep > 0.4f) {
                outerSlices.add(
                    SunburstSubSlice(
                        label = if (isBn) "অন্যান্য" else "Others",
                        amount = otherAmt,
                        sweepAngle = remainingSweep,
                        color = Color(0xFF94A3B8)
                    )
                )
            }
        } else {
            val pool = maxOf(entry.limit, entry.spent).coerceAtLeast(1.0)
            val spentWithinLimit = minOf(entry.spent, entry.limit)
            val overrun = (entry.spent - entry.limit).coerceAtLeast(0.0)
            val headroom = (entry.limit - entry.spent).coerceAtLeast(0.0)

            val entryBudget = entry.budget
            val matchingTxs = if (entryBudget != null) {
                monthExpenses.filter { tx ->
                    FinancialIntegrityValidator.isMatchingBudgetTransaction(tx, entryBudget)
                }
            } else {
                monthExpenses.filter { tx ->
                    tx.category.trim().equals(entry.categoryName.trim(), ignoreCase = true) &&
                        (entry.subcategoryName.isBlank() || tx.subcategory.trim().equals(entry.subcategoryName.trim(), ignoreCase = true))
                }
            }

            val selectedSubPairs = entryBudget?.parsedSubcategoryPairs().orEmpty()
            val isSingleSubScoped = entry.subcategoryName.isNotBlank() ||
                (entryBudget != null && !entryBudget.isManual && selectedSubPairs.size == 1 && entryBudget.parsedCategories().size <= 1)
            val isMultiScope = entryBudget != null && (entryBudget.isManual || entryBudget.parsedCategories().size > 1)

            if (spentWithinLimit > 0.001) {
                val spentSweep = ((spentWithinLimit / pool) * sweep).toFloat()
                val subGroups = if (!enableSubcategories || isSingleSubScoped) {
                    emptyList()
                } else {
                    matchingTxs
                        .groupBy { tx ->
                            val sub = tx.subcategory.trim()
                            val cat = tx.category.trim()
                            when {
                                isMultiScope && sub.isNotBlank() && cat.isNotBlank() -> "$cat • $sub"
                                isMultiScope && cat.isNotBlank() -> cat
                                sub.isNotBlank() -> sub
                                entryBudget != null &&
                                    tx.parsedAssignedBudgetIds().contains(entryBudget.id) &&
                                    cat.isNotBlank() &&
                                    !cat.equals(entry.categoryName.trim(), ignoreCase = true) -> cat
                                else -> entry.label
                            }
                        }
                        .mapValues { it.value.sumOf { tx -> tx.amount } }
                        .toList()
                        .sortedByDescending { it.second }
                }

                if (enableSubcategories && !isSingleSubScoped && subGroups.size > 1) {
                    val totalSubSpent = subGroups.sumOf { it.second }.coerceAtLeast(1.0)
                    subGroups.take(4).forEachIndexed { idx, (subName, subAmt) ->
                        val frac = (subAmt / totalSubSpent).toFloat()
                        val subSweep = (spentSweep * frac).coerceAtLeast(0.5f)
                        val tintColor = when {
                            entry.percentage >= 100f -> lerp(ExpenseRed, Color(0xFFFCA5A5), (idx * 0.16f).coerceAtMost(0.5f))
                            entry.percentage >= 80f -> lerp(Color(0xFFF59E0B), entry.color, (idx * 0.2f).coerceAtMost(0.5f))
                            else -> lerp(entry.color, Color.White, (idx * 0.16f).coerceAtMost(0.45f))
                        }
                        outerSlices.add(
                            SunburstSubSlice(
                                label = subName,
                                amount = subAmt,
                                sweepAngle = subSweep,
                                color = tintColor
                            )
                        )
                    }
                    val remainingSubAmt = subGroups.drop(4).sumOf { it.second }
                    if (remainingSubAmt > 0.001) {
                        val remFrac = (remainingSubAmt / totalSubSpent).toFloat()
                        outerSlices.add(
                            SunburstSubSlice(
                                label = if (isBn) "অন্যান্য" else "Other",
                                amount = remainingSubAmt,
                                sweepAngle = (spentSweep * remFrac).coerceAtLeast(0.5f),
                                color = entry.color.copy(alpha = 0.72f)
                            )
                        )
                    }
                } else {
                    val spendColor = when {
                        entry.percentage >= 100f -> ExpenseRed
                        entry.percentage >= 80f -> Color(0xFFF59E0B)
                        else -> entry.color
                    }
                    outerSlices.add(
                        SunburstSubSlice(
                            label = entry.label,
                            amount = spentWithinLimit,
                            sweepAngle = spentSweep,
                            color = spendColor
                        )
                    )
                }
            }

            if (overrun > 0.001) {
                val overSweep = ((overrun / pool) * sweep).toFloat().coerceAtLeast(1.0f)
                outerSlices.add(
                    SunburstSubSlice(
                        label = "${entry.label} (${if (isBn) "বেশি" else "Over"})",
                        amount = overrun,
                        sweepAngle = overSweep,
                        color = Color(0xFFB91C1C),
                        isOverrun = true
                    )
                )
            }

            if (headroom > 0.001) {
                val headroomSweep = ((headroom / pool) * sweep).toFloat().coerceAtLeast(0.5f)
                outerSlices.add(
                    SunburstSubSlice(
                        label = if (isBn) "অবশিষ্ট সীমা" else "Remaining",
                        amount = headroom,
                        sweepAngle = headroomSweep,
                        color = entry.color,
                        isRemainingHeadroom = true
                    )
                )
            }
        }

        val slice = SunburstCategorySlice(
            key = entry.key,
            label = entry.label,
            spent = entry.spent,
            limit = entry.limit,
            hasLimit = entry.hasLimit,
            percentage = entry.percentage,
            color = entry.color,
            iconName = entry.iconName,
            startAngle = currentStartAngle,
            sweepAngle = sweep,
            outerSlices = outerSlices
        )
        currentStartAngle += sweep
        slice
    }
}
